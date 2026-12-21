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
    fun rowModeIsLineWhenAnySourceOrNoteFallbackHasAPlace() {
        assertEquals(TimelinePlaceRowMode.LINE, TimelinePlaceLogic.rowMode(TimelinePlaceChoice(TimelinePlaceSource.MANUAL, manual), null, false, false))
        assertEquals(TimelinePlaceRowMode.LINE, TimelinePlaceLogic.rowMode(TimelinePlaceChoice(), device, true, false))
        assertEquals(TimelinePlaceRowMode.LINE, TimelinePlaceLogic.rowMode(TimelinePlaceChoice(), null, false, true))
        assertEquals(TimelinePlaceRowMode.ENABLE_PROMPT, TimelinePlaceLogic.rowMode(TimelinePlaceChoice(), null, false, false))
        assertEquals(TimelinePlaceRowMode.ENABLE_PROMPT, TimelinePlaceLogic.rowMode(TimelinePlaceChoice(), device, false, false))
    }
}
