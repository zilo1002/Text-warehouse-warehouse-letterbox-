package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 1.6.8: a pasted quote keeps its line alignment (author on the right), and nothing else from the HTML. */
class PastedAlignmentTest {
    private val html = """
        <html><head><style>p{color:red}</style></head><body>
        <p style="color:#333; font-weight:bold">Stay hungry, stay foolish.</p>
        <p style="text-align: right">&mdash;&nbsp;Steve Jobs</p>
        <div align="center"><span style="font-size:20px">Centred&amp;line</span><br>second</div>
        </body></html>
    """.trimIndent()

    @Test
    fun readsBlockAlignmentOnly() {
        val lines = PastedAlignment.lines(html)
        assertEquals(listOf("Stay hungry, stay foolish.", "\u2014 Steve Jobs", "Centred&line", "second"), lines.map { it.text })
        assertEquals(listOf(null, "right", "center", "center"), lines.map { it.align })
        assertEquals("right", PastedAlignment.alignValue("END"))
        assertNull(PastedAlignment.alignValue("inherit"))
    }

    @Test
    fun pastedLinesGetTheirAlignmentAtTheirNewLineNumbers() {
        val pasted = "Stay hungry, stay foolish.\n\u2014 Steve Jobs"
        val old = "Intro\n"
        val new = old + pasted
        val spec = PastedAlignment.apply(LineAlign(), old, new, pasted, html)
        assertEquals(mapOf(2 to "right"), spec.lines)
        assertEquals("left|2=right", spec.encode())
    }

    @Test
    fun pasteThatReplacedASelectionIsFound() {
        val old = "a XYZ b"
        val new = "a one\ntwo b"
        assertEquals(2, PastedAlignment.insertionPoint(old, new, "one\ntwo"))
        assertEquals("one\ntwo", PastedAlignment.insertedText(old, new))
        assertNull(PastedAlignment.insertionPoint(old, "nothing alike", "one\ntwo"))
    }

    @Test
    fun clipboardWithoutAlignmentChangesNothing() {
        val spec = LineAlign("center")
        assertEquals(spec, PastedAlignment.apply(spec, "", "x\ny", "x\ny", "<p>x</p><p>y</p>"))
    }
}
