package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChoiceMarksTest {
    @Test fun addsAndRemovesCheckboxes() {
        val (t, a, b) = ChoiceMarks.toggledLines("苹果\n香蕉", 0, 5, ChoiceMarks.CHECKBOX)
        assertEquals("☐ 苹果\n☐ 香蕉", t)
        assertEquals(2, a)
        assertEquals(9, b)
        assertEquals("苹果\n香蕉", ChoiceMarks.toggledLines(t, 0, t.length, ChoiceMarks.CHECKBOX).first)
    }

    @Test fun cursorLineOnlyAndKindSwitch() {
        assertEquals("a\n○ b", ChoiceMarks.toggledLines("a\nb", 3, 3, ChoiceMarks.RADIO).first)
        assertEquals("○ a", ChoiceMarks.toggledLines("☐ a", 1, 1, ChoiceMarks.RADIO).first)
    }

    @Test fun ticksBoxesAndRadioGroups() {
        assertEquals("☑ a", ChoiceMarks.toggleAt("☐ a", 0))
        assertEquals("◉ a\n◉ b", ChoiceMarks.toggleAt("◉ a\n○ b", 4))
        assertEquals("○ a\n○ b", ChoiceMarks.toggleAt("◉ a\n○ b", 0))
        assertNull(ChoiceMarks.toggleAt("a", 0))
    }

    @Test fun markNearOnlyAtLineStart() {
        assertEquals(0, ChoiceMarks.markNear("☐ a", 1))
        assertEquals(-1, ChoiceMarks.markNear("a ☐", 3))
    }

    @Test fun enterContinuesChoices() {
        assertEquals("☐ ", ChoiceMarks.nextForLine("☑ done"))
        assertEquals("○ ", ChoiceMarks.nextForLine("◉ yes"))
        assertEquals("", ChoiceMarks.nextForLine("☐ "))
        assertNull(ChoiceMarks.nextForLine("plain"))
    }
}
