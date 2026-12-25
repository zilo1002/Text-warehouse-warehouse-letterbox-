package com.zilo1002.cangxia.util

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoteDateTimeTest {
    @Test
    fun appliesEnteredTimeWithoutChangingSelectedLocalDate() {
        val zone = ZoneId.of("Asia/Shanghai")
        val base = LocalDateTime.of(2026, 11, 24, 8, 7).atZone(zone).toInstant().toEpochMilli()
        val updated = applyClockTime("23:45", base, zone)!!
        assertEquals(LocalDateTime.of(2026, 11, 24, 23, 45), Instant.ofEpochMilli(updated).atZone(zone).toLocalDateTime())
    }

    @Test
    fun appliesSecondsAndKeepsThem() {
        // 2.5.5.8: the recorded time is precise to the second; the stored value keeps the seconds.
        val zone = ZoneId.of("Asia/Shanghai")
        val base = LocalDateTime.of(2026, 11, 24, 8, 7, 59).atZone(zone).toInstant().toEpochMilli()
        val updated = applyClockTime("23:45:37", base, zone)!!
        assertEquals(LocalDateTime.of(2026, 11, 24, 23, 45, 37), Instant.ofEpochMilli(updated).atZone(zone).toLocalDateTime())
        // The legacy HH:mm shape still parses, with 00 seconds.
        assertEquals(LocalDateTime.of(2026, 11, 24, 23, 45, 0), Instant.ofEpochMilli(applyClockTime("23:45", base, zone)!!).atZone(zone).toLocalDateTime())
        assertEquals(Triple(9, 30, 15), parseClockTime("09:30:15"))
        assertEquals(Triple(9, 30, 0), parseClockTime("09:30"))
        assertEquals("09:30:15", clockTimeText(LocalDateTime.of(2026, 1, 1, 9, 30, 15).atZone(zone).toInstant().toEpochMilli(), zone))
    }

    @Test
    fun rejectsMalformedOrOutOfRangeTime() {
        val zone = ZoneId.of("UTC")
        listOf("24:00", "12:60", "9:30", "noon", "", "23:45:60", "23:45:5", "23:45:075", "12:34:56:78").forEach { assertNull(applyClockTime(it, 0L, zone)) }
    }
}
