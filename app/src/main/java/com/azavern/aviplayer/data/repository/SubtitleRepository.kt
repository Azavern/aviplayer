package com.azavern.aviplayer.data.repository

import android.database.SQLException
import android.net.Uri
import androidx.core.net.toUri
import androidx.room3.withWriteTransaction
import com.azavern.aviplayer.data.db.AppDatabase
import com.azavern.aviplayer.data.db.entity.SubtitleDocumentEntity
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

    internal suspend fun restore(videoId: String): SubtitleUpdate = withDocumentAccess {
        val preference = dao.find(videoId)
        val activeUri = preference?.documentUri
        val selection = when {
            preference == null -> SubtitleResult.Default
            activeUri == null -> SubtitleResult.Off
            else -> readRemembered(activeUri.toUri())
        }
        val saved = dao.documents(videoId)
        if (selection is SubtitleResult.File && saved.any { it.documentUri == activeUri && it.displayName == null }) {
            rememberMigratedName(SubtitleDocumentEntity(videoId, selection.uri.toString(), selection.name))
        }
        SubtitleUpdate(selection, inspect(saved, activeUri, selection))
    }

    internal suspend fun choose(videoId: String, uri: Uri?, fromPicker: Boolean = false): SubtitleUpdate =
        withDocumentAccess {
            if (uri == null) {
                dao.save(SubtitlePreferenceEntity(videoId, null))
                return@withDocumentAccess SubtitleUpdate(SubtitleResult.Off)
            }

            val key = uri.toString()
            val saved = dao.documents(videoId)
            val selection = when {
                fromPicker -> documents.read(uri)
                saved.any { it.documentUri == key } -> readRemembered(uri)
                else -> SubtitleResult.Failed(SubtitleFailure.UNAVAILABLE)
            }
            val history = inspect(saved, key, selection)
            if (selection !is SubtitleResult.File) return@withDocumentAccess SubtitleUpdate(selection, history)

            val result = withContext(NonCancellable) { save(videoId, selection) }
            if (result !is SubtitleResult.File) return@withDocumentAccess SubtitleUpdate(result)
            val row = SavedSubtitle(key, result.name, available = true)
            val updated = (history.filterNot { it.documentUri == key } + row)
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name.orEmpty() })
            SubtitleUpdate(result, updated)
        }

    private fun readRemembered(uri: Uri): SubtitleResult =
        if (documents.hasReadPermission(uri)) documents.read(uri)
        else SubtitleResult.Failed(SubtitleFailure.PERMISSION)

    private suspend fun inspect(
        saved: List<SubtitleDocumentEntity>,
        checkedUri: String?,
        selection: SubtitleResult
    ): List<SavedSubtitle> {
        if (saved.isEmpty()) return emptyList()
        val permitted = documents.readPermissions()
        return saved.map { item ->
            currentCoroutineContext().ensureActive()
            val knownSelection = selection.takeIf { item.documentUri == checkedUri }
            val name = (knownSelection as? SubtitleResult.File)?.name ?: item.displayName
            val available = when (knownSelection) {
                is SubtitleResult.File -> true
                is SubtitleResult.Failed -> false
                else -> item.documentUri in permitted && documents.canOpen(item.documentUri.toUri())
            }
            SavedSubtitle(item.documentUri, name, available)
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

    private suspend fun save(videoId: String, file: SubtitleResult.File): SubtitleResult {
        val uri = file.uri
        val key = uri.toString()
        val newlyGranted = !documents.hasReadPermission(uri)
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
                dao.saveDocument(SubtitleDocumentEntity(videoId, key, file.name))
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
            dao.saveDocument(document)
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
