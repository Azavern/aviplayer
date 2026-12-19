package com.azavern.aviplayer.player.session

import android.database.SQLException
import android.net.Uri
import androidx.core.net.toUri
import java.io.IOException
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import com.azavern.aviplayer.audio.AppAudioManager
import com.azavern.aviplayer.ui.player.PlayerUiState
import com.azavern.aviplayer.ui.player.PlayerSubtitleState
import com.azavern.aviplayer.ui.player.ScreenRatioMode
import com.azavern.aviplayer.ui.player.CaptureResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import androidx.media3.common.C
import androidx.media3.common.Player
import com.azavern.aviplayer.data.model.AudioTrackRules
import com.azavern.aviplayer.data.model.AudioTrackScope
import com.azavern.aviplayer.data.model.normalizedAudioLanguage
import com.azavern.aviplayer.data.model.OrientationMode
import com.azavern.aviplayer.data.repository.AudioTrackRepository
import com.azavern.aviplayer.data.model.PlaybackMode
import com.azavern.aviplayer.data.repository.PlaybackRepository
import com.azavern.aviplayer.data.repository.SettingsRepository
import com.azavern.aviplayer.data.model.SubtitleFailure
import com.azavern.aviplayer.data.model.SubtitleOutline
import com.azavern.aviplayer.data.model.SubtitleUpdate
import com.azavern.aviplayer.data.repository.SubtitleRepository
import com.azavern.aviplayer.data.model.SubtitleResult
import com.azavern.aviplayer.player.core.PlayerEvent
import com.azavern.aviplayer.player.core.PlayerEventListener
import com.azavern.aviplayer.player.core.PlayerState
import com.azavern.aviplayer.player.core.SubtitleTimeline
import com.azavern.aviplayer.player.capture.VideoFrameCapturer
import com.azavern.aviplayer.player.core.VideoPlayerManager
import javax.inject.Singleton
import com.azavern.aviplayer.utils.Constants
import com.azavern.aviplayer.utils.FileUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/**
 * Pemilik sesi aplikasi untuk layar penuh, PiP, dan audio latar.
 * Antrean, subtitle, A–B, dan trek memakai [VideoPlayerManager] yang sama.
 * [onWindowStopped] hanya mempertahankan player bila layanan latar sudah
 * dipesan secara sah. [onStop] menyimpan posisi lalu melepas decoder;
 * [stopSession] juga mengakhiri sesi secara eksplisit tanpa auto-resume.
 * Singleton menyimpan state, bukan Activity atau permukaan video.
 */
@Singleton
class PlaybackSession @Inject constructor(
    private val playerManager: VideoPlayerManager,
    private val playbackRepository: PlaybackRepository,
    private val settingsRepository: SettingsRepository,
    private val frameCapturer: VideoFrameCapturer,
    private val audioTracksRepository: AudioTrackRepository,
    private val subtitleRepository: SubtitleRepository,
    @ApplicationContext private val context: Context,
    private val appAudio: AppAudioManager,
    private val playlists: com.azavern.aviplayer.data.repository.PlaylistRepository,
    private val callMonitor: CallInterruptionMonitor
) {
    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    var backgroundGeneration: Long = 0L
        private set
    private var uiConfigJob: Job? = null
    private val callPolicy = CallInterruptionPolicy()
    private var resumeAfterWindowStop: Boolean? = null
    private var callManualPlayIntent: Boolean? = null

    init {
        sessionScope.launch { settingsRepository.getTodayAutoRemove().collect { todayAutoRemove = it } }
        sessionScope.launch {
            settingsRepository.getGeneralSettings().retryWhen { error, attempt ->
                if (error is IOException) {
                    // Preserve the last applied policy during a temporary read failure.
                    if (attempt == 0L) _uiState.update { it.copy(playerSettingsFailed = true) }
                    delay(1_000)
                    true
                } else false
            }.collect { settings ->
                applyCallCommand(callPolicy.setIgnore(settings.ignorePhoneInterruption, pipPlayWhenReady))
                if (settings.ignorePhoneInterruption) {
                    callMonitor.stop()
                    callPolicy.reset()
                } else if (hasLiveSession || resumeAfterWindowStop != null) startCallMonitor()
            }
        }
        sessionScope.launch {
            settingsRepository.getPlayerMenuRightCollapsed().collect { collapsed ->
                _uiState.update { it.copy(menuRightCollapsed = collapsed) }
            }
        }
        sessionScope.launch {
            settingsRepository.getAutoBackgroundAudio().collect { enabled ->
                _uiState.update { it.copy(autoBackgroundAudio = enabled) }
            }
        }
        sessionScope.launch {
            settingsRepository.getAutoPip().collect { enabled -> _uiState.update { it.copy(autoPip = enabled) } }
        }
        sessionScope.launch {
            settingsRepository.getSubtitleOutline().collect { outline ->
                _uiState.update { it.copy(subtitleOutline = outline) }
            }
        }
    }

    /**
     * Muat konfigurasi tampilan (judul + layout kontrol + tema) dari
     * SettingsRepository (Milestone 7). Dipanggil dari [initPlayer];
     * berjalan sekali selama pemilik sesi hidup. Tema ikut tersinkron
     * dari sini (menggantikan collect tema terpisah Milestone 4).
     */
    fun loadPlayerUiConfig() {
        if (uiConfigJob?.isActive == true) return
        uiConfigJob = sessionScope.launch {
            settingsRepository.getPlayerUiConfig().collect { config ->
                _uiState.update {
                    it.copy(
                        playerUiConfig = config,
                        themeConfig = config.themeConfig
                    )
                }
            }
        }
    }

    /** Diekspos ke VideoSurface lewat PlayerScreen (bukan untuk dimanipulasi UI). */
    val player get() = playerManager.currentPlayer

    private var todayAutoRemove = true
    private val todayCycle = TodayWatchCycle()
    private var todayItemDay = ""

    private fun observeTodayCompletion(ended: Boolean = false) {
        val state = _uiState.value
        if (!playerManager.matchesItem(state.audioItemId) || needsResumeLookup || state.abRange.enabled || !todayAutoRemove) return
        val position = playerManager.getCurrentPosition()
        val duration = normalizedDuration()
        todayCycle.observe(position, duration, ended)
    }

    private fun finishTodayItem() {
        observeTodayCompletion()
        if (_uiState.value.abRange.enabled || !todayAutoRemove || !todayCycle.claimCompletion()) return
        val path = _uiState.value.videoPath
        val day = todayItemDay
        sessionScope.launch {
            try { playlists.completeToday(path, day) }
            catch (_: SQLException) { android.util.Log.w("PlayerSession", "Today completion write failed") }
        }
    }

    private fun beginTodayItem(continuingPlayback: Boolean = false) {
        todayCycle.begin(continuingPlayback)
        todayItemDay = playlists.todayDay()
    }

    private var positionTicker: Job? = null
    private var prepareJob: Job? = null
    private var captureWarmup: Job? = null
    private var needsResumeLookup = false
    private val audioPreferenceMutex = Mutex()
    private var initializedPath: String? = null
    private var subtitleTimeline: SubtitleTimeline? = null
    private var subtitleTicker: Job? = null
    private var subtitleRestoreJob: Job? = null
    private var subtitleRequest = 0L
    private var subtitlePickerItem: Long? = null
    private var playAfterSubtitlePicker: Boolean? = null
    private var subtitleNeedsRecheck = false

    /** Antrean konteks putar (Milestone 10): kelompok video asal buka. */
    private data class QueueItem(val path: String, val title: String, val durationMs: Long)

    private var queue: List<QueueItem> = emptyList()
    private var queueIndex: Int = 0

    fun initPlayer(
        path: String,
        id: String,
        title: String,
        queuePaths: List<String> = emptyList(),
        queueTitles: List<String> = emptyList(),
        queueDurations: List<Long> = emptyList()
    ) {
        loadPlayerUiConfig()
        if (hasLiveSession && initializedPath == path) return
        if (!hasLiveSession) {
            callMonitor.stop()
            callPolicy.reset()
            resumeAfterWindowStop = null
            callManualPlayIntent = null
            val previous = _uiState.value
            _uiState.value = PlayerUiState(
                audioItemId = previous.audioItemId,
                playerUiConfig = previous.playerUiConfig,
                themeConfig = previous.themeConfig,
                subtitleOutline = previous.subtitleOutline,
                autoPip = previous.autoPip,
                autoBackgroundAudio = previous.autoBackgroundAudio,
                menuRightCollapsed = previous.menuRightCollapsed
            )
        }
        // Bangun antrean dari konteks asal (daftar Beranda / isi folder /
        // entri playlist — semantik dari Veo 2026-11-04). Tanpa antrean
        // dari pengirim, antrean = video ini saja.
        queue = if (queuePaths.isNotEmpty()) {
            queuePaths.mapIndexed { index, queuePath ->
                QueueItem(
                    queuePath,
                    queueTitles.getOrElse(index) { "" },
                    queueDurations.getOrElse(index) { 0L }
                )
            }
        } else {
            listOf(QueueItem(path, title, 0L))
        }
        queueIndex = queue.indexOfFirst { it.path == path }
            .takeIf { it >= 0 } ?: 0
        if (path.isBlank()) {
            _uiState.update {
                it.copy(playerState = PlayerState.Error("Path video tidak diberikan"))
            }
            return
        }
        if (initializedPath == path && !playerManager.isReleased) return
        finishTodayItem()
        beginTodayItem()
        appAudio.setVideoSessionActive(true)
        initializedPath = path
        prepareJob?.cancel()
        val itemId = _uiState.value.audioItemId + 1
        needsResumeLookup = true
        // ID kosong (mis. dibuka lewat intent manual) → turunkan dari path,
        // supaya resume tetap bekerja dengan kunci yang sama seperti Beranda.
        val effectiveId = id.ifBlank { FileUtils.generateVideoId(path) }
        _uiState.update {
            it.copy(
                videoPath = path,
                sessionActive = true,
                closePlayerRequested = false,
                videoId = effectiveId,
                audioItemId = itemId,
                audioTracks = null,
                audioTrackRestored = false,
                subtitle = PlayerSubtitleState(),
                subtitleNotice = null,
                videoTitle = title,
                playerState = PlayerState.Loading,
                currentPositionMs = 0L,
                durationMs = 0L,
                hasNext = computeHasNext(queueIndex, it.playbackMode),
                hasPrevious = queueIndex > 0
            )
        }
        startSubtitleItem()
        startCallMonitor()
        playerManager.setEventListener(PlayerEventListener { event -> onPlayerEvent(event) })
        prepareJob = sessionScope.launch {
            // Titik resume disaring terhadap durasi video ini: baris
            // lama yang berhenti mepet ujung (bug Veo 2026-11-07)
            // dibaca sebagai selesai → mulai dari 0, bukan langsung
            // berakhir lalu lompat ke video berikutnya.
            val lastPosition = playbackRepository.sanitizeResumePosition(
                playbackRepository.getLastPosition(effectiveId),
                queue.getOrNull(queueIndex)?.durationMs ?: 0L
            )
            _uiState.update { it.copy(currentPositionMs = lastPosition) }
            prepareWithAudioPreferences(path, effectiveId, lastPosition, itemId)
            // RP4: panaskan retriever capture untuk video ini, supaya
            // capture pertama tidak membayar cold init setDataSource.
            if (!_uiState.value.backgroundAudio) warmCapture(path)
            playerManager.setSpeed(_uiState.value.playbackSpeed)
            playerManager.setMuted(_uiState.value.isMuted)
            applyRepeatMode()
            startPositionTicker()
        }
    }

    /** Dipanggil PlayerActivity.onStart: siapkan ulang bila player ter-release di onStop. */
    fun onStart() {
        if (_uiState.value.closePlayerRequested) return
        if (_uiState.value.videoPath.isNotBlank()) {
            appAudio.setVideoSessionActive(true)
            _uiState.update { it.copy(sessionActive = true) }
        }
        startCallMonitor()
        if (subtitleNeedsRecheck && subtitlePickerItem == null && !_uiState.value.subtitle.loading) restoreSubtitle()
        val state = _uiState.value
        if (playerManager.isReleased && state.videoPath.isNotBlank() && prepareJob?.isActive != true) {
            todayCycle.reprepare()
            val playWhenReady = playAfterSubtitlePicker ?: resumeAfterWindowStop ?: true
            playAfterSubtitlePicker = null
            resumeAfterWindowStop = null
            playerManager.setEventListener(PlayerEventListener { event -> onPlayerEvent(event) })
            prepareJob = sessionScope.launch {
                val position = if (needsResumeLookup) {
                    playbackRepository.sanitizeResumePosition(
                        playbackRepository.getLastPosition(state.videoId),
                        queue.getOrNull(queueIndex)?.durationMs ?: 0L
                    )
                } else {
                    state.currentPositionMs
                }
                _uiState.update { it.copy(currentPositionMs = position) }
                prepareWithAudioPreferences(state.videoPath, state.videoId, position, state.audioItemId, playWhenReady)
                if (!_uiState.value.backgroundAudio) warmCapture(state.videoPath)
                playerManager.setSpeed(_uiState.value.playbackSpeed)
                playerManager.setMuted(_uiState.value.isMuted)
                applyRepeatMode()
                startPositionTicker()
            }
        }
    }

    private suspend fun prepareWithAudioPreferences(
        path: String, videoId: String, position: Long, itemId: Long, playWhenReady: Boolean = true
    ) {
        val rules = audioPreferenceMutex.withLock {
            try {
                audioTracksRepository.rules(videoId, path)
            } catch (_: IOException) {
                null
            } catch (_: SQLException) {
                null
            }
        }
        if (_uiState.value.audioItemId != itemId) return
        needsResumeLookup = false
        _uiState.update {
            it.copy(
                audioTrackScope = rules?.settings?.defaultScope ?: AudioTrackScope.FOLDER,
                audioTrackFolderAvailable = audioTracksRepository.folderKey(path) != null,
                audioPreferencesFailed = rules == null
            )
        }
        playerManager.prepare(path, position, itemId, rules ?: AudioTrackRules(), callPolicy.beforePrepare(callManualPlayIntent ?: playWhenReady))
        if (!callPolicy.active) callManualPlayIntent = null
        _uiState.update { it.copy(callPaused = callPolicy.resumePending) }
        refreshSubtitleFrame()
    }

    fun selectAudioTrack(scope: AudioTrackScope, id: String?) {
        val state = _uiState.value
        val catalog = state.audioTracks ?: return
        if (state.isLocked || catalog.none { it.isSupported }) return
        val track = if (id == null) null else catalog.firstOrNull { it.id == id && it.isSupported } ?: return
        if (scope == AudioTrackScope.FOLDER && !state.audioTrackFolderAvailable) return
        if (scope != AudioTrackScope.FILE && track != null && normalizedAudioLanguage(track.language) == null) return
        _uiState.update { it.copy(audioTrackRestored = false, audioPreferencesFailed = false) }
        if (id == null) playerManager.selectDefaultAudio() else playerManager.selectAudioTrack(id)

        sessionScope.launch {
            val saved = audioPreferenceMutex.withLock {
                try {
                    audioTracksRepository.save(scope, state.videoId, state.videoPath, track?.identity())
                    true
                } catch (_: IOException) {
                    false
                } catch (_: SQLException) {
                    false
                }
            }
            if (!saved) _uiState.update {
                if (it.audioItemId == state.audioItemId) it.copy(audioPreferencesFailed = true) else it
            }
        }
    }

    private fun startSubtitleItem() {
        subtitleTimeline = null
        subtitleTicker?.cancel()
        subtitlePickerItem = null
        restoreSubtitle()
    }

    private fun restoreSubtitle(notifyFailure: Boolean = true) {
        val state = _uiState.value
        if (state.videoId.isBlank()) return
        subtitleNeedsRecheck = false
        subtitleRestoreJob?.cancel()
        subtitleRestoreJob = runSubtitleRequest(state.audioItemId, keepOldOnFailure = false, notifyFailure = notifyFailure) {
            subtitleRepository.restore(state.videoId, state.videoPath.substringAfterLast('/'))
        }
    }

    fun onSubtitleMenuOpened() {
        if (!_uiState.value.subtitle.loading) restoreSubtitle(notifyFailure = false)
    }

    fun setSubtitleOutline(outline: SubtitleOutline) {
        if (_uiState.value.isLocked || _uiState.value.subtitleOutline == outline) return
        sessionScope.launch {
            try {
                settingsRepository.setSubtitleOutline(outline)
            } catch (_: IOException) {
                _uiState.update { it.copy(subtitleNotice = SubtitleFailure.STORAGE) }
            }
        }
    }

    fun beginSubtitlePicker(): Boolean {
        val state = _uiState.value
        if (state.isLocked || state.videoId.isBlank() || state.subtitle.loading || subtitlePickerItem != null) return false
        subtitlePickerItem = state.audioItemId
        return true
    }

    fun onSubtitlePicked(uri: Uri?) {
        val pendingItem = subtitlePickerItem
        subtitlePickerItem = null
        val state = _uiState.value
        if (pendingItem != state.audioItemId || state.isLocked) return
        if (uri == null) {
            if (subtitleNeedsRecheck) restoreSubtitle()
            return
        }
        chooseSubtitle(uri, fromPicker = true)
    }

    fun onSubtitleFolderPicked(uri: Uri?) {
        val item = subtitlePickerItem
        subtitlePickerItem = null
        val state = _uiState.value
        if (item != state.audioItemId || state.isLocked) return
        if (uri == null) { restoreSubtitle(notifyFailure = false); return }
        changeSubtitleFolder { subtitleRepository.addFolder(uri) }
    }

    fun removeSubtitleFolder(uri: String) {
        if (_uiState.value.subtitleFolders.none { it.uri == uri }) return
        changeSubtitleFolder { subtitleRepository.removeFolder(uri) }
    }

    private fun changeSubtitleFolder(change: suspend () -> SubtitleUpdate) {
        val state = _uiState.value
        if (state.isLocked || state.subtitle.loading) return
        runSubtitleRequest(state.audioItemId, keepOldOnFailure = true) {
            val changed = change()
            if (changed.selection is SubtitleResult.Failed) changed
            else subtitleRepository.restore(state.videoId, state.videoPath.substringAfterLast('/'))
        }
    }

    fun onSubtitlePickerUnavailable() {
        subtitlePickerItem = null
        _uiState.update { it.copy(subtitleNotice = SubtitleFailure.PICKER) }
    }

    fun disableSubtitle() = chooseSubtitle(null)

    fun selectSavedSubtitle(documentUri: String) {
        val subtitle = _uiState.value.subtitle
        if (subtitle.activeDocumentUri == documentUri || subtitle.documents.none { it.documentUri == documentUri && it.available }) return
        chooseSubtitle(documentUri.toUri())
    }

    private fun chooseSubtitle(uri: Uri?, fromPicker: Boolean = false) {
        val state = _uiState.value
        if (state.isLocked || state.videoId.isBlank() || state.subtitle.loading) return
        runSubtitleRequest(state.audioItemId, keepOldOnFailure = true) {
            subtitleRepository.choose(state.videoId, state.videoPath.substringAfterLast('/'), uri, fromPicker)
        }
    }

    private fun runSubtitleRequest(
        itemId: Long,
        keepOldOnFailure: Boolean,
        notifyFailure: Boolean = true,
        load: suspend () -> SubtitleUpdate
    ): Job {
        val request = ++subtitleRequest
        _uiState.update { it.copy(subtitle = it.subtitle.copy(loading = true, failure = null)) }
        return sessionScope.launch {
            val update = load()
            val result = update.selection
            val state = _uiState.value
            if (request != subtitleRequest || state.audioItemId != itemId) return@launch
            val preserveSelection = result is SubtitleResult.Failed &&
                (keepOldOnFailure || result.reason == SubtitleFailure.STORAGE) &&
                update.documents?.firstOrNull { it.documentUri == state.subtitle.activeDocumentUri }?.available != false
            val nextSubtitle = when (result) {
                SubtitleResult.Default -> PlayerSubtitleState()
                SubtitleResult.Off -> PlayerSubtitleState(isOff = true)
                is SubtitleResult.File -> PlayerSubtitleState(activeDocumentUri = result.uri.toString())
                is SubtitleResult.Failed -> {
                    val previous = if (preserveSelection) state.subtitle else PlayerSubtitleState()
                    previous.copy(loading = false, failure = result.reason)
                }
            }
            if (!preserveSelection) {
                subtitleTimeline = (result as? SubtitleResult.File)?.timeline
                subtitleNeedsRecheck = false
            }
            _uiState.update {
                it.copy(
                    subtitle = nextSubtitle.copy(documents = update.documents ?: state.subtitle.documents),
                    subtitleFolders = update.folders ?: it.subtitleFolders,
                    subtitleNotice = nextSubtitle.failure.takeIf { notifyFailure }
                )
            }
            refreshSubtitleFrame()
        }
    }

    fun onSubtitleNoticeShown() {
        _uiState.update { it.copy(subtitleNotice = null) }
    }

    private fun refreshSubtitleFrame() {
        subtitleTicker?.cancel()
        val timeline = subtitleTimeline ?: return
        if (_uiState.value.backgroundAudio) return
        subtitleTicker = sessionScope.launch {
            while (isActive) {
                val state = _uiState.value
                val position = playerManager.getSubtitlePosition(state.audioItemId) ?: break
                val frame = timeline.frameAt(position)
                _uiState.update { it.copy(subtitle = it.subtitle.copy(cues = frame.cues)) }
                val next = frame.nextChangeMs ?: break
                if (!state.isPlaying) break
                delay(((next - position) / state.playbackSpeed).toLong().coerceIn(10, 250))
            }
        }
    }

    val hasLiveSession: Boolean get() = _uiState.value.sessionActive
    val subtitlePickerActive: Boolean get() = subtitlePickerItem != null

    fun setMenuRightCollapsed(collapsed: Boolean) {
        if (_uiState.value.isLocked) return
        sessionScope.launch {
            try { settingsRepository.setPlayerMenuRightCollapsed(collapsed) }
            catch (_: IOException) { _uiState.update { it.copy(playerSettingsFailed = true) } }
        }
    }

    fun onPlayerSettingsNoticeShown() { _uiState.update { it.copy(playerSettingsFailed = false) } }

    private fun startCallMonitor() {
        if (callPolicy.ignore) return
        callMonitor.start(onCall = { active ->
            applyCallCommand(callPolicy.onCall(active, pipPlayWhenReady || resumeAfterWindowStop == true))
            if (!active && prepareJob?.isActive != true && playerManager.currentPlayer != null) callManualPlayIntent = null
            if (!active && !hasLiveSession) callMonitor.stop()
        }, onNoisy = { cancelCallResume() })
    }

    private fun applyCallCommand(command: CallInterruptionPolicy.Command) {
        _uiState.update { it.copy(callPaused = callPolicy.resumePending) }
        when (command) {
            CallInterruptionPolicy.Command.PAUSE -> playerManager.pause()
            CallInterruptionPolicy.Command.RESUME -> {
                if (hasLiveSession && playerManager.currentPlayer != null) playerManager.play()
                else if (resumeAfterWindowStop != null) resumeAfterWindowStop = true
            }
            CallInterruptionPolicy.Command.NONE -> Unit
        }
    }

    private fun cancelCallResume(playing: Boolean = false) {
        if (callPolicy.active || callManualPlayIntent != null || resumeAfterWindowStop != null) callManualPlayIntent = playing
        if (callPolicy.active || resumeAfterWindowStop != null) resumeAfterWindowStop = false
        callPolicy.onManualTransport()
        _uiState.update { it.copy(callPaused = false) }
    }

    fun setAutoBackgroundAudio(enabled: Boolean) {
        if (_uiState.value.isLocked) return
        sessionScope.launch {
            try { settingsRepository.setAutoBackgroundAudio(enabled) }
            catch (_: IOException) { _uiState.update { it.copy(backgroundError = true) } }
        }
    }

    fun requestBackground(audioOnly: Boolean): Boolean {
        if (!hasLiveSession || _uiState.value.videoPath.isBlank()) return false
        if (!_uiState.value.backgroundServiceHeld) {
            backgroundGeneration++
            val state = _uiState.value
            if (!needsResumeLookup) saveResume(state, playerManager.getCurrentPosition(), normalizedDuration())
        }
        _uiState.update { it.copy(backgroundServiceHeld = true, backgroundError = false) }
        try {
            ContextCompat.startForegroundService(context,
                Intent(context, BackgroundPlaybackService::class.java)
                    .setAction(BackgroundPlaybackService.RETAIN)
                    .putExtra(BackgroundPlaybackService.GENERATION, backgroundGeneration))
        } catch (_: IllegalStateException) {
            backgroundStartFailed()
            return false
        } catch (_: SecurityException) {
            backgroundStartFailed()
            return false
        }
        setBackgroundAudio(audioOnly)
        return true
    }

    private fun saveResume(state: PlayerUiState, position: Long, duration: Long) {
        sessionScope.launch {
            try {
                playbackRepository.savePosition(state.videoId, state.videoPath, position, duration)
            } catch (_: IOException) {
                android.util.Log.w("PlayerSession", "Resume write failed")
            } catch (_: SQLException) {
                android.util.Log.w("PlayerSession", "Resume write failed")
            }
        }
    }

    private fun backgroundStartFailed() {
        backgroundGeneration++
        _uiState.update { it.copy(backgroundServiceHeld = false, backgroundAudio = false, backgroundError = true) }
        playerManager.setAudioOnly(false)
    }

    private fun warmCapture(path: String) {
        captureWarmup?.cancel()
        captureWarmup = sessionScope.launch { frameCapturer.prepare(path) }
    }

    private fun releaseCapture() {
        captureWarmup?.cancel()
        sessionScope.launch(Dispatchers.IO) { frameCapturer.release() }
    }

    private fun setBackgroundAudio(audioOnly: Boolean) {
        playerManager.setAudioOnly(audioOnly)
        _uiState.update { it.copy(backgroundAudio = audioOnly) }
        if (audioOnly) {
            subtitleTicker?.cancel()
            releaseCapture()
        } else refreshSubtitleFrame()
    }

    fun returnToForeground() {
        if (_uiState.value.backgroundServiceHeld || _uiState.value.backgroundAudio) {
            backgroundGeneration++
            _uiState.update { it.copy(backgroundServiceHeld = false, backgroundAudio = false) }
            playerManager.setAudioOnly(false)
            context.stopService(Intent(context, BackgroundPlaybackService::class.java))
            val path = _uiState.value.videoPath
            if (path.isNotBlank()) warmCapture(path)
            refreshSubtitleFrame()
        }
    }

    fun onWindowStopped() {
        val state = _uiState.value
        if (BackgroundPlaybackPolicy.retainAfterStop(state.backgroundServiceHeld, state.backgroundAudio,
                state.autoBackgroundAudio, pipPlayWhenReady)) {
            _uiState.update { it.copy(isInPip = false) }
            subtitleNeedsRecheck = true
            setBackgroundAudio(true)
            return
        }
        onStop()
    }

    fun onBackgroundNoticeShown() { _uiState.update { it.copy(backgroundError = false) } }

    fun stopSession() {
        callPolicy.onManualTransport()
        onStop()
        callMonitor.stop()
        callPolicy.reset()
        resumeAfterWindowStop = null
        callManualPlayIntent = null
        _uiState.update { it.copy(closePlayerRequested = true, callPaused = false) }
    }

    fun setAutoPip(enabled: Boolean) {
        if (_uiState.value.isLocked) return
        sessionScope.launch {
            try { settingsRepository.setAutoPip(enabled) }
            catch (_: IOException) { _uiState.update { it.copy(pipSettingsFailed = true) } }
        }
    }

    fun onPipNoticeShown() { _uiState.update { it.copy(pipSettingsFailed = false) } }

    fun onPipModeChanged(inPip: Boolean) {
        if (inPip && _uiState.value.backgroundAudio) setBackgroundAudio(false)
        _uiState.update { it.copy(isInPip = inPip, seekPreviewMs = null) }
    }

    fun togglePipPlayback() {
        if (pipPlayWhenReady) pause() else play()
    }

    val pipPlayWhenReady: Boolean get() = playerManager.intendsToPlay() || callPolicy.resumePending

    fun setAbStart() {
        if (_uiState.value.isLocked) return
        _uiState.update { it.copy(abInvalidEnd = false) }
        playerManager.setAbStart()
    }

    fun setAbEnd() {
        if (_uiState.value.isLocked) return
        val valid = playerManager.setAbEnd()
        _uiState.update { it.copy(abInvalidEnd = !valid) }
    }

    fun clearAb() {
        if (_uiState.value.isLocked) return
        playerManager.clearAb()
        _uiState.update { it.copy(abInvalidEnd = false) }
    }

    fun toggleAb() {
        if (!_uiState.value.isLocked) playerManager.toggleAb()
    }

    fun resumeAfterPopup(itemId: Long) {
        val state = _uiState.value
        if (state.audioItemId == itemId && !state.isLocked) {
            cancelCallResume(playing = true)
            playerManager.playIfPaused()
        }
    }

    fun play() {
        cancelCallResume(playing = true)
        if (_uiState.value.playerState == PlayerState.Ended) {
            beginTodayItem()
            playerManager.seekTo(0L)
        }
        playerManager.play()
    }

    fun pause() {
        cancelCallResume()
        playerManager.pause()
    }

    fun togglePlayPause() {
        if (_uiState.value.isPlaying) pause() else play()
    }

    fun seekTo(positionMs: Long) {
        if (_uiState.value.isLocked || _uiState.value.isInPip) return
        playerManager.seekTo(positionMs)
        _uiState.update { it.copy(currentPositionMs = positionMs.coerceAtLeast(0L)) }
    }

    /**
     * Tombol PREVIOUS (Milestone 10): pindah ke video sebelumnya di
     * antrean konteks. Di awal antrean, PREVIOUS mengulang video dari
     * awal (perilaku lamanya sejak Milestone 1).
     */
    fun onPrevious() {
        if (_uiState.value.isLocked || _uiState.value.isInPip) return
        if (queueIndex > 0) {
            playQueueItem(queueIndex - 1)
        } else {
            seekTo(0L)
            play()
        }
    }

    /**
     * Tombol NEXT (Milestone 10): pindah ke video berikutnya di
     * antrean. Perilakunya mengikuti mode putar — LOOP_ALL membungkus
     * ke awal, SHUFFLE melompat acak; mode lain berhenti di ujung.
     */
    fun onNext() {
        if (_uiState.value.isLocked || _uiState.value.isInPip) return
        when (_uiState.value.playbackMode) {
            PlaybackMode.LOOP_ALL -> advanceWrapped()
            PlaybackMode.SHUFFLE -> advanceShuffle()
            else -> if (queueIndex < queue.lastIndex) playQueueItem(queueIndex + 1)
        }
    }

    /**
     * Pindah ke item antrean pada [index]: posisi video yang
     * ditinggalkan disimpan dulu, lalu video tujuan disiapkan dari
     * posisi terakhirnya (resume Milestone 2 berlaku per video).
     */
    private fun playQueueItem(index: Int) {
        val item = queue.getOrNull(index) ?: return
        finishTodayItem()
        beginTodayItem()
        val leaving = _uiState.value
        if (!needsResumeLookup && leaving.videoId.isNotBlank() && leaving.videoPath.isNotBlank()) {
            val leavingPosition = playerManager.getCurrentPosition()
            saveResume(leaving, leavingPosition, normalizedDuration())
        }
        queueIndex = index
        callManualPlayIntent = null
        initializedPath = item.path
        prepareJob?.cancel()
        val itemId = leaving.audioItemId + 1
        needsResumeLookup = true
        val newId = FileUtils.generateVideoId(item.path)
        _uiState.update {
            it.copy(
                videoPath = item.path,
                videoId = newId,
                audioItemId = itemId,
                audioTracks = null,
                audioTrackRestored = false,
                subtitle = PlayerSubtitleState(),
                subtitleNotice = null,
                videoTitle = item.title,
                playerState = PlayerState.Loading,
                currentPositionMs = 0L,
                durationMs = 0L,
                hasNext = computeHasNext(index, it.playbackMode),
                hasPrevious = index > 0,
                seekPreviewMs = null,
                captureResult = null
            )
        }
        startSubtitleItem()
        prepareJob = sessionScope.launch {
            // Sama seperti initPlayer: resume tujuan disaring terhadap
            // durasinya supaya video yang berhenti mepet ujung bisa
            // diputar lagi dari awal lewat tombol PREVIOUS.
            val lastPosition = playbackRepository.sanitizeResumePosition(
                playbackRepository.getLastPosition(newId), item.durationMs
            )
            _uiState.update { it.copy(currentPositionMs = lastPosition) }
            prepareWithAudioPreferences(item.path, newId, lastPosition, itemId)
            playerManager.setSpeed(_uiState.value.playbackSpeed)
            playerManager.setMuted(_uiState.value.isMuted)
            applyRepeatMode()
        }
    }

    // ---- Gesture (Milestone 5) ----

    /**
     * Maju satu langkah seek. Durasinya dari SeekConfig pengguna
     * (tab Tombol di Kustomisasi; bawaan 10 detik) — maju dan mundur
     * diatur terpisah.
     */
    fun seekForward() {
        if (_uiState.value.isLocked || _uiState.value.isInPip) return
        val state = _uiState.value
        val target = state.currentPositionMs + state.playerUiConfig.seekConfig.forwardMs
        seekTo(if (state.durationMs > 0) target.coerceAtMost(state.durationMs) else target)
    }

    /** Mundur satu langkah seek (durasi SeekConfig, terpisah dari maju). */
    fun seekBackward() {
        if (_uiState.value.isLocked || _uiState.value.isInPip) return
        val state = _uiState.value
        seekTo(state.currentPositionMs - state.playerUiConfig.seekConfig.backwardMs)
    }

    /** Tombol bisu: bisukan / kembalikan suara di level player. */
    fun toggleMute() {
        val muted = !_uiState.value.isMuted
        playerManager.setMuted(muted)
        _uiState.update { it.copy(isMuted = muted) }
    }

    /**
     * Tombol kunci kontrol (fitur LOCK, Veo 2026-11-07): mengunci /
     * membuka kunci sentuhan player. Pemutaran tidak terpengaruh;
     * yang berubah hanya lapisan interaksi di PlayerScreen.
     */
    fun toggleLock() {
        _uiState.update { it.copy(isLocked = !it.isLocked) }
    }

    // ---- Mode putar (menu titik tiga, Veo 2026-11-07) ----

    /**
     * Ganti mode putar dari menu titik tiga. SINGLE_LOOP menerapkan
     * repeat bawaan ExoPlayer saat itu juga; mode lain mematikannya.
     * hasNext ikut dihitung ulang karena mode memutar (LOOP_ALL /
     * SHUFFLE) selalu punya video berikutnya selama antrean > 1.
     */
    fun setPlaybackMode(mode: PlaybackMode) {
        _uiState.update {
            it.copy(playbackMode = mode, hasNext = computeHasNext(queueIndex, mode))
        }
        applyRepeatMode()
    }

    /** Terapkan repeat ExoPlayer sesuai mode berjalan (pola setMuted: ulang sesudah prepare). */
    private fun applyRepeatMode() {
        playerManager.setRepeatOne(
            _uiState.value.playbackMode == PlaybackMode.SINGLE_LOOP
        )
    }

    /** NEXT aktif untuk [index] pada [mode]: mode memutar tak pernah mentok di ujung antrean. */
    private fun computeHasNext(index: Int, mode: PlaybackMode): Boolean =
        when (mode) {
            PlaybackMode.LOOP_ALL, PlaybackMode.SHUFFLE -> queue.size > 1
            else -> index < queue.lastIndex
        }

    /** Video berakhir: lanjut sesuai mode putar. */
    private fun onPlaybackEnded() {
        if (playerManager.repeatAbAtEnd()) return
        when (_uiState.value.playbackMode) {
            PlaybackMode.LOOP_ALL -> advanceWrapped()
            PlaybackMode.SHUFFLE -> advanceShuffle()
            // Repeat ExoPlayer menangani mode ini; STATE_ENDED tidak terpicu.
            PlaybackMode.SINGLE_LOOP -> Unit
            PlaybackMode.SINGLE_PLAY -> {
                if (_uiState.value.backgroundServiceHeld) stopSession()
                else _uiState.update { it.copy(closePlayerRequested = true) }
            }
        }
    }

    /** Maju satu langkah membungkus ke awal antrean (LOOP_ALL); antrean tunggal = putar ulang. */
    private fun advanceWrapped() {
        if (queue.size <= 1) {
            beginTodayItem()
            seekTo(0L)
            play()
        } else {
            playQueueItem(if (queueIndex < queue.lastIndex) queueIndex + 1 else 0)
        }
    }

    /** Maju ke video acak selain yang sedang diputar (SHUFFLE); antrean tunggal = putar ulang. */
    private fun advanceShuffle() {
        if (queue.size <= 1) {
            beginTodayItem()
            seekTo(0L)
            play()
        } else {
            val candidates = queue.indices.filter { it != queueIndex }
            playQueueItem(candidates.random())
        }
    }

    /**
     * Terapkan level kecerahan baru dari gesture (diteruskan
     * PlayerActivity ke window). Ini SATU-SATUNYA jalan kecerahan
     * window diubah aplikasi — tidak ada penerapan otomatis.
     */
    fun adjustBrightness(level: Float) {
        _uiState.update {
            it.copy(
                brightnessLevel = level.coerceIn(0f, 1f),
                brightnessOverrideActive = true
            )
        }
    }

    /** Terapkan level volume baru (diteruskan PlayerActivity ke AudioManager). */
    fun adjustVolume(level: Float) {
        _uiState.update { it.copy(volumeLevel = level.coerceIn(0f, 1f)) }
    }

    /**
     * Tangkap frame video pada posisi putar sekarang dan simpan ke
     * galeri (Milestone 6). Frame mentah dari decoder lewat
     * MediaMetadataRetriever — bukan screenshot. Hasilnya masuk
     * uiState.captureResult untuk ditampilkan sebagai lencana ikon.
     */
    fun captureFrame() {
        if (_uiState.value.isInPip || _uiState.value.backgroundAudio || _uiState.value.isLocked) return
        val state = _uiState.value
        if (state.videoPath.isBlank()) return
        val positionMs = playerManager.getCurrentPosition()
        sessionScope.launch {
            val captureResult = frameCapturer.captureFrame(state.videoPath, positionMs).fold(
                onSuccess = { bitmap ->
                    frameCapturer.saveFrameToGallery(bitmap, state.videoTitle).fold(
                        onSuccess = { uri -> CaptureResult.Success(uri) },
                        onFailure = { error ->
                            CaptureResult.Error(error.message ?: "Gagal menyimpan frame")
                        }
                    )
                },
                onFailure = { error ->
                    CaptureResult.Error(error.message ?: "Gagal menangkap frame")
                }
            )
            _uiState.update { if (it.audioItemId == state.audioItemId && it.sessionActive) it.copy(captureResult = captureResult) else it }
            if (_uiState.value.backgroundAudio || !hasLiveSession) releaseCapture()
        }
    }

    /** Dipanggil PlayerScreen setelah lencana capture selesai tampil. */
    fun onCaptureResultConsumed() {
        _uiState.update { it.copy(captureResult = null) }
    }

    /**
     * Sinkronisasi level awal dari sistem, dipanggil PlayerActivity
     * sebelum konten digambar dan saat kembali ke layar.
     */
    fun syncSystemLevels(brightness: Float, volume: Float) {
        _uiState.update {
            it.copy(
                brightnessLevel = brightness.coerceIn(0f, 1f),
                volumeLevel = volume.coerceIn(0f, 1f)
            )
        }
    }

    /** Pratinjau posisi selama gesture seek — belum seek beneran. */
    fun onSeekPreview(previewMs: Long) {
        val duration = _uiState.value.durationMs
        val coerced = if (duration > 0) {
            previewMs.coerceIn(0L, duration)
        } else {
            previewMs.coerceAtLeast(0L)
        }
        _uiState.update { it.copy(seekPreviewMs = coerced) }
    }

    /** Jari dilepas saat gesture seek: loncat ke posisi pratinjau. */
    fun commitSeekPreview() {
        val preview = _uiState.value.seekPreviewMs ?: return
        _uiState.update { it.copy(seekPreviewMs = null) }
        seekTo(preview)
    }

    /** Gesture seek batal (mis. sentuhan terputus): buang pratinjau. */
    fun clearSeekPreview() {
        if (_uiState.value.seekPreviewMs != null) {
            _uiState.update { it.copy(seekPreviewMs = null) }
        }
    }

    /** Tombol kecepatan: bersiklus 0.5 → 0.75 → 1.0 → 1.25 → 1.5 → 2.0 → 0.5. */
    fun cycleSpeed() {
        val speeds = Constants.SPEED_LEVELS
        val currentIndex = speeds.indexOf(_uiState.value.playbackSpeed)
        val next = speeds[(currentIndex + 1) % speeds.size]
        playerManager.setSpeed(next)
        _uiState.update { it.copy(playbackSpeed = next) }
        refreshSubtitleFrame()
    }

    /**
     * Atur kecepatan putar langsung (RP5 hold-speed): dipakai gesture
     * tekan-tahan. Nilai dijepit ke rentang daftar level (0.5–2.0).
     * Tidak seperti cycleSpeed, tidak memutar daftar.
     */
    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(
            Constants.SPEED_LEVELS.first(), Constants.SPEED_LEVELS.last()
        )
        playerManager.setSpeed(clamped)
        _uiState.update { it.copy(playbackSpeed = clamped) }
        refreshSubtitleFrame()
    }

    /** Ubah mode permukaan video selama sesi ini. */
    fun toggleScreenRatio() {
        _uiState.update { state ->
            if (state.isLocked) return@update state
            val mode = when (state.screenRatioMode) {
                ScreenRatioMode.FIT -> ScreenRatioMode.FILL
                ScreenRatioMode.FILL -> ScreenRatioMode.FIT
            }
            state.copy(screenRatioMode = mode)
        }
    }

    /** Siklus mode orientasi AUTO → LANDSCAPE → PORTRAIT → AUTO (Bagian 10F). */
    fun cycleOrientationMode() {
        _uiState.update {
            val next = when (it.orientationMode) {
                OrientationMode.AUTO -> OrientationMode.LANDSCAPE
                OrientationMode.LANDSCAPE -> OrientationMode.PORTRAIT
                OrientationMode.PORTRAIT -> OrientationMode.AUTO
            }
            it.copy(orientationMode = next)
        }
        // Penyimpanan ke DataStore (PREF_ORIENTATION_MODE) menyusul bersama
        // SettingsRepository; di Milestone 1 mode hidup di state saja.
    }

    /** Status kunci rotasi HP, dibaca PlayerActivity dari Settings.System. */
    fun setSystemAutoRotate(enabled: Boolean) {
        _uiState.update { it.copy(systemAutoRotate = enabled) }
    }

    /**
     * Dipanggil PlayerActivity.onStop() (Blueprint Bagian 10A):
     * catat posisi terakhir, simpan ke database (Milestone 2),
     * hentikan ticker, release player.
     *
     * Simpan snapshot sebelum melepas manager; layanan dan Activity boleh
     * meminta Stop yang sama tanpa menggandakan teardown.
     */
    fun onStop() {
        finishTodayItem()
        if (!hasLiveSession && playerManager.isReleased && prepareJob?.isActive != true) return
        if (callPolicy.active) resumeAfterWindowStop = callManualPlayIntent ?: (pipPlayWhenReady || prepareJob?.isActive == true)
        else callMonitor.stop()
        backgroundGeneration++
        _uiState.update { it.copy(backgroundServiceHeld = false, backgroundAudio = false, sessionActive = false) }
        context.stopService(Intent(context, BackgroundPlaybackService::class.java))
        val state = _uiState.value
        val savedDuration = normalizedDuration()
        val preparing = prepareJob?.isActive == true
        val pickerPosition = if (subtitlePickerItem == state.audioItemId) {
            playerManager.getSubtitlePosition(state.audioItemId)
        } else null
        if (pickerPosition != null) playAfterSubtitlePicker = playerManager.intendsToPlay()
        subtitleNeedsRecheck = true
        subtitleTicker?.cancel()
        prepareJob?.cancel()
        val position = pickerPosition ?: if (preparing) state.currentPositionMs else playerManager.getCurrentPosition()
        _uiState.update {
            it.copy(currentPositionMs = position, audioTracks = null, subtitle = it.subtitle.copy(cues = emptyList()))
        }
        if (!preparing && state.videoId.isNotBlank() && state.videoPath.isNotBlank()) {
            saveResume(state, position, savedDuration)
        }
        positionTicker?.cancel()
        positionTicker = null
        playerManager.release()
        releaseCapture()
        appAudio.setVideoSessionActive(false)
        _uiState.update { it.copy(isPlaying = false) }
    }

    private fun onPlayerEvent(event: PlayerEvent) {
        when (event) {
            is PlayerEvent.AbRepeatChanged -> _uiState.update { it.copy(abRange = event.range, abInvalidEnd = false) }
            is PlayerEvent.PlaybackStateChanged -> {
                val newState = when (event.playbackState) {
                    Player.STATE_IDLE -> PlayerState.Idle
                    Player.STATE_BUFFERING -> PlayerState.Loading
                    Player.STATE_READY ->
                        if (_uiState.value.isPlaying) PlayerState.Playing else PlayerState.Paused
                    Player.STATE_ENDED -> PlayerState.Ended
                    else -> _uiState.value.playerState
                }
                _uiState.update {
                    it.copy(
                        playerState = newState,
                        durationMs = normalizedDuration()
                    )
                }
                // Video habis → lanjut sesuai mode putar (menu titik
                // tiga): membungkus / acak / tutup player; SINGLE_LOOP
                // ditangani repeat ExoPlayer sebelum sampai sini.
                if (event.playbackState == Player.STATE_ENDED && playerManager.matchesItem(_uiState.value.audioItemId) && playerManager.hasEnded()) {
                    observeTodayCompletion(ended = true)
                    finishTodayItem()
                    onPlaybackEnded()
                }
            }
            is PlayerEvent.IsPlayingChanged -> {
                if (event.isPlaying && !needsResumeLookup && playerManager.matchesItem(_uiState.value.audioItemId)) todayCycle.playbackObserved()
                _uiState.update {
                    val state = when {
                        event.isPlaying -> PlayerState.Playing
                        it.playerState == PlayerState.Playing -> PlayerState.Paused
                        else -> it.playerState
                    }
                    it.copy(isPlaying = event.isPlaying, playerState = state)
                }
                refreshSubtitleFrame()
            }
            is PlayerEvent.Error -> {
                _uiState.update {
                    it.copy(playerState = PlayerState.Error(event.message), isPlaying = false)
                }
            }
            is PlayerEvent.AudioTracksChanged -> {
                _uiState.update {
                    if (it.audioItemId == event.itemId) it.copy(audioTracks = event.tracks) else it
                }
            }
            is PlayerEvent.AudioTrackRestored -> {
                _uiState.update {
                    if (it.audioItemId == event.itemId) it.copy(audioTrackRestored = true) else it
                }
            }
            is PlayerEvent.VideoSizeChanged -> {
                val size = event.videoSize
                val ratio = if (size.height > 0) {
                    (size.width * size.pixelWidthHeightRatio) / size.height
                } else {
                    null
                }
                _uiState.update { it.copy(videoAspectRatio = ratio) }
            }
            is PlayerEvent.PositionDiscontinuity -> {
                if (event.reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION && playerManager.matchesMedia(event.oldMediaId) && playerManager.matchesMedia(event.newMediaId) && !needsResumeLookup && !_uiState.value.abRange.enabled) {
                    observeTodayCompletion(ended = true)
                    finishTodayItem()
                    beginTodayItem(continuingPlayback = playerManager.isPlaying())
                } else if (event.reason == Player.DISCONTINUITY_REASON_SEEK && !needsResumeLookup && playerManager.matchesItem(_uiState.value.audioItemId) && playerManager.matchesMedia(event.newMediaId)) {
                    todayCycle.playbackObserved()
                    observeTodayCompletion()
                }
                _uiState.update { it.copy(currentPositionMs = playerManager.getCurrentPosition()) }
                refreshSubtitleFrame()
            }
        }
    }

    private fun startPositionTicker() {
        positionTicker?.cancel()
        positionTicker = sessionScope.launch {
            var lastPipSave = android.os.SystemClock.elapsedRealtime()
            while (isActive) {
                _uiState.update {
                    it.copy(
                        currentPositionMs = playerManager.getCurrentPosition(),
                        durationMs = normalizedDuration()
                    )
                }
                if (_uiState.value.isPlaying && !needsResumeLookup && playerManager.matchesItem(_uiState.value.audioItemId)) todayCycle.playbackObserved()
                observeTodayCompletion()
                val now = android.os.SystemClock.elapsedRealtime()
                val state = _uiState.value
                if ((state.isInPip || state.backgroundServiceHeld) && !needsResumeLookup && now - lastPipSave >= 10_000) {
                    lastPipSave = now
                    try {
                        playbackRepository.savePosition(state.videoId, state.videoPath,
                            state.currentPositionMs, state.durationMs)
                    } catch (_: IOException) {
                        android.util.Log.w("PlayerSession", "Periodic resume write failed")
                    } catch (_: SQLException) {
                        android.util.Log.w("PlayerSession", "Periodic resume write failed")
                    }
                }
                delay(500)
            }
        }
    }

    /** `C.TIME_UNSET` dan nilai negatif dinormalisasi menjadi 0. */
    private fun normalizedDuration(): Long {
        val duration = playerManager.getDuration()
        return if (duration == C.TIME_UNSET || duration < 0) 0L else duration
    }
}
