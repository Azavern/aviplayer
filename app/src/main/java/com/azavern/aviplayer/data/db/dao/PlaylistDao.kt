package com.azavern.aviplayer.data.db.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import com.azavern.aviplayer.data.db.entity.PlaylistEntity
import kotlinx.coroutines.flow.Flow

/** DAO playlist (Blueprint Bagian 7 & Milestone 10). */
@Dao
interface PlaylistDao {

    @Insert
    suspend fun insert(entity: PlaylistEntity): Long

    /** Semua playlist, yang paling lama dibuat lebih dulu. */
    @Query("SELECT * FROM playlists ORDER BY createdAt ASC")
    fun getAll(): Flow<List<PlaylistEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM playlists WHERE id = :playlistId AND (expiresAt IS NULL OR expiresAt > :now))")
    suspend fun exists(playlistId: Long, now: Long): Boolean

    @Query("UPDATE playlists SET name = :name, expiresAt = :expiresAt WHERE id = :id AND (expiresAt IS NULL OR expiresAt > :now)")
    suspend fun edit(id: Long, name: String, expiresAt: Long?, now: Long): Int

    @Query("DELETE FROM playlists WHERE expiresAt IS NOT NULL AND expiresAt <= :now")
    suspend fun deleteExpired(now: Long): Int

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deleteById(playlistId: Long): Int
}
