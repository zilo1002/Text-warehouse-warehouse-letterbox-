package com.zilo1002.cangxia.ui.editor.features

import org.junit.Assert.assertEquals
import org.junit.Test

class WrapTextFieldTest {
    @Test fun linePaintIsClippedToItsOwnRect() {
        // A line layout holds the whole remaining text; painting it must
        // not spill into the lines below (ghost/doubled text on reflow).
        val clip = wrapLineClipRect(x = 120f, top = 300f, widthPx = 400, heightPx = 60f)
        assertEquals(120f, clip.left, 0f)
        assertEquals(300f, clip.top, 0f)
        assertEquals(520f, clip.right, 0f)
        assertEquals(360f, clip.bottom, 0f)
    }

    @Test fun cursorFollowScrollsOnlyWhenLineLeavesVisibleArea() {
        val margin = 84f
        // Visible: no scroll.
        assertEquals(0f, wrapCursorScrollDelta(400f, 460f, 200f, 1600f, margin), 0f)
        // Below the visible area (typing/deleting past the keyboard):
        // scroll down so the line sits margin above the bottom.
        assertEquals(244f, wrapCursorScrollDelta(1700f, 1760f, 200f, 1600f, margin), 0f)
        // Above the visible area (deleting back up): scroll up.
        assertEquals(-82f, wrapCursorScrollDelta(160f, 220f, 200f, 1600f, margin), 0f)
    }

    @Test fun blockInsertionCursorAffinityFollowsTravelDirection() {
        // Lines: above band [0,10) top 0..60, below band [10,20) top 660..720.
        val starts = listOf(0, 10); val ends = listOf(10, 20)
        val tops = listOf(0f, 660f); val bottoms = listOf(60f, 720f)
        // Deleting the text above: cursor stays on the line above the
        // picture, not teleported below it (page bounce).
        assertEquals(0, wrapCursorLineIndex(starts, ends, tops, bottoms, drawn = 10, upstream = true))
        // Typing / moving right into the text below: line below.
        assertEquals(1, wrapCursorLineIndex(starts, ends, tops, bottoms, drawn = 10, upstream = false))
        // Plain wrap boundary (no band gap): next line start either way.
        assertEquals(1, wrapCursorLineIndex(starts, ends, listOf(0f, 60f), bottoms, drawn = 10, upstream = true))
        assertEquals(0, wrapCursorLineIndex(starts, ends, tops, bottoms, drawn = 5, upstream = true))
        assertEquals(1, wrapCursorLineIndex(starts, ends, tops, bottoms, drawn = 15, upstream = true))
    }

    @Test fun firstFrameMediaHeightFromCachedAspect() {
        // Editor <-> reader switch: reserve the band on frame one.
        assertEquals(600, wrapEstimatedMediaHeightPx(1.5f, 400))
        assertEquals(0, wrapEstimatedMediaHeightPx(null, 400))
        assertEquals(0, wrapEstimatedMediaHeightPx(1.5f, 0))
        WrapMediaGeometryCache.recordMedia("anchor-x", 400, 600)
        assertEquals(1.5f, WrapMediaGeometryCache.aspect("anchor-x")!!, 0.001f)
        WrapMediaGeometryCache.recordRowWidth("run-x", 900)
        assertEquals(900, WrapMediaGeometryCache.rowWidth("run-x"))
    }
}
