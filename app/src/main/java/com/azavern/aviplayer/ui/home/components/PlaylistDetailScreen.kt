package com.azavern.aviplayer.ui.home.components

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import com.azavern.aviplayer.R
import com.azavern.aviplayer.ui.theme.withInter
import com.azavern.aviplayer.ui.theme.withTabularNumbers
import com.azavern.aviplayer.data.model.PlaylistEntry
import com.azavern.aviplayer.data.model.PlaylistInfo
import com.azavern.aviplayer.utils.TimeUtils

/**
 * Detail satu playlist (Milestone 10): daftar entri sesuai urutan,
 * tombol Putar Semua, keluarkan entri, dan ubah urutan dengan
 * tekan-lama-lalu-seret (drag reorder). Ketuk entri memutar mulai
 * dari entri itu — antrean player mengikuti urutan playlist.
 */
@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistInfo,
    entries: List<PlaylistEntry>,
    onBack: () -> Unit,
    onEdit: (Long, String, Long?, (Boolean) -> Unit) -> Unit,
    isLoading: Boolean,
    hasError: Boolean,
    onRetry: () -> Unit,
    onAddVideos: () -> Unit,
    onPlayAll: () -> Unit,
    onEntryClick: (PlaylistEntry) -> Unit,
    onRemoveEntry: (PlaylistEntry) -> Unit,
    onMoveEntry: (Int, Int) -> Unit,
    onReorderFinished: () -> Unit,
    listState: LazyListState,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier,
    todayContent: @Composable () -> Unit = {}
) {
    var editing by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    if (editing) PlaylistNameDialog(
        title = stringResource(R.string.playlist_edit_title), initialName = playlist.name,
        initialExpiry = playlist.expiresAt, confirmText = stringResource(R.string.playlist_save),
        onConfirm = { name, expiry, done -> onEdit(playlist.id, name, expiry) { success ->
            done(success); if (success) editing = false
        } },
        onDismiss = { editing = false }
    )
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.player_action_back)
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = if (playlist.name.length > 32) Modifier.basicMarquee() else Modifier,
                    maxLines = 1,
                    overflow = if (playlist.name.length > 32) TextOverflow.Clip else TextOverflow.Ellipsis
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isLoading && !hasError) Text(
                stringResource(R.string.playlist_video_count, entries.size),
                modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall.withTabularNumbers()
            )
            if (!playlist.isToday) IconButton(onClick = { editing = true }) {
                Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.playlist_edit_title))
            }
            if (!isLoading && !hasError && entries.isNotEmpty()) {
                if (playlist.isToday) FilledIconButton(onClick = onPlayAll, shape = RoundedCornerShape(16.dp)) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.playlist_play_all))
                } else IconButton(onClick = onPlayAll) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.playlist_play_all))
                }
                if (!playlist.isToday) IconButton(onClick = onAddVideos) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.playlist_detail_add_videos))
                }
            }
        }

        if (playlist.isToday) todayContent() else PlaylistExpiryLabel(playlist.expiresAt)
        if (isLoading || hasError || entries.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(bottom = bottomContentPadding),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoading -> CircularProgressIndicator()
                    hasError -> Button(onClick = onRetry) {
                        Text(stringResource(R.string.playlist_detail_retry))
                    }
                    else -> if (playlist.isToday) Text(stringResource(R.string.today_remaining_empty), modifier = Modifier.padding(16.dp)) else Button(
                        onClick = onAddVideos,
                        modifier = Modifier.heightIn(min = 52.dp)
                    ) {
                        Text(stringResource(R.string.playlist_detail_add_videos))
                    }
                }
            }
        } else {
            if (!playlist.isToday) Text(
                text = stringResource(R.string.playlist_drag_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomContentPadding)
            ) {
                itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
                    val isDragging = index == draggingIndex
                    val latestIndex by rememberUpdatedState(index)
                    val latestOnMove by rememberUpdatedState(onMoveEntry)
                    val latestOnFinish by rememberUpdatedState(onReorderFinished)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetPx else 0f
                            }
                            .background(
                                if (isDragging) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    Color.Transparent
                                }
                            )
                            .pointerInput(entry.id) {
                                if (playlist.isToday) return@pointerInput
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingIndex = latestIndex
                                        dragOffsetPx = 0f
                                    },
                                    onDragEnd = {
                                        draggingIndex = null
                                        dragOffsetPx = 0f
                                        latestOnFinish()
                                    },
                                    onDragCancel = {
                                        draggingIndex = null
                                        dragOffsetPx = 0f
                                        latestOnFinish()
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetPx += dragAmount.y
                                        val current = draggingIndex ?: latestIndex
                                        val itemSize = listState.layoutInfo
                                            .visibleItemsInfo
                                            .firstOrNull { it.index == current }
                                            ?.size ?: 0
                                        if (itemSize > 0) {
                                            when {
                                                dragOffsetPx > itemSize &&
                                                    current < entries.lastIndex -> {
                                                    latestOnMove(current, current + 1)
                                                    draggingIndex = current + 1
                                                    dragOffsetPx -= itemSize
                                                }
                                                dragOffsetPx < -itemSize && current > 0 -> {
                                                    latestOnMove(current, current - 1)
                                                    draggingIndex = current - 1
                                                    dragOffsetPx += itemSize
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                            .clickable { onEntryClick(entry) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = entry.videoPath,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(96.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        ) {
                            Text(
                                text = entry.videoTitle,
                                style = MaterialTheme.typography.titleSmall.withInter(),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = TimeUtils.msToTimestamp(entry.durationMs),
                                style = MaterialTheme.typography.bodySmall.withTabularNumbers(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        IconButton(onClick = { onRemoveEntry(entry) }) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = stringResource(R.string.playlist_remove_entry)
                            )
                        }
                    }
                }
            }
        }
    }
}
