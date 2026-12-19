package com.zilo1002.cangxia.ui.templates

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.CloudFonts
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.ParaStyle
import com.zilo1002.cangxia.data.templates.TemplateDoc
import com.zilo1002.cangxia.ui.editor.features.BackgroundOptions
import com.zilo1002.cangxia.ui.editor.features.PaperGroups
import com.zilo1002.cangxia.ui.paper.PaperArt
import java.io.File
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 2.2.5: draws the new papers, 竖排信笺 with a title on either side, 横排信笺 in the writer's font, and share cards
 * (plain letters on ruled / textured papers, a writer's template on another paper) into app/build/template-shots/,
 * and checks each one draws. CI pushes them to the template-shots branch.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PaperAndExportShotsTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val out = File("build/template-shots").apply { mkdirs() }
    private val kai = "cx_lxgw_wenkai_lite.ttf"

    private fun installFonts() {
        val repo = listOf(File("../cloud-fonts"), File("cloud-fonts")).first { it.isDirectory }
        val dir = File(context.filesDir, "fonts-cloud").apply { mkdirs() }
        (listOf(TplFonts.SERIF_VF.file, TplFonts.SANS_VF.file, kai)).forEach { File(repo, it).copyTo(File(dir, it), overwrite = true) }
        CloudFonts.reindexForTests(context)
        TplFonts.init(context)
    }

    private fun save(bmp: Bitmap, name: String) {
        File(out, name).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun draw(input: TplInput, name: String): Float {
        val renderer = TemplateRenderers.get(input.template.id)!!
        val h = renderer.draw(TplPainter(null, 1f), input)
        val bmp = Bitmap.createBitmap(1020, (h * 3f).toInt(), Bitmap.Config.ARGB_8888)
        renderer.draw(TplPainter(Canvas(bmp), 3f).also { it.pageH = h }, input)
        save(bmp, name)
        return h
    }

    @Test
    fun everyPaperDrawsItsSwatchAndPage() {
        org.robolectric.RuntimeEnvironment.setQualifiers("zh-rCN")
        installFonts()
        val dp = 3f
        val tileW = 150 * dp; val tileH = 96 * dp; val gap = 12 * dp; val head = 22 * dp
        val sheet = Bitmap.createBitmap((2 * tileW + 3 * gap).toInt(), (PaperGroups.size * (tileH + head + gap) + gap).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(sheet)
        c.drawColor(android.graphics.Color.rgb(250, 248, 243))
        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12 * dp; color = android.graphics.Color.rgb(138, 126, 114) }
        val names = BackgroundOptions.associateBy { it.key }
        PaperGroups.forEachIndexed { row, group ->
            val top = gap + row * (tileH + head + gap)
            c.drawText(com.zilo1002.cangxia.util.tr(group.titleRes), gap, top + 14 * dp, label)
            group.keys.forEachIndexed { col, key ->
                val left = gap + col * (tileW + gap)
                val tile = Bitmap.createBitmap(tileW.toInt(), tileH.toInt(), Bitmap.Config.ARGB_8888)
                PaperArt.drawSwatch(Canvas(tile), key, tileW, tileH, dp)
                if (key == "plantBorder") Canvas(tile).drawRect(0f, 0f, tileW, tileH, Paint().apply { style = Paint.Style.STROKE; color = android.graphics.Color.rgb(130, 150, 111); strokeWidth = 3f })
                c.drawBitmap(tile, left, top + head, null)
                c.drawText(names.getValue(key).label, left + 8 * dp, top + head + tileH - 8 * dp, Paint(label).apply { color = android.graphics.Color.rgb(60, 54, 48) })
            }
        }
        save(sheet, "papers_sheet.png")
        for (key in listOf("narrowLined", "newsprint", "coldPress", "washi", "matte", "xuan", "parchment", "lined", "dottedPaper")) {
            val page = Bitmap.createBitmap((360 * 2), (560 * 2), Bitmap.Config.ARGB_8888)
            PaperArt.drawPage(Canvas(page), key, page.width.toFloat(), page.height.toFloat(), 2f, fill = true)
            // Something besides the plain colour was drawn.
            val base = PaperArt.baseColor(key)
            // Every pixel: 点阵's dots are small and fall between any fixed sampling step.
            val px = IntArray(page.width * page.height)
            page.getPixels(px, 0, page.width, 0, 0, page.width, page.height)
            assertTrue(key, px.any { it != base })
            save(page, "paper_page_$key.png")
        }
    }

    @Test
    fun verticalLetterShowsItsTitleOnEitherSide() {
        org.robolectric.RuntimeEnvironment.setQualifiers("zh-rCN")
        installFonts()
        val t = TemplateCatalog.get(context, "12")!!
        val sample = t.sample("zh")
        val doc = TemplateDoc.parse(t, "\u51AC\u591C\u5BC4\u53CB", sample.body, emptyList(), sample.date)
        for (side in listOf(ParaStyle.SIDE_RIGHT, ParaStyle.SIDE_LEFT)) {
            val input = TplInput(t, doc, "zh", photo = { null }, art = { TemplateArt.art(context, it) }, verticalSide = side)
            assertTrue(draw(input, "12_title_${side}_zh.png") >= 600f)
        }
    }

    @Test
    fun templatesUseTheWritersFont() {
        org.robolectric.RuntimeEnvironment.setQualifiers("zh-rCN")
        installFonts()
        val face = Typeface.createFromFile(File(context.filesDir, "fonts-cloud/$kai"))
        val plain = TplPainter(null, 1f)
        val picked = TplPainter(null, 1f).also { it.fontOverride = face }
        assertNotEquals(plain.textWidth("Dear friend, hello", plain.serif(14f)), picked.textWidth("Dear friend, hello", picked.serif(14f)), .01f)
        for (id in listOf("27", "12", "07")) {
            val t = TemplateCatalog.get(context, id)!!
            val s = t.sample("zh")
            val doc = TemplateDoc.parse(t, s.title, s.body, s.art, s.date)
            val input = TplInput(t, doc, "zh", photo = { i -> doc.photos.getOrNull(i)?.let { TemplateArt.art(context, it) } },
                art = { TemplateArt.art(context, it) }, sample = true, fontOverride = face)
            draw(input, "${id}_font_zh.png")
        }
    }

    @Test
    fun shareCardsDrawThePaperTheFontAndTheTemplate() {
        org.robolectric.RuntimeEnvironment.setQualifiers("zh-rCN")
        installFonts()
        val body = "\u4EB2\u7231\u7684\u4F60\uFF1A\n\u5C55\u4FE1\u4F73\u3002\u5317\u65B9\u4ECA\u5929\u843D\u4E86\u7B2C\u4E00\u573A\u96EA\uFF0C\u7A97\u5916\u7684\u69D0\u6811\u4E00\u591C\u4E4B\u95F4\u767D\u4E86\u5934\u3002\n\u7B49\u6625\u5929\u6765\u4E86\uFF0C\u6211\u4EEC\u53BB\u6C5F\u8FB9\u8D70\u8D70\u5427\u3002"
        for ((key, font) in listOf("dottedPaper" to "lxgwWenKai", "lined" to "lxgwWenKai", "narrowLined" to "default", "newsprint" to "default", "washi" to "lxgwWenKai", "navy" to "default")) {
            val note = Note(id = 7, title = "\u51AC\u591C", body = body, backgroundKey = key, fontFamily = font, createdAt = 1797307200000L)
            val file = com.zilo1002.cangxia.ui.preview.renderNoteCardImage(context, note, emptyList())
            val bmp = BitmapFactory.decodeFile(file.path)
            assertNotNull(key, bmp)
            save(bmp, "share_${key}.png")
        }
        // A template letter in the writer's font on its own paper, and one on another paper (横排信笺 on 宣纸).
        val t27 = TemplateCatalog.get(context, "27")!!
        val s = t27.sample("zh")
        for ((key, name) in listOf(t27.background to "share_27_own.png", "xuan" to "share_27_xuan.png", "kraft" to "share_27_kraft.png")) {
            val note = Note(id = 8, title = s.title, body = s.body, backgroundKey = key, fontFamily = "lxgwWenKai", templateId = "27", createdAt = s.date)
            val input = TemplateExport.prepare(context, note, emptyList())!!
            assertNotNull(input.fontOverride)
            save(TemplateExport.bitmap(context, input, note, 1080), name)
        }
        // 竖排信笺 with a title, on the left, as the share card draws it.
        val t12 = TemplateCatalog.get(context, "12")!!
        val note12 = Note(id = 9, title = "\u51AC\u591C\u5BC4\u53CB", body = t12.sample("zh").body, backgroundKey = t12.background,
            paraStyle = "vs=l", templateId = "12", createdAt = 1797307200000L)
        val input12 = TemplateExport.prepare(context, note12, emptyList())!!
        assertTrue(input12.verticalSide == ParaStyle.SIDE_LEFT)
        save(TemplateExport.bitmap(context, input12, note12, 1080), "share_12_left.png")
    }

    /** 2.2.6: a template letter's PDF pages as planned (drawn to bitmaps, the same drawing the PDF pages get). */
    private fun renderPlan(note: Note, name: String, paper: com.zilo1002.cangxia.ui.preview.PdfPaper = com.zilo1002.cangxia.ui.preview.PdfPaper.A4): TemplatePagination.Plan {
        val input = TemplateExport.prepare(context, note, emptyList())!!
        val (plan, hDp) = TemplateExport.plan(context, input, note, paper)
        val widthPx = 600f
        val s = widthPx / 340f
        val keepMax = TemplatePagination.keepMaxFor(TemplatePagination.pageHeightDp(paper.widthPt, paper.heightPt))
        val pages = plan.pages.map { pg ->
            val bmp = Bitmap.createBitmap(widthPx.toInt(), (pg.heightDp * s).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.WHITE)
            TemplateExport.drawPage(context, Canvas(bmp), input, note, pg, widthPx, hDp, keepMax)
            bmp
        }
        pages.forEachIndexed { i, b -> save(b, "pdf_${name}_p${i + 1}.png") }
        // All pages side by side, as the preview lists them.
        val gap = 24
        val sheet = Bitmap.createBitmap(pages.sumOf { it.width } + gap * (pages.size + 1), pages.maxOf { it.height } + 2 * gap, Bitmap.Config.ARGB_8888)
        val c = Canvas(sheet)
        c.drawColor(android.graphics.Color.rgb(233, 230, 222))
        var x = gap.toFloat()
        for (b in pages) { c.drawBitmap(b, x, gap.toFloat(), null); x += b.width + gap }
        save(sheet, "pdf_${name}_sheet.png")
        File(out, "pdf_${name}.txt").writeText("${plan.kind} pages=${plan.pages.size} heights=${plan.pages.map { it.heightDp.toInt() }}\n")
        return plan
    }

    @Test
    fun templatePdfPagesFollowTheContent() {
        org.robolectric.RuntimeEnvironment.setQualifiers("zh-rCN")
        installFonts()
        val a4 = TemplatePagination.pageHeightDp(595, 842)
        val t27 = TemplateCatalog.get(context, "27")!!
        val s27 = t27.sample("zh")
        // A little taller than one page: one long page, frame / signature / seal whole.
        val short = Note(id = 20, title = s27.title, body = s27.body, backgroundKey = t27.background, templateId = "27", createdAt = s27.date)
        val p1 = renderPlan(short, "27_short")
        assertTrue(p1.pages.size == 1)
        // Long letters: standard pages broken between sentences, each with the frame.
        val prose27 = s27.body.lines().drop(1).filter { !it.contains("\uFF1A") }.joinToString("\n")
        val longBody = s27.body + ("\n" + prose27).repeat(4)
        val long = Note(id = 21, title = s27.title, body = longBody, backgroundKey = t27.background, templateId = "27", createdAt = s27.date)
        val p2 = renderPlan(long, "27_long")
        assertTrue(p2.pages.size >= 2)
        p2.pages.dropLast(1).forEach { assertTrue(Math.abs(it.heightDp - a4) < .5f) }
        assertTrue(p2.pages.last().heightDp <= a4 * TemplatePagination.LONG_PAGE_LIMIT + .5f)
        // 竖排信笺: pages break between whole column blocks.
        val t12 = TemplateCatalog.get(context, "12")!!
        val sample12 = t12.sample("zh").body
        val prose12 = sample12.lines().filter { !it.contains("\uFF1A") || it.endsWith("\uFF1A") }.joinToString("\n")
        val body12 = sample12 + ("\n" + prose12).repeat(3)
        val v = Note(id = 22, title = "\u51AC\u591C\u5BC4\u53CB", body = body12, backgroundKey = t12.background, templateId = "12", createdAt = 1797307200000L)
        renderPlan(v, "12_long")
        // Every built-in template on A4: which kind each one gets (one page / long page / pages).
        val kinds = StringBuilder()
        var single: Note? = null
        for (id in listOf("01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12", "13", "15", "17", "18", "19", "20", "23", "24", "26", "27", "28")) {
            val t = TemplateCatalog.get(context, id) ?: continue
            val smp = t.sample("zh")
            val n = Note(id = 30, title = smp.title, body = smp.body, backgroundKey = t.background, templateId = id, createdAt = smp.date)
            val input = TemplateExport.prepare(context, n, emptyList()) ?: continue
            val plan = TemplateExport.plan(context, input, n, com.zilo1002.cangxia.ui.preview.PdfPaper.A4).first
            kinds.append("$id ${plan.kind} ${plan.pages.size}\n")
            if (plan.kind == TemplatePagination.Kind.SINGLE && single == null) single = n
            assertTrue(id, plan.pages.isNotEmpty())
        }
        File(out, "pdf_kinds.txt").writeText(kinds.toString())
        single?.let { renderPlan(it, "single") }
        // A short 竖排信笺 on Legal paper (taller page) to show one standard page when everything fits.
        val shortV = Note(id = 23, title = "\u51AC\u591C", body = "\u5C55\u4FE1\u4F73\u3002", backgroundKey = t12.background, templateId = "12", createdAt = 1797307200000L)
        renderPlan(shortV, "12_short_legal", com.zilo1002.cangxia.ui.preview.PdfPaper.LEGAL)
    }

    @Test
    fun collectionStillDrawingKeepsEveryWordLine() {
        org.robolectric.RuntimeEnvironment.setQualifiers("zh-rCN")
        installFonts()
        val t = TemplateCatalog.get(context, "26")!!
        // The album back scrolls to all of an entry's words; the still drawing must grow to hold them all too
        // (it used to stop at 14 wrapped lines, so anything past that never reached the share picture or PDF).
        val note = Note(id = 60, title = "收集册", body = "字".repeat(600), backgroundKey = t.background, templateId = "26", createdAt = 1_700_000_000_000L)
        val input = TemplateExport.prepare(context, note, emptyList())!!
        val record = TplLayoutRecord()
        val h = TemplateRenderers.get("26")!!.draw(TplPainter(null, 1f).also { it.record = record }, input)
        assertTrue(h > 900f)
        assertTrue(record.contentBottom > 900f)
        assertTrue(record.lines.any { it.bottom > 800f && it.text.contains("字") })
    }

    @Test
    fun collectionVideoPagePlansAndDraws() {
        org.robolectric.RuntimeEnvironment.setQualifiers("zh-rCN")
        installFonts()
        // 2.4.0: a collection page may be a video. Export must plan pages and draw (the video's first
        // frame is its cover; a missing/unreadable file falls back to the placeholder, never a crash).
        // PdfDocument itself cannot run under Robolectric here, so this asserts the plan + bitmap path
        // that both the share picture and the raster PDF share.
        val video = "a1b2c3d4e5f6"
        val photo = "0123456789ab"
        val body = com.zilo1002.cangxia.data.templates.CollectionBook.serialise(
            listOf(
                com.zilo1002.cangxia.data.templates.CollectionEntry(video, "video page words", videos = setOf(video)),
                com.zilo1002.cangxia.data.templates.CollectionEntry(photo, "photo page words"),
            ),
        )
        val note = Note(
            id = 61, title = "收集册视频页", body = body, backgroundKey = "plain", templateId = "26",
            createdAt = 1_700_000_000_000L,
        )
        val attachments = listOf(
            com.zilo1002.cangxia.data.Attachment(noteId = 61, kind = "video", path = "missing.mp4", extra = "anchor=$video"),
            com.zilo1002.cangxia.data.Attachment(noteId = 61, kind = "photo", path = "missing.jpg", extra = "anchor=$photo"),
        )
        val input = TemplateExport.prepare(context, note, attachments)!!
        // The video anchor reaches the drawing input (first-frame cover lookup), not filtered out.
        assertTrue(input.doc.anchorPhotos.containsKey(video))
        assertTrue(input.doc.anchorPhotos.containsKey(photo))
        val (plan, hDp) = TemplateExport.plan(context, input, note, com.zilo1002.cangxia.ui.preview.PdfPaper.A4)
        assertTrue(hDp > 0f)
        assertTrue(plan.pages.isNotEmpty())
        val bmp = TemplateExport.bitmap(context, input, note, 540)
        assertTrue(bmp.width > 0 && bmp.height > 0)
    }

    @Test
    fun layoutPapersAlignTheTextInShareCards() {
        org.robolectric.RuntimeEnvironment.setQualifiers("zh-rCN")
        installFonts()
        val body = "\u4EB2\u7231\u7684\u4F60\uFF1A\n\u5C55\u4FE1\u4F73\u3002\u5317\u65B9\u4ECA\u5929\u843D\u4E86\u7B2C\u4E00\u573A\u96EA\uFF0C\u7A97\u5916\u7684\u69D0\u6811\u4E00\u591C\u4E4B\u95F4\u767D\u4E86\u5934\u3002\nWinter is here, and the first snow fell today."
        for ((key, style) in listOf("lined" to "", "kraft" to "", "dottedPaper" to "", "narrowLined" to "rc=C4574E;rw=1.8", "lined" to "rc=5B8DB8;rw=2")) {
            val note = Note(id = 40, title = "\u51AC\u591C", body = body, backgroundKey = key, fontFamily = "lxgwWenKai", paraStyle = style, createdAt = 1797307200000L)
            val file = com.zilo1002.cangxia.ui.preview.renderNoteCardImage(context, note, emptyList())
            val bmp = BitmapFactory.decodeFile(file.path)
            assertNotNull(key, bmp)
            save(bmp, "align_${key}${if (style.isEmpty()) "" else "_styled"}.png")
        }
    }
}
