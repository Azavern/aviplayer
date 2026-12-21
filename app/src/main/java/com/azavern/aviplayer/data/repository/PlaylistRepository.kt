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

    private val todayMutex = kotlinx.coroutines.sync.Mutex()

    fun todayDay(): String = java.time.LocalDate.now(java.time.ZoneId.systemDefault()).toString()

    suspend fun refreshToday(restore: Boolean = false): List<VideoItem> {
        while (true) {
            val day = todayDay()
            val zone = java.time.ZoneId.systemDefault()
            val result = refreshTodayOnce(restore)
            if (day == todayDay() && zone == java.time.ZoneId.systemDefault()) return result
        }
    }

    private suspend fun refreshTodayOnce(restore: Boolean): List<VideoItem> = withContext(Dispatchers.IO) {
        todayMutex.lock()
        try {
            val now = java.time.ZonedDateTime.now()
            val day = now.toLocalDate()
            val videos = com.azavern.aviplayer.utils.TodayRules.videos(fileScanner.scanTodayVideos(), day, now.zone)
            // A scan crossing a local-day or zone boundary must never repopulate yesterday.
            if (java.time.ZoneId.systemDefault() != now.zone || todayDay() != day.toString()) {
                return@withContext emptyList()
            }
            database.withWriteTransaction {
                if (java.time.ZoneId.systemDefault() != now.zone || todayDay() != day.toString()) return@withWriteTransaction
                val dao = database.todayDao()
                var state = dao.state()
                if (state?.day != day.toString()) {
                    playlistDao.allOnce().filter { it.isToday }.forEach { playlistDao.deleteById(it.id) }
                    dao.clear()
                    state = com.azavern.aviplayer.data.db.entity.TodayStateEntity(day = day.toString())
                    dao.state(state)
                }
                if (restore) dao.restore()
                val old = dao.media().associateBy { it.mediaId }
                val oldByPath = old.values.associateBy { it.path }
                val deletedAt = if (restore) 0L else state.deletedAt
                val hasNew = com.azavern.aviplayer.utils.TodayRules.canRecreate(videos.filter { it.path !in oldByPath }, old.keys, deletedAt)
                var today = playlistDao.allOnce().firstOrNull { it.isToday }
                if (restore || (today == null && videos.isNotEmpty() && (deletedAt == 0L || hasNew))) {
                    if (today == null) {
                        val id = playlistDao.insert(PlaylistEntity(name = "Today", createdAt = System.currentTimeMillis(), isToday = true))
                        today = PlaylistEntity(id = id, name = "Today", createdAt = System.currentTimeMillis(), isToday = true)
                    }
                    dao.state(state.copy(deletedAt = 0L))
                }
                dao.media(videos.map { com.azavern.aviplayer.data.db.entity.TodayMediaEntity(it.mediaStoreId, it.path, !restore && (old[it.mediaStoreId] ?: oldByPath[it.path])?.excluded == true) })
                today?.let { playlist ->
                    val existing = entryDao.getByPlaylistOnce(playlist.id)
                    val byPath = existing.associateBy { it.videoPath }
                    val retained = hashSetOf<Long>()
                    videos.filter { restore || (old[it.mediaStoreId] ?: oldByPath[it.path])?.excluded != true }.forEachIndexed { index, video ->
                        val entry = byPath[video.path] ?: old[video.mediaStoreId]?.path?.let { byPath[it] }
                        if (entry == null) {
                            entryDao.insert(listOf(PlaylistEntryEntity(playlistId = playlist.id, videoPath = video.path, videoTitle = video.name, durationMs = video.durationMs, orderIndex = index)))
                        } else {
                            retained.add(entry.id)
                            if (entry.videoPath != video.path || entry.videoTitle != video.name || entry.durationMs != video.durationMs || entry.orderIndex != index) {
                                entryDao.updateToday(entry.id, video.path, video.name, video.durationMs, index)
                            }
                        }
                    }
                    existing.filter { it.id !in retained }.forEach { entryDao.deleteById(it.id) }
                }
            }
            videos
        } finally { todayMutex.unlock() }
    }

    suspend fun completeToday(path: String, day: String) = withContext(Dispatchers.IO) {
        database.withWriteTransaction {
            if (day != todayDay() || database.todayDao().state()?.day != day) return@withWriteTransaction
            // Looped cycles can finish again while the video is already excluded.
            val media = database.todayDao().find(path)
            if (media == null || media.excluded) return@withWriteTransaction
            database.todayDao().exclude(path)
            playlistDao.allOnce().firstOrNull { it.isToday }?.let { playlist ->
                entryDao.getByPlaylistOnce(playlist.id).filter { it.videoPath == path }.forEach { entryDao.deleteById(it.id) }
            }
        }
    }

    suspend fun saveToday(day: String, mode: Int, selected: List<String>): Boolean = withContext(Dispatchers.IO) {
        val videos = refreshToday()
        if (day != todayDay()) return@withContext false
        database.withWriteTransaction {
            if (day != todayDay()) return@withWriteTransaction false
            val today = playlistDao.allOnce().firstOrNull { it.isToday }
            val remaining = today?.let { entryDao.getByPlaylistOnce(it.id).map { e -> e.videoPath } }.orEmpty()
            val byPath = videos.associateBy { it.path }
            val paths = when (mode) { 0 -> remaining; 1 -> videos.map { it.path }; else -> selected }
            if (paths.isEmpty() || paths.any { it !in byPath } || paths.distinct().size != paths.size) return@withWriteTransaction false
            val name = com.azavern.aviplayer.utils.TodayRules.copyName(day, playlistDao.allOnce().map { it.name }.toSet())
            val id = playlistDao.insert(PlaylistEntity(name = name, createdAt = System.currentTimeMillis()))
            entryDao.insert(paths.mapIndexed { index, path -> val v = byPath.getValue(path)
                PlaylistEntryEntity(playlistId = id, videoPath = path, videoTitle = v.name, durationMs = v.durationMs, orderIndex = index)
            })
            true
        }
    }

    suspend fun createPlaylist(name: String, expiresAt: Long? = null): Long {
        if (name.trim().equals("Today", true)) return 0L
        val now = System.currentTimeMillis()
        if (expiresAt != null && expiresAt <= now) return 0L
        return playlistDao.insert(PlaylistEntity(name = name, createdAt = now, expiresAt = expiresAt))
    }

    suspend fun deletePlaylist(id: Long): Int = withContext(Dispatchers.IO) {
        if (playlistDao.isToday(id) == true) refreshToday()
        database.withWriteTransaction {
            if (playlistDao.isToday(id) == true) {
                database.todayDao().state(com.azavern.aviplayer.data.db.entity.TodayStateEntity(day = todayDay(), deletedAt = System.currentTimeMillis()))
            }
            playlistDao.deleteById(id)
        }
    }

    suspend fun editPlaylist(id: Long, name: String, expiresAt: Long?): Int {
        if (name.trim().equals("Today", true)) return 0
        val now = System.currentTimeMillis()
        if (expiresAt != null && expiresAt <= now) return 0
        return playlistDao.edit(id, name, expiresAt, now)
    }

    suspend fun removeExpiredPlaylists(): Int = database.withWriteTransaction {
        val day = todayDay()
        if (database.todayDao().state()?.day != day) {
            playlistDao.allOnce().filter { it.isToday }.forEach { playlistDao.deleteById(it.id) }
            database.todayDao().clear()
            database.todayDao().state(com.azavern.aviplayer.data.db.entity.TodayStateEntity(day = day))
        }
        playlistDao.deleteExpired(System.currentTimeMillis())
    }

    fun observeExpiry(): Flow<Long?> = playlistDao.getAll().map { rows ->
        rows.filterNot { it.isToday }.mapNotNull { it.expiresAt }.minOrNull()
    }

    /** Semua playlist + ringkasannya (jumlah video, total durasi, maks 4 thumbnail). */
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
                isToday = playlist.isToday,
                thumbnailPaths = own.take(4).map { it.videoPath }
            )
        }
    }

    suspend fun addVideosToPlaylist(playlistId: Long, videoPaths: List<String>): Boolean {
        val entries = prepareEntries(videoPaths)
        return database.withWriteTransaction {
            if (playlistDao.isToday(playlistId) == true || !playlistDao.exists(playlistId, System.currentTimeMillis())) return@withWriteTransaction false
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
            if (playlistDao.isToday(playlistId) == true || !playlistDao.exists(playlistId, System.currentTimeMillis())) return@withWriteTransaction PlaylistPickWriteResult.MissingPlaylist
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
        if (playlistDao.isToday(playlistId) == true || !playlistDao.exists(playlistId, System.currentTimeMillis())) return@withWriteTransaction PlaylistPickWriteResult.MissingPlaylist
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

    suspend fun removeVideoFromPlaylist(entryId: Long): Int = database.withWriteTransaction {
        entryDao.find(entryId)?.let { entry ->
            if (playlistDao.isToday(entry.playlistId) == true) database.todayDao().exclude(entry.videoPath)
        }
        entryDao.deleteById(entryId)
    }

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
            if (playlistDao.isToday(playlistId) == true) return@withWriteTransaction PlaylistOrderResult.UNCHANGED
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
