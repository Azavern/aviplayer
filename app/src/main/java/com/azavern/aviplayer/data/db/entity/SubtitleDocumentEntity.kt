package com.azavern.aviplayer.data.db.entity

import androidx.room3.Entity
import androidx.room3.Index

@Entity(
    tableName = "subtitle_document",
    primaryKeys = ["videoId", "documentUri"],
    indices = [Index(value = ["documentUri"])]
)
data class SubtitleDocumentEntity(
    val videoId: String,
    val documentUri: String,
    val displayName: String?,
    val folderUri: String? = null
)
