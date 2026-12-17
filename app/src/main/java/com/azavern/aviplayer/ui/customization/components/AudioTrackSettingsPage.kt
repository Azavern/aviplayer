package com.azavern.aviplayer.ui.customization.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.AudioTrackScope
import com.azavern.aviplayer.data.model.AudioTrackSettings
import com.azavern.aviplayer.data.model.StoredFolderAudio
import com.azavern.aviplayer.ui.components.audioTrackScopeLabel
import java.text.Collator
import java.util.Locale

private val AudioLanguageLocale = Locale.forLanguageTag("id")

@Composable
internal fun AudioTrackSettingsPage(
    settings: AudioTrackSettings?,
    folders: List<StoredFolderAudio>,
    failed: Boolean,
    onLayer: (AudioTrackScope, Boolean) -> Unit,
    onDefaultScope: (AudioTrackScope) -> Unit,
    onGlobalLanguage: (String?) -> Unit,
    onClearFolder: (String) -> Unit,
    onResetVideos: () -> Unit
) {
    var languageOpen by rememberSaveable { mutableStateOf(false) }
    var resetOpen by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (failed) Text(
            stringResource(R.string.audio_track_preferences_failed),
            color = MaterialTheme.colorScheme.error
        )
        if (settings == null) {
            if (!failed) CircularProgressIndicator()
            return@Column
        }
        PreferenceSwitch(R.string.audio_track_use_file, settings.useVideo) { onLayer(AudioTrackScope.FILE, it) }
        PreferenceSwitch(R.string.audio_track_use_folder, settings.useFolder) { onLayer(AudioTrackScope.FOLDER, it) }
        PreferenceSwitch(R.string.audio_track_use_global, settings.useGlobal) { onLayer(AudioTrackScope.GLOBAL, it) }
        Text(stringResource(R.string.audio_track_default_scope), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AudioTrackScope.entries.forEach { scope ->
                FilterChip(
                    selected = settings.defaultScope == scope,
                    onClick = { onDefaultScope(scope) },
                    label = { Text(stringResource(audioTrackScopeLabel(scope))) }
                )
            }
        }
        TextButton(onClick = { languageOpen = true }) {
            Text(stringResource(R.string.audio_track_global_current, audioLanguageLabel(settings.globalLanguage)))
        }
        Text(stringResource(R.string.audio_track_saved_folders), style = MaterialTheme.typography.titleMedium)
        if (folders.isEmpty()) Text(stringResource(R.string.audio_track_no_folders))
        folders.forEach { folder ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.audio_track_folder_preference, folder.key, audioLanguageLabel(folder.language)),
                    Modifier.weight(1f)
                )
                TextButton(onClick = { onClearFolder(folder.key) }) {
                    Text(stringResource(R.string.audio_track_remove))
                }
            }
        }
        TextButton(onClick = { resetOpen = true }) { Text(stringResource(R.string.audio_track_reset_videos)) }
    }

    if (settings != null && languageOpen) {
        AudioLanguageDialog(
            onChoose = { language ->
                onGlobalLanguage(language)
                languageOpen = false
            },
            onDismiss = { languageOpen = false }
        )
    }
    if (settings != null && resetOpen) {
        AlertDialog(
            onDismissRequest = { resetOpen = false },
            title = { Text(stringResource(R.string.audio_track_reset_videos)) },
            text = { Text(stringResource(R.string.audio_track_reset_message)) },
            confirmButton = {
                TextButton(onClick = { resetOpen = false; onResetVideos() }) {
                    Text(stringResource(R.string.audio_track_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { resetOpen = false }) {
                    Text(stringResource(R.string.home_dialog_cancel))
                }
            }
        )
    }
}

@Composable
private fun PreferenceSwitch(text: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(text), Modifier.weight(1f))
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
private fun audioLanguageLabel(language: String?): String =
    if (language == null) stringResource(R.string.audio_track_auto)
    else Locale.forLanguageTag(language).getDisplayLanguage(AudioLanguageLocale).ifBlank { language }

@Composable
private fun AudioLanguageDialog(onChoose: (String?) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val auto = stringResource(R.string.audio_track_auto)
    val languages = remember {
        val collator = Collator.getInstance(AudioLanguageLocale)
        Locale.getISOLanguages().map { code ->
            code to Locale.forLanguageTag(code).getDisplayLanguage(AudioLanguageLocale).ifBlank { code }
        }.sortedWith { a, b -> collator.compare(a.second, b.second) }
    }
    val search = query.trim()
    val matches = remember(search) {
        languages.filter { (code, label) -> label.contains(search, true) || code.contains(search, true) }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.audio_track_choose_language)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.audio_track_search_language)) }
                )
                LazyColumn(Modifier.heightIn(max = 260.dp)) {
                    if (auto.contains(search, true)) item {
                        TextButton(onClick = { onChoose(null) }) { Text(auto) }
                    }
                    items(matches, key = { it.first }) { (code, label) ->
                        TextButton(onClick = { onChoose(code) }) { Text(label) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.player_audio_close)) }
        }
    )
}
