package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import com.zilo1002.cangxia.util.DateStyle
import com.zilo1002.cangxia.util.formatAs

internal enum class TimelineGranularity(@androidx.annotation.StringRes val labelRes: Int) {
    YEAR(com.zilo1002.cangxia.R.string.timeline_by_year),
    MONTH(com.zilo1002.cangxia.R.string.timeline_by_month),
    DAY(com.zilo1002.cangxia.R.string.timeline_by_day),
}

internal data class TimelineGroup(val key: String, val label: String, val notes: List<Note>)

/** Group saved records by their immutable creation date at the chosen level. */
internal fun timelineGroups(
    notes: List<Note>,
    granularity: TimelineGranularity,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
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
        val label = when (granularity) {
            TimelineGranularity.YEAR -> firstDate.formatAs(DateStyle.YEAR, locale)
            TimelineGranularity.MONTH -> firstDate.formatAs(DateStyle.YEAR_MONTH, locale)
            TimelineGranularity.DAY -> firstDate.formatAs(DateStyle.DATE, locale)
        }
        TimelineGroup(key, label, items.sortedByDescending { it.createdAt })
    }
}
