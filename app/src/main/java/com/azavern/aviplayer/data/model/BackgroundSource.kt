package com.azavern.aviplayer.data.model

import java.util.Locale

enum class BackgroundSourceKind { DEFAULT, FILE, FOLDER }
data class BackgroundSource(
    val kind: BackgroundSourceKind = BackgroundSourceKind.DEFAULT,
    val uri: String? = null,
    val name: String? = null
) {
    val key: String get() = kind.name + ":" + uri.orEmpty()
}
enum class BackgroundFailure { PERMISSION, UNAVAILABLE, EMPTY, FORMAT, DECODE, STORAGE }
data class BackgroundTrack(val uri: String, val name: String)

internal fun isBackgroundAudioName(name: String): Boolean =
    name.substringAfterLast('.', "").lowercase(Locale.ROOT) in setOf("mp3", "aac", "m4a", "wav")

internal val BackgroundTrackOrder: Comparator<BackgroundTrack> =
    compareBy<BackgroundTrack> { it.name.lowercase(Locale.ROOT) }.thenBy { it.name }.thenBy { it.uri }
