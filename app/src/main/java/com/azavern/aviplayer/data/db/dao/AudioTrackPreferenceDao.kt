package com.azavern.aviplayer.data.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Upsert
import com.azavern.aviplayer.data.db.entity.AudioTrackPreferenceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AudioTrackPreferenceDao {
    @Query("SELECT * FROM audio_track_preferences WHERE (scope = 'FILE' AND mediaKey = :video) OR (scope = 'FOLDER' AND mediaKey = :folder)")
    suspend fun forItem(video: String, folder: String?): List<AudioTrackPreferenceEntity>

    @Query("SELECT * FROM audio_track_preferences WHERE scope = 'FOLDER' ORDER BY mediaKey")
    fun folders(): Flow<List<AudioTrackPreferenceEntity>>

    @Upsert
    suspend fun upsert(value: AudioTrackPreferenceEntity)

    @Query("DELETE FROM audio_track_preferences WHERE scope = 'FOLDER' AND mediaKey = :key")
    suspend fun deleteFolder(key: String)

    @Query("DELETE FROM audio_track_preferences WHERE scope = 'FILE'")
    suspend fun resetVideos()
}
