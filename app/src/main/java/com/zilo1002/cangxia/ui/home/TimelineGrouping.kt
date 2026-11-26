package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal enum class TimelineGranularity(val label: String) {
    YEAR("年"), MONTH("月"), DAY("日")
}

internal data class TimelineGroup(val key: String, val label: String, val notes: List<Note>)

/** Group saved records by their immutable creation date at the chosen level. */
internal fun timelineGroups(
    notes: List<Note>,
    granularity: TimelineGranularity,
    zone: ZoneId = ZoneId.systemDefault(),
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
            TimelineGranularity.YEAR -> firstDate.format(DateTimeFormatter.ofPattern("yyyy年"))
            TimelineGranularity.MONTH -> firstDate.format(DateTimeFormatter.ofPattern("yyyy年M月"))
            TimelineGranularity.DAY -> firstDate.format(DateTimeFormatter.ofPattern("yyyy年M月d日"))
        }
        TimelineGroup(key, label, items.sortedByDescending { it.createdAt })
    }
}
