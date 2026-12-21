package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

/** 2.5.1.1: timeline groups — 今天/昨天 relative day labels, 月 = month only, 年 = 今年/去年/older year (short or full). */
class TimelineGroupingTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val today = LocalDate.of(2025, 2, 20)

    private fun note(id: Long, date: String) =
        Note(id = id, createdAt = Instant.parse("${date}T02:00:00Z").toEpochMilli())

    private val notes = listOf(
        note(1, "2025-02-20"),
        note(2, "2025-02-19"),
        note(3, "2025-02-01"),
        note(4, "2025-01-10"),
        note(5, "2024-02-01"),
        note(6, "2023-05-01"),
    )

    @Test
    fun dayLabelsAreRelativeThenMonthDayThenFullDate() {
        val days = timelineGroups(notes, TimelineGranularity.DAY, zone, Locale.SIMPLIFIED_CHINESE, today)
        assertEquals(listOf("今天", "昨天", "2月1日", "1月10日", "2024年2月1日", "2023年5月1日"), days.map { it.label })
        assertEquals(listOf(1L), days[0].notes.map { it.id })
        assertEquals(listOf(2L), days[1].notes.map { it.id })
    }

    @Test
    fun monthLabelsShowOnlyTheMonth() {
        val months = timelineGroups(notes, TimelineGranularity.MONTH, zone, Locale.SIMPLIFIED_CHINESE, today)
        assertEquals(listOf("2月", "1月", "2月", "5月"), months.map { it.label })
        // Same month groups its days together, newest first.
        assertEquals(listOf(1L, 2L, 3L), months.first().notes.map { it.id })
    }

    @Test
    fun yearLabelsFollowTheShortYearPreference() {
        val full = timelineGroups(notes, TimelineGranularity.YEAR, zone, Locale.SIMPLIFIED_CHINESE, today, shortYear = false)
        assertEquals(listOf("今年", "去年", "2023年"), full.map { it.label })
        assertEquals(listOf(1L, 2L, 3L, 4L), full.first().notes.map { it.id })

        val short = timelineGroups(notes, TimelineGranularity.YEAR, zone, Locale.SIMPLIFIED_CHINESE, today, shortYear = true)
        assertEquals(listOf("今年", "去年", "23年"), short.map { it.label })

        // With today in 2027 neither 2025 nor the 2024 note is 今年/去年, so both take the numeric form: 2024年 / 24年.
        val later = LocalDate.of(2027, 1, 1)
        assertEquals(
            listOf("2025年", "2024年", "2023年"),
            timelineGroups(notes, TimelineGranularity.YEAR, zone, Locale.SIMPLIFIED_CHINESE, later, shortYear = false).map { it.label },
        )
        assertEquals(
            listOf("25年", "24年", "23年"),
            timelineGroups(notes, TimelineGranularity.YEAR, zone, Locale.SIMPLIFIED_CHINESE, later, shortYear = true).map { it.label },
        )
    }

    @Test
    fun labelsFollowTheUiLanguage() {
        assertEquals(
            listOf("Today", "Yesterday", "Feb 1", "Jan 10", "Feb 1, 2024", "May 1, 2023"),
            timelineGroups(notes, TimelineGranularity.DAY, zone, Locale.ENGLISH, today).map { it.label },
        )
        assertEquals(
            listOf("Feb", "Jan", "Feb", "May"),
            timelineGroups(notes, TimelineGranularity.MONTH, zone, Locale.ENGLISH, today).map { it.label },
        )
        assertEquals(
            listOf("This year", "Last year", "2023"),
            timelineGroups(notes, TimelineGranularity.YEAR, zone, Locale.ENGLISH, today).map { it.label },
        )
        assertEquals(
            listOf("This year", "Last year", "23"),
            timelineGroups(notes, TimelineGranularity.YEAR, zone, Locale.ENGLISH, today, shortYear = true).map { it.label },
        )
        assertEquals(
            listOf("오늘", "어제", "2월 1일", "1월 10일", "2024년 2월 1일", "2023년 5월 1일"),
            timelineGroups(notes, TimelineGranularity.DAY, zone, Locale.KOREAN, today).map { it.label },
        )
        assertEquals(
            listOf("今日", "昨日", "2月1日", "1月10日", "2024年2月1日", "2023年5月1日"),
            timelineGroups(notes, TimelineGranularity.DAY, zone, Locale.JAPANESE, today).map { it.label },
        )
    }
}
