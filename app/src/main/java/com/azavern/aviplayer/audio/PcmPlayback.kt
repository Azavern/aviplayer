package com.azavern.aviplayer.audio

import android.content.res.Resources
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.SystemClock
import com.azavern.aviplayer.R
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlin.math.roundToInt

internal const val SPLASH_AUDIO_MS = 3_000L
private const val FADE_FRAMES = OUTPUT_RATE * 2 / 5
private const val BLOCK_FRAMES = OUTPUT_RATE / 100
private const val BUFFER_FRAMES = OUTPUT_RATE / 8
private const val FRAME_BYTES = CHANNELS * Short.SIZE_BYTES

internal data class SplashCue(val id: Long, val startMs: Long, val gain: Float)

internal data class AudioMix(
    val backgroundGain: Float,
    val cue: SplashCue?,
    val finishSplash: Boolean
)

/** Resource instance is confined to the audio worker, with synchronous silencing on stop. */
internal class PcmPlayback(
    private val resources: Resources,
    private val attributes: AudioAttributes,
    initialMix: AudioMix,
    private val openBackground: suspend () -> BackgroundPcm,
    private val onBackgroundFailure: (Exception) -> Unit
) {
    @Volatile
    var mix = initialMix

    private val trackLock = Any()
    private var track: AudioTrack? = null
    private var stopped = false

    fun silence() = synchronized(trackLock) {
        stopped = true
        track?.let { output ->
            if (output.state == AudioTrack.STATE_INITIALIZED) {
                output.pause()
                output.flush()
            }
        }
    }

    suspend fun play() = coroutineScope {
        val format = AudioFormat.Builder()
            .setSampleRate(OUTPUT_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .build()
        val minimum = AudioTrack.getMinBufferSize(OUTPUT_RATE, format.channelMask, format.encoding)
        check(minimum > 0) { "PCM output is unavailable" }
        val minimumFrames = (minimum + FRAME_BYTES - 1) / FRAME_BYTES
        val output = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(maxOf(minimumFrames, BUFFER_FRAMES) * FRAME_BYTES)
            .build()
        try {
            synchronized(trackLock) {
                if (stopped) return@coroutineScope
                check(output.state == AudioTrack.STATE_INITIALIZED)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    output.startThresholdInFrames = minOf(output.bufferSizeInFrames, 2 * BLOCK_FRAMES)
                }
                track = output
            }
            PcmMixer(resources, openBackground, onBackgroundFailure).use { mixer ->
                val samples = ShortArray(BLOCK_FRAMES * CHANNELS)
                var shouldStart = true
                var preparingBackground = false
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val request = mix
                    if (request.backgroundGain > 0f && !preparingBackground) {
                        preparingBackground = true
                        launch(Dispatchers.IO) { mixer.prepareBackground() }
                    }
                    mixer.render(request, samples)
                    var offset = 0
                    while (offset < samples.size) {
                        currentCoroutineContext().ensureActive()
                        val written = synchronized(trackLock) {
                            if (stopped) return@coroutineScope
                            output.write(samples, offset, samples.size - offset, AudioTrack.WRITE_NON_BLOCKING)
                        }
                        check(written >= 0) { "PCM write failed: $written" }
                        offset += written
                        if (shouldStart && written > 0) {
                            synchronized(trackLock) {
                                if (stopped) return@coroutineScope
                                output.play()
                            }
                            shouldStart = false
                        }
                        if (written == 0) delay(4L)
                    }
                }
            }
        } finally {
            synchronized(trackLock) {
                track = null
                output.release()
            }
        }
    }
}

private class PcmMixer(
    private val resources: Resources,
    private val openBackground: suspend () -> BackgroundPcm,
    private val onBackgroundFailure: (Exception) -> Unit
) : AutoCloseable {
    private val splash by lazy {
        resampleSplash(resources.openRawResource(R.raw.splash).use { it.readBytes() })
    }
    private val backgroundLock = Any()
    @Volatile private var background: BackgroundPcm? = null
    private var backgroundFailed = false
    private var closed = false
    private val bedVolume = GainRamp()
    private var lastCueId: Long? = null
    private var cueFrame = 0
    private var cueEnd = 0
    private var cueRendered = 0

    suspend fun prepareBackground() {
        try {
            val prepared = openBackground()
            val attached = synchronized(backgroundLock) {
                if (closed || backgroundFailed) false else { background = prepared; true }
            }
            if (!attached) prepared.close()
        } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
        catch (error: Exception) { failBackground(error) }
    }

    private fun failBackground(error: Exception) {
        val failed = synchronized(backgroundLock) {
            if (backgroundFailed || closed) return
            backgroundFailed = true
            background.also { background = null }
        }
        try { failed?.close() } finally { onBackgroundFailure(error) }
    }

    fun render(request: AudioMix, output: ShortArray) {
        val cue = request.cue
        if (cue != null && cue.id != lastCueId) {
            cueFrame = ((SystemClock.elapsedRealtime() - cue.startMs).coerceAtLeast(0L) *
                OUTPUT_RATE / 1000L).toInt()
            cueEnd = splash.size / CHANNELS
            cueRendered = 0
            lastCueId = cue.id
        }
        if (request.finishSplash) cueEnd = minOf(cueEnd, cueFrame + FADE_FRAMES)
        bedVolume.setTarget(if (background == null) 0f else request.backgroundGain)

        for (offset in output.indices step CHANNELS) {
            val hasSplash = cue != null && cueFrame < cueEnd
            val blend = if (hasSplash) {
                ((cueEnd - cueFrame).toFloat() / FADE_FRAMES).coerceIn(0f, 1f)
            } else 0f
            // A short attack removes the click if focus or decoding delayed the start.
            val attack = (cueRendered.toFloat() / (OUTPUT_RATE / 45)).coerceAtMost(1f)
            val splashGain = (cue?.gain ?: 0f) * blend * attack
            val backgroundGain = bedVolume.next() * (1f - blend * attack)
            val bed = background?.takeIf { backgroundGain > 0f }
            var musicLeft = 0f
            var musicRight = 0f
            if (bed != null) {
                try {
                    musicLeft = bed.sample(0)
                    musicRight = bed.sample(1)
                    bed.advance()
                } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                catch (error: Exception) { failBackground(error) }
            }
            for (channel in 0 until CHANNELS) {
                val foreground = if (hasSplash) splash[cueFrame * CHANNELS + channel] * splashGain else 0f
                val music = (if (channel == 0) musicLeft else musicRight) * backgroundGain
                output[offset + channel] = (foreground + music).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            if (hasSplash) {
                cueFrame++
                cueRendered++
            }
        }
    }

    override fun close() {
        val source = synchronized(backgroundLock) {
            closed = true
            background.also { background = null }
        }
        source?.close()
    }
}

private class GainRamp {
    private var value = 0f
    private var target = 0f
    private var delta = 0f
    private var remaining = 0

    fun setTarget(gain: Float) {
        if (gain == target) return
        target = gain
        remaining = FADE_FRAMES
        delta = (target - value) / remaining
    }

    fun next(): Float {
        if (remaining == 0) return target
        remaining--
        value = if (remaining == 0) target else value + delta
        return value
    }
}

/** Reads linear PCM from the bundled WAV and interpolates to the shared output rate. */
internal fun resampleSplash(wav: ByteArray): ShortArray {
    val bytes = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
    check(wav.size >= 44 && bytes.getInt(0) == 0x46464952 && bytes.getInt(8) == 0x45564157)
    var sampleRate = 0
    var source: ShortArray? = null
    bytes.position(12)
    while (bytes.remaining() >= 8 && source == null) {
        val chunk = bytes.int
        val size = bytes.int
        val start = bytes.position()
        check(size in 0..bytes.remaining())
        when (chunk) {
            0x20746d66 -> {
                check(size >= 16 && bytes.short.toInt() == 1 && bytes.short.toInt() == CHANNELS)
                sampleRate = bytes.int
                check(sampleRate > 0 && bytes.getShort(start + 14).toInt() == 16)
            }
            0x61746164 -> {
                check(size >= CHANNELS * Short.SIZE_BYTES && size % (CHANNELS * Short.SIZE_BYTES) == 0)
                source = ShortArray(size / Short.SIZE_BYTES).also { bytes.asShortBuffer().get(it) }
            }
        }
        if (source == null) bytes.position(start + size + size % 2)
    }
    check(sampleRate > 0)
    val pcm = checkNotNull(source)
    val sourceFrames = pcm.size / CHANNELS
    val outputFrames = (sourceFrames.toLong() * OUTPUT_RATE / sampleRate).toInt()
    return ShortArray(outputFrames * CHANNELS) { index ->
        val frame = index / CHANNELS
        val channel = index % CHANNELS
        val position = frame.toLong() * sampleRate
        val previous = (position / OUTPUT_RATE).toInt()
        val next = minOf(previous + 1, sourceFrames - 1)
        val fraction = (position % OUTPUT_RATE).toFloat() / OUTPUT_RATE
        val start = pcm[previous * CHANNELS + channel]
        (start + (pcm[next * CHANNELS + channel] - start) * fraction).roundToInt().toShort()
    }
}
