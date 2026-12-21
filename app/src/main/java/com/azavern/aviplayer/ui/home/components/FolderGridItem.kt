package com.azavern.aviplayer.ui.home.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.FolderGridLayout
import com.azavern.aviplayer.data.model.FolderItem
import com.azavern.aviplayer.ui.theme.withTabularNumbers

private object FolderIconDimensions {
    const val GridInsetFraction = 0.04f
    val GridInsetMin = 4.dp
    val GridInsetMax = 12.dp
    const val ListWidthFraction = 0.20f
    val ListMin = 48.dp
    val ListMax = 96.dp
}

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
            FolderGridLayout.LIST -> BoxWithConstraints(Modifier.fillMaxWidth()) {
                val icon = (maxWidth * FolderIconDimensions.ListWidthFraction)
                    .coerceIn(FolderIconDimensions.ListMin, FolderIconDimensions.ListMax)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FolderGridIcon(Modifier.size(icon))
                    FolderGridLabels(folder, compact = false, modifier = Modifier.weight(1f))
                }
            }
            FolderGridLayout.GRID, FolderGridLayout.MEDIUM, FolderGridLayout.COMPACT -> BoxWithConstraints(Modifier.fillMaxWidth()) {
                val inset = (maxWidth * FolderIconDimensions.GridInsetFraction)
                    .coerceIn(FolderIconDimensions.GridInsetMin, FolderIconDimensions.GridInsetMax)
                val icon = (maxWidth - inset * 2).coerceAtLeast(0.dp)
                val gap = (maxWidth * 0.06f).coerceIn(6.dp, 10.dp)
                Column(Modifier.fillMaxWidth().padding(horizontal = inset, vertical = if (compact) 8.dp else 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    FolderGridIcon(Modifier.size(icon))
                    Spacer(Modifier.height(gap))
                    FolderGridLabels(folder, compact = compact, centered = true, maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun FolderGridIcon(modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.drawWithCache {
        val back = PathParser().parsePathString("M12 10h25l10 9h35a8 8 0 0 1 8 8v42a7 7 0 0 1-7 7H12a8 8 0 0 1-8-8V18a8 8 0 0 1 8-8Z").toPath()
        val lip = PathParser().parsePathString("M13 24h68a5 5 0 0 1 5 5v7H9v-8a4 4 0 0 1 4-4Z").toPath()
        val face = PathParser().parsePathString("M11 30h75a7 7 0 0 1 7 8l-4 31a8 8 0 0 1-8 7H14a8 8 0 0 1-8-7L3 38a7 7 0 0 1 8-8Z").toPath()
        val backColor = lerp(colors.primary, colors.scrim, 0.32f)
        val highlight = if (colors.surface.luminance() > colors.onSurface.luminance()) colors.surface else colors.onSurface
        val light = lerp(colors.primary, highlight, 0.36f)
        val front = Brush.verticalGradient(listOf(light, colors.primary), startY = 30f, endY = 76f)
        // Match the old icon's optical bounds; only its artwork changes, never the grid cell.
        val width = size.width * (20f / 24f)
        val height = size.height * (16f / 24f)
        onDrawBehind {
            withTransform({
                translate((size.width - width) / 2f, (size.height - height) / 2f)
                scale(width / 96f, height / 80f, Offset.Zero)
            }) {
                drawPath(back, backColor)
                drawPath(lip, light)
                // A short tonal shadow under the front lip avoids per-item blur layers.
                withTransform({ translate(0f, 1.5f) }) { drawPath(face, colors.scrim.copy(alpha = 0.12f)) }
                drawPath(face, front)
            }
        }
    })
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
            minLines = if (centered) 2 else 1,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.home_video_count, folder.videoCount),
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            textAlign = alignment,
            style = MaterialTheme.typography.bodySmall.withTabularNumbers(),
            minLines = if (centered) 2 else 1,
            maxLines = if (centered) 2 else Int.MAX_VALUE,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
