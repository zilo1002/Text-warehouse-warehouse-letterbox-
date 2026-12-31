package com.zilo1002.cangxia.ui.splash

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.UserThemeConfig
import com.zilo1002.cangxia.ui.theme.contrastRatio
import com.zilo1002.cangxia.ui.theme.iconNeedsOutline
import com.zilo1002.cangxia.ui.theme.iconOutlineColor
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaInkOnThemeBackdrop
import com.zilo1002.cangxia.ui.theme.CangxiaNoteInk
import com.zilo1002.cangxia.ui.theme.readableInk
import com.zilo1002.cangxia.ui.theme.averageColorOfPixels
import com.zilo1002.cangxia.ui.theme.themeBackdropInk
import com.zilo1002.cangxia.ui.theme.glassBlurRadiusDp
import com.zilo1002.cangxia.ui.theme.glassFillAlpha
import com.zilo1002.cangxia.ui.theme.glassWashAlpha
import com.zilo1002.cangxia.ui.theme.noteContentFontKey
import com.zilo1002.cangxia.ui.theme.readingCardFontKey
import com.zilo1002.cangxia.ui.theme.readingCardTextColor
import com.zilo1002.cangxia.ui.theme.themeCardSurfaceColor
import com.zilo1002.cangxia.ui.theme.themeTextNeedsOutline
import com.zilo1002.cangxia.ui.theme.themeTextNeedsOutlineMulti
import com.zilo1002.cangxia.ui.theme.themeTextOutlineColorMulti
import com.zilo1002.cangxia.ui.theme.extremeColorsOfPixels
import com.zilo1002.cangxia.ui.theme.backdropOutlineGrounds
import com.zilo1002.cangxia.ui.theme.themeTextOutlineColor
import com.zilo1002.cangxia.ui.theme.resolveThemeOutlineColor
import com.zilo1002.cangxia.ui.theme.themeTextOutlineWidthDp
import com.zilo1002.cangxia.ui.theme.ThemeCardMaterial
import com.zilo1002.cangxia.ui.theme.ThemeCardStyle
import com.zilo1002.cangxia.ui.theme.themeEffectiveBackdropColor
import com.zilo1002.cangxia.util.CacheCleaner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** 2.2.9: 开屏动画 settings, 自定义主题, 清理缓存 and the light-on-dark text rule. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SplashAndThemeSettingsTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun splashIsOffByDefaultAndRoundTrips() {
        val none = SplashConfig.parse(null)
        assertFalse(none.enabled)
        val cfg = SplashConfig(enabled = true, type = "video", file = "a.mp4", sound = true, durationSec = 5, text = "hello")
        assertEquals(cfg, SplashConfig.parse(cfg.encode()))
        assertEquals(SplashConfig.MAX_SEC, SplashConfig.parse("{\"duration\":99}").durationSec)
        assertFalse(SplashStore.shouldShow(context))
    }

    @Test
    fun videosOver80MbAreRefused() {
        assertTrue(SplashStore.accepts(80L * 1024 * 1024, video = true))
        assertFalse(SplashStore.accepts(80L * 1024 * 1024 + 1, video = true))
        assertFalse(SplashStore.accepts(null, video = true))
        assertTrue(SplashStore.accepts(500L * 1024 * 1024, video = false))
    }

    @Test
    fun splashPictureFitsItsOwnAspectInsideTheBox() {
        // Wide picture in a tall box: fills the width, height shrinks to keep the ratio (nothing cropped).
        val wide = splashFitSize(360.dp, 800.dp, 1600, 900)
        assertEquals(360f, wide.first.value, .01f)
        assertEquals(202.5f, wide.second.value, .01f)
        // Tall picture: fills the height.
        val tall = splashFitSize(360.dp, 800.dp, 450, 1600)
        assertEquals(225f, tall.first.value, .01f)
        assertEquals(800f, tall.second.value, .01f)
        // Same aspect as the box: fills it exactly; degenerate dimensions fall back to the full box.
        val exact = splashFitSize(360.dp, 800.dp, 360, 800)
        assertEquals(360f, exact.first.value, .01f)
        assertEquals(800f, exact.second.value, .01f)
        val bad = splashFitSize(360.dp, 800.dp, 0, 900)
        assertEquals(360f, bad.first.value, .01f)
        assertEquals(800f, bad.second.value, .01f)
    }

    @Test
    fun splashScaleDefaultsToFitAndClamps() {
        val cfg = SplashConfig(scale = 1.5f)
        assertEquals(cfg, SplashConfig.parse(cfg.encode()))
        assertEquals(1f, SplashConfig.parse("{}").scale, .01f)
        assertEquals(3f, SplashConfig.parse("{\"scale\":9}").scale, .01f)
        assertEquals(0.5f, SplashConfig.parse("{\"scale\":0.1}").scale, .01f)
    }

    @Test
    fun splashDisplaySizeScalesTheFitSize() {
        val zoomed = splashDisplaySize(360.dp, 800.dp, 1600, 900, 2f)
        assertEquals(720f, zoomed.first.value, .01f)
        assertEquals(405f, zoomed.second.value, .01f)
        val shrunk = splashDisplaySize(360.dp, 800.dp, 1600, 900, 0.5f)
        assertEquals(180f, shrunk.first.value, .01f)
        assertEquals(101.25f, shrunk.second.value, .01f)
        val clamped = splashDisplaySize(360.dp, 800.dp, 1600, 900, 9f)
        assertEquals(1080f, clamped.first.value, .01f)
        assertEquals(607.5f, clamped.second.value, .01f)
    }

    @Test
    fun splashBgColorDefaultsToBlackAndNormalizes() {
        assertEquals("#000000", SplashConfig.parse("{}").bgColor)
        assertEquals("#AABBCC", SplashConfig.parse("{\"bgColor\":\"#aabbcc\"}").bgColor)
        assertEquals("#000000", SplashConfig.parse("{\"bgColor\":\"red\"}").bgColor)
        val cfg = SplashConfig(bgColor = "#FFFFFF")
        assertEquals(cfg, SplashConfig.parse(cfg.encode()))
        assertEquals(Color.White, splashCanvasColor(cfg.bgColor))
        assertEquals(Color.Black, splashCanvasColor("not-a-color"))
    }

    @Test
    fun splashCropDefaultsClampsAndRoundTrips() {
        val dflt = SplashConfig.parse("{}")
        assertEquals("original", dflt.ratio)
        assertEquals(0f, dflt.offsetX, .01f)
        assertEquals(0f, dflt.offsetY, .01f)
        assertEquals(0, dflt.textStripDp)
        assertTrue(dflt.textVisible)
        val cfg = SplashConfig(scale = 2f, ratio = "9:16", offsetX = .5f, offsetY = -.25f, textStripDp = 120, textVisible = false)
        assertEquals(cfg, SplashConfig.parse(cfg.encode()))
        val clamped = SplashConfig.parse("{\"ratio\":\"bogus\",\"offsetX\":5,\"offsetY\":-5,\"textStripDp\":999}")
        assertEquals("original", clamped.ratio)
        assertEquals(1f, clamped.offsetX, .01f)
        assertEquals(-1f, clamped.offsetY, .01f)
        assertEquals(SplashConfig.TEXT_STRIP_MAX, clamped.textStripDp)
        assertEquals(SplashConfig.TEXT_STRIP_MIN, SplashConfig.parse("{\"textStripDp\":10}").textStripDp)
        assertTrue(clamped.textVisible)
    }

    @Test
    fun splashRatioAndCropBoxMath() {
        assertEquals(1.5f, splashRatioAspect("3:2", 1600, 900), .01f)
        assertEquals(.5625f, splashRatioAspect("9:16", 1600, 900), .01f)
        assertEquals(1600f / 900f, splashRatioAspect("original", 1600, 900), .01f)
        assertEquals(1600f / 900f, splashRatioAspect("bogus", 1600, 900), .01f)
        assertEquals(1f, splashRatioAspect("original", 0, 0), .01f)
        val tall = splashCropBoxSize(360.dp, 800.dp, splashRatioAspect("9:16", 1600, 900))
        assertEquals(360f, tall.first.value, .01f)
        assertEquals(640f, tall.second.value, .01f)
        val wide = splashCropBoxSize(360.dp, 800.dp, splashRatioAspect("3:2", 1600, 900))
        assertEquals(360f, wide.first.value, .01f)
        assertEquals(240f, wide.second.value, .01f)
        val wide169 = splashCropBoxSize(360.dp, 800.dp, splashRatioAspect("16:9", 1600, 900))
        assertEquals(360f, wide169.first.value, .01f)
        assertEquals(202.5f, wide169.second.value, .01f)
        // Pan: a fraction of half the size difference - enlarged it covers the frame, shrunk it stays inside it.
        assertEquals(180f, splashImageOffset(720.dp, 360.dp, 1f).value, .01f)
        assertEquals(90f, splashImageOffset(720.dp, 360.dp, .5f).value, .01f)
        assertEquals(-90f, splashImageOffset(720.dp, 360.dp, -.5f).value, .01f)
        assertEquals(90f, splashImageOffset(180.dp, 360.dp, 1f).value, .01f)
    }

    @Test
    fun splashPresetRatioAreaShowsTheWholePictureAtScaleOne() {
        // 2.4.8.4, from her crop-page recording on 2.4.8.3: picking a ratio still cropped her
        // picture by itself. 2.4.7-2.4.8.3 sized preset pictures by cover, so at scale 1 any
        // picture whose aspect differed from the area's was auto-cropped before she ever
        // pinched. The presets only shape the display area now: at scale 1 the whole picture
        // shows inside it, and only her own pinch past 1 crops.
        // Her tall collage (1012x2252) in a 9:16 area (360x640): whole picture, height fills, width inside.
        val tallBox = splashCropBoxSize(360.dp, 800.dp, splashRatioAspect("9:16", 1012, 2252))
        val tallShown = splashCropDisplaySize(tallBox.first, tallBox.second, 1012, 2252, 1f)
        assertEquals(287.57f, tallShown.first.value, .1f)
        assertEquals(640f, tallShown.second.value, .01f)
        assertTrue(tallShown.first <= tallBox.first && tallShown.second <= tallBox.second)
        // A wide picture in the same tall area: whole picture, width fills, height inside.
        val wideShown = splashCropDisplaySize(tallBox.first, tallBox.second, 1600, 900, 1f)
        assertEquals(360f, wideShown.first.value, .01f)
        assertEquals(202.5f, wideShown.second.value, .01f)
        assertTrue(wideShown.first <= tallBox.first && wideShown.second <= tallBox.second)
        // Only her own pinch crops: scale multiplies the fit size and clamps to the offered range.
        val zoomed = splashCropDisplaySize(tallBox.first, tallBox.second, 1012, 2252, 2f)
        assertEquals(575.15f, zoomed.first.value, .2f)
        assertEquals(1280f, zoomed.second.value, .01f)
        val shrunk = splashCropDisplaySize(tallBox.first, tallBox.second, 1012, 2252, .5f)
        assertEquals(143.79f, shrunk.first.value, .1f)
        assertEquals(320f, shrunk.second.value, .01f)
        val clamped = splashCropDisplaySize(tallBox.first, tallBox.second, 1012, 2252, 9f)
        assertEquals(862.72f, clamped.first.value, .2f)
        // Degenerate dimensions fall back to the full box.
        val bad = splashCropDisplaySize(360.dp, 640.dp, 0, 900, 1f)
        assertEquals(360f, bad.first.value, .01f)
        assertEquals(640f, bad.second.value, .01f)
        // Original: the box has the picture's own aspect, so at scale 1 the picture fills it
        // exactly - the whole picture is inside the frame with nothing letterboxed inside it.
        val origBox = splashCropBoxSize(360.dp, 800.dp, splashRatioAspect("original", 1600, 900))
        assertEquals(360f, origBox.first.value, .01f)
        assertEquals(202.5f, origBox.second.value, .01f)
        val origShown = splashDisplaySize(origBox.first, origBox.second, 1600, 900, 1f)
        assertEquals(origBox.first.value, origShown.first.value, .01f)
        assertEquals(origBox.second.value, origShown.second.value, .01f)
    }

    @Test
    fun splashPreviewBoxHugsTheFrameWithoutBlackBars() {
        // 2.4.8.1: the settings preview area is the crop frame box itself (computed from the
        // available width, at most 300dp tall), not a fixed 300dp canvas - a wide picture's
        // preview is short with nothing painted above/below it, a tall one's is narrow.
        val wide = splashCropBoxSize(350.dp, 300.dp, splashRatioAspect("16:9", 1600, 900))
        assertEquals(350f, wide.first.value, .01f)
        assertEquals(196.875f, wide.second.value, .01f)
        val tall = splashCropBoxSize(350.dp, 300.dp, splashRatioAspect("9:16", 1600, 900))
        assertEquals(168.75f, tall.first.value, .01f)
        assertEquals(300f, tall.second.value, .01f)
    }

    @Test
    fun splashPlaybackKeepsTheWholeFramedPictureWithoutAutoCropping() {
        // 2.4.8.5, from her 2.4.8.4 device recording and her follow-up rules: the system must not
        // crop her picture - it may only auto-scale it. For original, the picture plays as much of
        // the canvas as it occupies in preview (the whole picture need not be complete once she has
        // pinched: whatever the crop canvas shows plays), and 9:16 is the splash canvas's own size,
        // so both play on the whole canvas instead of a box inside it. Switching to any other preset
        // also never crops: the picture is re-scaled whole into the new display area and the preview
        // shows exactly what the crop page framed. Only her saved pinch zoom ever crops.
        fun playbackSize(areaW: Int, areaH: Int, imageW: Int, imageH: Int, ratio: String, scale: Float): Pair<androidx.compose.ui.unit.Dp, androidx.compose.ui.unit.Dp> =
            splashPlaybackDisplaySize(areaW.dp, areaH.dp, imageW, imageH, ratio, scale)
        // Original and 9:16: the playback box is the whole canvas area.
        assertEquals(360.dp, splashPlaybackBoxSize(360.dp, 640.dp, 1012, 2252, "original").first)
        assertEquals(640.dp, splashPlaybackBoxSize(360.dp, 640.dp, 1012, 2252, "original").second)
        assertEquals(360.dp, splashPlaybackBoxSize(360.dp, 800.dp, 1600, 900, "9:16").first)
        assertEquals(800.dp, splashPlaybackBoxSize(360.dp, 800.dp, 1600, 900, "9:16").second)
        // Tall original (1012x2252): whole picture maximally fit into the full 360x640 canvas.
        val tallBox = splashCropBoxSize(360.dp, 640.dp, splashRatioAspect("original", 1012, 2252))
        val tall = playbackSize(360, 640, 1012, 2252, "original", 1f)
        assertEquals(tallBox.first, tall.first)
        assertEquals(tallBox.second, tall.second)
        // Wide original and a suitable portrait: likewise shown whole at scale 1.
        for ((w, h) in listOf(1600 to 900, 900 to 1200)) {
            val box = splashCropBoxSize(360.dp, 640.dp, splashRatioAspect("original", w, h))
            val size = playbackSize(360, 640, w, h, "original", 1f)
            assertEquals(box.first, size.first)
            assertEquals(box.second, size.second)
        }
        // Her own pinch zoom is honoured exactly: scale 2 draws the picture at twice the fit
        // size, and only that saved zoom (never playback) crops the overflow.
        val zoomed = playbackSize(360, 640, 1012, 2252, "original", 2f)
        assertEquals(tallBox.first * 2f, zoomed.first)
        assertEquals(tallBox.second * 2f, zoomed.second)
        // 9:16 on a 360x600 canvas: fits the full canvas (360x202.5 for a wide picture), not an
        // inner 9:16 box (337.5x600 -> 337.5x189.84) centred inside it.
        val preset916 = playbackSize(360, 600, 1600, 900, "9:16", 1f)
        assertEquals(360f, preset916.first.value, .01f)
        assertEquals(202.5f, preset916.second.value, .01f)
        assertTrue(preset916.first <= 360.dp && preset916.second <= 600.dp)
        // 9:16 on a taller-than-9:16 canvas (360x800): the tall picture fills all 800dp of the
        // canvas instead of being capped at an inner box's 640dp.
        val tallFull = playbackSize(360, 800, 1012, 2252, "9:16", 1f)
        assertEquals(359.5f, tallFull.first.value, .1f)
        assertEquals(800f, tallFull.second.value, .01f)
        // Other presets: switching ratio re-scales the whole picture into that preset's maximal
        // box inside the canvas - no cropping, and the framed slice (incl. her zoom) matches the
        // crop page exactly. 4:3 box in 360x640 is 360x270; the tall picture fits it whole.
        assertEquals(360.dp, splashPlaybackBoxSize(360.dp, 640.dp, 1012, 2252, "4:3").first)
        assertEquals(270.dp, splashPlaybackBoxSize(360.dp, 640.dp, 1012, 2252, "4:3").second)
        val preset43 = playbackSize(360, 640, 1012, 2252, "4:3", 1f)
        assertEquals(121.3f, preset43.first.value, .1f)
        assertEquals(270f, preset43.second.value, .01f)
        val preset43Zoomed = playbackSize(360, 640, 1012, 2252, "4:3", 2f)
        assertEquals(242.6f, preset43Zoomed.first.value, .2f)
        assertEquals(540f, preset43Zoomed.second.value, .01f)
        // Shrinking below scale 1 in the crop page still shrinks the played picture too (her
        // explicit choice; the chosen canvas colour fills the rest of the canvas).
        val shrunk = playbackSize(360, 640, 900, 1200, "original", .5f)
        assertEquals(180f, shrunk.first.value, .01f)
        assertEquals(240f, shrunk.second.value, .01f)
    }

    @Test
    fun splashPreviewDrawsAtTheIntendedSizeWithoutLayoutClamping() {
        // 2.4.8.7, from her preview recording (saved 200% zoom, panned; crop page correct,
        // preview badly misplaced): the crop page draws with a fixed scale-1 layout size and
        // graphicsLayer scale, but preview/playback sized the Image layout by fit*scale inside
        // a box of playback-box size. Compose coerces a child's layout size to its parent
        // constraints, so a zoom past the box was clamped per-axis, ContentScale.Crop
        // re-covered the clamped rect, and the intended-size translation then shifted that
        // clamped layout - a canvas band on one side, the opposite side cut off. Preview now
        // uses the crop page's mechanism: layout = fit size (never past the box), graphicsLayer
        // scale = the clamped saved scale, translation still from the intended drawn size.
        //
        // The recording's geometry in dp on a 360-wide canvas: square picture, original,
        // scale 2, offsetX -0.9 -> intended drawn size 720x720, translationX -162dp. The old
        // clamped layout drew 360 wide ending at x=198 - exactly the recording's canvas-band
        // edge - while the intended drawn rect (-342..378) covers the whole box width.
        val box = splashPlaybackBoxSize(360.dp, 640.dp, 1000, 1000, "original")
        assertEquals(360.dp, box.first)
        assertEquals(640.dp, box.second)
        val fit = splashFitSize(box.first, box.second, 1000, 1000)
        assertEquals(360f, fit.first.value, .01f)
        assertEquals(360f, fit.second.value, .01f)
        // The layout size the fixed preview uses: the scale-1 fit, inside the box on both
        // axes, so Compose never coerces it.
        assertTrue(fit.first <= box.first && fit.second <= box.second)
        // Saved-scale clamping is shared by the size maths and the graphicsLayer scale.
        assertEquals(2f, splashClampedScale(2f), .01f)
        assertEquals(SplashConfig.SCALE_MAX, splashClampedScale(99f), .01f)
        assertEquals(SplashConfig.SCALE_MIN, splashClampedScale(0f), .01f)
        assertEquals(1f, splashClampedScale(Float.NaN), .01f)
        assertEquals(1f, splashClampedScale(Float.POSITIVE_INFINITY), .01f)
        // graphicsLayer scale over the fit layout reproduces the intended drawn size exactly.
        val intended = splashPlaybackDisplaySize(360.dp, 640.dp, 1000, 1000, "original", 2f)
        assertEquals(fit.first * 2f, intended.first)
        assertEquals(fit.second * 2f, intended.second)
        assertEquals(intended.first, fit.first * splashClampedScale(2f))
        assertEquals(intended.second, fit.second * splashClampedScale(2f))
        // Drawn rect in box coordinates (centred, then translated): covers the box on both
        // axes at scale 2, so no canvas band shows where she pinched past the edges.
        val tx = splashImageOffset(intended.first, box.first, -0.9f)
        assertEquals(-162f, tx.value, .01f)
        val left = (box.first - intended.first) / 2f + tx
        val right = left + intended.first
        assertEquals(-342f, left.value, .01f)
        assertEquals(378f, right.value, .01f)
        assertTrue(left <= 0.dp && right >= box.first)
        val ty = splashImageOffset(intended.second, box.second, 0f)
        val top = (box.second - intended.second) / 2f + ty
        assertTrue(top <= 0.dp && top + intended.second >= box.second)
        // The old clamped-layout geometry, for contrast: same translation, box-wide layout.
        val oldLayoutW = if (intended.first > box.first) box.first else intended.first
        val oldRight = (box.first - oldLayoutW) / 2f + tx + oldLayoutW
        assertEquals(198f, oldRight.value, .01f)
        assertTrue(oldRight < box.first)
        // At scale <= 1 the intended size already fits the box, so the fixed drawing is the
        // same rect the old one produced - no behaviour change for unzoomed pictures.
        for (sc in listOf(0.5f, 1f)) {
            val sz = splashPlaybackDisplaySize(360.dp, 640.dp, 1000, 1000, "original", sc)
            assertTrue(sz.first <= box.first && sz.second <= box.second)
            assertEquals(sz.first, fit.first * splashClampedScale(sc))
            assertEquals(sz.second, fit.second * splashClampedScale(sc))
        }
    }

    @Test
    fun splashPlaybackBoxForOriginalUsesTheCanvasAspectWhenGiven() {
        // 2.4.8.8: original/9:16 playback used the whole area as its box, whose aspect (the
        // fullscreen media area, sized by the actual text strip) can differ from the crop
        // frame's canvas aspect (sized by the strip estimate) - so a saved pinch framed
        // identically in the crop page and the small preview could still slice differently
        // fullscreen. With the canvas aspect passed, the box is a maximal box of that aspect
        // inside the area: exactly the crop frame's shape, centred, canvas colour around it.
        val wide = splashPlaybackBoxSize(400.dp, 800.dp, 1600, 900, "original", 360f / 640f)
        assertEquals(400.dp, wide.first)
        assertEquals(400f / (360f / 640f), wide.second.value, .01f)
        val tall = splashPlaybackBoxSize(400.dp, 800.dp, 1600, 900, "9:16", 360f / 800f)
        assertEquals(360f, tall.first.value, .01f)
        assertEquals(800.dp, tall.second)
        // Without a canvas aspect the whole area stays the box (older callers/tests), and
        // preset ratios ignore the canvas aspect entirely.
        assertEquals(400.dp to 800.dp, splashPlaybackBoxSize(400.dp, 800.dp, 1600, 900, "original"))
        assertEquals(360f, splashPlaybackBoxSize(400.dp, 800.dp, 1600, 900, "original", 360f / 800f).first.value, .01f)
        val preset = splashPlaybackBoxSize(400.dp, 800.dp, 1600, 900, "4:3", 360f / 800f)
        assertEquals(400.dp, preset.first)
        assertEquals(300.dp, preset.second)
        // The displayed size follows the same box: fit inside the canvas-aspect box, times scale.
        val disp = splashPlaybackDisplaySize(400.dp, 800.dp, 1000, 1000, "original", 2f, 360f / 640f)
        assertEquals(800f, disp.first.value, .01f)
        assertEquals(800f, disp.second.value, .01f)
    }

    @Test
    fun everySurfaceFramesInTheSameBoxAtAnyZoom() {
        // 2.4.8.8 album style: crop page, settings small preview and fullscreen playback all
        // frame in splashPlaybackBoxSize with the shared canvas aspect, and the crop page draws
        // through SplashAdaptiveImage at that frame - so for every ratio the frame aspect and
        // the drawn-size/box ratio at a saved zoom are identical on all three surfaces, only
        // the absolute size differs. (Simulated areas: crop workspace, 300dp-capped settings
        // preview, fullscreen media area above the text strip.)
        val canvas = 360f / 640f
        val areas = listOf(328f to 640f, 320f to 300f, 360f to 700f)
        for (ratio in listOf("original", "9:16", "3:2", "4:3", "3:4", "1:1")) {
            val expectedAspect = splashCropFrameAspect(ratio, 2000, 1500, canvas)
            var firstFitRatio: Float? = null
            for ((aw, ah) in areas) {
                val box = splashPlaybackBoxSize(aw.dp, ah.dp, 2000, 1500, ratio, canvas)
                assertEquals(expectedAspect, box.first.value / box.second.value, .001f)
                val disp = splashPlaybackDisplaySize(aw.dp, ah.dp, 2000, 1500, ratio, 1.56f, canvas)
                assertEquals(2000f / 1500f, disp.first.value / disp.second.value, .001f)
                val fitRatio = disp.first.value / box.first.value
                if (firstFitRatio == null) firstFitRatio = fitRatio else assertEquals(firstFitRatio!!, fitRatio, .001f)
            }
        }
    }

    @Test
    fun splashTextSizeStylesRoundTripAndNormalize() {
        // 2.4.8.3: the splash text under the picture comes in small/medium/large styles;
        // medium is the long-standing default look, unknown/legacy values fall back to it.
        assertEquals(1, SplashConfig().textSize)
        assertEquals(16f, splashTextSizeSp(SplashConfig.TEXT_SIZE_SMALL), .01f)
        assertEquals(20f, splashTextSizeSp(SplashConfig.TEXT_SIZE_MEDIUM), .01f)
        assertEquals(26f, splashTextSizeSp(SplashConfig.TEXT_SIZE_LARGE), .01f)
        assertEquals(SplashConfig.TEXT_SIZE_MEDIUM, splashNormalizeTextSize(99))
        assertEquals(20f, splashTextSizeSp(99), .01f)
        for (sizeStyle in listOf(SplashConfig.TEXT_SIZE_SMALL, SplashConfig.TEXT_SIZE_MEDIUM, SplashConfig.TEXT_SIZE_LARGE)) {
            val cfg = SplashConfig(text = "hi", textSize = sizeStyle)
            assertEquals(sizeStyle, SplashConfig.parse(cfg.encode()).textSize)
        }
        // Legacy configs saved before this field existed parse as medium.
        assertEquals(SplashConfig.TEXT_SIZE_MEDIUM, SplashConfig.parse("{\"text\":\"hi\"}").textSize)
    }

    @Test
    fun splashFontChoiceRoundTripsAndNormalizes() {
        // 2.4.8.3: the splash text font uses the same keys as notes; serif is the default look,
        // bundled/system/user keys round-trip, anything unknown falls back to serif.
        assertEquals("serif", SplashConfig().fontFamily)
        assertEquals("serif", splashNormalizeFontFamily("nope"))
        assertEquals("serif", splashNormalizeFontFamily(null))
        assertEquals("maShanZheng", splashNormalizeFontFamily("maShanZheng"))
        assertEquals("enLora", splashNormalizeFontFamily("enLora"))
        val userKey = "user:123e4567-e89b-12d3-a456-426614174000"
        assertEquals(userKey, splashNormalizeFontFamily(userKey))
        for (key in listOf("serif", "default", "maShanZheng", userKey)) {
            val cfg = SplashConfig(text = "hi", fontFamily = key)
            assertEquals(key, SplashConfig.parse(cfg.encode()).fontFamily)
        }
        // Legacy configs saved before this field existed parse as serif.
        assertEquals("serif", SplashConfig.parse("{\"text\":\"hi\"}").fontFamily)
    }

    @Test
    fun splashZoomAnchorsAtTheFingers() {
        // 2.4.8: pinching grows the picture around the fingers' centroid instead of drifting.
        // Centre pinch, zoom 1 -> 2 inside a 360x640 frame: the picture stays centred.
        val centred = splashZoomOffsets(
            0f, 0f, 360.dp, 640.dp, 720.dp, 1280.dp, 360.dp, 640.dp, 0.dp, 0.dp, 0.dp, 0.dp,
        )
        assertEquals(0f, centred.first, .01f)
        assertEquals(0f, centred.second, .01f)
        // Off-centre pinch to the right: the picture shifts left so the point under the fingers
        // stays under the fingers (frac = -90dp of the 180dp half-overflow).
        val offCentre = splashZoomOffsets(
            0f, 0f, 360.dp, 640.dp, 720.dp, 1280.dp, 360.dp, 640.dp, 90.dp, 0.dp, 0.dp, 0.dp,
        )
        assertEquals(-.5f, offCentre.first, .01f)
        assertEquals(0f, offCentre.second, .01f)
        // Pure drag (no zoom) moves the picture by the pan, clamped to the half-overflow.
        val dragged = splashZoomOffsets(
            0f, 0f, 720.dp, 1280.dp, 720.dp, 1280.dp, 360.dp, 640.dp, 0.dp, 0.dp, 90.dp, -160.dp,
        )
        assertEquals(.5f, dragged.first, .01f)
        assertEquals(-.5f, dragged.second, .01f)
        // Zooming back inside the frame: the shrunk picture can still sit anywhere inside the
        // frame, clamped so it never crosses the frame edges (x saturates; y is 150dp of its 160dp range).
        val shrunk = splashZoomOffsets(
            1f, 1f, 720.dp, 1280.dp, 180.dp, 320.dp, 360.dp, 640.dp, 90.dp, 90.dp, 10.dp, 10.dp,
        )
        assertEquals(1f, shrunk.first, .01f)
        assertEquals(.9375f, shrunk.second, .01f)
    }

    @Test
    fun theUserThemeKeepsBuiltInIdsAndGroupsButtonColours() {
        val cfg = UserThemeConfig(base = "night", accent = 0xFF3E6FA8.toInt(), transparency = .3f)
        assertEquals(cfg, UserThemeConfig.parse(cfg.encode()))
        val palette = UserTheme.palette(cfg)
        assertEquals(UserTheme.KEY, palette.key)
        assertTrue(palette.isDark)
        assertEquals(Color(0xFF3E6FA8), palette.accent)
        assertTrue(CangxiaPalettes.options.none { it.key == UserTheme.KEY })
        val on = palette.card.onAccent!!
        assertTrue(contrastRatio(on, palette.accent) >= 3.0)
        UserTheme.save(context, cfg)
        CangxiaPalettes.select(UserTheme.KEY)
        assertEquals(UserTheme.KEY, CangxiaPalettes.current.key)
        CangxiaPalettes.select("warm")
    }

    @Test
    fun darkBackgroundsGetLightText() {
        val ink = Color(0xFF1F1E1D)
        assertTrue(readableInk(ink, Color(0xFF1B1B1B)).red > .9f)
        assertEquals(ink, readableInk(ink, Color(0xFFFBFAF6)))
        assertTrue(readableInk(Color(0xFFFFFFFF), Color(0xFFFFFFF0)).red < .2f)
    }

    @Test
    fun customThemeFontAndTextColourRoundTripAndOldConfigStillParses() {
        // 2.4.9.8: a theme saved before fonts/text colours existed parses to "follow the base"
        // and keeps every original field — nothing is lost.
        val oldJson = """{"base":"night","accent":${0xFF3E6FA8.toInt()},"image":"","transparency":0.3}"""
        val parsedOld = UserThemeConfig.parse(oldJson)!!
        assertEquals("night", parsedOld.base)
        assertEquals(0xFF3E6FA8.toInt(), parsedOld.accent)
        assertEquals("", parsedOld.fontFamily)
        assertTrue(parsedOld.textColor == null)
        val oldPalette = UserTheme.palette(parsedOld)
        val night = CangxiaPalettes.options.first { it.key == "night" }
        assertEquals(night.ink, oldPalette.ink)
        assertEquals("", oldPalette.themeFontKey)
        assertTrue(oldPalette.themeTextColor == null)

        // New fields survive a save/load round-trip and reach the palette.
        val cfg = UserThemeConfig(base = "night", accent = 0xFF3E6FA8.toInt(), fontFamily = "notoSerifSc", textColor = 0xFF123456.toInt())
        assertEquals(cfg, UserThemeConfig.parse(cfg.encode()))
        val palette = UserTheme.palette(cfg)
        assertEquals("notoSerifSc", palette.themeFontKey)
        assertEquals(Color(0xFF123456), palette.themeTextColor)
        assertEquals(Color(0xFF123456), palette.ink)
        // 笔记纸面/内容回退保留基础墨色，选中的界面字色不渗进编辑。
        assertEquals(night.ink, palette.baseInk)
        val catCustom = UserTheme.palette(UserThemeConfig(base = "cat_day", textColor = 0xFFFFFFFF.toInt()))
        val catDay = CangxiaPalettes.options.first { it.key == "cat_day" }
        assertEquals(catDay.background to catDay.ink,
            com.zilo1002.cangxia.ui.editor.features.catThemePaperColors("paper", catCustom, panel = false))
        val sceneCustom = UserTheme.palette(UserThemeConfig(base = "lighthouse_letter", textColor = 0xFF123456.toInt()))
        val lighthouse = CangxiaPalettes.options.first { it.key == "lighthouse_letter" }
        assertEquals(lighthouse.background to lighthouse.ink,
            com.zilo1002.cangxia.ui.editor.features.sceneThemePaperColors("paper", sceneCustom, panel = false))

        // Following the base: no chosen colour means the base ink; a stored "default" font follows too.
        val warm = CangxiaPalettes.options.first { it.key == "warm" }
        val follow = UserTheme.palette(UserThemeConfig(base = "warm"))
        assertEquals(warm.ink, follow.ink)
        assertTrue(follow.themeTextColor == null)
        assertEquals("", follow.themeFontKey)
        assertEquals("", UserTheme.palette(cfg.copy(fontFamily = "default")).themeFontKey)
    }

    @Test
    fun customThemeEditorHasNoBaseColourPickerAndOldSavedThemeKeepsItsColours() {
        // 2.5.1.3: 自定义主题编辑器删除「基础配色」选择行；已保存主题（含旧 base 值）照常解析渲染，
        // 字体/字色/按钮色/图片等其余自定义项一色不丢，内置主题与分类不受影响。
        val dialog = File("src/main/java/com/zilo1002/cangxia/ui/home/UserThemeDialog.kt").readText()
        assertFalse(dialog.contains("user_theme_base"))
        assertFalse(dialog.contains("copy(base ="))
        // 单项控件仍在：背景图、按钮颜色、字体、字色。
        assertTrue(dialog.contains("R.string.user_theme_picture"))
        assertTrue(dialog.contains("R.string.user_theme_buttons"))
        assertTrue(dialog.contains("R.string.user_theme_font)"))
        assertTrue(dialog.contains("R.string.user_theme_text_color"))
        // 六语只删基础配色标签；字体/字色分区还在用「跟随基础」字符串，保留。
        for (folder in listOf("values", "values-zh", "values-zh-rTW", "values-zh-rHK", "values-ja", "values-ko")) {
            val xml = File("src/main/res/$folder/strings.xml").readText()
            assertFalse(folder, xml.contains("name=\"user_theme_base\""))
            assertTrue(folder, xml.contains("name=\"user_theme_font_follow_base\""))
            assertTrue(folder, xml.contains("name=\"user_theme_text_follow_base\""))
        }
        // 旧存档带 base：解析后全部字段原样，渲染仍以该 base 为底（纸色/背景不变，所选字色/按钮色/字体生效），
        // 重新编码再解析相等——在新编辑器里再保存也不会丢掉旧 base 带来的颜色，不迁移、不改色。
        val oldJson = "{\"base\":\"night\",\"accent\":${0xFF3E6FA8.toInt()},\"image\":\"bg_old.img\",\"transparency\":0.3,\"fontFamily\":\"notoSerifSc\",\"textColor\":${0xFF123456.toInt()}}"
        val parsed = UserThemeConfig.parse(oldJson)!!
        assertEquals("night", parsed.base)
        assertEquals(0xFF3E6FA8.toInt(), parsed.accent)
        assertEquals("bg_old.img", parsed.image)
        assertEquals(.3f, parsed.transparency, .001f)
        assertEquals("notoSerifSc", parsed.fontFamily)
        assertEquals(0xFF123456.toInt(), parsed.textColor)
        assertEquals(parsed, UserThemeConfig.parse(parsed.encode()))
        val night = CangxiaPalettes.options.first { it.key == "night" }
        val palette = UserTheme.palette(parsed)
        assertEquals(night.paper, palette.paper)
        assertEquals(night.background, palette.background)
        assertEquals(Color(0xFF123456), palette.ink)
        assertEquals(Color(0xFF3E6FA8), palette.accent)
        assertEquals("notoSerifSc", palette.themeFontKey)
        // 没有 base 键的更旧存档也不崩：按默认 warm 底解析，其余字段照常。
        val noBase = UserThemeConfig.parse("{\"accent\":${0xFF3F7D5C.toInt()},\"image\":\"\",\"transparency\":0.4}")!!
        assertEquals("warm", noBase.base)
        val warmPalette = UserTheme.palette(UserThemeConfig(base = "warm", accent = 0xFF3F7D5C.toInt()))
        assertEquals(warmPalette.paper, UserTheme.palette(noBase).paper)
        // 内置主题不受影响：自定义仍不在内置列表里，前三位内置 id 不变。
        assertTrue(CangxiaPalettes.options.none { it.key == UserTheme.KEY })
        assertEquals(listOf("warm", "silver", "night"), CangxiaPalettes.options.map { it.key }.take(3))
    }

    @Test
    fun themeTextAutoFlipsForDisplayOnlyWhenUnreadable() {
        // 2.4.9.8 字体自动翻色 (no outline on text): the display colour flips to the readable side
        // only when the chosen colour cannot be read on the actual background.
        val shallow = Color(0xFFF3EDE2)
        val deep = Color(0xFF232323)
        val shallowBg = Color(0xFFFBF8F1)
        val deepBg = Color(0xFF1B1B1B)
        // Light chosen on a light ground -> shows dark; dark on dark -> shows light.
        assertEquals(Color(0xFF1F1E1D), readableInk(shallow, shallowBg))
        assertEquals(Color(0xFFFBFAF6), readableInk(deep, deepBg))
        assertTrue(contrastRatio(readableInk(shallow, shallowBg), shallowBg) >= 3.0)
        assertTrue(contrastRatio(readableInk(deep, deepBg), deepBg) >= 3.0)
        // Readable pairings keep the chosen colour exactly.
        assertEquals(shallow, readableInk(shallow, deepBg))
        assertEquals(deep, readableInk(deep, shallowBg))
        // The saved choice itself is never rewritten by the display flip.
        val cfg = UserThemeConfig(textColor = 0xFFF3EDE2.toInt())
        readableInk(Color(cfg.textColor!!), shallowBg)
        assertEquals(0xFFF3EDE2.toInt(), cfg.textColor)
    }

    @Test
    fun iconOutlineOnlyWhenTheIconCannotBeRead() {
        // 2.4.9.8 图标细描边: unreadable icon/ground pairs get a thin outline colour (black on light
        // grounds, white on dark ones); readable icons get none and keep their exact colour.
        val shallow = Color(0xFFF3EDE2)
        val deep = Color(0xFF232323)
        assertEquals(Color.Black, iconOutlineColor(shallow, Color(0xFFFBF8F1)))
        assertEquals(Color.White, iconOutlineColor(deep, Color(0xFF1B1B1B)))
        assertTrue(iconNeedsOutline(shallow, Color(0xFFFBF8F1)))
        assertTrue(iconNeedsOutline(deep, Color(0xFF1B1B1B)))
        assertTrue(iconOutlineColor(Color(0xFF1F1E1D), Color(0xFFFBFAF6)) == null)
        assertTrue(iconOutlineColor(Color(0xFFFBFAF6), Color(0xFF1B1B1B)) == null)
        assertFalse(iconNeedsOutline(Color(0xFF1F1E1D), Color(0xFFFBFAF6)))
    }

    @Test
    fun themePictureBackdropKeepsLightInkOnDarkPhotos() {
        // 2.4.9.9 真机反馈: 自定义主题背景图是深色时，白色字体颜色显示黑色。根源是判定只看基础
        // 主题的浅底色、从不看图片。修复后 backdrop 面按图片平均色混合后的有效底色判定。
        val warm = CangxiaPalettes.options.first { it.key == "warm" }
        val darkPhotoAvg = Color(0xFF14181F)
        val lightPhotoAvg = Color(0xFFF5EFE2)
        val whiteInk = UserTheme.palette(UserThemeConfig(base = "warm", textColor = 0xFFFFFFFF.toInt()))
        val darkInk = UserTheme.palette(UserThemeConfig(base = "warm", textColor = 0xFF232323.toInt()))

        // No picture: judged against the light base background, exactly as before (white flips dark).
        assertEquals(warm.background, themeEffectiveBackdropColor(warm.background, null, .4f))
        assertEquals(Color(0xFF1F1E1D), themeBackdropInk(whiteInk, null, .4f))
        // Fully transparent picture: same base judgement again.
        assertEquals(Color(0xFF1F1E1D), themeBackdropInk(whiteInk, darkPhotoAvg, 1f))
        // Dark photo (default transparency): white is readable on the blended ground and stays white.
        assertEquals(Color.White, themeBackdropInk(whiteInk, darkPhotoAvg, .4f))
        assertEquals(Color.White, themeBackdropInk(whiteInk, darkPhotoAvg, 0f))
        // Light photo: white still flips dark; a dark ink stays dark there and flips light on the dark photo.
        assertEquals(Color(0xFF1F1E1D), themeBackdropInk(whiteInk, lightPhotoAvg, .4f))
        assertEquals(Color(0xFF232323), themeBackdropInk(darkInk, lightPhotoAvg, .4f))
        assertEquals(Color(0xFFFBFAF6), themeBackdropInk(darkInk, darkPhotoAvg, 0f))

        // Same root for icons judged against the effective ground: dark icon on a dark photo gets the
        // white outline, a white icon there needs none.
        val darkGround = themeEffectiveBackdropColor(warm.background, darkPhotoAvg, 0f)
        assertEquals(Color.White, iconOutlineColor(Color(0xFF232323), darkGround))
        assertTrue(iconOutlineColor(Color.White, darkGround) == null)
        val lightGround = themeEffectiveBackdropColor(warm.background, lightPhotoAvg, .4f)
        assertEquals(Color.Black, iconOutlineColor(Color.White, lightGround))

        // The picture average helper itself.
        assertEquals(Color(0xFF000000), averageColorOfPixels(intArrayOf(0xFF000000.toInt(), 0xFF000000.toInt())))
        assertEquals(Color(0xFFBFBFBF), averageColorOfPixels(intArrayOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())))

        // Saving/displaying never rewrites the chosen colour.
        val cfg = UserThemeConfig(base = "warm", textColor = 0xFFFFFFFF.toInt())
        themeBackdropInk(UserTheme.palette(cfg), darkPhotoAvg, .4f)
        assertEquals(0xFFFFFFFF.toInt(), cfg.textColor)
    }

    @Test
    fun themeFontOutsideNotesShowsChosenColourLiteralWhileNotesStillFlip() {
        // 2.5.1.4 真机反馈: 字色自动翻色收窄到笔记内部。笔记外（首页标题等主题字体）选什么显示什么、
        // 不按底色/纸色翻；笔记内（CangxiaNoteInk 与编辑/阅读的 effectiveTextColor 同口径）仍翻到可读侧。
        // 存储的 textColor 任何时候不被改写；跟随基础（textColor=null）时外表面就是基础墨色原样。
        val original = CangxiaPalettes.current
        try {
            // White chosen on a light (warm) base: literal outside, flipped dark for note content.
            val cfgWhite = UserThemeConfig(base = "warm", textColor = 0xFFFFFFFF.toInt())
            CangxiaPalettes.userPalette = UserTheme.palette(cfgWhite)
            CangxiaPalettes.select(UserTheme.KEY)
            assertEquals(Color.White, CangxiaInk)
            assertEquals(Color.White, CangxiaInkOnThemeBackdrop)
            assertEquals(Color(0xFF1F1E1D), CangxiaNoteInk)
            assertEquals(0xFFFFFFFF.toInt(), cfgWhite.textColor)

            // A light preset held literal outside notes, flipped dark inside.
            val cfgLight = UserThemeConfig(base = "warm", textColor = 0xFFF2D58A.toInt())
            CangxiaPalettes.userPalette = UserTheme.palette(cfgLight)
            CangxiaPalettes.select(UserTheme.KEY)
            assertEquals(Color(0xFFF2D58A), CangxiaInk)
            assertEquals(Color(0xFFF2D58A), CangxiaInkOnThemeBackdrop)
            assertEquals(Color(0xFF1F1E1D), CangxiaNoteInk)

            // Dark chosen on a dark (night) base: literal outside, flipped light inside.
            val cfgDark = UserThemeConfig(base = "night", textColor = 0xFF232323.toInt())
            CangxiaPalettes.userPalette = UserTheme.palette(cfgDark)
            CangxiaPalettes.select(UserTheme.KEY)
            assertEquals(Color(0xFF232323), CangxiaInk)
            assertEquals(Color(0xFF232323), CangxiaInkOnThemeBackdrop)
            assertEquals(Color(0xFFFBFAF6), CangxiaNoteInk)
            assertEquals(0xFF232323.toInt(), cfgDark.textColor)

            // Follow-the-base: no chosen colour — outside shows the base ink literal, inside shows
            // it readable on the base paper (built-in inks already read there, so unchanged).
            val followNight = UserTheme.palette(UserThemeConfig(base = "night"))
            CangxiaPalettes.userPalette = followNight
            CangxiaPalettes.select(UserTheme.KEY)
            assertEquals(followNight.ink, CangxiaInk)
            assertEquals(followNight.ink, CangxiaInkOnThemeBackdrop)
            assertEquals(followNight.ink, CangxiaNoteInk)
            val followWarm = UserTheme.palette(UserThemeConfig(base = "warm"))
            CangxiaPalettes.userPalette = followWarm
            CangxiaPalettes.select(UserTheme.KEY)
            assertEquals(followWarm.ink, CangxiaInk)
            assertEquals(followWarm.ink, CangxiaNoteInk)
        } finally {
            CangxiaPalettes.userPalette = original.takeIf { it.key == UserTheme.KEY }
            CangxiaPalettes.select(original.key)
        }
    }


    @Test
    fun oldCustomThemeArchivesDefaultGlassCardsAndOutlineUnchanged() {
        // 2.5.1.5: an archive saved before glass/card-material/outline fields existed keeps its
        // exact old look — glass off, legacy card material (""), automatic outline colour.
        val legacy = UserThemeConfig.parse("""{"base":"warm","accent":-1000000,"image":"bg.jpg","transparency":0.4,"fontFamily":"serif","textColor":-1}""")
        assertEquals(false, legacy?.glassEnabled)
        assertEquals(.5f, legacy?.glassIntensity ?: -1f, .001f)
        assertEquals("", legacy?.cardMaterial)
        assertEquals(null, legacy?.outlineColor)
        // Bogus stored values are normalised instead of crashing or leaking through.
        val bogus = UserThemeConfig.parse("""{"cardMaterial":"bogus","glassIntensity":9}""")
        assertEquals("", bogus?.cardMaterial)
        assertEquals(1f, bogus?.glassIntensity ?: -1f, .001f)
        assertEquals(0f, UserThemeConfig.parse("""{"glassIntensity":-2}""")?.glassIntensity ?: -1f, .001f)
        // New choices round-trip exactly, including a picked outline colour.
        val cfg = UserThemeConfig(base = "night", glassEnabled = true, glassIntensity = .8f,
            cardMaterial = "glass", outlineColor = 0xFFD64541.toInt(), textColor = 0xFFFFFFFF.toInt())
        assertEquals(cfg, UserThemeConfig.parse(cfg.encode()))
        val explicit = UserTheme.palette(cfg)
        assertEquals(ThemeCardMaterial.GLASS, explicit.card.effectiveMaterial)
        assertEquals(Color(0xFFD64541), explicit.outlineColor)
        assertTrue(explicit.glassEnabled)
        assertEquals(.8f, explicit.glassIntensity, .001f)
        // Legacy explicit-"" resolution: the base theme's own card look survives (frosted base = glass).
        assertEquals(ThemeCardMaterial.SOLID, ThemeCardStyle().effectiveMaterial)
        assertEquals(ThemeCardMaterial.GLASS, ThemeCardStyle(glass = true).effectiveMaterial)
        assertEquals(ThemeCardMaterial.TRANSPARENT, ThemeCardStyle(glass = true, material = ThemeCardMaterial.TRANSPARENT).effectiveMaterial)
    }

    @Test
    fun glassStrengthAndCardMaterialsMapToFillBlurAndWash() {
        // Concentration 0..1 (coerced): glass-card fill alpha, backdrop blur radius and frosted wash.
        assertEquals(.12f, glassFillAlpha(0f), .001f)
        assertEquals(.95f, glassFillAlpha(1f), .001f)
        assertEquals(.95f, glassFillAlpha(9f), .001f)
        assertEquals(.12f, glassFillAlpha(-1f), .001f)
        assertEquals(0f, glassBlurRadiusDp(false, 1f), .001f)
        assertEquals(2f, glassBlurRadiusDp(true, 0f), .001f)
        assertEquals(18f, glassBlurRadiusDp(true, 1f), .001f)
        assertEquals(.10f, glassWashAlpha(0f), .001f)
        assertEquals(.45f, glassWashAlpha(1f), .001f)
        // Three card materials on the same palette: solid = paper, glass = translucent paper,
        // transparent = clear (text floats on the backdrop).
        val base = UserTheme.palette(UserThemeConfig(base = "warm"))
        assertEquals(base.paper, themeCardSurfaceColor(base.copy(card = base.card.copy(material = ThemeCardMaterial.SOLID))))
        val glass = themeCardSurfaceColor(base.copy(glassIntensity = 1f, card = base.card.copy(material = ThemeCardMaterial.GLASS)))
        assertEquals(.95f, glass.alpha, .001f)
        assertEquals(Color.Transparent, themeCardSurfaceColor(base.copy(card = base.card.copy(material = ThemeCardMaterial.TRANSPARENT))))
    }

    @Test
    fun themeTextOutlineOnlyWhenUnreadableAndColourIsAutoOrChosen() {
        val lightGround = Color(0xFFEDE6D6)
        val darkGround = Color(0xFF171A20)
        // Her case: white/light chosen ink on a light beige ground stays literal in colour and
        // only gains a fine automatic dark outline.
        assertTrue(themeTextNeedsOutline(Color.White, lightGround))
        assertEquals(Color(0xFF1F1E1D), themeTextOutlineColor(Color.White, lightGround))
        // Symmetric: dark ink on a dark ground gets the automatic light outline.
        assertTrue(themeTextNeedsOutline(Color(0xFF232323), darkGround))
        assertEquals(Color(0xFFFBFAF6), themeTextOutlineColor(Color(0xFF232323), darkGround))
        // Enough contrast: no outline at all, even if a colour was picked.
        assertFalse(themeTextNeedsOutline(Color(0xFF232323), Color.White))
        assertEquals(null, themeTextOutlineColor(Color(0xFF232323), Color.White, Color(0xFFD64541)))
        // A picked outline colour wins whenever an outline is drawn.
        assertEquals(Color(0xFFD64541), themeTextOutlineColor(Color.White, lightGround, Color(0xFFD64541)))
        // Fine at every size, clamped so small text is not thickened into mush.
        assertEquals(.7f, themeTextOutlineWidthDp(4f), .001f)
        assertEquals(1.05f, themeTextOutlineWidthDp(15f), .001f)
        assertEquals(1.6f, themeTextOutlineWidthDp(40f), .001f)
    }

    @Test
    fun themeFontOnlyManagesInterfaceTextNeverEditorOrReaderNoteText() {
        // 主题字体只管界面/系统文字。编辑与阅读里的笔记内容只认编辑里保存的字体键；
        // 没选过（空白/default）保持系统默认，绝不回落到 themeFontKey。
        assertEquals("default", noteContentFontKey(""))
        assertEquals("default", noteContentFontKey("default"))
        assertEquals("serif", noteContentFontKey("serif"))
        assertEquals("user:abc", noteContentFontKey("user:abc"))
        val editor = File("src/main/java/com/zilo1002/cangxia/ui/editor/EditorScreen.kt").readText()
        val reader = File("src/main/java/com/zilo1002/cangxia/ui/preview/PreviewScreen.kt").readText()
        assertTrue(editor.contains("noteContentFontKey(fontFamily)"))
        assertTrue(reader.contains("noteContentFontKey(noteFontKey)"))
        assertFalse(editor.contains(".themeFontKey"))
        assertFalse(reader.contains(".themeFontKey"))
        // 主题字体颜色同理：编辑/阅读笔记字色只认编辑设置，代码里不再读 themeTextColor。
        assertFalse(editor.contains(".themeTextColor"))
        assertFalse(reader.contains(".themeTextColor"))
        // 编辑里的时间设置是界面控件：用主题墨色，并跟随自定义主题的描边开关。
        assertEquals(2, Regex("forceOutline = CangxiaPalettes.current.key").findAll(editor).count())
        val timeDialog = File("src/main/java/com/zilo1002/cangxia/ui/editor/EditorDialogs.kt").readText()
        assertTrue(timeDialog.contains("forceOutline = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key"))
        // 主题预览里的样例笔记同样不是界面文字，不跟候选主题字体走。
        val dialog = File("src/main/java/com/zilo1002/cangxia/ui/home/UserThemeDialog.kt").readText()
        assertEquals(8, Regex("fontFamily = previewNoteFontFamily").findAll(dialog).count())
    }

    @Test
    fun homeCardContentMirrorsReadingFontAndColourNeverTheme() {
        // 2.5.1.5 corrected direction: home per-note card title/preview copy that note's reading
        // font/colour. Blank reading font means the system default — never the theme font.
        assertEquals("default", readingCardFontKey(""))
        assertEquals("default", readingCardFontKey("  ".trim()))
        assertEquals("serif", readingCardFontKey("serif"))
        val lightPaper = Color(0xFFFBFAF6)
        val darkText = Color(0xFF232323)
        // No self-chosen reading colour (sentinel #1F1E1D): the paper's own text colour is used
        // literally (a white theme colour must not leak into the card).
        assertEquals(darkText, readingCardTextColor("#1F1E1D", darkText, lightPaper))
        // A self-chosen reading colour is honoured under the same in-note readability flip as
        // reading mode: light-on-light flips dark, dark-on-dark flips light.
        assertEquals(Color(0xFF1F1E1D), readingCardTextColor("#FFFFFF", darkText, lightPaper))
        assertEquals(Color(0xFFFBFAF6), readingCardTextColor("#232323", darkText, Color(0xFF171A20)))
        // A readable self-chosen colour passes through exactly; junk falls back to the paper ink.
        assertEquals(Color(0xFF3F7D5C), readingCardTextColor("#3F7D5C", darkText, lightPaper))
        assertEquals(darkText, readingCardTextColor("not-a-colour", darkText, lightPaper))
    }

    @Test
    fun clearingTheCacheLeavesLettersFontsAndBackups() {
        val media = File(context.filesDir, "media").apply { mkdirs() }.resolve("keep.jpg").apply { writeText("x") }
        val pdf = File(context.cacheDir, "pdf").apply { mkdirs() }.resolve("a.pdf").apply { writeText("12345") }
        val restoring = File(context.cacheDir, "restore-1").apply { mkdirs() }.resolve("x").apply { writeText("1") }
        val freed = CacheCleaner.clear(context)
        assertTrue(freed >= 5)
        assertFalse(pdf.exists())
        assertTrue(media.exists())
        assertTrue(restoring.exists())
    }
    @Test
    fun measuredMediaAspectFillsTheMediaAreaExactly() {
        // 2.4.8.9: with the measured media aspect, the original/9:16 playback box is the whole
        // media area (no canvas-colour side bars), at any size; degenerate areas give NaN.
        for (size in listOf(360f to 640f, 411f to 891f, 320f to 1200f)) {
            val aspect = splashMeasuredMediaAspect(size.first, size.second)
            val box = splashPlaybackBoxSize(size.first.dp, size.second.dp, 800, 600, SplashConfig.RATIO_ORIGINAL, aspect)
            assertEquals(size.first, box.first.value, .01f)
            assertEquals(size.second, box.second.value, .01f)
            val box916 = splashPlaybackBoxSize(size.first.dp, size.second.dp, 800, 600, "9:16", aspect)
            assertEquals(size.first, box916.first.value, .01f)
            assertEquals(size.second, box916.second.value, .01f)
        }
        assertTrue(splashMeasuredMediaAspect(0f, 640f).isNaN())
        assertTrue(splashMeasuredMediaAspect(360f, 0f).isNaN())
    }

    @Test
    fun playbackCanvasFallbackCountsTheNavigationInset() {
        // 2.4.8.9: before any measured playback, the fallback strip is the custom strip height
        // plus the real navigation inset (what SplashOverlay draws); no strip means full screen.
        val custom = SplashConfig(text = "hi", textVisible = true, textStripDp = 72)
        val withNav = splashPlayCanvasAspect(1080, 2400, 3f, custom, 120)
        assertEquals(1080f / (2400f - 72f * 3f - 120f), withNav, .001f)
        val noNav = splashPlayCanvasAspect(1080, 2400, 3f, custom, 0)
        assertEquals(1080f / (2400f - 72f * 3f), noNav, .001f)
        val hidden = splashPlayCanvasAspect(1080, 2400, 3f, custom.copy(textVisible = false), 120)
        assertEquals(1080f / 2400f, hidden, .001f)
    }

    @Test
    fun mediaAspectKeyAndCacheSeparateStripConfigs() {
        val base = SplashConfig(text = "hi", textVisible = true, textStripDp = 72, textSize = 1)
        val key = splashMediaAspectKey(1080, 2400, base)
        assertEquals(key, splashMediaAspectKey(1080, 2400, base.copy()))
        assertFalse(key == splashMediaAspectKey(1080, 2400, base.copy(textStripDp = 90)))
        assertFalse(key == splashMediaAspectKey(1080, 2400, base.copy(textVisible = false)))
        assertFalse(key == splashMediaAspectKey(1080, 2400, base.copy(textSize = 2)))
        assertFalse(key == splashMediaAspectKey(720, 1600, base))
        SplashStore.saveMeasuredMediaAspect(context, key, .45f)
        assertEquals(.45f, SplashStore.loadMeasuredMediaAspect(context, key)!!, .001f)
        assertTrue(SplashStore.loadMeasuredMediaAspect(context, key + "x") == null)
        SplashStore.saveMeasuredMediaAspect(context, key, Float.NaN)
        assertEquals(.45f, SplashStore.loadMeasuredMediaAspect(context, key)!!, .001f)
    }

    @Test
    fun multiGroundOutlineWhenAnyGroundFails() {
        val light = Color(0xFFEDE6D6)
        val dark = Color(0xFF171A20)
        // White ink reads on the dark ground but vanishes on the light one: any failing ground
        // means an outline, picked against the worst (light) ground -> automatic dark.
        assertTrue(themeTextNeedsOutlineMulti(Color.White, listOf(dark, light)))
        assertEquals(Color(0xFF1F1E1D), themeTextOutlineColorMulti(Color.White, listOf(dark, light)))
        // Symmetric: dark ink fails on the dark ground -> automatic light outline.
        assertTrue(themeTextNeedsOutlineMulti(Color(0xFF232323), listOf(Color.White, dark)))
        assertEquals(Color(0xFFFBFAF6), themeTextOutlineColorMulti(Color(0xFF232323), listOf(Color.White, dark)))
        // Readable on every ground: no outline. No grounds at all: no outline either.
        assertFalse(themeTextNeedsOutlineMulti(Color.White, listOf(dark, Color(0xFF232323))))
        assertEquals(null, themeTextOutlineColorMulti(Color.White, listOf(dark)))
        assertFalse(themeTextNeedsOutlineMulti(Color.White, emptyList()))
        assertEquals(null, themeTextOutlineColorMulti(Color.White, emptyList()))
        // A picked outline colour still wins over several grounds.
        assertEquals(Color(0xFFD64541), themeTextOutlineColorMulti(Color.White, listOf(dark, light), Color(0xFFD64541)))
    }

    @Test
    fun pictureExtremesAndBackdropGrounds() {
        val black = 0xFF000000.toInt()
        val white = 0xFFFFFFFF.toInt()
        // 18 dark + 2 light pixels: extremes are the decile averages at both ends.
        val pixels = IntArray(20) { if (it < 18) black else white }
        val (lightExtreme, darkExtreme) = extremeColorsOfPixels(pixels)
        assertEquals(Color(0xFFFFFFFF), lightExtreme)
        assertEquals(Color(0xFF000000), darkExtreme)
        // Empty input counts as mid-grey both ways.
        val (emptyLight, emptyDark) = extremeColorsOfPixels(intArrayOf())
        assertEquals(Color(0xFF808080), emptyLight)
        assertEquals(Color(0xFF808080), emptyDark)
        // No picture sample: just the base background. A fully opaque picture (transparency 0)
        // contributes every sample as its own ground; fully transparent contributes none.
        val bg = Color(0xFF101010)
        assertEquals(listOf(bg), backdropOutlineGrounds(bg, null, null, null, 0f))
        val grounds = backdropOutlineGrounds(bg, Color(0xFF202020), Color(0xFFEEEEEE), Color(0xFF000000), 0f)
        assertEquals(listOf(Color(0xFF202020), Color(0xFFEEEEEE), Color(0xFF000000)), grounds)
        assertEquals(listOf(bg), backdropOutlineGrounds(bg, Color(0xFFEEEEEE), null, null, 1f))
    }

    @Test
    fun explicitCardMaterialPickStoredLegacyStaysNull() {
        val base = CangxiaPalettes.options.firstOrNull { it.key == "warm" } ?: CangxiaPalettes.options.first()
        // Legacy archive (no pick): display follows the base theme, but nothing explicit is stored,
        // so home paths keep their old gating while the look is unchanged.
        val legacy = UserTheme.palette(UserThemeConfig(base = "warm", cardMaterial = ""))
        assertEquals(null, legacy.card.material)
        assertEquals(base.card.effectiveMaterial, legacy.card.effectiveMaterial)
        // An explicit pick is stored as-is and drives the surface everywhere.
        val solid = UserTheme.palette(UserThemeConfig(base = "warm", cardMaterial = "solid"))
        assertEquals(ThemeCardMaterial.SOLID, solid.card.material)
        assertEquals(solid.paper, themeCardSurfaceColor(solid))
        val glass = UserTheme.palette(UserThemeConfig(base = "warm", cardMaterial = "glass", glassIntensity = 1f))
        assertEquals(ThemeCardMaterial.GLASS, glass.card.material)
        assertEquals(.95f, themeCardSurfaceColor(glass).alpha, .001f)
        val clear = UserTheme.palette(UserThemeConfig(base = "warm", cardMaterial = "transparent"))
        assertEquals(ThemeCardMaterial.TRANSPARENT, clear.card.material)
        assertEquals(Color.Transparent, themeCardSurfaceColor(clear))
        // Junk never survives a save/parse round trip, and the palette treats it as legacy.
        val junk = UserThemeConfig.parse(UserThemeConfig(base = "warm", cardMaterial = "junk").encode())
        assertEquals("", junk?.cardMaterial)
        assertEquals(null, UserTheme.palette(UserThemeConfig(base = "warm", cardMaterial = "junk")).card.material)
    }

    // 2.5.5.11: video splash path only - the opening frame, its rotation, and the timer gate.
    @Test
    fun splashVideoRotationNormalisesFlags() {
        assertEquals(0, splashRotationDegrees(null))
        assertEquals(0, splashRotationDegrees(""))
        assertEquals(0, splashRotationDegrees("0"))
        assertEquals(90, splashRotationDegrees("90"))
        assertEquals(180, splashRotationDegrees("180"))
        assertEquals(270, splashRotationDegrees("270"))
        assertEquals(270, splashRotationDegrees("-90"))
        assertEquals(90, splashRotationDegrees(" 450 "))
        assertEquals(0, splashRotationDegrees("45"))
        assertEquals(0, splashRotationDegrees("junk"))
    }

    @Test
    fun splashVideoDisplayDimsSwapSidewaysFrames() {
        assertEquals(1080 to 1920, splashDisplayDims(1920, 1080, 90))
        assertEquals(1080 to 1920, splashDisplayDims(1920, 1080, 270))
        assertEquals(1920 to 1080, splashDisplayDims(1920, 1080, 0))
        assertEquals(1920 to 1080, splashDisplayDims(1920, 1080, 180))
        assertEquals(0 to 1080, splashDisplayDims(0, 1080, 90))
    }

    @Test
    fun splashVideoTimerWaitsForFirstRenderedFrame() {
        // Neither rendered nor failed: the splash clock must not run yet, so prepare latency
        // cannot eat the showing time while the preparing surface sits under the cover frame.
        assertFalse(splashVideoTimerReady(renderingStarted = false, failed = false))
        assertTrue(splashVideoTimerReady(renderingStarted = true, failed = false))
        assertTrue(splashVideoTimerReady(renderingStarted = false, failed = true))
        assertTrue(splashVideoTimerReady(renderingStarted = true, failed = true))
        assertEquals(10_000L, splashVideoWatchdogMs())
        assertEquals(SPLASH_VIDEO_PREPARE_TIMEOUT_MS, splashVideoWatchdogMs())
    }

    @Test
    fun splashCoverDimsCapLongSideKeepingAspect() {
        // 2.5.5.12: the cover decodes capped so a full-size first-frame grab cannot stall
        // the opening for seconds; aspect is kept so playback framing does not change.
        assertEquals(1600 to 900, splashCoverScaledDims(1920, 1080))
        assertEquals(720 to 1600, splashCoverScaledDims(1080, 2400))
        assertEquals(800 to 600, splashCoverScaledDims(800, 600))
        assertEquals(1600 to 900, splashCoverScaledDims(1600, 900))
        assertEquals(1000 to 750, splashCoverScaledDims(4000, 3000, 1000))
        assertEquals(0 to 1080, splashCoverScaledDims(0, 1080))
        assertEquals(1080 to 0, splashCoverScaledDims(1080, 0))
    }

    @Test
    fun customThemeOutlineCoversAllInterfaceTextExceptNoteContent() {
        // Writer's rule: outline on = every interface glyph outlined (even readable ink),
        // off = none; editor/reader note content is exempt via outlineEnabledOverride=false
        // at its call sites. Built-in themes keep readability-only outlines.
        val light = Color(0xFFFBF8F1)
        val darkInk = Color(0xFF232323)
        // Automatic outline on readable dark ink / light ground must contrast with BOTH —
        // near-black would be drawn invisibly and read as "system text has no outline".
        val auto = resolveThemeOutlineColor(darkInk, listOf(light), null, enabled = true, always = true,
            autoCandidates = listOf(Color(0xFF356B57)))!!
        assertEquals(Color(0xFF356B57), auto)
        assertTrue(contrastRatio(auto, darkInk) > 2f)
        assertTrue(contrastRatio(auto, light) > 2f)
        assertEquals(Color(0xFFD64541),
            resolveThemeOutlineColor(darkInk, listOf(light), Color(0xFFD64541), enabled = true, always = true))
        assertEquals(null,
            resolveThemeOutlineColor(darkInk, listOf(light), null, enabled = false, always = true))
        assertEquals(null,
            resolveThemeOutlineColor(darkInk, listOf(light), null, enabled = true, always = false))
        val reader = File("src/main/java/com/zilo1002/cangxia/ui/preview/PreviewScreen.kt").readText()
        assertEquals(4, Regex("outlineEnabledOverride = false").findAll(reader).count())
        val dialog = File("src/main/java/com/zilo1002/cangxia/ui/home/UserThemeDialog.kt").readText()
        assertEquals(8, dialog.lines().count { "previewNoteFontFamily" in it && "outlineEnabledOverride = false" in it })
    }

    @Test
    fun splashVideoCoverCacheNameIsStableAndSafe() {
        // Recorded launch: ~8 black frames while the retriever decoded the cover on cold
        // start, then the picture popped in. The decoded cover is now cached as a JPEG keyed
        // by the timestamp-unique splash file name, and the cover fades in/out at hand-over.
        assertEquals("splash_123.mp4.cover.jpg", SplashStore.coverCacheName("splash_123.mp4"))
        assertEquals("a_b_c.mp4.cover.jpg", SplashStore.coverCacheName("a/b c.mp4"))
        val splash = File("src/main/java/com/zilo1002/cangxia/ui/splash/Splash.kt").readText()
        assertTrue(splash.contains("splashFirstFrameCached(context, file, cfg.type)"))
        assertTrue(splash.contains("Modifier.fillMaxSize().alpha(coverAlpha)"))
        // No background frame: fast covers decode synchronously before the first frame
        // and the cover snaps in opaque instead of fading over the canvas colour.
        assertTrue(splash.contains("fun preloadSync(context: Context, cfg: SplashConfig)"))
        assertTrue(splash.contains("coverAlphaAnim.snapTo(1f)"))
        val main = File("src/main/java/com/zilo1002/cangxia/MainActivity.kt").readText()
        assertTrue(main.contains("SplashPreload.preloadSync(applicationContext, splashCfg)"))
    }

    @Test
    fun splashVideoCropOpensOnCoverAndPlaysWithSameTransform() {
        // 2.5.6.4 (video path only): a picked video must reach the same crop page an
        // image does - the button/page gate is file present + cover bitmap available,
        // for image and video alike, and nothing opens on a blank canvas before the
        // preload decode settles.
        assertTrue(splashCropMayOpen(hasFile = true, hasBitmap = true))
        assertFalse(splashCropMayOpen(hasFile = true, hasBitmap = false))
        assertFalse(splashCropMayOpen(hasFile = false, hasBitmap = true))
        assertFalse(splashCropMayOpen(hasFile = false, hasBitmap = false))
        // What the crop page saves for a video travels in the same config fields
        // playback already reads, and survives the store round-trip unchanged.
        val cfg = SplashConfig(
            enabled = true, type = "video", file = "a.mp4",
            scale = 1.8f, ratio = "9:16", offsetX = 0.5f, offsetY = -0.25f, bgColor = "#112233",
        )
        assertEquals(cfg, SplashConfig.parse(cfg.encode()))
        // Playback applies that saved transform to the live video and to its cover
        // through one geometry: at scale 1 a 720x1280 video fits its 9:16 box whole
        // (no auto-crop), her own pinch at 1.5x draws at exactly 1.5x the fit size,
        // and the saved offsets are half-overflow fractions of that drawn size.
        val box = splashPlaybackBoxSize(360.dp, 640.dp, 720, 1280, "9:16")
        assertEquals(360f, box.first.value, .01f)
        assertEquals(640f, box.second.value, .01f)
        val fit = splashPlaybackDisplaySize(360.dp, 640.dp, 720, 1280, "9:16", 1f)
        assertEquals(box.first, fit.first)
        assertEquals(box.second, fit.second)
        val zoomed = splashPlaybackDisplaySize(360.dp, 640.dp, 720, 1280, "9:16", 1.5f)
        assertEquals(540f, zoomed.first.value, .01f)
        assertEquals(960f, zoomed.second.value, .01f)
        assertEquals(90f, splashImageOffset(zoomed.first, box.first, 1f).value, .01f)
        assertEquals(-160f, splashImageOffset(zoomed.second, box.second, -1f).value, .01f)
        // A preset ratio only re-scales the whole video into its box at scale 1 -
        // the picture never loses an edge to the ratio itself.
        val presetBox = splashPlaybackBoxSize(360.dp, 640.dp, 720, 1280, "4:3")
        val preset = splashPlaybackDisplaySize(360.dp, 640.dp, 720, 1280, "4:3", 1f)
        assertEquals(270f, presetBox.second.value, .01f)
        assertEquals(270f, preset.second.value, .01f)
        assertEquals(151.875f, preset.first.value, .01f)
        assertTrue(preset.first <= presetBox.first && preset.second <= presetBox.second)
    }

    @Test
    fun splashVideoPlayerWaitsForCoverDecodeToSettle() {
        // 2.5.6.3 (video path only): while the cover frame is still decoding, the live player
        // must not be created - two decoders on one file is what starved the opening frames
        // black for seconds on device. Once settled (frame ready, failed, or timed out) it may.
        assertFalse(splashVideoPlayerMayStart(isVideo = true, coverSettled = false))
        assertTrue(splashVideoPlayerMayStart(isVideo = true, coverSettled = true))
        // The image path is never gated.
        assertTrue(splashVideoPlayerMayStart(isVideo = false, coverSettled = false))
        assertTrue(splashVideoPlayerMayStart(isVideo = false, coverSettled = true))
    }

    @Test
    fun splashVideoLiveGeometryMatchesPictureGeometryAtEverySavedZoom() {
        // 2.5.6.5 (video path only): the live video surfaces must frame exactly like
        // the cover picture / uploaded picture - same playback box, same drawn size,
        // same pan translation - at every zoom she can save, in the fullscreen area
        // and in the 300dp-capped settings preview, for every ratio preset and for
        // portrait, rotated-portrait, square and wide frames. The one difference the
        // 2.4.8.7 picture fix made - layout size is the scale-1 fit (never past the
        // box), zoom is a graphics-layer scale - is what lets the live TextureView
        // keep her framing instead of being coerced per-axis into a stretched rect.
        val canvas = 360f / 640f
        val areas = listOf(360f to 640f, 320f to 300f)
        val dims = listOf(720 to 1280, 1080 to 1920, 1000 to 1000, 1600 to 900)
        val scales = listOf(0.5f, 1f, 1.5f, 2f, 3f, 99f, Float.NaN)
        val offsets = listOf(0f to 0f, 1f to -1f, -1f to 0.5f, 0.5f to -0.5f)
        for ((aw, ah) in areas) {
            for (ratio in listOf("original", "9:16", "4:3", "3:4")) {
                for ((dw, dh) in dims) {
                    for (sc in scales) {
                        for ((ox, oy) in offsets) {
                            val g = splashVideoLiveGeometry(aw.dp, ah.dp, dw, dh, ratio, sc, ox, oy, canvas)
                            val where = "area=${aw}x$ah ratio=$ratio dims=${dw}x$dh scale=$sc off=$ox,$oy"
                            val box = splashPlaybackBoxSize(aw.dp, ah.dp, dw, dh, ratio, canvas)
                            assertEquals(where, box.first, g.boxW)
                            assertEquals(where, box.second, g.boxH)
                            val drawn = splashPlaybackDisplaySize(aw.dp, ah.dp, dw, dh, ratio, sc, canvas)
                            assertEquals(where, drawn.first, g.drawnW)
                            assertEquals(where, drawn.second, g.drawnH)
                            val fit = splashFitSize(box.first, box.second, dw, dh)
                            assertEquals(where, fit.first, g.layoutW)
                            assertEquals(where, fit.second, g.layoutH)
                            assertTrue(where, g.layoutW >= 0.dp && g.layoutH >= 0.dp)
                            assertTrue(where, g.layoutW * g.layerScale == g.drawnW)
                            assertTrue(where, g.layoutH * g.layerScale == g.drawnH)
                            assertEquals(where, splashClampedScale(sc), g.layerScale, .001f)
                            assertEquals(where, splashImageOffset(g.drawnW, g.boxW, ox), g.translationX)
                            assertEquals(where, splashImageOffset(g.drawnH, g.boxH, oy), g.translationY)
                            assertEquals(where, dw.toFloat() / dh.toFloat(), g.drawnW.value / g.drawnH.value, .001f)
                        }
                    }
                }
            }
        }
        // The zoomed-past-the-box state that broke the picture in 2.4.8.7, now on the
        // live video: drawn size overhangs the box on both axes, the layout never does.
        val zoomed = splashVideoLiveGeometry(360.dp, 640.dp, 1000, 1000, "original", 2f, -0.9f, 0f, canvas)
        assertEquals(720f, zoomed.drawnW.value, .01f)
        assertEquals(720f, zoomed.drawnH.value, .01f)
        assertTrue(zoomed.layoutW in 0.dp..zoomed.boxW && zoomed.layoutH in 0.dp..zoomed.boxH)
        assertEquals(-162f, zoomed.translationX.value, .01f)
        // Degenerate dims fall back to the whole area at 1x (the transient before any
        // size is known), never a crash or a zero-size surface.
        val bad = splashVideoLiveGeometry(360.dp, 640.dp, 0, 720, "original", 2f, 1f, 1f, canvas)
        assertEquals(360.dp, bad.boxW)
        assertEquals(640.dp, bad.boxH)
        assertEquals(360.dp, bad.layoutW)
        assertEquals(640.dp, bad.layoutH)
        assertEquals(1f, bad.layerScale, .001f)
        assertEquals(0.dp, bad.translationX)
        assertEquals(0.dp, bad.translationY)
    }

    @Test
    fun customThemeEditorFivePreviewsBubbleRowAndNoEntryFlash() {
        val dialog = File("src/main/java/com/zilo1002/cangxia/ui/home/UserThemeDialog.kt").readText()
        // Five preview pages: home / menu / toolbar / selection / reader menu.
        assertTrue(dialog.contains("(previewPage + 1) % 5"))
        assertTrue(dialog.contains("repeat(5)"))
        assertTrue(dialog.contains("R.string.user_theme_preview_selection"))
        assertTrue(dialog.contains("R.string.user_theme_preview_reader"))
        // Toolbar preview draws every style; reader preview shows five or all.
        for (style in listOf("NORMAL", "CAPSULE", "TWO_ROW", "TABS", "PANEL", "DOCK", "SIDE", "FAN", "DRAG", "DUAL")) {
            assertTrue(style, dialog.contains("ToolbarStyle.$style"))
        }
        assertTrue(dialog.contains("fun ToolbarStylePreview("))
        assertTrue(dialog.contains("fun ReaderMenuPreview("))
        assertTrue(dialog.contains("items.take(6)"))
        // The selection preview lives in the top pager, not as a box in the settings group.
        assertFalse(dialog.contains("height(215.dp)"))
        // Name field compact in the header (38dp), no full-width name field below.
        assertTrue(dialog.contains(".height(38.dp)"))
        // Entry flash: no dialog window animation/dim, first frame seeded with the picture.
        assertTrue(dialog.contains("BackHandler"))
        assertTrue(dialog.contains("UserTheme.peekPicture"))
        // Editor overlay must compose AFTER the drawer/home or home draws over
        // it and tapping 编辑 does nothing; dialog windows have no fade ghost.
        val home = File("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt").readText()
        assertTrue(home.indexOf("UserThemeOverlayHost(userThemeOpenState") > home.indexOf("ModalNavigationDrawer("))
        assertTrue(dialog.contains("zIndex(30f)"))
        // 2.6.5.2 full first frame: no staged entry (it showed only the header and an
        // empty preview box first); the picture is preloaded before the editor opens and
        // the visible control groups compose in the same frame (LazyColumn items).
        assertFalse(dialog.contains("entryStage"))
        assertTrue(home.contains("UserTheme.preloadPicture(context, null)"))
        assertTrue(home.contains("UserTheme.preloadPicture(context, id)"))
        assertTrue(dialog.contains("UserTheme.decodeDetailedExtremes(File(UserTheme.dir(context), name))"))
        assertFalse(dialog.contains("controlsReady"))
        assertTrue(dialog.contains("LazyColumn(Modifier.weight(1f)"))
        assertTrue(dialog.contains("item(key = \"theme-group-background\")"))
        assertTrue(dialog.contains("item(key = \"theme-group-font\")"))
        val chrome = File("src/main/java/com/zilo1002/cangxia/ui/theme/ScenePopupChrome.kt").readText()
        assertTrue(chrome.contains("setWindowAnimations(0)"))
        val dialogs = File("src/main/java/com/zilo1002/cangxia/ui/home/HomeDialogs.kt").readText()
        assertTrue(dialogs.contains("OpaqueOverlayDialog("))
        assertFalse(dialogs.contains("AlertDialog("))
        // Instant opaque drawer: no slide/drag overlap, scrim hides home.
        assertTrue(home.contains("gesturesEnabled = false"))
        assertTrue(home.contains("scrimColor = com.zilo1002.cangxia.ui.theme.CangxiaBackground.copy(alpha = 1f)"))
        assertFalse(home.contains("drawerState.close()"))
        assertFalse(home.contains("drawerState.open()"))
        // Theme entry direct like manual: editor opens same frame, no home frame.
        assertTrue(home.contains("userThemeOpenState.value = true; settingsOpen = false"))
        assertFalse(home.contains("withFrameNanos {}; androidx.compose.runtime.withFrameNanos {}; userThemeOpenState"))
        val theme = File("src/main/java/com/zilo1002/cangxia/ui/theme/UserTheme.kt").readText()
        assertTrue(theme.contains("fun peekPicture("))
        // Bubble selection: one row, uniform 32dp bubbles around 18dp icons, no stagger.
        val topBar = File("src/main/java/com/zilo1002/cangxia/ui/home/HomeTopBar.kt").readText()
        assertTrue(topBar.contains("Modifier.size(32.dp)"))
        assertTrue(topBar.contains("Modifier.size(18.dp)"))
        // Overlay is a hit target (no click-through to notes) but never consumes, so the list scrolls (2.6.5.9); opaque.
        assertTrue(dialog.contains("while (true) awaitPointerEvent()"))
        assertFalse(dialog.contains("awaitPointerEvent().changes.forEach { it.consume() }"))
        assertTrue(dialog.contains("surface.copy(alpha = 1f)"))
        assertTrue(dialog.contains("import androidx.compose.ui.input.pointer.pointerInput"))
        val drawer = File("src/main/java/com/zilo1002/cangxia/ui/home/HomeDrawer.kt").readText()
        assertTrue(drawer.contains("drawerContainerColor = opaqueOver("))
        assertFalse(topBar.contains("index % 2"))
        // Six locales carry the two new preview labels.
        for (folder in listOf("values", "values-zh", "values-zh-rTW", "values-zh-rHK", "values-ja", "values-ko")) {
            val xml = File("src/main/res/$folder/strings.xml").readText()
            assertTrue(folder, xml.contains("name=\"user_theme_preview_selection\""))
            assertTrue(folder, xml.contains("name=\"user_theme_preview_reader\""))
        }
        // Every dialog in the app drops the platform fade (no exit ghosting anywhere).
        File("src/main/java").walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            val text = file.readText()
            if (text.contains("AlertDialog(") || Regex("(?<![A-Za-z])Dialog\\(").containsMatchIn(text)) {
                assertTrue(file.path, text.contains("CleanDialogWindow()"))
            }
        }
    }

    @Test
    fun entryStagingIsolatesHomeAndDefersSplashPlayer() {
        val home = File("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt").readText()
        // The overlays' open flags are read only inside their tiny hosts, so
        // flipping one never recomposes the whole home body in the entry frame.
        assertTrue(home.contains("val splashOpenState = remember { mutableStateOf(false) }"))
        assertTrue(home.contains("val userThemeOpenState = remember { mutableStateOf(false) }"))
        assertTrue(home.contains("private fun UserThemeOverlayHost("))
        assertTrue(home.contains("private fun SplashSettingsHost("))
        assertTrue(home.contains("if (openState.value) UserThemeDialog("))
        assertFalse(home.contains("if (userThemeOpen)"))
        assertFalse(home.contains("if (splashOpen)"))
        val splash = File("src/main/java/com/zilo1002/cangxia/ui/splash/Splash.kt").readText()
        // Splash entry stages: shell, preview+strip, controls, video player -
        // the TextureView/MediaPlayer no longer shares the controls' frame.
        // 2.6.5.2: controls in the first frame (stage 2 at entry), only the video player waits.
        assertTrue(splash.contains("var entryStage by remember { mutableIntStateOf(2) }"))
        assertTrue(splash.contains("withFrameNanos { }; entryStage = 3"))
        assertTrue(splash.contains("if (entryStage >= 2)"))
        assertTrue(splash.contains("if (entryStage >= 3) AndroidView("))
        assertFalse(splash.contains("entryFrameDrawn"))
        // Splash settings is a direct same-window opaque page (feature intact).
        assertTrue(splash.contains("zIndex(20f).background(CangxiaBackground.copy(alpha = 1f))"))
        assertFalse(splash.contains("Dialog(onDismissRequest = onDismiss"))
        // Canvas aspect prefs read is memoized per key, not per recomposition.
        assertTrue(splash.contains("return remember(key) {"))
        assertTrue(splash.contains("SplashStore.loadMeasuredMediaAspect(context, key) ?: run {"))
        // Preview file path does no mkdirs disk stat on the entry frame.
        assertTrue(splash.contains("fun file(context: Context, fileName: String): File"))
        assertTrue(splash.contains("SplashStore.file(context, cfg.file)"))
        assertFalse(splash.contains("remember(cfg.file) { File(SplashStore.dir"))
    }

}
