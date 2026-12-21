package com.azavern.aviplayer.ui.customization

import android.database.SQLException
import com.azavern.aviplayer.data.model.AudioTrackScope
import com.azavern.aviplayer.data.repository.AudioTrackRepository
import kotlinx.coroutines.flow.catch
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.azavern.aviplayer.audio.AppAudioManager
import com.azavern.aviplayer.data.model.AudioChannel
import com.azavern.aviplayer.data.model.ControlLayoutConfig
import com.azavern.aviplayer.data.model.ControlSlot
import com.azavern.aviplayer.data.model.FolderVisibilityConfig
import com.azavern.aviplayer.data.model.ThemeConfig
import com.azavern.aviplayer.data.model.TitleConfig
import com.azavern.aviplayer.data.repository.FolderRepository
import com.azavern.aviplayer.data.repository.PlaybackRepository
import com.azavern.aviplayer.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

/**
 * ViewModel Kustomisasi (Blueprint Bagian 7 & Milestone 7).
 * Memuat semua konfigurasi dari SettingsRepository; setiap perubahan
 * editor langsung disimpan, dan player (yang mengumpulkan Flow yang
 * sama) menerapkannya seketika.
 */
@HiltViewModel
class CustomizationViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val folderRepository: FolderRepository,
    private val playbackRepository: PlaybackRepository,
    private val audio: AppAudioManager,
    private val audioTracksRepository: AudioTrackRepository,
    private val backgroundSources: com.azavern.aviplayer.data.repository.BackgroundAudioRepository
) : ViewModel() {

    /**
     * Alamat satu posisi slot di ControlLayoutConfig. Area kiri atas
     * TIDAK punya posisi di sini: area itu terkunci (tombol kembali
     * + judul tetap) dan tidak bisa ditukar dari editor.
     */
    sealed class SlotPosition {
        data class TopRight(val index: Int) : SlotPosition()
        data class Center(val index: Int) : SlotPosition()
        data class BottomLeft(val index: Int) : SlotPosition()
        data class BottomRight(val index: Int) : SlotPosition()
    }

    private val _uiState = MutableStateFlow(CustomizationUiState())
    val uiState: StateFlow<CustomizationUiState> = _uiState.asStateFlow()
    private val titleEdits = Channel<TitleConfig>(Channel.CONFLATED)
    private var pendingTitle: TitleConfig? = null
    private var writtenTitle: TitleConfig? = null
    private var storedTitle = TitleConfig.Default
    private val themeEdits = Channel<ThemeConfig>(Channel.CONFLATED)
    private var pendingTheme: ThemeConfig? = null
    private var writtenTheme: ThemeConfig? = null
    private var storedTheme = ThemeConfig.Default

    private var generalSettingsJob: kotlinx.coroutines.Job? = null

    init {
        loadGeneralSettings()
        viewModelScope.launch {
            audioTracksRepository.settings.catch { audioTrackSettingsFailure(it) }.collect { settings ->
                _uiState.update { it.copy(audioTrackSettings = settings) }
            }
        }
        viewModelScope.launch {
            audioTracksRepository.folders.catch { audioTrackSettingsFailure(it) }.collect { folders ->
                _uiState.update { it.copy(storedFolderAudio = folders) }
            }
        }
        viewModelScope.launch {
            audio.state.collect { status -> _uiState.update { it.copy(audio = status) } }
        }
        viewModelScope.launch {
            val path = playbackRepository.getLastPlayed()?.videoPath
            _uiState.update { it.copy(titlePreviewName = titlePreviewName(path)) }
        }
        viewModelScope.launch {
            for (config in titleEdits) {
                try {
                    settingsRepository.updateTitleConfig(config)
                    if (pendingTitle == config) {
                        writtenTitle = config
                        if (storedTitle == config) pendingTitle = null
                    }
                    _uiState.update { it.copy(titleSaveFailed = false) }
                } catch (_: IOException) {
                    _uiState.update { it.copy(titleSaveFailed = true) }
                }
            }
        }
        viewModelScope.launch {
            for (config in themeEdits) {
                try {
                    settingsRepository.updateThemeConfig(config)
                    if (pendingTheme == config) {
                        writtenTheme = config
                        if (storedTheme == config) pendingTheme = null
                    }
                    _uiState.update { it.copy(themeSaveFailed = false) }
                } catch (_: IOException) {
                    _uiState.update { it.copy(themeSaveFailed = true) }
                }
            }
        }
        viewModelScope.launch {
            settingsRepository.getPlayerUiConfig().collect { config ->
                storedTitle = config.titleConfig
                if (pendingTitle == storedTitle && writtenTitle == storedTitle) pendingTitle = null
                storedTheme = config.themeConfig
                if (pendingTheme == storedTheme && writtenTheme == storedTheme) pendingTheme = null
                _uiState.update {
                    it.copy(
                        titleConfig = pendingTitle ?: storedTitle,
                        controlLayoutConfig = config.controlLayoutConfig,
                        seekConfig = config.seekConfig,
                        themeConfig = pendingTheme ?: storedTheme,
                        isLoading = false
                    )
                }
            }
        }
        // Whitelist folder (Milestone 9): config + semua folder.
        viewModelScope.launch {
            settingsRepository.getFolderVisibilityConfig().collect { config ->
                _uiState.update { it.copy(folderVisibilityConfig = config) }
            }
        }
        viewModelScope.launch {
            folderRepository.getAllFolders().collect { folders ->
                _uiState.update { it.copy(allFolders = folders) }
            }
        }
    }

    fun loadGeneralSettings() {
        generalSettingsJob?.cancel()
        generalSettingsJob = viewModelScope.launch {
            _uiState.update { it.copy(generalSettingsFailed = false) }
            settingsRepository.getGeneralSettings().catch { error ->
                if (error !is IOException) throw error
                _uiState.update { it.copy(generalSettingsFailed = true) }
            }.collect { settings -> _uiState.update { it.copy(generalSettings = settings) } }
        }
    }

    fun setShowDetailHeading(show: Boolean) {
        viewModelScope.launch {
            try {
                settingsRepository.setShowDetailHeading(show)
                _uiState.update { it.copy(generalSettingsFailed = false) }
            } catch (_: IOException) { _uiState.update { it.copy(generalSettingsFailed = true) } }
        }
    }

    fun setIgnorePhoneInterruption(ignore: Boolean) {
        viewModelScope.launch {
            try {
                settingsRepository.setIgnorePhoneInterruption(ignore)
                _uiState.update { it.copy(generalSettingsFailed = false) }
            } catch (_: IOException) { _uiState.update { it.copy(generalSettingsFailed = true) } }
        }
    }

    fun onTabSelected(tab: CustomizationTab) {
        _uiState.update { it.copy(activeTab = tab, selectedSlotA = null) }
    }

    fun setAudioTrackLayer(scope: AudioTrackScope, enabled: Boolean) = saveTrackSettings {
        audioTracksRepository.updateSettings {
            when (scope) {
                AudioTrackScope.FILE -> it.copy(useVideo = enabled)
                AudioTrackScope.FOLDER -> it.copy(useFolder = enabled)
                AudioTrackScope.GLOBAL -> it.copy(useGlobal = enabled)
            }
        }
    }

    fun setDefaultAudioTrackScope(scope: AudioTrackScope) = saveTrackSettings {
        audioTracksRepository.updateSettings { it.copy(defaultScope = scope) }
    }

    fun setGlobalAudioTrackLanguage(language: String?) = saveTrackSettings {
        audioTracksRepository.updateSettings { it.copy(globalLanguage = language) }
    }

    fun clearFolderAudioTrack(key: String) = saveTrackSettings { audioTracksRepository.deleteFolder(key) }

    fun resetVideoAudioTracks() = saveTrackSettings { audioTracksRepository.resetVideos() }

    private fun saveTrackSettings(save: suspend () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(audioTrackSettingsFailed = false) }
            try {
                save()
            } catch (error: IOException) {
                audioTrackSettingsFailure(error)
            } catch (error: SQLException) {
                audioTrackSettingsFailure(error)
            }
        }
    }

    private fun audioTrackSettingsFailure(error: Throwable) {
        if (error !is IOException && error !is SQLException) throw error
        _uiState.update { it.copy(audioTrackSettingsFailed = true) }
    }

    private var backgroundSelectionJob: kotlinx.coroutines.Job? = null

    fun selectBackgroundSource(kind: com.azavern.aviplayer.data.model.BackgroundSourceKind, uri: android.net.Uri? = null) {
        if (_uiState.value.backgroundSourceBusy) return
        backgroundSelectionJob = viewModelScope.launch {
            _uiState.update { it.copy(backgroundSourceBusy = true, backgroundSourceFailure = null) }
            try {
                val failure = backgroundSources.select(kind, uri)
                _uiState.update { it.copy(backgroundSourceFailure = failure) }
                if (failure == null) audio.onBackgroundSourceSelected()
            } finally { _uiState.update { it.copy(backgroundSourceBusy = false) } }
        }
    }

    fun cancelBackgroundSelection() { backgroundSelectionJob?.cancel() }

    fun onBackgroundPickerUnavailable() {
        _uiState.update { it.copy(backgroundSourceFailure = com.azavern.aviplayer.data.model.BackgroundFailure.UNAVAILABLE) }
    }

    fun onAudioEnabled(channel: AudioChannel, enabled: Boolean) {
        saveAudio { settingsRepository.setAudioEnabled(channel, enabled) }
    }

    fun onAudioVolumeChanged(channel: AudioChannel, percent: Int) {
        saveAudio { settingsRepository.setAudioPercent(channel, percent) }
    }

    fun onPreviewSplash() = audio.previewSplash()

    fun onRetryAudio() {
        _uiState.update { it.copy(backgroundSourceFailure = null) }
        audio.retryPlayback()
    }

    private fun saveAudio(write: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                write()
                _uiState.update { it.copy(audioSaveFailed = false) }
            } catch (_: IOException) {
                _uiState.update { it.copy(audioSaveFailed = true) }
            }
        }
    }

    fun onTitleConfigChanged(update: (TitleConfig) -> TitleConfig) {
        val current = _uiState.value.titleConfig
        val changed = update(current).normalized()
        if (changed == current) return
        pendingTitle = changed
        writtenTitle = null
        _uiState.update { it.copy(titleConfig = changed) }
        titleEdits.trySend(changed)
    }

    fun onRetryTitleSave() {
        pendingTitle?.let { titleEdits.trySend(it) }
    }

    fun onThemeConfigChanged(update: (ThemeConfig) -> ThemeConfig) {
        val current = _uiState.value.themeConfig
        val changed = update(current)
        if (changed == current) return
        pendingTheme = changed
        writtenTheme = null
        _uiState.update { it.copy(themeConfig = changed) }
        themeEdits.trySend(changed)
    }

    fun onRetryThemeSave() {
        pendingTheme?.let { themeEdits.trySend(it) }
    }

    /** Perubahan whitelist folder dari editor Folder (Milestone 9). */
    fun onFolderVisibilityChanged(config: FolderVisibilityConfig) {
        viewModelScope.launch { settingsRepository.updateFolderVisibilityConfig(config) }
    }

    /** Perubahan durasi lewati double-tap dari tab Tombol. */
    fun onSeekForwardChanged(seconds: Int) {
        viewModelScope.launch { settingsRepository.updateSeekForwardSeconds(seconds) }
    }

    fun onSeekBackwardChanged(seconds: Int) {
        viewModelScope.launch { settingsRepository.updateSeekBackwardSeconds(seconds) }
    }

    fun onResetControlLayout() {
        _uiState.update { it.copy(selectedSlotA = null) }
        viewModelScope.launch { settingsRepository.resetControlLayoutToDefault() }
    }

    /**
     * Mekanisme tap-swap editor: ketukan pertama memilih slot,
     * ketukan pada slot lain menukar keduanya, ketukan pada slot
     * yang sama membatalkan pilihan.
     */
    fun onSlotTapped(position: SlotPosition) {
        val selected = _uiState.value.selectedSlotA
        when {
            selected == null ->
                _uiState.update { it.copy(selectedSlotA = position) }
            selected == position ->
                _uiState.update { it.copy(selectedSlotA = null) }
            else -> {
                swapControlSlots(selected, position)
                _uiState.update { it.copy(selectedSlotA = null) }
            }
        }
    }

    /** Baca dan tukar dalam satu edit agar pertukaran beruntun memakai layout terbaru. */
    fun swapControlSlots(posA: SlotPosition, posB: SlotPosition) {
        viewModelScope.launch {
            settingsRepository.updateControlLayoutConfig { config ->
                val slotA = slotAt(config, posA)
                val slotB = slotAt(config, posB)
                if (slotA == slotB) config else setSlot(setSlot(config, posA, slotB), posB, slotA)
            }
        }
    }

    companion object {
        internal fun titlePreviewName(path: String?): String? {
            if (path == null || "://" in path) return null
            val filename = path.substringAfterLast('/').substringAfterLast('\\')
            return filename.substringBeforeLast('.')
                .filterNot(Char::isISOControl).trim().takeIf(String::isNotBlank)
        }

        /** Isi slot di posisi; indeks di luar daftar dianggap EMPTY. */
        fun slotAt(config: ControlLayoutConfig, position: SlotPosition): ControlSlot =
            when (position) {
                is SlotPosition.TopRight ->
                    config.topRightSlots.getOrElse(position.index) { ControlSlot.EMPTY }
                is SlotPosition.Center ->
                    config.centerSlots.getOrElse(position.index) { ControlSlot.EMPTY }
                is SlotPosition.BottomLeft ->
                    config.bottomLeftSlots.getOrElse(position.index) { ControlSlot.EMPTY }
                is SlotPosition.BottomRight ->
                    config.bottomRightSlots.getOrElse(position.index) { ControlSlot.EMPTY }
            }

        /** Tulis slot ke posisi; indeks tepat di ujung daftar = sisipkan. */
        fun setSlot(
            config: ControlLayoutConfig,
            position: SlotPosition,
            slot: ControlSlot
        ): ControlLayoutConfig = when (position) {
            is SlotPosition.TopRight ->
                config.copy(topRightSlots = config.topRightSlots.setAt(position.index, slot))
            is SlotPosition.Center ->
                config.copy(centerSlots = config.centerSlots.setAt(position.index, slot))
            is SlotPosition.BottomLeft ->
                config.copy(bottomLeftSlots = config.bottomLeftSlots.setAt(position.index, slot))
            is SlotPosition.BottomRight ->
                config.copy(bottomRightSlots = config.bottomRightSlots.setAt(position.index, slot))
        }

        private fun List<ControlSlot>.setAt(index: Int, slot: ControlSlot): List<ControlSlot> =
            when {
                index < size -> toMutableList().also { it[index] = slot }
                index == size -> this + slot
                else -> this
            }
    }
}
