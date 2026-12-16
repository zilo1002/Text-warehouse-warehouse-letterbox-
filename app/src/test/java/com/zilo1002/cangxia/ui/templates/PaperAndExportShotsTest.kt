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
        for (key in listOf("narrowLined", "tianzige", "newsprint", "coldPress", "washi", "matte", "xuan", "parchment", "lined", "gridPaper")) {
            val page = Bitmap.createBitmap((360 * 2), (560 * 2), Bitmap.Config.ARGB_8888)
            PaperArt.drawPage(Canvas(page), key, page.width.toFloat(), page.height.toFloat(), 2f, fill = true)
            // Something besides the plain colour was drawn.
            val base = PaperArt.baseColor(key)
            var differs = false
            for (y in 0 until page.height step 7) for (x in 0 until page.width step 7) if (page.getPixel(x, y) != base) { differs = true }
            assertTrue(key, differs)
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
        for ((key, font) in listOf("tianzige" to "lxgwWenKai", "lined" to "lxgwWenKai", "narrowLined" to "default", "newsprint" to "default", "washi" to "lxgwWenKai", "navy" to "default")) {
            val note = Note(id = 7, title = "\u51AC\u591C", body = body, backgroundKey = key, fontFamily = font, createdAt = 1797307200000L)
            val file = com.zilo1002.cangxia.ui.preview.renderNoteCardImage(context, note, emptyList())
            val bmp = BitmapFactory.decodeFile(file.path)
            assertNotNull(key, bmp)
            save(bmp, "share_${key}.png")
        }
        // A template letter in the writer's font on its own paper, and one on another paper (横排信笺 on 宣纸).
        val t27 = TemplateCatalog.get(context, "27")!!
        val s = t27.sample("zh")
        for ((key, name) in listOf(t27.background to "share_27_own.png", "xuan" to "share_27_xuan.png", "tianzige" to "share_27_tianzige.png")) {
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
}
