package com.azavern.aviplayer.data.source

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.azavern.aviplayer.data.model.AudioChannel
import com.azavern.aviplayer.data.model.AudioConfig
import com.azavern.aviplayer.data.model.AudioLevel
import com.azavern.aviplayer.data.model.ThemeConfig
import com.azavern.aviplayer.data.model.ThemeMode
import com.azavern.aviplayer.data.model.ThemePalette
import com.azavern.aviplayer.utils.Constants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Wrapper tunggal untuk DataStore<Preferences> (Blueprint Bagian 7).
 * Semua akses baca/tulis DataStore hanya melalui file ini, dan setiap
 * key didefinisikan sebagai private val dari Constants.
 *
 * Milestone 2: setup DataStore + definisi key.
 * Milestone 4: pasangan getter/setter tema (mode, aksen, aksen sistem).
 * Key sisanya ditambahkan pada milestone Kustomisasi.
 */
class PreferenceDataSource @Inject constructor(
    /** Hanya untuk lapisan repository di paket data; UI/ViewModel tidak menyentuh ini. */
    val dataStore: DataStore<Preferences>
) {

    // ---- Tema (Milestone 4) ----

    fun getThemeConfig(): Flow<ThemeConfig> = dataStore.data.map { prefs ->
        val accent = prefs[KEY_CUSTOM_ACCENT]
        val background = prefs[KEY_CUSTOM_BACKGROUND]
        val surface = prefs[KEY_CUSTOM_SURFACE]
        val palette = if (accent != null && background != null && surface != null) {
            ThemePalette(opaque(accent), opaque(background), opaque(surface))
        } else null
        val custom = prefs[KEY_USE_CUSTOM_PALETTE] == true && palette != null
        ThemeConfig(
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[KEY_THEME_MODE] }
                ?: ThemeMode.SYSTEM,
            accentColor = prefs[KEY_ACCENT_COLOR]?.let(::opaque),
            useSystemAccent = !custom && prefs[KEY_USE_SYSTEM_ACCENT] == true,
            customPalette = palette,
            useCustomPalette = custom
        )
    }

    suspend fun updateThemeConfig(config: ThemeConfig) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = config.themeMode.name
            val accent = config.accentColor
            if (accent == null) prefs.remove(KEY_ACCENT_COLOR)
            else prefs[KEY_ACCENT_COLOR] = opaque(accent)

            val palette = config.customPalette
            val custom = config.useCustomPalette && palette != null
            prefs[KEY_USE_SYSTEM_ACCENT] = !custom && config.useSystemAccent
            prefs[KEY_USE_CUSTOM_PALETTE] = custom
            if (palette == null) {
                prefs.remove(KEY_CUSTOM_ACCENT)
                prefs.remove(KEY_CUSTOM_BACKGROUND)
                prefs.remove(KEY_CUSTOM_SURFACE)
            } else {
                prefs[KEY_CUSTOM_ACCENT] = opaque(palette.accent)
                prefs[KEY_CUSTOM_BACKGROUND] = opaque(palette.background)
                prefs[KEY_CUSTOM_SURFACE] = opaque(palette.surface)
            }
        }
    }

    private fun opaque(argb: Long): Long = 0xFF000000L or (argb and 0xFFFFFFL)

    // ---- Judul player (Milestone 7) ----

    fun getTitleFontSize(): Flow<Float> = dataStore.data.map { prefs ->
        prefs[KEY_TITLE_FONT_SIZE] ?: 14f
    }

    suspend fun setTitleFontSize(sizeSp: Float) {
        dataStore.edit { it[KEY_TITLE_FONT_SIZE] = sizeSp }
    }

    fun getTitleMaxLines(): Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_TITLE_MAX_LINES] ?: 1
    }

    suspend fun setTitleMaxLines(maxLines: Int) {
        dataStore.edit { it[KEY_TITLE_MAX_LINES] = maxLines }
    }

    fun getTitleColor(): Flow<Long> = dataStore.data.map { prefs ->
        prefs[KEY_TITLE_COLOR] ?: 0xFFFFFFFFL
    }

    suspend fun setTitleColor(color: Long) {
        dataStore.edit { it[KEY_TITLE_COLOR] = color }
    }

    fun getTitleBold(): Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_TITLE_BOLD] ?: false
    }

    suspend fun setTitleBold(bold: Boolean) {
        dataStore.edit { it[KEY_TITLE_BOLD] = bold }
    }

    fun getTitleMarquee(): Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_TITLE_MARQUEE] ?: true
    }

    suspend fun setTitleMarquee(enabled: Boolean) {
        dataStore.edit { it[KEY_TITLE_MARQUEE] = enabled }
    }

    // ---- Visibilitas folder (Milestone 9) ----

    /** Nama enum FolderFilterMode: "ALL" | "WHITELIST_ONLY". */
    fun getFolderFilterMode(): Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_FOLDER_FILTER_MODE] ?: "ALL"
    }

    suspend fun setFolderFilterMode(mode: String) {
        dataStore.edit { it[KEY_FOLDER_FILTER_MODE] = mode }
    }

    /** JSON array berisi path folder whitelist; null = belum disimpan. */
    fun getWhitelistedPathsJson(): Flow<String?> = dataStore.data.map { prefs ->
        prefs[KEY_WHITELISTED_PATHS]
    }

    suspend fun setWhitelistedPathsJson(json: String) {
        dataStore.edit { it[KEY_WHITELISTED_PATHS] = json }
    }

    suspend fun getFolderGridColumns(): Int? = dataStore.data.first()[KEY_FOLDER_GRID_COLUMNS]

    suspend fun setFolderGridColumns(columns: Int?) {
        dataStore.edit { prefs ->
            if (columns == null) prefs.remove(KEY_FOLDER_GRID_COLUMNS)
            else prefs[KEY_FOLDER_GRID_COLUMNS] = columns
        }
    }

    // ---- Urutan daftar video / sorting global ----

    /** Nama enum SortField: "NAME" | "TIME" | "SIZE" | "DURATION". */
    fun getSortField(): Flow<String> = dataStore.data.map { prefs ->
        prefs[KEY_SORT_FIELD] ?: "TIME"
    }

    suspend fun setSortField(field: String) {
        dataStore.edit { it[KEY_SORT_FIELD] = field }
    }

    /** true = naik (A–Z / terkecil / terlama), false = turun. */
    fun getSortAscending(): Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_SORT_ASCENDING] ?: false
    }

    suspend fun setSortAscending(ascending: Boolean) {
        dataStore.edit { it[KEY_SORT_ASCENDING] = ascending }
    }

    // ---- Durasi lewati double-tap (maju/mundur terpisah) ----

    /** Detik lewati maju; bawaan 10. */
    fun getSeekForwardSeconds(): Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_SEEK_FORWARD_SECONDS] ?: 10
    }

    suspend fun setSeekForwardSeconds(seconds: Int) {
        dataStore.edit { it[KEY_SEEK_FORWARD_SECONDS] = seconds }
    }

    /** Detik lewati mundur; bawaan 10. */
    fun getSeekBackwardSeconds(): Flow<Int> = dataStore.data.map { prefs ->
        prefs[KEY_SEEK_BACKWARD_SECONDS] ?: 10
    }

    suspend fun setSeekBackwardSeconds(seconds: Int) {
        dataStore.edit { it[KEY_SEEK_BACKWARD_SECONDS] = seconds }
    }

    // ---- Layout kontrol player (Milestone 7) ----

    /** JSON ControlLayoutConfig; null = belum pernah disimpan. */
    fun getControlLayoutJson(): Flow<String?> = dataStore.data.map { prefs ->
        prefs[KEY_CONTROL_LAYOUT_JSON]
    }

    suspend fun updateControlLayoutJson(update: (String?) -> String) {
        dataStore.edit { prefs -> prefs[KEY_CONTROL_LAYOUT_JSON] = update(prefs[KEY_CONTROL_LAYOUT_JSON]) }
    }

    fun getAudioConfig(): Flow<AudioConfig> = dataStore.data.map { prefs ->
        AudioConfig(
            splash = AudioLevel(
                enabled = prefs[KEY_SPLASH_SOUND_ENABLED] ?: true,
                percent = (prefs[KEY_SPLASH_SOUND_PERCENT] ?: AudioLevel.DEFAULT_PERCENT).coerceIn(0, 100)
            ),
            background = AudioLevel(
                enabled = prefs[KEY_BACKGROUND_SOUND_ENABLED] ?: true,
                percent = (prefs[KEY_BACKGROUND_SOUND_PERCENT] ?: AudioLevel.DEFAULT_PERCENT).coerceIn(0, 100)
            )
        )
    }

    suspend fun setAudioEnabled(channel: AudioChannel, enabled: Boolean) {
        val key = when (channel) {
            AudioChannel.SPLASH -> KEY_SPLASH_SOUND_ENABLED
            AudioChannel.BACKGROUND -> KEY_BACKGROUND_SOUND_ENABLED
        }
        dataStore.edit { it[key] = enabled }
    }

    suspend fun setAudioPercent(channel: AudioChannel, percent: Int) {
        val key = when (channel) {
            AudioChannel.SPLASH -> KEY_SPLASH_SOUND_PERCENT
            AudioChannel.BACKGROUND -> KEY_BACKGROUND_SOUND_PERCENT
        }
        dataStore.edit { it[key] = percent.coerceIn(0, 100) }
    }

    companion object {
        private val KEY_SPLASH_SOUND_ENABLED = booleanPreferencesKey(Constants.PREF_SPLASH_SOUND_ENABLED)
        private val KEY_SPLASH_SOUND_PERCENT = intPreferencesKey(Constants.PREF_SPLASH_SOUND_PERCENT)
        private val KEY_BACKGROUND_SOUND_ENABLED = booleanPreferencesKey(Constants.PREF_BACKGROUND_SOUND_ENABLED)
        private val KEY_BACKGROUND_SOUND_PERCENT = intPreferencesKey(Constants.PREF_BACKGROUND_SOUND_PERCENT)

        // String keys
        val KEY_THEME_MODE = stringPreferencesKey(Constants.PREF_THEME_MODE)
        val KEY_CONTROL_LAYOUT_JSON = stringPreferencesKey(Constants.PREF_CONTROL_LAYOUT_JSON)
        val KEY_FOLDER_FILTER_MODE = stringPreferencesKey(Constants.PREF_FOLDER_FILTER_MODE)
        val KEY_WHITELISTED_PATHS = stringPreferencesKey(Constants.PREF_WHITELISTED_PATHS)
        val KEY_ORIENTATION_MODE = stringPreferencesKey(Constants.PREF_ORIENTATION_MODE)
        val KEY_SORT_FIELD = stringPreferencesKey(Constants.PREF_SORT_FIELD)

        // Long keys (warna disimpan sebagai color int)
        val KEY_ACCENT_COLOR = longPreferencesKey(Constants.PREF_ACCENT_COLOR)
        private val KEY_CUSTOM_ACCENT = longPreferencesKey(Constants.PREF_CUSTOM_ACCENT)
        private val KEY_CUSTOM_BACKGROUND = longPreferencesKey(Constants.PREF_CUSTOM_BACKGROUND)
        private val KEY_CUSTOM_SURFACE = longPreferencesKey(Constants.PREF_CUSTOM_SURFACE)
        val KEY_TITLE_COLOR = longPreferencesKey(Constants.PREF_TITLE_COLOR)

        // Boolean keys
        val KEY_USE_SYSTEM_ACCENT = booleanPreferencesKey(Constants.PREF_USE_SYSTEM_ACCENT)
        private val KEY_USE_CUSTOM_PALETTE = booleanPreferencesKey(Constants.PREF_USE_CUSTOM_PALETTE)
        val KEY_TITLE_BOLD = booleanPreferencesKey(Constants.PREF_TITLE_BOLD)
        val KEY_TITLE_MARQUEE = booleanPreferencesKey(Constants.PREF_TITLE_MARQUEE)
        val KEY_SORT_ASCENDING = booleanPreferencesKey(Constants.PREF_SORT_ASCENDING)

        // Float & Int keys
        val KEY_TITLE_FONT_SIZE = floatPreferencesKey(Constants.PREF_TITLE_FONT_SIZE)
        val KEY_TITLE_MAX_LINES = intPreferencesKey(Constants.PREF_TITLE_MAX_LINES)
        private val KEY_FOLDER_GRID_COLUMNS = intPreferencesKey(Constants.PREF_FOLDER_GRID_COLUMNS)
        val KEY_SEEK_STEP_MS = intPreferencesKey(Constants.PREF_SEEK_STEP_MS)
        val KEY_SEEK_FORWARD_SECONDS = intPreferencesKey(Constants.PREF_SEEK_FORWARD_SECONDS)
        val KEY_SEEK_BACKWARD_SECONDS = intPreferencesKey(Constants.PREF_SEEK_BACKWARD_SECONDS)
    }
}
