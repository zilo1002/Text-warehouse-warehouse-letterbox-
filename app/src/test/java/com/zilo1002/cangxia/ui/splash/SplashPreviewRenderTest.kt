package com.zilo1002.cangxia.ui.splash

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 2.4.8.8: actual-render regression test for the splash preview drawing (2.4.8.7's
 * fixed-fit-layout + graphicsLayer mechanism), from her reports that any pinch zoom
 * in the crop page made the preview show a different framing (canvas band on one
 * side, opposite side cut) while switching ratio at 1x was fine. Pure-geometry
 * tests cannot see Compose layout coercion or graphicsLayer behaviour, so this
 * renders the real [SplashAdaptiveImage] in Robolectric (native graphics) and
 * samples pixels: a 200x200 green picture in a 360x640 box.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp")
class SplashPreviewRenderTest {

    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun greenBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(android.graphics.Color.rgb(0, 170, 0))
        return bmp
    }

    private fun isGreen(px: Int): Boolean =
        android.graphics.Color.green(px) > 100 && android.graphics.Color.red(px) < 90 && android.graphics.Color.blue(px) < 90

    private fun isCanvas(px: Int): Boolean =
        android.graphics.Color.red(px) > 150 && android.graphics.Color.green(px) < 90

    private fun samples(label: String, scale: Float, offX: Float, offY: Float): Map<String, Int> {
        val bmp = greenBitmap()
        composeRule.setContent {
            Box(Modifier.size(360.dp, 640.dp)) {
                SplashAdaptiveImage(bmp.asImageBitmap(), scale, "#FF0000", Modifier.fillMaxSize(), "original", offX, offY)
            }
        }
        composeRule.waitForIdle()
        val decor = composeRule.activity.window.decorView
        val d = composeRule.activity.resources.displayMetrics.density
        val dw = (360 * d).toInt().coerceAtLeast(1); val dh = (640 * d).toInt().coerceAtLeast(1)
        decor.measure(android.view.View.MeasureSpec.makeMeasureSpec(dw, android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(dh, android.view.View.MeasureSpec.EXACTLY))
        decor.layout(0, 0, dw, dh)
        composeRule.waitForIdle()
        val shot = Bitmap.createBitmap(dw, dh, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(shot))
        val w = shot.width; val h = shot.height
        fun px(fx: Double, fy: Double): Int = shot.getPixel((w * fx).toInt().coerceIn(0, w - 1), (h * fy).toInt().coerceIn(0, h - 1))
        val m = mapOf("l05" to px(0.05, 0.5), "r25" to px(0.25, 0.5), "c50" to px(0.5, 0.5), "r75" to px(0.75, 0.5), "r95" to px(0.95, 0.5), "t05" to px(0.5, 0.05), "b95" to px(0.5, 0.95))
        return m
    }

    @Test
    fun zoomedInCoversRightEdge() {
        val s = samples("scale2_offX-1", 2f, -1f, 0f)
        assertTrue("centre picture", isGreen(s.getValue("c50")))
        assertTrue("95% width picture when zoomed past box", isGreen(s.getValue("r95")))
        assertTrue("top centre picture when zoomed past box", isGreen(s.getValue("t05")))
    }

    @Test
    fun shrunkCentres() {
        val s = samples("scale0.5", 0.5f, 0f, 0f)
        assertTrue("centre picture", isGreen(s.getValue("c50")))
        assertTrue("95% width canvas when shrunk", isCanvas(s.getValue("r95")))
    }

    // 2.4.8.8 album style: one fixed frame, one rendering path. The same saved zoom must frame
    // identically at crop-page size and at preview size - render a four-quadrant picture at two
    // frame sizes with the same aspect and compare normalized sample points.

    private fun quadrantBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(android.graphics.Color.rgb(0, 0, 255))
        c.drawRect(0f, 0f, 100f, 100f, android.graphics.Paint().apply { color = android.graphics.Color.rgb(255, 0, 255) })
        c.drawRect(100f, 0f, 200f, 100f, android.graphics.Paint().apply { color = android.graphics.Color.rgb(0, 190, 0) })
        c.drawRect(0f, 100f, 100f, 200f, android.graphics.Paint().apply { color = android.graphics.Color.rgb(255, 165, 0) })
        return bmp
    }

    private fun paletteName(px: Int): String {
        fun dist(r: Int, g: Int, b: Int): Int {
            val dr = android.graphics.Color.red(px) - r
            val dg = android.graphics.Color.green(px) - g
            val db = android.graphics.Color.blue(px) - b
            return dr * dr + dg * dg + db * db
        }
        val palette = listOf(
            "magenta" to dist(255, 0, 255), "green" to dist(0, 190, 0),
            "orange" to dist(255, 165, 0), "blue" to dist(0, 0, 255),
            "canvas" to dist(255, 0, 0),
        )
        return palette.minByOrNull { it.second }!!.first
    }

    private fun renderBothSizes(scale: Float, offX: Float, offY: Float): Pair<Map<String, String>, Map<String, String>> {
        val bmp = quadrantBitmap()
        // One setContent per test (the compose rule refuses a second): crop-page size on the
        // left, preview size on the right, sampled by normalized points inside each region.
        composeRule.setContent {
            Row {
                Box(Modifier.size(360.dp, 640.dp)) {
                    SplashAdaptiveImage(bmp.asImageBitmap(), scale, "#FF0000", Modifier.fillMaxSize(), "original", offX, offY, 360f / 640f)
                }
                Box(Modifier.size(180.dp, 320.dp)) {
                    SplashAdaptiveImage(bmp.asImageBitmap(), scale, "#FF0000", Modifier.fillMaxSize(), "original", offX, offY, 180f / 320f)
                }
            }
        }
        composeRule.waitForIdle()
        val decor = composeRule.activity.window.decorView
        val d = composeRule.activity.resources.displayMetrics.density
        val dw = (540 * d).toInt().coerceAtLeast(1); val dh = (640 * d).toInt().coerceAtLeast(1)
        decor.measure(android.view.View.MeasureSpec.makeMeasureSpec(dw, android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(dh, android.view.View.MeasureSpec.EXACTLY))
        decor.layout(0, 0, dw, dh)
        composeRule.waitForIdle()
        val shot = Bitmap.createBitmap(dw, dh, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(shot))
        fun region(ox: Int, oy: Int, w: Int, h: Int): Map<String, String> {
            fun px(fx: Double, fy: Double): Int = shot.getPixel(
                (ox + w * fx).toInt().coerceIn(ox, ox + w - 1),
                (oy + h * fy).toInt().coerceIn(oy, oy + h - 1),
            )
            return mapOf(
                "tl" to paletteName(px(0.25, 0.25)), "tr" to paletteName(px(0.75, 0.25)),
                "bl" to paletteName(px(0.25, 0.75)), "br" to paletteName(px(0.75, 0.75)),
                "top" to paletteName(px(0.5, 0.05)), "bottom" to paletteName(px(0.5, 0.97)),
                "left" to paletteName(px(0.03, 0.30)), "right" to paletteName(px(0.97, 0.30)),
            )
        }
        val wA = (360 * d).toInt(); val hA = (640 * d).toInt()
        val wB = (180 * d).toInt(); val hB = (320 * d).toInt()
        return region(0, 0, wA, hA) to region(wA, 0, wB, hB)
    }

    @Test
    fun sameZoomFramesIdenticallyAtCropAndPreviewSizes() {
        val (cropSize, previewSize) = renderBothSizes(1.56f, 0.6f, -0.4f)
        // Non-vacuous: at this zoom/offset the quadrants land where the crop framing puts them.
        val expected = mapOf(
            "tl" to "magenta", "tr" to "green", "bl" to "orange", "br" to "blue",
            "top" to "magenta", "bottom" to "canvas", "left" to "magenta", "right" to "green",
        )
        assertTrue(cropSize.toString(), cropSize == expected)
        assertTrue(previewSize.toString(), previewSize == cropSize)
    }

    @Test
    fun shrunkZoomFramesIdenticallyAtCropAndPreviewSizes() {
        val (cropSize, previewSize) = renderBothSizes(0.66f, 0.5f, 0.5f)
        assertTrue(cropSize.toString() + " vs " + previewSize.toString(), cropSize == previewSize)
        assertTrue(cropSize.toString(), cropSize.getValue("top") == "canvas" && cropSize.getValue("left") == "canvas")
    }

    // 2.5.6.5 (video path only): the live video must land pixel-for-pixel where its
    // cover picture lands. Renders the real [SplashAdaptiveImage] beside an
    // a Canvas filling the same layout bounds the live TextureView fills, laid out
    // with the same [splashVideoLiveModifier] production uses (fit layout +
    // graphics-layer zoom),
    // at a zoomed-and-panned state overhanging the box - the state the old
    // size(drawn)+offset layout coerced and stretched.
    @Test
    fun liveVideoSurfaceFramesIdenticallyToCoverPicture() {
        val scale = 1.56f; val offX = 0.6f; val offY = -0.4f
        val bmp = quadrantBitmap()
        composeRule.setContent {
            val density = LocalDensity.current.density
            val geometry = splashVideoLiveGeometry(360.dp, 640.dp, 200, 200, "original", scale, offX, offY, 360f / 640f)
            Row {
                Box(Modifier.size(360.dp, 640.dp)) {
                    SplashAdaptiveImage(bmp.asImageBitmap(), scale, "#FF0000", Modifier.fillMaxSize(), "original", offX, offY, 360f / 640f)
                }
                Box(
                    Modifier.size(geometry.boxW, geometry.boxH).clip(RectangleShape).background(Color.Red),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(
                        Modifier.align(Alignment.Center).then(Modifier.splashVideoLiveModifier(geometry, density)),
                    ) {
                        drawRect(Color(0, 0, 255), size = size)
                        drawRect(Color(255, 0, 255), topLeft = Offset(0f, 0f), size = Size(size.width / 2f, size.height / 2f))
                        drawRect(Color(0, 190, 0), topLeft = Offset(size.width / 2f, 0f), size = Size(size.width / 2f, size.height / 2f))
                        drawRect(Color(255, 165, 0), topLeft = Offset(0f, size.height / 2f), size = Size(size.width / 2f, size.height / 2f))
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val decor = composeRule.activity.window.decorView
        val d = composeRule.activity.resources.displayMetrics.density
        val dw = (720 * d).toInt().coerceAtLeast(1); val dh = (640 * d).toInt().coerceAtLeast(1)
        decor.measure(android.view.View.MeasureSpec.makeMeasureSpec(dw, android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(dh, android.view.View.MeasureSpec.EXACTLY))
        decor.layout(0, 0, dw, dh)
        composeRule.waitForIdle()
        val shot = Bitmap.createBitmap(dw, dh, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(shot))
        fun region(ox: Int, oy: Int, w: Int, h: Int): Map<String, String> {
            fun px(fx: Double, fy: Double): Int = shot.getPixel(
                (ox + w * fx).toInt().coerceIn(ox, ox + w - 1),
                (oy + h * fy).toInt().coerceIn(oy, oy + h - 1),
            )
            return mapOf(
                "tl" to paletteName(px(0.25, 0.25)), "tr" to paletteName(px(0.75, 0.25)),
                "bl" to paletteName(px(0.25, 0.75)), "br" to paletteName(px(0.75, 0.75)),
                "top" to paletteName(px(0.5, 0.05)), "bottom" to paletteName(px(0.5, 0.97)),
                "left" to paletteName(px(0.03, 0.30)), "right" to paletteName(px(0.97, 0.30)),
            )
        }
        val wA = (360 * d).toInt(); val hA = (640 * d).toInt()
        val cover = region(0, 0, wA, hA)
        val live = region(wA, 0, wA, hA)
        val expected = mapOf(
            "tl" to "magenta", "tr" to "green", "bl" to "orange", "br" to "blue",
            "top" to "magenta", "bottom" to "canvas", "left" to "magenta", "right" to "green",
        )
        assertTrue(cover.toString(), cover == expected)
        assertTrue(live.toString() + " vs cover " + cover.toString(), live == cover)
    }

}
