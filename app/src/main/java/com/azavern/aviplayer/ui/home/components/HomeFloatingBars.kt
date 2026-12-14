package com.azavern.aviplayer.ui.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import kotlinx.coroutines.delay
import kotlin.math.abs

internal object HomeBarStyle {
    val shape = CircleShape
    val margin = 12.dp
    val gap = 8.dp
    val innerPadding = 4.dp
    val targetSize = 48.dp
    val minimumHeight = targetSize + innerPadding * 2
    val fabReserve = 56.dp + margin

    fun minimumBarsHeight(count: Int): Dp = minimumHeight * count + gap * (count - 1)
    fun contentReserve(barsHeight: Dp): Dp = barsHeight + margin + gap
    const val slideMs = 210
    private const val surfaceAlpha = 0.96f

    @Composable
    fun surfaceColor(): Color = MaterialTheme.colorScheme.surface.copy(alpha = surfaceAlpha)
}

@Composable
internal fun HomeBarSurface(
    modifier: Modifier = Modifier,
    elevation: Dp = 4.dp,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = HomeBarStyle.shape,
        color = HomeBarStyle.surfaceColor(),
        contentColor = colors.onSurface,
        border = BorderStroke(Dp.Hairline, colors.outlineVariant),
        shadowElevation = if (colors.background == Color.Black) 0.dp else elevation,
        content = content
    )
}

@Composable
internal fun HomeBars(
    modifier: Modifier = Modifier,
    miniPlayer: (@Composable () -> Unit)?,
    navbar: (@Composable () -> Unit)?
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HomeBarStyle.gap)
    ) {
        miniPlayer?.invoke()
        navbar?.invoke()
    }
}

@Composable
internal fun SelectionActionBar(
    selectedCount: Int,
    onPlay: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRename: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasSelection = selectedCount > 0
    HomeBarSurface(modifier.fillMaxWidth()) {
        BoxWithConstraints {
            val needsHorizontalScroll = maxWidth < HomeBarStyle.targetSize * 5
            val rowModifier = if (needsHorizontalScroll) {
                Modifier.horizontalScroll(rememberScrollState())
            } else Modifier.fillMaxWidth()
            Row(
                modifier = rowModifier.heightIn(min = HomeBarStyle.minimumHeight)
                    .padding(vertical = HomeBarStyle.innerPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val actionModifier = if (needsHorizontalScroll) {
                    Modifier.width(HomeBarStyle.targetSize)
                } else Modifier.weight(1f)
                IconButton(onPlay, modifier = actionModifier, enabled = hasSelection) {
                    Icon(Icons.Filled.PlayArrow, stringResource(R.string.home_selection_play))
                }
                IconButton(onAddToPlaylist, modifier = actionModifier, enabled = hasSelection) {
                    Icon(Icons.AutoMirrored.Filled.PlaylistAdd, stringResource(R.string.playlist_add_to))
                }
                IconButton(onRename, modifier = actionModifier, enabled = selectedCount == 1) {
                    Icon(Icons.Filled.Edit, stringResource(R.string.home_action_rename))
                }
                IconButton(onInfo, modifier = actionModifier, enabled = hasSelection) {
                    Icon(Icons.Filled.Info, stringResource(R.string.home_action_info))
                }
                IconButton(
                    onClick = onDelete,
                    modifier = actionModifier,
                    enabled = hasSelection,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Icon(Icons.Filled.Delete, stringResource(R.string.home_selection_delete, selectedCount))
                }
            }
        }
    }
}

private val ScrollHideDistance = 14.dp
private const val ScrollSettleMs = 140L

/** Tracks only deltas consumed by content. An overscroll cannot hide the bars. */
@Composable
internal fun rememberHomeBarScroll(
    route: Any,
    isScrolling: Boolean
): Pair<NestedScrollConnection, Boolean> {
    val threshold = with(LocalDensity.current) { ScrollHideDistance.toPx() }
    val distance = remember(route, threshold) { mutableFloatStateOf(0f) }
    val listIsScrolling by rememberUpdatedState(isScrolling)
    val connection = remember(distance) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (listIsScrolling && distance.floatValue < threshold && consumed.y != 0f) {
                    distance.floatValue = (distance.floatValue + abs(consumed.y)).coerceAtMost(threshold)
                }
                return Offset.Zero
            }
        }
    }
    val hidden = distance.floatValue >= threshold
    LaunchedEffect(distance, isScrolling, hidden) {
        if (!isScrolling) {
            if (hidden) delay(ScrollSettleMs)
            distance.floatValue = 0f
        }
    }
    return connection to hidden
}
