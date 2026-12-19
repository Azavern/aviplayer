package com.azavern.aviplayer.audio

import android.content.res.Resources
import com.azavern.aviplayer.data.model.BackgroundFailure
import com.azavern.aviplayer.data.model.BackgroundTrack
import com.azavern.aviplayer.data.repository.BackgroundAudioException
import java.io.Closeable
import java.io.IOException

internal interface BackgroundPcm : Closeable {
    fun sample(channel: Int): Float
    fun advance()
}

/** Accessed only while the single output owner is held; never persisted to disk. */
internal class BackgroundResume {
    var key = ""
    var uri: String? = null
    var frames = 0L
}

internal class BundledBackgroundPcm(resources: Resources, private val resume: BackgroundResume) : BackgroundPcm {
    private val loop = LoopingPcm.open(resources).let {
        try { it.resumeAt(resume.frames); it } catch (error: Exception) { it.close(); throw error }
    }
    override fun sample(channel: Int) = loop.sample(channel)
    override fun advance() { loop.advance() }
    override fun close() {
        resume.frames = loop.positionFrames
        loop.close()
    }
}

internal class PlaylistBackgroundPcm(
    private val tracks: List<BackgroundTrack>,
    private val resume: BackgroundResume,
    private val onTrack: (String) -> Unit,
    private val open: (BackgroundTrack, Long) -> PcmSource
) : BackgroundPcm {
    private val samples = ShortArray(4_096)
    private var decoder: PcmSource? = null
    private var index = tracks.indexOfFirst { it.uri == resume.uri }.takeIf { it >= 0 } ?: 0
    private var count = 0
    private var cursor = 0
    private var delivered = 0L
    private val failed = mutableSetOf<String>()

    init { openPlayable(index, if (tracks[index].uri == resume.uri) resume.frames else 0) }

    /** One pass is the upper bound: an all-corrupt folder cannot spin forever. */
    private fun openPlayable(start: Int, position: Long = 0) {
        decoder?.close()
        decoder = null
        repeat(tracks.size) { offset ->
            val next = (start + offset) % tracks.size
            if (tracks[next].uri in failed) return@repeat
            var candidate: PcmSource? = null
            try {
                var frame = if (offset == 0) position else 0L
                candidate = open(tracks[next], frame)
                var read = candidate.read(samples)
                if (read == 0 && frame > 0) {
                    candidate.close()
                    candidate = null
                    frame = 0
                    candidate = open(tracks[next], 0)
                    read = candidate.read(samples)
                }
                if (read <= 0) throw IOException("Empty audio")
                check(read % CHANNELS == 0)
                index = next
                delivered = frame
                resume.uri = tracks[next].uri
                resume.frames = frame
                count = read
                cursor = 0
                decoder = candidate
                candidate = null
                onTrack(tracks[next].name)
                return
            } catch (_: IOException) { failed.add(tracks[next].uri) }
            catch (_: SecurityException) { failed.add(tracks[next].uri) }
            catch (_: IllegalArgumentException) { failed.add(tracks[next].uri) }
            catch (_: IllegalStateException) { failed.add(tracks[next].uri) }
            finally { candidate?.close() }
        }
        throw BackgroundAudioException(BackgroundFailure.DECODE)
    }

    override fun sample(channel: Int): Float = samples[cursor + channel].toFloat()

    override fun advance() {
        cursor += CHANNELS
        delivered++
        if (cursor < count) return
        resume.frames = delivered
        try {
            count = checkNotNull(decoder).read(samples)
            check(count % CHANNELS == 0)
            cursor = 0
            if (count > 0) return
        } catch (_: IOException) { failed.add(tracks[index].uri) }
        catch (_: IllegalStateException) { failed.add(tracks[index].uri) }
        catch (_: SecurityException) { failed.add(tracks[index].uri) }
        catch (_: IllegalArgumentException) { failed.add(tracks[index].uri) }
        openPlayable((index + 1) % tracks.size)
    }

    override fun close() {
        resume.frames = delivered
        decoder?.close()
        decoder = null
    }
}
