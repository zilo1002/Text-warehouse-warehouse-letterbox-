package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParaStyleMarksTest {
    @Test fun marksToggleAndRoundTrip() {
        val p = ParaStyle().toggledMark(Mark.BOLD, 2, 5, 10)
        assertTrue(p.markActive(Mark.BOLD, 3, 4, 10))
        assertFalse(p.markActive(Mark.BOLD, 1, 4, 10))
        assertEquals(p, ParaStyle.parse(p.encode()))
        assertTrue(p.toggledMark(Mark.BOLD, 2, 5, 10).marks.isEmpty())
    }

    @Test fun cursorMarksTheWholeLetterAndSuperClearsSub() {
        val p = ParaStyle().toggledMark(Mark.SUB, 0, 0, 6).toggledMark(Mark.SUPER, 1, 3, 6)
        assertEquals(listOf(Mark(0, 1, Mark.SUB), Mark(1, 3, Mark.SUPER), Mark(3, 6, Mark.SUB)), p.marks)
    }

    @Test fun marksFollowEdits() {
        val p = ParaStyle().toggledMark(Mark.ITALIC, 2, 4, 6).remapped("abcdef", "XXabcdef")
        assertEquals(listOf(Mark(4, 6, Mark.ITALIC)), p.marks)
    }

    @Test fun spacingWholeOrLines() {
        val text = "a\nb\nc"
        val whole = ParaStyle().withLineHeight(2f, text, 0, 0).withLetterSpacing(0.1f, text, 0, 0)
        assertEquals(2f, whole.lineHeightOf(2))
        val lines = whole.withLineHeight(1.5f, text, 2, 3)
        assertEquals(1.5f, lines.lineHeightOf(1))
        assertEquals(2f, lines.lineHeightOf(0))
        assertEquals(lines, ParaStyle.parse(lines.encode()))
        assertNull(ParaStyle().withLineHeight(null, text, 0, 0).lineHeightAll)
    }

    @Test fun hangToggles() {
        val text = "a\nb"
        val p = ParaStyle().toggledHang(text, 0, 0)
        assertTrue(p.hangOf(1))
        val q = p.toggledHang(text, 2, 3)
        assertFalse(q.hangOf(1))
        assertTrue(q.hangOf(0))
        assertEquals(q, ParaStyle.parse(q.encode()))
    }
}
