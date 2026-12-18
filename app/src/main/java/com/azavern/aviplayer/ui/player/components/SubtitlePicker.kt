package com.azavern.aviplayer.ui.player.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.SubtitleFailure
import com.azavern.aviplayer.data.model.SubtitleOutline
import com.azavern.aviplayer.data.model.SubtitleFolder
import com.azavern.aviplayer.ui.player.PlayerSubtitleState

@Composable
internal fun SubtitlePicker(
    state: PlayerSubtitleState,
    folders: List<SubtitleFolder>,
    onAddFolder: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    outline: SubtitleOutline,
    focus: FocusRequester,
    onChoose: () -> Unit,
    onDisable: () -> Unit,
    onSelect: (String) -> Unit,
    onOutlineChanged: (SubtitleOutline) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(20.dp)) {
        Text(stringResource(R.string.player_subtitle), style = MaterialTheme.typography.headlineSmall)
        val status = when {
            state.loading -> stringResource(R.string.player_subtitle_loading)
            state.activeDocumentUri != null || state.isOff || state.failure != null -> null
            else -> stringResource(R.string.player_subtitle_default)
        }
        if (status != null) Text(status, Modifier.padding(top = 12.dp))
        state.failure?.let { failure ->
            Text(
                text = stringResource(subtitleFailureText(failure)),
                modifier = Modifier.padding(top = 12.dp),
                color = MaterialTheme.colorScheme.error
            )
        }
        Column(Modifier.selectableGroup()) {
            SubtitleChoice(
                label = stringResource(R.string.player_subtitle_off),
                selected = state.isOff,
                enabled = !state.loading,
                onClick = onDisable
            )
            for (document in state.documents) {
                key(document.documentUri) {
                    SubtitleChoice(
                        label = document.name ?: stringResource(R.string.player_subtitle_saved_file),
                        detail = if (document.available) null else stringResource(R.string.player_subtitle_missing),
                        selected = document.documentUri == state.activeDocumentUri,
                        enabled = document.available && !state.loading,
                        onClick = { onSelect(document.documentUri) }
                    )
                }
            }
        }
        TextButton(
            onClick = onChoose,
            enabled = !state.loading,
            modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp).focusRequester(focus)
        ) {
            Text(stringResource(R.string.player_subtitle_pick))
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Text(stringResource(R.string.player_subtitle_folders), style = MaterialTheme.typography.titleSmall)
        for (folder in folders) {
            key(folder.uri) {
                Column(Modifier.fillMaxWidth()) {
                    Text(folder.name)
                    if (!folder.available) Text(stringResource(R.string.player_subtitle_missing))
                    TextButton(onClick = { onRemoveFolder(folder.uri) }, enabled = !state.loading) {
                        Text(stringResource(R.string.player_subtitle_remove_folder))
                    }
                }
            }
        }
        TextButton(onClick = onAddFolder, enabled = !state.loading) {
            Text(stringResource(R.string.player_subtitle_add_folder))
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Text(
            stringResource(R.string.player_subtitle_outline),
            style = MaterialTheme.typography.titleSmall
        )
        Column(Modifier.selectableGroup()) {
            for (option in SubtitleOutline.entries) {
                SubtitleChoice(
                    label = stringResource(subtitleOutlineText(option)),
                    selected = outline == option,
                    onClick = { onOutlineChanged(option) }
                )
            }
        }
    }
}

@Composable
private fun SubtitleChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    detail: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        Column(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp)) {
            Text(label)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@StringRes
private fun subtitleOutlineText(outline: SubtitleOutline): Int = when (outline) {
    SubtitleOutline.FOLLOW_FILE -> R.string.player_subtitle_outline_follow
    SubtitleOutline.ALWAYS -> R.string.player_subtitle_outline_always
    SubtitleOutline.OFF -> R.string.player_subtitle_off
}

@StringRes
internal fun subtitleFailureText(failure: SubtitleFailure): Int = when (failure) {
    SubtitleFailure.FORMAT -> R.string.player_subtitle_unsupported
    SubtitleFailure.INVALID -> R.string.player_subtitle_invalid
    SubtitleFailure.SIZE -> R.string.player_subtitle_too_large
    SubtitleFailure.PERMISSION -> R.string.player_subtitle_permission
    SubtitleFailure.UNAVAILABLE -> R.string.player_subtitle_unavailable
    SubtitleFailure.STORAGE -> R.string.player_subtitle_storage
    SubtitleFailure.PICKER -> R.string.player_subtitle_picker_unavailable
}
