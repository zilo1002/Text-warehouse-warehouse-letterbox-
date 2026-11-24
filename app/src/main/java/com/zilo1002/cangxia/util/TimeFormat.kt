package com.zilo1002.cangxia.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val zone: ZoneId get() = ZoneId.systemDefault()

fun LocalDate.toDayStartMillis(): Long =
    atStartOfDay(zone).toInstant().toEpochMilli()

fun LocalDate.toDayEndMillis(): Long =
    plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

fun millisToLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

/** "2026年11月25日" */
fun formatDate(millis: Long): String =
    millisToLocalDate(millis).format(DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA))

/** "2026年11月25日 02:05" */
fun formatDateTime(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(zone)
        .format(DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm", Locale.CHINA))

/** "2026年11月" */
fun formatYearMonth(year: Int, month: Int): String =
    "%d年%d月".format(year, month)

/** "2026-11-25" — the key Room uses for days-with-notes. */
fun formatDayKey(millis: Long): String =
    millisToLocalDate(millis).format(DateTimeFormatter.ISO_LOCAL_DATE)
