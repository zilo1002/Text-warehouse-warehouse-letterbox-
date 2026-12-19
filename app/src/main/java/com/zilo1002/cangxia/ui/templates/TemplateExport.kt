package com.zilo1002.cangxia.ui.templates

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.graphics.asAndroidBitmap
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
import kotlinx.coroutines.CancellationException
import kotlin.math.sqrt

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

    fun input(context: Context, template: LetterTemplate, note: Note, attachments: List<Attachment>, month: MonthStats?, maxPhotoPx: Int = 1400): TplInput {
        TplFonts.init(context)
        val photos = templatePhotoPaths(note.body, attachments, includeVideo = template.id == com.zilo1002.cangxia.data.templates.COLLECTION_TEMPLATE)
        val tags = note.tags.split(',').map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() }
        val doc = TemplateDoc.parse(template, note.title, note.body, photos, note.createdAt, tags, note.mood, templatePhotoAnchors(attachments))
        val bitmaps = photos.map { TemplateArt.photo(context, it, maxPhotoPx) }
        val para = com.zilo1002.cangxia.data.ParaStyle.parse(note.paraStyle)
        val decor = TemplateArt.decorFor(template.id).associateWith { TemplateArt.art(context, it) }
        // 2.2.5: the writer's font and the 竖排信笺 side, as the reader draws them.
        val face = template.fontOverride(note.fontFamily)?.let { com.zilo1002.cangxia.ui.editor.features.androidTypefaceFor(context, it) }
        return TplInput(
            template = template, doc = doc, lang = templateLanguage(context.resources.configuration.locales[0]),
            photo = { i -> bitmaps.getOrNull(i) }, art = { decor[it] },
            drawBackground = note.backgroundKey == template.background, sample = false, month = month,
            fontOverride = face, verticalSide = para.verticalSide,
            lightInk = note.backgroundKey != template.background && darkBackground(context, note),
            inkColor = templateColor(para.tplInk), accentColor = templateColor(para.tplAccent), lineColor = templateColor(para.tplLine),
            framePhotos = doc.frames.map { TemplateArt.photo(context, it, maxPhotoPx) },
        )
    }

    /** 2.2.9: the letter's uploaded background picture (decoded at most 1600 px), or null. */
    fun photoBackground(context: Context, note: Note): com.zilo1002.cangxia.ui.photo.PhotoBackdrop? =
        if (!com.zilo1002.cangxia.ui.photo.hasPhotoBackground(note.backgroundKey, note.envelopeBackgroundPath)) null
        else com.zilo1002.cangxia.ui.photo.PhotoBackdropCache.load(context, note.envelopeBackgroundPath, 1600)

    /** 2.2.9: whether the letter's own background (colour, paper or picture under its scrim) needs light text. */
    fun darkBackground(context: Context, note: Note): Boolean {
        photoBackground(context, note)?.let { photo ->
            val percent = com.zilo1002.cangxia.ui.photo.PhotoScrim.read(context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE))
            return com.zilo1002.cangxia.ui.photo.photoPalette(photo.luminance, percent).lightText
        }
        return com.zilo1002.cangxia.ui.preview.ExportPaper.isDark(note.backgroundKey)
    }

    /** Height of the drawing in design dp (340 dp wide). */
    fun heightDp(input: TplInput): Float = TemplateRenderers.get(input.template.id)?.draw(TplPainter(null, 1f), input) ?: 600f

    /**
     * Draws the whole letter onto [canvas] at [widthPx] wide, top-left at the canvas origin: the letter's own paper
     * when it is not the template's, the template, then the stickers. 2.2.6: with [chrome] only the background and
     * the frame (shapes taller than [keepMax] dp) are drawn — the edges and gaps of PDF pages.
     */
    fun draw(
        context: Context, canvas: Canvas, input: TplInput, note: Note, widthPx: Float, heightDp: Float,
        chrome: Boolean = false, keepMax: Float = 360f,
        /** 2.3.1 (PDF): the letter's own paper drawn once as a picture, reused for every strip of every page. */
        paper: com.zilo1002.cangxia.ui.paper.PaperRaster? = null,
        /** 2.4.4 (PDF): dp 范围本条要画的内容（收集册据此跳过条带外的卡片）；默认整篇。 */
        visibleTop: Float = Float.NEGATIVE_INFINITY,
        visibleBottom: Float = Float.POSITIVE_INFINITY,
        /** 2.4.4 (PDF): 画的过程中定期调用，作业被停时在这里中断，不必等画完整页。 */
        checkpoint: (() -> Unit)? = null,
    ) {
        val renderer = TemplateRenderers.get(input.template.id) ?: return
        val s = widthPx / 340f
        if (!input.drawBackground) {
            // 2.2.5: the letter's own paper in full — colour, texture, pattern and rules — as the reader shows it.
            canvas.save(); canvas.clipRect(0f, 0f, widthPx, heightDp * s)
            val photo = photoBackground(context, note)
            if (photo != null) {
                // 2.2.9: the letter's own background picture, cropped round its focus, under the reader's scrim.
                val bmp = photo.bitmap.asAndroidBitmap()
                val (off, size) = com.zilo1002.cangxia.ui.photo.cropSourceRect(bmp.width, bmp.height, widthPx, heightDp * s, note.envelopeCropX, note.envelopeCropY)
                canvas.drawBitmap(bmp, android.graphics.Rect(off.x, off.y, off.x + size.width, off.y + size.height), android.graphics.RectF(0f, 0f, widthPx, heightDp * s),
                    android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
                val palette = com.zilo1002.cangxia.ui.photo.photoPalette(photo.luminance, com.zilo1002.cangxia.ui.photo.PhotoScrim.read(context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)))
                canvas.drawColor(palette.scrim.toArgb())
            } else if (paper != null) {
                paper.draw(canvas)
            } else {
                com.zilo1002.cangxia.ui.paper.PaperArt.drawPage(canvas, note.backgroundKey, widthPx, heightDp * s, s, fill = true,
                    style = com.zilo1002.cangxia.ui.preview.ExportPaper.ruleStyle(note))
            }
            canvas.restore()
        }
        val p = TplPainter(canvas, s).also {
            it.pageH = heightDp; it.chromeOnly = chrome; it.keepMax = keepMax; it.lightInk = input.lightInk
            it.visibleTop = visibleTop; it.visibleBottom = visibleBottom; it.tick = checkpoint
        }
        renderer.draw(p, input)
        if (chrome) return
        val placed = StickerLayer.parse(note.stickers)
        if (placed.isNotEmpty()) {
            // The reader lays the stickers over the template across the page (its width plus the 16 dp bleed each side).
            val bodyWidthDp = RichCanvasText.editorPageWidthDp(context) + 32f
            for ((sticker, box) in StickerCanvas.boxes(placed, widthPx, bodyWidthDp)) StickerCanvas.draw(context, canvas, sticker, box)
        }
    }

    /** The letter as one picture [widthPx] wide (share card). */
    fun bitmap(context: Context, input: TplInput, note: Note, widthPx: Int = 1080): Bitmap {
        val hDp = shareHeightDp(context, input, note)
        // 2.3.0: the whole drawing, always. A drawing taller than 12000 px used to be cut at that height; now it is
        // drawn narrower instead (everything scales with the width), so the picture holds every line.
        val (w, h) = com.zilo1002.cangxia.ui.preview.shareImageSize(widthPx.toFloat(), hDp * widthPx / 340f)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(android.graphics.Color.WHITE)
        draw(context, canvas, input, note, w.toFloat(), hDp)
        return bmp
    }

    /** 2.3.0: the share picture's height in dp: the drawing, or lower when a sticker sits below its end. */
    fun shareHeightDp(context: Context, input: TplInput, note: Note): Float {
        var hDp = heightDp(input)
        val placed = StickerLayer.parse(note.stickers)
        if (placed.isNotEmpty()) {
            val bodyWidthDp = RichCanvasText.editorPageWidthDp(context) + 32f
            StickerCanvas.boxes(placed, 340f, bodyWidthDp).maxOfOrNull { (_, box) -> box.centerY() + kotlin.math.hypot(box.width(), box.height()) / 2f }
                ?.let { hDp = maxOf(hDp, it + 8f) }
        }
        return hDp
    }

    /** Everything needed to draw [note] with its template, or null for a plain letter. Reads the month for 月度回顾. */
    fun prepare(context: Context, note: Note, attachments: List<Attachment>, maxPhotoPx: Int = 1400): TplInput? {
        val template = templateOf(context, note) ?: return null
        val month = reviewMonth(template, note)?.let { m ->
            runCatching {
                kotlinx.coroutines.runBlocking {
                    com.zilo1002.cangxia.data.NoteRepository(com.zilo1002.cangxia.data.AppDatabase.get(context)).monthStats(m)
                }
            }.getOrNull()
        }
        return input(context, template, note, attachments, month, maxPhotoPx)
    }

    /** The share card of a template letter (1080 px wide), or null for a plain letter. */
    fun cardBitmap(context: Context, note: Note, attachments: List<Attachment>): Bitmap? =
        prepare(context, note, attachments)?.let { bitmap(context, it, note, 1080) }

    /** 2.2.6: the pages of [input] on [paper] (see TemplatePagination), and the drawing's height in dp. */
    fun plan(context: Context, input: TplInput, note: Note, paper: com.zilo1002.cangxia.ui.preview.PdfPaper): Pair<TemplatePagination.Plan, Float> {
        val renderer = TemplateRenderers.get(input.template.id) ?: return TemplatePagination.Plan(TemplatePagination.Kind.SINGLE, emptyList(), 0f) to 0f
        val hDp = heightDp(input)
        if (paper == com.zilo1002.cangxia.ui.preview.PdfPaper.ORIGINAL) {
            return TemplatePagination.plan(hDp, hDp, 0f, TemplatePagination.BreakMap(emptyList(), emptyList()), original = true) to hDp
        }
        val pageH = TemplatePagination.pageHeightDp(paper.widthPt, paper.heightPt)
        val keepMax = TemplatePagination.keepMaxFor(pageH)
        // Measure again with the real page height known, noting where every line, picture and box sits.
        val record = TplLayoutRecord()
        renderer.draw(TplPainter(null, 1f).also { it.pageH = hDp; it.record = record; it.keepMax = keepMax }, input)
        // Stickers lie over the drawing: a page never cuts one either.
        val placed = StickerLayer.parse(note.stickers)
        if (placed.isNotEmpty()) {
            val bodyWidthDp = RichCanvasText.editorPageWidthDp(context) + 32f
            for ((_, box) in StickerCanvas.boxes(placed, 340f, bodyWidthDp)) record.keep(box.top, box.bottom)
        }
        val map = TemplatePagination.breakMap(record.keeps, record.lines)
        return TemplatePagination.plan(hDp, record.contentBottom, pageH, map, pictures = record.pictures) to hDp
    }

    /** 2.2.6: one planned page drawn onto [canvas] ([widthPx] wide): each strip of the drawing where the plan puts it. */
    fun drawPage(
        context: Context, canvas: Canvas, input: TplInput, note: Note, page: TemplatePagination.Page, widthPx: Float, totalDp: Float, keepMax: Float,
        paper: com.zilo1002.cangxia.ui.paper.PaperRaster? = null,
        /** 2.4.4: 画到一半的停止检查，透传给每条的绘制。 */
        checkpoint: (() -> Unit)? = null,
    ) {
        val s = widthPx / 340f
        page.segments.forEachIndexed { i, seg ->
            if (seg.height <= 0f) return@forEachIndexed
            canvas.save()
            // A hair of overlap with the next strip, so no seam shows between them.
            val extra = if (i < page.segments.lastIndex) 1f else 0f
            canvas.clipRect(0f, seg.dstTop * s, widthPx, (seg.dstTop + seg.height) * s + extra)
            canvas.translate(0f, (seg.dstTop - seg.srcTop) * s)
            draw(context, canvas, input, note, widthPx, totalDp, chrome = seg.chrome, keepMax = keepMax, paper = paper,
                visibleTop = seg.srcTop, visibleBottom = seg.srcTop + seg.height, checkpoint = checkpoint)
            canvas.restore()
        }
    }

    /**
     * Writes a template letter as PDF, paginated by its content (2.2.6, see TemplatePagination): one standard page,
     * one long page, or standard pages broken between paragraphs / sentences / columns, each with the template's
     * frame. 原版输出 writes the whole drawing on one page as wide as the reader. Returns false (and writes nothing)
     * for a plain letter.
     */
    fun writePdf(
        context: Context, destination: android.net.Uri, note: Note, attachments: List<Attachment>, paper: com.zilo1002.cangxia.ui.preview.PdfPaper,
        /** 2.3.1: called before each page; throws to stop a cancelled job. */
        checkpoint: () -> Unit = {},
        /** The options sheet's live page: write the first planned page only. */
        firstPageOnly: Boolean = false,
    ): Boolean {
        checkpoint()
        // 2.4.1: 收集册在真机上依旧导出失败。prepare()/plan() 原本在所有兜底层之外：图片很多的收集册光解码
        // 就可能爆内存，整份导出直接丢失。现在解码尺寸按图片数控制总量，prepare 失败自动用更小的重试，
        // plan 失败则退回整篇普通页切条，保证至少能生成 PDF。
        val stop = { e: Throwable -> e is CancellationException || e is InterruptedException || e.message == "newer PDF wanted" }
        fun decodePxFor(budgetBytes: Double): Int {
            val n = templatePhotoPaths(note.body, attachments, includeVideo = note.templateId == com.zilo1002.cangxia.data.templates.COLLECTION_TEMPLATE).size
            if (n <= 0) return 1400
            return sqrt(budgetBytes / (4.0 * n)).toInt().coerceIn(240, 1400)
        }
        val input = try {
            prepare(context, note, attachments, decodePxFor(72_000_000.0))
        } catch (e: Throwable) {
            if (stop(e)) throw e
            prepare(context, note, attachments, decodePxFor(24_000_000.0))
        } ?: return false
        checkpoint()
        val (plan, hDp) = runCatching { plan(context, input, note, paper) }.getOrElse { e ->
            if (stop(e)) throw e
            val h = runCatching { heightDp(input) }.getOrNull()?.takeIf { it > 0f } ?: 600f
            val pageH = if (paper == com.zilo1002.cangxia.ui.preview.PdfPaper.ORIGINAL) h
                else TemplatePagination.pageHeightDp(paper.widthPt, paper.heightPt)
            TemplatePagination.plan(h, h, pageH, TemplatePagination.BreakMap(emptyList(), emptyList())) to h
        }
        val widthPt = if (paper == com.zilo1002.cangxia.ui.preview.PdfPaper.ORIGINAL) (RichCanvasText.editorPageWidthDp(context) + 32f).toInt() else paper.widthPt
        val s = widthPt / 340f
        val keepMax = if (paper == com.zilo1002.cangxia.ui.preview.PdfPaper.ORIGINAL) 360f
            else TemplatePagination.keepMaxFor(TemplatePagination.pageHeightDp(paper.widthPt, paper.heightPt))
        // A PDF must have a page: never write a zero-page document (it reads back with no pages, and the preview /
        // thumbnail then report that no PDF could be created).
        val pages = plan.pages.ifEmpty {
            val h = hDp.takeIf { it > 0f } ?: 600f
            listOf(TemplatePagination.Page(h, listOf(TemplatePagination.Segment(0f, h, 0f)), long = true))
        }
        // 2.4.4: 收集册大册子在真机仍失败。计时探针确认：分页后每页都把整册重画一遍（换行按字测量、阴影和图片都重做），
        // 80 页长文光绘制就要 60 多秒、撞导出超时还占着队列。修法是按条带范围跳过画不到的卡片、缓存换行结果、
        // 绘制中途定期停检，并把首档解码总量从 128MB 降到 72MB。
        // Raster first: the reader and share card prove this drawing on a bitmap, while drawing it straight onto
        // a PDF page can silently drop layer/shadow work without throwing (preview looked invalid, no fallback).
        // 2.4.0 收集册导出失败: a full-size page bitmap can fail on device (very tall page / picture work), so retry
        // the raster pass at half scale before giving up on pictures entirely; vector pages are the last resort.
        // 2.4.1: the half-scale retry also re-decodes the pictures smaller, in case the first decode was the failure.
        // 2.4.4: 每档写完都在这儿用 PdfRenderer 读回来校验——真机上出现过写完不报错、读的时候才报
        // "Unable to load the document!" 的坏文件，旧逻辑直接 return true 让预览当场失败。读不回来的换下一档，
        // 矢量档也读不回来才把错抛给上层（作业被停的错除外，仍立刻停）。
        fun tier(block: () -> Unit): Throwable? = try {
            block()
            verifyPdfFile(destination)
            null
        } catch (e: Throwable) {
            if (stop(e)) throw e
            e
        }
        var failure = tier {
            writeDocument(context, destination, input, note, pages, widthPt, s, hDp, keepMax, checkpoint, firstPageOnly, rasterize = true, scaleFactor = 1f)
        }
        if (failure != null) {
            failure = tier {
                val light = runCatching { prepare(context, note, attachments, decodePxFor(24_000_000.0)) }.getOrNull() ?: input
                checkpoint()
                writeDocument(context, destination, light, note, pages, widthPt, s, hDp, keepMax, checkpoint, firstPageOnly, rasterize = true, scaleFactor = 0.5f)
            }
        }
        if (failure != null) {
            tier {
                writeDocument(context, destination, input, note, pages, widthPt, s, hDp, keepMax, checkpoint, firstPageOnly, rasterize = false)
            }?.let { throw it }
        }
        return true
    }

    /**
     * Raster scale for a template page: 2 px per PDF point, capped so one page bitmap stays within about
     * 16 million pixels (a very long page scales down instead of allocating an unbounded bitmap). Invalid
     * sizes get the plain 2x.
     */
    fun templateRasterScale(widthPt: Int, heightPt: Int): Float {
        if (widthPt <= 0 || heightPt <= 0) return 2f
        val cap = sqrt(16_000_000.0 / (widthPt.toDouble() * heightPt.toDouble())).toFloat()
        return cap.coerceAtMost(2f).coerceAtLeast(0.1f)
    }

    /**
     * 2.4.4: 写完后就地读回来一次（只对本 App 缓存的 file:// 文件做）。PdfRenderer 打不开的坏文件在这里就当失败、
     * 换下一档兜底，而不是等预览时才报 "Unable to load the document!"。在 PdfJobs 锁内读，和应用里的其他读页串行。
     */
    private fun verifyPdfFile(destination: android.net.Uri) {
        if (destination.scheme != "file") return
        val file = java.io.File(destination.path ?: return)
        com.zilo1002.cangxia.ui.preview.PdfJobs.run {
            check(file.isFile && file.length() > 0L) { "PDF file empty" }
            android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                android.graphics.pdf.PdfRenderer(fd).use { renderer ->
                    check(renderer.pageCount > 0) { "PDF has no pages" }
                }
            }
        }
    }

    /** Writes [pages] to [destination]: drawn straight onto the PDF pages, or ([rasterize]) page by page as pictures. */
    private fun writeDocument(
        context: Context, destination: android.net.Uri, input: TplInput, note: Note, pages: List<TemplatePagination.Page>,
        widthPt: Int, s: Float, hDp: Float, keepMax: Float, checkpoint: () -> Unit, firstPageOnly: Boolean, rasterize: Boolean,
        scaleFactor: Float = 1f,
    ) {
        val pdf = android.graphics.pdf.PdfDocument()
        // 2.3.1: the letter's own paper (when not the template's, and not a photo) as one picture for the whole drawing.
        // In raster mode each page bitmap draws the paper directly, so no shared raster is needed.
        val raster = if (rasterize || input.drawBackground || photoBackground(context, note) != null) null
            else com.zilo1002.cangxia.ui.paper.PaperRaster(note.backgroundKey, widthPt.toFloat(), hDp * s, s,
                style = com.zilo1002.cangxia.ui.preview.ExportPaper.ruleStyle(note))
        // 2.4.1: never write a zero-page document, whatever the plan handed us.
        val safePages = pages.ifEmpty {
            val h = hDp.takeIf { it > 0f } ?: 600f
            listOf(TemplatePagination.Page(h, listOf(TemplatePagination.Segment(0f, h, 0f)), long = true))
        }
        // 2.4.4: 页面位图留到整个 PDF 写完后统一回收（见循环内说明）。
        val retained = ArrayList<Bitmap>()
        var retainedBytes = 0L
        try {
            for ((i, pg) in safePages.withIndex()) {
                checkpoint()
                val hPt = Math.round(pg.heightDp * s).coerceIn(1, 14400)
                val page = pdf.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(widthPt, hPt, i + 1).create())
                if (rasterize) {
                    val scale = templateRasterScale(widthPt, hPt) * scaleFactor
                    val bmpW = (widthPt * scale).toInt().coerceAtLeast(1)
                    val bmpH = (hPt * scale).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                    try {
                        val bmpCanvas = Canvas(bmp)
                        bmpCanvas.scale(scale, scale)
                        drawPage(context, bmpCanvas, input, note, pg, widthPt.toFloat(), hDp, keepMax, null, checkpoint)
                        page.canvas.drawBitmap(bmp, null, RectF(0f, 0f, widthPt.toFloat(), hPt.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
                    } catch (e: Throwable) {
                        bmp.recycle()
                        throw e
                    }
                    // 2.4.4: 页面位图留到 pdf.writeTo 写完后统一回收。真机出现过写出的 PDF 读不回来
                    // ("Unable to load the document!")，而 PdfDocument 是在写文件时才编码页面图片的，
                    // finishPage 后就回收可能让编码读到已释放的像素。留存超约 96MB 时回收最旧的防爆内存，
                    // 真被回收影响到的页会由写完后的读回校验发现并换档兜底。
                    retained += bmp
                    retainedBytes += bmp.byteCount.toLong()
                    while (retainedBytes > 96L * 1024 * 1024 && retained.size > 1) {
                        val old = retained.removeAt(0)
                        retainedBytes -= old.byteCount.toLong()
                        old.recycle()
                    }
                } else {
                    drawPage(context, page.canvas, input, note, pg, widthPt.toFloat(), hDp, keepMax, raster, checkpoint)
                }
                pdf.finishPage(page)
                if (firstPageOnly) break
            }
            checkpoint()
            context.contentResolver.openOutputStream(destination)?.use { pdf.writeTo(it) }
                ?: error("cannot write the PDF")
        } finally {
            pdf.close()
            raster?.release()
            retained.forEach { it.recycle() }
        }
    }
}
