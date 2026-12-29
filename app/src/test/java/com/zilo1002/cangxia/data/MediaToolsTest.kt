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
    fun zoomStepsThroughWidthsThenFillThenBleedAndBack() {
        var l = MediaLayout.DEFAULT
        l = MediaTools.zoomOut(l); assertEquals(MediaAlign.CENTER, l.align); assertEquals(75, l.widthPercent)
        l = MediaTools.zoomOut(l); assertEquals(50, l.widthPercent)
        l = MediaTools.zoomOut(l); assertEquals(33, l.widthPercent)
        assertFalse(MediaTools.canZoomOut(l))
        assertEquals(l, MediaTools.zoomOut(l))
        l = MediaTools.zoomIn(MediaTools.zoomIn(MediaTools.zoomIn(l))); assertEquals(100, l.widthPercent)
        l = MediaTools.zoomIn(l); assertEquals(MediaAlign.FILL, l.align)
        l = MediaTools.zoomIn(l); assertEquals(MediaAlign.BLEED, l.align)
        assertFalse(MediaTools.canZoomIn(l))
        assertEquals(MediaAlign.FILL, MediaTools.zoomOut(l).align)
    }

    @Test
    fun pinchZoomStepsTurnCumulativeFactorIntoLadderSteps() {
        val start = MediaLayout.DEFAULT // FILL
        // Below one step (1.18x): nothing changes.
        assertEquals(start, MediaTools.zoomSteps(start, 1.0f))
        assertEquals(start, MediaTools.zoomSteps(start, 1.17f))
        assertEquals(start, MediaTools.zoomSteps(start, 0.9f))
        // One full step in from FILL lands on BLEED, and stays there however far the fingers go.
        assertEquals(MediaAlign.BLEED, MediaTools.zoomSteps(start, 1.18f).align)
        assertEquals(MediaAlign.BLEED, MediaTools.zoomSteps(start, 3f).align)
        // One step out from FILL is the top width step, same as the toolbar button.
        val out = MediaTools.zoomSteps(start, 0.8f)
        assertEquals(MediaAlign.CENTER, out.align); assertEquals(75, out.widthPercent)
        // Mid-ladder: 1.18x up one width, 0.8x down one width — the button ladder, exactly.
        val mid = MediaLayout(MediaAlign.CENTER, 50)
        assertEquals(75, MediaTools.zoomSteps(mid, 1.18f).widthPercent)
        assertEquals(33, MediaTools.zoomSteps(mid, 0.8f).widthPercent)
        assertEquals(MediaTools.zoomIn(mid), MediaTools.zoomSteps(mid, 1.3f))
        assertEquals(MediaTools.zoomOut(mid), MediaTools.zoomSteps(mid, 0.7f))
        // Unreadable factors never move the picture.
        assertEquals(mid, MediaTools.zoomSteps(mid, Float.NaN))
        assertEquals(mid, MediaTools.zoomSteps(mid, Float.POSITIVE_INFINITY))
    }

    @Test
    fun wrapZoomStepsVisiblyWithinBesideCapNeverBleed() {
        // Default FILL + SQUARE renders at the 55% cap: 放大 is already max (no dead tap
        // then sudden BLEED), 缩小 steps 55 -> 45 -> 35 and stops (never tiny).
        var l = MediaLayout(wrap = MediaWrap.SQUARE)
        assertFalse(MediaTools.canZoomIn(l))
        l = MediaTools.zoomOut(l); assertEquals(45, l.widthPercent); assertEquals(MediaAlign.LEFT, l.align)
        l = MediaTools.zoomOut(l); assertEquals(35, l.widthPercent)
        assertFalse(MediaTools.canZoomOut(l)); assertEquals(l, MediaTools.zoomOut(l))
        l = MediaTools.zoomIn(l); assertEquals(45, l.widthPercent)
        l = MediaTools.zoomIn(l); assertEquals(55, l.widthPercent)
        assertFalse(MediaTools.canZoomIn(l))
        // TIGHT ladder 35/50/65; fit = cap, move right keeps width.
        var t = MediaLayout(MediaAlign.RIGHT, 35, wrap = MediaWrap.TIGHT)
        t = MediaTools.zoomIn(t); assertEquals(50, t.widthPercent); assertEquals(MediaAlign.RIGHT, t.align)
        t = MediaTools.fit(t); assertEquals(65, t.widthPercent); assertEquals(MediaAlign.RIGHT, t.align)
        assertEquals(65, MediaTools.moveLeft(t).widthPercent)
        // Wrap widths survive storage round-trip exactly.
        val stored = MediaLayout.parse(MediaLayout(MediaAlign.LEFT, 45, wrap = MediaWrap.SQUARE).encode())
        assertEquals(45, stored.widthPercent); assertEquals(MediaWrap.SQUARE, stored.wrap)
    }

    @Test
    fun leftAndRightMoveOneStepAndKeepCaptionAndFrame() {
        val start = MediaLayout(frame = MediaFrame.POLAROID, caption = "x")
        val left = MediaTools.moveLeft(start)
        assertEquals(MediaAlign.LEFT, left.align); assertEquals(75, left.widthPercent)
        assertFalse(MediaTools.canMoveLeft(left))
        val center = MediaTools.moveRight(left); assertEquals(MediaAlign.CENTER, center.align)
        val right = MediaTools.moveRight(center); assertEquals(MediaAlign.RIGHT, right.align)
        assertEquals(MediaFrame.POLAROID, right.frame); assertEquals("x", right.caption)
        assertTrue(MediaTools.fit(right).align == MediaAlign.FILL && MediaTools.fit(right).widthPercent == 100)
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
