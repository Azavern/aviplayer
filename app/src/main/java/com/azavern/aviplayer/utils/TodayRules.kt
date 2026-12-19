package com.azavern.aviplayer.utils

import com.azavern.aviplayer.data.model.VideoItem
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TodayRules {
    fun videos(videos: List<VideoItem>, day: LocalDate, zone: ZoneId): List<VideoItem> {
        val start = day.atStartOfDay(zone).toEpochSecond()
        val end = day.plusDays(1).atStartOfDay(zone).toEpochSecond()
        return videos.filter { it.mediaStoreId > 0 && it.dateAdded > 0 && it.dateAdded >= start && it.dateAdded < end }
            .sortedWith(compareBy<VideoItem> { it.dateAdded }.thenBy { it.mediaStoreId })
            .distinctBy { it.mediaStoreId }.distinctBy { it.path }
    }
    fun canRecreate(videos: List<VideoItem>, seen: Set<Long>, deletedAt: Long): Boolean =
        videos.isNotEmpty() && (deletedAt == 0L || videos.any { it.mediaStoreId !in seen && it.dateAdded >= deletedAt / 1000 })

    fun completed(position: Long, duration: Long, ended: Boolean): Boolean =
        ended || (duration > 0 && position >= if (duration <= 3_000) duration else duration - 3_000)

    fun copyName(day: String, names: Set<String>): String {
        val locale = Locale.forLanguageTag("id-ID")
        val base = LocalDate.parse(day).format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale))
            .replaceFirstChar { it.titlecase(locale) }
        val used = names.map { it.lowercase(Locale.ROOT) }.toSet()
        var name = base
        var suffix = 2
        while (name.lowercase(Locale.ROOT) in used) name = "$base (${suffix++})"
        return name
    }
}
