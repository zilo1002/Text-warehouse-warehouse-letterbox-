package com.zilo1002.cangxia.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 1.6.6 瀑布流: card colour taken from the uploaded background picture (pure pixel arrays) and its text contrast. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WaterfallTintTest {
    private fun r(c: Int) = (c shr 16) and 0xFF
    private fun g(c: Int) = (c shr 8) and 0xFF
    private fun b(c: Int) = c and 0xFF

    /** A 48×48 picture: [fraction] of the pixels are [main], the rest [other]. */
    private fun picture(main: Int, other: Int, fraction: Float): IntArray {
        val n = 48 * 48; val cut = (n * fraction).toInt()
        return IntArray(n) { if (it < cut) main else other }
    }

    @Test
    fun singleColourPictureGivesThatColour() {
        assertEquals(rgb(40, 90, 160), dominantColor(IntArray(100) { rgb(40, 90, 160) }))
    }

    @Test
    fun emptyOrTransparentPictureGivesNoColour() {
        assertNull(dominantColor(IntArray(0)))
        assertNull(dominantColor(IntArray(64) { 0x00FF0000 }))
        assertNull(waterfallTintFromPixels(IntArray(64) { 0x10123456 }))
    }

    @Test
    fun largestAreaWins() {
        val c = dominantColor(picture(rgb(200, 60, 50), rgb(60, 150, 70), .7f))!!
        assertTrue(r(c) > 150 && g(c) < 100)
    }

    @Test
    fun dominantIsTheMeanOfTheWinningBucketNotItsCorner() {
        // Two shades in the same 3-bit bucket average out.
        val px = IntArray(100) { if (it % 2 == 0) rgb(100, 100, 200) else rgb(110, 110, 210) }
        assertEquals(rgb(105, 105, 205), dominantColor(px))
    }

    @Test
    fun aWhiteSkyDoesNotDrownASlightlySmallerColouredSubject() {
        // 55% plain white, 45% blueberry blue: the blue is the representative colour.
        val c = dominantColor(picture(rgb(250, 250, 250), rgb(70, 100, 150), .55f))!!
        assertTrue(b(c) > r(c) + 40)
    }

    @Test
    fun anAllWhitePictureStillGivesAColour() {
        val tint = waterfallTintFromPixels(IntArray(64) { rgb(255, 255, 255) })!!
        assertTrue(luminanceOf(tint) > .55f)
    }

    @Test
    fun lightPicturesGiveASoftLightCardDarkPicturesADeepOne() {
        val sky = cardTint(rgb(120, 170, 230))
        val hsl = toHsl(sky)
        assertTrue(hsl[2] in .79f..0.91f)
        assertTrue(hsl[1] <= .43f)
        val night = cardTint(rgb(10, 20, 60))
        assertTrue(toHsl(night)[2] in .13f..0.25f)
        assertTrue(toHsl(night)[1] <= .31f)
    }

    @Test
    fun tintKeepsTheHue() {
        val red = toHsl(cardTint(rgb(220, 40, 40)))[0]
        assertTrue(red < 10f || red > 350f)
        val blue = toHsl(cardTint(rgb(40, 80, 220)))[0]
        assertTrue(blue in 210f..240f)
    }

    @Test
    fun garishColoursAreMuted() {
        val hsl = toHsl(cardTint(rgb(255, 0, 255)))
        assertTrue(hsl[1] <= .43f)
    }

    @Test
    fun hslRoundTrips() {
        for (c in listOf(rgb(0, 0, 0), rgb(255, 255, 255), rgb(12, 200, 90), rgb(240, 120, 30), rgb(90, 90, 91))) {
            val h = toHsl(c)
            val back = fromHsl(h[0], h[1], h[2])
            assertTrue(Math.abs(r(back) - r(c)) <= 1 && Math.abs(g(back) - g(c)) <= 1 && Math.abs(b(back) - b(c)) <= 1)
        }
    }

    @Test
    fun textOnEveryPossibleCardColourMeetsWcagAA() {
        var step = 0
        for (rr in 0..255 step 15) for (gg in 0..255 step 15) for (bb in 0..255 step 15) {
            val colors = waterfallCardColors(cardTint(rgb(rr, gg, bb)))
            assertTrue("title on ${Integer.toHexString(colors.background)}", contrastOf(colors.text, colors.background) >= 7f)
            assertTrue("preview on ${Integer.toHexString(colors.background)}", contrastOf(colors.body, colors.background) >= 4.5f)
            assertTrue("date on ${Integer.toHexString(colors.background)}", contrastOf(colors.muted, colors.background) >= 4.5f)
            step++
        }
        assertTrue(step > 4000)
    }

    @Test
    fun lightCardsGetInkDarkCardsGetLightText() {
        assertFalse(waterfallCardColors(cardTint(rgb(200, 220, 240))).lightText)
        assertTrue(waterfallCardColors(cardTint(rgb(20, 30, 50))).lightText)
    }
}
