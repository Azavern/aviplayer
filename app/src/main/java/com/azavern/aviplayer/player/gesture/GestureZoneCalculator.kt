package com.azavern.aviplayer.player.gesture

import com.azavern.aviplayer.utils.Constants
import kotlin.math.abs

/**
 * Area sentuh player untuk gesture VERTIKAL (koreksi Veo 2026-11-04):
 * layar hanya dibagi DUA — paruh kiri kecerahan, paruh kanan volume.
 *
 * Drag horizontal yang diterima overlay memakai kurva seek yang sama
 * untuk kedua paruh layar.
 */
enum class GestureZone { BRIGHTNESS, VOLUME, NONE }

/**
 * Utility stateless untuk kalkulasi area dan nilai dari gesture.
 * Semua fungsi murni — mudah diuji.
 */
object GestureZoneCalculator {

    fun isEdgeDragStart(y: Float, height: Float, edge: Float): Boolean =
        height > 0f && (y < edge || y >= height - edge)

    fun blocksOrdinaryDrag(
        y: Float, height: Float, edge: Float, controlsVisible: Boolean,
        topControls: Float, bottomControls: Float
    ): Boolean = isEdgeDragStart(y, height, edge) ||
        (controlsVisible && height > 0f && (y < topControls || y > height - bottomControls))

    private const val SEEK_FINE_RANGE_MS = 14_000.0
    private const val SEEK_FINE_HALF_DISTANCE_DP = 24.0
    private const val SEEK_DURATION_SHARE = 0.25
    private const val SEEK_COARSE_MAX_MS = 600_000.0

    /** Paruh layar tempat gesture dimulai: kiri = brightness, kanan = volume. */
    fun getZone(x: Float, screenWidth: Float): GestureZone {
        if (screenWidth <= 0f) return GestureZone.NONE
        return if (x < screenWidth * 0.5f) GestureZone.BRIGHTNESS else GestureZone.VOLUME
    }

    /** Drag ke atas = lebih terang. Hasil dibatasi -1f..1f. */
    fun calculateBrightnessDelta(dy: Float, screenHeight: Float): Float {
        if (screenHeight <= 0f) return 0f
        return (dy / screenHeight * -1f).coerceIn(-1f, 1f)
    }

    /** Drag ke atas = lebih keras. Hasil dibatasi -1f..1f. */
    fun calculateVolumeDelta(dy: Float, screenHeight: Float): Float {
        if (screenHeight <= 0f) return 0f
        return (dy / screenHeight * -1f).coerceIn(-1f, 1f)
    }

    /**
     * Delta seek dari jarak absolut dalam dp dan fraksinya terhadap lebar layar.
     * Bagian awal mendekati 14 dtk dan mencapai separuhnya pada 24 dp. Bagian
     * kuadrat memakai 25% durasi hingga 10 menit. Pada lebar 360 dp dan video
     * 24 menit, 8 dp ≈ 3,7 dtk, 48 dp ≈ 15,7 dtk, dan 192 dp ≈ 114,8 dtk.
     * Overlay menentukan ambang mulai. ViewModel menjepit posisi pratinjau.
     */
    fun calculateSeekDeltaMs(dxDp: Float, screenWidthDp: Float, durationMs: Long): Long {
        if (screenWidthDp <= 0f || durationMs <= 0L) return 0L
        val distance = abs(dxDp.toDouble()).coerceAtMost(screenWidthDp.toDouble())
        val fraction = distance / screenWidthDp
        val fine = SEEK_FINE_RANGE_MS * distance / (distance + SEEK_FINE_HALF_DISTANCE_DP)
        val coarseRange = minOf(durationMs * SEEK_DURATION_SHARE, SEEK_COARSE_MAX_MS)
        val delta = (fine + coarseRange * fraction * fraction).toLong().coerceAtMost(durationMs)
        return if (dxDp < 0f) -delta else delta
    }

    /**
     * Satu langkah (atau beberapa) antar level speed selagi menahan
     * (RP5, perintah Veo 2026-11-13). [steps] positif = naik level
     * (geser kanan), negatif = turun (geser kiri); dijepit ke ujung
     * daftar (0.5 / 2.0). Daftarnya sama dengan Constants.SPEED_LEVELS
     * (tombol speed) — satu sumber kebenaran.
     */
    fun stepSpeedLevel(current: Float, steps: Int): Float {
        val levels = Constants.SPEED_LEVELS
        val index = levels.indexOf(current).takeIf { it >= 0 }
            ?: levels.indexOf(1.0f)
        return levels[(index + steps).coerceIn(levels.indices)]
    }
}
