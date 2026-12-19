package com.azavern.aviplayer.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/** Only bounded codec/extractor buffers are retained, independent of the document's duration. */
internal class DocumentPcmDecoder private constructor(
    private val extractor: MediaExtractor,
    private val codec: MediaCodec?,
    format: MediaFormat,
    private var seekUs: Long
) : PcmSource {
    private val info = MediaCodec.BufferInfo()
    private val raw = if (codec == null) ByteBuffer.allocateDirect(65_536).order(ByteOrder.LITTLE_ENDIAN) else null
    private var bytes: ByteBuffer? = null
    private var outputIndex = -1
    private var inputEnded = false
    private var outputEnded = false
    private var ready = false
    var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        private set
    var channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        private set
    private var encoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) format.getInteger(MediaFormat.KEY_PCM_ENCODING)
        else AudioFormat.ENCODING_PCM_16BIT

    private fun bytesPerSample(): Int = when {
        encoding == AudioFormat.ENCODING_PCM_16BIT -> 2
        encoding == AudioFormat.ENCODING_PCM_8BIT -> 1
        encoding == AudioFormat.ENCODING_PCM_FLOAT -> 4
        Build.VERSION.SDK_INT >= 31 && encoding == AudioFormat.ENCODING_PCM_24BIT_PACKED -> 3
        Build.VERSION.SDK_INT >= 31 && encoding == AudioFormat.ENCODING_PCM_32BIT -> 4
        else -> throw IOException("Unsupported PCM encoding")
    }

    private fun setFormat(format: MediaFormat) {
        val rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        if (ready && (sampleRate != rate || channelCount != channels)) throw IOException("Audio format changed")
        sampleRate = rate
        channelCount = channels
        encoding = if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) format.getInteger(MediaFormat.KEY_PCM_ENCODING)
            else AudioFormat.ENCODING_PCM_16BIT
        require(sampleRate in 8_000..192_000 && channelCount in 1..2)
        bytesPerSample()
    }

    private fun queueInput() {
        val decoder = codec ?: return
        if (inputEnded) return
        val index = decoder.dequeueInputBuffer(0)
        if (index < 0) return
        val buffer = checkNotNull(decoder.getInputBuffer(index))
        if (extractor.sampleSize > buffer.capacity()) throw IOException("Audio packet exceeds decoder buffer")
        val count = extractor.readSampleData(buffer, 0)
        if (count < 0) {
            inputEnded = true
            decoder.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
        } else {
            decoder.queueInputBuffer(index, 0, count, extractor.sampleTime, 0)
            extractor.advance()
        }
    }

    private fun nextBuffer(): Boolean {
        releaseOutput()
        val deadline = SystemClock.elapsedRealtime() + 2_000
        while (!outputEnded) {
            if (SystemClock.elapsedRealtime() >= deadline) throw IOException("Audio decoder stalled")
            val decoder = codec
            val buffer: ByteBuffer
            val time: Long
            if (decoder == null) {
                buffer = checkNotNull(raw)
                buffer.clear()
                if (extractor.sampleSize > buffer.capacity()) throw IOException("PCM packet exceeds input buffer")
                time = extractor.sampleTime
                val count = extractor.readSampleData(buffer, 0)
                if (count < 0) { outputEnded = true; return false }
                buffer.position(0)
                buffer.limit(count)
                extractor.advance()
            } else {
                queueInput()
                val index = decoder.dequeueOutputBuffer(info, 2_000)
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { setFormat(decoder.outputFormat); continue }
                if (index < 0) continue
                outputIndex = index
                outputEnded = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                buffer = checkNotNull(decoder.getOutputBuffer(index)).order(ByteOrder.LITTLE_ENDIAN)
                buffer.limit(info.offset + info.size)
                buffer.position(info.offset)
                time = info.presentationTimeUs
            }
            val frameBytes = bytesPerSample() * channelCount
            if (buffer.remaining() % frameBytes != 0) throw IOException("Incomplete PCM frame")
            val skipFrames = (((seekUs - time).coerceAtLeast(0) * sampleRate + 999_999) / 1_000_000)
                .coerceAtMost((buffer.remaining() / frameBytes).toLong()).toInt()
            buffer.position(buffer.position() + skipFrames * frameBytes)
            if (buffer.hasRemaining()) {
                bytes = buffer
                seekUs = 0
                return true
            }
            releaseOutput()
        }
        return false
    }

    override fun read(target: ShortArray): Int {
        require(target.size % channelCount == 0)
        var written = 0
        val width = bytesPerSample()
        while (written < target.size) {
            val buffer = bytes?.takeIf { it.hasRemaining() } ?: if (nextBuffer()) checkNotNull(bytes) else break
            val count = minOf(target.size - written, buffer.remaining() / width)
            repeat(count) {
                val sample = when {
                    encoding == AudioFormat.ENCODING_PCM_16BIT -> buffer.short.toInt()
                    encoding == AudioFormat.ENCODING_PCM_8BIT -> ((buffer.get().toInt() and 255) - 128) shl 8
                    encoding == AudioFormat.ENCODING_PCM_FLOAT -> {
                        val value = buffer.float
                        if (value.isFinite()) (value.coerceIn(-1f, 1f) * 32767).roundToInt() else 0
                    }
                    width == 3 -> {
                        val bits = (buffer.get().toInt() and 255) or ((buffer.get().toInt() and 255) shl 8) or (buffer.get().toInt() shl 16)
                        bits shr 8
                    }
                    else -> buffer.int shr 16
                }
                target[written++] = sample.coerceIn(-32768, 32767).toShort()
            }
        }
        return written
    }

    private fun releaseOutput() {
        if (outputIndex >= 0) codec?.releaseOutputBuffer(outputIndex, false)
        outputIndex = -1
        bytes = null
    }

    override fun rewind() {
        releaseOutput()
        extractor.seekTo(0, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
        codec?.flush()
        seekUs = 0
        inputEnded = false
        outputEnded = false
    }

    override fun close() {
        try { codec?.release() } finally { extractor.release() }
    }

    companion object {
        fun open(context: Context, uri: Uri, outputFrame: Long = 0): PcmSource {
            require(uri.scheme == "content")
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            var result: DocumentPcmDecoder? = null
            try {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { descriptor ->
                    if (descriptor.declaredLength >= 0) extractor.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.declaredLength)
                    else extractor.setDataSource(descriptor.fileDescriptor)
                } ?: throw IOException("Document unavailable")
                if ((0 until extractor.trackCount).any { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true }) {
                    throw IOException("Choose an audio document")
                }
                val track = (0 until extractor.trackCount).firstOrNull {
                    extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME) in setOf("audio/mpeg", "audio/mp4a-latm", "audio/raw")
                } ?: throw IOException("Unsupported audio format")
                val format = extractor.getTrackFormat(track)
                extractor.selectTrack(track)
                val mime = checkNotNull(format.getString(MediaFormat.KEY_MIME))
                if (mime != "audio/raw") {
                    val created = MediaCodec.createDecoderByType(mime)
                    codec = created
                    created.configure(format, null, null, 0)
                    created.start()
                }
                val startUs = outputFrame.coerceAtLeast(0) * 1_000_000 / OUTPUT_RATE
                if (startUs > 0) extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                val decoder = DocumentPcmDecoder(extractor, codec, format, startUs)
                result = decoder
                decoder.setFormat(format)
                decoder.nextBuffer()
                decoder.ready = true
                return ResamplingPcmSource(decoder, decoder.sampleRate, decoder.channelCount)
            } catch (error: Exception) {
                if (result != null) result.close()
                else try { codec?.release() } finally { extractor.release() }
                throw error
            }
        }
    }
}
