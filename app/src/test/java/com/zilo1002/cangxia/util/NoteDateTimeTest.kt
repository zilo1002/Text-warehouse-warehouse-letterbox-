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
    fun rejectsMalformedOrOutOfRangeTime() {
        val zone = ZoneId.of("UTC")
        listOf("24:00", "12:60", "9:30", "noon", "").forEach { assertNull(applyClockTime(it, 0L, zone)) }
    }
}
