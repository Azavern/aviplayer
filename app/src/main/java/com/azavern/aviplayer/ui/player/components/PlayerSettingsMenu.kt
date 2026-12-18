package com.azavern.aviplayer.ui.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.PlaybackMode
import com.azavern.aviplayer.ui.components.SettingsSlider

private val ModeTapSize = 48.dp
private val ModeSpacing = 4.dp
private val PlaybackModeMenuOrder = listOf(
    PlaybackMode.LOOP_ALL,
    PlaybackMode.SINGLE_LOOP,
    PlaybackMode.SHUFFLE,
    PlaybackMode.SINGLE_PLAY
)

@Composable
internal fun PlayerSettingsMenu(
    volume: Float,
    onVolumeChange: (Float) -> Unit,
    brightness: Float,
    onBrightnessChange: (Float) -> Unit,
    playbackMode: PlaybackMode,
    onPlaybackModeSelected: (PlaybackMode) -> Unit,
    onOpenAudioTracks: () -> Unit,
    onOpenSubtitle: () -> Unit,
    onOpenAbRepeat: () -> Unit,
    autoPip: Boolean, pipSupported: Boolean,
    onEnterPip: () -> Unit, onAutoPipChanged: (Boolean) -> Unit,
    autoBackgroundAudio: Boolean,
    onEnterBackgroundAudio: () -> Unit, onAutoBackgroundChanged: (Boolean) -> Unit,
    audioButtonModifier: Modifier = Modifier,
    subtitleButtonModifier: Modifier = Modifier,
    abButtonModifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val autoPipLabel = stringResource(R.string.player_pip_auto)
    val autoBackgroundLabel = stringResource(R.string.player_background_auto)
    Column(Modifier.padding(vertical = 8.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            PlayerSettingsSlider(
                label = stringResource(R.string.player_menu_volume),
                value = volume,
                onValueChange = onVolumeChange,
                panelColor = colors.surface
            )
            PlayerSettingsSlider(
                label = stringResource(R.string.player_menu_brightness),
                value = brightness,
                onValueChange = onBrightnessChange,
                panelColor = colors.surface
            )

            HorizontalDivider(
                modifier = Modifier.padding(bottom = 12.dp),
                color = colors.outlineVariant
            )
            Text(
                text = stringResource(R.string.player_menu_playback_mode),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            PlaybackModeChoices(playbackMode, onPlaybackModeSelected)
        }
        HorizontalDivider()
        DropdownMenuItem(text = { Text(stringResource(R.string.player_background)) }, onClick = onEnterBackgroundAudio)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(autoBackgroundLabel, modifier = Modifier.weight(1f))
            androidx.compose.material3.Switch(checked = autoBackgroundAudio, onCheckedChange = onAutoBackgroundChanged,
                modifier = Modifier.semantics { contentDescription = autoBackgroundLabel })
        }
        DropdownMenuItem(text = { Text(stringResource(R.string.player_pip)) }, onClick = onEnterPip, enabled = pipSupported)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(stringResource(R.string.player_pip_auto), modifier = Modifier.weight(1f))
            androidx.compose.material3.Switch(checked = autoPip, onCheckedChange = onAutoPipChanged, enabled = pipSupported,
                modifier = Modifier.semantics { contentDescription = autoPipLabel })
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.player_audio_tracks)) },
            onClick = onOpenAudioTracks,
            modifier = audioButtonModifier
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.player_subtitle)) },
            onClick = onOpenSubtitle,
            modifier = subtitleButtonModifier
        )
        DropdownMenuItem(text = { Text(stringResource(R.string.player_ab_repeat)) }, onClick = onOpenAbRepeat, modifier = abButtonModifier)
    }
}

@Composable
private fun PlayerSettingsSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    panelColor: Color
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface
    )
    SettingsSlider(
        label = label,
        value = value.coerceIn(0f, 1f),
        onValueChange = onValueChange,
        containerColor = panelColor
    )
}

@Composable
private fun PlaybackModeChoices(
    playbackMode: PlaybackMode,
    onPlaybackModeSelected: (PlaybackMode) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    FlowRow(
        modifier = Modifier.fillMaxWidth().clip(shape).background(colors.surfaceVariant)
            .padding(ModeSpacing).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ModeSpacing, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(ModeSpacing)
    ) {
        PlaybackModeMenuOrder.forEach { mode ->
            val selected = mode == playbackMode
            val indicator = if (selected) {
                Modifier.border(1.dp, colors.onSecondaryContainer, CircleShape)
            } else Modifier
            Box(
                modifier = Modifier.size(ModeTapSize)
                    .clip(CircleShape)
                    .background(if (selected) colors.secondaryContainer else Color.Transparent)
                    .then(indicator)
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { onPlaybackModeSelected(mode) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = playbackModeIcon(mode),
                    contentDescription = stringResource(playbackModeLabelRes(mode)),
                    tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
                )
            }
        }
    }
}

private fun playbackModeLabelRes(mode: PlaybackMode): Int = when (mode) {
    PlaybackMode.LOOP_ALL -> R.string.playback_mode_loop_all
    PlaybackMode.SHUFFLE -> R.string.playback_mode_shuffle
    PlaybackMode.SINGLE_LOOP -> R.string.playback_mode_single_loop
    PlaybackMode.SINGLE_PLAY -> R.string.playback_mode_single_play
}

private fun playbackModeIcon(mode: PlaybackMode) = when (mode) {
    PlaybackMode.LOOP_ALL -> Icons.Rounded.Repeat
    PlaybackMode.SINGLE_LOOP -> Icons.Rounded.RepeatOne
    PlaybackMode.SHUFFLE -> Icons.Rounded.Shuffle
    PlaybackMode.SINGLE_PLAY -> Icons.Rounded.SkipNext
}
