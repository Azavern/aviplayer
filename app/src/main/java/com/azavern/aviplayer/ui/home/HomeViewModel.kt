package com.azavern.aviplayer.ui.home

import android.content.IntentSender
import android.database.SQLException
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.FolderGridLayout
import com.azavern.aviplayer.data.model.FolderItem
import com.azavern.aviplayer.data.model.PlaylistEntry
import com.azavern.aviplayer.data.model.SortConfig
import com.azavern.aviplayer.data.model.SortField
import com.azavern.aviplayer.data.model.VideoItem
import com.azavern.aviplayer.data.repository.FolderRepository
import com.azavern.aviplayer.data.repository.PlaybackRepository
import com.azavern.aviplayer.data.repository.PlaylistOrderResult
import com.azavern.aviplayer.data.repository.PlaylistPickWriteResult
import com.azavern.aviplayer.data.repository.PlaylistRepository
import com.azavern.aviplayer.data.repository.SettingsRepository
import com.azavern.aviplayer.data.repository.VideoRepository
import com.azavern.aviplayer.data.source.MediaWriteResult
import com.azavern.aviplayer.utils.FileUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

/**
 * ViewModel Beranda (Blueprint Bagian 7 & Milestone 3).
 *
 * Data hanya dimuat setelah izin baca media diberikan — HomeActivity
 * melaporkan hasil izin lewat [onPermissionResult] (termasuk izin yang
 * sudah diberikan sebelumnya lewat Pengaturan HP).
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val videoRepository: VideoRepository,
    private val folderRepository: FolderRepository,
    private val settingsRepository: SettingsRepository,
    private val playbackRepository: PlaybackRepository,
    private val playlistRepository: PlaylistRepository,
    private val playbackSession: com.azavern.aviplayer.player.session.PlaybackSession
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val libraryResults = Channel<Int>(Channel.BUFFERED)
    val libraryResultMessages = libraryResults.receiveAsFlow()

    private var videoLoadJob: Job? = null
    private var folderGridJob: Job? = null
    private var folderVideoJob: Job? = null
    private var playlistEntriesJob: Job? = null
    private var pickerVideosJob: Job? = null
    private var storedPlaylistEntries = emptyList<PlaylistEntry>()

    init {
        viewModelScope.launch { settingsRepository.getTodayAutoRemove().collect { enabled ->
            _uiState.update { it.copy(todayAutoRemove = enabled) }
        } }
        viewModelScope.launch {
            playbackSession.uiState.collect { active ->
                if (active.sessionActive) _uiState.update { state ->
                    state.copy(lastPlayedVideoId = active.videoId, lastPlayedPath = active.videoPath,
                        lastPlayedTitle = active.videoTitle,
                        playbackPositions = state.playbackPositions + (active.videoId to active.currentPositionMs),
                        miniBarDismissed = if (state.lastPlayedVideoId == active.videoId) state.miniBarDismissed else false)
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.getGeneralSettings().catch { error ->
                if (error !is IOException) throw error
            }.collect { settings -> _uiState.update { it.copy(showDetailHeading = settings.showDetailHeading) } }
        }
        // Tema mengikuti SettingsRepository (Milestone 4): HomeActivity
        // meneruskan themeConfig dari state ini ke AppTheme.
        viewModelScope.launch {
            settingsRepository.getThemeConfig().collect { config ->
                _uiState.update { it.copy(themeConfig = config) }
            }
        }
        // Urutan daftar (sorting global) mengikuti SettingsRepository.
        viewModelScope.launch {
            settingsRepository.getSortConfig().collect { config ->
                _uiState.update { it.copy(sortConfig = config) }
            }
        }
        viewModelScope.launch {
            val layout = try {
                settingsRepository.getFolderGridLayout()
            } catch (_: IOException) {
                FolderGridLayout.Default
            }
            _uiState.update { it.copy(folderGridLayout = layout, folderGridLayoutBusy = false) }
        }
    }

    /** Hasil izin dari HomeActivity; saat diberikan, muat semua data. */
    fun onPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(hasPermission = granted) }
        if (granted) {
            refreshTodayLibrary()
            if (_uiState.value.playlistPicker != null) loadPickerVideos()
            loadVideos()
            loadFolders()
            _uiState.value.activeFolder?.let { loadFolderVideos(it) }
            loadPlaylists()
            refreshPlaybackInfo()
        } else {
            pickerVideosJob?.cancel()
        }
    }

    /**
     * Dipanggil HomeActivity.onStart: segarkan info tontonan (bar
     * progres, penanda video terakhir, bar mini) setelah pengguna
     * kembali dari PlayerActivity.
     */
    fun onResume() {
        checkPlaylistExpiry()
        if (_uiState.value.hasPermission) refreshPlaybackInfo()
    }

    private fun refreshPlaybackInfo() {
        viewModelScope.launch {
            val (positions, lastPlayed) = libraryOperationOrNull {
                playbackRepository.getAllPositions() to playbackRepository.getLastPlayed()
            } ?: return@launch
            val active = playbackSession.uiState.value.takeIf { it.sessionActive }
            _uiState.update { state ->
                state.copy(
                    playbackPositions = if (active == null) positions else positions + (active.videoId to active.currentPositionMs),
                    lastPlayedVideoId = active?.videoId ?: lastPlayed?.videoId,
                    lastPlayedPath = active?.videoPath ?: lastPlayed?.videoPath,
                    lastPlayedTitle = active?.videoTitle ?: lastPlayed?.videoPath
                        ?.substringAfterLast('/')
                        ?.substringBeforeLast('.'),
                    // Video terakhir berganti → bar mini boleh tampil lagi.
                    miniBarDismissed = if (lastPlayed?.videoId != state.lastPlayedVideoId) {
                        false
                    } else {
                        state.miniBarDismissed
                    }
                )
            }
        }
    }

    /** Tap bar mini → putar video terakhir (resume bekerja lewat Milestone 2). */
    fun onMiniPlayerClicked() {
        val state = _uiState.value
        val path = state.lastPlayedPath ?: return
        val id = state.lastPlayedVideoId ?: return
        _uiState.update {
            it.copy(
                navigation = HomeNavigation.ToPlayer(
                    path = path,
                    id = id,
                    title = state.lastPlayedTitle ?: "",
                    resumeExisting = playbackSession.hasLiveSession
                )
            )
        }
    }

    fun onMiniBarDismissed() {
        _uiState.update { it.copy(miniBarDismissed = true) }
    }

    /**
     * Muat daftar Video dengan pencarian aktif. Refresh eksplisit memakai
     * jalur pemindaian ulang RP3, sedangkan navigasi dan pencarian memakai cache.
     */
    private fun loadVideos(showLoading: Boolean = true, forceRefresh: Boolean = false) {
        videoLoadJob?.cancel()
        val query = _uiState.value.searchQuery
        _uiState.update { state ->
            state.copy(videoList = state.videoList.copy(
                isLoading = showLoading, isRefreshing = forceRefresh, hasError = false
            ))
        }
        videoLoadJob = viewModelScope.launch {
            videoRepository.searchVideos(query, forceRefresh)
                .catch {
                    _uiState.update { state ->
                        state.copy(videoList = state.videoList.copy(
                            isLoading = false, isRefreshing = false, hasError = true
                        ))
                    }
                }
                .collect { videos ->
                    _uiState.update { it.copy(videoList = HomeVideoList(
                        videos = videos, isLoading = false
                    )).retainVisibleSelection() }
                }
        }
    }

    private fun loadFolders(refreshing: Boolean = false) {
        folderGridJob?.cancel()
        _uiState.update { it.copy(isFolderGridRefreshing = refreshing, folderGridHasError = false) }
        folderGridJob = viewModelScope.launch {
            folderRepository.getVisibleFolders()
                .catch {
                    _uiState.update { it.copy(
                        isFolderGridLoading = false, isFolderGridRefreshing = false,
                        folderGridHasError = true
                    ) }
                }
                .collect { folders ->
                    _uiState.update { it.copy(
                        folders = folders, isFolderGridLoading = false,
                        isFolderGridRefreshing = false, folderGridHasError = false
                    ) }
                }
        }
    }

    fun onTabSelected(tab: HomeTab) {
        if (tab == HomeTab.PLAYLIST) checkPlaylistExpiry()
        _uiState.update { it.withSelectionCleared().copy(activeTab = tab) }
    }

    /** Pencarian hanya mengubah daftar tab Video. */
    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.withSelectionCleared().copy(
            searchQuery = query, videoList = HomeVideoList()
        ) }
        loadVideos()
    }

    fun onFolderGridLayoutSelected(layout: FolderGridLayout) {
        if (_uiState.value.folderGridLayoutBusy) return
        _uiState.update { it.copy(folderGridLayoutBusy = true) }
        viewModelScope.launch {
            try {
                settingsRepository.updateFolderGridLayout(layout)
                _uiState.update { it.copy(folderGridLayout = layout) }
            } catch (_: IOException) {
                _uiState.update { it.copy(folderGridLayoutSaveFailed = true) }
            } finally {
                _uiState.update { it.copy(folderGridLayoutBusy = false) }
            }
        }
    }

    fun onFolderGridLayoutSaveFailureShown() {
        _uiState.update { it.copy(folderGridLayoutSaveFailed = false) }
    }

    /** Buka detail di dalam tab Folder. */
    fun onFolderClicked(folder: FolderItem) {
        _uiState.update { it.withSelectionCleared().copy(
            activeFolder = folder, folderVideoList = HomeVideoList()
        ) }
        loadFolderVideos(folder)
    }

    private fun loadFolderVideos(folder: FolderItem, refreshing: Boolean = false) {
        folderVideoJob?.cancel()
        _uiState.update { state ->
            state.copy(folderVideoList = state.folderVideoList.copy(
                isRefreshing = refreshing, hasError = false
            ))
        }
        folderVideoJob = viewModelScope.launch {
            videoRepository.getVideosByFolder(folder.path)
                .catch {
                    _uiState.update { state ->
                        state.copy(folderVideoList = state.folderVideoList.copy(
                            isLoading = false, isRefreshing = false, hasError = true
                        ))
                    }
                }
                .collect { videos ->
                    _uiState.update { it.copy(folderVideoList = HomeVideoList(
                        videos = videos, isLoading = false
                    )).retainVisibleSelection() }
                }
        }
    }

    // ---- Urutan & penyegaran (sorting global + refresh) ----

    /**
     * Pilih bidang urutan dari menu: bidang baru memakai arah
     * bawaannya (mis. Nama → A–Z, Waktu → terbaru dulu). Memilih
     * bidang yang sama tidak mengubah apa pun — arah diatur tombol
     * naik/turun di sebelah menu.
     */
    fun onSortFieldSelected(field: SortField) {
        if (field == _uiState.value.sortConfig.field) return
        viewModelScope.launch {
            settingsRepository.updateSortConfig(SortConfig.forField(field))
        }
    }

    /** Tombol naik/turun: balik arah urutan bidang yang aktif. */
    fun onToggleSortDirection() {
        val current = _uiState.value.sortConfig
        viewModelScope.launch {
            settingsRepository.updateSortConfig(
                current.copy(ascending = !current.ascending)
            )
        }
    }

    /**
     * Segarkan daftar yang sedang tampil (tarik ke bawah atau tombol
     * refresh): scan ulang MediaStore untuk konteks saat ini — daftar
     * Beranda, hasil pencarian, isi folder, daftar folder, atau
     * playlist — supaya file yang baru masuk muncul tanpa membuka
     * ulang aplikasi. Indikator berhenti saat emisi baru tiba.
     */
    fun refresh() {
        val state = _uiState.value
        if (!state.hasPermission || state.isRefreshing) return
        refreshTodayLibrary()
        when (state.activeTab) {
            HomeTab.VIDEO -> loadVideos(showLoading = false, forceRefresh = true)
            HomeTab.FOLDER -> {
                val folder = state.activeFolder
                if (folder == null) loadFolders(refreshing = true)
                else loadFolderVideos(folder, refreshing = true)
            }
            HomeTab.PLAYLIST -> {
                _uiState.update { it.copy(isPlaylistRefreshing = true) }
                loadPlaylists()
            }
        }
    }

    /** Tutup detail dan kembali ke grid di tab Folder. */
    fun onCloseFolder() {
        folderVideoJob?.cancel()
        folderVideoJob = null
        _uiState.update { it.withSelectionCleared().copy(
            activeFolder = null, folderVideoList = HomeVideoList()
        ) }
    }

    private fun reloadAfterMediaWrite() {
        loadVideos(showLoading = false)
        loadFolders()
        _uiState.value.activeFolder?.let { loadFolderVideos(it) }
    }

    fun onVideoClicked(video: VideoItem) {
        // Di mode seleksi, klik biasa = pilih / batal pilih.
        if (_uiState.value.selectionMode) {
            toggleSelection(video)
            return
        }
        navigateToPlayer(video)
    }

    /** Menu titik-tiga "Putar": selalu memutar, termasuk dari dalam mode seleksi. */
    fun onPlayMenuClicked(video: VideoItem) {
        exitSelectionMode()
        navigateToPlayer(video)
    }

    private fun navigateToPlayer(video: VideoItem) {
        // Antrean mengikuti urutan daftar aktif, termasuk hasil pencarian atau isi folder.
        val displayed = _uiState.value.displayedVideos
        _uiState.update {
            it.copy(
                navigation = HomeNavigation.ToPlayer(
                    path = video.path,
                    id = video.id,
                    title = video.name,
                    queuePaths = displayed.map { item -> item.path },
                    queueTitles = displayed.map { item -> item.name },
                    queueDurations = displayed.map { item -> item.durationMs }
                )
            )
        }
    }

    private fun refreshTodayLibrary() {
        viewModelScope.launch {
            _uiState.update { it.copy(todayLoading = true, todayError = false) }
            val result = libraryOperationOrNull { playlistRepository.refreshToday() }
            _uiState.update { it.copy(todayLoading = false, todayError = result == null) }
        }
    }

    fun restoreToday() = writePlaylist {
        playlistRepository.refreshToday(restore = true)
        true
    }

    fun setTodayAutoRemove(enabled: Boolean) = writePlaylist {
        settingsRepository.setTodayAutoRemove(enabled)
        true
    }

    fun openTodayCopy() {
        if (_uiState.value.todayLoading || _uiState.value.playlistWriteBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(todayLoading = true, todayError = false) }
            val day = playlistRepository.todayDay()
            val videos = libraryOperationOrNull { playlistRepository.refreshToday() }
            _uiState.update { it.copy(todayLoading = false, todayError = videos == null,
                todayCopyDay = day.takeIf { videos != null && day == playlistRepository.todayDay() },
                todayCopyVideos = videos.orEmpty(), todayCopySelection = emptyList(), todayCopyMode = 0) }
        }
    }

    fun closeTodayCopy() {
        if (!_uiState.value.playlistWriteBusy) _uiState.update { it.copy(todayCopyDay = null, todayCopySelection = emptyList()) }
    }

    fun selectTodayCopyMode(mode: Int) { if (!_uiState.value.playlistWriteBusy) _uiState.update { it.copy(todayCopyMode = mode) } }
    fun selectTodayCopyVideo(path: String) {
        if (!_uiState.value.playlistWriteBusy) _uiState.update {
            it.copy(todayCopySelection = if (path in it.todayCopySelection) it.todayCopySelection - path else it.todayCopySelection + path)
        }
    }

    fun saveTodayCopy() {
        val state = _uiState.value
        val day = state.todayCopyDay ?: return
        writePlaylist(onSaved = { _uiState.update { it.copy(todayCopyDay = null, todayCopySelection = emptyList()) } }) {
            playlistRepository.saveToday(day, state.todayCopyMode, state.todayCopySelection)
        }
    }

    // ---- Playlist (Milestone 10) ----

    private fun checkPlaylistExpiry() {
        viewModelScope.launch { libraryOperationOrNull { playlistRepository.removeExpiredPlaylists() } }
    }

    fun loadPlaylists() {
        checkPlaylistExpiry()
        viewModelScope.launch {
            playlistRepository.getAllPlaylists()
                .catch { e ->
                    _uiState.update { it.copy(isPlaylistRefreshing = false, error = e.message) }
                }
                .collect { playlists ->
                    _uiState.update { it.copy(playlists = playlists, isPlaylistRefreshing = false) }
                    val openId = _uiState.value.openPlaylistId
                    if (openId != null && playlists.none { it.id == openId }) onClosePlaylist()
                }
        }
    }

    fun createPlaylist(name: String, expiresAt: Long?, onFinished: (Boolean) -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        var createdId = 0L
        writePlaylist(onFinished = onFinished, onSaved = {
            onPlaylistClicked(createdId)
            _uiState.update { it.copy(playlistPicker = PlaylistVideoPickerState(createdId, trimmed)) }
            loadPickerVideos()
        }) {
            createdId = playlistRepository.createPlaylist(trimmed, expiresAt)
            createdId > 0
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String, expiresAt: Long?, onFinished: (Boolean) -> Unit) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val current = _uiState.value.playlists.find { it.id == playlistId }
        if (current?.name == trimmed && current.expiresAt == expiresAt) { onFinished(true); return }
        writePlaylist(noRowsMessage = R.string.library_result_playlist_missing, onFinished = onFinished) {
            playlistRepository.editPlaylist(playlistId, trimmed, expiresAt) > 0
        }
    }

    fun deletePlaylist(playlistId: Long) {
        writePlaylist(
            noRowsMessage = R.string.library_result_playlist_missing,
            onSaved = { if (_uiState.value.openPlaylistId == playlistId) onClosePlaylist() }
        ) { playlistRepository.deletePlaylist(playlistId) > 0 }
    }

    /** Buka detail playlist: muat entrinya dan ikuti perubahannya. */
    fun onPlaylistClicked(playlistId: Long) {
        checkPlaylistExpiry()
        storedPlaylistEntries = emptyList()
        _uiState.update {
            it.copy(
                openPlaylistId = playlistId, playlistEntries = emptyList(),
                playlistEntriesLoading = true, playlistEntriesError = false
            )
        }
        playlistEntriesJob?.cancel()
        playlistEntriesJob = viewModelScope.launch {
            playlistRepository.getPlaylistEntries(playlistId)
                .catch { _uiState.update { it.copy(playlistEntriesLoading = false, playlistEntriesError = true) } }
                .collect { entries ->
                    storedPlaylistEntries = entries
                    _uiState.update {
                        it.copy(playlistEntries = entries, playlistEntriesLoading = false, playlistEntriesError = false)
                    }
                }
        }
    }

    fun onClosePlaylist() {
        playlistEntriesJob?.cancel()
        playlistEntriesJob = null
        storedPlaylistEntries = emptyList()
        pickerVideosJob?.cancel()
        pickerVideosJob = null
        _uiState.update {
            it.copy(
                openPlaylistId = null, playlistEntries = emptyList(), playlistPicker = null,
                playlistEntriesLoading = false, playlistEntriesError = false
            )
        }
    }

    fun openPlaylistPicker() {
        if (_uiState.value.playlists.any { it.id == _uiState.value.openPlaylistId && it.isToday }) return
        val state = _uiState.value
        val playlist = state.playlists.firstOrNull { it.id == state.openPlaylistId } ?: return
        if (!state.hasPermission || state.playlistPicker != null || state.playlistEntriesLoading ||
            state.playlistEntriesError
        ) return
        _uiState.update { it.copy(playlistPicker = PlaylistVideoPickerState(playlist.id, playlist.name)) }
        loadPickerVideos()
    }

    fun loadPickerVideos() {
        val state = _uiState.value
        if (state.playlistPicker == null || !state.hasPermission) return
        pickerVideosJob?.cancel()
        updatePicker { copy(loading = true, hasError = false) }
        pickerVideosJob = viewModelScope.launch {
            videoRepository.getAllVideos()
                .catch { updatePicker { copy(loading = false, hasError = true) } }
                .collect { sorted ->
                    val library = PlaylistPickerLibrary(sorted.distinctBy { it.path })
                    updatePicker { copy(library = library, loading = false, hasError = false) }
                }
        }
    }

    fun retryPlaylistPickerLists() {
        val state = _uiState.value
        if (state.playlistEntriesError) state.openPlaylistId?.let(::onPlaylistClicked)
        loadPickerVideos()
        loadFolders()
    }

    fun closePlaylistPicker() {
        if (_uiState.value.playlistPicker?.busy == true) return
        pickerVideosJob?.cancel()
        pickerVideosJob = null
        _uiState.update { it.copy(playlistPicker = null) }
    }

    fun onPlaylistPickerBack() {
        val picker = _uiState.value.playlistPicker ?: return
        if (picker.busy) return
        if (!picker.showFolders || picker.folder == null) closePlaylistPicker()
        else updatePicker { copy(folder = null, query = "") }
    }

    fun setPlaylistPickerFolders(showFolders: Boolean) = editPicker {
        if (this.showFolders == showFolders) this else copy(showFolders = showFolders, query = "")
    }

    fun searchPlaylistPicker(query: String) = editPicker { copy(query = query) }

    fun openPlaylistPickerFolder(folder: FolderItem) =
        editPicker { copy(folder = folder, query = "") }

    fun togglePlaylistPickerVideo(path: String) = editPicker { togglePaths(listOf(path)) }

    fun selectPlaylistPickerFolder(path: String) =
        editPicker { togglePaths(videosInFolder(path).map { it.path }) }

    fun selectAllPlaylistPickerItems() {
        val folders = _uiState.value.folders
        editPicker { togglePaths(visiblePaths(folders)) }
    }

    fun dismissPlaylistPickerConfirmation() = updatePicker { copy(confirmation = null) }

    fun ignorePlaylistDuplicates() = updatePicker {
        val duplicates = confirmation as? PlaylistPickerConfirmation.Duplicates ?: return@updatePicker this
        copy(selectedPaths = selectedPaths.filterNot { it in duplicates.paths }, confirmation = null)
    }

    fun addPlaylistPickerVideos(keepDuplicates: Boolean = false) {
        val confirmation = _uiState.value.playlistPicker?.confirmation
        val approved = if (keepDuplicates) {
            (confirmation as? PlaylistPickerConfirmation.Duplicates)?.paths ?: return
        } else emptySet()
        writePlaylistPicker { playlistRepository.addPickedVideos(playlistId, selectedPaths, approved) }
    }

    fun removePlaylistPickerVideos(removeAll: Boolean? = null) {
        val state = _uiState.value
        val picker = state.playlistPicker ?: return
        if (!playlistSelectionCanRemove(picker.selectedPaths, state.playlistEntries)) return
        if (removeAll != null && picker.confirmation != PlaylistPickerConfirmation.RepeatedEntries) return
        writePlaylistPicker { playlistRepository.removePickedVideos(playlistId, selectedPaths, removeAll) }
    }

    private fun writePlaylistPicker(write: suspend PlaylistVideoPickerState.() -> PlaylistPickWriteResult) {
        val state = _uiState.value
        val picker = state.playlistPicker ?: return
        if (picker.busy || picker.selectedPaths.isEmpty() || picker.loading || picker.hasError ||
            !state.hasPermission || state.openPlaylistId != picker.playlistId
        ) return

        updatePicker { copy(busy = true, confirmation = null) }
        viewModelScope.launch {
            val result = libraryOperationOrNull { picker.write() }
            // The parent may expire while metadata or the transaction is in flight.
            if (_uiState.value.openPlaylistId != picker.playlistId ||
                _uiState.value.playlistPicker?.playlistId != picker.playlistId
            ) return@launch
            updatePicker { copy(busy = false) }
            when (result) {
                PlaylistPickWriteResult.Saved -> {
                    closePlaylistPicker()
                    libraryResults.send(R.string.library_result_success)
                }
                is PlaylistPickWriteResult.Duplicates -> updatePicker {
                    copy(confirmation = PlaylistPickerConfirmation.Duplicates(result.paths))
                }
                PlaylistPickWriteResult.RepeatedEntries -> updatePicker {
                    copy(confirmation = PlaylistPickerConfirmation.RepeatedEntries)
                }
                else -> libraryResults.send(
                    when (result) {
                        PlaylistPickWriteResult.MissingPlaylist -> R.string.library_result_playlist_missing
                        PlaylistPickWriteResult.MissingMedia -> R.string.playlist_picker_missing_media
                        PlaylistPickWriteResult.MissingEntries -> R.string.library_result_order_changed
                        else -> R.string.library_result_failure
                    }
                )
            }
        }
    }

    private inline fun updatePicker(change: PlaylistVideoPickerState.() -> PlaylistVideoPickerState) {
        _uiState.update { state -> state.copy(playlistPicker = state.playlistPicker?.change()) }
    }

    private inline fun editPicker(crossinline change: PlaylistVideoPickerState.() -> PlaylistVideoPickerState) {
        updatePicker { if (busy || confirmation != null) this else change() }
    }

    /** Menu video "Tambah ke Playlist" → tampilkan dialog pemilih. */
    fun onAddToPlaylistRequested(video: VideoItem) {
        _uiState.update { it.copy(pendingPlaylistVideo = video) }
    }

    fun onAddToPlaylistDismissed() {
        _uiState.update { it.copy(pendingPlaylistVideo = null) }
    }

    /** Dialog pemilih: tambahkan video yang menunggu ke playlist tujuan. */
    fun addPendingVideoToPlaylist(playlistId: Long) {
        val video = _uiState.value.pendingPlaylistVideo ?: return
        _uiState.update { it.copy(pendingPlaylistVideo = null) }
        writePlaylist(
            noRowsMessage = R.string.library_result_playlist_missing,
            onSaved = ::exitSelectionMode
        ) { playlistRepository.addVideosToPlaylist(playlistId, listOf(video.path)) }
    }

    /** Dialog pemilih: buat playlist baru lalu langsung isi dengan video yang menunggu. */
    fun createPlaylistAndAddPending(name: String, expiresAt: Long?, onFinished: (Boolean) -> Unit) {
        val trimmed = name.trim()
        val video = _uiState.value.pendingPlaylistVideo ?: return
        if (trimmed.isEmpty()) return
        writePlaylist(onFinished = onFinished, onSaved = {
            _uiState.update { it.copy(pendingPlaylistVideo = null) }
            exitSelectionMode()
        }) {
            playlistRepository.createPlaylistWithVideos(trimmed, listOf(video.path), expiresAt)
        }
    }

    fun removePlaylistEntry(entry: PlaylistEntry) {
        writePlaylist(noRowsMessage = R.string.library_result_entry_missing) {
            playlistRepository.removeVideoFromPlaylist(entry.id) > 0
        }
    }

    /** Geser entri saat drag reorder (state berubah seketika; simpan saat drag selesai). */
    fun movePlaylistEntry(fromIndex: Int, toIndex: Int) {
        if (_uiState.value.playlists.any { it.id == _uiState.value.openPlaylistId && it.isToday }) return
        val current = _uiState.value.playlistEntries
        if (fromIndex !in current.indices || toIndex !in current.indices) return
        val reordered = current.toMutableList().apply {
            add(toIndex, removeAt(fromIndex))
        }
        _uiState.update { it.copy(playlistEntries = reordered) }
    }

    /** Drag selesai → tulis urutan baru ke database. */
    fun persistPlaylistEntryOrder() {
        val state = _uiState.value
        val playlistId = state.openPlaylistId ?: return
        val entries = state.playlistEntries
        val entryIds = entries.map { it.id }
        if (entryIds == storedPlaylistEntries.map { it.id }) return

        viewModelScope.launch {
            val result = libraryOperationOrNull { playlistRepository.reorderEntries(playlistId, entryIds) }
            when (result) {
                PlaylistOrderResult.SAVED -> libraryResults.send(R.string.library_result_success)
                PlaylistOrderResult.UNCHANGED -> Unit
                else -> {
                    _uiState.update { current ->
                        if (current.openPlaylistId == playlistId && current.playlistEntries == entries) {
                            current.copy(playlistEntries = storedPlaylistEntries)
                        } else {
                            current
                        }
                    }
                    libraryResults.send(
                        if (result == PlaylistOrderResult.STALE) R.string.library_result_order_changed
                        else R.string.library_result_failure
                    )
                }
            }
        }
    }

    private fun writePlaylist(
        noRowsMessage: Int = R.string.library_result_failure,
        onSaved: () -> Unit = {},
        onFinished: (Boolean) -> Unit = {},
        write: suspend () -> Boolean
    ) {
        if (_uiState.value.playlistWriteBusy) { onFinished(false); return }
        _uiState.update { it.copy(playlistWriteBusy = true) }
        viewModelScope.launch {
            val message = when (libraryOperationOrNull(write)) {
                true -> {
                    onSaved()
                    R.string.library_result_success
                }
                false -> noRowsMessage
                null -> R.string.library_result_failure
            }
            val success = message == R.string.library_result_success
            _uiState.update { it.copy(playlistWriteBusy = false,
                playlistWriteRevision = it.playlistWriteRevision + if (success) 1 else 0) }
            onFinished(success)
            libraryResults.send(message)
        }
    }

    private suspend fun <T> libraryOperationOrNull(write: suspend () -> T): T? = try {
        write()
    } catch (error: SQLException) {
        Log.w("HomeViewModel", "Library write failed (${error.javaClass.simpleName})")
        null
    } catch (error: IOException) {
        Log.w("HomeViewModel", "Library write failed (${error.javaClass.simpleName})")
        null
    } catch (error: SecurityException) {
        Log.w("HomeViewModel", "Library write failed (${error.javaClass.simpleName})")
        null
    }

    /** Putar playlist dari entri tertentu (Play All = dari indeks 0). */
    fun onPlayPlaylist(startEntry: PlaylistEntry) {
        val entries = _uiState.value.playlistEntries
        if (entries.isEmpty()) return
        _uiState.update {
            it.copy(
                navigation = HomeNavigation.ToPlayer(
                    path = startEntry.videoPath,
                    id = com.azavern.aviplayer.utils.FileUtils.generateVideoId(startEntry.videoPath),
                    title = startEntry.videoTitle,
                    queuePaths = entries.map { entry -> entry.videoPath },
                    queueTitles = entries.map { entry -> entry.videoTitle },
                    queueDurations = entries.map { entry -> entry.durationMs }
                )
            )
        }
    }

    /** Dipanggil HomeScreen setelah event navigasi diteruskan ke Activity. */
    fun onNavigationHandled() {
        _uiState.update { it.copy(navigation = null) }
    }

    // ---- Aksi file: ganti nama, info, hapus (menu titik-tiga video) ----

    private data class PendingMediaConsent(
        val retry: () -> Unit,
        val deniedMessage: Int
    )

    private var pendingMediaConsent: PendingMediaConsent? = null

    fun onRenameVideoRequested(video: VideoItem) {
        _uiState.update { it.copy(pendingFileAction = PendingFileAction.Rename(video)) }
    }

    fun onFileInfoRequested(video: VideoItem) {
        _uiState.update { it.copy(pendingFileAction = PendingFileAction.Info(video)) }
    }

    fun onDeleteVideoRequested(video: VideoItem) {
        _uiState.update { it.copy(pendingFileAction = PendingFileAction.Delete(video)) }
    }

    fun onFileActionDismissed() {
        _uiState.update { it.copy(pendingFileAction = null) }
    }

    /**
     * Konfirmasi dialog ganti nama. Ekstensi tidak pernah berubah;
     * karakter yang dilarang nama file dibuang. Nama yang sama tidak perlu ditulis.
     */
    fun confirmRenameVideo(newBaseName: String) {
        val action = _uiState.value.pendingFileAction as? PendingFileAction.Rename ?: return
        val video = action.video
        val trimmed = newBaseName.trim()
        val clean = trimmed
            .replace(Regex("[\\\\/:*?\"<>|]"), "")
            .trim()
        _uiState.update { it.copy(pendingFileAction = null) }
        if (clean.isEmpty()) {
            viewModelScope.launch { libraryResults.send(R.string.library_result_invalid_name) }
            return
        }
        val removedInvalidSymbols = clean != trimmed
        if (clean == video.name) {
            if (removedInvalidSymbols) {
                viewModelScope.launch { libraryResults.send(R.string.library_rename_symbols_rejected) }
            }
            return
        }
        val extension = video.fileName.substringAfterLast('.', "")
        val newDisplayName = if (extension.isEmpty()) clean else "$clean.$extension"
        val newPath = "${video.folderPath}/$newDisplayName"
        performRename(video, newDisplayName, newPath, clean, removedInvalidSymbols, isRetry = false)
    }

    private fun performRename(
        video: VideoItem,
        newDisplayName: String,
        newPath: String,
        newTitle: String,
        removedInvalidSymbols: Boolean,
        isRetry: Boolean
    ) {
        viewModelScope.launch {
            val result = libraryOperationOrNull { videoRepository.renameVideo(video.path, newDisplayName) }
            when (result) {
                MediaWriteResult.Success -> {
                    val updated = libraryOperationOrNull {
                        val position = playbackRepository.getLastPosition(video.id)
                        if (position > 0L) {
                            playbackRepository.savePosition(
                                FileUtils.generateVideoId(newPath), newPath, position,
                                video.durationMs
                            )
                            playbackRepository.deletePosition(video.id)
                        }
                        playlistRepository.updateEntriesForRenamedVideo(video.path, newPath, newTitle)
                    } != null
                    val message = when {
                        !updated -> R.string.library_result_metadata_partial
                        removedInvalidSymbols -> R.string.library_rename_success_normalized
                        else -> R.string.library_result_success
                    }
                    finishMediaWrite(message)
                }
                is MediaWriteResult.NeedsConsent -> {
                    val launched = !isRetry && requestMediaConsent(
                        result.intentSender, R.string.library_result_consent_denied
                    ) {
                        performRename(
                            video, newDisplayName, newPath, newTitle, removedInvalidSymbols, isRetry = true
                        )
                    }
                    if (!launched) libraryResults.send(R.string.library_result_failure)
                }
                else -> libraryResults.send(R.string.library_result_failure)
            }
        }
    }

    /** Konfirmasi dialog hapus: file dihapus permanen dari perangkat. */
    fun confirmDeleteVideo() {
        val action = _uiState.value.pendingFileAction as? PendingFileAction.Delete ?: return
        val video = action.video
        _uiState.update { it.copy(pendingFileAction = null) }
        performDelete(video, isRetry = false)
    }

    private fun performDelete(video: VideoItem, isRetry: Boolean) {
        viewModelScope.launch {
            val result = libraryOperationOrNull { videoRepository.deleteVideo(video.path) }
            when (result) {
                MediaWriteResult.Success -> {
                    val cleaned = cleanDeletedVideo(video)
                    finishMediaWrite(
                        if (cleaned) R.string.library_result_success else R.string.library_result_metadata_partial
                    )
                }
                is MediaWriteResult.NeedsConsent -> {
                    val launched = !isRetry && requestMediaConsent(
                        result.intentSender, R.string.library_result_consent_denied
                    ) { performDelete(video, isRetry = true) }
                    if (!launched) libraryResults.send(R.string.library_result_failure)
                }
                else -> libraryResults.send(R.string.library_result_failure)
            }
        }
    }

    private suspend fun cleanDeletedVideo(video: VideoItem): Boolean {
        val removedPosition = libraryOperationOrNull { playbackRepository.deletePosition(video.id) } != null
        val removedEntries = libraryOperationOrNull { playlistRepository.removeAllEntriesForVideo(video.path) } != null
        return removedPosition && removedEntries
    }

    private suspend fun finishMediaWrite(message: Int) {
        exitSelectionMode()
        refreshPlaybackInfo()
        reloadAfterMediaWrite()
        libraryResults.send(message)
    }

    private fun requestMediaConsent(sender: IntentSender, deniedMessage: Int, retry: () -> Unit): Boolean {
        if (pendingMediaConsent != null) return false
        pendingMediaConsent = PendingMediaConsent(retry, deniedMessage)
        _uiState.update { it.copy(consentIntentSender = sender) }
        return true
    }

    /** HomeScreen sudah meluncurkan dialog persetujuan sistem. */
    fun onConsentLaunched() {
        _uiState.update { it.copy(consentIntentSender = null) }
    }

    /** Hasil dialog persetujuan sistem: ulangi operasi yang menunggu bila disetujui. */
    fun onConsentResult(granted: Boolean) {
        val pending = pendingMediaConsent ?: return
        pendingMediaConsent = null
        if (granted) {
            refreshTodayLibrary()
            pending.retry()
        } else {
            viewModelScope.launch { libraryResults.send(pending.deniedMessage) }
        }
    }

    // ---- Mode seleksi banyak video (permintaan Veo 2026-11-04) ----
    //
    // Masuk lewat tekan-tahan pada kotak video (di mana pun kecuali
    // tombol titik-tiga) atau item "Pilih" di menu titik-tiga. Selama
    // mode ini aktif, klik biasa pada video = pilih / batal pilih, dan
    // urutan memilih menentukan nomor pada lingkaran tiap video serta
    // urutan antrean/playlist hasil tombol Putar.

    /** Video terpilih, terurut sesuai urutan memilih. */
    private fun orderedSelectedVideos(): List<VideoItem> {
        val state = _uiState.value
        val byId = state.displayedVideos.associateBy { it.id }
        return state.selectedVideoIds.mapNotNull { byId[it] }
    }

    fun onVideoLongPressed(video: VideoItem) = enterSelection(video)

    /** Item "Pilih" di menu titik-tiga: pintu masuk mode seleksi selain tekan-tahan. */
    fun onSelectVideoRequested(video: VideoItem) = enterSelection(video)

    private fun enterSelection(video: VideoItem) {
        if (_uiState.value.selectionMode) {
            toggleSelection(video)
        } else {
            _uiState.update {
                it.copy(selectionMode = true, selectedVideoIds = listOf(video.id))
            }
        }
    }

    private fun toggleSelection(video: VideoItem) {
        val current = _uiState.value.selectedVideoIds
        val updated = if (video.id in current) current - video.id else current + video.id
        if (updated.isEmpty()) {
            exitSelectionMode()
        } else {
            _uiState.update { it.copy(selectedVideoIds = updated) }
        }
    }

    /** Keluar mode seleksi dan lupakan semua pilihan + dialog turunannya. */
    fun exitSelectionMode() {
        _uiState.update { it.withSelectionCleared() }
    }

    private fun HomeUiState.withSelectionCleared(): HomeUiState = copy(
        selectionMode = false,
        selectedVideoIds = emptyList(),
        playlistPickerForSelection = false,
        showSelectionInfo = false,
        showDeleteSelectionConfirm = false
    )

    private fun HomeUiState.retainVisibleSelection(): HomeUiState {
        if (!selectionMode) return this
        val visibleIds = displayedVideos.mapTo(hashSetOf()) { it.id }
        val remaining = selectedVideoIds.filter { it in visibleIds }
        return if (remaining.isEmpty()) withSelectionCleared() else copy(selectedVideoIds = remaining)
    }

    /** Shortcut pojok kanan atas: pilih semua yang tampil; ketuk lagi saat semua terpilih = kosongkan. */
    fun onSelectAllClicked() {
        val state = _uiState.value
        val allIds = state.displayedVideos.map { it.id }
        if (allIds.isEmpty()) return
        if (state.selectedVideoIds.size == allIds.size &&
            state.selectedVideoIds.containsAll(allIds)
        ) {
            exitSelectionMode()
        } else {
            _uiState.update {
                it.copy(selectionMode = true, selectedVideoIds = allIds)
            }
        }
    }

    /**
     * Putar dari bar seleksi: otomatis membuat playlist baru bernama
     * "Playlist NN" (nomor bebas terkecil), mengisinya sesuai urutan
     * memilih, lalu memutar dari video pertama dengan antrean =
     * urutan itu (semantik Veo).
     */
    fun playSelection() {
        val selected = orderedSelectedVideos()
        if (selected.isEmpty()) return
        viewModelScope.launch {
            val saved = libraryOperationOrNull {
                playlistRepository.createPlaylistWithVideos(nextAutoPlaylistName(), selected.map { it.path })
            } == true
            if (!saved) {
                libraryResults.send(R.string.library_result_failure)
                return@launch
            }
            libraryResults.send(R.string.library_result_success)
            exitSelectionMode()
            _uiState.update {
                it.copy(
                    navigation = HomeNavigation.ToPlayer(
                        path = selected.first().path,
                        id = selected.first().id,
                        title = selected.first().name,
                        queuePaths = selected.map { video -> video.path },
                        queueTitles = selected.map { video -> video.name },
                        queueDurations = selected.map { video -> video.durationMs }
                    )
                )
            }
        }
    }

    /** Nama otomatis "Playlist 01", "Playlist 02", … — nomor terkecil yang belum dipakai. */
    private fun nextAutoPlaylistName(): String {
        val used = _uiState.value.playlists.mapNotNull { playlist ->
            Regex("""Playlist (\d+)""").matchEntire(playlist.name)
                ?.groupValues?.get(1)?.toIntOrNull()
        }.toSet()
        var n = 1
        while (n in used) n++
        return "Playlist " + n.toString().padStart(2, '0')
    }

    fun onAddSelectionToPlaylistRequested() {
        if (_uiState.value.selectedVideoIds.isEmpty()) return
        _uiState.update { it.copy(playlistPickerForSelection = true) }
    }

    fun onSelectionPlaylistPickerDismissed() {
        _uiState.update { it.copy(playlistPickerForSelection = false) }
    }

    /** Dialog pemilih: masukkan seluruh pilihan ke playlist tujuan, sesuai urutan memilih. */
    fun addSelectionToPlaylist(playlistId: Long) {
        val selected = orderedSelectedVideos()
        _uiState.update { it.copy(playlistPickerForSelection = false) }
        if (selected.isEmpty()) return
        writePlaylist(
            noRowsMessage = R.string.library_result_playlist_missing,
            onSaved = ::exitSelectionMode
        ) { playlistRepository.addVideosToPlaylist(playlistId, selected.map { it.path }) }
    }

    /** Dialog pemilih: buat playlist baru lalu isi dengan seluruh pilihan. */
    fun createPlaylistAndAddSelection(name: String, expiresAt: Long?, onFinished: (Boolean) -> Unit) {
        val trimmed = name.trim()
        val selected = orderedSelectedVideos()
        if (trimmed.isEmpty() || selected.isEmpty()) return
        writePlaylist(onFinished = onFinished, onSaved = {
            _uiState.update { it.copy(playlistPickerForSelection = false) }
            exitSelectionMode()
        }) {
            playlistRepository.createPlaylistWithVideos(trimmed, selected.map { it.path }, expiresAt)
        }
    }

    /** Ganti nama dari bar seleksi — hanya jalan bila tepat satu video terpilih. */
    fun onRenameSelectionRequested() {
        val selected = orderedSelectedVideos()
        if (selected.size != 1) return
        exitSelectionMode()
        onRenameVideoRequested(selected.first())
    }

    /** Info dari bar seleksi: satu video → info file; banyak → ringkasan pilihan. */
    fun onSelectionInfoRequested() {
        val selected = orderedSelectedVideos()
        when {
            selected.size == 1 -> {
                exitSelectionMode()
                onFileInfoRequested(selected.first())
            }
            selected.size > 1 ->
                _uiState.update { it.copy(showSelectionInfo = true) }
        }
    }

    fun onSelectionInfoDismissed() {
        _uiState.update { it.copy(showSelectionInfo = false) }
    }

    fun onDeleteSelectionRequested() {
        if (_uiState.value.selectedVideoIds.isNotEmpty()) {
            _uiState.update { it.copy(showDeleteSelectionConfirm = true) }
        }
    }

    fun onDeleteSelectionDismissed() {
        _uiState.update { it.copy(showDeleteSelectionConfirm = false) }
    }

    /** Konfirmasi dialog hapus batch: semua file terpilih dihapus permanen. */
    fun confirmDeleteSelection() {
        val selected = orderedSelectedVideos()
        _uiState.update { it.copy(showDeleteSelectionConfirm = false) }
        if (selected.isEmpty()) return
        performBatchDelete(selected, total = selected.size, progress = BatchDeleteProgress(), isRetry = false)
    }

    private data class BatchDeleteProgress(
        val deleted: Int = 0,
        val metadataClean: Boolean = true
    ) {
        fun resultMessage(total: Int): Int = when {
            deleted == total && metadataClean -> R.string.library_result_success
            deleted == total -> R.string.library_result_metadata_partial
            deleted > 0 -> R.string.library_result_delete_partial
            else -> R.string.library_result_failure
        }
    }

    private fun performBatchDelete(
        videos: List<VideoItem>,
        total: Int,
        progress: BatchDeleteProgress,
        isRetry: Boolean
    ) {
        viewModelScope.launch {
            val needsConsent = mutableListOf<VideoItem>()
            var firstConsentSender: IntentSender? = null
            var deleted = progress.deleted
            var metadataClean = progress.metadataClean
            for (video in videos) {
                when (val result = libraryOperationOrNull { videoRepository.deleteVideo(video.path) }) {
                    MediaWriteResult.Success -> {
                        deleted++
                        if (!cleanDeletedVideo(video)) metadataClean = false
                    }
                    is MediaWriteResult.NeedsConsent -> {
                        needsConsent += video
                        if (firstConsentSender == null) firstConsentSender = result.intentSender
                    }
                    else -> Unit
                }
            }
            val updated = BatchDeleteProgress(deleted, metadataClean)
            if (!isRetry && needsConsent.isNotEmpty()) {
                // Android 10 uses the first file's pending permission request.
                val sender = libraryOperationOrNull {
                    videoRepository.createWriteConsentSender(needsConsent.map { it.path })
                } ?: firstConsentSender
                val deniedMessage = if (deleted > 0) R.string.library_result_delete_partial
                    else R.string.library_result_consent_denied
                if (sender != null && requestMediaConsent(sender, deniedMessage) {
                        performBatchDelete(needsConsent, total, updated, isRetry = true)
                    }
                ) {
                    if (deleted > progress.deleted) {
                        refreshPlaybackInfo()
                        reloadAfterMediaWrite()
                    }
                    return@launch
                }
            }
            finishMediaWrite(updated.resultMessage(total))
        }
    }
}
