package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note
import java.time.Instant
import java.time.ZoneId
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

        val years = timelineGroups(notes, TimelineGranularity.YEAR, zone)
        assertEquals(listOf("2025年", "2024年"), years.map { it.label })
        assertEquals(listOf(1L, 2L), years.first().notes.map { it.id })

        val months = timelineGroups(notes, TimelineGranularity.MONTH, zone)
        assertEquals(listOf("2025年2月", "2025年1月", "2024年2月"), months.map { it.label })

        val days = timelineGroups(notes, TimelineGranularity.DAY, zone)
        assertEquals(listOf("2025年2月1日", "2025年1月10日", "2024年2月1日"), days.map { it.label })
    }
}
