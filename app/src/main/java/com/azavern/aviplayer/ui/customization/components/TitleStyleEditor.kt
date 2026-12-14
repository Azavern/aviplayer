package com.azavern.aviplayer.ui.customization.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.ControlSlot
import com.azavern.aviplayer.data.model.PlaybackMode
import com.azavern.aviplayer.data.model.TitleConfig
import com.azavern.aviplayer.ui.components.SettingsSlider
import com.azavern.aviplayer.ui.components.SolidColorPickerDialog
import com.azavern.aviplayer.ui.components.solidColorHex
import com.azavern.aviplayer.ui.player.PlayerUiState
import com.azavern.aviplayer.ui.player.components.PlayerControlActions
import com.azavern.aviplayer.ui.player.components.TitleDisplay
import com.azavern.aviplayer.ui.theme.withTabularNumbers
import kotlinx.coroutines.delay
import java.util.Locale

private val TitleColorPresets = listOf(
    0xFFFFFFFFL, 0xFF8B7FFF, 0xFFFFD54F, 0xFF4DD0E1,
    0xFF81C784, 0xFFFFB74D, 0xFFF48FB1, 0xFFE57373
)
private val PreviewBackdrop = Color(0xFF12131F)
private val PreviewActions = PlayerControlActions(
    onPlayPause = {}, onPrevious = {}, onNext = {}, onRotate = {},
    onScreenRatio = {}, onCapture = {}, onSpeed = {}, onMute = {}, onLock = {}
)
private const val PreviewSettleMillis = 350L

@Composable
fun TitleStyleEditor(
    titleConfig: TitleConfig,
    videoName: String?,
    topRightSlots: List<ControlSlot>,
    onTitleConfigChanged: ((TitleConfig) -> TitleConfig) -> Unit,
    saveFailed: Boolean,
    onRetrySave: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var controlsPressed by remember { mutableStateOf(false) }
    var coolingDown by remember { mutableStateOf(false) }
    LaunchedEffect(titleConfig, pickerOpen) {
        coolingDown = true
        delay(PreviewSettleMillis)
        coolingDown = false
    }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val panelColors = CardDefaults.cardColors()
        Card(modifier = Modifier.weight(1f, fill = false).fillMaxWidth(), colors = panelColors) {
            val colors = MaterialTheme.colorScheme
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        controlsPressed = true
                        try {
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                            } while (event.changes.any { it.pressed })
                        } finally {
                            controlsPressed = false
                        }
                    }
                }.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val sizeLabel = stringResource(R.string.title_editor_font_size)
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(sizeLabel, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(
                                R.string.title_editor_font_sp,
                                String.format(Locale.US, "%.1f", titleConfig.fontSizeSp)
                            ),
                            style = MaterialTheme.typography.bodyMedium.withTabularNumbers()
                        )
                    }
                    SettingsSlider(
                        label = sizeLabel,
                        value = titleConfig.fontSizeSp,
                        onValueChange = { size -> onTitleConfigChanged { it.copy(fontSizeSp = size) } },
                        containerColor = panelColors.containerColor,
                        valueRange = TitleConfig.FontSizeRange,
                        steps = TitleConfig.FontSizeSteps
                    )
                }

                Column {
                    Text(stringResource(R.string.title_editor_lines), style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        modifier = Modifier.selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (lines in 1..2) {
                            val selected = titleConfig.maxLines == lines
                            FilterChip(
                                selected = selected,
                                onClick = { onTitleConfigChanged { it.copy(maxLines = lines) } },
                                modifier = Modifier.semantics { role = Role.RadioButton },
                                label = {
                                    Text(stringResource(
                                        if (lines == 1) R.string.title_editor_one_line else R.string.title_editor_two_lines
                                    ))
                                },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                } else null
                            )
                        }
                    }
                }

                EditorSwitchRow(stringResource(R.string.title_editor_bold), titleConfig.isBold) { enabled ->
                    onTitleConfigChanged { it.copy(isBold = enabled) }
                }
                EditorSwitchRow(stringResource(R.string.title_editor_marquee), titleConfig.marqueeEnabled) { enabled ->
                    onTitleConfigChanged { it.copy(marqueeEnabled = enabled) }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.title_editor_color), style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        modifier = Modifier.selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TitleColorPresets.forEach { preset ->
                            val selected = titleConfig.color == preset
                            val swatch = Color(preset)
                            val label = stringResource(R.string.title_editor_color_preset, solidColorHex(preset))
                            Box(
                                modifier = Modifier.size(48.dp).clip(CircleShape)
                                    .selectable(selected, role = Role.RadioButton) {
                                        onTitleConfigChanged { it.copy(color = preset) }
                                    }.semantics { contentDescription = label },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp).background(swatch, CircleShape)
                                        .border(
                                            if (selected) 2.dp else 1.dp,
                                            colors.onSurfaceVariant,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = if (swatch.luminance() > 0.179f) Color.Black else Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                    OutlinedButton(onClick = { pickerOpen = true }) {
                        Box(
                            Modifier.size(18.dp).background(Color(titleConfig.color), CircleShape)
                                .border(1.dp, colors.onSurfaceVariant, CircleShape)
                        )
                        Text(stringResource(R.string.title_editor_custom_color), Modifier.padding(start = 8.dp))
                    }
                }
                if (saveFailed) {
                    Text(
                        stringResource(R.string.title_editor_save_failed),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    TextButton(onClick = onRetrySave) { Text(stringResource(R.string.audio_retry)) }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            val title = videoName ?: stringResource(R.string.title_editor_preview_sample)
            Text(
                stringResource(if (videoName == null) R.string.title_editor_preview_example else R.string.title_editor_preview),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                style = MaterialTheme.typography.labelLarge
            )
            Surface(color = PreviewBackdrop) {
                TitleDisplay(
                    title = title,
                    titleConfig = titleConfig,
                    topRightSlots = topRightSlots,
                    uiState = PlayerUiState(),
                    actions = PreviewActions,
                    onBackClick = {},
                    playbackMode = PlaybackMode.LOOP_ALL,
                    onPlaybackModeSelected = {},
                    volumeLevel = 0.7f,
                    brightnessLevel = 0.7f,
                    onVolumeChange = {},
                    onBrightnessChange = {},
                    modifier = Modifier.clearAndSetSemantics { contentDescription = title },
                    previewOnly = true,
                    marqueePaused = controlsPressed || coolingDown || pickerOpen
                )
            }
        }
    }

    if (pickerOpen) {
        SolidColorPickerDialog(
            title = stringResource(R.string.title_editor_custom_color),
            argb = titleConfig.color,
            onColorChange = { color -> onTitleConfigChanged { it.copy(color = color) } },
            onDismiss = { pickerOpen = false }
        )
    }
}

@Composable
private fun EditorSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Switch(checked = checked, onCheckedChange = null)
    }
}
