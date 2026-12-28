package com.zilo1002.cangxia.ui.preview

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.FileProvider
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.NoteTableData
import com.zilo1002.cangxia.data.TableBorderStyle
import com.zilo1002.cangxia.util.tr
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * 2.2.9 导出 Word: a letter as a small, valid .docx (a zip of WordprocessingML written by hand, no library).
 *
 * Title, then the body paragraph by paragraph (numbered paragraphs keep their numbers; template fields stay
 * 「label：value」 with the label in bold), pictures and drawings embedded in place, videos / voice as a note.
 * A paragraph never splits across pages (keepLines); a template's field block is kept with its next line (keepNext).
 * Pictures follow the PDF rule: a small one is at most 45 % of the page tall (two to a page), a large one gets a page
 * of its own. Word never cuts a picture at a page edge.
 */
object DocxExport {
    const val MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

    /** A4 with 2.54 cm margins, in EMU (1 twip = 635 EMU). */
    private const val CONTENT_W_EMU = 9026L * 635L
    private const val CONTENT_H_EMU = 13958L * 635L

    /** One piece of the document. */
    sealed class Block {
        data class Para(val text: String, val bold: Boolean = false, val title: Boolean = false, val label: String? = null, val keepNext: Boolean = false) : Block()
        /** [gif] (2.5.1.2): the bytes are the ORIGINAL animated GIF file, embedded as-is so Word
         *  plays it; pictures stay re-encoded png/jpeg stills. */
        data class Picture(val bytes: ByteArray, val png: Boolean, val widthPx: Int, val heightPx: Int, val gif: Boolean = false) : Block()
        object Divider : Block()
        /** 2.5.7.6: an editor table, exported as a real Word table (fill, borders, spans). */
        data class Table(val table: NoteTableData) : Block()
    }

    /** Picture size in EMU and whether it is large (its own page), for a picture [w] × [h] px. */
    fun pictureSize(w: Int, h: Int): Triple<Long, Long, Boolean> {
        if (w <= 0 || h <= 0) return Triple(CONTENT_W_EMU, CONTENT_W_EMU, false)
        val atFullWidth = CONTENT_W_EMU.toDouble() * h / w
        val large = atFullWidth > CONTENT_H_EMU * .5
        val maxH = if (large) CONTENT_H_EMU * .92 else CONTENT_H_EMU * .45
        val scale = minOf(CONTENT_W_EMU.toDouble() / w, maxH / h)
        return Triple((w * scale).toLong(), (h * scale).toLong(), large)
    }

    fun blocks(context: Context, note: Note, attachments: List<Attachment>): List<Block> {
        val out = ArrayList<Block>()
        if (note.title.isNotBlank()) out += Block.Para(note.title.trim(), title = true)
        val template = runCatching { com.zilo1002.cangxia.ui.templates.TemplateExport.templateOf(context, note) }.getOrNull()
        val lang = com.zilo1002.cangxia.data.templates.templateLanguage(context.resources.configuration.locales[0])
        val labels = template?.fields?.map { it.label(lang) }?.filter { it.isNotBlank() }.orEmpty()
        val byAnchor = attachments.mapNotNull { a -> InlineMediaAnchors.anchorIdFromExtra(a.extra)?.let { it to a } }.toMap()
        for (seg in InlineMediaAnchors.parse(note.body)) {
            when {
                seg.divider != null -> out += Block.Divider
                seg.anchorId != null -> {
                    val a = byAnchor[seg.anchorId] ?: continue
                    when (com.zilo1002.cangxia.data.MediaKinds.effectiveKind(a.kind, a.path)) {
                        // 2.5.1.2: a GIF is embedded as its original animated file (Word plays it);
                        // a file whose header is not a GIF falls back to the static first frame.
                        "photo", "drawing" -> picture(context, a.path)?.let { out += it }
                        "gif" -> (gifPicture(context, a.path) ?: picture(context, a.path))?.let { out += it }
                        "video" -> out += Block.Para(tr(R.string.docx_video))
                        "voice" -> out += Block.Para(tr(R.string.docx_voice))
                        "table" -> NoteTableData.decode(InlineMediaAnchors.semanticExtra(a.extra))?.let { table ->
                            out += Block.Table(table)
                        }
                    }
                }
                else -> {
                    val lines = seg.text.orEmpty().trim('\n').split('\n')
                    if (lines.size == 1 && lines[0].isEmpty()) continue
                    lines.forEachIndexed { i, raw ->
                        val line = raw.trimEnd()
                        val label = labels.firstOrNull { l -> line.startsWith(l + "\uFF1A") || line.startsWith("$l:") }
                        // A template's block of lines stays together on one page.
                        val keep = template != null && line.isNotEmpty() && lines.getOrNull(i + 1)?.isNotBlank() == true
                        out += Block.Para(line, label = label, keepNext = keep)
                    }
                }
            }
        }
        return out
    }

/** Logical screen size from a GIF header (the size Word lays the picture out at), or null when
     *  [bytes] is not a GIF87a/GIF89a file with a positive size. Pure, unit-tested. */
    fun gifSize(bytes: ByteArray): Pair<Int, Int>? {
        if (bytes.size < 13) return null
        val head = String(bytes, 0, 6, Charsets.US_ASCII)
        if (head != "GIF87a" && head != "GIF89a") return null
        fun le(off: Int) = (bytes[off].toInt() and 0xFF) or ((bytes[off + 1].toInt() and 0xFF) shl 8)
        val w = le(6); val h = le(8)
        return if (w > 0 && h > 0) w to h else null
    }

    /** The original GIF file as a [Block.Picture] (no decode, no re-encode), laid out at its header size. */
    private fun gifPicture(context: Context, name: String): Block.Picture? = runCatching {
        val file = MediaFiles.file(context, name)
        if (!file.isFile) return null
        val bytes = file.readBytes()
        val (w, h) = gifSize(bytes) ?: return null
        Block.Picture(bytes, png = false, widthPx = w, heightPx = h, gif = true)
    }.getOrNull()

    private fun picture(context: Context, name: String): Block.Picture? = runCatching {
        val file = MediaFiles.file(context, name)
        if (!file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val bmp = BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val png = bmp.hasAlpha()
        val bytes = ByteArrayOutputStream().use { o -> bmp.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 88, o); o.toByteArray() }
        Block.Picture(bytes, png, bmp.width, bmp.height).also { bmp.recycle() }
    }.getOrNull()

    /** Escapes text for XML and drops characters XML 1.0 does not allow. */
    fun xml(s: String): String {
        val sb = StringBuilder(s.length + 16)
        for (c in s) when {
            c == '&' -> sb.append("&amp;")
            c == '<' -> sb.append("&lt;")
            c == '>' -> sb.append("&gt;")
            c == '"' -> sb.append("&quot;")
            c == '\t' -> sb.append(' ')
            c.code < 0x20 || c == '\uFFFE' || c == '\uFFFF' -> Unit
            else -> sb.append(c)
        }
        return sb.toString()
    }

    private fun run(text: String, bold: Boolean, sizeHalfPt: Int): String {
        val rPr = buildString {
            append("<w:rPr><w:rFonts w:eastAsia=\"SimSun\"/>")
            if (bold) append("<w:b/>")
            append("<w:sz w:val=\"$sizeHalfPt\"/><w:szCs w:val=\"$sizeHalfPt\"/></w:rPr>")
        }
        return "<w:r>$rPr<w:t xml:space=\"preserve\">${xml(text)}</w:t></w:r>"
    }

    /** "#RRGGBB" / "#AARRGGBB" -> "RRGGBB" for w:shd / w:color, null when unusable. */
    private fun hex6(hex: String?): String? {
        val h = hex?.trim()?.removePrefix("#")?.uppercase() ?: return null
        val rgb = when (h.length) { 6 -> h; 8 -> h.substring(2); else -> return null }
        return rgb.takeIf { it.all { c -> c in '0'..'9' || c in 'A'..'F' } }
    }

    /**
     * A real Word table: grid + cell borders from the table border (style/width/colour),
     * fill shading, gridSpan for colSpan, vMerge for rowSpan-covered cells. An empty table
     * still renders as a bordered grid (borders fall back to a visible single line when the
     * table border is NONE, so an exported empty table never vanishes).
     */
    fun tableXml(table: NoteTableData): String {
        val cols = table.cols.coerceAtLeast(1)
        val rows = table.rows.coerceAtLeast(1)
        val borderVal = when (table.borderStyle) {
            TableBorderStyle.NONE -> "single"
            TableBorderStyle.SOLID -> "single"
            TableBorderStyle.DASHED -> "dashed"
            TableBorderStyle.DOTTED -> "dotted"
            TableBorderStyle.DOUBLE -> "double"
        }
        // w:sz is eighths of a point; 1dp ~ 0.75pt = 6 eighths.
        val borderSz = (table.borderWidthDp * 6f).toInt().coerceIn(2, 96)
        val borderColor = hex6(table.borderColorHex) ?: "999999"
        fun borderEdge(edge: String) =
            "<w:$edge w:val=\"$borderVal\" w:sz=\"$borderSz\" w:space=\"0\" w:color=\"$borderColor\"/>"
        val borders = listOf("top", "left", "bottom", "right", "insideH", "insideV").joinToString("") { borderEdge(it) }
        val colW = 9026 / cols
        return buildString {
            append("<w:tbl><w:tblPr><w:tblW w:w=\"0\" w:type=\"auto\"/><w:tblBorders>")
            append(borders)
            append("</w:tblBorders><w:tblLayout w:type=\"fixed\"/></w:tblPr><w:tblGrid>")
            repeat(cols) { append("<w:gridCol w:w=\"$colW\"/>") }
            append("</w:tblGrid>")
            for (r in 0 until rows) {
                append("<w:tr>")
                var c = 0
                while (c < cols) {
                    val anchor = table.anchorOf(r, c)
                    val cell = anchor?.let { table.cellAt(it.first, it.second) }
                    val isAnchorHere = anchor != null && anchor.first == r && anchor.second == c
                    val spanCols = if (isAnchorHere) (cell?.colSpan ?: 1).coerceIn(1, cols - c) else 1
                    append("<w:tc><w:tcPr><w:tcW w:w=\"${colW * spanCols}\" w:type=\"dxa\"/>")
                    if (spanCols > 1) append("<w:gridSpan w:val=\"$spanCols\"/>")
                    if (!isAnchorHere) {
                        // Covered by a rowSpan above: vertical merge continuation.
                        append("<w:vMerge/>")
                    } else if ((cell?.rowSpan ?: 1) > 1) {
                        append("<w:vMerge w:val=\"restart\"/>")
                    }
                    hex6(cell?.fillColorHex)?.let { fill ->
                        append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"$fill\"/>")
                    }
                    append("<w:tcBorders>").append(borders).append("</w:tcBorders></w:tcPr>")
                    if (isAnchorHere && cell != null && cell.text.isNotEmpty()) {
                        cell.text.split('\n').forEach { line ->
                            append("<w:p><w:pPr><w:keepLines/><w:spacing w:after=\"0\"/></w:pPr>")
                            if (line.isNotEmpty()) append(run(line, false, 24))
                            append("</w:p>")
                        }
                    } else {
                        append("<w:p><w:pPr><w:keepLines/><w:spacing w:after=\"0\"/></w:pPr></w:p>")
                    }
                    append("</w:tc>")
                    c += spanCols
                }
                append("</w:tr>")
            }
            append("</w:tbl>")
        }
    }

    /** Display width of [text] for plain-text table grids (wide CJK chars count double). */
    private fun textWidth(text: String): Int {
        var width = 0
        for (ch in text) width += if (ch.code > 0x2E7F) 2 else 1
        return width
    }

    private fun padTo(text: String, width: Int): String =
        text + " ".repeat((width - textWidth(text)).coerceAtLeast(0))

    /**
     * The table as plain-text grid lines (TXT / text-layer PDF): ASCII borders so every
     * viewer font shows them, column widths from the widest cell line, multi-line cells
     * kept, covered cells blank. An empty table still yields a visible grid.
     */
    internal fun tableTextLines(table: NoteTableData): List<String> {
        val cols = table.cols.coerceAtLeast(1)
        val rows = table.rows.coerceAtLeast(1)
        val cellLines: List<List<List<String>>> = (0 until rows).map { r ->
            (0 until cols).map { c ->
                val anchor = table.anchorOf(r, c)
                val cell = if (anchor != null && anchor.first == r && anchor.second == c) table.cellAt(r, c) else null
                (cell?.text ?: "").split('\n')
            }
        }
        val widths = (0 until cols).map { c ->
            cellLines.maxOf { row -> row[c].maxOf { textWidth(it) } }.coerceIn(3, 40)
        }
        fun borderLine() = "+" + widths.joinToString("+") { "-".repeat(it + 2) } + "+"
        val out = mutableListOf<String>()
        out += borderLine()
        for (r in 0 until rows) {
            val height = cellLines[r].maxOf { it.size }.coerceAtLeast(1)
            for (i in 0 until height) {
                out += "|" + (0 until cols).joinToString("|") { c ->
                    " " + padTo(cellLines[r][c].getOrElse(i) { "" }.take(60), widths[c]) + " "
                } + "|"
            }
            out += borderLine()
        }
        return out
    }

    /** document.xml for [blocks]; pictures are r:id "rIdImg<n>" in order. */
    fun documentXml(blocks: List<Block>): String {
        val body = StringBuilder()
        var img = 0
        var breakNext = false
        var first = true
        for (b in blocks) {
            val pageBreak = breakNext && !first
            breakNext = false
            when (b) {
                is Block.Para -> {
                    body.append("<w:p><w:pPr>")
                    if (pageBreak) body.append("<w:pageBreakBefore/>")
                    if (b.keepNext) body.append("<w:keepNext/>")
                    body.append("<w:keepLines/>")
                    if (b.title) body.append("<w:spacing w:after=\"240\"/><w:jc w:val=\"center\"/>") else body.append("<w:spacing w:after=\"80\"/>")
                    body.append("</w:pPr>")
                    when {
                        b.title -> body.append(run(b.text, true, 32))
                        b.label != null -> {
                            val head = b.text.substring(0, minOf(b.text.length, b.label.length + 1))
                            body.append(run(head, true, 24)).append(run(b.text.substring(head.length), false, 24))
                        }
                        b.text.isNotEmpty() -> body.append(run(b.text, b.bold, 24))
                    }
                    body.append("</w:p>")
                }
                is Block.Table -> {
                    if (pageBreak) body.append("<w:p><w:pPr><w:pageBreakBefore/></w:pPr></w:p>")
                    body.append(tableXml(b.table))
                    // Word wants a paragraph after a table.
                    body.append("<w:p><w:pPr><w:spacing w:after=\"80\"/></w:pPr></w:p>")
                }
                is Block.Divider -> body.append("<w:p><w:pPr>${if (pageBreak) "<w:pageBreakBefore/>" else ""}<w:pBdr><w:bottom w:val=\"single\" w:sz=\"6\" w:space=\"1\" w:color=\"999999\"/></w:pBdr></w:pPr></w:p>")
                is Block.Picture -> {
                    img++
                    val (cx, cy, large) = pictureSize(b.widthPx, b.heightPx)
                    val before = pageBreak || (large && !first)
                    body.append("<w:p><w:pPr>${if (before) "<w:pageBreakBefore/>" else ""}<w:keepLines/><w:jc w:val=\"center\"/></w:pPr><w:r>")
                    body.append(drawing(img, cx, cy))
                    body.append("</w:r></w:p>")
                    if (large) breakNext = true
                }
            }
            first = false
        }
        body.append("<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1440\" w:right=\"1440\" w:bottom=\"1440\" w:left=\"1440\" w:header=\"708\" w:footer=\"708\" w:gutter=\"0\"/></w:sectPr>")
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\" " +
            "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" " +
            "xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\" " +
            "xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" " +
            "xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">" +
            "<w:body>$body</w:body></w:document>"
    }

    private fun drawing(n: Int, cx: Long, cy: Long): String =
        "<w:drawing><wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\"><wp:extent cx=\"$cx\" cy=\"$cy\"/>" +
            "<wp:docPr id=\"$n\" name=\"Picture $n\"/><wp:cNvGraphicFramePr><a:graphicFrameLocks noChangeAspect=\"1\"/></wp:cNvGraphicFramePr>" +
            "<a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\"><pic:pic>" +
            "<pic:nvPicPr><pic:cNvPr id=\"$n\" name=\"image$n\"/><pic:cNvPicPr/></pic:nvPicPr>" +
            "<pic:blipFill><a:blip r:embed=\"rIdImg$n\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>" +
            "<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"$cx\" cy=\"$cy\"/></a:xfrm><a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr>" +
            "</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing>"

    /** Writes the whole .docx package for [blocks] to [out]. */
    fun write(blocks: List<Block>, out: OutputStream) {
        val pictures = blocks.filterIsInstance<Block.Picture>()
        ZipOutputStream(out).use { zip ->
            fun put(name: String, data: ByteArray) { zip.putNextEntry(ZipEntry(name)); zip.write(data); zip.closeEntry() }
            fun put(name: String, text: String) = put(name, text.toByteArray(Charsets.UTF_8))
            put("[Content_Types].xml", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
                "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                "<Default Extension=\"png\" ContentType=\"image/png\"/>" +
                "<Default Extension=\"jpeg\" ContentType=\"image/jpeg\"/>" +
                "<Default Extension=\"gif\" ContentType=\"image/gif\"/>" +
                "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/>" +
                "</Types>")
            put("_rels/.rels", "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
                "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/>" +
                "</Relationships>")
            put("word/document.xml", documentXml(blocks))
            val rels = StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">")
            pictures.forEachIndexed { i, p ->
                val name = "image${i + 1}.${when { p.gif -> "gif"; p.png -> "png"; else -> "jpeg" }}"
                rels.append("<Relationship Id=\"rIdImg${i + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"media/$name\"/>")
                put("word/media/$name", p.bytes)
            }
            rels.append("</Relationships>")
            put("word/_rels/document.xml.rels", rels.toString())
        }
    }

    /** The letter as a .docx in the share cache (cache/shared/…), named after its title. */
    fun writeToCache(context: Context, note: Note, attachments: List<Attachment>): File {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val stem = note.title.ifBlank { tr(R.string.pdf_default_stem) }.replace(Regex("[\\\\/:*?\"<>|\\n]"), "_").take(36)
        val file = File(dir, "$stem.docx")
        file.outputStream().use { write(blocks(context, note, attachments), it) }
        return file
    }

    fun share(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = android.content.ClipData.newUri(context.contentResolver, file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, tr(R.string.share_docx)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
