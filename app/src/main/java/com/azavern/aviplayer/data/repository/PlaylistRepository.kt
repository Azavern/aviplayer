package com.azavern.aviplayer.data.repository

import androidx.room3.withWriteTransaction
import com.azavern.aviplayer.data.db.AppDatabase
import com.azavern.aviplayer.data.db.dao.PlaylistDao
import com.azavern.aviplayer.data.db.dao.PlaylistEntryDao
import com.azavern.aviplayer.data.db.entity.PlaylistEntity
import com.azavern.aviplayer.data.db.entity.PlaylistEntryEntity
import com.azavern.aviplayer.data.model.PlaylistEntry
import com.azavern.aviplayer.data.model.PlaylistInfo
import com.azavern.aviplayer.data.model.VideoItem
import com.azavern.aviplayer.data.source.FileScannerDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class PlaylistOrderResult { SAVED, UNCHANGED, STALE }

sealed interface PlaylistPickWriteResult {
    data object Saved : PlaylistPickWriteResult
    data object MissingPlaylist : PlaylistPickWriteResult
    data object MissingMedia : PlaylistPickWriteResult
    data object MissingEntries : PlaylistPickWriteResult
    data class Duplicates(val paths: Set<String>) : PlaylistPickWriteResult
    data object RepeatedEntries : PlaylistPickWriteResult
}

/**
 * Manajemen playlist manual (Blueprint Bagian 7 & Milestone 10).
 * Judul dan durasi entri diambil dari MediaStore saat video
 * ditambahkan (lewat FileScannerDataSource), supaya daftar tetap
 * informatif walau file video kelak dipindah/dihapus.
 */
class PlaylistRepository @Inject constructor(
    private val playlistDao: PlaylistDao,
    private val entryDao: PlaylistEntryDao,
    private val fileScanner: FileScannerDataSource,
    private val database: AppDatabase
) {

    suspend fun createPlaylist(name: String, expiresAt: Long? = null): Long {
        val now = System.currentTimeMillis()
        if (expiresAt != null && expiresAt <= now) return 0L
        return playlistDao.insert(PlaylistEntity(name = name, createdAt = now, expiresAt = expiresAt))
    }

    suspend fun deletePlaylist(id: Long) = playlistDao.deleteById(id)

    suspend fun editPlaylist(id: Long, name: String, expiresAt: Long?): Int {
        val now = System.currentTimeMillis()
        if (expiresAt != null && expiresAt <= now) return 0
        return playlistDao.edit(id, name, expiresAt, now)
    }

    suspend fun removeExpiredPlaylists(): Int = playlistDao.deleteExpired(System.currentTimeMillis())

    fun observeExpiry(): Flow<Long?> = playlistDao.getAll().map { rows ->
        rows.mapNotNull { it.expiresAt }.minOrNull()
    }

    /** Semua playlist + ringkasannya (jumlah video, total durasi, maks 3 thumbnail). */
    fun getAllPlaylists(): Flow<List<PlaylistInfo>> = combine(
        playlistDao.getAll(),
        entryDao.getAll()
    ) { playlists, entries ->
        val byPlaylist = entries.groupBy { it.playlistId }
        playlists.map { playlist ->
            val own = byPlaylist[playlist.id].orEmpty()
            PlaylistInfo(
                id = playlist.id,
                name = playlist.name,
                videoCount = own.size,
                totalDurationMs = own.sumOf { it.durationMs },
                createdAt = playlist.createdAt,
                expiresAt = playlist.expiresAt,
                thumbnailPaths = own.take(3).map { it.videoPath }
            )
        }
    }

    suspend fun addVideosToPlaylist(playlistId: Long, videoPaths: List<String>): Boolean {
        val entries = prepareEntries(videoPaths)
        return database.withWriteTransaction {
            if (!playlistDao.exists(playlistId, System.currentTimeMillis())) return@withWriteTransaction false
            appendEntries(playlistId, entries)
            true
        }
    }

    suspend fun addPickedVideos(
        playlistId: Long,
        paths: List<String>,
        approvedDuplicates: Set<String>
    ): PlaylistPickWriteResult {
        val entries = prepareEntries(paths)
        if (entries.any { (_, video) -> video == null }) return PlaylistPickWriteResult.MissingMedia
        return database.withWriteTransaction {
            if (!playlistDao.exists(playlistId, System.currentTimeMillis())) return@withWriteTransaction PlaylistPickWriteResult.MissingPlaylist
            val existing = entryDao.getByPlaylistOnce(playlistId).mapTo(hashSetOf()) { it.videoPath }
            val duplicates = paths.filterTo(linkedSetOf()) { it in existing }
            if (!approvedDuplicates.containsAll(duplicates)) {
                return@withWriteTransaction PlaylistPickWriteResult.Duplicates(duplicates)
            }
            appendEntries(playlistId, entries)
            PlaylistPickWriteResult.Saved
        }
    }

    suspend fun removePickedVideos(
        playlistId: Long,
        paths: List<String>,
        removeAll: Boolean?
    ): PlaylistPickWriteResult = database.withWriteTransaction {
        if (!playlistDao.exists(playlistId, System.currentTimeMillis())) return@withWriteTransaction PlaylistPickWriteResult.MissingPlaylist
        val entries = entryDao.getByPlaylistOnce(playlistId).groupBy { it.videoPath }
        val selected = paths.map { entries[it].orEmpty() }
        if (selected.any { it.isEmpty() }) return@withWriteTransaction PlaylistPickWriteResult.MissingEntries
        if (removeAll == null && selected.any { it.size > 1 }) {
            return@withWriteTransaction PlaylistPickWriteResult.RepeatedEntries
        }
        selected.forEach { matches ->
            val toRemove = if (removeAll == true) matches else matches.take(1)
            toRemove.forEach { entryDao.deleteById(it.id) }
        }
        PlaylistPickWriteResult.Saved
    }

    suspend fun createPlaylistWithVideos(name: String, videoPaths: List<String>, expiresAt: Long? = null): Boolean {
        val entries = prepareEntries(videoPaths)
        return database.withWriteTransaction {
            val id = createPlaylist(name, expiresAt)
            if (id <= 0) return@withWriteTransaction false
            appendEntries(id, entries)
            true
        }
    }

    // Resolve media metadata before taking Room's writer connection.
    private suspend fun prepareEntries(videoPaths: List<String>): List<Pair<String, VideoItem?>> =
        withContext(Dispatchers.IO) {
            videoPaths.map { path -> path to fileScanner.getVideoByPath(path) }
        }

    private suspend fun appendEntries(playlistId: Long, entries: List<Pair<String, VideoItem?>>) {
        val firstIndex = entryDao.nextOrderIndex(playlistId)
        entryDao.insert(entries.mapIndexed { index, (path, video) ->
            PlaylistEntryEntity(
                playlistId = playlistId,
                videoPath = path,
                videoTitle = video?.name ?: path.substringAfterLast('/').substringBeforeLast('.'),
                durationMs = video?.durationMs ?: 0L,
                orderIndex = firstIndex + index
            )
        })
    }

    suspend fun removeVideoFromPlaylist(entryId: Long) = entryDao.deleteById(entryId)

    /** Keluarkan file ini dari semua playlist (file dihapus dari perangkat). */
    suspend fun removeAllEntriesForVideo(videoPath: String) =
        entryDao.deleteByVideoPath(videoPath)

    /** File diganti nama → semua entri yang menunjuknya mengikuti. */
    suspend fun updateEntriesForRenamedVideo(oldPath: String, newPath: String, newTitle: String) =
        entryDao.updateVideoPath(oldPath, newPath, newTitle)

    fun getPlaylistEntries(playlistId: Long): Flow<List<PlaylistEntry>> =
        entryDao.getByPlaylist(playlistId).map { entries ->
            entries.map { it.toDomain() }
        }

    suspend fun reorderEntries(playlistId: Long, entryIds: List<Long>): PlaylistOrderResult =
        database.withWriteTransaction {
            val storedIds = entryDao.getOrderedEntryIds(playlistId)
            when {
                storedIds == entryIds -> PlaylistOrderResult.UNCHANGED
                storedIds.size != entryIds.size || storedIds.toSet() != entryIds.toSet() ->
                    PlaylistOrderResult.STALE
                else -> {
                    entryIds.forEachIndexed { index, id -> entryDao.updateOrderIndex(id, index) }
                    PlaylistOrderResult.SAVED
                }
            }
        }

    private fun PlaylistEntryEntity.toDomain(): PlaylistEntry = PlaylistEntry(
        id = id,
        playlistId = playlistId,
        videoPath = videoPath,
        videoTitle = videoTitle,
        durationMs = durationMs,
        orderIndex = orderIndex
    )
}
