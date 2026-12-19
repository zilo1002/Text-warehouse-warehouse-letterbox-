package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.4.0 定时护眼: the scheduled window, including overnight wraps, unit-tested without a clock. */
class EyeScheduleTest {
    @Test fun minuteOfDayClamps() {
        assertEquals(0, EyeSchedule.minuteOfDay(0, 0))
        assertEquals(1260, EyeSchedule.minuteOfDay(21, 0))
        assertEquals(1439, EyeSchedule.minuteOfDay(24, 90))
        assertEquals(0, EyeSchedule.minuteOfDay(-1, -5))
    }

    @Test fun daytimeWindow() {
        assertTrue(EyeSchedule.shouldBeOn(10 * 60, true, 9 * 60, 17 * 60))
        assertTrue(EyeSchedule.shouldBeOn(9 * 60, true, 9 * 60, 17 * 60))
        assertFalse(EyeSchedule.shouldBeOn(17 * 60, true, 9 * 60, 17 * 60))
        assertFalse(EyeSchedule.shouldBeOn(8 * 60, true, 9 * 60, 17 * 60))
    }

    @Test fun overnightWindowWrapsMidnight() {
        // 21:00-07:00.
        assertTrue(EyeSchedule.shouldBeOn(21 * 60, true, 1260, 420))
        assertTrue(EyeSchedule.shouldBeOn(23 * 60 + 59, true, 1260, 420))
        assertTrue(EyeSchedule.shouldBeOn(0, true, 1260, 420))
        assertTrue(EyeSchedule.shouldBeOn(6 * 60 + 59, true, 1260, 420))
        assertFalse(EyeSchedule.shouldBeOn(7 * 60, true, 1260, 420))
        assertFalse(EyeSchedule.shouldBeOn(12 * 60, true, 1260, 420))
    }

    @Test fun disabledAndEmptyWindowsAreNeverOn() {
        assertFalse(EyeSchedule.shouldBeOn(22 * 60, false, 1260, 420))
        assertFalse(EyeSchedule.shouldBeOn(10 * 60, true, 600, 600))
    }
}
