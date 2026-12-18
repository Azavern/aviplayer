package com.azavern.aviplayer.player.core

data class AbRepeatRange(val startMs: Long? = null, val endMs: Long? = null, val enabled: Boolean = false) {
    fun withStart(position: Long): AbRepeatRange {
        val end = endMs?.takeIf { it > position }
        return AbRepeatRange(position, end, enabled && end != null)
    }

    fun withEnd(position: Long): AbRepeatRange? {
        val start = startMs ?: return null
        if (position <= start) return null
        return AbRepeatRange(start, position, true)
    }

    fun afterManualSeek(position: Long): AbRepeatRange =
        if (enabled && (position < requireNotNull(startMs) || position >= requireNotNull(endMs))) copy(enabled = false) else this
}
