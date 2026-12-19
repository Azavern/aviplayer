package com.azavern.aviplayer.ui.home.components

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewModule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.FolderGridLayout
import com.azavern.aviplayer.data.model.FolderItem
import com.azavern.aviplayer.ui.theme.withTabularNumbers

private val FolderGridSpacing = 8.dp

@Composable
fun FolderGridScreen(
    folders: List<FolderItem>,
    isLoading: Boolean,
    hasError: Boolean,
    layout: FolderGridLayout,
    canChangeLayout: Boolean,
    onLayoutSelected: (FolderGridLayout) -> Unit,
    onFolderClick: (FolderItem) -> Unit,
    gridState: LazyGridState,
    bottomContentPadding: Dp,
    modifier: Modifier = Modifier,
    interactive: Boolean = true
) {
    var infoPath by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier.fillMaxSize()) {
        FolderGridHeader(
            layout = layout,
            onLayoutSelected = onLayoutSelected,
            enabled = interactive && canChangeLayout
        )
        Box(Modifier.weight(1f)) {
            val padding = PaddingValues(
                start = FolderGridSpacing,
                top = FolderGridSpacing,
                end = FolderGridSpacing,
                bottom = FolderGridSpacing + bottomContentPadding
            )
            val columns = GridCells.Fixed(layout.columns)
            val spacing = Arrangement.spacedBy(FolderGridSpacing)
            when {
                isLoading -> LazyVerticalGrid(
                    columns = columns,
                    contentPadding = padding,
                    horizontalArrangement = spacing,
                    verticalArrangement = spacing,
                    userScrollEnabled = interactive,
                    modifier = Modifier.fillMaxSize()
                ) {
                    val placeholderHeight = when (layout) {
                        FolderGridLayout.LIST -> 64.dp
                        FolderGridLayout.GRID -> 132.dp
                        FolderGridLayout.MEDIUM -> 116.dp
                        FolderGridLayout.COMPACT -> 84.dp
                    }
                    items(count = layout.columns * 3) {
                        ShimmerFolderItem(Modifier.heightIn(min = placeholderHeight))
                    }
                }
                folders.isEmpty() -> Column(
                    modifier = Modifier.fillMaxSize().padding(bottom = bottomContentPadding)
                        .verticalScroll(rememberScrollState(), enabled = interactive)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = stringResource(
                            if (hasError) R.string.home_load_folders_error else R.string.home_empty_folders
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    if (hasError) {
                        Text(
                            text = stringResource(R.string.home_load_retry_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                else -> LazyVerticalGrid(
                    columns = columns,
                    state = gridState,
                    contentPadding = padding,
                    horizontalArrangement = spacing,
                    verticalArrangement = spacing,
                    userScrollEnabled = interactive,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items = folders, key = { it.path }) { folder ->
                        FolderGridItem(
                            folder = folder,
                            layout = layout,
                            interactive = interactive,
                            onOpen = { onFolderClick(folder) },
                            onInfo = { infoPath = folder.path }
                        )
                    }
                }
            }
        }
    }

    if (interactive && infoPath != null) {
        folders.firstOrNull { it.path == infoPath }?.let { folder ->
            FolderInfoDialog(folder = folder, onDismiss = { infoPath = null })
        }
    }
}

@Composable
private fun FolderGridHeader(
    layout: FolderGridLayout,
    onLayoutSelected: (FolderGridLayout) -> Unit,
    enabled: Boolean
) {
    var expanded by remember { mutableStateOf(false) }
    val layoutLabel = pluralStringResource(R.plurals.home_folder_columns, layout.columns, layout.columns)
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = FolderGridSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.home_tab_folder),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        Box {
            IconButton(
                enabled = enabled,
                onClick = { expanded = true },
                modifier = Modifier.semantics { stateDescription = layoutLabel }
            ) {
                Icon(
                    imageVector = when (layout) {
                        FolderGridLayout.LIST -> Icons.AutoMirrored.Outlined.ViewList
                        FolderGridLayout.GRID -> Icons.Outlined.ViewModule
                        FolderGridLayout.MEDIUM, FolderGridLayout.COMPACT -> Icons.Outlined.GridView
                    },
                    contentDescription = stringResource(R.string.home_folder_view)
                )
            }
            DropdownMenu(expanded = expanded && enabled, onDismissRequest = { expanded = false }) {
                FolderGridLayout.entries.forEach { option ->
                    val isSelected = option == layout
                    DropdownMenuItem(
                        text = {
                            Text(pluralStringResource(R.plurals.home_folder_columns, option.columns, option.columns))
                        },
                        modifier = Modifier.semantics { selected = isSelected },
                        trailingIcon = {
                            if (isSelected) Icon(Icons.Filled.Check, contentDescription = null)
                        },
                        onClick = {
                            expanded = false
                            onLayoutSelected(option)
                        }
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = {
                        val columns = FolderGridLayout.Default.columns
                        Text(pluralStringResource(R.plurals.home_folder_view_reset, columns, columns))
                    },
                    onClick = {
                        expanded = false
                        onLayoutSelected(FolderGridLayout.Default)
                    }
                )
            }
        }
    }
}

@Composable
private fun FolderInfoDialog(folder: FolderItem, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.home_folder_info)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(folder.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.home_video_count, folder.videoCount),
                    style = MaterialTheme.typography.bodyMedium.withTabularNumbers()
                )
                Text(
                    text = stringResource(R.string.home_info_location),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = folder.path.ifBlank { stringResource(R.string.home_info_unavailable) },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.home_info_close)) }
        }
    )
}
