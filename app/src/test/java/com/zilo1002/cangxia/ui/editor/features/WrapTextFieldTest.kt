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
}
