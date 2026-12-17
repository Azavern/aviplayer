package com.azavern.aviplayer.data.db.entity

import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey

/** No row follows the video's defaults. A row with a null URI means explicitly off. */
@Entity(tableName = "subtitle_preference", indices = [Index(value = ["documentUri"])])
data class SubtitlePreferenceEntity(
    @PrimaryKey val videoId: String,
    val documentUri: String?
)
