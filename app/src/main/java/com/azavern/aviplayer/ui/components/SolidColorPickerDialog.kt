package com.azavern.aviplayer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import java.util.Locale

private const val RGBMask = 0xFFFFFFL
private const val OpaqueAlpha = 0xFF000000L
private const val MaxHue = 359.999f

internal fun solidArgb(color: Color): Long = OpaqueAlpha or (color.toArgb().toLong() and RGBMask)

internal fun solidColorHex(argb: Long): String = String.format(Locale.ROOT, "#%06X", argb and RGBMask)

internal fun parseSolidColorHex(input: String): Long? {
    val hex = input.trim().removePrefix("#")
    if (hex.length != 6 || !hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
    return hex.toLongOrNull(16)?.let { OpaqueAlpha or it }
}

private fun hsv(argb: Long): FloatArray =
    FloatArray(3).also { android.graphics.Color.colorToHSV(argb.toInt(), it) }

@Composable
internal fun SolidColorPickerDialog(
    title: String,
    argb: Long,
    onColorChange: (Long) -> Unit,
    onDismiss: () -> Unit,
    warning: String? = null
) {
    val initial = remember { hsv(argb) }
    var hue by rememberSaveable { mutableFloatStateOf(initial[0]) }
    var saturation by rememberSaveable { mutableFloatStateOf(initial[1]) }
    var brightness by rememberSaveable { mutableFloatStateOf(initial[2]) }
    var hex by rememberSaveable { mutableStateOf(solidColorHex(argb)) }
    var lastApplied by rememberSaveable { mutableLongStateOf(argb) }
    val parsed = parseSolidColorHex(hex)

    fun syncHsv(color: Long) {
        val values = hsv(color)
        // Grays have no hue. Keep the chosen hue for when saturation increases again.
        if (values[1] > 0f && values[2] > 0f) hue = values[0]
        saturation = values[1]
        brightness = values[2]
    }

    LaunchedEffect(argb) {
        if (argb != lastApplied) {
            lastApplied = argb
            syncHsv(argb)
            hex = solidColorHex(argb)
        }
    }

    fun applyColor(color: Long) {
        if (lastApplied != color) {
            lastApplied = color
            onColorChange(color)
        }
    }

    fun applyGestureColor() {
        val next = solidArgb(Color.hsv(hue, saturation, brightness))
        hex = solidColorHex(next)
        applyColor(next)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    SaturationBrightnessSquare(hue, saturation, brightness) { s, v ->
                        saturation = s
                        brightness = v
                        applyGestureColor()
                    }
                }
                val hueLabel = stringResource(R.string.color_picker_hue)
                Text(hueLabel, style = MaterialTheme.typography.labelLarge)
                val hueTrack = remember {
                    Brush.horizontalGradient((0..6).map { Color.hsv((it * 60f) % 360f, 1f, 1f) })
                }
                SettingsSlider(
                    label = hueLabel,
                    value = hue,
                    onValueChange = { hue = it.coerceAtMost(MaxHue); applyGestureColor() },
                    containerColor = MaterialTheme.colorScheme.surface,
                    valueRange = 0f..MaxHue,
                    trackBrush = hueTrack
                )
                OutlinedTextField(
                    value = hex,
                    onValueChange = { input ->
                        hex = input.take(32)
                        parseSolidColorHex(hex)?.let { next ->
                            syncHsv(next)
                            applyColor(next)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.color_picker_hex)) },
                    singleLine = true,
                    isError = parsed == null,
                    supportingText = if (parsed == null) {
                        { Text(stringResource(R.string.color_picker_hex_error)) }
                    } else null
                )
                if (warning != null) Text(warning, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.home_info_close)) }
        }
    )
}

@Composable
private fun SaturationBrightnessSquare(
    hue: Float,
    saturation: Float,
    brightness: Float,
    onChange: (Float, Float) -> Unit
) {
    val update by rememberUpdatedState(onChange)
    val label = stringResource(R.string.color_picker_square)
    val horizontal = remember(hue) {
        Brush.horizontalGradient(listOf(Color.White, Color.hsv(hue, 1f, 1f)))
    }
    val vertical = remember { Brush.verticalGradient(listOf(Color.Transparent, Color.Black)) }
    Canvas(
        Modifier.widthIn(max = 232.dp).fillMaxWidth().aspectRatio(1f)
            .semantics { contentDescription = label }
            .pointerInput(Unit) {
                fun move(position: Offset) {
                    if (size.width <= 0 || size.height <= 0) return
                    update(
                        (position.x / size.width).coerceIn(0f, 1f),
                        1f - (position.y / size.height).coerceIn(0f, 1f)
                    )
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    move(down.position)
                    drag(down.id) { change ->
                        change.consume()
                        move(change.position)
                    }
                }
            }
    ) {
        drawRect(horizontal)
        drawRect(vertical)
        val radius = minOf(7.dp.toPx(), size.minDimension / 2f)
        val center = Offset(
            (size.width * saturation).coerceIn(radius, size.width - radius),
            (size.height * (1f - brightness)).coerceIn(radius, size.height - radius)
        )
        drawCircle(Color.Black, radius - 1.dp.toPx(), center, style = Stroke(3.dp.toPx()))
        drawCircle(Color.White, radius - 1.dp.toPx(), center, style = Stroke(1.dp.toPx()))
    }
}
