package com.azavern.aviplayer.data.db.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import com.azavern.aviplayer.data.db.entity.PlaylistEntryEntity
import kotlinx.coroutines.flow.Flow

/** DAO entri playlist (Blueprint Bagian 7 & Milestone 10). */
@Dao
interface PlaylistEntryDao {

    @Query("SELECT * FROM playlist_entries WHERE id = :id")
    suspend fun find(id: Long): PlaylistEntryEntity?

    @Query("DELETE FROM playlist_entries WHERE playlistId = :id")
    suspend fun clear(id: Long)

    @Query("UPDATE playlist_entries SET videoPath = :path, videoTitle = :title, durationMs = :duration, orderIndex = :orderIndex WHERE id = :id")
    suspend fun updateToday(id: Long, path: String, title: String, duration: Long, orderIndex: Int)

    @Insert
    suspend fun insert(entries: List<PlaylistEntryEntity>)

    @Query("SELECT COALESCE(MAX(orderIndex), -1) + 1 FROM playlist_entries WHERE playlistId = :playlistId")
    suspend fun nextOrderIndex(playlistId: Long): Int

    @Query("SELECT id FROM playlist_entries WHERE playlistId = :playlistId ORDER BY orderIndex, id")
    suspend fun getOrderedEntryIds(playlistId: Long): List<Long>

    /** Entri satu playlist sesuai urutan tampilnya. */
    @Query("SELECT * FROM playlist_entries WHERE playlistId = :playlistId ORDER BY orderIndex, id")
    fun getByPlaylist(playlistId: Long): Flow<List<PlaylistEntryEntity>>

    @Query("SELECT * FROM playlist_entries WHERE playlistId = :playlistId ORDER BY orderIndex, id")
    suspend fun getByPlaylistOnce(playlistId: Long): List<PlaylistEntryEntity>

    /** Semua entri semua playlist — untuk ringkasan PlaylistInfo. */
    @Query("SELECT * FROM playlist_entries ORDER BY orderIndex ASC")
    fun getAll(): Flow<List<PlaylistEntryEntity>>

    @Query("DELETE FROM playlist_entries WHERE id = :entryId")
    suspend fun deleteById(entryId: Long): Int

    /** Keluarkan semua entri yang menunjuk file ini (file dihapus dari perangkat). */
    @Query("DELETE FROM playlist_entries WHERE videoPath = :videoPath")
    suspend fun deleteByVideoPath(videoPath: String)

    /** File diganti nama → entri mengikuti path & judul barunya. */
    @Query(
        "UPDATE playlist_entries SET videoPath = :newPath, videoTitle = :newTitle " +
            "WHERE videoPath = :oldPath"
    )
    suspend fun updateVideoPath(oldPath: String, newPath: String, newTitle: String)

    @Query("UPDATE playlist_entries SET orderIndex = :orderIndex WHERE id = :entryId")
    suspend fun updateOrderIndex(entryId: Long, orderIndex: Int)
}
