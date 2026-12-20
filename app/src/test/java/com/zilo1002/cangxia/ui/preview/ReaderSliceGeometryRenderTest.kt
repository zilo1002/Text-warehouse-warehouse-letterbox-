package com.zilo1002.cangxia.ui.preview

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.data.ReadingPaging
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 2.4.9.2: actual-render regression test for the paged reader's slice geometry, from her device
 * reports that switching reading mode landed deep in the note (earlier text covered, title/intro
 * gone), later showed the ending under a wrong page indicator, and hit steady blank pages.
 *
 * Root cause these tests pin: `wrapContentHeight(unbounded = true)` defaults to CenterVertically
 * alignment, and its reported height is coerced to the incoming (one-page) constraints even when
 * unbounded (unbounded only unbounds measuring the child). A taller-than-page slice was therefore
 * centred in the viewport, i.e. shifted up by (total - pageHeight) / 2 on every page: page 0 showed
 * the note's middle, flips reached the ending early and the last pages drew past the end (blank).
 * The replica mirrors the fixed readerSlice chain (fillMaxSize + clipToBounds >
 * fillMaxWidth + wrapContentHeight(unbounded, align = Top) + offset by -pageNow*puNow +
 * onSizeChanged total), the pending carried anchor recomputed through [ReadingPaging.landPage]
 * on every measured-height change, the derived page height from BoxWithConstraints, and
 * [ReadingPaging.clampPage] for the drawn page. Sentinel rows carry unique colours and the test
 * draws the real view tree and samples pixels (the SplashPreviewRenderTest idiom) to assert which
 * passage is actually on the first screen.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp")
class ReaderSliceGeometryRenderTest {

    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

    private data class Observed(val pageNow: Int, val pageCount: Int, val pageHeightPx: Int, val totalHeightPx: Int)

    private class Harness {
        val anchor = mutableStateOf<Int?>(0)
        val page = mutableStateOf(0)
        val viewportHeightDp = mutableStateOf(640)
        val itemHeightDp = mutableStateOf(50)
        val observed = mutableStateOf<Observed?>(null)
    }

    @androidx.compose.runtime.Composable
    private fun Replica(h: Harness) {
        var totalPx by remember { mutableStateOf(0) }
        var measuredPuPx by remember { mutableStateOf(0) }
        val anchorPx = h.anchor.value
        LaunchedEffect(anchorPx, measuredPuPx, totalPx) {
            val a = anchorPx ?: return@LaunchedEffect
            if (measuredPuPx > 0 && totalPx > 0) {
                h.page.value = ReadingPaging.landPage(a, measuredPuPx, totalPx)
            }
        }
        LaunchedEffect(h.page.value, measuredPuPx, totalPx, anchorPx) {
            if (anchorPx != null) return@LaunchedEffect
            if (measuredPuPx > 0 && totalPx > 0) {
                val clamped = ReadingPaging.clampPage(h.page.value, totalPx, measuredPuPx)
                if (clamped != h.page.value) h.page.value = clamped
            }
        }
        BoxWithConstraints(
            Modifier
                .size(360.dp, h.viewportHeightDp.value.dp)
                .onSizeChanged { measuredPuPx = it.height },
        ) {
            val puNow = with(LocalDensity.current) { maxHeight.toPx() }.toInt().coerceAtLeast(0)
            val pageNow = ReadingPaging.clampPage(h.page.value, totalPx, puNow)
            val countNow = ReadingPaging.pageCount(totalPx, puNow)
            SideEffect { h.observed.value = Observed(pageNow, countNow, puNow, totalPx) }
            Box(Modifier.fillMaxSize().clipToBounds()) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(unbounded = true, align = Alignment.Top)
                        .offset { IntOffset(0, -pageNow * puNow) }
                        .onSizeChanged { totalPx = it.height },
                ) {
                    Column {
                        repeat(ITEM_COUNT) { idx ->
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(h.itemHeightDp.value.dp)
                                    .background(sentinelColor(idx)),
                            )
                        }
                    }
                }
            }
        }
    }

    private fun sentinelColor(idx: Int): Color = when (idx) {
        0 -> Color(255, 0, 0)
        20 -> Color(0, 180, 0)
        26 -> Color(0, 0, 255)
        ITEM_COUNT - 1 -> Color(255, 0, 255)
        else -> Color(215, 215, 215)
    }

    /** Draws the real view tree and returns the bitmap (decor already laid out by the rule). */
    private fun render(viewportHeightDp: Int): Bitmap {
        composeRule.waitForIdle()
        val decor = composeRule.activity.window.decorView
        val d = composeRule.activity.resources.displayMetrics.density
        val dw = (360 * d).toInt().coerceAtLeast(1)
        val dh = (viewportHeightDp * d).toInt().coerceAtLeast(1)
        if (decor.width == 0 || decor.height == 0) {
            decor.measure(
                android.view.View.MeasureSpec.makeMeasureSpec(dw, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(dh, android.view.View.MeasureSpec.EXACTLY),
            )
            decor.layout(0, 0, dw, dh)
            composeRule.waitForIdle()
        }
        val bw = if (decor.width > 0) decor.width else dw
        val bh = if (decor.height > 0) decor.height else dh
        val shot = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(shot))
        return shot
    }

    private fun closeTo(px: Int, r: Int, g: Int, b: Int): Boolean {
        val dr = android.graphics.Color.red(px) - r
        val dg = android.graphics.Color.green(px) - g
        val db = android.graphics.Color.blue(px) - b
        return dr * dr + dg * dg + db * db < 60 * 60
    }

    /** True when [idx]'s colour is painted anywhere in the centre column of the drawn viewport. */
    private fun visibleOnScreen(shot: Bitmap, idx: Int): Boolean {
        val c = sentinelColor(idx)
        val x = (shot.width / 2).coerceAtLeast(0)
        var y = 0
        while (y < shot.height) {
            if (closeTo(shot.getPixel(x, y), (c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt())) return true
            y += 2
        }
        return false
    }

    private fun setContent(h: Harness) {
        composeRule.setContent { Replica(h) }
        composeRule.waitForIdle()
    }

    @Test
    fun anchorAtTopLandsTitleAtViewportTop() {
        val h = Harness()
        setContent(h)
        val shot = render(h.viewportHeightDp.value)
        val topPx = shot.getPixel(shot.width / 2, 2)
        assertTrue("item0 (title row) colour at viewport top, not the note's middle", closeTo(topPx, 255, 0, 0))
        assertEquals(0, h.observed.value!!.pageNow)
    }

    @Test
    fun pendingAnchorRecomputesWhenViewportHeightChanges() {
        val h = Harness()
        setContent(h)
        val d = composeRule.activity.resources.displayMetrics.density
        // Anchor inside item 20 (50dp rows -> dp offset 1025): page 1 at 640dp pages, page 2 at 480dp.
        val anchorPx = ((20 * 50 + 25) * d).toInt()
        composeRule.runOnIdle { h.anchor.value = anchorPx }
        composeRule.waitForIdle()
        assertTrue("passage item visible at 640dp page height", visibleOnScreen(render(640), 20))
        val pageAt640 = h.observed.value!!.pageNow
        composeRule.runOnIdle { h.viewportHeightDp.value = 480 }
        composeRule.waitForIdle()
        val obs = h.observed.value!!
        assertEquals(
            "landing recomputed for the new page height",
            ReadingPaging.landPage(anchorPx, obs.pageHeightPx, obs.totalHeightPx),
            obs.pageNow,
        )
        assertTrue("page moved when page height changed ($pageAt640 -> ${obs.pageNow})", obs.pageNow != pageAt640)
        assertTrue("same passage still on first screen at 480dp page height", visibleOnScreen(render(480), 20))
    }

    @Test
    fun contentShrinkPullsStalePageBackToLastRealPage() {
        val h = Harness()
        h.anchor.value = null
        h.page.value = 2
        setContent(h)
        assertTrue("on page 2 before shrink", visibleOnScreen(render(640), 26))
        composeRule.runOnIdle { h.itemHeightDp.value = 30 }
        composeRule.waitForIdle()
        val obs = h.observed.value!!
        assertEquals("drawn page clamped to last real page", obs.pageCount - 1, obs.pageNow)
        assertEquals("stored page repaired by clamp effect", obs.pageCount - 1, h.page.value)
        assertTrue("last item visible after shrink (no blank page)", visibleOnScreen(render(640), ITEM_COUNT - 1))
    }

    @Test
    fun oversizedAnchorLandsOnLastPageWithTailVisible() {
        val h = Harness()
        h.anchor.value = 999999
        setContent(h)
        val obs = h.observed.value!!
        assertEquals("oversized anchor lands on last page", obs.pageCount - 1, obs.pageNow)
        assertTrue("tail visible, not a blank page", visibleOnScreen(render(640), ITEM_COUNT - 1))
    }

    private companion object {
        const val ITEM_COUNT = 40
    }
}
