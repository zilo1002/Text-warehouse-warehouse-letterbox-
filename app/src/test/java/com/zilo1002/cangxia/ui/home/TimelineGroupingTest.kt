package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineGroupingTest {
    private val zone = ZoneId.of("Asia/Shanghai")

    @Test
    fun yearMonthAndDayLevelsGroupAndSortNewestFirst() {
        val notes = listOf(
            Note(id = 1, createdAt = Instant.parse("2025-02-01T02:00:00Z").toEpochMilli()),
            Note(id = 2, createdAt = Instant.parse("2025-01-10T02:00:00Z").toEpochMilli()),
            Note(id = 3, createdAt = Instant.parse("2024-02-01T02:00:00Z").toEpochMilli()),
        )

        val years = timelineGroups(notes, TimelineGranularity.YEAR, zone, Locale.SIMPLIFIED_CHINESE)
        assertEquals(listOf("2025年", "2024年"), years.map { it.label })
        assertEquals(listOf(1L, 2L), years.first().notes.map { it.id })

        val months = timelineGroups(notes, TimelineGranularity.MONTH, zone, Locale.SIMPLIFIED_CHINESE)
        assertEquals(listOf("2025年2月", "2025年1月", "2024年2月"), months.map { it.label })

        val days = timelineGroups(notes, TimelineGranularity.DAY, zone, Locale.SIMPLIFIED_CHINESE)
        assertEquals(listOf("2025年2月1日", "2025年1月10日", "2024年2月1日"), days.map { it.label })

        // Labels follow the UI language.
        assertEquals(listOf("Feb 1, 2025", "Jan 10, 2025", "Feb 1, 2024"), timelineGroups(notes, TimelineGranularity.DAY, zone, Locale.ENGLISH).map { it.label })
        assertEquals(listOf("February 2025", "January 2025", "February 2024"), timelineGroups(notes, TimelineGranularity.MONTH, zone, Locale.ENGLISH).map { it.label })
        assertEquals(listOf("2025년 2월 1일", "2025년 1월 10일", "2024년 2월 1일"), timelineGroups(notes, TimelineGranularity.DAY, zone, Locale.KOREAN).map { it.label })
        assertEquals(listOf("2025年2月1日", "2025年1月10日", "2024年2月1日"), timelineGroups(notes, TimelineGranularity.DAY, zone, Locale.JAPANESE).map { it.label })
    }
}
