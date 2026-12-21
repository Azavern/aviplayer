package com.azavern.aviplayer.ui.home.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import com.azavern.aviplayer.ui.theme.PopupAppearance
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.VideoItem
import com.azavern.aviplayer.ui.home.HomeUiState
import com.azavern.aviplayer.ui.home.HomeViewModel
import com.azavern.aviplayer.ui.home.PlaylistPickerConfirmation
import com.azavern.aviplayer.ui.home.PlaylistVideoPickerState
import com.azavern.aviplayer.ui.theme.withTabularNumbers

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun PlaylistVideoPickerScreen(
    picker: PlaylistVideoPickerState,
    state: HomeUiState,
    viewModel: HomeViewModel,
    permissionContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val counts = remember(state.playlistEntries) {
        state.playlistEntries.groupingBy { it.videoPath }.eachCount()
    }
    val ready = state.hasPermission && !picker.busy && !picker.loading && !picker.hasError &&
        !state.playlistEntriesLoading && !state.playlistEntriesError
    val canSubmit = ready && picker.selectedPaths.isNotEmpty()
    val canSelectVisible = ready &&
        (!picker.showingFolderList || (!state.isFolderGridLoading && !state.folderGridHasError))
    val visiblePaths = remember(picker.library, picker.showFolders, picker.folder, picker.query, state.folders) {
        picker.visiblePaths(state.folders)
    }
    val allVisibleSelected = visiblePaths.isNotEmpty() && visiblePaths.all(picker.selectedOrder::containsKey)

    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = viewModel::closePlaylistPicker, enabled = !picker.busy) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.playlist_cancel))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = picker.playlistName,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.playlist_picker_selected, picker.selectedPaths.size),
                    style = MaterialTheme.typography.bodySmall.withTabularNumbers()
                )
            }
            TextButton(
                onClick = viewModel::selectAllPlaylistPickerItems,
                enabled = canSelectVisible && visiblePaths.isNotEmpty()
            ) {
                Text(stringResource(
                    if (allVisibleSelected) R.string.playlist_picker_clear_all
                    else R.string.home_selection_select_all
                ))
            }
        }

        if (!state.hasPermission) {
            Box(Modifier.weight(1f)) { permissionContent() }
            return
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !picker.showFolders,
                onClick = { viewModel.setPlaylistPickerFolders(false) },
                label = { Text(stringResource(R.string.playlist_picker_tab_video)) },
                enabled = !picker.busy
            )
            FilterChip(
                selected = picker.showFolders,
                onClick = { viewModel.setPlaylistPickerFolders(true) },
                label = { Text(stringResource(R.string.playlist_picker_tab_folder)) },
                enabled = !picker.busy
            )
        }

        if (picker.busy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        key(picker.showFolders, picker.folder?.path) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                val folder = picker.folder
                if (picker.showFolders && folder != null) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = viewModel::onPlaylistPickerBack, enabled = !picker.busy) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.playlist_picker_close_folder)
                                )
                            }
                            Text(folder.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                item {
                    SearchBarComponent(
                        query = picker.query,
                        onQueryChange = viewModel::searchPlaylistPicker,
                        placeholder = if (picker.showingFolderList) R.string.playlist_picker_search_folder
                            else R.string.home_search_hint
                    )
                }
                if (!picker.showingFolderList) {
                    item { SortBar(state.sortConfig, viewModel::onSortFieldSelected, viewModel::onToggleSortDirection) }
                }

                when {
                    picker.loading || state.playlistEntriesLoading ||
                        (picker.showingFolderList && state.isFolderGridLoading) -> item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    picker.hasError || state.playlistEntriesError ||
                        (picker.showingFolderList && state.folderGridHasError) -> item {
                        TextButton(
                            onClick = viewModel::retryPlaylistPickerLists,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) { Text(stringResource(R.string.playlist_detail_retry)) }
                    }
                    picker.showingFolderList -> {
                        val folders = picker.visibleFolders(state.folders)
                        if (folders.isEmpty()) item { PickerEmptyMessage(R.string.home_empty_folders) }
                        items(folders, key = { it.path }) { folderItem ->
                            val contents = picker.videosInFolder(folderItem.path)
                            val selectedCount = contents.count { it.path in picker.selectedOrder }
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                                    .combinedClickable(
                                        enabled = ready,
                                        onClick = { viewModel.openPlaylistPickerFolder(folderItem) },
                                        onLongClickLabel = stringResource(
                                            if (selectedCount == contents.size) R.string.playlist_picker_clear_folder
                                            else R.string.playlist_picker_select_folder
                                        ),
                                        onLongClick = { viewModel.selectPlaylistPickerFolder(folderItem.path) }
                                    ).padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.Folder, contentDescription = null)
                                Column {
                                    Text(folderItem.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        stringResource(R.string.home_selection_title, selectedCount, contents.size),
                                        style = MaterialTheme.typography.bodySmall.withTabularNumbers()
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        val videos = picker.visibleVideos()
                        if (videos.isEmpty()) item { PickerEmptyMessage(R.string.home_empty_videos) }
                        items(videos, key = { it.path }) { video ->
                            PickerVideoRow(
                                video = video,
                                selectionNumber = picker.selectedOrder[video.path],
                                count = counts[video.path] ?: 0,
                                enabled = ready,
                                onClick = { viewModel.togglePlaylistPickerVideo(video.path) }
                            )
                        }
                    }
                }
            }
        }

        HomeBarSurface(Modifier.fillMaxWidth().padding(horizontal = HomeBarStyle.margin, vertical = 6.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { viewModel.addPlaylistPickerVideos() },
                    enabled = canSubmit,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.playlist_add_to)) }
                TextButton(
                    onClick = { viewModel.removePlaylistPickerVideos() },
                    enabled = canSubmit && picker.selectedPaths.all(counts::containsKey),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.playlist_picker_remove_from)) }
            }
        }
    }

    when (val confirmation = picker.confirmation) {
        is PlaylistPickerConfirmation.Duplicates -> AlertDialog(
            onDismissRequest = viewModel::dismissPlaylistPickerConfirmation,
            title = { Text(stringResource(R.string.playlist_picker_duplicates_title, confirmation.paths.size)) },
            shape = PopupAppearance.DialogShape, containerColor = PopupAppearance.dialogColor,
            text = { Text(stringResource(R.string.playlist_picker_duplicates_message)) },
            confirmButton = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = viewModel::ignorePlaylistDuplicates, shape = PopupAppearance.FieldShape,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.playlist_picker_ignore_duplicates))
                    }
                    FilledTonalButton(onClick = { viewModel.addPlaylistPickerVideos(keepDuplicates = true) },
                        shape = PopupAppearance.FieldShape, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.playlist_picker_keep_duplicates))
                    }
                }
            }
        )
        PlaylistPickerConfirmation.RepeatedEntries -> AlertDialog(
            onDismissRequest = viewModel::dismissPlaylistPickerConfirmation,
            title = { Text(stringResource(R.string.playlist_picker_remove_title)) },
            text = { Text(stringResource(R.string.playlist_picker_remove_message)) },
            confirmButton = {
                TextButton(onClick = { viewModel.removePlaylistPickerVideos(removeAll = true) }) {
                    Text(stringResource(R.string.playlist_picker_remove_all_instances))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.removePlaylistPickerVideos(removeAll = false) }) {
                    Text(stringResource(R.string.playlist_picker_remove_one_instance))
                }
            }
        )
        null -> Unit
    }
}

@Composable
private fun PickerEmptyMessage(message: Int) {
    Text(
        text = stringResource(message),
        modifier = Modifier.padding(16.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun PickerVideoRow(
    video: VideoItem,
    selectionNumber: Int?,
    count: Int,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = if (selectionNumber == null) colors.background else colors.surfaceVariant,
        contentColor = if (selectionNumber == null) colors.onBackground else colors.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                .selectable(selected = selectionNumber != null, enabled = enabled, role = Role.Checkbox, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = video.thumbnailPath,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(width = 72.dp, height = 44.dp).clip(RoundedCornerShape(8.dp))
            )
            Column(Modifier.weight(1f)) {
                Text(video.fileName, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (count > 0) {
                    Surface(
                        color = colors.primary,
                        contentColor = colors.onPrimary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.playlist_picker_occurrences, count),
                            style = MaterialTheme.typography.labelSmall.withTabularNumbers(),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (selectionNumber != null) {
                Text(
                    stringResource(R.string.playlist_picker_selection_number, selectionNumber),
                    style = MaterialTheme.typography.labelMedium.withTabularNumbers()
                )
            }
        }
    }
}
