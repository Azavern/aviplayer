package com.azavern.aviplayer.ui.player.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.AudioTrackScope
import com.azavern.aviplayer.data.model.normalizedAudioLanguage
import com.azavern.aviplayer.ui.components.audioTrackScopeLabel
import com.azavern.aviplayer.player.core.AudioTrackOption
import java.util.Locale

private val TrackRowMinHeight = 56.dp
private val TrackListMaxHeight = 240.dp
private val TrackRowPadding = 8.dp

@Composable
internal fun AudioTrackPicker(
    tracks: List<AudioTrackOption>?,
    loadFailed: Boolean,
    restored: Boolean,
    defaultScope: AudioTrackScope,
    folderAvailable: Boolean,
    preferencesFailed: Boolean,
    onTrackSelected: (AudioTrackScope, String?) -> Unit,
    onDismiss: () -> Unit,
    dismissButtonModifier: Modifier = Modifier
) {
    var scope by rememberSaveable(defaultScope) {
        mutableStateOf(if (!folderAvailable && defaultScope == AudioTrackScope.FOLDER) AudioTrackScope.FILE else defaultScope)
    }
    Column(Modifier.fillMaxWidth().padding(20.dp)) {
        Text(stringResource(R.string.player_audio_tracks), style = MaterialTheme.typography.headlineSmall)
        Column(Modifier.padding(top = 12.dp)) {
            if (preferencesFailed) Text(stringResource(R.string.audio_track_preferences_failed))
            when {
                loadFailed -> Text(stringResource(R.string.player_audio_load_failed))
                tracks == null -> Text(stringResource(R.string.player_audio_loading))
                tracks.isEmpty() -> Text(stringResource(R.string.player_audio_none))
                else -> {
                    if (restored) {
                        Text(stringResource(R.string.player_audio_restored))
                    } else if (tracks.size == 1) {
                        Text(stringResource(R.string.player_audio_single))
                    }
                    FlowRow(Modifier.selectableGroup()) {
                        AudioTrackScope.entries.forEach { option ->
                            FilterChip(
                                selected = scope == option,
                                onClick = { scope = option },
                                label = { Text(stringResource(audioTrackScopeLabel(option))) },
                                enabled = option != AudioTrackScope.FOLDER || folderAvailable
                            )
                        }
                    }
                    LazyColumn(Modifier.heightIn(max = TrackListMaxHeight).selectableGroup()) {
                        if (tracks.any { it.isSupported }) {
                            item {
                                TextButton(onClick = { onTrackSelected(scope, null) }) {
                                    Text(stringResource(R.string.audio_track_auto))
                                }
                            }
                        }
                        items(tracks, key = { it.id }) { track ->
                            val needsLanguage = scope != AudioTrackScope.FILE &&
                                normalizedAudioLanguage(track.language) == null
                            AudioTrackRow(track, needsLanguage, onClick = { onTrackSelected(scope, track.id) })
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss, modifier = dismissButtonModifier) {
                Text(stringResource(R.string.player_audio_close))
            }
        }
    }
}

@Composable
private fun AudioTrackRow(track: AudioTrackOption, needsLanguage: Boolean, onClick: () -> Unit) {
    val language = track.language
    val languageName = if (language == null) {
        stringResource(R.string.player_audio_unknown_language)
    } else {
        Locale.forLanguageTag(language).getDisplayLanguage(Locale.forLanguageTag("id")).ifBlank { language }
    }
    val codec = track.codec ?: stringResource(R.string.player_audio_unknown_codec)
    val channels = track.channelCount?.let { pluralStringResource(R.plurals.player_audio_channels, it, it) }
        ?: stringResource(R.string.player_audio_unknown_channels)

    Column(
        Modifier.fillMaxWidth().heightIn(min = TrackRowMinHeight)
            .selectable(
                selected = track.isSelected,
                enabled = track.isSupported && !needsLanguage,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(vertical = TrackRowPadding)
    ) {
        Text(
            track.label ?: stringResource(R.string.player_audio_numbered, track.number),
            style = MaterialTheme.typography.titleSmall
        )
        Text(
            stringResource(R.string.player_audio_details, languageName, codec, channels),
            style = MaterialTheme.typography.bodySmall
        )
        if (!track.isSupported) {
            Text(
                stringResource(R.string.player_audio_unsupported),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        } else if (needsLanguage) {
            Text(stringResource(R.string.audio_track_scope_requires_language), style = MaterialTheme.typography.bodySmall)
        }
        if (track.isSelected) {
            Text(
                stringResource(R.string.player_audio_active),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
