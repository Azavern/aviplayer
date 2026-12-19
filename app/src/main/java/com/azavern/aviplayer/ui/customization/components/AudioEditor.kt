package com.azavern.aviplayer.ui.customization.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.layout.FlowRow
import com.azavern.aviplayer.data.model.BackgroundSource
import com.azavern.aviplayer.data.model.BackgroundSourceKind
import com.azavern.aviplayer.data.model.BackgroundFailure
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.audio.AppAudioState
import com.azavern.aviplayer.audio.SplashPreview
import com.azavern.aviplayer.data.model.AudioChannel
import com.azavern.aviplayer.data.model.AudioLevel
import com.azavern.aviplayer.ui.components.SettingsSlider
import com.azavern.aviplayer.ui.theme.withTabularNumbers
import kotlin.math.roundToInt

private val AudioSpacing = 16.dp
private val AudioTouchHeight = 48.dp

@Composable
fun AudioEditor(
    audio: AppAudioState,
    saveFailed: Boolean,
    onEnabledChange: (AudioChannel, Boolean) -> Unit,
    onVolumeChange: (AudioChannel, Int) -> Unit,
    sourceBusy: Boolean,
    sourceFailure: BackgroundFailure?,
    onChooseFile: () -> Unit,
    onChooseFolder: () -> Unit,
    onDefaultSource: () -> Unit,
    onCancelSource: () -> Unit,
    onPreview: () -> Unit,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(AudioSpacing),
        verticalArrangement = Arrangement.spacedBy(AudioSpacing)
    ) {
        val config = audio.config
        when {
            audio.readFailed -> {
                AudioMessage(stringResource(R.string.audio_read_failed))
                TextButton(onClick = onRetry) { Text(stringResource(R.string.audio_retry)) }
            }
            config == null -> CircularProgressIndicator()
            else -> {
                AudioLevelCard(
                    title = stringResource(R.string.audio_splash_title),
                    level = config.splash,
                    onEnabledChange = { onEnabledChange(AudioChannel.SPLASH, it) },
                    onVolumeChange = { onVolumeChange(AudioChannel.SPLASH, it) }
                ) {
                    OutlinedButton(
                        onClick = onPreview,
                        enabled = config.splash.gain > 0f && audio.preview != SplashPreview.PLAYING
                    ) {
                        Text(
                            stringResource(
                                if (audio.preview == SplashPreview.PLAYING) R.string.audio_preview_playing
                                else R.string.audio_preview
                            )
                        )
                    }
                    if (audio.preview == SplashPreview.UNAVAILABLE && !audio.playbackFailed) {
                        AudioMessage(stringResource(R.string.audio_preview_unavailable))
                    }
                }
                AudioLevelCard(
                    title = stringResource(R.string.audio_background_title),
                    level = config.background,
                    onEnabledChange = { onEnabledChange(AudioChannel.BACKGROUND, it) },
                    onVolumeChange = { onVolumeChange(AudioChannel.BACKGROUND, it) }
                ) {
                    if (sourceFailure != null) AudioMessage(stringResource(R.string.audio_source_selection_failed))
                    BackgroundSourceEditor(config.source, audio.currentTrack, sourceBusy, sourceFailure ?: audio.backgroundFailure,
                        onChooseFile, onChooseFolder, onDefaultSource, onCancelSource, onRetry)
                }
                if (saveFailed) AudioMessage(stringResource(R.string.audio_save_failed))
                if (audio.playbackFailed) {
                    AudioMessage(stringResource(R.string.audio_playback_failed))
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.audio_retry)) }
                }
            }
        }
    }
}

@Composable
private fun AudioLevelCard(
    title: String,
    level: AudioLevel,
    onEnabledChange: (Boolean) -> Unit,
    onVolumeChange: (Int) -> Unit,
    actions: @Composable () -> Unit = {}
) {
    val cardColors = CardDefaults.cardColors()
    Card(modifier = Modifier.fillMaxWidth(), colors = cardColors) {
        Column(modifier = Modifier.padding(AudioSpacing)) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = AudioTouchHeight)
                    .toggleable(level.enabled, role = Role.Switch, onValueChange = onEnabledChange),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AudioSpacing)
            ) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(checked = level.enabled, onCheckedChange = null)
            }
            val volumeLabel = stringResource(R.string.audio_volume, title)
            Text(
                stringResource(R.string.audio_percent, level.percent),
                style = MaterialTheme.typography.bodyMedium.withTabularNumbers()
            )
            SettingsSlider(
                label = volumeLabel,
                value = level.percent.toFloat(),
                onValueChange = { onVolumeChange(it.roundToInt()) },
                containerColor = cardColors.containerColor,
                enabled = level.enabled,
                valueRange = 0f..100f
            )
            actions()
        }
    }
}

@Composable
private fun BackgroundSourceEditor(
    source: BackgroundSource, currentTrack: String?, busy: Boolean, failure: BackgroundFailure?,
    onFile: () -> Unit, onFolder: () -> Unit, onDefault: () -> Unit, onCancel: () -> Unit, onRetry: () -> Unit
) {
    Text(stringResource(R.string.audio_source_title), style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BackgroundSourceKind.entries.forEach { kind ->
            val label = when (kind) {
                BackgroundSourceKind.DEFAULT -> R.string.audio_source_default
                BackgroundSourceKind.FILE -> R.string.audio_source_file
                BackgroundSourceKind.FOLDER -> R.string.audio_source_folder
            }
            FilterChip(selected = source.kind == kind, enabled = !busy,
                onClick = { when (kind) {
                    BackgroundSourceKind.DEFAULT -> onDefault()
                    BackgroundSourceKind.FILE -> onFile()
                    BackgroundSourceKind.FOLDER -> onFolder()
                } }, label = { Text(stringResource(label)) })
        }
    }
    Text(if (source.kind == BackgroundSourceKind.DEFAULT) stringResource(R.string.audio_source_bundled_name)
        else source.name ?: stringResource(R.string.audio_source_unknown), style = MaterialTheme.typography.bodyMedium,
        maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    if (currentTrack != null) Text(stringResource(R.string.audio_source_playing, currentTrack),
        style = MaterialTheme.typography.bodySmall, maxLines = 2,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    Text(stringResource(R.string.audio_source_help), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (busy) {
        CircularProgressIndicator()
        Text(stringResource(R.string.audio_source_checking))
        TextButton(onClick = onCancel) { Text(stringResource(R.string.audio_source_cancel)) }
    }
    if (failure != null) AudioMessage(stringResource(when (failure) {
        BackgroundFailure.PERMISSION -> R.string.audio_source_permission
        BackgroundFailure.UNAVAILABLE -> R.string.audio_source_unavailable
        BackgroundFailure.EMPTY -> R.string.audio_source_empty
        BackgroundFailure.FORMAT -> R.string.audio_source_format
        BackgroundFailure.DECODE -> R.string.audio_source_decode
        BackgroundFailure.STORAGE -> R.string.audio_save_failed
    }))
    if (!busy && source.kind != BackgroundSourceKind.DEFAULT) {
        TextButton(onClick = onRetry) { Text(stringResource(R.string.audio_source_refresh)) }
    }
}

@Composable
private fun AudioMessage(message: String) {
    Text(
        message,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}
