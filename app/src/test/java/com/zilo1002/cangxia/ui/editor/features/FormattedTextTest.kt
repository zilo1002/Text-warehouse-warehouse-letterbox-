package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.data.LineAlign
import com.zilo1002.cangxia.data.ParaStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.9.0: indented text keeps real line breaks, so the cursor reaches the last character of every line. */
class FormattedTextTest {
    private val text = "丰子恺\n已故日本艺术论者。\n我从前读到。"

    @Test
    fun indentIsDrawnAsSpacesWithRealLineBreaks() {
        val out = formattedTransformed(text, 0, 0, LineAlign(), ParaStyle(indentAll = true))
        val drawn = out.text.text
        assertEquals("\u3000\u3000丰子恺\n\u3000\u3000已故日本艺术论者。\n\u3000\u3000我从前读到。", drawn)
        assertTrue(out.text.paragraphStyles.isEmpty())
        assertFalse(drawn.contains('\u200B'))
        val m = out.offsetMapping
        // Every stored offset maps into the drawn text and back to itself (the end of each line included).
        for (o in 0..text.length) assertEquals(o, m.transformedToOriginal(m.originalToTransformed(o)))
        // The added spaces map back to their line start.
        val secondLine = text.indexOf('\n') + 1
        val drawnLine = drawn.indexOf('\n') + 1
        assertEquals(secondLine, m.transformedToOriginal(drawnLine))
        assertEquals(secondLine, m.transformedToOriginal(drawnLine + 1))
        assertEquals(drawn.length, m.originalToTransformed(text.length))
    }

    @Test
    fun onlyAlignmentChangesMakeParagraphs() {
        val align = LineAlign(base = "left", lines = mapOf(1 to "center"))
        val out = formattedTransformed(text, 0, 0, align, ParaStyle())
        assertEquals(3, out.text.paragraphStyles.size)
        // Lines that share an alignment stay in one paragraph with a real break.
        val same = formattedTransformed(text, 0, 0, LineAlign(base = "center"), ParaStyle())
        assertTrue(same.text.paragraphStyles.isEmpty())
        assertEquals(text, same.text.text)
    }

    @Test
    fun plainTextIsUntouched() {
        val out = formattedTransformed(text, 0, 0, LineAlign(), ParaStyle())
        assertEquals(text, out.text.text)
        assertEquals(5, out.offsetMapping.originalToTransformed(5))
    }
}
