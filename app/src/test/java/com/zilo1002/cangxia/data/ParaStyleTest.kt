package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParaStyleTest {
    private val text = "第一段文字\n第二段文字\n第三段文字"
    private val line1Start = text.indexOf("第二")
    private val line2Start = text.indexOf("第三")

    @Test
    fun emptyAndGarbageParseToNothing() {
        assertTrue(ParaStyle.parse(null).isEmpty)
        assertTrue(ParaStyle.parse("").isEmpty)
        assertTrue(ParaStyle.parse("???;il=x:y;bg=1:nothex;hl=5-2:FFFFFF;zz=1").isEmpty)
        assertEquals("", ParaStyle().encode())
    }

    @Test
    fun encodeParseRoundTrip() {
        val style = ParaStyle(
            indentAll = true,
            indentLines = mapOf(2 to false),
            backgrounds = mapOf(0 to "fff3c4", 1 to "#E3F2FD"),
            highlights = listOf(Highlight(3, 7, "ffeb3b"), Highlight(10, 12, "90CAF9")),
        )
        val encoded = style.encode()
        assertEquals("i=1;il=2:0;bg=0:FFF3C4,1:E3F2FD;hl=3-7:FFEB3B,10-12:90CAF9", encoded)
        val parsed = ParaStyle.parse(encoded)
        assertEquals(encoded, parsed.encode())
        assertTrue(parsed.indentOf(0))
        assertFalse(parsed.indentOf(2))
        assertEquals("E3F2FD", parsed.backgroundOf(1))
        assertNull(parsed.backgroundOf(2))
    }

    @Test
    fun readablePartsSurviveDamagedSections() {
        val parsed = ParaStyle.parse("i=1;bg=1:FFF3C4,oops,3:12;hl=1-4:FFEB3B,9-:00")
        assertTrue(parsed.indentAll)
        assertEquals(mapOf(1 to "FFF3C4"), parsed.backgrounds)
        assertEquals(listOf(Highlight(1, 4, "FFEB3B")), parsed.highlights)
    }

    @Test
    fun indentWithCursorTogglesTheWholeLetterAndClearsOverrides() {
        val on = ParaStyle().toggledIndent(text, 2, 2)
        assertTrue(on.indentAll)
        assertTrue((0..2).all { on.indentOf(it) })
        val partly = on.toggledIndent(text, line1Start + 1, line1Start + 2)
        assertFalse(partly.indentOf(1))
        // Cursor tap with one paragraph un-indented: the button is off, so everything becomes indented again.
        assertFalse(partly.indentActive(text, 0, 0))
        val all = partly.toggledIndent(text, 0, 0)
        assertTrue(all.indentAll)
        assertTrue(all.indentLines.isEmpty())
        val off = all.toggledIndent(text, 0, 0)
        assertFalse(off.hasIndent)
    }

    @Test
    fun indentWithSelectionTogglesOnlyTouchedParagraphs() {
        val all = ParaStyle(indentAll = true)
        // One character of the second paragraph: only that paragraph loses its indent.
        val one = all.toggledIndent(text, line1Start, line1Start + 1)
        assertEquals(listOf(true, false, true), (0..2).map { one.indentOf(it) })
        // Selecting across the second and third: not all indented, so both become indented.
        val both = one.toggledIndent(text, line1Start + 2, line2Start + 1)
        assertEquals(listOf(true, true, true), (0..2).map { both.indentOf(it) })
        assertTrue(both.indentLines.isEmpty())
        // From nothing indented, selecting a whole line indents just that line.
        val single = ParaStyle().toggledIndent(text, line2Start, text.length)
        assertEquals(listOf(false, false, true), (0..2).map { single.indentOf(it) })
        assertEquals("il=2:1", single.encode())
    }

    @Test
    fun selectionEndingAfterLineBreakDoesNotTouchTheNextLine() {
        val style = ParaStyle().toggledIndent(text, 0, line1Start)
        assertEquals(listOf(true, false, false), (0..2).map { style.indentOf(it) })
    }

    @Test
    fun paragraphBackgroundAppliesToTouchedLinesOrWholeLetter() {
        // 2.0.0: a cursor (nothing selected) colours the whole letter, a selection only its lines.
        val cursor = ParaStyle().withBackground("FFF8E1", text, line1Start + 1, line1Start + 1)
        assertEquals(mapOf(0 to "FFF8E1", 1 to "FFF8E1", 2 to "FFF8E1"), cursor.backgrounds)
        val range = cursor.withBackground("#e3f2fd", text, line1Start, line1Start + 1)
        assertEquals(mapOf(0 to "FFF8E1", 1 to "E3F2FD", 2 to "FFF8E1"), range.backgrounds)
        val cleared = range.withBackground(null, text, line1Start, line1Start + 1)
        assertEquals(setOf(0, 2), cleared.backgrounds.keys)
        assertEquals(emptyMap<Int, String>(), cleared.withBackground(null, text, 0, 0).backgrounds)
        // Unreadable colour changes nothing.
        assertEquals(cleared, cleared.withBackground("blue", text, 0, 0))
    }

    @Test
    fun highlightsSplitMergeAndClear() {
        val a = ParaStyle().withHighlight("FFF176", 2, 8)
        assertEquals(listOf(Highlight(2, 8, "FFF176")), a.highlights)
        val b = a.withHighlight("90CAF9", 4, 6)
        assertEquals(listOf(Highlight(2, 4, "FFF176"), Highlight(4, 6, "90CAF9"), Highlight(6, 8, "FFF176")), b.highlights)
        val c = b.withHighlight("FFF176", 4, 6)
        assertEquals(listOf(Highlight(2, 8, "FFF176")), c.highlights)
        val d = c.withHighlight(null, 3, 5)
        assertEquals(listOf(Highlight(2, 3, "FFF176"), Highlight(5, 8, "FFF176")), d.highlights)
        assertEquals(d, d.withHighlight("FFF176", 5, 5))
        assertEquals("FFF176", c.highlightAt(3, 7))
        assertNull(d.highlightAt(2, 6))
    }

    @Test
    fun highlightsFollowTheirCharactersWhileEditing() {
        val base = "hello world"
        val style = ParaStyle().withHighlight("FFF176", 6, 11) // "world"
        // Typing before the range shifts it.
        val typedBefore = "say hello world"
        assertEquals(listOf(Highlight(10, 15, "FFF176")), style.remapped(base, typedBefore).highlights)
        // Typing right at its start or end stays outside.
        assertEquals(listOf(Highlight(7, 12, "FFF176")), style.remapped(base, "hello Xworld").highlights)
        assertEquals(listOf(Highlight(6, 11, "FFF176")), style.remapped(base, "hello worldX").highlights)
        // Typing inside grows it.
        assertEquals(listOf(Highlight(6, 12, "FFF176")), style.remapped(base, "hello woXrld").highlights)
        // Deleting part of it shrinks it; deleting all of it drops it.
        assertEquals(listOf(Highlight(6, 9, "FFF176")), style.remapped(base, "hello wor").highlights)
        assertTrue(style.remapped(base, "hello ").highlights.isEmpty())
    }

    @Test
    fun lineChoicesFollowTheirLinesWhileEditing() {
        val style = ParaStyle(indentLines = mapOf(2 to true), backgrounds = mapOf(1 to "FFF8E1", 2 to "E3F2FD"))
        val inserted = "新的一行\n$text"
        val moved = style.remapped(text, inserted)
        assertEquals(mapOf(3 to true), moved.indentLines)
        assertEquals(mapOf(2 to "FFF8E1", 3 to "E3F2FD"), moved.backgrounds)
        // Joining line 1 into line 0 drops line 1's choice and pulls line 2 up.
        val joined = text.replaceFirst("\n", "")
        val back = style.remapped(text, joined)
        assertEquals(mapOf(1 to true), back.indentLines)
        assertEquals(mapOf(1 to "E3F2FD"), back.backgrounds)
        // Typing inside a line keeps everything where it was.
        assertEquals(style, style.remapped(text, text.replace("第二段", "第二段很长的")))
    }

    @Test
    fun textEditFindsTheChangedPart() {
        val edit = TextEdit.between("abc\ndef", "abXYc\ndef")
        assertEquals(2, edit.prefix)
        assertEquals(2, edit.oldEnd)
        assertEquals(4, edit.newEnd)
        assertEquals(0, edit.removedBreaks)
        assertEquals(0, edit.addedBreaks)
        val repeated = TextEdit.between("aaa", "aaaa")
        assertEquals(3, repeated.prefix)
        assertEquals(1, repeated.delta)
    }

    @Test
    fun verticalLetterSideIsKeptWithTheLetter() {
        assertEquals(ParaStyle.SIDE_LEFT, ParaStyle.parse("vs=l").verticalSide)
        assertEquals(ParaStyle.SIDE_RIGHT, ParaStyle.parse("i=1;vs=r").verticalSide)
        assertEquals(null, ParaStyle.parse("vs=x").verticalSide)
        assertEquals(null, ParaStyle.parse("i=1").verticalSide)
        val both = ParaStyle.parse("i=1").copy(verticalSide = ParaStyle.SIDE_LEFT)
        assertEquals("i=1;vs=l", both.encode())
        assertEquals(both, ParaStyle.parse(both.encode()))
        // Older letters (no vs) read and write exactly as before.
        assertEquals("i=1;lh=1.8", ParaStyle.parse("i=1;lh=1.8").encode())
    }
}
