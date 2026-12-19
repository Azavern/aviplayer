package com.azavern.aviplayer.audio

import kotlin.math.roundToInt

/** Constant-memory linear conversion to the mixer's stereo PCM16/44.1 kHz clock. */
internal class ResamplingPcmSource(
    private val source: PcmSource,
    private val rate: Int,
    private val channels: Int
) : PcmSource {
    private val input = ShortArray(4_096)
    private var count = 0
    private var cursor = 0
    private var primed = false
    private var ended = false
    private var nextExists = false
    private var phase = 0L
    private var left = 0
    private var right = 0
    private var nextLeft = 0
    private var nextRight = 0

    init { require(rate in 8_000..192_000 && channels in 1..2) }

    private fun frame(): Boolean {
        if (cursor >= count) {
            count = source.read(input)
            cursor = 0
            check(count in 0..input.size && count % channels == 0)
            if (count == 0) return false
        }
        nextLeft = input[cursor++].toInt()
        nextRight = if (channels == 1) nextLeft else input[cursor++].toInt()
        return true
    }

    override fun read(target: ShortArray): Int {
        require(target.size % CHANNELS == 0)
        if (!primed) {
            primed = true
            if (!frame()) { ended = true; return 0 }
            left = nextLeft
            right = nextRight
            nextExists = frame()
        }
        var written = 0
        while (written < target.size && !ended) {
            val fraction = phase.toFloat() / OUTPUT_RATE
            target[written++] = (left + (if (nextExists) nextLeft - left else 0) * fraction).roundToInt().toShort()
            target[written++] = (right + (if (nextExists) nextRight - right else 0) * fraction).roundToInt().toShort()
            phase += rate
            while (phase >= OUTPUT_RATE && !ended) {
                phase -= OUTPUT_RATE
                if (!nextExists) ended = true else {
                    left = nextLeft
                    right = nextRight
                    nextExists = frame()
                }
            }
        }
        return written
    }

    override fun rewind() {
        source.rewind()
        count = 0
        cursor = 0
        primed = false
        ended = false
        phase = 0L
    }

    override fun close() = source.close()
}
