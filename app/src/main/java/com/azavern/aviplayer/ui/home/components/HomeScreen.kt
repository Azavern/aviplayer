package com.azavern.aviplayer.ui.home.components

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azavern.aviplayer.R
import com.azavern.aviplayer.ui.theme.withTabularNumbers
import com.azavern.aviplayer.ui.home.HomeNavigation
import com.azavern.aviplayer.ui.home.HomeTab
import com.azavern.aviplayer.ui.home.HomeViewModel
import com.azavern.aviplayer.ui.home.PendingFileAction
import kotlinx.coroutines.launch

/**
 * Root composable Beranda (Blueprint Bagian 7): TopAppBar + konten
 * tab aktif + BottomNavBar. Event navigasi dari state diteruskan ke
 * Activity lewat [onNavigateToPlayer], lalu dibersihkan.
 *
 * Tanpa izin baca media, konten diganti layar permintaan izin —
 * daftar video memang tidak bisa dimuat tanpa izin itu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToPlayer: (HomeNavigation.ToPlayer) -> Unit,
    onRequestPermission: () -> Unit,
    onNavigateToCustomization: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TodayCopyDialog(uiState, viewModel::selectTodayCopyMode, viewModel::selectTodayCopyVideo, viewModel::saveTodayCopy, viewModel::closeTodayCopy)
    androidx.compose.runtime.CompositionLocalProvider(
        LocalPlaylistWriteStatus provides PlaylistWriteStatus(uiState.playlistWriteBusy, uiState.playlistWriteRevision)
    ) {
    val context = LocalContext.current
    LaunchedEffect(viewModel, context) {
        var activeToast: Toast? = null
        viewModel.libraryResultMessages.collect { message ->
            activeToast?.cancel()
            activeToast = Toast.makeText(context, message, Toast.LENGTH_SHORT).also { it.show() }
        }
    }
    LaunchedEffect(uiState.folderGridLayoutSaveFailed) {
        if (uiState.folderGridLayoutSaveFailed) {
            Toast.makeText(context, R.string.home_folder_view_save_failed, Toast.LENGTH_SHORT).show()
            viewModel.onFolderGridLayoutSaveFailureShown()
        }
    }

    LaunchedEffect(uiState.navigation) {
        val navigation = uiState.navigation
        if (navigation is HomeNavigation.ToPlayer) {
            onNavigateToPlayer(navigation)
            viewModel.onNavigationHandled()
        }
    }

    // Dialog persetujuan sistem untuk ganti nama / hapus file milik
    // aplikasi lain (MediaStore): diluncurkan saat ViewModel meminta,
    // hasilnya menentukan operasi yang menunggu dijalankan ulang.
    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        viewModel.onConsentResult(result.resultCode == Activity.RESULT_OK)
    }
    LaunchedEffect(uiState.consentIntentSender) {
        uiState.consentIntentSender?.let { sender ->
            consentLauncher.launch(IntentSenderRequest.Builder(sender).build())
            viewModel.onConsentLaunched()
        }
    }

    // State daftar video di-hoist ke sini supaya FAB "kembali ke atas"
    // bisa mengendalikan daftar yang sama (permintaan Veo 2026-11-04:
    // posisi daftar suka nyangkut di bawah saat pencarian).
    val videoListState = rememberLazyListState()
    val folderGridState = rememberLazyGridState()
    val activeFolder = uiState.activeFolder
    val folderVideoListState = key(activeFolder?.path) { rememberLazyListState() }
    val folderDetailOpen = uiState.activeTab == HomeTab.FOLDER && activeFolder != null
    val activeListState = if (folderDetailOpen) folderVideoListState else videoListState
    val playlistListState = rememberLazyListState()
    val playlistDetailState = key(uiState.openPlaylistId) { rememberLazyListState() }
    val openPlaylist = uiState.playlists.firstOrNull { it.id == uiState.openPlaylistId }
    val playlistDetailOpen = uiState.activeTab == HomeTab.PLAYLIST && openPlaylist != null
    val detailOpen = folderDetailOpen || playlistDetailOpen
    val coroutineScope = rememberCoroutineScope()
    val folderExit = remember(activeFolder?.path, coroutineScope) { DetailExitMotion(coroutineScope) }
    val playlistExit = remember(openPlaylist?.id, coroutineScope) { DetailExitMotion(coroutineScope) }
    val closeFolder = { folderExit.close(viewModel::onCloseFolder) }
    val closePlaylist = { playlistExit.close(viewModel::onClosePlaylist) }
    val showScrollTopButton by remember(activeListState) {
        derivedStateOf { activeListState.firstVisibleItemIndex > 2 }
    }

    val pager = rememberPagerState(initialPage = uiState.activeTab.ordinal) { HomeTab.entries.size }
    val activeTab by rememberUpdatedState(uiState.activeTab)
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { page ->
            val tab = HomeTab.entries[page]
            if (tab != activeTab) viewModel.onTabSelected(tab)
        }
    }
    val density = LocalDensity.current
    val ime = WindowInsets.ime
    val keyboardVisible by remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
    val isScrolling = when (uiState.activeTab) {
        HomeTab.VIDEO -> videoListState.isScrollInProgress
        HomeTab.FOLDER -> if (folderDetailOpen) folderVideoListState.isScrollInProgress
            else folderGridState.isScrollInProgress
        HomeTab.PLAYLIST -> if (openPlaylist != null) playlistDetailState.isScrollInProgress
            else playlistListState.isScrollInProgress
    }
    val scrollRoute = Triple(uiState.activeTab, activeFolder.takeIf { folderDetailOpen }?.path, openPlaylist?.id)
    val (barScroll, barsHiddenByScroll) = rememberHomeBarScroll(scrollRoute, isScrolling)
    val barSlide = animateFloatAsState(
        targetValue = if (barsHiddenByScroll) 1f else 0f,
        animationSpec = tween(HomeBarStyle.slideMs),
        label = "homeBarSlide"
    )
    val showNav = !detailOpen && !uiState.selectionMode
    val miniPath = uiState.lastPlayedPath.takeIf {
        uiState.hasPermission && !uiState.miniBarDismissed && !uiState.selectionMode
    }
    val showMini = miniPath != null
    var measuredBarsHeight by remember(showNav, showMini, uiState.selectionMode, density) {
        mutableIntStateOf(0)
    }
    val reservedBarCount = listOf(showNav, showMini, uiState.selectionMode).count { it }
    val bottomBarPadding = if (reservedBarCount == 0 || keyboardVisible) 0.dp else {
        val estimatedHeight = HomeBarStyle.minimumBarsHeight(reservedBarCount)
        HomeBarStyle.contentReserve(maxOf(estimatedHeight, with(density) { measuredBarsHeight.toDp() }))
    }

    val playlistPicker = uiState.playlistPicker
    BackHandler(enabled = playlistPicker != null || uiState.selectionMode || detailOpen) {
        when {
            playlistPicker != null -> viewModel.onPlaylistPickerBack()
            uiState.selectionMode -> viewModel.exitSelectionMode()
            folderDetailOpen -> closeFolder()
            else -> closePlaylist()
        }
    }

    val background = MaterialTheme.colorScheme.background
    Scaffold(
        topBar = {
            if (playlistPicker != null) return@Scaffold
            if (uiState.selectionMode) {
                // Bar mode seleksi (referensi Veo): X | "Terpilih n/total" | pilih semua.
                TopAppBar(
                    title = {
                        Text(
                            stringResource(
                                R.string.home_selection_title,
                                uiState.selectedVideoIds.size,
                                uiState.displayedVideos.size
                            ),
                            style = LocalTextStyle.current.withTabularNumbers()
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = viewModel::exitSelectionMode) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(
                                    R.string.home_selection_close
                                )
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = viewModel::onSelectAllClicked) {
                            Icon(
                                imageVector = Icons.Filled.SelectAll,
                                contentDescription = stringResource(
                                    R.string.home_selection_select_all
                                )
                            )
                        }
                    }
                )
            } else {
                TopAppBar(
                    title = { Text(stringResource(R.string.app_name)) },
                    actions = {
                        if (uiState.hasPermission) {
                            IconButton(onClick = viewModel::refresh) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.home_refresh)
                                )
                            }
                        }
                        IconButton(onClick = onNavigateToCustomization) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.customization_title)
                            )
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        if (playlistPicker != null) {
            PlaylistVideoPickerScreen(
                picker = playlistPicker,
                state = uiState,
                viewModel = viewModel,
                permissionContent = { PermissionContent(onRequestPermission) },
                modifier = Modifier.fillMaxSize().padding(innerPadding)
                    .consumeWindowInsets(innerPadding).imePadding()
            )
            return@Scaffold
        }
        Box(
            modifier = Modifier.fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .clipToBounds()
        ) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxSize().nestedScroll(barScroll),
                userScrollEnabled = uiState.hasPermission && !uiState.selectionMode &&
                    !detailOpen && !keyboardVisible
            ) { page ->
                val tab = HomeTab.entries[page]
                val pageActive = tab == uiState.activeTab && !pager.isScrollInProgress
                if (!uiState.hasPermission) {
                    PermissionContent(onRequestPermission)
                } else when (tab) {
                    HomeTab.VIDEO, HomeTab.FOLDER -> Box(Modifier.fillMaxSize()) {
                        val folder = activeFolder.takeIf { tab == HomeTab.FOLDER }
                        if (tab == HomeTab.FOLDER) {
                            val gridModifier = if (folder != null) {
                                Modifier.detailExitBackdrop(folderExit, background)
                            } else Modifier
                            PullToRefreshBox(
                                isRefreshing = uiState.isFolderGridRefreshing,
                                onRefresh = { if (folder == null && pageActive) viewModel.refresh() },
                                modifier = gridModifier.fillMaxSize()
                            ) {
                                FolderGridScreen(
                                    folders = uiState.folders,
                                    isLoading = uiState.isFolderGridLoading,
                                    hasError = uiState.folderGridHasError,
                                    layout = uiState.folderGridLayout,
                                    canChangeLayout = !uiState.folderGridLayoutBusy,
                                    onLayoutSelected = viewModel::onFolderGridLayoutSelected,
                                    onFolderClick = {
                                        if (folder == null && pageActive) viewModel.onFolderClicked(it)
                                    },
                                    gridState = folderGridState,
                                    bottomContentPadding = if (folder == null) bottomBarPadding else
                                        HomeBarStyle.contentReserve(
                                            HomeBarStyle.minimumBarsHeight(if (showMini) 2 else 1)
                                        ),
                                    interactive = folder == null && pageActive
                                )
                            }
                        }
                        if (tab == HomeTab.VIDEO || folder != null) {
                            val videoList = if (folder == null) uiState.videoList else uiState.folderVideoList
                            val mayShowScrollToTop = !uiState.selectionMode && videoList.videos.size > 3
                            val listPadding = bottomBarPadding +
                                if (mayShowScrollToTop) HomeBarStyle.fabReserve else 0.dp
                            val detailModifier = if (folder != null) {
                                Modifier.detailExitForeground(
                                    motion = folderExit,
                                    background = background,
                                    enabled = pageActive && !uiState.selectionMode,
                                    onClose = closeFolder
                                )
                            } else Modifier
                            Column(modifier = Modifier.fillMaxSize().then(detailModifier)) {
                                if (tab == HomeTab.VIDEO) {
                                    SearchBarComponent(
                                        query = uiState.searchQuery,
                                        onQueryChange = viewModel::onSearchQueryChanged
                                    )
                                }
                                SortBar(
                                    sortConfig = uiState.sortConfig,
                                    onFieldSelected = viewModel::onSortFieldSelected,
                                    onToggleDirection = viewModel::onToggleSortDirection
                                )
                                PullToRefreshBox(
                                    isRefreshing = videoList.isRefreshing,
                                    onRefresh = { if (pageActive) viewModel.refresh() },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    VideoListScreen(
                                        videos = videoList.videos,
                                        isLoading = videoList.isLoading,
                                        hasError = videoList.hasError,
                                        activeFolder = folder,
                                        playbackPositions = uiState.playbackPositions,
                                        lastPlayedVideoId = uiState.lastPlayedVideoId,
                                        onVideoClick = { if (pageActive) viewModel.onVideoClicked(it) },
                                        onPlayClick = { if (pageActive) viewModel.onPlayMenuClicked(it) },
                                        onLongPress = { if (pageActive) viewModel.onVideoLongPressed(it) },
                                        onCloseFolder = closeFolder,
                                        onAddToPlaylistClick = viewModel::onAddToPlaylistRequested,
                                        onSelectClick = { if (pageActive) viewModel.onSelectVideoRequested(it) },
                                        onRenameClick = viewModel::onRenameVideoRequested,
                                        onInfoClick = viewModel::onFileInfoRequested,
                                        onDeleteClick = viewModel::onDeleteVideoRequested,
                                        selectionMode = tab == uiState.activeTab && uiState.selectionMode,
                                        selectedVideoIds = uiState.selectedVideoIds,
                                        listState = if (folder == null) videoListState else folderVideoListState,
                                        bottomContentPadding = listPadding
                                    )
                                }
                            }
                        }
                    }
                    HomeTab.PLAYLIST -> Box(Modifier.fillMaxSize()) {
                        val listModifier = if (openPlaylist != null) {
                            Modifier.detailExitBackdrop(playlistExit, background)
                        } else Modifier
                        PlaylistScreen(
                            todayContent = { TodayControls(uiState, viewModel::restoreToday, viewModel::openTodayCopy, viewModel::setTodayAutoRemove, interactive = pageActive && openPlaylist == null) },
                            playlists = uiState.playlists,
                            onPlaylistClick = { if (pageActive) viewModel.onPlaylistClicked(it) },
                            onCreatePlaylist = viewModel::createPlaylist,
                            onRenamePlaylist = viewModel::renamePlaylist,
                            onDeletePlaylist = viewModel::deletePlaylist,
                            listState = playlistListState,
                            bottomBarPadding = if (openPlaylist == null) bottomBarPadding else
                                HomeBarStyle.contentReserve(
                                    HomeBarStyle.minimumBarsHeight(if (showMini) 2 else 1)
                                ),
                            interactive = openPlaylist == null,
                            modifier = listModifier
                        )
                        if (openPlaylist != null) {
                            PlaylistDetailScreen(
                                todayContent = { TodayControls(uiState, viewModel::restoreToday, viewModel::openTodayCopy, viewModel::setTodayAutoRemove, interactive = pageActive) },
                                playlist = openPlaylist,
                                entries = uiState.playlistEntries,
                                onBack = closePlaylist,
                                onEdit = viewModel::renamePlaylist,
                                isLoading = uiState.playlistEntriesLoading,
                                hasError = uiState.playlistEntriesError,
                                onRetry = { viewModel.onPlaylistClicked(openPlaylist.id) },
                                onAddVideos = viewModel::openPlaylistPicker,
                                onPlayAll = {
                                    uiState.playlistEntries.firstOrNull()?.let(viewModel::onPlayPlaylist)
                                },
                                onEntryClick = viewModel::onPlayPlaylist,
                                onRemoveEntry = viewModel::removePlaylistEntry,
                                onMoveEntry = viewModel::movePlaylistEntry,
                                onReorderFinished = viewModel::persistPlaylistEntryOrder,
                                listState = playlistDetailState,
                                bottomContentPadding = bottomBarPadding,
                                modifier = Modifier.detailExitForeground(
                                    motion = playlistExit,
                                    background = background,
                                    enabled = pageActive,
                                    onClose = closePlaylist
                                )
                            )
                        }
                    }
                }
            }

            if (uiState.hasPermission && uiState.displayedVideoList != null && !pager.isScrollInProgress &&
                !uiState.selectionMode && !keyboardVisible && showScrollTopButton
            ) {
                SmallFloatingActionButton(
                    onClick = { coroutineScope.launch { activeListState.animateScrollToItem(0) } },
                    shape = HomeBarStyle.shape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.align(Alignment.BottomEnd)
                        .padding(end = HomeBarStyle.margin, bottom = bottomBarPadding + HomeBarStyle.margin)
                        .graphicsLayer {
                            translationY = bottomBarPadding.toPx() * barSlide.value
                            if (folderDetailOpen) {
                                translationX = folderExit.progress * folderExit.pageWidth
                                alpha = 1f - folderExit.progress
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.home_scroll_top)
                    )
                }
            }

            val barModifier = Modifier.padding(
                horizontal = HomeBarStyle.margin, vertical = HomeBarStyle.margin
            ).onSizeChanged { if (it.height > 0) measuredBarsHeight = it.height }
            if (uiState.selectionMode) {
                if (!keyboardVisible) {
                    SelectionActionBar(
                        selectedCount = uiState.selectedVideoIds.size,
                        onPlay = viewModel::playSelection,
                        onAddToPlaylist = viewModel::onAddSelectionToPlaylistRequested,
                        onRename = viewModel::onRenameSelectionRequested,
                        onInfo = viewModel::onSelectionInfoRequested,
                        onDelete = viewModel::onDeleteSelectionRequested,
                        modifier = Modifier.align(Alignment.BottomCenter).then(barModifier)
                    )
                }
            } else if (!keyboardVisible && (showNav || showMini)) {
                val miniContent: (@Composable () -> Unit)? = if (miniPath != null) {
                    {
                        MiniPlayerBar(
                            title = uiState.lastPlayedTitle.orEmpty(),
                            thumbnailPath = miniPath,
                            onPlayClick = viewModel::onMiniPlayerClicked,
                            onDismiss = viewModel::onMiniBarDismissed
                        )
                    }
                } else null
                val navContent: (@Composable () -> Unit)? = if (showNav) {
                    {
                        BottomNavBar(
                            activeTab = HomeTab.entries[pager.currentPage],
                            onTabSelected = { tab ->
                                coroutineScope.launch { pager.animateScrollToPage(tab.ordinal) }
                            }
                        )
                    }
                } else null
                HomeBars(
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .graphicsLayer { translationY = size.height * barSlide.value }
                        .semantics { if (barsHiddenByScroll) hideFromAccessibility() }
                        .then(barModifier),
                    miniPlayer = miniContent,
                    navbar = navContent
                )
            }
        }

        // Dialog pemilih playlist untuk video yang menunggu ditambahkan.
        uiState.pendingPlaylistVideo?.let { pendingVideo ->
            PlaylistPickerDialog(
                videoTitle = pendingVideo.name,
                playlists = uiState.playlists,
                onPick = viewModel::addPendingVideoToPlaylist,
                onCreateAndPick = viewModel::createPlaylistAndAddPending,
                onDismiss = viewModel::onAddToPlaylistDismissed
            )
        }

        // Dialog pemilih playlist untuk seluruh pilihan (mode seleksi).
        if (uiState.playlistPickerForSelection) {
            PlaylistPickerDialog(
                videoTitle = stringResource(
                    R.string.playlist_video_count, uiState.selectedVideoIds.size
                ),
                videoTitleIsCount = true,
                playlists = uiState.playlists,
                onPick = viewModel::addSelectionToPlaylist,
                onCreateAndPick = viewModel::createPlaylistAndAddSelection,
                onDismiss = viewModel::onSelectionPlaylistPickerDismissed
            )
        }

        // Ringkasan info untuk pilihan banyak file.
        if (uiState.showSelectionInfo) {
            SelectionInfoDialog(
                videos = uiState.displayedVideos.filter { it.id in uiState.selectedVideoIds },
                onDismiss = viewModel::onSelectionInfoDismissed
            )
        }

        // Konfirmasi hapus untuk seluruh pilihan.
        if (uiState.showDeleteSelectionConfirm) {
            DeleteSelectionDialog(
                count = uiState.selectedVideoIds.size,
                onConfirm = viewModel::confirmDeleteSelection,
                onDismiss = viewModel::onDeleteSelectionDismissed
            )
        }

        // Dialog aksi file dari menu titik-tiga video.
        when (val action = uiState.pendingFileAction) {
            is PendingFileAction.Rename -> RenameVideoDialog(
                video = action.video,
                onConfirm = viewModel::confirmRenameVideo,
                onDismiss = viewModel::onFileActionDismissed
            )
            is PendingFileAction.Info -> FileInfoDialog(
                video = action.video,
                onDismiss = viewModel::onFileActionDismissed
            )
            is PendingFileAction.Delete -> DeleteVideoDialog(
                video = action.video,
                onConfirm = viewModel::confirmDeleteVideo,
                onDismiss = viewModel::onFileActionDismissed
            )
            null -> Unit
        }
    }
    }
}

@Composable
private fun PermissionContent(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Outlined.VideoLibrary,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )
        Text(
            text = stringResource(R.string.home_permission_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            text = stringResource(R.string.home_permission_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
        Button(
            onClick = onRequestPermission,
            modifier = Modifier.padding(top = 24.dp)
        ) {
            Text(stringResource(R.string.home_permission_button))
        }
    }
}
