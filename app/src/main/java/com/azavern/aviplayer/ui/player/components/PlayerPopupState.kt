package com.azavern.aviplayer.ui.player.components

import android.os.SystemClock
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class PlayerPopup { SETTINGS, AUDIO_TRACKS, SUBTITLE, AB_REPEAT }

internal class PlayerPopupState(
    private val scope: CoroutineScope,
    private val tapTimeoutMillis: Long
) {
    var visibility by mutableStateOf(MutableTransitionState(false))
        private set
    var destination by mutableStateOf<PlayerPopup?>(null)
        private set
    var closing by mutableStateOf(false)
        private set
    var resumeAfterClosing by mutableStateOf(false)
        private set
    var restoreTriggerFocus by mutableStateOf(false)
        private set
    var settingsFocusDestination by mutableStateOf(PlayerPopup.AUDIO_TRACKS)
        private set

    private var stack by mutableStateOf(emptyList<PlayerPopup>())
    private var outsidePressed by mutableStateOf(false)
    private var ignoringExtraTaps by mutableStateOf(false)
    private var revision = 0L
    private var pressedPointers = 0
    private var outsideWasMultitouch = false
    private val taps = PopupTapSequence(tapTimeoutMillis)
    private var tapJob: Job? = null
    private var quietJob: Job? = null

    val acceptsPopupInput: Boolean get() = stack.isNotEmpty()
    val handlesBack: Boolean get() = acceptsPopupInput || closing || resumeAfterClosing
    val blocksPlayer: Boolean get() = handlesBack || outsidePressed || ignoringExtraTaps

    fun open(popup: PlayerPopup) {
        if (closing || resumeAfterClosing || stack.lastOrNull() == popup) return
        cancelTapSequence()
        restoreTriggerFocus = false
        stack = stack + popup
        if (popup == PlayerPopup.SETTINGS) settingsFocusDestination = PlayerPopup.AUDIO_TRACKS
        destination = popup
        visibility.targetState = true
    }

    fun back() {
        cancelTapSequence()
        resumeAfterClosing = false
        if (stack.size > 1) {
            settingsFocusDestination = stack.last()
            stack = stack.dropLast(1)
            destination = stack.last()
        } else if (stack.isNotEmpty()) {
            closeAll()
        }
    }

    fun closeAll() {
        dismiss(resume = false)
    }

    private fun dismiss(resume: Boolean) {
        if (stack.isEmpty()) return
        cancelTapSequence()
        resumeAfterClosing = resume
        restoreTriggerFocus = !resume
        closing = true
        stack = emptyList()
        visibility.targetState = false
    }

    fun finishClosing() {
        destination = null
        closing = false
    }

    fun finishResume() {
        resumeAfterClosing = false
    }

    fun takeTriggerFocus(): Boolean = restoreTriggerFocus.also { restoreTriggerFocus = false }

    fun observePointers(pressed: Int, eventTime: Long) {
        val wasPressed = pressedPointers > 0
        pressedPointers = pressed
        if (outsidePressed && pressed > 1) outsideWasMultitouch = true
        if (ignoringExtraTaps) {
            if (pressed > 0) quietJob?.cancel()
            else if (wasPressed) awaitQuietPeriod(eventTime)
        }
    }

    fun beginOutsideGesture(downTime: Long): Long {
        outsidePressed = true
        outsideWasMultitouch = pressedPointers > 1
        val gestureRevision = revision
        if (ignoringExtraTaps) {
            quietJob?.cancel()
        } else if (acceptsPopupInput) {
            tapJob?.cancel()
            taps.takeExpired(downTime)?.let(::applyTaps)
        }
        return gestureRevision
    }

    fun finishOutsideGesture(gestureRevision: Long, upTime: Long, isTap: Boolean) {
        outsidePressed = false
        if (ignoringExtraTaps) {
            awaitQuietPeriod(upTime)
            return
        }
        if (gestureRevision != revision || !acceptsPopupInput) return
        if (isTap && !outsideWasMultitouch && taps.addTap(upTime) == 3) {
            ignoringExtraTaps = true
            awaitQuietPeriod(upTime)
            applyTaps(3)
        } else {
            awaitMoreTaps()
        }
    }

    private fun awaitMoreTaps() {
        val deadline = taps.deadlineMillis ?: return
        tapJob = scope.launch {
            delay((deadline - SystemClock.uptimeMillis()).coerceAtLeast(0L))
            taps.takeExpired(deadline)?.let(::applyTaps)
        }
    }

    // Keep the input shield up after a triple tap even if animation duration is zero.
    private fun awaitQuietPeriod(upTime: Long) {
        quietJob?.cancel()
        quietJob = scope.launch {
            delay((upTime + tapTimeoutMillis - SystemClock.uptimeMillis()).coerceAtLeast(0L))
            ignoringExtraTaps = false
        }
    }

    private fun applyTaps(count: Int) {
        when (count) {
            1 -> back()
            2 -> closeAll()
            3 -> dismiss(resume = true)
        }
    }

    private fun cancelTapSequence() {
        revision++
        tapJob?.cancel()
        taps.clear()
    }

    /** Drop the stack and pending playback action when leaving the player. */
    fun reset() {
        cancelTapSequence()
        quietJob?.cancel()
        ignoringExtraTaps = false
        outsidePressed = false
        pressedPointers = 0
        outsideWasMultitouch = false
        stack = emptyList()
        destination = null
        closing = false
        resumeAfterClosing = false
        restoreTriggerFocus = false
        visibility = MutableTransitionState(false)
    }
}
