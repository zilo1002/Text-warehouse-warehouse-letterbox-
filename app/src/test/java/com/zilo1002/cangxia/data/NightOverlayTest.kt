package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 2.5.1.7 夜间模式与护眼共用一层覆盖: any combination still draws exactly one colour from this table. */
class NightOverlayTest {
    @Test fun bothOffDrawsNothing() {
        assertNull(NightOverlay.colorArgb(eyeOn = false, nightOn = false))
    }

    @Test fun singleModesKeepTheirColours() {
        assertEquals(0x26FF9E2C, NightOverlay.colorArgb(eyeOn = true, nightOn = false))
        assertEquals(0x5C2A1808, NightOverlay.colorArgb(eyeOn = false, nightOn = true))
    }

    @Test fun bothOnIsOneLayerNotStacked() {
        val both = NightOverlay.colorArgb(eyeOn = true, nightOn = true)
        assertEquals(0x662A1808, both)
        // Not a second darkening pass on top of either single mode: its own single alpha, own value.
        assertNotEquals(NightOverlay.colorArgb(eyeOn = true, nightOn = false), both)
        assertNotEquals(NightOverlay.colorArgb(eyeOn = false, nightOn = true), both)
    }
}
