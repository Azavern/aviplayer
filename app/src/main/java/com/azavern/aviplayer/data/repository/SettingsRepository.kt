package com.azavern.aviplayer.data.repository

import com.azavern.aviplayer.data.model.AudioChannel
import com.azavern.aviplayer.data.model.AudioConfig
import com.azavern.aviplayer.data.model.ControlLayoutConfig
import com.azavern.aviplayer.data.model.FolderFilterMode
import com.azavern.aviplayer.data.model.FolderGridLayout
import com.azavern.aviplayer.data.model.FolderVisibilityConfig
import com.azavern.aviplayer.data.model.SortConfig
import com.azavern.aviplayer.data.model.SortField
import com.azavern.aviplayer.data.model.PlayerUiConfig
import com.azavern.aviplayer.data.model.SeekConfig
import com.azavern.aviplayer.data.model.SubtitleOutline
import com.azavern.aviplayer.data.model.ThemeConfig
import com.azavern.aviplayer.data.model.TitleConfig
import com.azavern.aviplayer.data.source.PreferenceDataSource
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import javax.inject.Inject

/**
 * Single source of truth untuk konfigurasi dan pengaturan UI
 * (Blueprint Bagian 7). Semua akses ke PreferenceDataSource oleh
 * UI/ViewModel harus melalui repository ini.
 *
 * Milestone 4: versi awal — hanya metode tema. Metode judul,
 * layout kontrol, visibilitas folder, dan langkah seek ditambahkan
 * pada milestone Kustomisasi.
 */
class SettingsRepository @Inject constructor(
    private val preferenceDataSource: PreferenceDataSource
) {

    fun getTodayAutoRemove(): Flow<Boolean> = preferenceDataSource.getTodayAutoRemove().retryWhen { error, _ ->
        if (error is java.io.IOException) { kotlinx.coroutines.delay(1_000); true } else false
    }
    suspend fun setTodayAutoRemove(enabled: Boolean) = preferenceDataSource.setTodayAutoRemove(enabled)

    fun getAudioConfig(): Flow<AudioConfig> = preferenceDataSource.getAudioConfig()

    suspend fun setAudioEnabled(channel: AudioChannel, enabled: Boolean) =
        preferenceDataSource.setAudioEnabled(channel, enabled)

    suspend fun setAudioPercent(channel: AudioChannel, percent: Int) =
        preferenceDataSource.setAudioPercent(channel, percent)

    suspend fun setShowDetailHeading(show: Boolean) = preferenceDataSource.setShowDetailHeading(show)
    fun getGeneralSettings() = preferenceDataSource.getGeneralSettings()
    suspend fun setIgnorePhoneInterruption(ignore: Boolean) = preferenceDataSource.setIgnorePhoneInterruption(ignore)
    fun getPlayerMenuRightCollapsed() = preferenceDataSource.getPlayerMenuRightCollapsed()
    suspend fun setPlayerMenuRightCollapsed(collapsed: Boolean) = preferenceDataSource.setPlayerMenuRightCollapsed(collapsed)

    fun getAutoBackgroundAudio(): Flow<Boolean> = preferenceDataSource.getAutoBackgroundAudio()

    suspend fun setAutoBackgroundAudio(enabled: Boolean) = preferenceDataSource.setAutoBackgroundAudio(enabled)

    fun getAutoPip(): Flow<Boolean> = preferenceDataSource.getAutoPip()

    suspend fun setAutoPip(enabled: Boolean) = preferenceDataSource.setAutoPip(enabled)

    fun getSubtitleOutline(): Flow<SubtitleOutline> = preferenceDataSource.getSubtitleOutline()

    suspend fun setSubtitleOutline(outline: SubtitleOutline) = preferenceDataSource.setSubtitleOutline(outline)

    fun getThemeConfig(): Flow<ThemeConfig> = preferenceDataSource.getThemeConfig()

    suspend fun updateThemeConfig(config: ThemeConfig) =
        preferenceDataSource.updateThemeConfig(config)

    // ---- Judul & layout kontrol (Milestone 7) ----

    private val layoutJson = Json { ignoreUnknownKeys = true }

    fun getTitleConfig(): Flow<TitleConfig> = preferenceDataSource.getTitleConfig()

    suspend fun updateTitleConfig(config: TitleConfig) = preferenceDataSource.updateTitleConfig(config)

    /**
     * Layout kontrol player dari JSON; JSON rusak/kosong → Default.
     * [ControlLayoutConfig.sanitized] memperbaiki slot lama dan menjaga
     * penempatan sah di area yang bisa ditukar.
     */
    fun getControlLayoutConfig(): Flow<ControlLayoutConfig> =
        preferenceDataSource.getControlLayoutJson().map(::decodeControlLayout)

    private fun decodeControlLayout(json: String?): ControlLayoutConfig {
        if (json.isNullOrBlank()) return ControlLayoutConfig.Default
        return runCatching {
            layoutJson.decodeFromString<ControlLayoutConfig>(json)
        }.getOrDefault(ControlLayoutConfig.Default).sanitized()
    }

    suspend fun updateControlLayoutConfig(update: (ControlLayoutConfig) -> ControlLayoutConfig) {
        preferenceDataSource.updateControlLayoutJson { json ->
            val config = update(decodeControlLayout(json))
            layoutJson.encodeToString(ControlLayoutConfig.serializer(), config)
        }
    }

    suspend fun resetControlLayoutToDefault() {
        updateControlLayoutConfig { ControlLayoutConfig.Default }
    }

    // ---- Visibilitas folder (Milestone 9) ----

    /** Mode filter + daftar whitelist folder dari DataStore. */
    fun getFolderVisibilityConfig(): Flow<FolderVisibilityConfig> = combine(
        preferenceDataSource.getFolderFilterMode(),
        preferenceDataSource.getWhitelistedPathsJson()
    ) { modeName, pathsJson ->
        FolderVisibilityConfig(
            mode = runCatching { FolderFilterMode.valueOf(modeName) }
                .getOrDefault(FolderFilterMode.ALL),
            whitelistedPaths = if (pathsJson.isNullOrBlank()) {
                emptySet()
            } else {
                runCatching {
                    layoutJson.decodeFromString<List<String>>(pathsJson).toSet()
                }.getOrDefault(emptySet())
            }
        )
    }

    suspend fun updateFolderVisibilityConfig(config: FolderVisibilityConfig) {
        preferenceDataSource.setFolderFilterMode(config.mode.name)
        preferenceDataSource.setWhitelistedPathsJson(
            layoutJson.encodeToString(
                ListSerializer(String.serializer()), config.whitelistedPaths.toList()
            )
        )
    }

    suspend fun getFolderGridLayout(): FolderGridLayout =
        FolderGridLayout.fromColumns(preferenceDataSource.getFolderGridColumns())

    suspend fun updateFolderGridLayout(layout: FolderGridLayout) {
        preferenceDataSource.setFolderGridColumns(layout.takeUnless { it == FolderGridLayout.Default }?.columns)
    }

    // ---- Urutan daftar video (sorting global) ----

    /** Bidang urutan + arah dari DataStore; nama rusak → TIME. */
    fun getSortConfig(): Flow<SortConfig> = combine(
        preferenceDataSource.getSortField(),
        preferenceDataSource.getSortAscending()
    ) { fieldName, ascending ->
        SortConfig(
            field = runCatching { SortField.valueOf(fieldName) }
                .getOrDefault(SortField.TIME),
            ascending = ascending
        )
    }

    suspend fun updateSortConfig(config: SortConfig) {
        preferenceDataSource.setSortField(config.field.name)
        preferenceDataSource.setSortAscending(config.ascending)
    }

    // ---- Durasi lewati double-tap (maju/mundur terpisah) ----

    /** Durasi lewati dari DataStore, termasuk nilai kustom lama yang masih sah. */
    fun getSeekConfig(): Flow<SeekConfig> = combine(
        preferenceDataSource.getSeekForwardSeconds(),
        preferenceDataSource.getSeekBackwardSeconds()
    ) { forward, backward ->
        SeekConfig(
            forwardSeconds = SeekConfig.sanitize(forward),
            backwardSeconds = SeekConfig.sanitize(backward)
        )
    }

    suspend fun updateSeekForwardSeconds(seconds: Int) {
        if (seconds in SeekConfig.MIN_SECONDS..SeekConfig.MAX_SECONDS) {
            preferenceDataSource.setSeekForwardSeconds(seconds)
        }
    }

    suspend fun updateSeekBackwardSeconds(seconds: Int) {
        if (seconds in SeekConfig.MIN_SECONDS..SeekConfig.MAX_SECONDS) {
            preferenceDataSource.setSeekBackwardSeconds(seconds)
        }
    }

    /** Semua konfigurasi tampilan player dalam satu Flow. */
    fun getPlayerUiConfig(): Flow<PlayerUiConfig> = combine(
        getTitleConfig(),
        getControlLayoutConfig(),
        getThemeConfig(),
        getSeekConfig()
    ) { titleConfig, controlLayoutConfig, themeConfig, seekConfig ->
        PlayerUiConfig(
            titleConfig = titleConfig,
            controlLayoutConfig = controlLayoutConfig,
            themeConfig = themeConfig,
            seekConfig = seekConfig
        )
    }
}
