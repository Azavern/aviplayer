package com.azavern.aviplayer.player.core

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.SubtitleParser.OutputOptions
import androidx.media3.extractor.text.subrip.SubripParser
import androidx.media3.extractor.text.webvtt.WebvttParser
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

internal enum class SubtitleFormat { SRT, VTT }

internal class InvalidSubtitleFile : IllegalArgumentException()

private const val MAX_CUE_COUNT = 5_000
private const val MAX_RENDER_TEXT = 4_000_000L
private val blockSeparator = Regex("\n[ \t]*\n(?:[ \t]*\n)*")
private val srtTime = "(?:[0-9]{1,3}:)?[0-5][0-9]:[0-5][0-9],[0-9]{3}"
private val vttTime = "(?:[0-9]{2,3}:)?[0-5][0-9]:[0-5][0-9]\\.[0-9]{3}"
private val srtTiming = Regex("($srtTime)[ \t]+-->[ \t]+($srtTime)")
private val vttTiming = Regex("($vttTime)[ \t]+-->[ \t]+($vttTime)(?:[ \t]+[^\\n]*)?")
private val subripIndex = Regex("[0-9]+")
private val vttHeader = Regex("WEBVTT(?:[ \t].*)?")

@OptIn(UnstableApi::class)
internal object ExternalSubtitleParser {
    fun parse(bytes: ByteArray, format: SubtitleFormat): SubtitleTimeline {
        val text = try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: CharacterCodingException) {
            throw InvalidSubtitleFile()
        }
        val normalized = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
            .lineSequence().joinToString("\n") { if (it.isBlank()) "" else it }.trim('\n')
        val expectedCueCount = validateCueBlocks(normalized, format)

        val parser = when (format) {
            SubtitleFormat.SRT -> SubripParser()
            SubtitleFormat.VTT -> WebvttParser()
        }
        var renderTextLength = 0L
        val cues = buildList {
            parser.parse(normalized.toByteArray(Charsets.UTF_8), OutputOptions.allCues()) { result ->
                val visible = result.cues.filter { it.text?.isNotBlank() == true }
                if (visible.isNotEmpty() && result.endTimeUs > result.startTimeUs) {
                    renderTextLength += visible.sumOf { it.text?.length ?: 0 }
                    if (renderTextLength > MAX_RENDER_TEXT) throw InvalidSubtitleFile()
                    add(CuesWithTiming(visible, result.startTimeUs, result.durationUs))
                }
            }
        }
        if (cues.isEmpty() || (format == SubtitleFormat.SRT && cues.size != expectedCueCount)) {
            throw InvalidSubtitleFile()
        }
        return SubtitleTimeline(cues)
    }

    private fun validateCueBlocks(text: String, format: SubtitleFormat): Int {
        if ('\u0000' in text || text.isBlank()) throw InvalidSubtitleFile()
        val blocks = blockSeparator.split(text)
        if (format == SubtitleFormat.VTT && !vttHeader.matches(blocks[0].lineSequence().first())) {
            throw InvalidSubtitleFile()
        }
        val body = if (format == SubtitleFormat.VTT) blocks.drop(1) else blocks
        var count = 0
        for (block in body) {
            val lines = block.lines()
            val first = lines[0].trim()
            if (format == SubtitleFormat.VTT &&
                (first == "STYLE" || first == "REGION" || first == "NOTE" ||
                    first.startsWith("NOTE ") || first.startsWith("NOTE\t"))
            ) continue
            val match = when (format) {
                SubtitleFormat.SRT -> {
                    if (!subripIndex.matches(first) || first.toIntOrNull() == null) throw InvalidSubtitleFile()
                    srtTiming.matchEntire(lines.getOrNull(1)?.trim().orEmpty())
                }
                SubtitleFormat.VTT -> vttTiming.matchEntire(first)
                    ?: vttTiming.matchEntire(lines.getOrNull(1)?.trim().orEmpty())
            } ?: throw InvalidSubtitleFile()
            val timingIndex = if (format == SubtitleFormat.VTT && vttTiming.matches(first)) 0 else 1
            if (lines.drop(timingIndex + 1).none { it.isNotBlank() } ||
                timestampMs(match.groupValues[2]) <= timestampMs(match.groupValues[1])
            ) throw InvalidSubtitleFile()
            count++
            if (count > MAX_CUE_COUNT) throw InvalidSubtitleFile()
        }
        if (count == 0) throw InvalidSubtitleFile()
        return count
    }

    private fun timestampMs(value: String): Long {
        val clock = value.dropLast(4).split(':').fold(0L) { total, part -> total * 60 + part.toLong() }
        return clock * 1_000 + value.takeLast(3).toInt()
    }
}
