package com.azavern.aviplayer.data.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.azavern.aviplayer.data.db.entity.SubtitleDocumentEntity
import com.azavern.aviplayer.data.db.entity.SubtitlePreferenceEntity

@Dao
interface SubtitlePreferenceDao {
    @Query("SELECT * FROM subtitle_preference WHERE videoId = :videoId")
    suspend fun find(videoId: String): SubtitlePreferenceEntity?

    @Query("SELECT * FROM subtitle_document WHERE videoId = :videoId ORDER BY displayName COLLATE NOCASE, documentUri")
    suspend fun documents(videoId: String): List<SubtitleDocumentEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM subtitle_document WHERE documentUri = :uri)")
    suspend fun uses(uri: String): Boolean

    @Upsert
    suspend fun save(preference: SubtitlePreferenceEntity)

    @Upsert
    suspend fun saveDocument(document: SubtitleDocumentEntity)
}
