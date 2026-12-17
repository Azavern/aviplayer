package com.azavern.aviplayer.data.model

import android.net.Uri
import com.azavern.aviplayer.player.core.SubtitleTimeline

enum class SubtitleOutline { FOLLOW_FILE, ALWAYS, OFF }

data class SavedSubtitle(val documentUri: String, val name: String?, val available: Boolean)

internal data class SubtitleUpdate(val selection: SubtitleResult, val documents: List<SavedSubtitle>? = null)

enum class SubtitleFailure { FORMAT, INVALID, SIZE, PERMISSION, UNAVAILABLE, STORAGE, PICKER }

internal sealed interface SubtitleResult {
    data object Default : SubtitleResult
    data object Off : SubtitleResult
    data class File(val uri: Uri, val name: String, val timeline: SubtitleTimeline) : SubtitleResult
    data class Failed(val reason: SubtitleFailure) : SubtitleResult
}
