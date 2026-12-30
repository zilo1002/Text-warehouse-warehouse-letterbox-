package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.6.7: floating picture / video toolbar — 15° rotation, zoom steps, left / right moves, stored rotation. */
class MediaToolsTest {
    @Test
    fun rotateTurns15DegreesAndWrapsAt360() {
        var r = 0f
        val seen = mutableListOf<Float>()
        repeat(24) { r = MediaTools.rotate(r); seen += r }
        assertEquals(15f, seen.first(), 0f)
        assertEquals(0f, seen.last(), 0f)
        assertEquals(24, seen.toSet().size)
        assertEquals(345f, MediaTools.normalize(-15f), 0f)
        assertEquals(30f, MediaTools.normalize(31f), 0f)
        assertEquals(0f, MediaTools.normalize(Float.NaN), 0f)
    }

    @Test
    fun zoomStepsThroughExplicitPercentsInEveryMode() {
        // Default INLINE renders 100%: 缩小 steps 100->90->75->65->50->33->25
        // and stops; 放大 walks back up and stops at 100 (no dead FILL/BLEED tap).
        var l = MediaLayout.DEFAULT
        assertFalse(MediaTools.canZoomIn(l))
        for (w in listOf(90, 75, 65, 50, 33, 25)) {
            l = MediaTools.zoomOut(l); assertEquals(w, l.widthPercent)
        }
        assertFalse(MediaTools.canZoomOut(l))
        assertEquals(l, MediaTools.zoomOut(l))
        for (w in listOf(33, 50, 65, 75, 90, 100)) {
            l = MediaTools.zoomIn(l); assertEquals(w, l.widthPercent)
        }
        assertFalse(MediaTools.canZoomIn(l))
        // 上下式/置底式 resize the same way (上下式 was forced full-width).
        for (wrap in listOf(MediaWrap.TOP_BOTTOM, MediaWrap.BEHIND, MediaWrap.INLINE)) {
            var m = MediaLayout(wrap = wrap)
            m = MediaTools.zoomOut(m); assertEquals(90, m.widthPercent)
            m = MediaTools.zoomIn(m); assertEquals(100, m.widthPercent)
            assertEquals(wrap, m.wrap)
        }
    }

    @Test
    fun pinchZoomStepsTurnCumulativeFactorIntoLadderSteps() {
        val start = MediaLayout.DEFAULT // 100%
        assertEquals(start, MediaTools.zoomSteps(start, 1.0f))
        assertEquals(start, MediaTools.zoomSteps(start, 1.17f))
        assertEquals(start, MediaTools.zoomSteps(start, 0.9f))
        // Already max: pinching out stays at 100 however far the fingers go.
        assertEquals(100, MediaTools.zoomSteps(start, 3f).widthPercent)
        // One step in from 100 is 90, same as the toolbar button.
        assertEquals(90, MediaTools.zoomSteps(start, 0.8f).widthPercent)
        val mid = MediaLayout(MediaAlign.CENTER, 50)
        assertEquals(65, MediaTools.zoomSteps(mid, 1.18f).widthPercent)
        assertEquals(25, MediaTools.zoomSteps(mid, 0.8f).widthPercent)
        assertEquals(MediaTools.zoomIn(mid), MediaTools.zoomSteps(mid, 1.3f))
        assertEquals(MediaTools.zoomOut(mid), MediaTools.zoomSteps(mid, 0.7f))
        assertEquals(mid, MediaTools.zoomSteps(mid, Float.NaN))
        assertEquals(mid, MediaTools.zoomSteps(mid, Float.POSITIVE_INFINITY))
    }

    @Test
    fun wrapZoomStepsVisiblyWithinBesideCapNeverBleed() {
        // Default FILL + SQUARE renders at 55%: 放大 now continues 65 -> 75
        // (有环绕也可以放大）, 缩小 steps down to 25 and stops.
        var l = MediaLayout(wrap = MediaWrap.SQUARE)
        assertTrue(MediaTools.canZoomIn(l))
        l = MediaTools.zoomIn(l); assertEquals(65, l.widthPercent); assertEquals(MediaAlign.LEFT, l.align)
        l = MediaTools.zoomIn(l); assertEquals(75, l.widthPercent)
        assertFalse(MediaTools.canZoomIn(l))
        for (w in listOf(65, 55, 45, 35, 25)) {
            l = MediaTools.zoomOut(l); assertEquals(w, l.widthPercent)
        }
        assertFalse(MediaTools.canZoomOut(l)); assertEquals(l, MediaTools.zoomOut(l))
        // TIGHT ladder 25/35/50/65/80; fit = cap, move right keeps width.
        var t = MediaLayout(MediaAlign.RIGHT, 35, wrap = MediaWrap.TIGHT)
        t = MediaTools.zoomIn(t); assertEquals(50, t.widthPercent); assertEquals(MediaAlign.RIGHT, t.align)
        t = MediaTools.fit(t); assertEquals(80, t.widthPercent); assertEquals(MediaAlign.RIGHT, t.align)
        assertEquals(80, MediaTools.moveLeft(t).widthPercent)
        val stored = MediaLayout.parse(MediaLayout(MediaAlign.LEFT, 45, wrap = MediaWrap.SQUARE).encode())
        assertEquals(45, stored.widthPercent); assertEquals(MediaWrap.SQUARE, stored.wrap)
    }

    @Test
    fun leftAndRightMoveOneStepAndKeepCaptionAndFrame() {
        val start = MediaLayout(frame = MediaFrame.POLAROID, caption = "x")
        val left = MediaTools.moveLeft(start)
        assertEquals(MediaAlign.LEFT, left.align); assertEquals(90, left.widthPercent)
        assertFalse(MediaTools.canMoveLeft(left))
        val center = MediaTools.moveRight(left); assertEquals(MediaAlign.CENTER, center.align)
        val right = MediaTools.moveRight(center); assertEquals(MediaAlign.RIGHT, right.align)
        assertEquals(MediaFrame.POLAROID, right.frame); assertEquals("x", right.caption)
        assertTrue(MediaTools.fit(right).widthPercent == 100)
    }

    @Test
    fun rotationIsReadFromTheStoredTransform() {
        assertEquals(45f, MediaTools.rotationFromExtra("|anchor=0123456789ab|xfm=1.0,45.0,0.0,0.0|lay=c,75,1,n"), 0f)
        assertEquals(0f, MediaTools.rotationFromExtra("|anchor=0123456789ab"), 0f)
        assertEquals(0f, MediaTools.rotationFromExtra("|xfm=bad"), 0f)
        // A rotated layout still round-trips through the 1.6.6 layout format untouched.
        val extra = "|anchor=0123456789ab|xfm=1.0,105.0,0.0,0.0" + MediaLayout(align = MediaAlign.RIGHT, widthPercent = 50).encode()
        assertEquals(MediaAlign.RIGHT, MediaLayout.parse(extra).align)
        assertEquals(105f, MediaTools.rotationFromExtra(extra), 0f)
    }

@Test
    fun dragFactorScalesWithDownRightDistanceAndClamps() {
        assertEquals(1f, MediaTools.dragFactor(0f, 0f), 0f)
        assertEquals(2f, MediaTools.dragFactor(140f, 140f), 0.001f)
        assertEquals(0.5f, MediaTools.dragFactor(-70f, -70f), 0.001f)
        assertEquals(2.8f, MediaTools.dragFactor(10000f, 0f), 0f)
        assertEquals(0.35f, MediaTools.dragFactor(-10000f, 0f), 0f)
        assertEquals(1f, MediaTools.dragFactor(Float.NaN, 10f), 0f)
        assertEquals(1f, MediaTools.dragFactor(10f, Float.POSITIVE_INFINITY), 0f)
    }

    @Test
    fun pinchCumulativeClampsEachEventBeforeMultiplying() {
        assertEquals(1.5f, MediaTools.pinchCumulative(1f, 1.5f), 0f)
        assertEquals(4f, MediaTools.pinchCumulative(2f, 10f), 0f)
        assertEquals(1f, MediaTools.pinchCumulative(2f, 0.01f), 0f)
        assertEquals(2f, MediaTools.pinchCumulative(2f, Float.NaN), 0f)
        assertTrue(MediaTools.pinchCumulative(Float.NaN, 1.5f).isNaN())
        assertEquals(2f, MediaTools.pinchCumulative(2f, Float.POSITIVE_INFINITY), 0f)
    }
}
