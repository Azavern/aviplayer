package com.azavern.aviplayer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val SettingsThumbSize = 18.dp
private val SettingsTrackHeight = 3.dp
private val SettingsTouchHeight = 48.dp
private const val MinSliderContrast = 3f

/** Shared appearance for settings. Material handles taps, dragging, focus and progress semantics. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    containerColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    trackBrush: Brush? = null
) {
    val colors = MaterialTheme.colorScheme
    val activeColor = remember(colors.primary, colors.onSurface, containerColor, enabled) {
        when {
            !enabled -> colors.onSurface.copy(alpha = 0.38f)
            meetsSliderContrast(colors.primary, containerColor) -> colors.primary
            else -> colors.onSurface
        }
    }
    val trackColor = colors.onSurface.copy(alpha = if (enabled) 0.40f else 0.20f)

    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().heightIn(min = SettingsTouchHeight)
            .semantics { contentDescription = label },
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        thumb = { Box(Modifier.size(SettingsThumbSize).background(activeColor, CircleShape)) },
        track = { slider ->
            Canvas(Modifier.fillMaxWidth().height(SettingsTrackHeight)) {
                val corners = CornerRadius(size.height / 2f)
                if (trackBrush != null) {
                    drawRoundRect(trackBrush, cornerRadius = corners)
                    return@Canvas
                }
                drawRoundRect(trackColor, cornerRadius = corners)
                val filledWidth = size.width * slider.coercedValueAsFraction
                if (filledWidth <= 0f) return@Canvas
                val start = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - filledWidth
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(start, 0f),
                    size = Size(filledWidth, size.height),
                    cornerRadius = corners
                )
            }
        }
    )
}

// Only the rendered control uses the fallback, so the saved theme accent remains the user's choice.
private fun meetsSliderContrast(foreground: Color, background: Color): Boolean {
    val foregroundLuminance = foreground.compositeOver(background).luminance()
    val backgroundLuminance = background.luminance()
    return (maxOf(foregroundLuminance, backgroundLuminance) + 0.05f) >=
        MinSliderContrast * (minOf(foregroundLuminance, backgroundLuminance) + 0.05f)
}
