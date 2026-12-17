package com.azavern.aviplayer.player.core

import androidx.annotation.OptIn
import androidx.media3.common.text.Cue
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.text.CuesWithTiming
import java.util.TreeMap

data class SubtitleFrame(val cues: List<Cue>, val nextChangeMs: Long?)

@OptIn(UnstableApi::class)
class SubtitleTimeline internal constructor(entries: List<CuesWithTiming>) {
    private data class Change(val start: MutableList<Int> = mutableListOf(), val end: MutableList<Int> = mutableListOf())
    private data class Keyframe(val timeUs: Long, val cues: List<Cue>)

    private val frames: List<Keyframe> = buildList {
        val changes = TreeMap<Long, Change>()
        for ((index, entry) in entries.withIndex()) {
            changes.getOrPut(entry.startTimeUs) { Change() }.start.add(index)
            changes.getOrPut(entry.endTimeUs) { Change() }.end.add(index)
        }
        val active = linkedSetOf<Int>()
        for ((timeUs, change) in changes) {
            change.end.forEach { active.remove(it) }
            active.addAll(change.start)
            val cues = active.asSequence().flatMap { entries[it].cues }.take(8).toList()
            if (lastOrNull()?.cues != cues) add(Keyframe(timeUs, cues))
        }
    }

    fun frameAt(positionMs: Long): SubtitleFrame {
        val index = frames.binarySearchBy(positionMs * 1_000, selector = Keyframe::timeUs)
        val current = if (index >= 0) index else -index - 2
        val nextUs = frames.getOrNull(current + 1)?.timeUs
        return SubtitleFrame(frames.getOrNull(current)?.cues.orEmpty(), nextUs?.let { (it + 999) / 1_000 })
    }
}
