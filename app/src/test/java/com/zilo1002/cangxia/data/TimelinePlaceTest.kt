package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.5.1.2: timeline weather/place source choice — manual wins, phone next, notes as fallback. */
class TimelinePlaceTest {
    private val manual = PhotoLocation(23.129, 113.264, "Guangzhou")
    private val device = PhotoLocation(22.543, 114.057, "Shenzhen")

    @Test
    fun hasManualNeedsManualSourceNameAndRealCoordinates() {
        assertTrue(TimelinePlaceChoice(TimelinePlaceSource.MANUAL, manual).hasManual)
        assertFalse(TimelinePlaceChoice(TimelinePlaceSource.DEVICE, manual).hasManual)
        assertFalse(TimelinePlaceChoice(TimelinePlaceSource.MANUAL, null).hasManual)
        assertFalse(TimelinePlaceChoice(TimelinePlaceSource.MANUAL, PhotoLocation(0.0, 0.0, "Nowhere")).hasManual)
        assertFalse(TimelinePlaceChoice(TimelinePlaceSource.MANUAL, PhotoLocation(1.0, 1.0, " ")).hasManual)
        assertTrue(TimelinePlaceChoice(TimelinePlaceSource.MANUAL, PhotoLocation(0.0, 1.0, "Somewhere")).hasManual)
    }

    @Test
    fun effectivePrefersManualThenEnabledPhoneThenNothing() {
        assertEquals(manual, TimelinePlaceLogic.effective(TimelinePlaceChoice(TimelinePlaceSource.MANUAL, manual), device, true))
        assertEquals(device, TimelinePlaceLogic.effective(TimelinePlaceChoice(), device, true))
        assertNull(TimelinePlaceLogic.effective(TimelinePlaceChoice(), device, false))
        // A manual choice without a stored place does not block the phone.
        assertEquals(device, TimelinePlaceLogic.effective(TimelinePlaceChoice(TimelinePlaceSource.MANUAL, null), device, true))
    }


    @Test
    fun fixFreshnessUsesFiveMinuteWindowAndIgnoresMissingFixes() {
        val now = 10_000_000L
        // 2.5.1.5: a last-known fix inside the fresh window is trusted; older, missing-time and
        // null candidates are not (clock-skew fixes stamped slightly in the future still count).
        assertTrue(TimelinePlaceLogic.isFreshFix(LocationFixCandidate(23.0, 113.0, now - 4 * 60_000L), now))
        assertFalse(TimelinePlaceLogic.isFreshFix(LocationFixCandidate(23.0, 113.0, now - 6 * 60_000L), now))
        assertTrue(TimelinePlaceLogic.isFreshFix(LocationFixCandidate(23.0, 113.0, now + 30_000L), now))
        assertFalse(TimelinePlaceLogic.isFreshFix(LocationFixCandidate(23.0, 113.0, 0L), now))
        assertFalse(TimelinePlaceLogic.isFreshFix(null, now))
        assertEquals(5 * 60 * 1000L, TimelinePlaceLogic.FRESH_FIX_WINDOW_MS)
    }

    @Test
    fun pickFixPrefersFreshLastKnownThenCurrentThenNewestStale() {
        val now = 10_000_000L
        val stale = LocationFixCandidate(30.0, 120.0, now - 60 * 60_000L)
        val fresh = LocationFixCandidate(23.0, 113.0, now - 60_000L)
        val current = LocationFixCandidate(22.5, 114.0, now)
        val nowhere = LocationFixCandidate(0.0, 0.0, now)
        // The reported bug: an any-age first last-known won forever. Fresh beats stale...
        assertEquals(fresh, TimelinePlaceLogic.pickFix(listOf(stale, fresh), listOf(current), now))
        // ...a freshly fetched current fix beats a stale last-known...
        assertEquals(current, TimelinePlaceLogic.pickFix(listOf(stale), listOf(current), now))
        // ...and with neither, the newest stale fix still beats a blank.
        assertEquals(stale, TimelinePlaceLogic.pickFix(listOf(stale), emptyList(), now))
        assertNull(TimelinePlaceLogic.pickFix(listOf(nowhere), emptyList(), now))
        assertNull(TimelinePlaceLogic.pickFix(emptyList(), emptyList(), now))
        assertEquals(fresh, TimelinePlaceLogic.freshestFix(listOf(nowhere, stale, fresh)))
    }

    @Test
    fun invalidCurrentCoordinatesCannotBeSavedAheadOfUsableStaleFixes() {
        val now = 10_000_000L
        val stale = LocationFixCandidate(30.0, 120.0, now - 60 * 60_000L)
        val invalid = listOf(
            LocationFixCandidate(0.0, 0.0, now),
            LocationFixCandidate(Double.NaN, 113.0, now),
            LocationFixCandidate(23.0, Double.POSITIVE_INFINITY, now),
            LocationFixCandidate(91.0, 113.0, now),
            LocationFixCandidate(23.0, -181.0, now),
        )
        invalid.forEach { candidate ->
            assertFalse(TimelinePlaceLogic.hasUsableCoordinates(candidate))
            assertEquals(stale, TimelinePlaceLogic.pickFix(listOf(stale), listOf(candidate), now))
            assertFalse(TimelinePlaceLogic.confirmsLocationFix(candidate, emptyList(), listOf(candidate), now))
        }
        assertNull(TimelinePlaceLogic.pickFix(emptyList(), invalid, now))
        assertNull(TimelinePlaceLogic.freshestFix(invalid))
    }

    @Test
    fun locationUpdatedNoticeRequiresAnExplicitConfirmedDeviceFix() {
        val now = 10_000_000L
        val fresh = LocationFixCandidate(23.0, 113.0, now - 60_000L)
        val stale = LocationFixCandidate(30.0, 120.0, now - 60 * 60_000L)
        val current = LocationFixCandidate(22.5, 114.0, now)
        val success = TimelinePlaceRefreshOutcome(device, hasConfirmedFix = true)
        val cachedOnly = TimelinePlaceRefreshOutcome(device, hasConfirmedFix = false)
        val noPlace = TimelinePlaceRefreshOutcome(null, hasConfirmedFix = false)

        assertTrue(TimelinePlaceLogic.confirmsLocationFix(fresh, listOf(fresh), emptyList(), now))
        assertTrue(TimelinePlaceLogic.confirmsLocationFix(current, listOf(stale), listOf(current), now))
        assertFalse(TimelinePlaceLogic.confirmsLocationFix(stale, listOf(stale), emptyList(), now))
        assertFalse(TimelinePlaceLogic.confirmsLocationFix(null, emptyList(), emptyList(), now))
        assertFalse(TimelinePlaceLogic.confirmsLocationFix(LocationFixCandidate(0.0, 0.0, now), emptyList(), listOf(LocationFixCandidate(0.0, 0.0, now)), now))

        assertTrue(TimelinePlaceLogic.shouldShowLocationUpdatedNotice(true, true, TimelinePlaceSource.DEVICE, success))
        // Permission alone, rejection/failure, and cache-only fallback never produce a success hint.
        assertFalse(TimelinePlaceLogic.shouldShowLocationUpdatedNotice(true, true, TimelinePlaceSource.DEVICE, cachedOnly))
        assertFalse(TimelinePlaceLogic.shouldShowLocationUpdatedNotice(true, true, TimelinePlaceSource.DEVICE, noPlace))
        assertFalse(TimelinePlaceLogic.shouldShowLocationUpdatedNotice(false, true, TimelinePlaceSource.DEVICE, success))
        assertFalse(TimelinePlaceLogic.shouldShowLocationUpdatedNotice(true, false, TimelinePlaceSource.DEVICE, success))
        assertFalse(TimelinePlaceLogic.shouldShowLocationUpdatedNotice(true, true, TimelinePlaceSource.MANUAL, success))
        // A subsequent successful re-location is independently eligible to show the transient hint again.
        assertTrue(TimelinePlaceLogic.shouldShowLocationUpdatedNotice(true, true, TimelinePlaceSource.DEVICE, success))
    }

    @Test
    fun cachedPlaceThrottleIsSixtySecondsUnlessForced() {
        val cachedAt = 10_000_000L
        assertEquals(60 * 1000L, TimelinePlaceLogic.DEVICE_PLACE_CACHE_MIN_MS)
        assertTrue(TimelinePlaceLogic.shouldUseCached(cachedAt, cachedAt + 59_000L, force = false))
        assertFalse(TimelinePlaceLogic.shouldUseCached(cachedAt, cachedAt + 60_000L, force = false))
        assertFalse(TimelinePlaceLogic.shouldUseCached(cachedAt, cachedAt + 1_000L, force = true))
        assertFalse(TimelinePlaceLogic.shouldUseCached(0L, cachedAt, force = false))
    }

    @Test
    fun rowModeIsLineWhenAnySourceOrNoteFallbackHasAPlace() {
        assertEquals(TimelinePlaceRowMode.LINE, TimelinePlaceLogic.rowMode(TimelinePlaceChoice(TimelinePlaceSource.MANUAL, manual), null, false, false))
        assertEquals(TimelinePlaceRowMode.LINE, TimelinePlaceLogic.rowMode(TimelinePlaceChoice(), device, true, false))
        assertEquals(TimelinePlaceRowMode.LINE, TimelinePlaceLogic.rowMode(TimelinePlaceChoice(), null, false, true))
        assertEquals(TimelinePlaceRowMode.ENABLE_PROMPT, TimelinePlaceLogic.rowMode(TimelinePlaceChoice(), null, false, false))
        assertEquals(TimelinePlaceRowMode.ENABLE_PROMPT, TimelinePlaceLogic.rowMode(TimelinePlaceChoice(), device, false, false))
    }
}
