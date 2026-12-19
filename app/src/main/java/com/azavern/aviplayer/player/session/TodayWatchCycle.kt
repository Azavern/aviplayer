package com.azavern.aviplayer.player.session

import com.azavern.aviplayer.utils.TodayRules

/** A completion belongs to one watch cycle, rather than the lifetime of a prepared item. */
class TodayWatchCycle {
    private var observed = false
    private var eligible = false
    private var reported = false

    fun begin() = begin(continuingPlayback = false)

    fun begin(continuingPlayback: Boolean) {
        observed = continuingPlayback
        eligible = false
        reported = false
    }

    /** Reopening a decoder at an old tail position is not a new viewing. */
    fun reprepare() {
        observed = false
        eligible = false
    }

    fun playbackObserved() { observed = true }

    fun observe(position: Long, duration: Long, ended: Boolean) {
        if (!observed) return
        // An applied rewind away from the tail starts another viewing, including after onStop.
        if (reported && !ended && duration > 0 && !TodayRules.completed(position, duration, false)) {
            begin()
            observed = true
        }
        if (TodayRules.completed(position, duration, ended)) eligible = true
    }

    fun claimCompletion(): Boolean {
        if (!eligible || reported) return false
        reported = true
        return true
    }
}
