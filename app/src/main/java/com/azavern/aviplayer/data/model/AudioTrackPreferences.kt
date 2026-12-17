package com.azavern.aviplayer.data.model

import java.util.Locale

enum class AudioTrackScope { FILE, FOLDER, GLOBAL }

data class AudioTrackSettings(
    val useVideo: Boolean = true,
    val useFolder: Boolean = true,
    val useGlobal: Boolean = true,
    val defaultScope: AudioTrackScope = AudioTrackScope.FOLDER,
    val globalLanguage: String? = null
)

data class AudioTrackIdentity(
    val containerId: String?,
    val language: String?,
    val label: String?,
    val codec: String?,
    val channels: Int?,
    val number: Int
)

/** A present preference without a language or track identity means Auto. */
data class AudioTrackPreference(
    val language: String? = null,
    val track: AudioTrackIdentity? = null
)

data class AudioTrackRules(
    val settings: AudioTrackSettings = AudioTrackSettings(),
    val video: AudioTrackPreference? = null,
    val folder: AudioTrackPreference? = null
)

data class StoredFolderAudio(val key: String, val language: String?)

private val languageAliases by lazy {
    Locale.getISOLanguages().mapNotNull { code ->
        runCatching { Locale.forLanguageTag(code).getISO3Language() }.getOrNull()?.let { it to code }
    }.toMap()
}

fun normalizedAudioLanguage(value: String?): String? {
    val language = Locale.forLanguageTag(value.orEmpty().trim().replace('_', '-')).language
    if (language.isBlank() || language in setOf("und", "zxx", "mul", "mis")) return null
    return languageAliases[language] ?: language
}
