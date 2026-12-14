package com.azavern.aviplayer.ui.home

import com.azavern.aviplayer.data.model.FolderItem
import com.azavern.aviplayer.data.model.PlaylistEntry
import com.azavern.aviplayer.data.model.VideoItem

data class PlaylistVideoPickerState(
    val playlistId: Long,
    val playlistName: String,
    val library: PlaylistPickerLibrary = PlaylistPickerLibrary(),
    val showFolders: Boolean = false,
    val folder: FolderItem? = null,
    val query: String = "",
    val selectedPaths: List<String> = emptyList(),
    val loading: Boolean = true,
    val hasError: Boolean = false,
    val busy: Boolean = false,
    val confirmation: PlaylistPickerConfirmation? = null
) {
    val selectedOrder: Map<String, Int> = selectedPaths.withIndex().associate { (index, path) ->
        path to (index + 1)
    }

    val showingFolderList: Boolean get() = showFolders && folder == null

    fun visibleFolders(folders: List<FolderItem>): List<FolderItem> =
        folders.filter { it.videos().isNotEmpty() && it.name.contains(query.trim(), ignoreCase = true) }

    fun videosInFolder(path: String): List<VideoItem> = library.byFolder[path].orEmpty()

    fun visibleVideos(): List<VideoItem> {
        val source = if (showFolders && folder != null) videosInFolder(folder.path) else library.videos
        val search = query.trim()
        return if (search.isEmpty()) source else source.filter {
            it.fileName.contains(search, ignoreCase = true)
        }
    }

    fun visiblePaths(folders: List<FolderItem>): List<String> = if (showingFolderList) {
        visibleFolders(folders).flatMap { folder -> folder.videos().map { it.path } }
    } else visibleVideos().map { it.path }

    fun togglePaths(paths: List<String>): PlaylistVideoPickerState {
        if (paths.isEmpty()) return this
        val updated = if (paths.all(selectedOrder::containsKey)) {
            val removed = paths.toHashSet()
            selectedPaths.filterNot { it in removed }
        } else {
            selectedPaths + paths.distinct().filterNot(selectedOrder::containsKey)
        }
        return copy(selectedPaths = updated)
    }

    private fun FolderItem.videos(): List<VideoItem> = videosInFolder(path)
}

data class PlaylistPickerLibrary(val videos: List<VideoItem> = emptyList()) {
    val byFolder: Map<String, List<VideoItem>> = videos.groupBy { it.folderPath }
}

sealed interface PlaylistPickerConfirmation {
    data class Duplicates(val paths: Set<String>) : PlaylistPickerConfirmation
    data object RepeatedEntries : PlaylistPickerConfirmation
}

internal fun playlistSelectionCanRemove(paths: List<String>, entries: List<PlaylistEntry>): Boolean {
    if (paths.isEmpty()) return false
    val existing = entries.mapTo(hashSetOf()) { it.videoPath }
    return paths.all(existing::contains)
}
