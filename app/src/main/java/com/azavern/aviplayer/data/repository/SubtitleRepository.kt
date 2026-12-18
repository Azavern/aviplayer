package com.azavern.aviplayer.data.repository

import android.database.SQLException
import android.net.Uri
import androidx.core.net.toUri
import androidx.room3.withWriteTransaction
import com.azavern.aviplayer.data.db.AppDatabase
import com.azavern.aviplayer.data.db.entity.SubtitleFolderEntity
import com.azavern.aviplayer.data.db.entity.SubtitleDocumentEntity
import com.azavern.aviplayer.data.model.SubtitleFolder
import com.azavern.aviplayer.data.db.entity.SubtitlePreferenceEntity
import com.azavern.aviplayer.data.model.SavedSubtitle
import com.azavern.aviplayer.data.model.SubtitleFailure
import com.azavern.aviplayer.data.model.SubtitleResult
import com.azavern.aviplayer.data.model.SubtitleUpdate
import com.azavern.aviplayer.data.source.SubtitleDocumentSource
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class SubtitleRepository internal @Inject constructor(
    private val database: AppDatabase,
    private val documents: SubtitleDocumentSource
) {
    private val dao = database.subtitlePreferenceDao()
    private val changes = Mutex()

    internal suspend fun restore(videoId: String, videoName: String): SubtitleUpdate = withDocumentAccess {
        val scanned = scan(videoName)
        val preference = dao.find(videoId)
        val activeUri = preference?.documentUri
        var selection = when {
            preference == null -> SubtitleResult.Default
            activeUri == null -> SubtitleResult.Off
            else -> readRemembered(activeUri.toUri(), dao.documents(videoId).firstOrNull { it.documentUri == activeUri }?.folderUri)
        }
        val saved = dao.documents(videoId)
        if (selection is SubtitleResult.File && saved.any { it.documentUri == activeUri && it.displayName == null }) {
            rememberMigratedName(SubtitleDocumentEntity(videoId, selection.uri.toString(), selection.name))
        }
        if (preference == null && scanned.second.size == 1 && scanned.second[0].exactMatch) {
            val candidate = scanned.second[0]
            val parsed = documents.read(candidate.documentUri.toUri())
            if (parsed is SubtitleResult.File) {
                selection = withContext(NonCancellable) { save(videoId, parsed, candidate.folderUri) }
            }
        }
        val checked = (selection as? SubtitleResult.File)?.uri?.toString() ?: activeUri
        SubtitleUpdate(selection, merge(inspect(dao.documents(videoId), checked, selection), scanned.second), scanned.first)
    }

    internal suspend fun choose(videoId: String, videoName: String, uri: Uri?, fromPicker: Boolean = false): SubtitleUpdate =
        withDocumentAccess {
            if (uri == null) {
                dao.save(SubtitlePreferenceEntity(videoId, null))
                val scanned = scan(videoName)
                return@withDocumentAccess SubtitleUpdate(SubtitleResult.Off,
                    merge(inspect(dao.documents(videoId), null, SubtitleResult.Off), scanned.second), scanned.first)
            }

            val key = uri.toString()
            val saved = dao.documents(videoId)
            val detected = if (fromPicker) null else scan(videoName).second.firstOrNull { it.documentUri == key }
            val stored = saved.firstOrNull { it.documentUri == key }
            val folder = if (fromPicker) null else stored?.folderUri ?: detected?.folderUri
            val selection = when {
                fromPicker -> documents.read(uri)
                stored != null -> readRemembered(uri, stored.folderUri)
                detected != null -> documents.read(uri)
                else -> SubtitleResult.Failed(SubtitleFailure.UNAVAILABLE)
            }
            val history = inspect(saved, key, selection)
            if (selection !is SubtitleResult.File) return@withDocumentAccess SubtitleUpdate(selection, history)

            val result = withContext(NonCancellable) { save(videoId, selection, folder) }
            if (result !is SubtitleResult.File) return@withDocumentAccess SubtitleUpdate(result)
            val row = SavedSubtitle(key, result.name, available = true, folderUri = folder)
            val updated = merge(history.filterNot { documents.documentKey(it.documentUri) == documents.documentKey(key) } + row, scan(videoName).second)
            SubtitleUpdate(result, updated)
        }

    private suspend fun readRemembered(uri: Uri, folder: String? = null): SubtitleResult {
        val permitted = if (folder == null) documents.hasReadPermission(uri)
            else dao.folders().any { it.uri == folder } && documents.hasReadPermission(folder.toUri())
        return if (permitted) documents.read(uri) else SubtitleResult.Failed(SubtitleFailure.PERMISSION)
    }

    private suspend fun scan(videoName: String): Pair<List<SubtitleFolder>, List<SavedSubtitle>> {
        val candidates = mutableListOf<SavedSubtitle>()
        val folders = dao.folders().map {
            currentCoroutineContext().ensureActive()
            val result = documents.scanFolder(it.uri.toUri(), videoName)
            candidates.addAll(result.orEmpty())
            SubtitleFolder(it.uri, it.name, result != null)
        }
        return folders to candidates.distinctBy { documents.documentKey(it.documentUri) }
    }

    private fun merge(saved: List<SavedSubtitle>, detected: List<SavedSubtitle>): List<SavedSubtitle> {
        val available = detected.associateBy { documents.documentKey(it.documentUri) }
        return (saved.map { row ->
            available[documents.documentKey(row.documentUri)]?.let {
                row.copy(exactMatch = it.exactMatch)
            } ?: row
        } + detected).distinctBy { documents.documentKey(it.documentUri) }
            .sortedWith(compareByDescending<SavedSubtitle> { it.exactMatch }.thenBy { it.name.orEmpty() })
    }

    internal suspend fun addFolder(uri: Uri): SubtitleUpdate = withDocumentAccess {
        val granted = documents.hasReadPermission(uri)
        withContext(NonCancellable) {
            var saved = false
            try {
                documents.keepReadPermission(uri)
                val name = documents.folderName(uri) ?: throw IOException("Folder unavailable")
                dao.saveFolder(SubtitleFolderEntity(uri.toString(), name))
                saved = true
            } catch (_: IllegalArgumentException) {
                throw IOException("Folder unavailable")
            } finally {
                if (!saved && !granted) documents.releaseReadPermission(uri)
            }
        }
        SubtitleUpdate(SubtitleResult.Default)
    }

    internal suspend fun removeFolder(uri: String): SubtitleUpdate = withDocumentAccess {
        withContext(NonCancellable) {
            dao.deleteFolder(uri)
            documents.releaseReadPermission(uri.toUri())
        }
        SubtitleUpdate(SubtitleResult.Default)
    }

    private suspend fun inspect(
        saved: List<SubtitleDocumentEntity>,
        checkedUri: String?,
        selection: SubtitleResult
    ): List<SavedSubtitle> {
        if (saved.isEmpty()) return emptyList()
        val permitted = documents.readPermissions()
        val folders = dao.folders().map { it.uri }.toSet()
        return saved.map { item ->
            currentCoroutineContext().ensureActive()
            val knownSelection = selection.takeIf { item.documentUri == checkedUri }
            val name = (knownSelection as? SubtitleResult.File)?.name ?: item.displayName
            val available = when (knownSelection) {
                is SubtitleResult.File -> true
                is SubtitleResult.Failed -> false
                else -> (if (item.folderUri == null) item.documentUri in permitted
                    else item.folderUri in folders && item.folderUri in permitted) && documents.canOpen(item.documentUri.toUri())
            }
            SavedSubtitle(item.documentUri, name, available, item.folderUri)
        }
    }

    private suspend fun withDocumentAccess(block: suspend () -> SubtitleUpdate): SubtitleUpdate =
        withContext(Dispatchers.IO) {
            changes.withLock {
                try {
                    block()
                } catch (_: SQLException) {
                    SubtitleUpdate(SubtitleResult.Failed(SubtitleFailure.STORAGE))
                } catch (_: IOException) {
                    SubtitleUpdate(SubtitleResult.Failed(SubtitleFailure.STORAGE))
                } catch (_: SecurityException) {
                    SubtitleUpdate(SubtitleResult.Failed(SubtitleFailure.PERMISSION))
                }
            }
        }

    private suspend fun save(videoId: String, file: SubtitleResult.File, folder: String? = null): SubtitleResult {
        val uri = file.uri
        val key = uri.toString()
        val newlyGranted = folder == null && !documents.hasReadPermission(uri)
        if (newlyGranted) {
            try {
                documents.keepReadPermission(uri)
            } catch (_: SecurityException) {
                return SubtitleResult.Failed(SubtitleFailure.PERMISSION)
            }
        }

        var committed = false
        try {
            database.withWriteTransaction {
                val aliases = dao.documents(videoId).filter {
                    it.documentUri != key && documents.documentKey(it.documentUri) == documents.documentKey(key)
                }
                aliases.forEach { dao.deleteDocument(videoId, it.documentUri) }
                dao.saveDocument(SubtitleDocumentEntity(videoId, key, file.name, folder))
                dao.save(SubtitlePreferenceEntity(videoId, key))
            }
            committed = true
        } finally {
            if (!committed && newlyGranted) releaseIfUnused(uri)
        }
        return file
    }

    private suspend fun rememberMigratedName(document: SubtitleDocumentEntity) {
        try {
            val old = dao.documents(document.videoId).firstOrNull { it.documentUri == document.documentUri }
            dao.saveDocument(document.copy(folderUri = old?.folderUri))
        } catch (_: SQLException) {
            // A metadata write failure must not hide a subtitle that can be rendered.
        } catch (_: IOException) {
            // Retry saving the name on the next restore.
        }
    }

    private suspend fun releaseIfUnused(uri: Uri) {
        try {
            if (!dao.uses(uri.toString())) documents.releaseReadPermission(uri)
        } catch (_: SecurityException) {
            // The provider can revoke this grant before cleanup.
        } catch (_: SQLException) {
            // Keep the grant if storage cannot confirm it has no remaining users.
        } catch (_: IOException) {
            // Keep the grant if storage cannot confirm it has no remaining users.
        }
    }
}
