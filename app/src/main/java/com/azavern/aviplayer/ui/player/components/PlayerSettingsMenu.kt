package com.azavern.aviplayer.ui.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.PlaybackMode
import com.azavern.aviplayer.ui.components.SettingsSlider
import kotlin.math.roundToInt

private val PanelPadding = 20.dp
private val ActionHeight = 48.dp
private val ModeTapSize = 48.dp
private val ModeMenuOrder = listOf(PlaybackMode.LOOP_ALL, PlaybackMode.SINGLE_LOOP, PlaybackMode.SHUFFLE, PlaybackMode.SINGLE_PLAY)
private val AbIcon = ImageVector.Builder("AbRange", 24.dp, 24.dp, 24f, 24f).apply {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
        moveTo(4f, 5f); lineTo(4f, 19f)
        moveTo(20f, 5f); lineTo(20f, 19f)
        moveTo(4f, 12f); lineTo(7f, 12f)
        moveTo(11f, 12f); lineTo(13f, 12f)
        moveTo(17f, 12f); lineTo(20f, 12f)
    }
}.build()

@Composable
internal fun PlayerSettingsMenu(
    volume: Float, onVolumeChange: (Float) -> Unit,
    brightness: Float, onBrightnessChange: (Float) -> Unit,
    playbackMode: PlaybackMode, onPlaybackModeSelected: (PlaybackMode) -> Unit,
    onOpenAudioTracks: () -> Unit, onOpenSubtitle: () -> Unit, onOpenAbRepeat: () -> Unit,
    autoPip: Boolean, pipSupported: Boolean,
    onEnterPip: () -> Unit, onAutoPipChanged: (Boolean) -> Unit,
    autoBackgroundAudio: Boolean,
    onEnterBackgroundAudio: () -> Unit, onAutoBackgroundChanged: (Boolean) -> Unit,
    landscape: Boolean, rightCollapsed: Boolean, onRightCollapsedChanged: (Boolean) -> Unit,
    audioButtonModifier: Modifier = Modifier,
    subtitleButtonModifier: Modifier = Modifier,
    abButtonModifier: Modifier = Modifier
) {
    val left: @Composable () -> Unit = {
        Column(Modifier.padding(horizontal = PanelPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PlayerSettingsSlider(stringResource(R.string.player_menu_volume), volume, onVolumeChange)
            PlayerSettingsSlider(stringResource(R.string.player_menu_brightness), brightness, onBrightnessChange)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            PlaybackModeChoices(playbackMode, onPlaybackModeSelected)
        }
    }
    val right: @Composable () -> Unit = {
        Column(Modifier.padding(vertical = 4.dp)) {
            MenuAction(stringResource(R.string.player_background), Icons.Rounded.Headphones, onEnterBackgroundAudio)
            MenuToggle(stringResource(R.string.player_background_auto), autoBackgroundAudio, onAutoBackgroundChanged)
            HorizontalDivider(Modifier.padding(start = 56.dp, end = PanelPadding), color = MaterialTheme.colorScheme.outlineVariant)
            MenuAction(stringResource(R.string.player_pip), Icons.Rounded.PictureInPictureAlt, onEnterPip, enabled = pipSupported)
            MenuToggle(stringResource(R.string.player_pip_auto), autoPip, onAutoPipChanged, enabled = pipSupported)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            MenuAction(stringResource(R.string.player_audio_tracks), Icons.Rounded.MusicNote,
                onOpenAudioTracks, audioButtonModifier, destination = true)
            MenuAction(stringResource(R.string.player_subtitle), Icons.Rounded.Subtitles,
                onOpenSubtitle, subtitleButtonModifier, destination = true)
            MenuAction(stringResource(R.string.player_ab_repeat), AbIcon,
                onOpenAbRepeat, abButtonModifier, destination = true)
        }
    }
    if (landscape) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(Modifier.weight(1f)) { left() }
            if (!rightCollapsed) {
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.weight(1f)) { right() }
            }
            Box(Modifier.width(48.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                IconButton(
                    onClick = { onRightCollapsedChanged(!rightCollapsed) },
                    modifier = if (rightCollapsed) audioButtonModifier.then(subtitleButtonModifier).then(abButtonModifier) else Modifier
                ) {
                    Icon(if (rightCollapsed) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                        stringResource(if (rightCollapsed) R.string.player_menu_expand else R.string.player_menu_collapse))
                }
            }
        }
    } else {
        Column { left(); HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant); right() }
    }
}

@Composable
private fun MenuAction(
    label: String, icon: ImageVector, onClick: () -> Unit,
    modifier: Modifier = Modifier, destination: Boolean = false, enabled: Boolean = true
) {
    DropdownMenuItem(
        text = { Text(label, style = MaterialTheme.typography.bodyMedium) },
        onClick = onClick, enabled = enabled,
        leadingIcon = { Icon(icon, null, Modifier.size(22.dp)) },
        trailingIcon = if (destination) ({ Icon(Icons.Rounded.ChevronRight, null, Modifier.size(20.dp)) }) else null,
        modifier = modifier.heightIn(min = ActionHeight),
        contentPadding = PaddingValues(horizontal = PanelPadding)
    )
}

@Composable
private fun MenuToggle(label: String, checked: Boolean, onChecked: (Boolean) -> Unit, enabled: Boolean = true) {
    Row(Modifier.fillMaxWidth().heightIn(min = ActionHeight)
        .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChecked)
        .padding(start = 56.dp, end = PanelPadding),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f))
        Switch(checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun PlayerSettingsSlider(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.player_menu_percent, (value.coerceIn(0f, 1f) * 100).roundToInt()),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"))
        }
        SettingsSlider(label, value.coerceIn(0f, 1f), onValueChange, MaterialTheme.colorScheme.surface)
    }
}

@Composable
private fun PlaybackModeChoices(mode: PlaybackMode, onSelected: (PlaybackMode) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.player_menu_playback_mode), Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Text(stringResource(playbackModeLabelRes(mode)), Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(colors.surfaceContainerLowest)
            .padding(4.dp).selectableGroup()) {
            ModeMenuOrder.forEach { choice ->
                val selected = choice == mode
                Box(Modifier.weight(1f).height(ModeTapSize).clip(RoundedCornerShape(12.dp))
                    .background(if (selected) colors.primary else Color.Transparent)
                    .then(if (selected) Modifier.border(1.dp, colors.onPrimary.copy(alpha = 0.5f), RoundedCornerShape(12.dp)) else Modifier)
                    .selectable(selected, role = Role.RadioButton, onClick = { onSelected(choice) }),
                    contentAlignment = Alignment.Center) {
                    Icon(playbackModeIcon(choice), stringResource(playbackModeLabelRes(choice)),
                        tint = if (selected) colors.onPrimary else colors.onSurfaceVariant)
                }
            }
        }
    }
}

private fun playbackModeLabelRes(mode: PlaybackMode): Int = when (mode) {
    PlaybackMode.LOOP_ALL -> R.string.playback_mode_loop_all
    PlaybackMode.SINGLE_LOOP -> R.string.playback_mode_single_loop
    PlaybackMode.SHUFFLE -> R.string.playback_mode_shuffle
    PlaybackMode.SINGLE_PLAY -> R.string.playback_mode_single_play
}
private fun playbackModeIcon(mode: PlaybackMode) = when (mode) {
    PlaybackMode.LOOP_ALL -> Icons.Rounded.Repeat
    PlaybackMode.SINGLE_LOOP -> Icons.Rounded.RepeatOne
    PlaybackMode.SHUFFLE -> Icons.Rounded.Shuffle
    PlaybackMode.SINGLE_PLAY -> Icons.Rounded.SkipNext
}
