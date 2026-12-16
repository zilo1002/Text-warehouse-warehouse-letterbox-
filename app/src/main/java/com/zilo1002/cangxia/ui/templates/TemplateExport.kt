package com.zilo1002.cangxia.ui.templates

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.toArgb
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.StickerLayer
import com.zilo1002.cangxia.data.templates.LetterTemplate
import com.zilo1002.cangxia.data.templates.MONTH_REVIEW_TEMPLATE
import com.zilo1002.cangxia.data.templates.MonthStats
import com.zilo1002.cangxia.data.templates.TemplateDoc
import com.zilo1002.cangxia.data.templates.templateLanguage
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.ui.preview.RichCanvasText
import com.zilo1002.cangxia.ui.preview.StickerCanvas

/**
 * 2.2.0 模板市集: a template letter as the share card and the PDF draw it — the same drawing as the reader
 * (template, paper, pictures and stickers), at any width. Call off the main thread.
 */
object TemplateExport {
    /** The template and renderer of [note], or null for a plain letter (or a template this version cannot draw). */
    fun templateOf(context: Context, note: Note): LetterTemplate? {
        if (note.templateId.isEmpty() || TemplateRenderers.get(note.templateId) == null) return null
        return TemplateCatalog.get(context, note.templateId)
    }

    /** The month a 月度回顾 letter looks back on, or null for every other template. */
    fun reviewMonth(template: LetterTemplate, note: Note): java.time.YearMonth? {
        if (template.id != MONTH_REVIEW_TEMPLATE) return null
        val doc = TemplateDoc.parse(template, note.title, note.body, emptyList(), note.createdAt)
        return MonthStats.resolveMonth(doc.value("month"), note.createdAt)
    }

    fun input(context: Context, template: LetterTemplate, note: Note, attachments: List<Attachment>, month: MonthStats?): TplInput {
        TplFonts.init(context)
        val photos = templatePhotoPaths(note.body, attachments)
        val tags = note.tags.split(',').map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() }
        val doc = TemplateDoc.parse(template, note.title, note.body, photos, note.createdAt, tags, note.mood, templatePhotoAnchors(attachments))
        val bitmaps = photos.map { TemplateArt.photo(context, it) }
        val decor = TemplateArt.decorFor(template.id).associateWith { TemplateArt.art(context, it) }
        // 2.2.5: the writer's font and the 竖排信笺 side, as the reader draws them.
        val face = template.fontOverride(note.fontFamily)?.let { com.zilo1002.cangxia.ui.editor.features.androidTypefaceFor(context, it) }
        return TplInput(
            template = template, doc = doc, lang = templateLanguage(context.resources.configuration.locales[0]),
            photo = { i -> bitmaps.getOrNull(i) }, art = { decor[it] },
            drawBackground = note.backgroundKey == template.background, sample = false, month = month,
            fontOverride = face, verticalSide = com.zilo1002.cangxia.data.ParaStyle.parse(note.paraStyle).verticalSide,
        )
    }

    /** Height of the drawing in design dp (340 dp wide). */
    fun heightDp(input: TplInput): Float = TemplateRenderers.get(input.template.id)?.draw(TplPainter(null, 1f), input) ?: 600f

    /**
     * Draws the whole letter onto [canvas] at [widthPx] wide, top-left at the canvas origin: the letter's own paper
     * when it is not the template's, the template, then the stickers.
     */
    fun draw(context: Context, canvas: Canvas, input: TplInput, note: Note, widthPx: Float, heightDp: Float) {
        val renderer = TemplateRenderers.get(input.template.id) ?: return
        val s = widthPx / 340f
        if (!input.drawBackground) {
            // 2.2.5: the letter's own paper in full — colour, texture, pattern and rules — as the reader shows it.
            canvas.save(); canvas.clipRect(0f, 0f, widthPx, heightDp * s)
            com.zilo1002.cangxia.ui.paper.PaperArt.drawPage(canvas, note.backgroundKey, widthPx, heightDp * s, s, fill = true)
            canvas.restore()
        }
        val p = TplPainter(canvas, s).also { it.pageH = heightDp }
        renderer.draw(p, input)
        val placed = StickerLayer.parse(note.stickers)
        if (placed.isNotEmpty()) {
            // The reader lays the stickers over the template across the page (its width plus the 16 dp bleed each side).
            val bodyWidthDp = RichCanvasText.editorPageWidthDp(context) + 32f
            for ((sticker, box) in StickerCanvas.boxes(placed, widthPx, bodyWidthDp)) StickerCanvas.draw(context, canvas, sticker, box)
        }
    }

    /** The letter as one picture [widthPx] wide (share card). */
    fun bitmap(context: Context, input: TplInput, note: Note, widthPx: Int = 1080): Bitmap {
        val hDp = heightDp(input)
        val s = widthPx / 340f
        val bmp = Bitmap.createBitmap(widthPx, (hDp * s).toInt().coerceIn(1, 12000), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(android.graphics.Color.WHITE)
        draw(context, canvas, input, note, widthPx.toFloat(), hDp)
        return bmp
    }

    /** Everything needed to draw [note] with its template, or null for a plain letter. Reads the month for 月度回顾. */
    fun prepare(context: Context, note: Note, attachments: List<Attachment>): TplInput? {
        val template = templateOf(context, note) ?: return null
        val month = reviewMonth(template, note)?.let { m ->
            runCatching {
                kotlinx.coroutines.runBlocking {
                    com.zilo1002.cangxia.data.NoteRepository(com.zilo1002.cangxia.data.AppDatabase.get(context)).monthStats(m)
                }
            }.getOrNull()
        }
        return input(context, template, note, attachments, month)
    }

    /** The share card of a template letter (1080 px wide), or null for a plain letter. */
    fun cardBitmap(context: Context, note: Note, attachments: List<Attachment>): Bitmap? =
        prepare(context, note, attachments)?.let { bitmap(context, it, note, 1080) }

    /**
     * Writes a template letter as PDF: the drawing across the full page width, continued page after page.
     * Returns false (and writes nothing) for a plain letter.
     */
    fun writePdf(context: Context, destination: android.net.Uri, note: Note, attachments: List<Attachment>, pageWidth: Int, pageHeight: Int): Boolean {
        val input = prepare(context, note, attachments) ?: return false
        val hDp = heightDp(input)
        val s = pageWidth / 340f
        val totalPt = hDp * s
        val pages = kotlin.math.ceil(totalPt / pageHeight).toInt().coerceIn(1, 60)
        val pdf = android.graphics.pdf.PdfDocument()
        try {
            for (i in 0 until pages) {
                val page = pdf.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, i + 1).create())
                val c = page.canvas
                c.save()
                c.clipRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat())
                c.translate(0f, -i * pageHeight.toFloat())
                draw(context, c, input, note, pageWidth.toFloat(), hDp)
                c.restore()
                pdf.finishPage(page)
            }
            context.contentResolver.openOutputStream(destination)?.use { pdf.writeTo(it) }
        } finally {
            pdf.close()
        }
        return true
    }
}
