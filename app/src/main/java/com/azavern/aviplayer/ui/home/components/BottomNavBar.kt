package com.azavern.aviplayer.ui.home.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.azavern.aviplayer.R
import com.azavern.aviplayer.ui.home.HomeTab

private const val SelectedTabTint = 0.16f

@Composable
fun BottomNavBar(
    activeTab: HomeTab,
    onTabSelected: (HomeTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val activeColor = colors.primary.copy(alpha = SelectedTabTint).compositeOver(colors.surface)
    HomeBarSurface(modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup().padding(HomeBarStyle.innerPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HomeTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val label = stringResource(when (tab) {
                    HomeTab.VIDEO -> R.string.home_tab_video
                    HomeTab.FOLDER -> R.string.home_tab_folder
                    HomeTab.PLAYLIST -> R.string.home_tab_playlist
                })
                val icon = when (tab) {
                    HomeTab.VIDEO -> if (selected) Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary
                    HomeTab.FOLDER -> if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
                    HomeTab.PLAYLIST -> if (selected) Icons.AutoMirrored.Filled.PlaylistPlay
                        else Icons.AutoMirrored.Outlined.PlaylistPlay
                }
                val width by animateFloatAsState(
                    if (selected) 1.8f else 1f,
                    label = "homeTabWidth"
                )
                val indicator by animateColorAsState(
                    if (selected) activeColor else Color.Transparent,
                    label = "homeTabIndicator"
                )

                Row(
                    modifier = Modifier.weight(width)
                        .heightIn(min = HomeBarStyle.targetSize)
                        .clip(HomeBarStyle.shape)
                        .background(indicator)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { onTabSelected(tab) }
                        )
                        .semantics { contentDescription = label }
                        .padding(horizontal = HomeBarStyle.gap, vertical = HomeBarStyle.innerPadding),
                    horizontalArrangement = Arrangement.spacedBy(HomeBarStyle.innerPadding, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icon, contentDescription = null, tint = colors.onSurface)
                    if (selected) {
                        Text(
                            text = label,
                            modifier = Modifier.clearAndSetSemantics {},
                            color = colors.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
