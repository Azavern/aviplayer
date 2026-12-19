package com.azavern.aviplayer.ui.player.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import android.os.SystemClock
import androidx.compose.foundation.background
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.player.gesture.GestureZone
import com.azavern.aviplayer.player.gesture.GestureZoneCalculator
import com.azavern.aviplayer.ui.player.PlayerUiState
import com.azavern.aviplayer.ui.theme.withTabularNumbers
import com.azavern.aviplayer.utils.Constants
import com.azavern.aviplayer.utils.TimeUtils
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Lapisan gesture di atas permukaan video (Milestone 5, model area
 * koreksi Veo 2026-11-04). Yang membedakan aksi adalah ARAH gerakan:
 *
 * - Drag VERTIKAL: paruh kiri layar → kecerahan, paruh kanan → volume
 *   (feedback ikon + persen)
 * - Drag HORIZONTAL di mana pun → pratinjau seek; seek beneran
 *   terjadi saat jari dilepas (uiState.seekPreviewMs)
 * - Double tap memakai petanya sendiri (koreksi Veo 2026-11-04):
 *   layar bertiga khusus ketukan — sepertiga kiri mundur, sepertiga
 *   kanan maju (durasi keduanya dari SeekConfig, bisa berbeda),
 *   TENGAH jeda/lanjut putar. Peta tiga area ini HANYA untuk double
 *   tap; drag tetap memakai model arah + dua paruh di atas.
 * - Tap TUNGGAL (tambahan Veo 2026-11-04): membalik tampil/sembunyi
 *   kontrol player. Supaya tidak tertukar dengan paruh pertama
 *   double tap, aksinya ditunda sampai jendela double tap (300 ms)
 *   lewat tanpa ketukan kedua; double tap membatalkannya.
 * - Tekan-TAHAN (RP5, perintah Veo 2026-11-13): jari diam selama
 *   jendela long-press sistem (±500 ms) → kecepatan sementara 2x.
 *   Sambil menahan, geser horizontal melangkah antar level speed
 *   (kiri turun, kanan naik, maks 2.0, tiap 48dp satu langkah);
 *   geser ke bawah mengunci speed di level itu (shortcut tombol
 *   speed). Lepas jari → kembali ke 1.0, kecuali sudah dikunci.
 *   Tahan tidak membangunkan kontrol (aturan RP1) dan tidak berebut
 *   dengan drag biasa: drag yang bergerak sebelum 500 ms tetap
 *   seek/brightness/volume seperti biasa.
 *
 * Sentuhan yang sudah dikonsumsi tombol/slider (down.isConsumed)
 * diabaikan sepenuhnya, jadi gesture tidak berebut dengan kontrol.
 * Nilai level diterapkan PlayerActivity (window & AudioManager);
 * komponen ini hanya membaca state dan memanggil callback.
 *
 * Pita atas/bawah menahan drag biasa yang dimulai di sana saat kontrol
 * tampil. Tepi 24dp selalu menahan geser, termasuk geser ketika menahan
 * speed. Posisi awal dipakai sampai jari lepas; ketukan dan tahan diam
 * tetap tersedia di seluruh permukaan yang tidak dimiliki kontrol.
 *
 * Ambang mulai drag seek horizontal (RP1, perintah Veo 2026-11-13):
 * lebih kecil dari touchSlop sistem (Constants.GESTURE_SEEK_START_DP),
 * supaya gesekan horizontal yang sangat kecil dibaca sebagai seek,
 * bukan ketuk tunggal yang membangunkan kontrol. Drag vertikal tetap
 * memakai touchSlop sistem.
 */
@Composable
fun GestureOverlay(
    uiState: PlayerUiState,
    controlsVisible: Boolean,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSeekPreview: (Long) -> Unit,
    onSeekCommit: () -> Unit,
    onSeekClear: () -> Unit,
    onSeekForward: () -> Unit,
    onSeekBackward: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSingleTap: () -> Unit,
    onHoldSpeedChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val stateRef = rememberUpdatedState(uiState)
    val controlsVisibleRef = rememberUpdatedState(controlsVisible)
    val singleTapRef = rememberUpdatedState(onSingleTap)
    var levelFeedback by remember { mutableStateOf<LevelFeedback?>(null) }
    var holdFeedback by remember { mutableStateOf<HoldSpeedFeedback?>(null) }
    var ripple by remember { mutableStateOf<RippleState?>(null) }
    var lastTap by remember { mutableStateOf<TapRecord?>(null) }
    var pendingSingleTapAt by remember { mutableStateOf<Long?>(null) }

    // Tap tunggal tertunda: hanya jalan bila tidak ada double tap
    // yang membatalkannya selama jendela 300 ms (+ sedikit napas).
    LaunchedEffect(pendingSingleTapAt) {
        val at = pendingSingleTapAt ?: return@LaunchedEffect
        delay(320)
        if (pendingSingleTapAt == at) {
            pendingSingleTapAt = null
            singleTapRef.value()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                val slop = viewConfiguration.touchSlop
                val topDragGuardPx = Constants.GESTURE_TOP_DRAG_GUARD_DP.dp.toPx()
                val bottomDragGuardPx = Constants.GESTURE_BOTTOM_DRAG_GUARD_DP.dp.toPx()
                val edgeDragGuardPx = Constants.GESTURE_EDGE_DRAG_GUARD_DP.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.isConsumed) return@awaitEachGesture

                    val snapshot = stateRef.value
                    val startX = down.position.x
                    val startY = down.position.y
                    val edgeDragBlocked = GestureZoneCalculator.isEdgeDragStart(
                        startY, size.height.toFloat(), edgeDragGuardPx
                    )
                    val dragBlocked = GestureZoneCalculator.blocksOrdinaryDrag(
                        startY, size.height.toFloat(), edgeDragGuardPx, controlsVisibleRef.value,
                        topDragGuardPx, bottomDragGuardPx
                    )
                    val zone = GestureZoneCalculator.getZone(startX, size.width.toFloat())
                    val startBrightness = snapshot.brightnessLevel.coerceIn(0f, 1f)
                    val startVolume = snapshot.volumeLevel
                    val startPositionMs = snapshot.currentPositionMs
                    val durationMs = snapshot.durationMs

                    var moved = false
                    var horizontal: Boolean? = null
                    var released: PointerInputChange? = null
                    // RP1: ambang mulai drag seek horizontal lebih
                    // kecil dari touchSlop sistem (lihat Constants).
                    val seekStartPx = Constants.GESTURE_SEEK_START_DP.dp.toPx()
                    // RP5: batas waktu tekan-tahan (long-press sistem).
                    // Bila tidak ada event sampai batas ini dan jari
                    // belum bergerak, tahan aktif → kecepatan 2x.
                    val holdDeadlineMs = down.uptimeMillis +
                        viewConfiguration.longPressTimeoutMillis
                    val holdStepPx = Constants.HOLD_SPEED_STEP_DP.dp.toPx()
                    val holdLockPx = Constants.HOLD_SPEED_LOCK_DP.dp.toPx()
                    var holding = false
                    var holdSpeed = Constants.SPEED_LEVELS.last()
                    var holdLocked = false
                    var lastStepX = startX

                    while (released == null) {
                        // RP5: selagi belum bergerak & belum menahan,
                        // tunggu event berikutnya dengan batas
                        // long-press; habis batas tanpa event = jari
                        // diam → tahan aktif. withTimeoutOrNull tidak
                        // mengonsumsi event apa pun saat timeout.
                        val event = if (!holding && !moved) {
                            val remaining = holdDeadlineMs - SystemClock.uptimeMillis()
                            val next = if (remaining > 0) {
                                withTimeoutOrNull(remaining) { awaitPointerEvent() }
                            } else {
                                null
                            }
                            if (next == null) {
                                holding = true
                                onHoldSpeedChange(holdSpeed)
                                holdFeedback = HoldSpeedFeedback(holdSpeed, locked = false)
                                awaitPointerEvent()
                            } else {
                                next
                            }
                        } else {
                            awaitPointerEvent()
                        }
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        if (!change.pressed) released = change
                        val totalDx = change.position.x - startX
                        val totalDy = change.position.y - startY
                        if (!moved) {
                            // Horizontal dominan + melewati ambang
                            // kecil → drag seek: gesekan sangat kecil
                            // tidak lagi jatuh ke jalur ketuk tunggal
                            // dan membangunkan kontrol. Vertikal tetap
                            // memakai touchSlop sistem.
                            if (abs(totalDx) > seekStartPx &&
                                abs(totalDx) > abs(totalDy)
                            ) {
                                moved = true
                                horizontal = true
                            } else if (abs(totalDy) > slop &&
                                abs(totalDy) >= abs(totalDx)
                            ) {
                                moved = true
                                horizontal = false
                            }
                        }
                        val movedOnRelease = !holding && change.position != change.previousPosition
                        if (moved && (change.pressed || movedOnRelease)) {
                            change.consume()
                            if (holding) {
                                // Mode tahan: gerakan dimiliki speed —
                                // bukan seek/brightness/volume.
                                if (!holdLocked && !edgeDragBlocked) {
                                    // Langkah level dari geser
                                    // horizontal (kiri turun, kanan
                                    // naik); sisa jarak disimpan untuk
                                    // langkah berikutnya.
                                    val dxSinceStep = change.position.x - lastStepX
                                    val steps = (dxSinceStep / holdStepPx).toInt()
                                    if (steps != 0) {
                                        holdSpeed = GestureZoneCalculator.stepSpeedLevel(
                                            holdSpeed, steps
                                        )
                                        lastStepX += steps * holdStepPx
                                        onHoldSpeedChange(holdSpeed)
                                        holdFeedback = HoldSpeedFeedback(
                                            holdSpeed, locked = false
                                        )
                                    }
                                    // Kunci dari geser ke bawah.
                                    if (totalDy > holdLockPx) {
                                        holdLocked = true
                                        holdFeedback = HoldSpeedFeedback(
                                            holdSpeed, locked = true
                                        )
                                    }
                                }
                            } else if (!dragBlocked) when (horizontal) {
                                // Horizontal = seek, tanpa memandang area mulai.
                                true -> {
                                    val deltaMs = GestureZoneCalculator.calculateSeekDeltaMs(
                                        dxDp = totalDx / density,
                                        screenWidthDp = size.width / density,
                                        durationMs = durationMs
                                    )
                                    onSeekPreview(startPositionMs + deltaMs)
                                }
                                false -> when (zone) {
                                    GestureZone.BRIGHTNESS -> {
                                        val level = (startBrightness +
                                            GestureZoneCalculator.calculateBrightnessDelta(
                                                totalDy, size.height.toFloat()
                                            )).coerceIn(0f, 1f)
                                        onBrightnessChange(level)
                                        levelFeedback = LevelFeedback(LevelKind.BRIGHTNESS, level)
                                    }
                                    GestureZone.VOLUME -> {
                                        val level = (startVolume +
                                            GestureZoneCalculator.calculateVolumeDelta(
                                                totalDy, size.height.toFloat()
                                            )).coerceIn(0f, 1f)
                                        onVolumeChange(level)
                                        levelFeedback = LevelFeedback(LevelKind.VOLUME, level)
                                    }
                                    else -> Unit
                                }
                                null -> Unit
                            }
                        }
                    }

                    if (released == null) {
                        // Sentuhan hilang di tengah jalan: batalkan pratinjau.
                        if (!dragBlocked && horizontal == true && !holding) onSeekClear()
                        // Terputus saat menahan: kembali ke normal bila
                        // belum dikunci (sama seperti lepas biasa).
                        if (holding && !holdLocked) onHoldSpeedChange(1.0f)
                    } else if (holding) {
                        // Lepas sesudah menahan: kembali ke 1.0 kecuali
                        // dikunci. Bukan ketukan — jangan jadwalkan
                        // tap tunggal.
                        if (!holdLocked) onHoldSpeedChange(1.0f)
                    } else if (!moved) {
                        // Tap: cek double tap pada area ketuk yang sama.
                        val tapZone = tapZoneOf(startX, size.width.toFloat())
                        val previous = lastTap
                        val isDouble = previous != null &&
                            released.uptimeMillis - previous.uptimeMillis < 300L &&
                            tapZone == previous.zone
                        if (isDouble) {
                            lastTap = null
                            // Double tap membatalkan tap tunggal yang menunggu.
                            pendingSingleTapAt = null
                            val tapOffset = DpOffset(
                                (startX / density).dp,
                                (startY / density).dp
                            )
                            val seekConfig = snapshot.playerUiConfig.seekConfig
                            when (tapZone) {
                                TapZone.BACKWARD -> {
                                    onSeekBackward()
                                    ripple = RippleState(
                                        if (seekConfig.backwardSeconds == 10) {
                                            TapRippleIcon.BACKWARD
                                        } else {
                                            TapRippleIcon.FAST_BACKWARD
                                        },
                                        tapOffset,
                                        released.uptimeMillis,
                                        seekSeconds = -seekConfig.backwardSeconds
                                    )
                                }
                                TapZone.FORWARD -> {
                                    onSeekForward()
                                    ripple = RippleState(
                                        if (seekConfig.forwardSeconds == 10) {
                                            TapRippleIcon.FORWARD
                                        } else {
                                            TapRippleIcon.FAST_FORWARD
                                        },
                                        tapOffset,
                                        released.uptimeMillis,
                                        seekSeconds = seekConfig.forwardSeconds
                                    )
                                }
                                TapZone.PAUSE -> {
                                    // Ikon mengikuti hasil toggle: sedang
                                    // memutar → tampilkan jeda, dan sebaliknya.
                                    val icon = if (snapshot.isPlaying) {
                                        TapRippleIcon.PAUSE
                                    } else {
                                        TapRippleIcon.PLAY
                                    }
                                    onTogglePlayPause()
                                    ripple = RippleState(
                                        icon, tapOffset, released.uptimeMillis
                                    )
                                }
                            }
                        } else {
                            lastTap = TapRecord(released.uptimeMillis, tapZone)
                            // Calon tap tunggal: jalankan sesudah jendela
                            // double tap lewat (LaunchedEffect di atas).
                            pendingSingleTapAt = released.uptimeMillis
                        }
                    } else if (!dragBlocked && horizontal == true) {
                        onSeekCommit()
                    }
                    levelFeedback = null
                    holdFeedback = null
                }
            }
    ) {
        // Feedback drag vertikal: ikon + bar + persen, di tengah atas.
        levelFeedback?.let { feedback ->
            LevelFeedbackIndicator(
                feedback = feedback,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 72.dp)
            )
        }

        // Feedback hold-speed (RP5): kecepatan sementara + status kunci,
        // di tengah atas (tidak pernah bersamaan dengan feedback vertikal).
        holdFeedback?.let { feedback ->
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 72.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${feedback.speed}×",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium.withTabularNumbers()
                )
                if (feedback.locked) {
                    Text(
                        text = stringResource(R.string.player_hold_speed_locked),
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // Feedback pratinjau seek: posisi tujuan + selisihnya, di tengah.
        val preview = uiState.seekPreviewMs
        if (preview != null) {
            SeekPreviewIndicator(
                previewMs = preview,
                currentMs = uiState.currentPositionMs,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Ripple double tap di titik ketukan.
        ripple?.let { state ->
            TapRipple(
                state = state,
                onFinished = { if (ripple?.id == state.id) ripple = null }
            )
        }
    }
}

private enum class LevelKind { BRIGHTNESS, VOLUME }

private data class LevelFeedback(val kind: LevelKind, val fraction: Float)

/** Kecepatan sementara selagi menahan + apakah sudah dikunci (RP5). */
private data class HoldSpeedFeedback(val speed: Float, val locked: Boolean)

/** Area khusus double tap: sepertiga layar (koreksi Veo 2026-11-04). */
private enum class TapZone { BACKWARD, PAUSE, FORWARD }

private enum class TapRippleIcon { FORWARD, BACKWARD, FAST_FORWARD, FAST_BACKWARD, PAUSE, PLAY }

private fun tapZoneOf(x: Float, screenWidth: Float): TapZone = when {
    screenWidth <= 0f -> TapZone.PAUSE
    x < screenWidth / 3f -> TapZone.BACKWARD
    x > screenWidth * 2f / 3f -> TapZone.FORWARD
    else -> TapZone.PAUSE
}

private data class TapRecord(val uptimeMillis: Long, val zone: TapZone)

private data class RippleState(
    val icon: TapRippleIcon,
    val offset: DpOffset,
    val id: Long,
    /** Selisih lompatan dalam detik; null untuk jeda/lanjut. */
    val seekSeconds: Int? = null
)

@Composable
private fun LevelFeedbackIndicator(feedback: LevelFeedback, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = when (feedback.kind) {
                LevelKind.BRIGHTNESS -> Icons.Filled.BrightnessMedium
                LevelKind.VOLUME ->
                    if (feedback.fraction <= 0f) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp
            },
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(32.dp)
        )
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .width(120.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.3f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(feedback.fraction.coerceIn(0f, 1f))
                    .height(4.dp)
                    .background(Color.White)
            )
        }
        Text(
            text = "${(feedback.fraction * 100).roundToInt()}%",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium.withTabularNumbers(),
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun SeekPreviewIndicator(previewMs: Long, currentMs: Long, modifier: Modifier = Modifier) {
    val deltaMs = previewMs - currentMs
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (deltaMs >= 0) Icons.Filled.FastForward else Icons.Filled.FastRewind,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = TimeUtils.msToTimestamp(previewMs),
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall.withTabularNumbers(),
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            text = (if (deltaMs >= 0) "+" else "−") +
                TimeUtils.msToTimestamp(abs(deltaMs)),
            color = Color.White.copy(alpha = 0.8f),
            style = MaterialTheme.typography.bodyMedium.withTabularNumbers()
        )
    }
}

@Composable
private fun TapRipple(state: RippleState, onFinished: () -> Unit) {
    val progress = remember(state.id) { Animatable(0f) }
    LaunchedEffect(state.id) {
        progress.animateTo(1f, animationSpec = tween(durationMillis = 450))
        onFinished()
    }
    val alpha = (1f - progress.value) * 0.35f
    val sizeDp = (80 + 50 * progress.value).dp
    Box(
        modifier = Modifier
            .offset(x = state.offset.x - sizeDp / 2, y = state.offset.y - sizeDp / 2)
            .size(sizeDp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = alpha)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = when (state.icon) {
                    TapRippleIcon.FORWARD -> Icons.Filled.Forward10
                    TapRippleIcon.BACKWARD -> Icons.Filled.Replay10
                    TapRippleIcon.FAST_FORWARD -> Icons.Filled.FastForward
                    TapRippleIcon.FAST_BACKWARD -> Icons.Filled.FastRewind
                    TapRippleIcon.PAUSE -> Icons.Filled.Pause
                    TapRippleIcon.PLAY -> Icons.Filled.PlayArrow
                },
                contentDescription = null,
                tint = Color.White.copy(alpha = (1f - progress.value).coerceIn(0f, 1f)),
                modifier = Modifier.size(36.dp)
            )
            state.seekSeconds?.let { seconds ->
                Text(
                    text = stringResource(
                        if (seconds < 0) R.string.player_seek_ripple_backward
                        else R.string.player_seek_ripple_forward,
                        abs(seconds)
                    ),
                    color = Color.White.copy(
                        alpha = (1f - progress.value).coerceIn(0f, 1f)
                    ),
                    style = MaterialTheme.typography.labelMedium.withTabularNumbers()
                )
            }
        }
    }
}
