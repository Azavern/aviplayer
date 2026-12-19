package com.azavern.aviplayer.data.repository

import android.content.Context
import android.database.SQLException
import android.net.Uri
import androidx.core.net.toUri
import com.azavern.aviplayer.audio.BackgroundPcm
import com.azavern.aviplayer.audio.BackgroundResume
import com.azavern.aviplayer.audio.BundledBackgroundPcm
import com.azavern.aviplayer.audio.DocumentPcmDecoder
import com.azavern.aviplayer.audio.PlaylistBackgroundPcm
import com.azavern.aviplayer.data.model.BackgroundFailure
import com.azavern.aviplayer.data.model.BackgroundSource
import com.azavern.aviplayer.data.model.BackgroundSourceKind
import com.azavern.aviplayer.data.source.BackgroundDocumentSource
import com.azavern.aviplayer.data.source.PreferenceDataSource
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class BackgroundAudioException(val failure: BackgroundFailure) : IOException(failure.name)

@Singleton
class BackgroundAudioRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val documents: BackgroundDocumentSource,
    private val preferences: PreferenceDataSource,
    private val grants: ReadPermissionRepository
) {
    private val selection = Mutex()

    suspend fun select(kind: BackgroundSourceKind, uri: Uri? = null): BackgroundFailure? = withContext(Dispatchers.IO) {
        selection.withLock {
            var acquired = false
            var saved = false
            try {
                val previous = preferences.getAudioConfig().first().source
                val next = if (kind == BackgroundSourceKind.DEFAULT) BackgroundSource() else {
                    require(uri?.scheme == "content")
                    val chosen = checkNotNull(uri)
                    acquired = !grants.has(chosen)
                    grants.retain(chosen)
                    val candidate = BackgroundSource(kind, chosen.toString(), documents.name(chosen, kind == BackgroundSourceKind.FOLDER))
                    val tracks = documents.tracks(candidate)
                    if (tracks.isEmpty()) throw BackgroundAudioException(BackgroundFailure.EMPTY)
                    var valid = false
                    for (track in tracks) {
                        currentCoroutineContext().ensureActive()
                        try {
                            DocumentPcmDecoder.open(context, track.uri.toUri()).use { decoder ->
                                if (decoder.read(ShortArray(2_048)) > 0) valid = true
                            }
                        } catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: IOException) { }
                        catch (_: IllegalArgumentException) { }
                        catch (_: IllegalStateException) { }
                        catch (_: SecurityException) { }
                        if (valid) break
                    }
                    if (!valid) throw BackgroundAudioException(BackgroundFailure.DECODE)
                    candidate
                }
                currentCoroutineContext().ensureActive()
                // A commit is not cancellable after the setting was written: its grant must stay alive.
                withContext(NonCancellable) {
                    preferences.setBackgroundSource(next)
                    saved = true
                    previous.uri?.takeIf { it != next.uri }?.let { grants.releaseIfUnused(it.toUri()) }
                }
                null
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (failure: BackgroundAudioException) { failure.failure }
            catch (_: SecurityException) { BackgroundFailure.PERMISSION }
            catch (_: IOException) { BackgroundFailure.UNAVAILABLE }
            catch (_: SQLException) { BackgroundFailure.STORAGE }
            catch (_: IllegalArgumentException) { BackgroundFailure.FORMAT }
            catch (_: IllegalStateException) { BackgroundFailure.DECODE }
            finally {
                if (acquired && !saved && uri != null) withContext(NonCancellable) { grants.releaseIfUnused(uri) }
            }
        }
    }

    internal suspend fun open(source: BackgroundSource, resume: BackgroundResume, onTrack: (String) -> Unit): BackgroundPcm =
        withContext(Dispatchers.IO) {
            if (resume.key != source.key) {
                resume.key = source.key
                resume.uri = null
                resume.frames = 0
            }
            if (source.kind == BackgroundSourceKind.DEFAULT) return@withContext BundledBackgroundPcm(context.resources, resume)
            val uri = source.uri?.toUri() ?: throw BackgroundAudioException(BackgroundFailure.UNAVAILABLE)
            if (!grants.has(uri)) throw BackgroundAudioException(BackgroundFailure.PERMISSION)
            val tracks = try { documents.tracks(source) }
                catch (_: SecurityException) { throw BackgroundAudioException(BackgroundFailure.PERMISSION) }
                catch (_: IllegalArgumentException) { throw BackgroundAudioException(BackgroundFailure.UNAVAILABLE) }
            if (tracks.isEmpty()) throw BackgroundAudioException(BackgroundFailure.EMPTY)
            PlaylistBackgroundPcm(tracks, resume, onTrack) { track, frames ->
                DocumentPcmDecoder.open(context, track.uri.toUri(), frames)
            }
        }
}
