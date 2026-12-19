package com.zilo1002.cangxia.ui.templates

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.CloudFonts
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.templates.CollectionBook
import com.zilo1002.cangxia.data.templates.CollectionEntry
import com.zilo1002.cangxia.data.templates.TemplateDoc
import com.zilo1002.cangxia.ui.preview.PdfPaper
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 2.4.1: the shapes a 收集册 booklet takes in real use (dozens of pages, 9 pictures a page, very long card
 * text, one giant line, videos, empty) must always paginate and draw — a plan that throws or comes back
 * empty is what surfaced on device as "无法创建 PDF 文件". PdfDocument itself cannot run under Robolectric,
 * so this covers the plan + bitmap drawing half of the export path.
 */
@RunWith(RobolectricTestRunner::class) @Config(sdk=[34]) @GraphicsMode(GraphicsMode.Mode.NATIVE)
class CollectionExportShapesTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun fonts() {
        val repo = listOf(File("../cloud-fonts"), File("cloud-fonts")).first { it.isDirectory }
        val dir = File(ctx.filesDir, "fonts-cloud").apply { mkdirs() }
        listOf(TplFonts.SERIF_VF.file, TplFonts.SANS_VF.file, "cx_lxgw_wenkai_lite.ttf").forEach { File(repo, it).copyTo(File(dir, it), overwrite = true) }
        CloudFonts.reindexForTests(ctx)
        TplFonts.init(ctx)
    }

    private fun bmp(seed: Int): Bitmap {
        val b = Bitmap.createBitmap(240, 180, Bitmap.Config.ARGB_8888)
        b.eraseColor(android.graphics.Color.rgb(80 + seed % 150, 100, 140))
        return b
    }

    private fun checkShape(name: String, entries: List<CollectionEntry>, papers: List<PdfPaper>) {
        val t = TemplateCatalog.get(ctx, "26")!!
        val allAnchors = entries.flatMap { it.anchors }
        val photos = allAnchors.mapIndexed { i, a -> "f${i}_$a.jpg" }
        val byAnchor = allAnchors.mapIndexed { i, a -> a to photos[i] }.toMap()
        val body = CollectionBook.serialise(entries)
        val doc = TemplateDoc.parse(t, "shape-$name", body, photos, 1_700_000_000_000L, emptyList(), "", byAnchor)
        val bitmaps = photos.mapIndexed { i, _ -> if (i % 7 == 3) null else bmp(i) }
        val input = TplInput(t, doc, "zh", photo = { i -> bitmaps.getOrNull(i) }, art = { null })
        val note = Note(id = 99, title = "shape-$name", body = body, backgroundKey = t.background, templateId = "26", createdAt = 1_700_000_000_000L)
        for (paper in papers) {
            val (plan, hDp) = TemplateExport.plan(ctx, input, note, paper)
            assertTrue("$name/$paper: hDp=$hDp", hDp > 0f)
            assertTrue("$name/$paper: no pages", plan.pages.isNotEmpty())
            assertTrue("$name/$paper: a page has no height", plan.pages.all { it.heightDp > 0f })
            // Segments are page-local on screen (dstTop) but absolute in the drawing (srcTop):
            // every strip must stay inside the drawing and be non-empty.
            assertTrue("$name/$paper: a segment leaves the drawing", plan.pages.flatMap { it.segments }.all { it.srcTop >= 0f && it.height > 0f && it.srcTop + it.height <= plan.contentHeight + 2f })
            val wPt = paper.widthPt.toFloat()
            val s = wPt / 340f
            val keepMax = TemplatePagination.keepMaxFor(TemplatePagination.pageHeightDp(paper.widthPt, paper.heightPt))
            var drawn = 0
            for (pg in plan.pages) {
                val hPx = (pg.heightDp * s).toInt().coerceIn(1, 4000)
                val bmp = Bitmap.createBitmap(wPt.toInt().coerceAtLeast(1), hPx, Bitmap.Config.ARGB_8888)
                TemplateExport.drawPage(ctx, Canvas(bmp), input, note, pg, wPt, hDp, keepMax)
                bmp.recycle()
                drawn++
            }
            assertTrue("$name/$paper: drawn=$drawn pages=${plan.pages.size}", drawn == plan.pages.size)
        }
    }

    @Test fun collectionShapesPlanAndDraw() {
        org.robolectric.RuntimeEnvironment.setQualifiers("zh-rCN")
        fonts()
        fun a(n: Int) = "%012d".format(n)
        val papers = listOf(PdfPaper.A4, PdfPaper.A5, PdfPaper.LEGAL, PdfPaper.LETTER)
        // many short entries (a booklet of dozens of pages)
        checkShape("many40", (0 until 40).map { i -> CollectionEntry(a(i), "第${i}页的说明文字，一些回忆和心情，写得不长不短刚刚好。".repeat(2)) }, papers)
        // 9 photos per page
        checkShape("nine9x5", (0 until 5).map { p -> CollectionEntry(null, "九图页 ${p} 的文字", videos = emptySet()).withAnchors((0 until 9).map { k -> a(1000 + p * 9 + k) }) }, papers)
        // very long text per card
        checkShape("longtext", (0 until 3).map { i -> CollectionEntry(a(2000 + i), "这是一段很长的收集册背面文字。".repeat(120)) }, papers)
        // one giant single-line text (no spaces/punctuation breaks)
        checkShape("giantline", listOf(CollectionEntry(a(3000), "字".repeat(5000))), papers)
        // text only, no photos
        checkShape("textonly", (0 until 12).map { CollectionEntry(null, "只有文字没有图片的一页说明内容。".repeat(3)) }, papers)
        // videos mixed + missing covers
        checkShape("videos", (0 until 6).map { i -> CollectionEntry(a(4000 + i), "视频页 $i 的说明", videos = setOf(a(4000 + i))) }, papers)
        // 2.4.4: a big booklet (60 long pages) — the culled redraw + wrap cache keep its draw pass short
        checkShape("big60", (0 until 60).map { i -> CollectionEntry(a(10000 + i), "第${i}页。".plus("这是一段很长的收集册背面文字，记录了当时的心情和来龙去脉。".repeat(20))) }, listOf(PdfPaper.A4))
        // empty-ish entries
        checkShape("empty", listOf(CollectionEntry(), CollectionEntry(null, ""), CollectionEntry(a(5000), "")), papers)
    }
}
