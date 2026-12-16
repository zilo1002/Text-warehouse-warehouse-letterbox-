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
        for (key in listOf("paper", "cream", "photo", "custom:#112233", "unknown")) {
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

    @Test
    fun layoutPapersAllFollowTheText() {
        // 2.2.6 版面适配纸: 横线, 窄横线, 方格, 田字格, 点阵 and 牛皮纸 all draw their lines from the text.
        for (key in listOf("lined", "narrowLined", "gridPaper", "tianzige", "dottedPaper", "kraft")) assertTrue(key, PaperWriting.of(key).ruled)
        assertEquals(PaperRule.LINES, PaperWriting.of("kraft").rule)
        assertEquals(PaperRule.DOTS, PaperWriting.of("dottedPaper").rule)
    }

    @Test
    fun gridCellsHoldOneCharacterWhateverTheLineHeight() {
        // A CJK glyph is 1 em: glyph + spacing = cell = one line, also when the writer changed 行间距.
        assertEquals(.5f, PaperWriting.letterSpacingEm("gridPaper", null, null), 1e-4f)
        assertEquals(.5f, PaperWriting.letterSpacingEm("tianzige", null, null), 1e-4f)
        assertEquals(1f, PaperWriting.letterSpacingEm("tianzige", null, 2f), 1e-4f)
        assertEquals(.2f, PaperWriting.letterSpacingEm("tianzige", .2f, 2f), 1e-4f)
        assertEquals(0f, PaperWriting.letterSpacingEm("lined", null, 2f), 0f)
        assertEquals(.06f, PaperWriting.letterSpacingEm("xuan", null, null), 1e-4f)
        for (em in listOf(1.2f, 1.5f, 2f, 2.6f)) assertEquals(em, 1f + PaperWriting.cellLetterSpacingEm(em), 1e-4f)
    }

    @Test
    fun theLineSitsUnderTheGlyphsInsideItsRow() {
        val text = 18f
        for (em in listOf(1.4f, 1.75f, 1.8f, 2.4f)) {
            val lh = text * em
            val y = PaperWriting.lineRuleY(lh, text)
            // Text is centred in its row; its em box reaches ~0.56 em below the centre: the line is just under it.
            assertTrue("em $em", y >= lh / 2f + .55f * text || y >= lh * .97f - .01f)
            assertTrue("em $em", y <= lh)
        }
        assertEquals(31.5f / 2f + .6f * 18f, PaperWriting.lineRuleY(31.5f, 18f), 1e-3f)
    }

    @Test
    fun blocksSnapToWholeRows() {
        assertEquals(64f, PaperWriting.snapToRows(40f, 32f), 0f)
        assertEquals(32f, PaperWriting.snapToRows(32f, 32f), 0f)
        assertEquals(32f, PaperWriting.snapToRows(32.3f, 32f), 0f) // rounding slack
        assertEquals(96f, PaperWriting.snapToRows(65f, 32f), 0f)
        assertEquals(32f, PaperWriting.snapToRows(1f, 32f), 0f)
        assertEquals(0f, PaperWriting.snapToRows(0f, 32f), 0f)
    }

    @Test
    fun cellsStartAtTheTextsLeftEdge() {
        val cols = PaperWriting.cellColumns(0f, 200f, 16f, 27f)
        assertTrue(16f in cols)
        assertEquals(27f, cols[1] - cols[0], 1e-4f)
        assertTrue(cols.first() >= -.01f && cols.first() < 27f)
        // A character n cells in is centred at textLeft + (n + .5) cells: inside cell n.
        val n = 3
        val center = 16f + (n + .5f) * 27f
        assertTrue(center > 16f + n * 27f && center < 16f + (n + 1) * 27f)
    }

    @Test
    fun theWritersLineColourAndThicknessAreKeptWithTheLetter() {
        val st = ParaStyle(ruleColor = "5b8db8", ruleWidth = 1.6f)
        val stored = st.encode()
        assertTrue(stored.contains("rc=5B8DB8") && stored.contains("rw=1.6"))
        val back = ParaStyle.parse(stored)
        assertEquals("5B8DB8", back.ruleColor)
        assertEquals(1.6f, back.ruleWidth!!, 1e-4f)
        val rs = RuleStyle.of(back)
        assertEquals(1.6f, rs.widthScale, 1e-4f)
        assertEquals(0x5B8DB8, rs.color!! and 0xFFFFFF)
        // Nothing set: the paper's own look; nonsense is ignored; thickness is clamped.
        assertEquals(RuleStyle.DEFAULT, RuleStyle.of(ParaStyle.parse("")))
        assertNull(ParaStyle.parse("rc=zz").ruleColor)
        assertEquals(3f, ParaStyle.parse("rw=9").ruleWidth!!, 0f)
        // Older letters read exactly as before.
        assertEquals("i=1;vs=l", ParaStyle.parse("i=1;vs=l").encode())
    }
}
