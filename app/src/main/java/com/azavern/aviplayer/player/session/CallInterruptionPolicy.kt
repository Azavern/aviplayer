package com.azavern.aviplayer.player.session

/** Owns only call pauses. Manual transport cancels its pending automatic resume. */
internal class CallInterruptionPolicy {
    enum class Command { NONE, PAUSE, RESUME }
    var active = false
        private set
    var ignore = true
        private set
    var resumePending = false
        private set

    fun onCall(active: Boolean, intendsToPlay: Boolean): Command {
        if (this.active == active) return Command.NONE
        this.active = active
        return if (active) {
            resumePending = !ignore && intendsToPlay
            if (resumePending) Command.PAUSE else Command.NONE
        } else {
            val resume = resumePending
            resumePending = false
            if (resume) Command.RESUME else Command.NONE
        }
    }

    fun setIgnore(ignore: Boolean, intendsToPlay: Boolean): Command {
        if (this.ignore == ignore) return Command.NONE
        this.ignore = ignore
        if (!active) return Command.NONE
        if (ignore) {
            val resume = resumePending
            resumePending = false
            return if (resume) Command.RESUME else Command.NONE
        }
        resumePending = intendsToPlay
        return if (resumePending) Command.PAUSE else Command.NONE
    }

    fun beforePrepare(intendsToPlay: Boolean): Boolean {
        resumePending = active && !ignore && intendsToPlay
        return intendsToPlay && !resumePending
    }

    fun onManualTransport() { resumePending = false }

    fun reset() {
        active = false
        resumePending = false
    }
}
