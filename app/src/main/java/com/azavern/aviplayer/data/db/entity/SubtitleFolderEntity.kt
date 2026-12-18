package com.azavern.aviplayer.data.db.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "subtitle_folder")
data class SubtitleFolderEntity(@PrimaryKey val uri: String, val name: String)
