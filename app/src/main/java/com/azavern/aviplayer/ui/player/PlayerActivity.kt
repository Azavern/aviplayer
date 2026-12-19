package com.azavern.aviplayer.ui.player

import android.content.res.Configuration
import androidx.lifecycle.Lifecycle
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import kotlin.math.roundToInt
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azavern.aviplayer.data.model.OrientationMode
import com.azavern.aviplayer.ui.player.components.PlayerScreen
import com.azavern.aviplayer.ui.player.components.subtitleFailureText
import com.azavern.aviplayer.ui.theme.AppTheme
import com.azavern.aviplayer.utils.Constants
import dagger.hilt.android.AndroidEntryPoint

/**
 * Layar pemutar video (Blueprint Milestone 1, Bagian 6 & 10F).
 *
 * Menerima path video dari Intent ([Constants.KEY_VIDEO_PATH]),
 * menerapkan orientasi runtime dari state (BUKAN kunci Manifest),
 * immersive + keep screen on, dan meneruskan lifecycle ke pemilik sesi.
 */
@AndroidEntryPoint
class PlayerActivity : ComponentActivity() {

    private val playerViewModel: PlayerViewModel by viewModels()
    private val viewModel get() = playerViewModel.session

    private var dismissPlayerPopups: (() -> Unit)? = null
    private lateinit var pip: PlayerPipController

    private val subtitlePicker = registerForActivityResult(object : ActivityResultContracts.OpenDocument() {
        override fun createIntent(context: Context, input: Array<String>): Intent =
            super.createIntent(context, input).putExtra(Intent.EXTRA_LOCAL_ONLY, true)
    }, { uri -> viewModel.onSubtitlePicked(uri) })

    private val subtitleFolderPicker = registerForActivityResult(object : ActivityResultContracts.OpenDocumentTree() {
        override fun createIntent(context: Context, input: android.net.Uri?): Intent =
            super.createIntent(context, input).apply {
                flags = (flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION.inv()) or
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            }
    }, { uri -> viewModel.onSubtitleFolderPicked(uri) })

    private val audioManager: AudioManager by lazy {
        getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        pip = PlayerPipController(this, {
            dismissPlayerPopups?.invoke()
            viewModel.onPipModeChanged(true)
        }, viewModel::togglePipPlayback, {
            viewModel.onPipModeChanged(false)
            viewModel.returnToForeground()
        })
        pip.register()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        enterImmersiveMode()

        if (savedInstanceState == null || !viewModel.hasLiveSession) loadVideoIntent(intent)
        viewModel.setSystemAutoRotate(readSystemAutoRotate())
        viewModel.syncSystemLevels(readEffectiveBrightness(), readVolumeFraction())

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            AppTheme(themeConfig = uiState.themeConfig) {
                LaunchedEffect(uiState.isPlaying, uiState.playerState, uiState.autoPip, uiState.videoAspectRatio, uiState.backgroundAudio) {
                    pip.update(ratio = uiState.videoAspectRatio, isPlaying = viewModel.pipPlayWhenReady, autoEnter = uiState.autoPip && uiState.isPlaying && !uiState.backgroundAudio)
                }
                LaunchedEffect(uiState.playerSettingsFailed) {
                    if (uiState.playerSettingsFailed) {
                        Toast.makeText(this@PlayerActivity, com.azavern.aviplayer.R.string.general_settings_failed, Toast.LENGTH_LONG).show()
                        viewModel.onPlayerSettingsNoticeShown()
                    }
                }
                LaunchedEffect(uiState.backgroundError) {
                    if (uiState.backgroundError) {
                        Toast.makeText(this@PlayerActivity, com.azavern.aviplayer.R.string.player_background_failed, Toast.LENGTH_LONG).show()
                        viewModel.onBackgroundNoticeShown()
                    }
                }
                LaunchedEffect(uiState.pipSettingsFailed) {
                    if (uiState.pipSettingsFailed) {
                        Toast.makeText(this@PlayerActivity, com.azavern.aviplayer.R.string.player_pip_settings_failed, Toast.LENGTH_LONG).show()
                        viewModel.onPipNoticeShown()
                    }
                }
                LaunchedEffect(uiState.subtitleNotice) {
                    val failure = uiState.subtitleNotice ?: return@LaunchedEffect
                    Toast.makeText(this@PlayerActivity, subtitleFailureText(failure), Toast.LENGTH_LONG).show()
                    viewModel.onSubtitleNoticeShown()
                }
                // Orientasi adalah state runtime (Bagian 10F): terapkan setiap berubah.
                // Mode sensor (bukan FULL_USER) supaya arah layar membaca
                // gerak perangkat terlepas dari kunci rotasi HP: mode
                // LANDSCAPE membalik antara landscape normal dan reverse
                // landscape mengikuti pegangan (kepala HP di kiri/kanan).
                LaunchedEffect(uiState.orientationMode, uiState.isInPip) {
                    requestedOrientation = if (uiState.isInPip) ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED else when (uiState.orientationMode) {
                        OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
                        OrientationMode.LANDSCAPE ->
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }
                }

                // Mode SINGLE_PLAY (menu titik tiga): video berakhir
                // → ViewModel meminta tutup; Activity yang menutup.
                LaunchedEffect(uiState.closePlayerRequested) {
                    if (uiState.closePlayerRequested) finish()
                }

                // Gesture Milestone 5: volume di state diterapkan ke
                // AudioManager di sini; ViewModel tidak menyentuh sistem.
                // Kecerahan HANYA diterapkan bila pengguna mengubahnya
                // lewat gesture (brightnessOverrideActive) — penerapan
                // otomatis saat mulai diputar dihapus atas perintah Veo
                // 2026-11-04 karena membuat kecerahan melonjak sendiri.
                LaunchedEffect(uiState.brightnessLevel, uiState.brightnessOverrideActive) {
                    val level = uiState.brightnessLevel
                    if (uiState.brightnessOverrideActive && level >= 0f) {
                        val attrs = window.attributes
                        if (attrs.screenBrightness != level) {
                            attrs.screenBrightness = level
                            window.attributes = attrs
                        }
                    }
                }
                LaunchedEffect(uiState.volumeLevel) {
                    val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                    val target = (uiState.volumeLevel * max).roundToInt().coerceIn(0, max)
                    if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) != target) {
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                    }
                }

                PlayerScreen(
                    uiState = uiState,
                    player = viewModel.player,
                    onPreviousClick = viewModel::onPrevious,
                    onNextClick = viewModel::onNext,
                    onPlayPauseClick = viewModel::togglePlayPause,
                    onSeekTo = viewModel::seekTo,
                    onRotateClick = viewModel::cycleOrientationMode,
                    onScreenRatioClick = viewModel::toggleScreenRatio,
                    onBackClick = { viewModel.stopSession(); finish() },
                    onSpeedClick = viewModel::cycleSpeed,
                    onSetPlaybackSpeed = viewModel::setPlaybackSpeed,
                    onBrightnessChange = viewModel::adjustBrightness,
                    onVolumeChange = viewModel::adjustVolume,
                    onSeekPreview = viewModel::onSeekPreview,
                    onSeekCommit = viewModel::commitSeekPreview,
                    onSeekClear = viewModel::clearSeekPreview,
                    onGestureSeekForward = viewModel::seekForward,
                    onGestureSeekBackward = viewModel::seekBackward,
                    onTogglePlayPause = viewModel::togglePlayPause,
                    onCaptureClick = viewModel::captureFrame,
                    onCaptureResultConsumed = viewModel::onCaptureResultConsumed,
                    onMuteClick = viewModel::toggleMute,
                    onLockClick = viewModel::toggleLock,
                    onPlaybackModeSelected = viewModel::setPlaybackMode,
                    onAudioTrackSelected = viewModel::selectAudioTrack,
                    onChooseSubtitle = ::openSubtitlePicker,
                    onDisableSubtitle = viewModel::disableSubtitle,
                    onAddSubtitleFolder = ::openSubtitleFolderPicker,
                    onRemoveSubtitleFolder = viewModel::removeSubtitleFolder,
                    onSubtitleMenuOpened = viewModel::onSubtitleMenuOpened,
                    onSavedSubtitleSelected = viewModel::selectSavedSubtitle,
                    onSubtitleOutlineChanged = viewModel::setSubtitleOutline,
                    onResumeAfterPopup = viewModel::resumeAfterPopup,
                    onSetAbStart = viewModel::setAbStart,
                    onSetAbEnd = viewModel::setAbEnd,
                    onToggleAb = viewModel::toggleAb,
                    onClearAb = viewModel::clearAb,
                    pipSupported = pip.supported,
                    onEnterPip = ::enterPip,
                    onAutoPipChanged = viewModel::setAutoPip,
                    onEnterBackgroundAudio = ::enterBackgroundAudio,
                    onAutoBackgroundChanged = viewModel::setAutoBackgroundAudio,
                    onMenuRightCollapsedChanged = viewModel::setMenuRightCollapsed,
                    onVideoBounds = { pip.update(bounds = it) },
                    onPopupHostReady = { dismissPlayerPopups = it }
                )
            }
        }
    }

    private fun loadVideoIntent(source: Intent) {
        if (source.getBooleanExtra(Constants.KEY_RESUME_SESSION, false)) {
            if (!viewModel.hasLiveSession) { finish(); return }
            viewModel.returnToForeground()
            return
        }
        viewModel.initPlayer(
            source.getStringExtra(Constants.KEY_VIDEO_PATH).orEmpty(),
            source.getStringExtra(Constants.KEY_VIDEO_ID).orEmpty(),
            source.getStringExtra(Constants.KEY_VIDEO_TITLE).orEmpty(),
            source.getStringArrayListExtra(Constants.KEY_QUEUE_PATHS).orEmpty(),
            source.getStringArrayListExtra(Constants.KEY_QUEUE_TITLES).orEmpty(),
            source.getLongArrayExtra(Constants.KEY_QUEUE_DURATIONS)?.toList().orEmpty()
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        dismissPlayerPopups?.invoke()
        if (!intent.getBooleanExtra(Constants.KEY_RESUME_SESSION, false)) viewModel.onStop()
        setIntent(intent)
        loadVideoIntent(intent)
        viewModel.onPipModeChanged(isInPictureInPictureMode)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val state = viewModel.uiState.value
        if (state.backgroundAudio || viewModel.subtitlePickerActive) {
            pip.update(autoEnter = false)
            return
        }
        retainAutomaticAudio()
        pip.onUserLeave()
    }

    private fun retainAutomaticAudio() {
        val state = viewModel.uiState.value
        if (!isFinishing && !state.closePlayerRequested && !viewModel.subtitlePickerActive &&
            state.autoBackgroundAudio && viewModel.pipPlayWhenReady && !state.backgroundServiceHeld) {
            viewModel.requestBackground(audioOnly = false)
        }
    }

    override fun onPictureInPictureModeChanged(inPip: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(inPip, newConfig)
        dismissPlayerPopups?.invoke()
        viewModel.onPipModeChanged(inPip)
        if (!inPip && !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) finish()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onPipModeChanged(isInPictureInPictureMode)
        if (!isInPictureInPictureMode) viewModel.returnToForeground()
        if (::pip.isInitialized) {
            val state = viewModel.uiState.value
            pip.update(isPlaying = viewModel.pipPlayWhenReady, autoEnter = state.autoPip && state.isPlaying)
        }
    }

    override fun onPause() {
        // Screen-off can skip onUserLeaveHint; reserve the service while still visible.
        retainAutomaticAudio()
        dismissPlayerPopups?.invoke()
        super.onPause()
    }

    override fun onDestroy() {
        dismissPlayerPopups = null
        if (::pip.isInitialized) pip.release()
        super.onDestroy()
    }

    private fun enterPip() {
        if (viewModel.uiState.value.autoBackgroundAudio) viewModel.requestBackground(audioOnly = false)
        pip.enter()
    }

    private fun enterBackgroundAudio() {
        if (viewModel.uiState.value.isLocked) return
        dismissPlayerPopups?.invoke()
        pip.update(autoEnter = false)
        if (viewModel.requestBackground(audioOnly = true)) moveTaskToBack(true)
    }

    private fun openSubtitlePicker() {
        if (!viewModel.beginSubtitlePicker()) return
        pip.update(autoEnter = false)
        try {
            // Providers advertise SRT/VTT with different MIME types. Validate the file after selection.
            subtitlePicker.launch(arrayOf("*/*"))
        } catch (_: ActivityNotFoundException) {
            viewModel.onSubtitlePickerUnavailable()
        } catch (_: SecurityException) {
            viewModel.onSubtitlePickerUnavailable()
        }
    }

    private fun openSubtitleFolderPicker() {
        if (!viewModel.beginSubtitlePicker()) return
        pip.update(autoEnter = false)
        try {
            subtitleFolderPicker.launch(null)
        } catch (_: ActivityNotFoundException) {
            viewModel.onSubtitlePickerUnavailable()
        } catch (_: SecurityException) {
            viewModel.onSubtitlePickerUnavailable()
        }
    }

    override fun onStart() {
        super.onStart()
        // Siapkan ulang player bila ter-release di onStop (mis. kembali dari Home).
        viewModel.onStart()
        viewModel.setSystemAutoRotate(readSystemAutoRotate())
        viewModel.syncSystemLevels(readEffectiveBrightness(), readVolumeFraction())
    }

    override fun onStop() {
        // Jendela tersembunyi: hanya sesi latar yang sudah sah boleh tetap hidup.
        viewModel.onWindowStopped()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterImmersiveMode()
    }

    /** Sembunyikan system bars; muncul sesaat saat di-swipe dari tepi. */
    private fun enterImmersiveMode() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    /** True bila kunci rotasi HP mati (Settings.System, tanpa izin khusus — Bagian 10F). */
    private fun readSystemAutoRotate(): Boolean =
        Settings.System.getInt(contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1

    /**
     * Kecerahan efektif saat ini (0f..1f): atribut window bila sudah
     * diatur aplikasi, jika tidak (-1) nilai Settings.System.
     */
    private fun readEffectiveBrightness(): Float {
        val windowBrightness = window.attributes.screenBrightness
        if (windowBrightness >= 0f) return windowBrightness
        val systemValue = Settings.System.getInt(
            contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128
        )
        return (systemValue / 255f).coerceIn(0f, 1f)
    }

    /** Volume musik saat ini sebagai fraksi 0f..1f dari maksimum. */
    private fun readVolumeFraction(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= 0) return 0f
        return audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    }
}
