package com.azavern.aviplayer.utils

import java.time.Instant
import java.time.DateTimeException
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

object PlaylistExpiry {
    private val input = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT)
    private val display = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm z", Locale.forLanguageTag("id-ID"))
    private val preview = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"))

    fun preset(days: Int, now: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(now).atZone(zone).plusDays(days.toLong()).toInstant().toEpochMilli()

    fun parse(text: String, zone: ZoneId = ZoneId.systemDefault()): Long? = try {
        val local = LocalDateTime.parse(text, input)
        // A missing local time during a DST jump is invalid, rather than silently shifted.
        timestamp(local, zone)
    } catch (_: DateTimeParseException) { null }

    fun custom(year: Int, month: Int, day: Int, hour: Int, minute: Int, zone: ZoneId = ZoneId.systemDefault()): Long? = try {
        timestamp(LocalDateTime.of(year, month, day, hour, minute), zone)
    } catch (_: DateTimeException) { null }

    private fun timestamp(local: LocalDateTime, zone: ZoneId): Long? =
        zone.rules.getValidOffsets(local).firstOrNull()?.let { local.toInstant(it).toEpochMilli() }

    fun customFields(timestamp: Long? = null, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
        Instant.ofEpochMilli(timestamp ?: preset(1, now, zone)).atZone(zone).toLocalDateTime().withSecond(0).withNano(0)

    fun preview(timestamp: Long): String = preview.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))

    fun inputText(timestamp: Long): String = input.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))
    fun display(timestamp: Long): String = display.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))
}
