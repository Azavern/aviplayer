package com.azavern.aviplayer.data.source

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.azavern.aviplayer.R
import com.azavern.aviplayer.data.model.BackgroundSource
import com.azavern.aviplayer.data.model.BackgroundSourceKind
import com.azavern.aviplayer.data.model.BackgroundTrack
import com.azavern.aviplayer.data.model.BackgroundTrackOrder
import com.azavern.aviplayer.data.model.isBackgroundAudioName
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class BackgroundDocumentSource @Inject constructor(@ApplicationContext private val context: Context) {
    private val resolver = context.contentResolver

    fun name(uri: Uri, folder: Boolean): String {
        val document = if (folder) DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri)) else uri
        return resolver.query(document, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (!it.moveToFirst()) throw IOException("Document unavailable")
            it.getString(0) ?: context.getString(R.string.audio_source_unknown)
        } ?: throw IOException("Document unavailable")
    }

    suspend fun tracks(source: BackgroundSource): List<BackgroundTrack> {
        val uri = Uri.parse(source.uri ?: throw IOException("No document"))
        require(uri.scheme == "content")
        if (source.kind == BackgroundSourceKind.FILE) return listOf(BackgroundTrack(uri.toString(), name(uri, false)))
        require(source.kind == BackgroundSourceKind.FOLDER)
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
        val result = resolver.query(children, arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        ), null, null, null)?.use { cursor ->
            buildList<BackgroundTrack> {
                while (cursor.moveToNext()) {
                    currentCoroutineContext().ensureActive()
                    val mime = cursor.getString(2)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                    val title = cursor.getString(1) ?: continue
                    if (!isBackgroundAudioName(title) && mime !in setOf("audio/mpeg", "audio/aac", "audio/mp4", "audio/wav", "audio/x-wav")) continue
                    val id = cursor.getString(0) ?: continue
                    add(BackgroundTrack(DocumentsContract.buildDocumentUriUsingTree(uri, id).toString(), title))
                }
            }
        } ?: throw IOException("Folder unavailable")
        return result.distinctBy { it.uri }.sortedWith(BackgroundTrackOrder)
    }
}
