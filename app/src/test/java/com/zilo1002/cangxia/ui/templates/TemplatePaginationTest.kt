package com.zilo1002.cangxia.ui.templates

import com.zilo1002.cangxia.ui.templates.TemplatePagination.Kind
import com.zilo1002.cangxia.ui.templates.TemplatePagination.TextLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.2.6 PDF 分页: one page / one long page / pages broken only between whole sentences, columns and boxes. */
class TemplatePaginationTest {
    private val a4 = TemplatePagination.pageHeightDp(595, 842) // ≈ 481 dp of the 340 dp drawing

    private fun empty() = TemplatePagination.breakMap(emptyList(), emptyList())

    /** Every page is covered top to bottom by its strips, with no gap and nothing past its foot. */
    private fun assertCovered(page: TemplatePagination.Page) {
        var y = 0f
        for (seg in page.segments.sortedBy { it.dstTop }) {
            assertEquals("strip starts where the last ended", y, seg.dstTop, .6f)
            y = seg.dstTop + seg.height
        }
        assertEquals("page filled to its foot", page.heightDp, y, .6f)
    }

    @Test
    fun theA4PageIsAbout481Dp() {
        assertEquals(481.2f, a4, .2f)
        assertEquals(1.5f, TemplatePagination.LONG_PAGE_LIMIT, 0f)
    }

    @Test
    fun shortContentIsOneStandardPage() {
        val plan = TemplatePagination.plan(600f, 300f, a4, empty())
        assertEquals(Kind.SINGLE, plan.kind)
        assertEquals(1, plan.pages.size)
        assertEquals(a4, plan.pages[0].heightDp, .01f)
        assertCovered(plan.pages[0])
        // The drawing's bottom edge (frame / margin) sits at the foot of the page.
        val last = plan.pages[0].segments.last()
        assertTrue(last.chrome)
        assertEquals(600f, last.srcBottom, .01f)
    }

    @Test
    fun aLittleTallerIsOneLongPageAsTallAsTheContent() {
        val plan = TemplatePagination.plan(600f, 560f, a4, empty())
        assertEquals(Kind.LONG, plan.kind)
        assertEquals(1, plan.pages.size)
        val page = plan.pages[0]
        assertTrue(page.long)
        assertTrue(page.heightDp > a4 && page.heightDp <= a4 * 1.5f)
        assertEquals(600f, page.heightDp, .01f) // content + margins = the whole drawing here, nothing cut
        assertCovered(page)
    }

    @Test
    fun theLongPageLimitIsOneAndAHalfPages() {
        val justUnder = TemplatePagination.plan(2000f, a4 * 1.5f - 50f, a4, empty())
        assertEquals(Kind.LONG, justUnder.kind)
        val over = TemplatePagination.plan(2000f, a4 * 1.5f + 20f, a4, empty())
        assertEquals(Kind.PAGED, over.kind)
    }

    @Test
    fun longLettersBreakOnlyBetweenWholeLines() {
        // 90 lines, 14 dp tall, 22 dp apart; every 5th ends a sentence.
        val lines = (0 until 90).map { i -> TextLine(100f + i * 22f, 114f + i * 22f, if (i % 5 == 4) "句子结束。" else "还没说完，") }
        val map = TemplatePagination.breakMap(emptyList(), lines)
        val total = 100f + 90 * 22f + 60f
        val plan = TemplatePagination.plan(total, lines.last().bottom, a4, map)
        assertEquals(Kind.PAGED, plan.kind)
        assertTrue(plan.pages.size >= 4)
        plan.pages.forEach(::assertCovered)
        val content = plan.pages.flatMap { p -> p.segments.filter { !it.chrome } }
        for (seg in content) for (l in lines) {
            // No line is cut by a page edge.
            assertFalse("line ${l.top} cut at ${seg.srcTop}", seg.srcTop > l.top + .01f && seg.srcTop < l.bottom - .01f)
            assertFalse("line ${l.top} cut at ${seg.srcBottom}", seg.srcBottom > l.top + .01f && seg.srcBottom < l.bottom - .01f)
        }
        // Breaks fall after a sentence (the strict rule) and the content strips follow on without loss or overlap.
        for (i in 0 until content.size - 1) {
            assertEquals(content[i].srcBottom, content[i + 1].srcTop, .01f)
            val endLine = lines.lastOrNull { it.bottom <= content[i].srcBottom + .01f }!!
            assertTrue(TemplatePagination.endsSentence(endLine.text))
        }
        // Standard pages except possibly the last, which is never taller than 1.5 pages.
        plan.pages.dropLast(1).forEach { assertEquals(a4, it.heightDp, .01f) }
        assertTrue(plan.pages.last().heightDp <= a4 * 1.5f + .01f)
        // Continuation pages start with the drawing's top edge, every page ends with its bottom edge.
        plan.pages.drop(1).forEach { assertTrue(it.segments.first().chrome && it.segments.first().srcTop == 0f) }
        plan.pages.forEach { assertEquals(total, it.segments.last().srcBottom, .01f) }
    }

    @Test
    fun pagesAreFilledAsFarAsTheRulesAllow() {
        val lines = (0 until 120).map { i -> TextLine(40f + i * 20f, 54f + i * 20f, "一句。") }
        val map = TemplatePagination.breakMap(emptyList(), lines)
        val plan = TemplatePagination.plan(40f + 120 * 20f + 40f, lines.last().bottom, a4, map)
        val firstContent = plan.pages[0].segments.first()
        // Room on page 1 is a4 - band; the gap left is less than one line pitch.
        assertTrue(a4 - TemplatePagination.BAND - firstContent.srcBottom < 20.01f)
    }

    @Test
    fun verticalColumnsAndBoxesAreNeverCut() {
        // 竖排 blocks 318 dp tall, 24 dp apart (as 竖排信笺 draws them).
        val blocks = (0 until 5).map { b -> floatArrayOf(250f + b * 342f, 568f + b * 342f) }
        val map = TemplatePagination.breakMap(blocks, emptyList())
        val total = 250f + 5 * 342f + 8f
        val plan = TemplatePagination.plan(total, blocks.last()[1], a4, map)
        for (seg in plan.pages.flatMap { it.segments }.filter { !it.chrome }) for (b in blocks) {
            assertFalse(seg.srcTop > b[0] + .01f && seg.srcTop < b[1] - .01f)
            assertFalse(seg.srcBottom > b[0] + .01f && seg.srcBottom < b[1] - .01f)
        }
    }

    @Test
    fun oneHugeSentenceFallsBackToLineBreaks() {
        val lines = (0 until 60).map { i -> TextLine(40f + i * 20f, 54f + i * 20f, "没有句号的长句，") }
        val map = TemplatePagination.breakMap(emptyList(), lines)
        assertNull(TemplatePagination.lowestAllowed(map.strict, 0f, 400f, 100f))
        assertNotNull(map.breakIn(0f, 400f, 100f))
    }

    @Test
    fun spansMergeAndTheLowestFreeYIsFound() {
        val merged = TemplatePagination.merge(listOf(floatArrayOf(10f, 20f), floatArrayOf(15f, 30f), floatArrayOf(40f, 50f)))
        assertEquals(2, merged.size)
        assertEquals(30f, merged[0][1], 0f)
        assertEquals(35f, TemplatePagination.lowestAllowed(merged, 0f, 35f, 0f)!!, 0f)
        assertEquals(40f, TemplatePagination.lowestAllowed(merged, 0f, 45f, 0f)!!, 0f)
        assertEquals(10f, TemplatePagination.lowestAllowed(merged, 0f, 25f, 0f)!!, 0f)
        assertNull(TemplatePagination.lowestAllowed(merged, 0f, 25f, 12f))
    }

    @Test
    fun originalIsTheWholeDrawingOnOnePage() {
        val plan = TemplatePagination.plan(1800f, 1700f, a4, empty(), original = true)
        assertEquals(Kind.ORIGINAL, plan.kind)
        assertEquals(1, plan.pages.size)
        assertEquals(1800f, plan.pages[0].heightDp, 0f)
    }

    @Test
    fun sentencesAndParagraphs() {
        assertTrue(TemplatePagination.endsSentence("好的。"))
        assertTrue(TemplatePagination.endsSentence("Done."))
        assertTrue(TemplatePagination.endsSentence("亲爱的你："))
        assertFalse(TemplatePagination.endsSentence("然后，"))
        assertTrue(TemplatePagination.startsParagraph("\u3000\u3000新的一段"))
    }

    @Test
    fun aPieceThatDoesNotFitMakesALongPageInsteadOfABlankOne() {
        // A title, then 竖排 blocks 318 dp tall: page 1 holds the title and the whole first block on a long page.
        val lines = listOf(TextLine(100f, 120f, "冬夜寄友"))
        val blocks = (0 until 4).map { b -> floatArrayOf(250f + b * 342f, 568f + b * 342f) }
        val map = TemplatePagination.breakMap(blocks, lines)
        val total = 250f + 4 * 342f + 8f
        val plan = TemplatePagination.plan(total, blocks.last()[1], a4, map)
        val p1 = plan.pages[0]
        assertTrue(p1.long && p1.heightDp <= a4 * 1.5f + .01f)
        val c1 = p1.segments.first { !it.chrome }
        assertTrue(c1.srcBottom >= 568f)
        plan.pages.forEach(::assertCovered)
        for (seg in plan.pages.flatMap { it.segments }.filter { !it.chrome }) for (b in blocks) {
            assertFalse(seg.srcBottom > b[0] + .01f && seg.srcBottom < b[1] - .01f)
        }
    }

    // ———— 2.2.9: whole blocks and pictures only; small pictures two to a page, a large one alone ————

    private fun textLines(from: Float, to: Float) = generateSequence(from) { it + 30f }.takeWhile { it + 20f <= to }
        .map { TextLine(it, it + 20f, "\u4E00\u53E5\u3002") }.toList()

    private fun contentPieces(plan: TemplatePagination.Plan) = plan.pages.map { p -> p.segments.filter { !it.chrome } }

    @Test
    fun aThirdSmallPictureStartsTheNextPage() {
        val pics = listOf(floatArrayOf(20f, 120f), floatArrayOf(140f, 240f), floatArrayOf(260f, 360f))
        val map = TemplatePagination.breakMap(pics, textLines(380f, 1400f))
        val plan = TemplatePagination.plan(1500f, 1400f, a4, map, pictures = pics)
        assertEquals(Kind.PAGED, plan.kind)
        assertEquals(260f, contentPieces(plan)[0].single().srcBottom, .5f)
        plan.pages.forEach { assertCovered(it) }
    }

    @Test
    fun aLargePictureGetsAPageOfItsOwn() {
        val pic = floatArrayOf(100f, 400f)
        val map = TemplatePagination.breakMap(listOf(pic), textLines(10f, 95f) + textLines(410f, 1400f))
        val plan = TemplatePagination.plan(1500f, 1400f, a4, map, pictures = listOf(pic))
        val pieces = contentPieces(plan)
        assertEquals(100f, pieces[0].single().srcBottom, .5f)
        assertEquals(100f, pieces[1].single().srcTop, .5f)
        assertEquals(400f, pieces[1].single().srcBottom, .5f)
    }

    @Test
    fun noPictureIsEverCutEvenWhenTallerThanAPage() {
        val pic = floatArrayOf(60f, 900f)
        val map = TemplatePagination.breakMap(listOf(pic), textLines(0f, 55f) + textLines(910f, 1700f))
        val plan = TemplatePagination.plan(1800f, 1700f, a4, map, pictures = listOf(pic))
        val all = contentPieces(plan).flatten()
        assertTrue(all.any { it.srcTop <= 60.5f && it.srcBottom >= 899.5f })
        assertTrue(all.none { it.srcBottom > 60.5f && it.srcBottom < 899.5f })
        plan.pages.forEach { assertCovered(it) }
    }

    // ———— 2.3.1: pagination always ends, whatever the drawing holds ————

    @Test(timeout = 5_000)
    fun aBlockTallerThanAPageAndHugePicturesStillEndInBoundedPages() {
        // A frame-like block six pages tall, then two pictures each two pages tall, then text.
        val block = floatArrayOf(10f, 10f + a4 * 6)
        val pics = listOf(floatArrayOf(a4 * 6 + 40f, a4 * 8 + 40f), floatArrayOf(a4 * 8 + 60f, a4 * 10 + 60f))
        val lines = textLines(a4 * 10 + 80f, a4 * 12)
        val map = TemplatePagination.breakMap(listOf(block) + pics, lines)
        val end = a4 * 12
        val plan = TemplatePagination.plan(end + 60f, end, a4, map, pictures = pics)
        assertEquals(Kind.PAGED, plan.kind)
        assertTrue("pages ${plan.pages.size}", plan.pages.size in 6..40)
        // The content runs on from page to page with no gap and reaches the end.
        var y = 0f
        for (seg in contentPieces(plan).flatten()) {
            assertEquals(y, seg.srcTop, .6f)
            assertTrue(seg.srcBottom > seg.srcTop)
            y = seg.srcBottom
        }
        assertTrue(y >= end - .5f)
        for (p in plan.pages) {
            assertCovered(p)
            assertTrue("page ${p.heightDp}", p.heightDp <= a4 * TemplatePagination.MAX_PIECE_PAGES + .5f)
        }
        // The two pictures (two pages each) are still never cut.
        for (seg in contentPieces(plan).flatten()) for (pic in pics) {
            assertFalse(seg.srcBottom > pic[0] + .5f && seg.srcBottom < pic[1] - .5f)
        }
    }

    @Test(timeout = 5_000)
    fun oneUnbreakableSpanOverTheWholeLetterIsCutIntoPages() {
        val all = floatArrayOf(0f, 9000f)
        val plan = TemplatePagination.plan(9040f, 9000f, a4, TemplatePagination.breakMap(listOf(all), emptyList()), pictures = listOf(all))
        assertTrue(plan.pages.size in 10..40)
        plan.pages.forEach { assertCovered(it) }
    }

    @Test
    fun thePaperPictureStaysSmall() {
        val k = com.zilo1002.cangxia.ui.paper.PaperRaster.rasterScale(595f, 842f, 2_500_000L)
        assertEquals(2f, k, .001f)
        val tall = com.zilo1002.cangxia.ui.paper.PaperRaster.rasterScale(595f, 14_000f, 2_500_000L)
        assertTrue(595f * tall * 14_000f * tall <= 2_500_001f)
    }
}
