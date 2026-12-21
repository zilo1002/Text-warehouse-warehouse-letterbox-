package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.5.1.1: photo EXIF coordinates, the fill/ask/skip decision and the card label. Pure rules only. */
class PhotoLocationTest {
    @Test
    fun exifDegreesMinutesSecondsParseWithHemisphere() {
        // 39°15'30"N = 39 + 15/60 + 30/3600.
        assertEquals(39.2583333, PhotoLocationStore.parseExifCoordinate("39/1,15/1,3000/100", "N")!!, 1e-6)
        assertEquals(-39.2583333, PhotoLocationStore.parseExifCoordinate("39/1,15/1,3000/100", "S")!!, 1e-6)
        assertEquals(-113.29, PhotoLocationStore.parseExifCoordinate("11329/100", "W")!!, 1e-9)
        assertEquals(23.14, PhotoLocationStore.parseExifCoordinate("23.14", "E")!!, 1e-9)
        // Unknown / missing ref keeps the magnitude positive.
        assertEquals(23.14, PhotoLocationStore.parseExifCoordinate("23.14", null)!!, 1e-9)
    }

    @Test
    fun unreadableExifValuesGiveNull() {
        assertNull(PhotoLocationStore.parseExifCoordinate(null, "N"))
        assertNull(PhotoLocationStore.parseExifCoordinate("", "N"))
        assertNull(PhotoLocationStore.parseExifCoordinate("abc", "N"))
        assertNull(PhotoLocationStore.parseExifCoordinate("1/0", "N"))
        assertNull(PhotoLocationStore.parseExifCoordinate("39/1,15/1", "N"))
        assertNull(PhotoLocationStore.parseExifCoordinate("39/1,15/1,30/1,5/1", "N"))
        assertNull(PhotoLocationStore.parseExifCoordinate("1/2/3", "N"))
    }

    @Test
    fun decisionFillsAsksOrSkips() {
        val located = PhotoLocation(23.14, 113.29)
        assertEquals(PhotoLocationDecision.FILL, PhotoLocationStore.decide(located, 0.0, 0.0, "", autoFill = true))
        assertEquals(PhotoLocationDecision.ASK, PhotoLocationStore.decide(located, 0.0, 0.0, "", autoFill = false))
        // A note that already has a place is never asked about or overwritten.
        assertEquals(PhotoLocationDecision.SKIP, PhotoLocationStore.decide(located, 22.0, 114.0, "", autoFill = true))
        assertEquals(PhotoLocationDecision.SKIP, PhotoLocationStore.decide(located, 0.0, 0.0, "广州市", autoFill = false))
        // No GPS in the photo: nothing to fill, nothing to ask.
        assertEquals(PhotoLocationDecision.SKIP, PhotoLocationStore.decide(null, 0.0, 0.0, "", autoFill = true))
        assertEquals(PhotoLocationDecision.SKIP, PhotoLocationStore.decide(PhotoLocation(0.0, 0.0), 0.0, 0.0, "", autoFill = false))
    }

    @Test
    fun firstFilledPlaceWinsAndValuesAreClamped() {
        assertEquals(
            PhotoLocation(22.0, 114.0, "旧地"),
            PhotoLocationStore.firstWins(22.0, 114.0, "旧地", PhotoLocation(23.14, 113.29)),
        )
        assertEquals(
            PhotoLocation(23.14, 113.29, "广州市"),
            PhotoLocationStore.firstWins(0.0, 0.0, "", PhotoLocation(23.14, 113.29, " 广州市 ")),
        )
        assertEquals(PhotoLocation(90.0, -180.0), PhotoLocationStore.firstWins(0.0, 0.0, "", PhotoLocation(120.0, -200.0)))
        assertNull(PhotoLocationStore.firstWins(0.0, 0.0, "", null))
        assertNull(PhotoLocationStore.firstWins(0.0, 0.0, "", PhotoLocation(0.0, 0.0)))
    }

    @Test
    fun cardLabelPrefersThePlaceNameThenCoordinates() {
        assertEquals("广州市", PhotoLocationStore.labelFor(23.14, 113.29, " 广州市 "))
        assertEquals("23.1400, 113.2900", PhotoLocationStore.labelFor(23.14, 113.29, ""))
        assertEquals("23.1400, 113.2900", PhotoLocationStore.coordinateText(23.14, 113.29))
        assertTrue(PhotoLocationStore.hasLocation(0.0, 0.0, "广州市"))
        assertTrue(PhotoLocationStore.hasLocation(23.14, 0.0, ""))
        assertEquals(false, PhotoLocationStore.hasLocation(0.0, 0.0, " "))
    }
}
