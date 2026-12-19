package com.azavern.aviplayer.utils

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

object PlaylistExpiry {
    private val input = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm").withResolverStyle(ResolverStyle.STRICT)
    private val display = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm z", Locale.forLanguageTag("id-ID"))

    fun preset(days: Int, now: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(now).atZone(zone).plusDays(days.toLong()).toInstant().toEpochMilli()

    fun parse(text: String, zone: ZoneId = ZoneId.systemDefault()): Long? = try {
        val local = LocalDateTime.parse(text, input)
        // A missing local time during a DST jump is invalid, rather than silently shifted.
        zone.rules.getValidOffsets(local).firstOrNull()?.let { local.toInstant(it).toEpochMilli() }
    } catch (_: DateTimeParseException) { null }

    fun inputText(timestamp: Long): String = input.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))
    fun display(timestamp: Long): String = display.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))
}
