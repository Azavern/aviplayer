package com.azavern.aviplayer.thumbnail

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import coil3.ImageLoader
import coil3.Uri
import coil3.asImage
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.disk.DiskCache
import coil3.fetch.SourceFetchResult
import coil3.filePath
import coil3.intercept.Interceptor
import coil3.request.ImageResult
import coil3.request.Options
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.buffer

/** Stats are read off the UI thread, before Coil looks in its memory cache. */
internal class LocalVideoThumbnailKeys : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val path = when (val data = chain.request.data) {
            is String -> data.takeIf { it.startsWith('/') }
            is File -> data.path
            is Uri -> data.filePath
            else -> null
        }
        if (path == null || File(path).extension.lowercase() !in VIDEO_EXTENSIONS) {
            return chain.proceed()
        }
        return withContext(Dispatchers.IO) {
            val file = File(path)
            val key = ThumbnailFramePolicy.cacheKey(path, file.length(), file.lastModified())
            chain.withRequest(chain.request.newBuilder().memoryCacheKey(key).diskCacheKey(key).build())
                .proceed()
        }
    }

    private companion object {
        val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "mov")
    }
}

/** Uses Coil's existing disk LRU, including a marker for files with no usable frame. */
internal class LocalVideoThumbnailDecoder private constructor(
    private val result: SourceFetchResult,
    private val options: Options,
    private val cache: DiskCache?,
    private val lock: Semaphore,
) : Decoder {
    override suspend fun decode(): DecodeResult = withContext(Dispatchers.IO) {
        lock.withPermit {
            currentCoroutineContext().ensureActive()
            val file = result.source.file().toFile()
            if (!file.isFile || !file.canRead()) throw IOException("Video thumbnail unavailable")
            val key = ThumbnailFramePolicy.cacheKey(file.path, file.length(), file.lastModified())
            readCache(key)?.let { return@withPermit decoded(it) }
            val bitmap = extract(file)
            var handedOff = false
            try {
                currentCoroutineContext().ensureActive()
                // A replacement during decoding must not poison either generation of the cache.
                if (key != ThumbnailFramePolicy.cacheKey(file.path, file.length(), file.lastModified())) {
                    throw IOException("Video changed during thumbnail extraction")
                }
                writeCache(key, bitmap)
                if (bitmap == null) throw IOException("No usable video thumbnail")
                decoded(bitmap).also { handedOff = true }
            } finally {
                if (!handedOff) bitmap?.recycle()
            }
        }
    }

    private fun decoded(bitmap: Bitmap) = DecodeResult(bitmap.asImage(), isSampled = true)

    private fun readCache(key: String): Bitmap? {
        if (!options.diskCachePolicy.readEnabled) return null
        val disk = cache ?: return null
        val snapshot = try { disk.openSnapshot(key) } catch (_: IOException) { null } ?: return null
        var empty = false
        val bitmap = snapshot.use {
            try {
                empty = disk.fileSystem.source(it.metadata).buffer().use { source -> source.readUtf8() == "empty" }
                if (empty) null else disk.fileSystem.source(it.data).buffer().use { source ->
                    BitmapFactory.decodeStream(source.inputStream())
                }
            } catch (_: IOException) { null }
        }
        if (empty) throw IOException("No usable video thumbnail (cached)")
        return bitmap
    }

    private fun writeCache(key: String, bitmap: Bitmap?) {
        if (!options.diskCachePolicy.writeEnabled) return
        val disk = cache ?: return
        val editor = try { disk.openEditor(key) } catch (_: IOException) { null } ?: return
        try {
            disk.fileSystem.sink(editor.metadata).buffer().use { it.writeUtf8(if (bitmap == null) "empty" else "jpeg") }
            disk.fileSystem.sink(editor.data).buffer().use {
                if (bitmap != null && !bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it.outputStream())) {
                    throw IOException("Thumbnail encoding failed")
                }
            }
            editor.commit()
        } catch (_: IOException) {
            editor.abort()
        }
    }

    private suspend fun extract(file: File): Bitmap? {
        val retriever = MediaMetadataRetriever()
        try {
            try {
                retriever.setDataSource(file.path)
                val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0
                for (time in ThumbnailFramePolicy.timesUs(duration)) {
                    currentCoroutineContext().ensureActive()
                    val frame = try {
                        // CLOSEST avoids repeatedly selecting the black sync frame at time zero.
                        retriever.getScaledFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST,
                            ThumbnailFramePolicy.MAX_EDGE, ThumbnailFramePolicy.MAX_EDGE)
                    } catch (denied: SecurityException) {
                        throw denied
                    } catch (_: RuntimeException) { null }
                    if (frame != null) {
                        val sample = Bitmap.createScaledBitmap(frame, 64, 36, true)
                        val pixels = IntArray(64 * 36)
                        sample.getPixels(pixels, 0, 64, 0, 0, 64, 36)
                        if (sample !== frame) sample.recycle()
                        if (ThumbnailFramePolicy.hasPicture(pixels)) return frame
                        frame.recycle()
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (denied: SecurityException) {
                // A restored permission must be able to retry without changing the video file.
                throw IOException("Video thumbnail access unavailable", denied)
            } catch (_: RuntimeException) {
                // The platform reports unsupported/corrupt media through RuntimeException.
            }
            return null
        } finally {
            retriever.release()
        }
    }

    class Factory : Decoder.Factory {
        private val lock = Semaphore(1)

        override fun create(result: SourceFetchResult, options: Options, imageLoader: ImageLoader): Decoder? {
            if (result.mimeType?.startsWith("video/") != true ||
                result.source.fileSystem !== FileSystem.SYSTEM ||
                options.diskCacheKey?.startsWith(ThumbnailFramePolicy.CACHE_VERSION) != true) return null
            return LocalVideoThumbnailDecoder(result, options, imageLoader.diskCache, lock)
        }
    }
}
