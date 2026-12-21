package com.azavern.aviplayer.thumbnail

import kotlin.math.sqrt

/** Shared, bounded policy for library thumbnails (not player frame capture). */
internal object ThumbnailFramePolicy {
    const val MAX_EDGE = 480
    const val CACHE_VERSION = "video-thumbnail-v1"

    fun timesUs(durationMs: Long): List<Long> {
        val durationUs = durationMs.coerceIn(0, Long.MAX_VALUE / 1_000) * 1_000
        val times = listOf(1_000_000L, 5_000_000L) +
            if (durationUs > 0) listOf(durationUs / 10, durationUs / 4) else emptyList()
        return times.map {
            if (durationUs > 0) it.coerceAtMost((durationUs - 1_000).coerceAtLeast(0)) else it
        }.distinct()
    }

    fun cacheKey(path: String, size: Long, modified: Long): String =
        "$CACHE_VERSION:$path:$size:$modified"

    fun hasPicture(pixels: IntArray): Boolean {
        if (pixels.isEmpty()) return false
        var sum = 0.0
        var squares = 0.0
        var dark = 0
        for (pixel in pixels) {
            val luma = (77 * (pixel shr 16 and 255) + 150 * (pixel shr 8 and 255) +
                29 * (pixel and 255)) / 256.0
            sum += luma
            squares += luma * luma
            if (luma < 20) dark++
        }
        val mean = sum / pixels.size
        val deviation = sqrt((squares / pixels.size - mean * mean).coerceAtLeast(0.0))
        // Reject flat frames and almost entirely black intros, but retain detailed dark scenes.
        return deviation >= 3 && !(mean < 12 && dark.toDouble() / pixels.size >= 0.98)
    }
}
