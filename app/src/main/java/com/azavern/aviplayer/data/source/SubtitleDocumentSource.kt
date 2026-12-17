package com.azavern.aviplayer.data.source

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.azavern.aviplayer.data.model.SubtitleFailure
import com.azavern.aviplayer.data.model.SubtitleResult
import com.azavern.aviplayer.player.core.ExternalSubtitleParser
import com.azavern.aviplayer.player.core.SubtitleFormat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.Locale
import javax.inject.Inject

private const val MAX_SUBTITLE_BYTES = 2 * 1024 * 1024

internal class SubtitleDocumentSource @Inject constructor(@ApplicationContext context: Context) {
    private val resolver = context.contentResolver

    fun hasReadPermission(uri: Uri): Boolean =
        resolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission }

    fun keepReadPermission(uri: Uri) {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    fun releaseReadPermission(uri: Uri) {
        if (hasReadPermission(uri)) {
            resolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun readPermissions(): Set<String> = resolver.persistedUriPermissions.asSequence()
        .filter { it.isReadPermission }.map { it.uri.toString() }.toSet()

    fun canOpen(uri: Uri): Boolean = try {
        uri.scheme == ContentResolver.SCHEME_CONTENT &&
            (resolver.openInputStream(uri)?.use { true } ?: false)
    } catch (_: IOException) {
        false
    } catch (_: SecurityException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    }

    fun read(uri: Uri): SubtitleResult {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return SubtitleResult.Failed(SubtitleFailure.FORMAT)
        return try {
            val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { if (it.moveToFirst()) it.getString(0) else null }
                ?: return SubtitleResult.Failed(SubtitleFailure.UNAVAILABLE)
            val format = when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
                "srt" -> SubtitleFormat.SRT
                "vtt" -> SubtitleFormat.VTT
                else -> return SubtitleResult.Failed(SubtitleFailure.FORMAT)
            }
            val bytes = resolver.openInputStream(uri)?.use { input ->
                val bytesRead = ByteArrayOutputStream()
                val buffer = ByteArray(8_192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (bytesRead.size() + count > MAX_SUBTITLE_BYTES) {
                        return SubtitleResult.Failed(SubtitleFailure.SIZE)
                    }
                    bytesRead.write(buffer, 0, count)
                }
                bytesRead.toByteArray()
            } ?: return SubtitleResult.Failed(SubtitleFailure.UNAVAILABLE)
            val timeline = try {
                ExternalSubtitleParser.parse(bytes, format)
            } catch (_: IllegalArgumentException) {
                return SubtitleResult.Failed(SubtitleFailure.INVALID)
            } catch (_: IllegalStateException) {
                return SubtitleResult.Failed(SubtitleFailure.INVALID)
            }
            SubtitleResult.File(uri, name.filterNot(Char::isISOControl).take(180), timeline)
        } catch (_: SecurityException) {
            SubtitleResult.Failed(SubtitleFailure.PERMISSION)
        } catch (_: IOException) {
            SubtitleResult.Failed(SubtitleFailure.UNAVAILABLE)
        } catch (_: IllegalArgumentException) {
            SubtitleResult.Failed(SubtitleFailure.UNAVAILABLE)
        }
    }
}
