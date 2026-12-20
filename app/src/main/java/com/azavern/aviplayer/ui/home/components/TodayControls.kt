package com.azavern.aviplayer.ui.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import com.azavern.aviplayer.ui.theme.PopupAppearance
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.ui.home.HomeUiState
import com.azavern.aviplayer.ui.theme.withInter
import com.azavern.aviplayer.ui.theme.withManrope

@Composable
fun TodayControls(state: HomeUiState, onRestore: () -> Unit, onCopy: () -> Unit, onToggle: (Boolean) -> Unit, interactive: Boolean = true) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var infoOpen by rememberSaveable { mutableStateOf(false) }
    val busy = state.playlistWriteBusy || state.todayLoading || !interactive
    LaunchedEffect(busy, interactive) {
        if (busy) expanded = false
        if (!interactive) infoOpen = false
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                FilledTonalButton(onClick = { expanded = !expanded }, enabled = !busy, shape = PopupAppearance.FieldShape, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.today_actions), style = MaterialTheme.typography.labelLarge.withManrope(), modifier = Modifier.weight(1f, fill = false), maxLines = 2)
                    Icon(if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null)
                }
                DropdownMenu(expanded = expanded && !busy, onDismissRequest = { expanded = false },
                    shape = PopupAppearance.MenuShape, containerColor = PopupAppearance.menuColor,
                    tonalElevation = 0.dp, shadowElevation = PopupAppearance.MenuShadow) {
                    DropdownMenuItem(
                        text = { Text(stringResource(if (state.playlists.any { it.isToday }) R.string.today_restore else R.string.today_create)) },
                        leadingIcon = { Icon(Icons.Outlined.Restore, null) },
                        onClick = { expanded = false; onRestore() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.today_copy)) },
                        leadingIcon = { Icon(Icons.Outlined.Save, null) },
                        onClick = { expanded = false; onCopy() }
                    )
                    HorizontalDivider(Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                    DropdownMenuItem(text = { Text(stringResource(R.string.today_auto_remove)) },
                        leadingIcon = { Checkbox(checked = state.todayAutoRemove, onCheckedChange = null) },
                        onClick = { expanded = false; onToggle(!state.todayAutoRemove) })
                }
            }
            FilledTonalButton(
                onClick = { expanded = false; infoOpen = true }, enabled = interactive,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Outlined.Info, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.today_info_action))
            }
        }
        if (interactive && (state.playlistWriteBusy || state.todayLoading)) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (state.todayError) Text(stringResource(R.string.today_refresh_error), color = MaterialTheme.colorScheme.error)
    }
    if (infoOpen && interactive) AlertDialog(
        modifier = Modifier.shadow(PopupAppearance.DialogShadow, PopupAppearance.DialogShape),
        shape = PopupAppearance.DialogShape, containerColor = PopupAppearance.dialogColor, tonalElevation = 0.dp,
        onDismissRequest = { infoOpen = false },
        title = { Text(stringResource(R.string.today_info_title), style = MaterialTheme.typography.headlineSmall.withManrope()) },
        text = { Text(stringResource(R.string.today_help), style = MaterialTheme.typography.bodyLarge.withInter(), modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) },
        confirmButton = { TextButton(onClick = { infoOpen = false }) { Text(stringResource(R.string.today_info_close)) } }
    )
}

@Composable
fun TodayCopyDialog(state: HomeUiState, onMode: (Int) -> Unit, onVideo: (String) -> Unit, onSave: () -> Unit, onClose: () -> Unit) {
    val day = state.todayCopyDay ?: return
    val busy = state.playlistWriteBusy
    val remaining = state.playlists.firstOrNull { it.isToday }?.videoCount ?: 0
    AlertDialog(onDismissRequest = { if (!busy) onClose() },
        modifier = Modifier.shadow(PopupAppearance.DialogShadow, PopupAppearance.DialogShape),
        shape = PopupAppearance.DialogShape, containerColor = PopupAppearance.dialogColor, tonalElevation = 0.dp,
        title = { Text(stringResource(R.string.today_copy)) },
        text = {
            LazyColumn(Modifier.heightIn(max = 440.dp)) {
                item { Text(day, style = MaterialTheme.typography.bodySmall) }
                items(listOf(0, 1, 2)) { mode ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(enabled = !busy) { onMode(mode) }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = state.todayCopyMode == mode, onClick = null)
                        Text(stringResource(when(mode) { 0 -> R.string.today_copy_remaining; 1 -> R.string.today_copy_all; else -> R.string.today_copy_custom }))
                    }
                }
                if (state.todayCopyMode == 0 && remaining == 0) item { Text(stringResource(R.string.today_remaining_empty)) }
                if (state.todayCopyVideos.isEmpty()) item { Text(stringResource(R.string.today_empty)) }
                if (state.todayCopyMode == 2) items(state.todayCopyVideos, key = { it.mediaStoreId }) { video ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(enabled = !busy) { onVideo(video.path) }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = video.path in state.todayCopySelection, onCheckedChange = null)
                        Column {
                            Text(video.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                            val order = state.todayCopySelection.indexOf(video.path)
                            if (order >= 0) Text(stringResource(R.string.today_selection_order, order + 1), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                item { Text(stringResource(R.string.today_copy_help), style = MaterialTheme.typography.bodySmall) }
                if (busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            }
        },
        confirmButton = { TextButton(onClick = onSave, enabled = !busy && (state.todayCopyMode != 0 || remaining > 0) && state.todayCopyVideos.isNotEmpty() && (state.todayCopyMode != 2 || state.todayCopySelection.isNotEmpty())) { Text(stringResource(R.string.playlist_save)) } },
        dismissButton = { TextButton(onClick = onClose, enabled = !busy) { Text(stringResource(R.string.playlist_cancel)) } })
}
