package com.zilo1002.cangxia.ui.photo

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 1.6.4: uploaded background pictures — readable text colour, scrim, cropping and where the picture may appear. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PhotoBackgroundTest {
    private fun argb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

    @Test
    fun luminanceRunsFromBlackToWhite() {
        assertEquals(0f, relativeLuminance(0, 0, 0), 1e-4f)
        assertEquals(1f, relativeLuminance(255, 255, 255), 1e-4f)
        assertEquals(0.5f, averageLuminance(IntArray(0)), 0f)
        val half = averageLuminance(intArrayOf(argb(0, 0, 0), argb(255, 255, 255)))
        assertEquals(0.5f, half, 1e-4f)
    }

    @Test
    fun lightPictureGetsInkTextAndAWhiteScrim() {
        val palette = photoPalette(luminance = relativeLuminance(0xE8, 0xEE, 0xF5), scrimPercent = 20)
        assertEquals(PhotoInk, palette.text)
        assertFalse(palette.lightText)
        assertEquals(1f, palette.scrim.red, 1e-3f)
        assertEquals(.2f, palette.scrim.alpha, 1e-2f)
    }

    @Test
    fun darkPictureGetsLightTextAndABlackScrim() {
        // A night sky like the reference picture.
        val palette = photoPalette(luminance = relativeLuminance(0x0A, 0x16, 0x45), scrimPercent = 20)
        assertEquals(PhotoLight, palette.text)
        assertTrue(palette.lightText)
        assertEquals(0f, palette.scrim.red, 1e-3f)
    }

    @Test
    fun chosenTextAlwaysHasAtLeastAAContrastForLargeTextAtTheDefaultScrim() {
        for (step in 0..100) {
            val l = step / 100f
            val effective = luminanceUnderScrim(l, PhotoScrim.DEFAULT / 100f)
            val light = prefersLightText(effective)
            val text = if (light) relativeLuminance(0xFF, 0xFC, 0xF5) else relativeLuminance(0x1F, 0x1E, 0x1D)
            assertTrue("luminance $l", contrastRatio(text, effective) >= 3f)
        }
    }

    @Test
    fun scrimOnlyEverImprovesContrast() {
        for (step in 0..100) {
            val l = step / 100f
            val before = maxOf(contrastRatio(1f, l), contrastRatio(0.0125f, l))
            val after = luminanceUnderScrim(l, .4f).let { maxOf(contrastRatio(1f, it), contrastRatio(0.0125f, it)) }
            assertTrue("luminance $l", after >= before - 1e-3f)
        }
    }

    @Test
    fun scrimIsClampedToZeroToSixtyPercentAndRemembered() {
        assertEquals(0, PhotoScrim.clamp(-5))
        assertEquals(60, PhotoScrim.clamp(90))
        assertEquals(35, PhotoScrim.clamp(35))
        val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        assertEquals(PhotoScrim.DEFAULT, PhotoScrim.read(prefs))
        PhotoScrim.write(prefs, 75)
        assertEquals(60, PhotoScrim.read(prefs))
        assertEquals(60, PhotoScrim.percent)
        PhotoScrim.write(prefs, PhotoScrim.DEFAULT)
    }

    @Test
    fun cropTakesACentredStripOfATallPictureForAWideCard() {
        // A 1000×2000 portrait picture behind a 400×100 card: the full width, a 250 px high strip in the middle.
        val (offset, size) = cropSourceRect(1000, 2000, 400f, 100f)
        assertEquals(1000, size.width)
        assertEquals(250, size.height)
        assertEquals(0, offset.x)
        assertEquals(875, offset.y)
        // Focus at the top keeps the top strip.
        assertEquals(0, cropSourceRect(1000, 2000, 400f, 100f, focusY = 0f).first.y)
        assertEquals(1750, cropSourceRect(1000, 2000, 400f, 100f, focusY = 1f).first.y)
    }

    @Test
    fun cropOfAWidePictureForATallScreenKeepsTheFullHeight() {
        val (offset, size) = cropSourceRect(2000, 1000, 1080f, 2400f)
        assertEquals(1000, size.height)
        assertEquals(450, size.width)
        assertEquals((2000 - 450) / 2, offset.x)
    }

    @Test
    fun picturesAreDownsampledByPowersOfTwo() {
        assertEquals(1, sampleSizeFor(600, 400, CARD_MAX_PX))
        assertEquals(8, sampleSizeFor(4000, 3000, CARD_MAX_PX))
        assertEquals(4, sampleSizeFor(3000, 4000, FULL_SCREEN_MAX_PX))
    }

    @Test
    fun onlyUploadedPhotoKeyWithAFileCountsAsAPictureBackground() {
        assertTrue(hasPhotoBackground("photo", "bg.jpg"))
        assertFalse(hasPhotoBackground("photo", ""))
        assertFalse(hasPhotoBackground("paper", "bg.jpg"))
    }

    /**
     * Cards keep their normal compact height: on every home layout the picture is painted with the draw-only
     * [photoBackground] (it cannot take part in measuring), never as an Image child that could size the card.
     */
    @Test
    fun homeCardsPaintThePictureWithoutChangingTheirHeight() {
        val home = File("src/main/java/com/zilo1002/cangxia/ui/home")
        val sources = home.walkTopDown().filter { it.extension == "kt" }.associate { it.name to it.readText() }
        assertTrue(sources.isNotEmpty())
        sources.forEach { (name, text) ->
            assertFalse("$name draws the background picture as a sized Image", text.contains("NoteBackgroundImage("))
            assertFalse("$name sizes a card by the background file", Regex("envelopeBackgroundPath[^\\n]*fillMax(Size|Height)").containsMatchIn(text))
            if (text.contains("rememberCardPhoto(")) assertTrue("$name loads a card picture but does not paint it with cardPhoto", text.contains(".cardPhoto("))
        }
        val cards = sources.getValue("NoteCards.kt") + sources.getValue("HomeLayoutViews.kt")
        // 列表, 网格, 卡片 and 动态 paint the card picture; 1.6.6 瀑布流 only takes the card colour from it.
        assertTrue(Regex("rememberCardPhoto\\(").findAll(cards).count() >= 4)
        assertFalse(sources.getValue("HomeLayoutViews.kt").contains("WaterfallBackgroundCover("))
        assertTrue(sources.getValue("HomeLayoutViews.kt").contains("rememberWaterfallTint("))
        val modifier = File("src/main/java/com/zilo1002/cangxia/ui/photo/PhotoBackground.kt").readText()
        assertTrue(modifier.contains("if (backdrop == null) this else drawBehind {"))
    }
}
