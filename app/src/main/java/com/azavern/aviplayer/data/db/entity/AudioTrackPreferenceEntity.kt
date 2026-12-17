package com.azavern.aviplayer.data.db.entity

import androidx.room3.Entity

@Entity(tableName = "audio_track_preferences", primaryKeys = ["scope", "mediaKey"])
data class AudioTrackPreferenceEntity(
    val scope: String,
    val mediaKey: String,
    val language: String?,
    val containerId: String? = null,
    val label: String? = null,
    val codec: String? = null,
    val channels: Int? = null,
    val trackNumber: Int? = null
)
