package com.azavern.aviplayer.ui.components

import androidx.annotation.StringRes
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.AudioTrackScope

@StringRes
internal fun audioTrackScopeLabel(scope: AudioTrackScope): Int = when (scope) {
    AudioTrackScope.FILE -> R.string.audio_track_scope_file
    AudioTrackScope.FOLDER -> R.string.audio_track_scope_folder
    AudioTrackScope.GLOBAL -> R.string.audio_track_scope_global
}
