package com.azavern.aviplayer.ui.player.components

internal class PopupTapSequence(private val timeoutMillis: Long) {
    private var count = 0
    var deadlineMillis: Long? = null
        private set

    fun addTap(upTime: Long): Int? {
        count++
        if (count == 3) {
            clear()
            return 3
        }
        deadlineMillis = upTime + timeoutMillis
        return null
    }

    fun takeExpired(now: Long): Int? {
        val deadline = deadlineMillis ?: return null
        if (now < deadline) return null
        return count.also { clear() }
    }

    fun clear() {
        count = 0
        deadlineMillis = null
    }
}
