package com.azavern.aviplayer.ui.customization

import com.azavern.aviplayer.audio.AppAudioState
import com.azavern.aviplayer.data.model.AudioTrackSettings
import com.azavern.aviplayer.data.model.StoredFolderAudio
import com.azavern.aviplayer.data.model.ControlLayoutConfig
import com.azavern.aviplayer.data.model.FolderItem
import com.azavern.aviplayer.data.model.FolderVisibilityConfig
import com.azavern.aviplayer.data.model.SeekConfig
import com.azavern.aviplayer.data.model.ThemeConfig
import com.azavern.aviplayer.data.model.TitleConfig

/** Tab yang tersedia di layar Kustomisasi (Milestone 7 + 8 + 9). */
enum class CustomizationTab { TITLE, CONTROLS, THEME, WHITELIST, AUDIO, AUDIO_TRACKS, GENERAL }

/** State layar Kustomisasi (Blueprint Bagian 7). */
data class CustomizationUiState(
    val generalSettings: com.azavern.aviplayer.data.model.GeneralSettings? = null,
    val generalSettingsFailed: Boolean = false,
    val titleConfig: TitleConfig = TitleConfig.Default,
    val titlePreviewName: String? = null,
    val titleSaveFailed: Boolean = false,
    val controlLayoutConfig: ControlLayoutConfig = ControlLayoutConfig.Default,
    /** Durasi lewati double-tap (maju/mundur terpisah), diedit di tab Tombol. */
    val seekConfig: SeekConfig = SeekConfig.Default,
    val themeConfig: ThemeConfig = ThemeConfig.Default,
    val themeSaveFailed: Boolean = false,
    /** Konfigurasi whitelist folder (Milestone 9). */
    val folderVisibilityConfig: FolderVisibilityConfig = FolderVisibilityConfig.Default,
    /** Semua folder hasil scan, tanpa filter — untuk editor whitelist. */
    val allFolders: List<FolderItem> = emptyList(),
    val activeTab: CustomizationTab = CustomizationTab.TITLE,
    /** Slot pertama yang dipilih untuk ditukar; null = belum memilih. */
    val selectedSlotA: CustomizationViewModel.SlotPosition? = null,
    val audio: AppAudioState = AppAudioState(),
    val audioSaveFailed: Boolean = false,
    val backgroundSourceBusy: Boolean = false,
    val backgroundSourceFailure: com.azavern.aviplayer.data.model.BackgroundFailure? = null,
    val audioTrackSettings: AudioTrackSettings? = null,
    val storedFolderAudio: List<StoredFolderAudio> = emptyList(),
    val audioTrackSettingsFailed: Boolean = false,
    val isLoading: Boolean = true
)
