package com.azavern.aviplayer.ui.home.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.azavern.aviplayer.R
import com.azavern.aviplayer.ui.theme.withManrope

private val MenuWidth = 240.dp
private val MenuMargin = 8.dp
private val AnchorGap = 4.dp

@Composable
internal fun VideoItemMenu(
    viewport: IntRect,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onSelect: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRename: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit
) {
    val density = LocalDensity.current
    val margin = with(density) { MenuMargin.roundToPx() }
    val gap = with(density) { AnchorGap.roundToPx() }
    if (viewport.width <= margin * 2 || viewport.height <= margin * 2) return
    val width = with(density) { minOf(MenuWidth, (viewport.width - margin * 2).toDp()) }
    val maxHeight = with(density) { (viewport.height - margin * 2).toDp() }
    val position = remember(viewport, margin, gap) { VideoMenuPositionProvider(viewport, margin, gap) }
    val colors = MaterialTheme.colorScheme
    val actionShape = RoundedCornerShape(10.dp)

    fun choose(action: () -> Unit) {
        onDismiss()
        action()
    }

    Popup(
        popupPositionProvider = position,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            modifier = Modifier.width(width).heightIn(max = maxHeight),
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            shadowElevation = 6.dp,
            border = BorderStroke(Dp.Hairline, colors.outlineVariant)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(8.dp)
            ) {
                VideoMenuAction(
                    R.string.home_action_play, Icons.Filled.PlayArrow, { choose(onPlay) },
                    modifier = Modifier.clip(actionShape).background(colors.primaryContainer),
                    colors = MenuDefaults.itemColors(
                        textColor = colors.onPrimaryContainer,
                        leadingIconColor = colors.onPrimaryContainer
                    ),
                    primary = true
                )
                VideoMenuAction(R.string.home_action_select, Icons.Filled.CheckCircle, { choose(onSelect) })
                VideoMenuAction(R.string.playlist_add_to, Icons.AutoMirrored.Filled.PlaylistAdd, { choose(onAddToPlaylist) })
                VideoMenuAction(R.string.home_action_rename, Icons.Filled.Edit, { choose(onRename) })
                VideoMenuAction(R.string.home_action_info, Icons.Filled.Info, { choose(onInfo) })
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = colors.outlineVariant
                )
                VideoMenuAction(
                    R.string.home_action_delete, Icons.Filled.Delete, { choose(onDelete) },
                    modifier = Modifier.clip(actionShape).background(colors.errorContainer),
                    colors = MenuDefaults.itemColors(
                        textColor = colors.onErrorContainer,
                        leadingIconColor = colors.onErrorContainer
                    )
                )
            }
        }
    }
}

@Composable
private fun VideoMenuAction(
    @StringRes label: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: MenuItemColors = MenuDefaults.itemColors(),
    primary: Boolean = false
) {
    DropdownMenuItem(
        text = {
            Text(
                text = stringResource(label),
                style = LocalTextStyle.current.withManrope(),
                fontWeight = if (primary) FontWeight.SemiBold else null
            )
        },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
        colors = colors,
        modifier = modifier
    )
}

internal class VideoMenuPositionProvider(
    private val viewport: IntRect,
    private val margin: Int,
    private val gap: Int
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val left = viewport.left.coerceAtLeast(0) + margin
        val right = minOf(viewport.right, windowSize.width) - margin
        val top = viewport.top.coerceAtLeast(0) + margin
        val bottom = minOf(viewport.bottom, windowSize.height) - margin
        val preferredX = when (layoutDirection) {
            LayoutDirection.Ltr -> anchorBounds.right - popupContentSize.width
            LayoutDirection.Rtl -> anchorBounds.left
        }
        val below = anchorBounds.bottom + gap
        val above = anchorBounds.top - gap - popupContentSize.height
        val preferredY = when {
            below + popupContentSize.height <= bottom -> below
            above >= top -> above
            bottom - below >= anchorBounds.top - gap - top -> below
            else -> above
        }
        return IntOffset(
            x = preferredX.coerceIn(left, (right - popupContentSize.width).coerceAtLeast(left)),
            y = preferredY.coerceIn(top, (bottom - popupContentSize.height).coerceAtLeast(top))
        )
    }
}
