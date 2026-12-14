package com.azavern.aviplayer.ui.home.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private val DetailCloseDistance = 96.dp
private const val DetailCloseFraction = 0.25f

@Stable
internal class DetailExitMotion(private val scope: CoroutineScope) {
    var pageWidth by mutableFloatStateOf(0f)
    var closing by mutableStateOf(false)
        private set

    private var dragProgress by mutableFloatStateOf(0f)
    private var animation by mutableStateOf<Animatable<Float, AnimationVector1D>?>(null)
    private var settling: Job? = null

    val progress: Float
        get() = animation?.value ?: dragProgress

    fun startDrag() {
        if (closing) return
        settling?.cancel()
        dragProgress = progress
        animation = null
    }

    fun dragBy(delta: Float) {
        if (!closing && pageWidth > 0f) {
            dragProgress = (dragProgress + delta / pageWidth).coerceIn(0f, 1f)
        }
    }

    fun restore() {
        if (!closing && progress > 0f) settleAt(0f) {}
    }

    fun close(onClosed: () -> Unit) {
        if (closing) return
        closing = true
        settleAt(1f, onClosed)
    }

    private fun settleAt(target: Float, onSettled: () -> Unit) {
        settling?.cancel()
        val next = Animatable(progress)
        animation = next
        settling = scope.launch {
            next.animateTo(target, tween(HomeBarStyle.slideMs))
            onSettled()
        }
    }
}

internal fun Modifier.detailExitBackdrop(motion: DetailExitMotion, background: Color): Modifier =
    clearAndSetSemantics { hideFromAccessibility() }.drawWithContent {
        val progress = motion.progress
        if (progress > 0f) {
            drawContent()
            drawRect(background, alpha = 0.28f * (1f - progress))
        }
    }

@Composable
internal fun Modifier.detailExitForeground(
    motion: DetailExitMotion,
    background: Color,
    enabled: Boolean,
    onClose: () -> Unit
): Modifier = onSizeChanged { motion.pageWidth = it.width.toFloat() }
    .swipeRightToCloseDetail(motion, enabled && !motion.closing, onClose)
    .graphicsLayer {
        val progress = motion.progress
        translationX = progress * size.width
        alpha = 1f - progress
    }
    .background(background)

@Composable
private fun Modifier.swipeRightToCloseDetail(
    motion: DetailExitMotion,
    enabled: Boolean,
    onClose: () -> Unit
): Modifier {
    if (!enabled) return this
    val close by rememberUpdatedState(onClose)
    return pointerInput(motion) {
        detectHorizontalDragGestures(
            onDragStart = { motion.startDrag() },
            onDragCancel = motion::restore,
            onDragEnd = {
                val threshold = minOf(DetailCloseDistance.toPx(), motion.pageWidth * DetailCloseFraction)
                if (threshold > 0 && motion.progress * motion.pageWidth >= threshold) {
                    close()
                } else {
                    motion.restore()
                }
            }
        ) { _, delta -> motion.dragBy(delta) }
    }
}
