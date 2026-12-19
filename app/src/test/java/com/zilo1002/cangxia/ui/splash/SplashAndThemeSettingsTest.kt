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
    fun splashPlaybackFillsTheScreenWithoutBlackBars() {
        // 2.4.8.2, from her two playback screenshots: the framed box was centred in the screen
        // area, so a wide picture showed huge canvas bars above/below and even a picture whose
        // aspect was merely close to the screen's kept a thin black border all round. Playback
        // now grows the crop frame to cover the whole area (overflow cropped), keeping the
        // editor's saved scale/pan meaning. Area below is a portrait screen minus the text strip.
        // Tall original picture: fills the width, height overflows.
        val tall = splashFullscreenDisplaySize(360.dp, 640.dp, 1012, 2252, "original", 1f)
        assertEquals(360f, tall.first.value, .2f)
        assertEquals(801.18f, tall.second.value, .2f)
        // A suitable portrait photo (3:4): no thin border - it fills the height, sides cropped.
        val suitable = splashFullscreenDisplaySize(360.dp, 640.dp, 900, 1200, "original", 1f)
        assertEquals(480f, suitable.first.value, .01f)
        assertEquals(640f, suitable.second.value, .01f)
        // Wide original picture: fills the height, width overflows (no top/bottom bars).
        val wide = splashFullscreenDisplaySize(360.dp, 640.dp, 1600, 900, "original", 1f)
        assertEquals(1137.78f, wide.first.value, .2f)
        assertEquals(640f, wide.second.value, .2f)
        // Preset ratios cover too: a 9:16 frame on this area already matches it, a 16:9 frame
        // is grown until it covers the tall area (sides cropped).
        val presetTall = splashFullscreenDisplaySize(360.dp, 640.dp, 1600, 900, "9:16", 1f)
        assertEquals(1137.78f, presetTall.first.value, .2f)
        assertEquals(640f, presetTall.second.value, .2f)
        val presetWide = splashFullscreenDisplaySize(360.dp, 640.dp, 1012, 2252, "16:9", 1f)
        assertTrue(presetWide.first.value >= 360f)
        assertTrue(presetWide.second.value >= 640f)
        assertEquals(1137.78f, presetWide.first.value, .2f)
        assertEquals(2531.89f, presetWide.second.value, 1f)
        // Every scale-1 case above covers the area, so no canvas colour can show as a border.
        for (size in listOf(tall, suitable, wide, presetTall, presetWide)) {
            assertTrue(size.first.value >= 360f - .01f)
            assertTrue(size.second.value >= 640f - .01f)
        }
        // The settings preview passes the frame box itself as the area, so the cover factor is
        // 1 there and the preview rendering is unchanged; degenerate sizes fall back to 1 too.
        assertEquals(1f, splashFullscreenCoverScale(350.dp, 196.875.dp, 350.dp, 196.875.dp), .01f)
        assertEquals(1f, splashFullscreenCoverScale(0.dp, 640.dp, 360.dp, 640.dp), .01f)
        // Saved pan offsets scale with the grown frame, in both overflow directions.
        assertEquals(360f, splashFullscreenOffset(720.dp, 360.dp, 1f, 2f).value, .01f)
        assertEquals(-360f, splashFullscreenOffset(720.dp, 360.dp, -1f, 2f).value, .01f)
        assertEquals(180f, splashFullscreenOffset(180.dp, 360.dp, 1f, 2f).value, .01f)
        // Shrinking below scale 1 in the crop page still shrinks the fullscreen picture too
        // (the chosen canvas colour then fills the rest of the screen - her explicit choice).
        val shrunk = splashFullscreenDisplaySize(360.dp, 640.dp, 900, 1200, "original", .5f)
        assertEquals(240f, shrunk.first.value, .01f)
        assertEquals(320f, shrunk.second.value, .01f)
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
