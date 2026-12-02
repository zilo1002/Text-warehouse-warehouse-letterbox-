package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 1.6.7: alignment of selected lines only, its storage, keeping it on its line while editing; titles may be empty. */
class LineAlignTest {
    private val text = "one\ntwo\nthree\nfour"

    @Test
    fun plainValuesStayPlainAndOldValuesParse() {
        assertEquals("center", LineAlign.parse("center").encode())
        assertEquals(LineAlign("left"), LineAlign.parse("garbage"))
        assertEquals(LineAlign("left"), LineAlign.parse(null))
        val spec = LineAlign.parse("right|1=center,3=left,x=right,2=bogus")
        assertEquals("right", spec.base)
        assertEquals(mapOf(1 to "center", 3 to "left"), spec.lines)
        assertEquals("right|1=center,3=left", spec.encode())
    }

    @Test
    fun selectionAlignsOnlyItsLinesAndCursorAlignsEverything() {
        val two = text.indexOf("two")
        val one = LineAlign().applied("center", text, two, two + 2)
        assertEquals("left|1=center", one.encode())
        // Selection over lines 1..2 that ends right after a break does not take the next line.
        val upToFour = text.indexOf("four")
        val both = LineAlign().applied("right", text, two, upToFour)
        assertEquals(mapOf(1 to "right", 2 to "right"), both.lines)
        // Back to the letter's own alignment drops the override.
        assertEquals("left", one.applied("left", text, two, two + 1).encode())
        // Just a cursor: the whole letter, overrides cleared.
        assertEquals("center", both.applied("center", text, 0, 0).encode())
    }

    @Test
    fun overridesFollowTheirLineWhileEditing() {
        val spec = LineAlign("left", mapOf(2 to "center"))
        // New line typed above.
        val inserted = "one\nNEW\ntwo\nthree\nfour"
        assertEquals(mapOf(3 to "center"), spec.remapped(text, inserted).lines)
        // Line above deleted (joined).
        val joined = "onetwo\nthree\nfour"
        assertEquals(mapOf(1 to "center"), spec.remapped(text, joined).lines)
        // Typing inside a line changes nothing.
        assertEquals(spec, spec.remapped(text, "one\ntwo!\nthree\nfour"))
        // Editing below leaves it alone.
        assertEquals(mapOf(2 to "center"), spec.remapped(text, text + "\nfive").lines)
    }

    @Test
    fun emptyTitleShowsTheFirstLineOfText() {
        assertEquals("Hi", NoteTitle.shown("  Hi ", "body"))
        assertEquals("first line", NoteTitle.shown("", "\n  first line \nsecond"))
        assertEquals("after", NoteTitle.shown("", InlineMediaAnchors.token("photo", "0123456789ab") + "\nafter"))
        assertNull(NoteTitle.shown("", "  \n "))
        assertEquals(NoteTitle.MAX_CHARS + 1, NoteTitle.shown("", "x".repeat(99))!!.length)
    }
}
