package com.azavern.aviplayer.ui.customization.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.azavern.aviplayer.R
import com.azavern.aviplayer.ui.customization.CustomizationTab
import com.azavern.aviplayer.ui.customization.CustomizationViewModel

/**
 * Navigasi tab Kustomisasi dengan ruang untuk label pada font sistem besar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationScreen(
    viewModel: CustomizationViewModel,
    onBackClick: () -> Unit,
    onChooseBackgroundFile: () -> Unit,
    onChooseBackgroundFolder: () -> Unit,
    phonePermissionGranted: Boolean,
    phonePermissionDenied: Boolean,
    onIgnorePhoneChanged: (Boolean) -> Unit,
    onRequestPhonePermission: () -> Unit,
    onOpenPhonePermissionSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.customization_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.player_action_back)
                        )
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val colors = MaterialTheme.colorScheme
            val activeIndex = uiState.activeTab.ordinal
            SecondaryScrollableTabRow(
                selectedTabIndex = activeIndex,
                containerColor = colors.surface,
                edgePadding = 12.dp,
                indicator = {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(activeIndex, matchContentSize = false),
                        color = colors.onSurface
                    )
                }
            ) {
                CustomizationTab.entries.forEach { tab ->
                    val selected = tab == uiState.activeTab
                    val label = when (tab) {
                        CustomizationTab.GENERAL -> R.string.customization_tab_general
                        CustomizationTab.TITLE -> R.string.customization_tab_title
                        CustomizationTab.CONTROLS -> R.string.customization_tab_controls
                        CustomizationTab.THEME -> R.string.customization_tab_theme
                        CustomizationTab.WHITELIST -> R.string.customization_tab_whitelist
                        CustomizationTab.AUDIO -> R.string.customization_tab_audio
                        CustomizationTab.AUDIO_TRACKS -> R.string.player_audio_tracks
                    }
                    Tab(
                        selected = selected,
                        onClick = { viewModel.onTabSelected(tab) },
                        selectedContentColor = colors.onSurface,
                        unselectedContentColor = colors.onSurfaceVariant,
                        text = {
                            Text(
                                text = stringResource(label),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    )
                }
            }
            if (uiState.isLoading) {
                CircularProgressIndicator()
            } else {
                when (uiState.activeTab) {
                    CustomizationTab.GENERAL -> GeneralSettingsPage(
                        settings = uiState.generalSettings,
                        failed = uiState.generalSettingsFailed,
                        onIgnorePhoneChanged = onIgnorePhoneChanged,
                        onShowDetailHeadingChanged = viewModel::setShowDetailHeading,
                        phonePermissionGranted = phonePermissionGranted,
                        phonePermissionDenied = phonePermissionDenied,
                        onRequestPermission = onRequestPhonePermission,
                        onOpenPermissionSettings = onOpenPhonePermissionSettings,
                        onRetry = viewModel::loadGeneralSettings
                    )
                    CustomizationTab.TITLE -> TitleStyleEditor(
                        titleConfig = uiState.titleConfig,
                        videoName = uiState.titlePreviewName,
                        topRightSlots = uiState.controlLayoutConfig.topRightSlots,
                        onTitleConfigChanged = viewModel::onTitleConfigChanged,
                        saveFailed = uiState.titleSaveFailed,
                        onRetrySave = viewModel::onRetryTitleSave
                    )
                    CustomizationTab.CONTROLS -> ControlSwapEditor(
                        layout = uiState.controlLayoutConfig,
                        selectedSlotA = uiState.selectedSlotA,
                        onSlotTapped = viewModel::onSlotTapped,
                        onResetLayout = viewModel::onResetControlLayout,
                        seekConfig = uiState.seekConfig,
                        onSeekForwardChanged = viewModel::onSeekForwardChanged,
                        onSeekBackwardChanged = viewModel::onSeekBackwardChanged
                    )
                    CustomizationTab.THEME -> ThemeEditor(
                        themeConfig = uiState.themeConfig,
                        onThemeConfigChanged = viewModel::onThemeConfigChanged,
                        saveFailed = uiState.themeSaveFailed,
                        onRetrySave = viewModel::onRetryThemeSave
                    )
                    CustomizationTab.WHITELIST -> WhitelistEditor(
                        config = uiState.folderVisibilityConfig,
                        allFolders = uiState.allFolders,
                        onConfigChanged = viewModel::onFolderVisibilityChanged
                    )
                    CustomizationTab.AUDIO_TRACKS -> AudioTrackSettingsPage(
                        settings = uiState.audioTrackSettings,
                        folders = uiState.storedFolderAudio,
                        failed = uiState.audioTrackSettingsFailed,
                        onLayer = viewModel::setAudioTrackLayer,
                        onDefaultScope = viewModel::setDefaultAudioTrackScope,
                        onGlobalLanguage = viewModel::setGlobalAudioTrackLanguage,
                        onClearFolder = viewModel::clearFolderAudioTrack,
                        onResetVideos = viewModel::resetVideoAudioTracks
                    )
                    CustomizationTab.AUDIO -> AudioEditor(
                        audio = uiState.audio,
                        saveFailed = uiState.audioSaveFailed,
                        onEnabledChange = viewModel::onAudioEnabled,
                        onVolumeChange = viewModel::onAudioVolumeChanged,
                        sourceBusy = uiState.backgroundSourceBusy,
                        sourceFailure = uiState.backgroundSourceFailure,
                        onChooseFile = onChooseBackgroundFile,
                        onChooseFolder = onChooseBackgroundFolder,
                        onDefaultSource = { viewModel.selectBackgroundSource(com.azavern.aviplayer.data.model.BackgroundSourceKind.DEFAULT) },
                        onCancelSource = viewModel::cancelBackgroundSelection,
                        onPreview = viewModel::onPreviewSplash,
                        onRetry = viewModel::onRetryAudio
                    )
                }
            }
        }
    }
}
