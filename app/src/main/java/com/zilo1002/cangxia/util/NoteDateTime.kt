package com.zilo1002.cangxia.util

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Apply a user-entered 24-hour HH:mm time to a saved/local note timestamp. */
fun applyClockTime(value: String, baseMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long? {
    val match = Regex("^(?:[01]\\d|2[0-3]):[0-5]\\d$").matchEntire(value.trim()) ?: return null
    val time = runCatching { LocalTime.parse(match.value, DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)) }
        .getOrNull() ?: return null
    return Instant.ofEpochMilli(baseMillis).atZone(zone).toLocalDate()
        .atTime(time).atZone(zone).toInstant().toEpochMilli()
}
