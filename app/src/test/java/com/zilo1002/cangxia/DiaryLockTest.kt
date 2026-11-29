package com.zilo1002.cangxia

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiaryLockTest {
    @Test
    fun disabledLockNeverRelocks() {
        assertFalse(diaryShouldRelock(lockEnabled = false, backgroundedAtMs = 0L, nowMs = 10 * DIARY_RELOCK_GRACE_MS))
    }

    @Test
    fun shortTripAwayStaysUnlocked() {
        assertFalse(diaryShouldRelock(true, backgroundedAtMs = 1_000L, nowMs = 1_000L + DIARY_RELOCK_GRACE_MS - 1))
    }

    @Test
    fun longTripAwayRelocks() {
        assertTrue(diaryShouldRelock(true, backgroundedAtMs = 1_000L, nowMs = 1_000L + DIARY_RELOCK_GRACE_MS))
    }

    @Test
    fun neverBackgroundedDoesNotRelock() {
        assertFalse(diaryShouldRelock(true, backgroundedAtMs = null, nowMs = 5_000L))
    }

    @Test
    fun graceIsBetweenOneAndTwoMinutes() {
        assertTrue(DIARY_RELOCK_GRACE_MS in 60_000L..120_000L)
    }
}
