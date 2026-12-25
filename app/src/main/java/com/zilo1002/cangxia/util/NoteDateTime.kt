package com.zilo1002.cangxia.util

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 2.5.5.8: a note's recorded time can be precise to the second. The picker and the manual box
 * accept HH:mm:ss; the legacy HH:mm shape still parses, with the seconds taken as 00. The
 * stored value keeps its seconds — only the reading-mode display truncates to minutes.
 */
fun parseClockTime(value: String): Triple<Int, Int, Int>? {
    val match = Regex("^([01]\\d|2[0-3]):([0-5]\\d)(?::([0-5]\\d))?$").matchEntire(value.trim()) ?: return null
    return Triple(
        match.groupValues[1].toInt(),
        match.groupValues[2].toInt(),
        match.groupValues[3].ifEmpty { "0" }.toInt(),
    )
}

/** Apply a user-entered 24-hour HH:mm(:ss) time to a saved/local note timestamp. */
fun applyClockTime(value: String, baseMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long? {
    val (hour, minute, second) = parseClockTime(value) ?: return null
    val time = runCatching { LocalTime.of(hour, minute, second) }
        .getOrNull() ?: return null
    return Instant.ofEpochMilli(baseMillis).atZone(zone).toLocalDate()
        .atTime(time).atZone(zone).toInstant().toEpochMilli()
}

/** The HH:mm:ss text the time picker starts from (and the manual box shows). */
fun clockTimeText(millis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zone).toLocalTime()
        .format(DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT))
