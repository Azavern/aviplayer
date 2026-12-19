package com.azavern.aviplayer.ui.player.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R

private val SettingsPortraitWidth = 368.dp
private val SettingsLandscapeWidth = 640.dp
private val AudioPanelMaxWidth = 420.dp

@Composable
internal fun PlayerPopupHost(
    state: PlayerPopupState,
    settingsAnchor: Offset,
    modifier: Modifier = Modifier,
    content: @Composable (PlayerPopup, FocusRequester) -> Unit
) {
    if (!state.blocksPlayer) return
    var hostOrigin by remember { mutableStateOf(Offset.Zero) }

    Box(modifier.onGloballyPositioned { hostOrigin = it.positionInRoot() }.pointerInput(state) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                state.observePointers(
                    event.changes.count { it.pressed },
                    event.changes.maxOfOrNull { it.uptimeMillis } ?: SystemClock.uptimeMillis()
                )
            }
        }
    }) {
        // A sibling underneath the panel catches the whole gesture from its first down.
        Box(Modifier.matchParentSize().outsidePopupGestures(state))
        AnimatedVisibility(
            visibleState = state.visibility,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.matchParentSize()
        ) {
            val destination = state.destination ?: return@AnimatedVisibility
            key(destination) {
                val focus = remember { FocusRequester() }
                val settings = destination == PlayerPopup.SETTINGS
                val title = stringResource(
                    when (destination) {
                        PlayerPopup.SETTINGS -> R.string.player_action_playback_mode
                        PlayerPopup.AUDIO_TRACKS -> R.string.player_audio_tracks
                        PlayerPopup.SUBTITLE -> R.string.player_subtitle
                        PlayerPopup.AB_REPEAT -> R.string.player_ab_repeat
                    }
                )
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    if (!settings) Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.32f)))
                    val panelWidth = minOf(if (maxWidth > maxHeight) SettingsLandscapeWidth else SettingsPortraitWidth, (maxWidth - 24.dp).coerceAtLeast(0.dp))
                    val placement = if (settings) {
                        val anchor = settingsAnchor - hostOrigin
                        val density = LocalDensity.current
                        val top = if (maxWidth > maxHeight) 12.dp else with(density) { anchor.y.toDp() }
                        val fromRight = maxWidth - with(density) { anchor.x.toDp() }
                        Modifier.align(AbsoluteAlignment.TopRight)
                            .padding(top = top.coerceIn(0.dp, (maxHeight - 280.dp).coerceAtLeast(0.dp)), bottom = 8.dp)
                            .absolutePadding(right = fromRight.coerceIn(12.dp, (maxWidth - panelWidth - 12.dp).coerceAtLeast(12.dp)))
                            .width(panelWidth)
                    } else {
                        Modifier.align(Alignment.Center).padding(horizontal = 24.dp, vertical = 8.dp)
                            .widthIn(max = AudioPanelMaxWidth).fillMaxWidth()
                    }
                    val accessibility = if (state.acceptsPopupInput) Modifier.semantics { paneTitle = title }
                    else Modifier.clearAndSetSemantics { }
                    Surface(
                        modifier = placement.popupPanelInput(state).then(accessibility),
                        shape = RoundedCornerShape(if (settings) 20.dp else 28.dp),
                        shadowElevation = 6.dp,
                        border = if (settings) BorderStroke(Dp.Hairline, MaterialTheme.colorScheme.outlineVariant) else null
                    ) {
                        Box(Modifier.verticalScroll(rememberScrollState())) { content(destination, focus) }
                    }
                }
                LaunchedEffect(state.acceptsPopupInput) {
                    if (state.acceptsPopupInput) focus.requestFocus()
                }
            }
        }
    }
}

private fun Modifier.outsidePopupGestures(state: PlayerPopupState): Modifier = pointerInput(state) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val revision = state.beginOutsideGesture(down.uptimeMillis)
        down.consume()
        var upTime = down.uptimeMillis
        var isTap = true
        var completed = false
        try {
            do {
                val event = awaitPointerEvent()
                val first = event.changes.firstOrNull { it.id == down.id }
                if (event.changes.size != 1 || first == null || first.isConsumed ||
                    (first.position - down.position).getDistance() > viewConfiguration.touchSlop ||
                    first.position.x !in 0f..size.width.toFloat() || first.position.y !in 0f..size.height.toFloat()
                ) isTap = false
                if (first != null) upTime = first.uptimeMillis
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })

            state.finishOutsideGesture(
                revision, upTime,
                isTap && upTime - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis
            )
            completed = true
        } finally {
            if (!completed) state.finishOutsideGesture(revision, SystemClock.uptimeMillis(), isTap = false)
        }
    }
}

// Panel bounds are hit-testable even between controls. During exit, freeze the old content.
private fun Modifier.popupPanelInput(state: PlayerPopupState): Modifier = pointerInput(state) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (!state.acceptsPopupInput) event.changes.forEach { it.consume() }
        }
    }
}
