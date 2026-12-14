package com.azavern.aviplayer.ui.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.FolderItem
import com.azavern.aviplayer.data.model.VideoItem
import kotlin.math.roundToInt

/**
 * Daftar yang dipakai tab Video dan detail di tab Folder. Detail folder
 * memakai header untuk kembali ke grid.
 */
@Composable
fun VideoListScreen(
    videos: List<VideoItem>,
    isLoading: Boolean,
    hasError: Boolean,
    activeFolder: FolderItem?,
    playbackPositions: Map<String, Long>,
    lastPlayedVideoId: String?,
    onVideoClick: (VideoItem) -> Unit,
    onPlayClick: (VideoItem) -> Unit,
    onLongPress: (VideoItem) -> Unit,
    onCloseFolder: () -> Unit,
    onAddToPlaylistClick: (VideoItem) -> Unit,
    onSelectClick: (VideoItem) -> Unit,
    onRenameClick: (VideoItem) -> Unit,
    onInfoClick: (VideoItem) -> Unit,
    onDeleteClick: (VideoItem) -> Unit,
    selectionMode: Boolean,
    selectedVideoIds: List<String>,
    listState: LazyListState,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        if (activeFolder != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = activeFolder.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onCloseFolder) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(R.string.home_close_folder)
                    )
                }
            }
        }

        when {
            isLoading -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomContentPadding)
                ) {
                    items(count = 6) { ShimmerVideoItem() }
                }
            }
            videos.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(bottom = bottomContentPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            Icons.Outlined.VideoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = stringResource(
                                if (hasError) R.string.home_load_videos_error
                                else R.string.home_empty_videos
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                        Text(
                            text = stringResource(
                                when {
                                    hasError -> R.string.home_load_retry_hint
                                    activeFolder != null -> R.string.home_empty_folder_videos_hint
                                    else -> R.string.home_empty_videos_hint
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
            else -> {
                var viewport by remember { mutableStateOf(IntRect.Zero) }
                val density = LocalDensity.current
                val bottomReserve = with(density) { bottomContentPadding.roundToPx() }
                val minimumMenuHeight = with(density) { 64.dp.roundToPx() }
                val menuViewport = if (viewport.height - bottomReserve >= minimumMenuHeight) {
                    viewport.copy(bottom = viewport.bottom - bottomReserve)
                } else viewport

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
                        val bounds = coordinates.boundsInWindow()
                        viewport = IntRect(
                            bounds.left.roundToInt(),
                            bounds.top.roundToInt(),
                            bounds.right.roundToInt(),
                            bounds.bottom.roundToInt()
                        )
                    },
                    contentPadding = PaddingValues(bottom = bottomContentPadding)
                ) {
                    items(items = videos, key = { it.id }) { video ->
                        val position = playbackPositions[video.id]
                        val progress = if (
                            position != null && video.durationMs > 0 &&
                            position in 1 until video.durationMs
                        ) {
                            position.toFloat() / video.durationMs.toFloat()
                        } else {
                            null
                        }
                        VideoListItem(
                            video = video,
                            progressFraction = progress,
                            isLastPlayed = video.id == lastPlayedVideoId,
                            selectionMode = selectionMode,
                            selectionIndex = selectedVideoIds.indexOf(video.id)
                                .takeIf { it >= 0 }?.plus(1),
                            menuViewport = menuViewport,
                            onVideoClick = onVideoClick,
                            onPlayClick = onPlayClick,
                            onLongPress = onLongPress,
                            onAddToPlaylistClick = onAddToPlaylistClick,
                            onSelectClick = onSelectClick,
                            onRenameClick = onRenameClick,
                            onInfoClick = onInfoClick,
                            onDeleteClick = onDeleteClick
                        )
                    }
                }
            }
        }
    }
}
