package com.azavern.aviplayer.ui.home.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.FolderGridLayout
import com.azavern.aviplayer.data.model.FolderItem
import com.azavern.aviplayer.ui.theme.withTabularNumbers

@Composable
fun FolderGridItem(
    folder: FolderItem,
    layout: FolderGridLayout,
    interactive: Boolean,
    onOpen: () -> Unit,
    onInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val compact = layout == FolderGridLayout.COMPACT
    val shape = RoundedCornerShape(16.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .combinedClickable(
                enabled = interactive,
                onClick = onOpen,
                onLongClick = onInfo,
                onLongClickLabel = stringResource(R.string.home_folder_info)
            )
    ) {
        when (layout) {
            FolderGridLayout.LIST -> Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FolderGridIcon(Modifier.size(32.dp))
                FolderGridLabels(folder, compact = false, modifier = Modifier.weight(1f))
            }
            FolderGridLayout.MEDIUM -> BoxWithConstraints(Modifier.fillMaxWidth()) {
                val inset = (maxWidth * 0.07f).coerceIn(6.dp, 12.dp)
                val icon = (maxWidth * 0.40f).coerceIn(32.dp, 56.dp)
                val gap = (maxWidth * 0.06f).coerceIn(6.dp, 10.dp)
                Column(Modifier.fillMaxWidth().padding(horizontal = inset, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    FolderGridIcon(Modifier.size(icon))
                    Spacer(Modifier.height(gap))
                    FolderGridLabels(folder, compact = false, centered = true, maxLines = 2)
                }
            }
            FolderGridLayout.GRID, FolderGridLayout.COMPACT -> Column(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = if (compact) 5.dp else 16.dp, vertical = if (compact) 8.dp else 16.dp),
                horizontalAlignment = if (compact) Alignment.CenterHorizontally else Alignment.Start
            ) {
                FolderGridIcon(Modifier.size(if (compact) 24.dp else 40.dp))
                Spacer(Modifier.height(if (compact) 4.dp else 10.dp))
                FolderGridLabels(folder, compact)
            }
        }
    }
}

@Composable
private fun FolderGridIcon(modifier: Modifier) {
    Icon(
        Icons.Filled.Folder,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}

@Composable
private fun FolderGridLabels(folder: FolderItem, compact: Boolean, modifier: Modifier = Modifier, centered: Boolean = compact, maxLines: Int = 1) {
    val alignment = if (centered) TextAlign.Center else TextAlign.Start
    Column(modifier) {
        Text(
            text = folder.name,
            modifier = Modifier.fillMaxWidth(),
            textAlign = alignment,
            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.home_video_count, folder.videoCount),
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            textAlign = alignment,
            style = MaterialTheme.typography.bodySmall.withTabularNumbers(),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
