package com.azavern.aviplayer.ui.home.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import com.azavern.aviplayer.utils.PlaylistExpiry
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.azavern.aviplayer.R
import com.azavern.aviplayer.ui.theme.withInter
import com.azavern.aviplayer.ui.theme.withManrope
import com.azavern.aviplayer.ui.theme.withTabularNumbers
import com.azavern.aviplayer.data.model.PlaylistInfo
import com.azavern.aviplayer.utils.TimeUtils

internal data class PlaylistWriteStatus(val busy: Boolean = false, val revision: Int = 0)
internal val LocalPlaylistWriteStatus = staticCompositionLocalOf { PlaylistWriteStatus() }

/**
 * Tab Playlist (Milestone 10): kartu per playlist (kolase maks 4
 * thumbnail, nama, jumlah video + total durasi), menu rename/hapus,
 * dan FAB untuk membuat playlist baru. Detail & pemutaran ada di
 * PlaylistDetailScreen.
 */
@Composable
fun PlaylistScreen(
    playlists: List<PlaylistInfo>,
    onPlaylistClick: (Long) -> Unit,
    onCreatePlaylist: (String, Long?, (Boolean) -> Unit) -> Unit,
    onRenamePlaylist: (Long, String, Long?, (Boolean) -> Unit) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    listState: LazyListState,
    bottomBarPadding: Dp,
    interactive: Boolean,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var renamingId by rememberSaveable { mutableStateOf<Long?>(null) }
    val renaming = playlists.firstOrNull { it.id == renamingId }
    var deleting by remember { mutableStateOf<PlaylistInfo?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        if (playlists.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = bottomBarPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    Icons.Outlined.PlaylistPlay,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                Text(
                    text = stringResource(R.string.home_empty_playlists),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.home_empty_playlists_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                userScrollEnabled = interactive,
                contentPadding = PaddingValues(bottom = bottomBarPadding + HomeBarStyle.fabReserve)
            ) {
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistCard(
                        playlist = playlist,
                        interactive = interactive,
                        onClick = { onPlaylistClick(playlist.id) },
                        onRename = { renamingId = playlist.id },
                        onDelete = { deleting = playlist }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { if (interactive) showCreateDialog = true },
            shape = HomeBarStyle.shape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = HomeBarStyle.margin, bottom = bottomBarPadding + HomeBarStyle.margin)
        ) {
            Icon(
                Icons.Filled.Add,
                contentDescription = stringResource(R.string.playlist_create_title)
            )
        }
    }

    if (showCreateDialog) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_create_title),
            initialName = "",
            confirmText = stringResource(R.string.playlist_create_action),
            onConfirm = { name, expiry, done ->
                onCreatePlaylist(name, expiry) { success ->
                    done(success)
                    if (success) showCreateDialog = false
                }
            },
            onDismiss = { showCreateDialog = false }
        )
    }
    renaming?.let { playlist ->
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_edit_title),
            initialName = playlist.name,
            initialExpiry = playlist.expiresAt,
            confirmText = stringResource(R.string.playlist_save),
            onConfirm = { name, expiry, done ->
                onRenamePlaylist(playlist.id, name, expiry) { success ->
                    done(success)
                    if (success) renamingId = null
                }
            },
            onDismiss = { renamingId = null }
        )
    }
    deleting?.let { playlist ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.playlist_delete_title), style = LocalTextStyle.current.withInter()) },
            text = {
                Text(stringResource(R.string.playlist_delete_message, playlist.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePlaylist(playlist.id)
                        deleting = null
                    }
                ) { Text(stringResource(R.string.playlist_delete_action)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text(stringResource(R.string.playlist_cancel))
                }
            }
        )
    }
}

@Composable
private fun PlaylistCard(
    playlist: PlaylistInfo,
    interactive: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = interactive, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PlaylistThumbnailCollage(playlist.thumbnailPaths)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.playlist_video_count, playlist.videoCount) +
                    " · " + TimeUtils.msToTimestamp(playlist.totalDurationMs),
                style = MaterialTheme.typography.bodySmall.withTabularNumbers(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (playlist.isToday) Text(stringResource(R.string.today_day_only), style = MaterialTheme.typography.bodySmall)
            else PlaylistExpiryLabel(playlist.expiresAt)
        }
        Box {
            IconButton(onClick = { menuExpanded = true }, enabled = interactive) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(if (playlist.isToday) R.string.playlist_menu_delete else R.string.playlist_edit_title))
            }
            DropdownMenu(
                expanded = interactive && menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                if (!playlist.isToday) DropdownMenuItem(
                    text = { Text(stringResource(R.string.playlist_edit_title), style = LocalTextStyle.current.withManrope()) },
                    onClick = {
                        menuExpanded = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.playlist_menu_delete), style = LocalTextStyle.current.withManrope()) },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}

private val PlaylistThumbnailGap = 2.dp

@Composable
private fun PlaylistThumbnailCollage(paths: List<String>) {
    val thumbnails = paths.take(4)
    Box(
        modifier = Modifier.width(120.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        when (thumbnails.size) {
            0 -> Icon(
                Icons.Outlined.PlaylistPlay,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            1 -> PlaylistThumbnail(thumbnails[0], Modifier.fillMaxSize())
            2 -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(PlaylistThumbnailGap)) {
                thumbnails.forEach { path ->
                    PlaylistThumbnail(path, Modifier.fillMaxWidth().weight(1f))
                }
            }
            3 -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(PlaylistThumbnailGap)) {
                PlaylistThumbnail(thumbnails[0], Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(PlaylistThumbnailGap)) {
                    PlaylistThumbnail(thumbnails[1], Modifier.fillMaxWidth().weight(1f))
                    PlaylistThumbnail(thumbnails[2], Modifier.fillMaxWidth().weight(1f))
                }
            }
            else -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(PlaylistThumbnailGap)) {
                for (row in 0..1) {
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(PlaylistThumbnailGap)) {
                        PlaylistThumbnail(thumbnails[row * 2], Modifier.weight(1f).fillMaxHeight())
                        PlaylistThumbnail(thumbnails[row * 2 + 1], Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistThumbnail(path: String, modifier: Modifier) {
    AsyncImage(
        model = path,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}

/**
 * Dialog pemilih playlist untuk satu video (dari menu titik tiga
 * daftar video): pilih playlist yang ada, atau buat baru dan
 * langsung isi.
 */
@Composable
fun PlaylistPickerDialog(
    videoTitle: String,
    playlists: List<PlaylistInfo>,
    onPick: (Long) -> Unit,
    onCreateAndPick: (String, Long?, (Boolean) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    videoTitleIsCount: Boolean = false
) {
    var creatingNew by rememberSaveable { mutableStateOf(false) }

    if (creatingNew) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_create_title),
            initialName = "",
            confirmText = stringResource(R.string.playlist_create_action),
            onConfirm = onCreateAndPick,
            onDismiss = { creatingNew = false }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            val style = LocalTextStyle.current
            Text(
                text = stringResource(R.string.playlist_pick_title, videoTitle),
                style = if (videoTitleIsCount) style.withTabularNumbers() else style.withInter()
            )
        },
        text = {
            LazyColumn {
                items(playlists.filterNot { it.isToday }, key = { it.id }) { playlist ->
                    Text(
                        text = playlist.name,
                        style = MaterialTheme.typography.bodyLarge.withManrope(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(playlist.id) }
                            .padding(vertical = 12.dp)
                    )
                }
                item {
                    Text(
                        text = "+ " + stringResource(R.string.playlist_create_new_row),
                        style = MaterialTheme.typography.bodyLarge.withManrope(),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { creatingNew = true }
                            .padding(vertical = 12.dp)
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.playlist_cancel))
            }
        }
    )
}

@Composable
fun PlaylistExpiryLabel(expiresAt: Long?) {
    Text(
        text = if (expiresAt == null) stringResource(R.string.playlist_expiry_permanent)
            else stringResource(R.string.playlist_expiry_until, PlaylistExpiry.display(expiresAt)),
        style = MaterialTheme.typography.bodySmall.withTabularNumbers(),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
