package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.2.5 纸张书写习惯: each paper's line height, spacing, margins and rules, and the writer's own settings winning. */
class PaperWritingTest {
    @Test
    fun ruledPapersSetTheirPitch() {
        assertEquals(PaperRule.LINES, PaperWriting.of("lined").rule)
        assertEquals(PaperRule.LINES, PaperWriting.of("narrowLined").rule)
        assertTrue(PaperWriting.of("narrowLined").lineHeightEm!! < PaperWriting.of("lined").lineHeightEm!!)
        assertEquals(PaperRule.GRID, PaperWriting.of("gridPaper").rule)
        assertEquals(PaperRule.TIANZIGE, PaperWriting.of("tianzige").rule)
    }

    @Test
    fun tianzigeGivesEachCharacterAWholeCell() {
        val w = PaperWriting.of("tianzige")
        // A CJK glyph is 1 em wide: with the spacing it takes exactly one cell, and the cell is one line tall.
        assertEquals(w.lineHeightEm!!, 1f + w.letterSpacingEm!!, 1e-4f)
    }

    @Test
    fun brushPapersHaveWiderMarginsAndPlainPapersStayAsTheyWere() {
        assertTrue(PaperWriting.of("xuan").sidePaddingDp > 0f)
        assertTrue(PaperWriting.of("washi").sidePaddingDp > 0f)
        for (key in listOf("paper", "cream", "kraft", "photo", "custom:#112233", "unknown")) {
            assertEquals(key, PaperWriting.PLAIN, PaperWriting.of(key))
            assertEquals(PaperWriting.DEFAULT_LINE_HEIGHT_EM, PaperWriting.lineHeightEm(key, null), 0f)
            assertEquals(0f, PaperWriting.letterSpacingEm(key, null), 0f)
        }
    }

    @Test
    fun theWritersOwnSpacingWins() {
        assertEquals(2.2f, PaperWriting.lineHeightEm("lined", 2.2f), 0f)
        assertEquals(1.75f, PaperWriting.lineHeightEm("lined", null), 0f)
        assertEquals(.1f, PaperWriting.letterSpacingEm("tianzige", .1f), 0f)
        assertEquals(.5f, PaperWriting.letterSpacingEm("tianzige", null), 0f)
        assertNull(PaperWriting.of("newsprint").letterSpacingEm)
    }

    @Test
    fun rulesFallUnderEachLine() {
        assertEquals(listOf(30f, 50f, 70f), PaperWriting.ruleOffsets(10f, 60f, 20f))
        assertTrue(PaperWriting.ruleOffsets(0f, 100f, 0f).isEmpty())
        assertTrue(PaperWriting.ruleOffsets(0f, 1e9f, 1f).size <= 4000)
        assertEquals(5, PaperWriting.cellsAcross(100f, 20f))
        assertEquals(1, PaperWriting.cellsAcross(10f, 20f))
    }
}
