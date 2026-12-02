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
}
