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
                )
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
private fun AudioMessage(message: String) {
    Text(
        message,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    )
}
