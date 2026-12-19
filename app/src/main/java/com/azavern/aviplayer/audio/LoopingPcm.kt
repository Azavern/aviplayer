package com.azavern.aviplayer.audio

import android.content.res.Resources
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.SystemClock
import com.azavern.aviplayer.R
import java.io.Closeable
import java.io.IOException
import java.nio.ByteOrder
import java.nio.ShortBuffer

internal const val OUTPUT_RATE = 44_100
internal const val CHANNELS = 2

// The bundled track has leading silence and a long, nearly silent tail.
private const val BED_START_SAMPLES = OUTPUT_RATE * CHANNELS / 2
private const val BED_END_SAMPLES = OUTPUT_RATE * CHANNELS * 697 / 4

internal interface PcmSource : Closeable {
    fun read(target: ShortArray): Int
    fun rewind()
}

internal interface SeekablePcmSource : PcmSource {
    fun seekToFrame(frame: Long)
}

/**
 * Keeps the intro and two bounded PCM windows. At EOF the tail blends into the
 * intro. The decoder then skips the intro already delivered in the blend.
 */
internal class LoopingPcm private constructor(private val decoder: PcmSource) : Closeable {
    private val intro = ShortArray(OUTPUT_RATE * CHANNELS * 3 / 4)
    private var current = ShortArray(intro.size)
    private var next = ShortArray(intro.size)
    private var length = 0
    private var nextLength = 0
    private var cursor = 0
    var positionFrames = 0L
        private set

    fun resumeAt(frame: Long) {
        if (frame <= 0) return
        val seekable = decoder as? SeekablePcmSource ?: return
        val target = frame.coerceAtMost(((BED_END_SAMPLES - BED_START_SAMPLES) / CHANNELS - 1).toLong())
        seekable.seekToFrame(target)
        length = decoder.read(current)
        check(length > 0)
        nextLength = decoder.read(next)
        cursor = 0
        positionFrames = target
    }

    private fun prime() {
        length = decoder.read(current)
        check(length == intro.size) { "Backsound is too short to crossfade" }
        current.copyInto(intro)
        nextLength = decoder.read(next)
    }

    fun sample(channel: Int): Float {
        val tail = if (cursor < length) current[cursor + channel] else next[cursor - length + channel]
        if (nextLength == next.size) return tail.toFloat()
        val fadeStart = length + nextLength - intro.size
        if (cursor < fadeStart) return tail.toFloat()
        val overlap = cursor - fadeStart
        val weight = overlap.toFloat() / (intro.size - CHANNELS)
        return tail * (1f - weight) + intro[overlap + channel] * weight
    }

    fun advance() {
        cursor += CHANNELS
        positionFrames++
        if (nextLength < next.size) {
            if (cursor < length + nextLength) return
            positionFrames = (intro.size / CHANNELS).toLong()
            decoder.rewind()
            check(decoder.read(current) == intro.size) { "Backsound intro could not be read" }
            length = decoder.read(current)
            nextLength = decoder.read(next)
        } else {
            if (cursor < length) return
            val old = current
            current = next
            next = old
            length = nextLength
            nextLength = decoder.read(next)
        }
        cursor = 0
    }

    override fun close() = decoder.close()

    companion object {
        fun open(resources: Resources): LoopingPcm = from(Mp3PcmDecoder.open(resources))

        fun from(source: PcmSource): LoopingPcm {
            val loop = LoopingPcm(source)
            try {
                loop.prime()
                return loop
            } catch (error: Exception) {
                loop.close()
                throw error
            }
        }
    }
}

private class Mp3PcmDecoder(
    private val extractor: MediaExtractor,
    private val codec: MediaCodec
) : SeekablePcmSource {
    private val info = MediaCodec.BufferInfo()
    private var outputIndex = -1
    private var samples: ShortBuffer? = null
    private var inputEnded = false
    private var outputEnded = false
    private var samplesRead = 0
    private var seekUs = 0L
    private val skipBuffer = ShortArray(OUTPUT_RATE * CHANNELS / 10)

    override fun read(target: ShortArray): Int {
        val limit = minOf(target.size, BED_END_SAMPLES - samplesRead)
        var written = 0
        while (written < limit) {
            val buffer = samples ?: nextBuffer() ?: break
            val count = minOf(limit - written, buffer.remaining())
            buffer.get(target, written, count)
            written += count
            if (!buffer.hasRemaining()) releaseOutput()
        }
        check(written % CHANNELS == 0) { "Incomplete PCM frame" }
        samplesRead += written
        return written
    }

    private fun nextBuffer(): ShortBuffer? {
        val deadline = SystemClock.elapsedRealtime() + 2_000L
        while (!outputEnded) {
            if (SystemClock.elapsedRealtime() >= deadline) throw IOException("MP3 decoder stalled")
            queueInput()
            when (val index = codec.dequeueOutputBuffer(info, 2_000L)) {
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    val format = codec.outputFormat
                    check(format.getInteger(MediaFormat.KEY_SAMPLE_RATE) == OUTPUT_RATE &&
                        format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) == CHANNELS &&
                        (!format.containsKey(MediaFormat.KEY_PCM_ENCODING) ||
                            format.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_16BIT)
                    ) { "Unexpected MP3 output format" }
                }
                in 0..Int.MAX_VALUE -> {
                    outputIndex = index
                    outputEnded = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    if (info.size > 0) {
                        val buffer = checkNotNull(codec.getOutputBuffer(index)).order(ByteOrder.nativeOrder()).asShortBuffer()
                        val skip = if (seekUs > 0) (((seekUs - info.presentationTimeUs).coerceAtLeast(0) * OUTPUT_RATE / 1_000_000) * CHANNELS)
                            .coerceAtMost(buffer.remaining().toLong()).toInt() else 0
                        buffer.position(buffer.position() + skip)
                        if (buffer.hasRemaining()) {
                            seekUs = 0
                            samples = buffer
                            return buffer
                        }
                        releaseOutput()
                        continue
                    }
                    releaseOutput()
                }
            }
        }
        return null
    }

    private fun queueInput() {
        if (inputEnded) return
        val index = codec.dequeueInputBuffer(0L)
        if (index < 0) return
        val buffer = checkNotNull(codec.getInputBuffer(index))
        val size = extractor.readSampleData(buffer, 0)
        if (size < 0) {
            inputEnded = true
            codec.queueInputBuffer(index, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
        } else {
            codec.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
            extractor.advance()
        }
    }

    private fun releaseOutput() {
        codec.releaseOutputBuffer(outputIndex, false)
        outputIndex = -1
        samples = null
    }

    override fun seekToFrame(frame: Long) {
        if (outputIndex >= 0) releaseOutput()
        samplesRead = (BED_START_SAMPLES.toLong() + frame * CHANNELS).coerceAtMost((BED_END_SAMPLES - CHANNELS).toLong()).toInt()
        seekUs = samplesRead.toLong() * 1_000_000 / (OUTPUT_RATE * CHANNELS)
        extractor.seekTo(seekUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        codec.flush()
        outputIndex = -1
        samples = null
        inputEnded = false
        outputEnded = false
    }

    override fun rewind() {
        seekUs = 0
        extractor.seekTo(0, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        codec.flush()
        outputIndex = -1
        samples = null
        inputEnded = false
        outputEnded = false
        samplesRead = 0
        skipLeadingSilence()
    }

    private fun skipLeadingSilence() {
        repeat(BED_START_SAMPLES / skipBuffer.size) {
            check(read(skipBuffer) == skipBuffer.size) { "Backsound does not reach the loop start" }
        }
    }

    override fun close() {
        try {
            codec.release()
        } finally {
            extractor.release()
        }
    }

    companion object {
        fun open(resources: Resources): Mp3PcmDecoder {
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            try {
                checkNotNull(resources.openRawResourceFd(R.raw.waiting_for_the_kettle)).use { source ->
                    extractor.setDataSource(source.fileDescriptor, source.startOffset, source.length)
                }
                val format = extractor.getTrackFormat(0)
                extractor.selectTrack(0)
                val decoder = MediaCodec.createDecoderByType(checkNotNull(format.getString(MediaFormat.KEY_MIME)))
                codec = decoder
                decoder.configure(format, null, null, 0)
                decoder.start()
                return Mp3PcmDecoder(extractor, decoder).also { it.skipLeadingSilence() }
            } catch (error: Exception) {
                try {
                    codec?.release()
                } finally {
                    extractor.release()
                }
                throw error
            }
        }
    }
}
