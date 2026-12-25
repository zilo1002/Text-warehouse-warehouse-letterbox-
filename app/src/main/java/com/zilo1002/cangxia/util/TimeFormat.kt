package com.zilo1002.cangxia.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

private val zone: ZoneId get() = ZoneId.systemDefault()

fun LocalDate.toDayStartMillis(): Long =
    atStartOfDay(zone).toInstant().toEpochMilli()

fun LocalDate.toDayEndMillis(): Long =
    plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

fun millisToLocalDate(millis: Long): LocalDate =
    Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

/** Date shapes the UI shows. Patterns follow the UI language (see [datePattern]). */
enum class DateStyle { YEAR, YEAR_MONTH, DATE, DATE_TIME, MONTH_DAY }

/**
 * Locale-aware patterns for the five UI languages; any other language uses the English shapes.
 * 中文 / 日本語 "2026年11月25日", 한국어 "2026년 11월 25일", English "Nov 25, 2026". Pure, unit-tested.
 */
fun datePattern(style: DateStyle, locale: Locale): String = when (locale.language) {
    "zh", "ja" -> when (style) {
        DateStyle.YEAR -> "yyyy年"
        DateStyle.YEAR_MONTH -> "yyyy年M月"
        DateStyle.DATE -> "yyyy年M月d日"
        DateStyle.DATE_TIME -> "yyyy年M月d日 HH:mm"
        DateStyle.MONTH_DAY -> "M月d日"
    }
    "ko" -> when (style) {
        DateStyle.YEAR -> "yyyy년"
        DateStyle.YEAR_MONTH -> "yyyy년 M월"
        DateStyle.DATE -> "yyyy년 M월 d일"
        DateStyle.DATE_TIME -> "yyyy년 M월 d일 HH:mm"
        DateStyle.MONTH_DAY -> "M월 d일"
    }
    else -> when (style) {
        DateStyle.YEAR -> "yyyy"
        DateStyle.YEAR_MONTH -> "MMMM yyyy"
        DateStyle.DATE -> "MMM d, yyyy"
        DateStyle.DATE_TIME -> "MMM d, yyyy HH:mm"
        DateStyle.MONTH_DAY -> "MMM d"
    }
}

fun formatterFor(style: DateStyle, locale: Locale = Locale.getDefault()): DateTimeFormatter =
    DateTimeFormatter.ofPattern(datePattern(style, locale), locale)

/**
 * 2.3.0 时间显示: how note dates and times are written (主题 settings). [NoteDateStyle.AUTO] is the language's own
 * shape (above); the others are fixed: 2000.10.10 / 2000年10月10日 / 2000/10/10. [hour12] writes 上午 11:20 / 11:20 AM.
 */
enum class NoteDateStyle(val key: String, val pattern: String?) {
    AUTO("auto", null), DOT("dot", "yyyy.MM.dd"), CJK("cjk", "yyyy年M月d日"), SLASH("slash", "yyyy/MM/dd");
    companion object { fun of(key: String?): NoteDateStyle = entries.firstOrNull { it.key == key } ?: AUTO }
}

object NoteTimeFormat {
    const val PREFS = "cangxia_preferences"
    const val KEY_STYLE = "note_date_style"
    const val KEY_12H = "note_time_12h"
    const val KEY_SHORT_YEAR = "note_date_short_year"
    var style by androidx.compose.runtime.mutableStateOf(NoteDateStyle.AUTO)
    var hour12 by androidx.compose.runtime.mutableStateOf(false)
    /** 2.5.1.1: year group labels may use the short year (「24年」) instead of the full year. */
    var shortYear by androidx.compose.runtime.mutableStateOf(false)

    fun load(context: android.content.Context) {
        val prefs = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
        style = NoteDateStyle.of(prefs.getString(KEY_STYLE, null))
        hour12 = prefs.getBoolean(KEY_12H, false)
        shortYear = prefs.getBoolean(KEY_SHORT_YEAR, false)
    }

    fun set(context: android.content.Context, newStyle: NoteDateStyle = style, newHour12: Boolean = hour12, newShortYear: Boolean = shortYear) {
        style = newStyle; hour12 = newHour12; shortYear = newShortYear
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit()
            .putString(KEY_STYLE, newStyle.key).putBoolean(KEY_12H, newHour12).putBoolean(KEY_SHORT_YEAR, newShortYear).apply()
    }

    /** The date pattern for [style] in [locale]. */
    fun datePatternFor(style: NoteDateStyle, locale: Locale): String = style.pattern ?: datePattern(DateStyle.DATE, locale)

    /** The time pattern: 24-hour "HH:mm", or 12-hour with the language's 上午 / 下午 (AM / PM). */
    fun timePatternFor(hour12: Boolean, locale: Locale): String = when {
        !hour12 -> "HH:mm"
        locale.language in setOf("zh", "ja", "ko") -> "a h:mm"
        else -> "h:mm a"
    }

    /** 2.5.5.8: the same shapes with seconds, for the editor's time button and the note-info panel
     *  (reading mode itself stays at minutes — see [dateTime]). */
    fun timePatternForSeconds(hour12: Boolean, locale: Locale): String = when {
        !hour12 -> "HH:mm:ss"
        locale.language in setOf("zh", "ja", "ko") -> "a h:mm:ss"
        else -> "h:mm:ss a"
    }

    fun date(millis: Long, locale: Locale, style: NoteDateStyle = this.style): String =
        millisToLocalDate(millis).format(DateTimeFormatter.ofPattern(datePatternFor(style, locale), locale))

    fun dateTime(millis: Long, locale: Locale, style: NoteDateStyle = this.style, hour12: Boolean = this.hour12): String {
        val pattern = if (style == NoteDateStyle.AUTO && !hour12) datePattern(DateStyle.DATE_TIME, locale)
            else datePatternFor(style, locale) + " " + timePatternFor(hour12, locale)
        return Instant.ofEpochMilli(millis).atZone(zone).format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    /** 2.5.5.8: date + time to the second, for the note-info panel. The stored seconds are shown
     *  as they are — never rounded — while [dateTime] (reading mode) truncates the display to HH:mm. */
    fun dateTimeSeconds(millis: Long, locale: Locale, style: NoteDateStyle = this.style, hour12: Boolean = this.hour12): String {
        val pattern = if (style == NoteDateStyle.AUTO && !hour12) datePattern(DateStyle.DATE_TIME, locale) + ":ss"
            else datePatternFor(style, locale) + " " + timePatternForSeconds(hour12, locale)
        return Instant.ofEpochMilli(millis).atZone(zone).format(DateTimeFormatter.ofPattern(pattern, locale))
    }
}

/** e.g. "2026年11月25日" / "Nov 25, 2026" (2.3.0: or the 时间显示 style chosen in 主题). */
fun formatDate(millis: Long, locale: Locale = Locale.getDefault()): String = NoteTimeFormat.date(millis, locale)

/** e.g. "2026年11月25日 02:05" / "Nov 25, 2026 02:05" (2.3.0: or the 时间显示 style and 12-hour clock chosen in 主题). */
fun formatDateTime(millis: Long, locale: Locale = Locale.getDefault()): String = NoteTimeFormat.dateTime(millis, locale)

/** 2.5.5.8: e.g. "2026年11月25日 02:05:37" — to the second, for the editor / note-info panel only. */
fun formatDateTimeSeconds(millis: Long, locale: Locale = Locale.getDefault()): String = NoteTimeFormat.dateTimeSeconds(millis, locale)

/** e.g. "2026年11月" / "November 2026" */
fun formatYearMonth(year: Int, month: Int, locale: Locale = Locale.getDefault()): String =
    LocalDate.of(year, month, 1).format(formatterFor(DateStyle.YEAR_MONTH, locale))

fun LocalDate.formatAs(style: DateStyle, locale: Locale = Locale.getDefault()): String =
    format(formatterFor(style, locale))

/** "2026-11-25" — the key Room uses for days-with-notes. */
fun formatDayKey(millis: Long): String =
    millisToLocalDate(millis).format(DateTimeFormatter.ISO_LOCAL_DATE)

/** Calendar column headers, Monday first: 一…日 / 月…日 / 월…일 / Mon…Sun. */
fun weekdayHeaders(locale: Locale = Locale.getDefault()): List<String> {
    val style = if (locale.language in setOf("zh", "ja", "ko")) java.time.format.TextStyle.NARROW else java.time.format.TextStyle.SHORT
    return java.time.DayOfWeek.values().map { it.getDisplayName(style, locale) }
}
