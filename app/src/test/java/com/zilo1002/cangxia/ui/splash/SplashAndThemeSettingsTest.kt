package com.zilo1002.cangxia.ui.splash

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.UserThemeConfig
import com.zilo1002.cangxia.ui.theme.contrastRatio
import com.zilo1002.cangxia.ui.theme.readableInk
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
    fun splashCoverFillsTheFrameLikeAGalleryEditor() {
        // 2.4.7, from her two screen recordings: in the gallery editor the frame is drawn first
        // (the picture's own aspect for original, the chosen ratio otherwise) and the picture
        // fills it; pinching then moves the picture inside the fixed frame instead of the
        // fit-sized picture having to overflow the box (and look cropped) to get bigger.
        // Her tall collage (1012x2252) in a 9:16 frame (360x640): fills the width, height overflows.
        val tallBox = splashCropBoxSize(360.dp, 800.dp, splashRatioAspect("9:16", 1012, 2252))
        val tallCover = splashCoverSize(tallBox.first, tallBox.second, 1012, 2252)
        assertEquals(360f, tallCover.first.value, .01f)
        assertEquals(801.18f, tallCover.second.value, .1f)
        // A wide picture in the same tall frame: fills the height, width overflows.
        val wideCover = splashCoverSize(tallBox.first, tallBox.second, 1600, 900)
        assertEquals(1137.78f, wideCover.first.value, .1f)
        assertEquals(640f, wideCover.second.value, .01f)
        // Scale still multiplies the cover size and clamps to the offered range.
        val zoomed = splashCropDisplaySize(tallBox.first, tallBox.second, 1012, 2252, 2f)
        assertEquals(720f, zoomed.first.value, .01f)
        assertEquals(1602.37f, zoomed.second.value, .2f)
        val shrunk = splashCropDisplaySize(tallBox.first, tallBox.second, 1012, 2252, .5f)
        assertEquals(180f, shrunk.first.value, .01f)
        assertEquals(400.59f, shrunk.second.value, .1f)
        val clamped = splashCropDisplaySize(tallBox.first, tallBox.second, 1012, 2252, 9f)
        assertEquals(1080f, clamped.first.value, .01f)
        // Degenerate dimensions fall back to the full box.
        val bad = splashCoverSize(360.dp, 640.dp, 0, 900)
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
        // 2.4.8.3, reverting 2.4.8.2: she installed it and a whole chunk of her 9:16 picture was
        // missing - playback must never crop her photo on its own. What plays is exactly what the
        // crop page framed (the editor size inside the frame box, centred in the area): at scale 1
        // an "original" picture shows whole inside its own-aspect box, and only her own saved pinch
        // zoom ever pushes picture past the frame. Area below is a portrait screen minus the text
        // strip (360x640); where the frame's aspect differs from the area's, the chosen canvas
        // colour fills the difference - the accepted price of no automatic cropping.
        fun editorSize(areaW: Int, areaH: Int, imageW: Int, imageH: Int, ratio: String, scale: Float): Pair<androidx.compose.ui.unit.Dp, androidx.compose.ui.unit.Dp> {
            val box = splashCropBoxSize(areaW.dp, areaH.dp, splashRatioAspect(ratio, imageW, imageH))
            return if (splashNormalizeRatio(ratio) != SplashConfig.RATIO_ORIGINAL)
                splashCropDisplaySize(box.first, box.second, imageW, imageH, scale)
            else splashDisplaySize(box.first, box.second, imageW, imageH, scale)
        }
        // Tall original (1012x2252): whole picture inside its box, nothing cropped.
        val tallBox = splashCropBoxSize(360.dp, 640.dp, splashRatioAspect("original", 1012, 2252))
        val tall = editorSize(360, 640, 1012, 2252, "original", 1f)
        assertEquals(tallBox.first, tall.first)
        assertEquals(tallBox.second, tall.second)
        // Wide original and a suitable portrait: likewise shown whole at scale 1.
        for ((w, h) in listOf(1600 to 900, 900 to 1200)) {
            val box = splashCropBoxSize(360.dp, 640.dp, splashRatioAspect("original", w, h))
            val size = editorSize(360, 640, w, h, "original", 1f)
            assertEquals(box.first, size.first)
            assertEquals(box.second, size.second)
        }
        // Her own pinch zoom is honoured exactly: scale 2 draws the picture at twice the box,
        // and only that saved zoom (never playback) crops the overflow.
        val zoomed = editorSize(360, 640, 1012, 2252, "original", 2f)
        assertEquals(tallBox.first * 2f, zoomed.first)
        assertEquals(tallBox.second * 2f, zoomed.second)
        // The 9:16 case she lost a chunk on: playback does not grow the frame - a wide picture's
        // editor display keeps exactly the frame height she chose in the crop page, so no extra
        // top/bottom chunk is removed beyond the 9:16 frame itself.
        val frame916 = splashCropBoxSize(360.dp, 600.dp, splashRatioAspect("9:16", 1600, 900))
        assertEquals(337.5f, frame916.first.value, .01f)
        assertEquals(600f, frame916.second.value, .01f)
        val preset = editorSize(360, 600, 1600, 900, "9:16", 1f)
        assertEquals(600f, preset.second.value, .01f)
        assertEquals(1066.67f, preset.first.value, .2f)
        // Shrinking below scale 1 in the crop page still shrinks the played picture too (her
        // explicit choice; the chosen canvas colour fills the rest of the frame).
        val shrunk = editorSize(360, 640, 900, 1200, "original", .5f)
        assertEquals(180f, shrunk.first.value, .01f)
        assertEquals(240f, shrunk.second.value, .01f)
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
}
