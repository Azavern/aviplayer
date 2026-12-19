package com.azavern.aviplayer.audio

import android.app.KeyguardManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import com.azavern.aviplayer.data.model.AudioConfig
import com.azavern.aviplayer.data.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal enum class AudioScene { SILENT, SPLASH, HOME, CUSTOMIZATION }

enum class SplashPreview { IDLE, PLAYING, UNAVAILABLE }

data class AppAudioState(
    val config: AudioConfig? = null,
    val readFailed: Boolean = false,
    val playbackFailed: Boolean = false,
    val preview: SplashPreview = SplashPreview.IDLE,
    val backgroundFailure: com.azavern.aviplayer.data.model.BackgroundFailure? = null,
    val currentTrack: String? = null
)

/** Owns audio focus and at most one PCM output. All scene and focus events run on main. */
@Singleton
class AppAudioManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    private val backgroundSources: com.azavern.aviplayer.data.repository.BackgroundAudioRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val outputOwner = Mutex()
    private val audio = context.getSystemService(AudioManager::class.java)
    private val power = context.getSystemService(PowerManager::class.java)
    private val keyguard = context.getSystemService(KeyguardManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setWillPauseWhenDucked(true)
        .setOnAudioFocusChangeListener(::onFocusChanged, Handler(Looper.getMainLooper()))
        .build()

    private val _state = MutableStateFlow(AppAudioState())
    val state = _state.asStateFlow()

    private var scene = AudioScene.SILENT
    private var videoSessionActive = false

    fun setVideoSessionActive(active: Boolean) {
        if (videoSessionActive == active) return
        videoSessionActive = active
        if (active) clearCue()
        reconcile()
    }
    private val backgroundResume = BackgroundResume()
    private var outputRevision = 0L
    private var playback: PcmPlayback? = null
    private var outputJob: Job? = null
    private var settingsJob: Job? = null
    private var retry: Job? = null
    private var cueTimeout: Job? = null
    private var cue: SplashCue? = null
    private var nextCueId = 0L
    private var launchFrame: Long? = null
    private var hasFocus = false
    private var waitingForFocusGain = false
    private var routeInterrupted = false

    internal fun start() {
        settingsJob?.cancel()
        settingsJob = scope.launch {
            settings.getAudioConfig()
                .catch { failure ->
                    if (failure !is IOException) throw failure
                    Log.w(TAG, "Audio preferences could not be read", failure)
                    _state.update { it.copy(config = null, readFailed = true) }
                    reconcile()
                }
                .collect { config ->
                    val previous = state.value.config
                    if (previous?.source != config.source) stopOutput()
                    if (previous?.background?.enabled == false && config.background.enabled) {
                        routeInterrupted = false
                    }
                    if (isPreview()) {
                        if (config.splash.gain > 0f) cue = cue?.copy(gain = config.splash.gain)
                        else clearCue()
                    }
                    _state.update { it.copy(config = config, readFailed = false, playbackFailed = false, backgroundFailure = null) }
                    maybeStartLaunchCue()
                    reconcile()
                }
        }
    }

    internal fun setScene(next: AudioScene) {
        if (scene != next) {
            if (next == AudioScene.SILENT || (scene == AudioScene.CUSTOMIZATION && isPreview())) {
                clearCue()
            }
            if (scene == AudioScene.SPLASH) launchFrame = null
            if (next == AudioScene.SPLASH || scene == AudioScene.SILENT) {
                routeInterrupted = false
                _state.update { it.copy(playbackFailed = false) }
            }
            scene = next
        }
        reconcile()
    }

    fun onFirstSplashFrame() {
        if (scene != AudioScene.SPLASH) return
        launchFrame = SystemClock.elapsedRealtime()
        maybeStartLaunchCue()
        reconcile()
    }

    internal fun refreshScreenState() {
        if (!power.isInteractive || keyguard.isKeyguardLocked) clearCue()
        reconcile()
    }

    internal fun onAudioRouteLost() {
        routeInterrupted = true
        clearCue()
        reconcile()
    }

    fun onBackgroundSourceSelected() {
        // Regranting an unchanged URI need not emit a new DataStore value.
        _state.update { it.copy(backgroundFailure = null) }
        stopOutput()
        reconcile()
    }

    fun retryPlayback() {
        routeInterrupted = false
        val readFailed = state.value.readFailed
        stopOutput()
        _state.update { it.copy(readFailed = false, playbackFailed = false, backgroundFailure = null, preview = SplashPreview.IDLE) }
        if (readFailed) start() else reconcile()
    }

    fun previewSplash() {
        val gain = state.value.config?.splash?.gain ?: 0f
        if (scene != AudioScene.CUSTOMIZATION || gain <= 0f || isPreview()) return
        routeInterrupted = false
        _state.update { it.copy(preview = SplashPreview.PLAYING, playbackFailed = false) }
        setCue(SystemClock.elapsedRealtime(), gain)
        reconcile()
    }

    private fun maybeStartLaunchCue() {
        val config = state.value.config ?: return
        val started = launchFrame ?: return
        launchFrame = null
        val elapsed = SystemClock.elapsedRealtime() - started
        if (scene == AudioScene.SPLASH && config.splash.gain > 0f && elapsed < SPLASH_AUDIO_MS) {
            setCue(started, config.splash.gain)
        }
    }

    private fun setCue(start: Long, gain: Float) {
        val newCue = SplashCue(++nextCueId, start, gain)
        cue = newCue
        cueTimeout?.cancel()
        cueTimeout = scope.launch {
            delay((start + SPLASH_AUDIO_MS + OUTPUT_MARGIN_MS - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
            if (cue?.id == newCue.id) {
                cueTimeout = null
                clearCue()
                reconcile()
            }
        }
    }

    private fun isPreview(): Boolean = state.value.preview == SplashPreview.PLAYING

    private fun clearCue(previewResult: SplashPreview = SplashPreview.IDLE) {
        cueTimeout?.cancel()
        cueTimeout = null
        cue = null
        if (isPreview()) _state.update { it.copy(preview = previewResult) }
    }

    private fun reconcile() {
        val config = state.value.config
        val eligible = !videoSessionActive && scene != AudioScene.SILENT && power.isInteractive && !keyguard.isKeyguardLocked &&
            !routeInterrupted && !state.value.playbackFailed
        val background = if (eligible && state.value.backgroundFailure == null && (scene != AudioScene.SPLASH || cue != null)) {
            config?.background?.gain ?: 0f
        } else 0f
        if (!eligible || (background == 0f && cue == null)) {
            retry?.cancel()
            retry = null
            stopOutput()
            abandonFocus()
            return
        }
        if (waitingForFocusGain) return
        if (!hasFocus && !requestFocus()) {
            if (isPreview()) clearCue(SplashPreview.UNAVAILABLE)
            if (background > 0f || cue != null) retryFocus()
            return
        }

        val request = AudioMix(background, cue, finishSplash = scene != AudioScene.SPLASH && !isPreview())
        val current = playback
        if (current != null) {
            current.mix = request
            return
        }
        val revision = ++outputRevision
        val source = config?.source ?: com.azavern.aviplayer.data.model.BackgroundSource()
        val output = PcmPlayback(context.resources, attributes, request,
            openBackground = {
                backgroundSources.open(source, backgroundResume) { title ->
                    scope.launch { if (outputRevision == revision) _state.update { it.copy(currentTrack = title) } }
                }
            },
            onBackgroundFailure = { error ->
                scope.launch {
                    if (outputRevision == revision) {
                        val failure = (error as? com.azavern.aviplayer.data.repository.BackgroundAudioException)?.failure
                            ?: if (error is SecurityException) com.azavern.aviplayer.data.model.BackgroundFailure.PERMISSION
                            else com.azavern.aviplayer.data.model.BackgroundFailure.DECODE
                        _state.update { it.copy(backgroundFailure = failure, currentTrack = null) }
                        reconcile()
                    }
                }
            }
        )
        playback = output
        outputJob = scope.launch {
            try {
                withContext(Dispatchers.IO) { outputOwner.withLock { output.play() } }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (playback !== output) return@launch
                Log.w(TAG, "App audio could not play: " + failure.javaClass.simpleName)
                playback = null
                outputJob = null
                clearCue(SplashPreview.UNAVAILABLE)
                _state.update { it.copy(playbackFailed = true) }
                abandonFocus()
            }
        }
    }

    private fun retryFocus() {
        if (retry?.isActive == true) return
        retry = scope.launch {
            delay(FOCUS_RETRY_MS)
            retry = null
            reconcile()
        }
    }

    private fun requestFocus(): Boolean {
        // Passive soundtrack: let an already playing app or call keep its focus.
        if (audio.isMusicActive || audio.mode != AudioManager.MODE_NORMAL) return false
        hasFocus = audio.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasFocus
    }

    private fun onFocusChanged(change: Int) {
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                if (!hasFocus && !waitingForFocusGain) return
                waitingForFocusGain = false
                hasFocus = true
                reconcile()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                if (!hasFocus) return
                waitingForFocusGain = true
                hasFocus = false
                clearCue(SplashPreview.UNAVAILABLE)
                stopOutput()
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                clearCue(SplashPreview.UNAVAILABLE)
                stopOutput()
                abandonFocus()
                retryFocus()
            }
        }
    }

    private fun abandonFocus() {
        if (hasFocus || waitingForFocusGain) audio.abandonAudioFocusRequest(focus)
        hasFocus = false
        waitingForFocusGain = false
    }

    private fun stopOutput() {
        outputRevision++
        _state.update { it.copy(currentTrack = null) }
        playback?.silence()
        playback = null
        outputJob?.cancel()
        outputJob = null
    }

    private companion object {
        const val TAG = "AppAudio"
        const val OUTPUT_MARGIN_MS = 160L
        const val FOCUS_RETRY_MS = 800L
    }
}
