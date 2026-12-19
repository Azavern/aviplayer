package com.azavern.aviplayer.ui.player.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import com.azavern.aviplayer.data.model.AudioTrackScope
import com.azavern.aviplayer.data.model.ControlSlot
import com.azavern.aviplayer.data.model.PlaybackMode
import com.azavern.aviplayer.data.model.SubtitleOutline
import com.azavern.aviplayer.player.core.PlayerState
import com.azavern.aviplayer.ui.player.CaptureResult
import com.azavern.aviplayer.ui.player.PlayerUiState
import com.azavern.aviplayer.utils.Constants
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.rememberCoroutineScope

/**
 * Layar Player — mengikuti referensi Veo (2026-11-04): permukaan video
 * memenuhi layar, bar atas dan gugus kontrol bawah MELAYANG di atasnya
 * (overlay), semua datar tanpa latar di balik tombol.
 *
 * Kontrol menyembunyikan diri (perintah Veo 2026-11-04): saat video
 * berjalan, sesudah 3 detik tanpa interaksi bar atas meluncur ke
 * atas dan gugus bawah meluncur ke bawah keluar layar. Jeda TIDAK
 * lagi memaksa kontrol tampil (RP1, perintah Veo 2026-11-13):
 * visibilitas kontrol hanya dimiliki ketuk tunggal (membalik tampil/
 * sembunyi kapan pun, lewat GestureOverlay) + sembunyi otomatis saat
 * video berjalan. Double-tap pause/skip dan drag seek tidak
 * membangunkan kontrol — ketuk tunggal sesudahnya (ketukan ketiga)
 * yang memunculkannya.
 *
 * Mode TERKUNCI (fitur LOCK, Veo 2026-11-07): semua kontrol dan
 * gesture mati. Tombol LOCK DIAM DI SLOTNYA (konsep Veo
 * 2026-11-08): wadah tempat slot LOCK berada tetap dirender,
 * tombol-tombol lain di dalamnya diganti spacer tak terlihat,
 * jadi yang tersisa hanya LOCK sebagai tombol buka kunci, persis
 * di tempatnya — tampil sebentar sesudah mengunci lalu memudar,
 * dan muncul lagi setiap layar diketuk.
 *
 * Stateless untuk state player: semua state dari [uiState], semua
 * aksi lewat callback. Visibilitas kontrol adalah state lokal layar.
 */
@Composable
fun PlayerScreen(
    uiState: PlayerUiState,
    player: ExoPlayer?,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRotateClick: () -> Unit,
    onScreenRatioClick: () -> Unit,
    onBackClick: () -> Unit,
    onSpeedClick: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSeekPreview: (Long) -> Unit,
    onSeekCommit: () -> Unit,
    onSeekClear: () -> Unit,
    onGestureSeekForward: () -> Unit,
    onGestureSeekBackward: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onCaptureClick: () -> Unit,
    onCaptureResultConsumed: () -> Unit,
    onMuteClick: () -> Unit,
    onLockClick: () -> Unit,
    onPlaybackModeSelected: (PlaybackMode) -> Unit,
    onAudioTrackSelected: (AudioTrackScope, String?) -> Unit,
    onChooseSubtitle: () -> Unit,
    onDisableSubtitle: () -> Unit,
    onAddSubtitleFolder: () -> Unit,
    onRemoveSubtitleFolder: (String) -> Unit,
    onSubtitleMenuOpened: () -> Unit,
    onSavedSubtitleSelected: (String) -> Unit,
    onSubtitleOutlineChanged: (SubtitleOutline) -> Unit,
    onResumeAfterPopup: (Long) -> Unit,
    onSetAbStart: () -> Unit, onSetAbEnd: () -> Unit, onToggleAb: () -> Unit, onClearAb: () -> Unit,
    pipSupported: Boolean, onEnterPip: () -> Unit, onAutoPipChanged: (Boolean) -> Unit,
    onEnterBackgroundAudio: () -> Unit, onAutoBackgroundChanged: (Boolean) -> Unit,
    onMenuRightCollapsedChanged: (Boolean) -> Unit,
    onVideoBounds: (android.graphics.Rect) -> Unit,
    onPopupHostReady: ((() -> Unit)?) -> Unit,
    modifier: Modifier = Modifier
) {
    // Lencana hasil capture tampil ±1,5 detik, lalu state dibersihkan
    // lewat onCaptureResultConsumed supaya tidak muncul dua kali.
    // Ikon lencana dibaca dari SALINAN hasil terakhir ini, bukan dari
    // state langsung: begitu state dibersihkan (null), animasi keluar
    // masih berjalan dan ikon centang sempat berbalik menjadi silang
    // (bug yang dilihat Veo 2026-11-08).
    var lastCaptureResult by remember { mutableStateOf<CaptureResult?>(null) }
    LaunchedEffect(uiState.captureResult) {
        if (uiState.captureResult != null) {
            lastCaptureResult = uiState.captureResult
            delay(1500)
            onCaptureResultConsumed()
        }
    }

    // ---- Sembunyi otomatis kontrol ----
    var controlsVisible by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val tapTimeout = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val popup = remember(scope, tapTimeout, uiState.audioItemId, uiState.isLocked) {
        PlayerPopupState(scope, tapTimeout)
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, popup) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) popup.reset()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            popup.reset()
        }
    }
    DisposableEffect(popup) {
        onPopupHostReady { popup.reset() }
        onDispose { onPopupHostReady(null) }
    }
    BackHandler(enabled = popup.handlesBack) { popup.back() }

    var settingsAnchor by remember { mutableStateOf(Offset.Zero) }
    val settingsTriggerFocus = remember { FocusRequester() }
    var lastInteractionAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    fun noteInteraction() {
        lastInteractionAt = System.currentTimeMillis()
    }

    // RP1 (perintah Veo 2026-11-13): jeda TIDAK lagi memaksa kontrol
    // tampil. Efek lama inilah yang membuat double-tap pause selalu
    // diikuti semua tombol muncul — padahal maunya kontrol tetap
    // sembunyi sampai ketuk tunggal (ketukan ketiga) memunculkannya.
    // Visibilitas kontrol kini hanya dimiliki ketuk tunggal +
    // sembunyi otomatis saat video berjalan (efek di bawah, yang
    // memang hanya berjalan saat isPlaying, jadi saat jeda kontrol
    // yang sedang tampil tetap tampil, yang sembunyi tetap sembunyi).
    // Sedang berjalan + kontrol tampil → sembunyikan sesudah jeda
    // tanpa interaksi; setiap interaksi mengulang hitungan dari awal.
    LaunchedEffect(
        uiState.isPlaying, controlsVisible, lastInteractionAt, uiState.seekPreviewMs, popup.blocksPlayer
    ) {
        if (uiState.isPlaying && controlsVisible && !popup.blocksPlayer) {
            delay(Constants.AUTO_HIDE_CONTROLS_DELAY_MS)
            if (!popup.blocksPlayer) controlsVisible = false
        }
    }

    // ---- Mode terkunci (LOCK) ----
    // Tombol buka kunci tampil sesudah mengunci, memudar sesudah
    // 3 detik, dan muncul lagi setiap layar diketuk (lapisan
    // penangkap ketuk di bawah).
    var lockButtonVisible by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.isLocked) {
        if (uiState.isLocked) {
            lockButtonVisible = true
        } else {
            // Kunci baru dibuka: kontrol tampil penuh lagi.
            controlsVisible = true
        }
    }
    LaunchedEffect(uiState.isLocked, lockButtonVisible) {
        if (uiState.isLocked && lockButtonVisible) {
            delay(3_000)
            lockButtonVisible = false
        }
    }

    val controlActions = PlayerControlActions(
        onPlayPause = { noteInteraction(); onPlayPauseClick() },
        onPrevious = { noteInteraction(); onPreviousClick() },
        onNext = { noteInteraction(); onNextClick() },
        onRotate = { noteInteraction(); onRotateClick() },
        onScreenRatio = { noteInteraction(); onScreenRatioClick() },
        onCapture = { noteInteraction(); onCaptureClick() },
        onSpeed = { noteInteraction(); onSpeedClick() },
        onMute = { noteInteraction(); onMuteClick() },
        onLock = {
            noteInteraction()
            // Tombol buka kunci harus sudah "tampil" pada bingkai
            // pertama sesudah kunci berbalik, supaya wadah LOCK tidak
            // memulai animasi keluar lalu masuk lagi beruntun
            // (tumpukan animasi itu terindikasi memicu crash
            // RenderThread di perangkat Veo — logcat 2026-11-08).
            if (!uiState.isLocked) lockButtonVisible = true
            onLockClick()
        }
    )
    val layout = uiState.playerUiConfig.controlLayoutConfig
    // Wadah tempat slot LOCK tinggal saat ini (kanan atas atau
    // gugus bawah) — sanitized() menjamin LOCK ada tepat di satu
    // area; saat terkunci hanya wadah itulah yang tetap dirender.
    val titleMeasurements = remember { TitleMeasurements() }
    val lockInTopBar = ControlSlot.LOCK in layout.topRightSlots
    val topVisibility = remember { MutableTransitionState(!uiState.isLocked) }
    val bottomVisibility = remember { MutableTransitionState(!uiState.isLocked) }
    var topControlsHeight by remember { mutableIntStateOf(0) }
    var bottomControlsHeight by remember { mutableIntStateOf(0) }
    SideEffect {
        topVisibility.targetState = if (uiState.isLocked) lockButtonVisible && lockInTopBar else controlsVisible
        bottomVisibility.targetState = if (uiState.isLocked) lockButtonVisible && !lockInTopBar else controlsVisible
    }

    LaunchedEffect(popup, popup.closing) {
        if (popup.closing) {
            snapshotFlow { popup.visibility.isFullyHidden }.first { it }
            if (popup.closing) popup.finishClosing()
        }
    }
    LaunchedEffect(popup, popup.resumeAfterClosing) {
        if (popup.resumeAfterClosing) {
            snapshotFlow { !popup.closing }.first { it }
            if (!popup.resumeAfterClosing) return@LaunchedEffect
            controlsVisible = false
            snapshotFlow { topVisibility.isFullyHidden && bottomVisibility.isFullyHidden }.first { it }
            if (popup.resumeAfterClosing && lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                onResumeAfterPopup(uiState.audioItemId)
            }
            popup.finishResume()
        }
    }
    LaunchedEffect(popup, popup.blocksPlayer) {
        if (!popup.blocksPlayer && popup.takeTriggerFocus() && controlsVisible) {
            withFrameNanos { }
            if (!popup.blocksPlayer && controlsVisible) settingsTriggerFocus.requestFocus()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Box(
            Modifier.fillMaxSize().then(
                if (popup.blocksPlayer) Modifier.clearAndSetSemantics { } else Modifier
            ).pointerInput(popup) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (popup.blocksPlayer) event.changes.forEach { it.consume() }
                    }
                }
            }
        ) {
            VideoSurface(
                player = player,
                screenRatioMode = uiState.screenRatioMode,
                modifier = Modifier.fillMaxSize(),
                hideEmbeddedSubtitles = uiState.subtitle.overridesEmbedded,
                audioOnly = uiState.backgroundAudio,
                onVideoBounds = onVideoBounds
            )
            if (uiState.subtitle.activeDocumentUri != null) {
                val density = LocalDensity.current
                val top = if (uiState.isInPip || topVisibility.isFullyHidden) 12.dp
                    else density.run { topControlsHeight.toDp() }.coerceAtLeast(52.dp) + 8.dp
                val bottom = if (uiState.isInPip || bottomVisibility.isFullyHidden) 12.dp
                    else density.run { bottomControlsHeight.toDp() }.coerceAtLeast(108.dp) + 8.dp
                ExternalSubtitleOverlay(
                    cues = uiState.subtitle.cues,
                    outline = uiState.subtitleOutline,
                    modifier = Modifier.matchParentSize().windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(start = 16.dp, end = 16.dp, top = top, bottom = bottom)
                )
            }

            if (!uiState.isInPip) {
            // Lapisan gesture Milestone 5: di atas video, di bawah kontrol,
            // sehingga tombol tetap menerima sentuhannya sendiri. Saat
            // TERKUNCI lapisan ini diganti penangkap ketuk polos yang
            // satu-satunya fungsinya memunculkan lagi tombol buka kunci.
            if (uiState.isLocked) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { lockButtonVisible = true }
                        }
                )
            } else {
                GestureOverlay(
                    uiState = uiState,
                    controlsVisible = controlsVisible,
                    onBrightnessChange = { noteInteraction(); onBrightnessChange(it) },
                    onVolumeChange = { noteInteraction(); onVolumeChange(it) },
                    // RP1: aksi gesture (pause/skip/seek) TIDAK memakai
                    // noteInteraction() — aksi-aksi ini tidak boleh
                    // membangunkan kontrol. Yang membangunkan hanya
                    // ketuk tunggal (onSingleTap di bawah). Drag
                    // kecerahan/volume tetap memakai noteInteraction
                    // (kata Veo keduanya "aman-aman").
                    onSeekPreview = onSeekPreview,
                    onSeekCommit = onSeekCommit,
                    onSeekClear = onSeekClear,
                    onSeekForward = onGestureSeekForward,
                    onSeekBackward = onGestureSeekBackward,
                    onTogglePlayPause = onTogglePlayPause,
                    onSingleTap = {
                        controlsVisible = !controlsVisible
                        noteInteraction()
                    },
                    // RP5: hold-speed TIDAK memakai noteInteraction() —
                    // menahan tidak boleh membangunkan kontrol (aturan RP1).
                    onHoldSpeedChange = onSetPlaybackSpeed,
                    modifier = Modifier.fillMaxSize()
                )
            }

            when (val state = uiState.playerState) {
                PlayerState.Loading -> CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.Center)
                )
                is PlayerState.Error -> Text(
                    text = state.message,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                )
                else -> Unit
            }

            // Bar atas: meluncur ke atas keluar layar saat kontrol
            // sembunyi. Saat TERKUNCI bar hanya tampil bila slot LOCK
            // tinggal di kanan atas, dan isinya digelapkan kecuali
            // tombol LOCK di slotnya sendiri (lockedOnly).
            AnimatedVisibility(
                visibleState = topVisibility,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                TitleDisplay(
                    title = uiState.videoTitle,
                    titleConfig = uiState.playerUiConfig.titleConfig,
                    topRightSlots = layout.topRightSlots,
                    uiState = uiState,
                    actions = controlActions,
                    onBackClick = onBackClick,
                    onOpenSettings = {
                        if (!uiState.isLocked) {
                            controlsVisible = true
                            noteInteraction()
                            popup.open(PlayerPopup.SETTINGS)
                        }
                    },
                    onSettingsAnchor = { settingsAnchor = it },
                    settingsButtonModifier = Modifier.focusRequester(settingsTriggerFocus),
                    modifier = Modifier.onSizeChanged { topControlsHeight = it.height },
                    measurements = titleMeasurements,
                    lockedOnly = uiState.isLocked
                )
            }

            // Notifikasi hasil capture (perintah Veo 2026-11-04, mengganti
            // Snackbar kotak teks): lingkaran berisi centang (atau silang
            // bila gagal) yang menempel di tepi kanan layar, nyaris keluar
            // — hanya disisakan margin beberapa piksel. Meluncur masuk
            // dari kanan dan menghilang sendiri. Posisinya diturunkan
            // merapat ke seekbar (perintah Veo 2026-11-08): tepat di atas
            // seekbar dengan jarak ±10dp — tepi bawah lencana 106dp dari
            // bawah layar (gugus tombol 62 + tinggi seekbar 48 − geser
            // turun seekbar 14 + jarak 10).
            AnimatedVisibility(
                visible = uiState.captureResult != null,
                enter = slideInHorizontally { it } + fadeIn(),
                exit = slideOutHorizontally { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 106.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (lastCaptureResult is CaptureResult.Success) {
                            Icons.Filled.Check
                        } else {
                            Icons.Filled.Close
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // Gugus bawah (seekbar + tombol): meluncur ke bawah keluar
            // layar saat kontrol sembunyi. Saat TERKUNCI gugus hanya
            // tampil bila slot LOCK tinggal di sini; seekbar diganti
            // ruang kosong setinggi dirinya dan tombol lain jadi
            // spacer (lockedOnly), jadi LOCK tetap persis di slotnya.
            AnimatedVisibility(
                visibleState = bottomVisibility,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(modifier = Modifier.fillMaxWidth().onSizeChanged { bottomControlsHeight = it.height }) {
                    if (uiState.isLocked) {
                        // Ruang kosong setinggi seekbar (Slider Material
                        // 48dp) supaya baris tombol tidak bergeser.
                        Box(Modifier.fillMaxWidth().height(48.dp))
                    } else {
                        // Seekbar digeser turun mendekati baris tombol
                        // (perintah Veo 2026-11-07: ±50% dari jarak
                        // semula). Offset hanya memindah gambar + area
                        // sentuhnya, tinggi gugus tidak berubah;
                        // besarnya di Constants.PLAYER_SEEK_BAR_DROP_DP.
                        SeekBarComponent(
                            abRange = uiState.abRange,
                            positionMs = uiState.currentPositionMs,
                            durationMs = uiState.durationMs,
                            onSeekTo = { noteInteraction(); onSeekTo(it) },
                            previewPositionMs = uiState.seekPreviewMs,
                            modifier = Modifier.offset(
                                y = Constants.PLAYER_SEEK_BAR_DROP_DP.dp
                            )
                        )
                    }
                    PlayerControls(
                        layout = layout,
                        uiState = uiState,
                        actions = controlActions,
                        lockedOnly = uiState.isLocked
                    )
                }
            }
            }
        }

        if (!uiState.isInPip) PlayerPopupHost(
            state = popup,
            settingsAnchor = settingsAnchor,
            modifier = Modifier.matchParentSize()
        ) { destination, focus ->
            when (destination) {
                PlayerPopup.SETTINGS -> PlayerSettingsMenu(
                    volume = uiState.volumeLevel,
                    onVolumeChange = { if (popup.acceptsPopupInput) onVolumeChange(it) },
                    brightness = uiState.brightnessLevel,
                    onBrightnessChange = { if (popup.acceptsPopupInput) onBrightnessChange(it) },
                    playbackMode = uiState.playbackMode,
                    onPlaybackModeSelected = { if (popup.acceptsPopupInput) onPlaybackModeSelected(it) },
                    onOpenAudioTracks = { popup.open(PlayerPopup.AUDIO_TRACKS) },
                    onOpenAbRepeat = { popup.open(PlayerPopup.AB_REPEAT) },
                    pipSupported = pipSupported,
                    landscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE,
                    rightCollapsed = uiState.menuRightCollapsed,
                    onRightCollapsedChanged = onMenuRightCollapsedChanged,
                    autoPip = uiState.autoPip,
                    onEnterPip = { popup.reset(); onEnterPip() },
                    onAutoPipChanged = onAutoPipChanged,
                    autoBackgroundAudio = uiState.autoBackgroundAudio,
                    onEnterBackgroundAudio = { popup.reset(); onEnterBackgroundAudio() },
                    onAutoBackgroundChanged = onAutoBackgroundChanged,
                    abButtonModifier = if (popup.settingsFocusDestination == PlayerPopup.AB_REPEAT) Modifier.focusRequester(focus) else Modifier,
                    onOpenSubtitle = {
                        if (popup.acceptsPopupInput) {
                            onSubtitleMenuOpened()
                            popup.open(PlayerPopup.SUBTITLE)
                        }
                    },
                    audioButtonModifier = if (popup.settingsFocusDestination == PlayerPopup.AUDIO_TRACKS)
                        Modifier.focusRequester(focus) else Modifier,
                    subtitleButtonModifier = if (popup.settingsFocusDestination == PlayerPopup.SUBTITLE)
                        Modifier.focusRequester(focus) else Modifier
                )
                PlayerPopup.AUDIO_TRACKS -> AudioTrackPicker(
                    tracks = uiState.audioTracks,
                    loadFailed = uiState.playerState is PlayerState.Error,
                    restored = uiState.audioTrackRestored,
                    defaultScope = uiState.audioTrackScope,
                    folderAvailable = uiState.audioTrackFolderAvailable,
                    preferencesFailed = uiState.audioPreferencesFailed,
                    onTrackSelected = { scope, trackId ->
                        if (popup.acceptsPopupInput) onAudioTrackSelected(scope, trackId)
                    },
                    onDismiss = popup::closeAll,
                    dismissButtonModifier = Modifier.focusRequester(focus)
                )
                PlayerPopup.AB_REPEAT -> AbRepeatPicker(uiState.abRange, uiState.abInvalidEnd, focus,
                    onSetAbStart, onSetAbEnd, onToggleAb, onClearAb)
                PlayerPopup.SUBTITLE -> SubtitlePicker(
                    state = uiState.subtitle,
                    folders = uiState.subtitleFolders,
                    onAddFolder = { if (popup.acceptsPopupInput) onAddSubtitleFolder() },
                    onRemoveFolder = { if (popup.acceptsPopupInput) onRemoveSubtitleFolder(it) },
                    outline = uiState.subtitleOutline,
                    focus = focus,
                    onChoose = { if (popup.acceptsPopupInput) onChooseSubtitle() },
                    onDisable = { if (popup.acceptsPopupInput) onDisableSubtitle() },
                    onSelect = { if (popup.acceptsPopupInput) onSavedSubtitleSelected(it) },
                    onOutlineChanged = { if (popup.acceptsPopupInput) onSubtitleOutlineChanged(it) }
                )
            }
        }
    }
}

private val MutableTransitionState<Boolean>.isFullyHidden
    get() = !targetState && !currentState && isIdle
