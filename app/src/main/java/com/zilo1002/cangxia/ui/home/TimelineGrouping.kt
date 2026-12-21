package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import com.zilo1002.cangxia.util.DateStyle
import com.zilo1002.cangxia.util.datePattern
import com.zilo1002.cangxia.util.formatAs

internal enum class TimelineGranularity(@androidx.annotation.StringRes val labelRes: Int) {
    YEAR(com.zilo1002.cangxia.R.string.timeline_by_year),
    MONTH(com.zilo1002.cangxia.R.string.timeline_by_month),
    DAY(com.zilo1002.cangxia.R.string.timeline_by_day);

    companion object {
        fun of(key: String?): TimelineGranularity = entries.firstOrNull { it.name == key } ?: DAY
    }
}

internal data class TimelineGroup(val key: String, val label: String, val notes: List<Note>)

/** Persisted timeline granularity (2.5.1.1): same SharedPreferences home as the other home choices. */
internal class TimelineGranularityPreference(private val prefs: android.content.SharedPreferences) {
    fun get(): TimelineGranularity = TimelineGranularity.of(prefs.getString(KEY, null))
    fun remember(granularity: TimelineGranularity) { prefs.edit().putString(KEY, granularity.name).apply() }
    companion object { const val KEY = "timeline_granularity" }
}

private fun relativeLabels(locale: Locale): Array<String> = when (locale.language) {
    "zh" -> arrayOf("今天", "昨天", "今年", "去年")
    "ja" -> arrayOf("今日", "昨日", "今年", "昨年")
    "ko" -> arrayOf("오늘", "어제", "올해", "작년")
    else -> arrayOf("Today", "Yesterday", "This year", "Last year")
}

/**
 * 2.5.1.1 group labels, all pure and driven by the injected [today] (never a hard-coded year):
 * day -> 今天 / 昨天 / date (month-day within today's year, full date across years);
 * month -> month only (1月…12月);
 * year -> 今年 / 去年 / older years as full or short year per [shortYear] (the 时间显示 preference).
 */
internal fun timelineGroupLabel(
    granularity: TimelineGranularity,
    date: LocalDate,
    today: LocalDate,
    locale: Locale,
    shortYear: Boolean,
): String {
    val rel = relativeLabels(locale)
    return when (granularity) {
        TimelineGranularity.DAY -> when (date) {
            today -> rel[0]
            today.minusDays(1) -> rel[1]
            else -> if (date.year == today.year) date.formatAs(DateStyle.MONTH_DAY, locale)
            else date.formatAs(DateStyle.DATE, locale)
        }
        TimelineGranularity.MONTH -> if (locale.language in setOf("zh", "ja")) "${date.monthValue}月"
        else if (locale.language == "ko") "${date.monthValue}월"
        else date.month.getDisplayName(TextStyle.SHORT, locale)
        TimelineGranularity.YEAR -> when (date.year) {
            today.year -> rel[2]
            today.year - 1 -> rel[3]
            else -> {
                val pattern = datePattern(DateStyle.YEAR, locale).let { if (shortYear) it.replace("yyyy", "yy") else it }
                date.format(DateTimeFormatter.ofPattern(pattern, locale))
            }
        }
    }
}

/** Group saved records by their immutable creation date at the chosen level. */
internal fun timelineGroups(
    notes: List<Note>,
    granularity: TimelineGranularity,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
    today: LocalDate = LocalDate.now(zone),
    shortYear: Boolean = false,
): List<TimelineGroup> {
    val grouped = notes.groupBy { note ->
        Instant.ofEpochMilli(note.createdAt).atZone(zone).toLocalDate().let { date ->
            when (granularity) {
                TimelineGranularity.YEAR -> date.year.toString().padStart(4, '0')
                TimelineGranularity.MONTH -> YearMonth.from(date).toString()
                TimelineGranularity.DAY -> date.toString()
            }
        }
    }
    return grouped.entries.sortedByDescending { it.key }.map { (key, items) ->
        val firstDate = Instant.ofEpochMilli(items.maxOf { it.createdAt }).atZone(zone).toLocalDate()
        TimelineGroup(key, timelineGroupLabel(granularity, firstDate, today, locale, shortYear), items.sortedByDescending { it.createdAt })
    }
}
