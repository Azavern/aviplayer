package com.azavern.aviplayer.ui.customization.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.ControlLayoutConfig
import com.azavern.aviplayer.data.model.ControlSlot
import com.azavern.aviplayer.data.model.SeekConfig
import com.azavern.aviplayer.ui.customization.CustomizationViewModel.SlotPosition
import com.azavern.aviplayer.ui.theme.withInter
import com.azavern.aviplayer.ui.theme.withTabularNumbers

/**
 * Editor posisi tombol player (Milestone 7): area layout yang bisa
 * ditukar digambar sebagai baris chip slot. Ketuk satu slot untuk
 * memilih, ketuk slot lain untuk menukar — perubahan langsung
 * tersimpan dan player menerapkannya seketika.
 *
 * Area KIRI ATAS tidak ditampilkan di sini: area itu terkunci
 * (perintah Veo 2026-11-04 — tombol kembali + judul selalu tetap),
 * hanya dijelaskan lewat tombol info di samping Atas Kanan.
 *
 * Area yang daftarnya kosong tetap menampilkan satu sel "Kosong"
 * sebagai target tukar, supaya tombol bisa dipindah ke sana
 * (sel kosong itu menjadi entri EMPTY sungguhan di config).
 *
 * Di bawah area slot ada pengaturan durasi lewati double-tap
 * (maju/mundur terpisah), masih satu tab "Tombol" yang sama.
 */
@Composable
fun ControlSwapEditor(
    layout: ControlLayoutConfig,
    selectedSlotA: SlotPosition?,
    onSlotTapped: (SlotPosition) -> Unit,
    onResetLayout: () -> Unit,
    seekConfig: SeekConfig,
    onSeekForwardChanged: (Int) -> Unit,
    onSeekBackwardChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var slotHelpOpen by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        SlotAreaRow(
            label = stringResource(R.string.area_top_right),
            slots = layout.topRightSlots.ifEmpty { listOf(ControlSlot.EMPTY) },
            positionOf = { index -> SlotPosition.TopRight(index) },
            selectedSlotA = selectedSlotA,
            onSlotTapped = onSlotTapped,
            headerAction = {
                IconButton(onClick = { slotHelpOpen = true }) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = stringResource(R.string.controls_editor_info)
                    )
                }
            }
        )
        SlotAreaRow(
            label = stringResource(R.string.area_center),
            slots = layout.centerSlots.ifEmpty { listOf(ControlSlot.EMPTY) },
            positionOf = { index -> SlotPosition.Center(index) },
            selectedSlotA = selectedSlotA,
            onSlotTapped = onSlotTapped
        )
        SlotAreaRow(
            label = stringResource(R.string.area_bottom_left),
            slots = layout.bottomLeftSlots.ifEmpty { listOf(ControlSlot.EMPTY) },
            positionOf = { index -> SlotPosition.BottomLeft(index) },
            selectedSlotA = selectedSlotA,
            onSlotTapped = onSlotTapped
        )
        SlotAreaRow(
            label = stringResource(R.string.area_bottom_right),
            slots = layout.bottomRightSlots.ifEmpty { listOf(ControlSlot.EMPTY) },
            positionOf = { index -> SlotPosition.BottomRight(index) },
            selectedSlotA = selectedSlotA,
            onSlotTapped = onSlotTapped
        )

        OutlinedButton(
            onClick = onResetLayout,
            border = BorderStroke(1.dp, colors.onSurfaceVariant),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text(stringResource(R.string.controls_editor_reset))
        }

        SeekDurationSection(
            seekConfig = seekConfig,
            onSeekForwardChanged = onSeekForwardChanged,
            onSeekBackwardChanged = onSeekBackwardChanged
        )
    }

    if (slotHelpOpen) {
        SlotHelpDialog(onDismiss = { slotHelpOpen = false })
    }
}

@Composable
private fun SlotHelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.controls_editor_info)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 240.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.controls_editor_hint))
                Text(stringResource(R.string.controls_editor_top_left_locked))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.home_info_close))
            }
        }
    )
}

/**
 * Preset dan durasi kustom double-tap tersedia terpisah untuk Maju dan Mundur.
 */
@Composable
private fun SeekDurationSection(
    seekConfig: SeekConfig,
    onSeekForwardChanged: (Int) -> Unit,
    onSeekBackwardChanged: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.controls_seek_title),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() }
        )
        SeekDurationRow(
            label = stringResource(R.string.controls_seek_forward),
            selectedSeconds = seekConfig.forwardSeconds,
            onSelected = onSeekForwardChanged
        )
        SeekDurationRow(
            label = stringResource(R.string.controls_seek_backward),
            selectedSeconds = seekConfig.backwardSeconds,
            onSelected = onSeekBackwardChanged
        )
    }
}

@Composable
private fun SeekDurationRow(
    label: String,
    selectedSeconds: Int,
    onSelected: (Int) -> Unit
) {
    var customDialogOpen by rememberSaveable { mutableStateOf(false) }
    val customSelected = selectedSeconds !in SeekConfig.PRESETS
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.semantics { heading() }
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SeekConfig.PRESETS.forEach { seconds ->
                SeekChoiceChip(
                    label = stringResource(R.string.seek_option_seconds, seconds),
                    selected = seconds == selectedSeconds,
                    onClick = { onSelected(seconds) }
                )
            }
            val customLabel = if (customSelected) {
                stringResource(R.string.seek_option_custom_seconds, selectedSeconds)
            } else stringResource(R.string.seek_option_custom)
            SeekChoiceChip(
                label = customLabel,
                selected = customSelected,
                onClick = { customDialogOpen = true },
                tabularNumbers = customSelected
            )
        }
    }
    if (customDialogOpen) {
        CustomSeekDurationDialog(
            directionLabel = label,
            initialSeconds = selectedSeconds,
            onDismiss = { customDialogOpen = false },
            onSave = { seconds ->
                onSelected(seconds)
                customDialogOpen = false
            }
        )
    }
}

@Composable
private fun SeekChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tabularNumbers: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        modifier = Modifier.semantics { role = Role.RadioButton },
        border = BorderStroke(1.dp, if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant),
        colors = FilterChipDefaults.filterChipColors(
            labelColor = colors.onSurface,
            iconColor = colors.onSurfaceVariant,
            selectedContainerColor = colors.secondaryContainer,
            selectedLabelColor = colors.onSecondaryContainer,
            selectedLeadingIconColor = colors.onSecondaryContainer
        ),
        leadingIcon = {
            Icon(
                imageVector = if (selected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        label = {
            Text(
                text = label,
                style = if (tabularNumbers) LocalTextStyle.current.withTabularNumbers() else LocalTextStyle.current
            )
        }
    )
}

@Composable
private fun CustomSeekDurationDialog(
    directionLabel: String,
    initialSeconds: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var input by rememberSaveable { mutableStateOf(initialSeconds.toString()) }
    var rejectedInput by rememberSaveable { mutableStateOf(false) }
    val seconds = SeekConfig.parseCustomSeconds(input)
    val error = when {
        rejectedInput -> stringResource(R.string.seek_custom_format_error)
        seconds == null -> stringResource(
            R.string.seek_custom_range_error, SeekConfig.MIN_SECONDS, SeekConfig.MAX_SECONDS
        )
        else -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.seek_custom_title, directionLabel),
                style = LocalTextStyle.current.withInter()
            )
        },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { value ->
                    rejectedInput = !SeekConfig.acceptsInput(value)
                    if (!rejectedInput) input = value
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.seek_custom_input_label)) },
                textStyle = LocalTextStyle.current.withTabularNumbers(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = error != null,
                supportingText = if (error != null) {
                    { Text(error, style = LocalTextStyle.current.withTabularNumbers()) }
                } else null
            )
        },
        confirmButton = {
            TextButton(
                onClick = { seconds?.let(onSave) },
                enabled = error == null
            ) {
                Text(stringResource(R.string.home_dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.home_dialog_cancel))
            }
        }
    )
}

@Composable
private fun SlotAreaRow(
    label: String,
    slots: List<ControlSlot>,
    positionOf: (Int) -> SlotPosition,
    selectedSlotA: SlotPosition?,
    onSlotTapped: (SlotPosition) -> Unit,
    headerAction: (@Composable () -> Unit)? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f).semantics { heading() }
            )
            headerAction?.invoke()
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slots.forEachIndexed { index, slot ->
                val position = positionOf(index)
                SlotChip(
                    slot = slot,
                    isSelected = position == selectedSlotA,
                    hasSelection = selectedSlotA != null,
                    onClick = { onSlotTapped(position) }
                )
            }
        }
    }
}

@Composable
private fun SlotChip(
    slot: ControlSlot,
    isSelected: Boolean,
    hasSelection: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val colors = MaterialTheme.colorScheme
    val actionLabel = stringResource(
        when {
            isSelected -> R.string.controls_editor_slot_cancel
            hasSelection -> R.string.controls_editor_slot_swap
            else -> R.string.controls_editor_slot_select
        }
    )
    Surface(
        shape = shape,
        color = if (isSelected) colors.secondaryContainer else colors.surfaceVariant,
        contentColor = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant,
        border = if (isSelected) BorderStroke(2.dp, colors.onSecondaryContainer)
            else BorderStroke(1.dp, colors.onSurfaceVariant),
        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClickLabel = actionLabel, onClick = onClick)
            .semantics { selected = isSelected }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.SwapHoriz else slotIcon(slot),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(slotLabelRes(slot)),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

private fun slotIcon(slot: ControlSlot): ImageVector = when (slot) {
    ControlSlot.PLAY_PAUSE -> Icons.Rounded.PlayArrow
    ControlSlot.PREVIOUS -> Icons.Rounded.SkipPrevious
    ControlSlot.NEXT -> Icons.Rounded.SkipNext
    ControlSlot.LOCK -> Icons.Rounded.Lock
    ControlSlot.ORIENTATION -> Icons.Rounded.ScreenRotation
    ControlSlot.CAPTURE -> Icons.Rounded.PhotoCamera
    ControlSlot.SPEED -> Icons.Rounded.Speed
    ControlSlot.SCREEN_RATIO -> Icons.Rounded.AspectRatio
    ControlSlot.MUTE -> Icons.AutoMirrored.Rounded.VolumeOff
    ControlSlot.EMPTY -> Icons.Rounded.Remove
}

private fun slotLabelRes(slot: ControlSlot): Int = when (slot) {
    ControlSlot.PLAY_PAUSE -> R.string.slot_play_pause
    ControlSlot.PREVIOUS -> R.string.slot_previous
    ControlSlot.NEXT -> R.string.slot_next
    ControlSlot.LOCK -> R.string.slot_lock
    ControlSlot.ORIENTATION -> R.string.slot_orientation
    ControlSlot.CAPTURE -> R.string.slot_capture
    ControlSlot.SPEED -> R.string.slot_speed
    ControlSlot.SCREEN_RATIO -> R.string.slot_screen_ratio
    ControlSlot.MUTE -> R.string.slot_mute
    ControlSlot.EMPTY -> R.string.slot_empty
}
