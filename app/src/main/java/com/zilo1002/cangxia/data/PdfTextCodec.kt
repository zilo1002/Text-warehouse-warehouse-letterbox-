package com.zilo1002.cangxia.data

import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.InflaterInputStream

/**
 * 2.5.1.7 文字层 PDF（批量导出与恢复往返用，纯 JVM、单测覆盖）。
 *
 * 自家导出的单篇视觉 PDF 仍走原 PdfPipeline；这里的批量 PDF 是文字层 PDF：
 * 正文以 UTF-16BE 十六进制 Tj 写入（中文可抽取）， invisible 的 CXDATA 行携带
 * 时间/标签/邮仓路径供恢复，JPEG 图片原样嵌入。解析器对外部 PDF 尽力抽文字：
 * Flate 内容流里的字面串与十六进制串都试，抽不到就只剩标题/图片。
 */
object PdfTextCodec {
    data class JpegImage(val bytes: ByteArray, val width: Int, val height: Int)
    data class ChapterIn(
        val title: String,
        /** 正文段落（每段一段文字，段间空行）。 */
        val paragraphs: List<String>,
        val createdAt: Long = 0L,
        val tags: String = "",
        val warehousePath: String = "",
    )

    private const val PAGE_W = 595f
    private const val PAGE_H = 842f
    private const val MARGIN = 48f
    private const val FONT = 11f
    private const val LEADING = 16f
    private const val META_PREFIX = "CXDATA\t"
    private const val IMAGE_DO_MARKER = "\u0001IMGDO"

    fun buildPdf(chapters: List<ChapterIn>, imagesPerChapter: List<List<JpegImage>> = emptyList()): ByteArray {
        require(chapters.isNotEmpty()) { "no chapters" }
        val usedChars = sortedSetOf<Char>()
        chapters.forEach { ch ->
            (ch.title + ch.paragraphs.joinToString("")).forEach(usedChars::add)
            META_PREFIX.forEach(usedChars::add)
        }
        // Pages: list of (content stream text, image objects used on that page)
        data class Page(val content: StringBuilder, val images: MutableList<JpegImage>)
        val pages = mutableListOf<Page>()
        fun newPage(): Page { val p = Page(StringBuilder(), mutableListOf()); pages += p; return p }
        var page = newPage()
        var y = PAGE_H - MARGIN
        fun ensure(lines: Int) {
            if (y - lines * LEADING < MARGIN) { page = newPage(); y = PAGE_H - MARGIN }
        }
        fun textLine(raw: String, size: Float = FONT, visible: Boolean = true, gapBefore: Float = 0f) {
            y -= gapBefore
            ensure(1)
            val color = if (visible) "0 0 0 rg" else "1 1 1 rg"
            page.content.append("BT $color /F1 $size Tf ${MARGIN.toInt()} ${y.toInt()} Td <${hex16(raw)}> Tj ET\n")
            y -= if (size >= FONT) LEADING else size + 2f
        }
        chapters.forEachIndexed { ci, ch ->
            if (ci > 0) { ensure(3); y -= LEADING * 2 }
            val meta = META_PREFIX + listOf(ch.createdAt.toString(), ch.tags, ch.warehousePath).joinToString("\t")
            textLine(meta, size = 1f, visible = false)
            if (ch.title.isNotBlank()) {
                wrap(ch.title.trim(), title = true).forEach { textLine(it, size = 13f); y -= 4f }
                y -= 6f
            }
            ch.paragraphs.forEachIndexed { pi, para ->
                if (para.isBlank()) return@forEachIndexed
                // A paragraph may carry pre-laid-out lines (table grids): keep its line
                // breaks, wrapping each line on its own, no paragraph gap inside.
                para.trim('\n').split('\n').flatMap { wrap(it) }
                    .forEachIndexed { li, line -> textLine(line, gapBefore = if (pi > 0 && li == 0) LEADING else 0f) }
            }
            val imgs = imagesPerChapter.getOrNull(ci).orEmpty()
            for (img in imgs) {
                if (img.width <= 0 || img.height <= 0) continue
                val w = PAGE_W - MARGIN * 2
                val h = (w * img.height / img.width).coerceAtMost(640f)
                if (y - h < MARGIN) { page = newPage(); y = PAGE_H - MARGIN }
                val yy = y - h
                val idx = page.images.size
                page.images += img
                page.content.append("q ${w.toInt()} 0 0 ${h.toInt()} ${MARGIN.toInt()} ${yy.toInt()} cm /Im$idx Do Q\n")
                y = yy - 8f
            }
        }
        // Assemble objects: 1 catalog, 2 pages, 3 font, 4 cidfont, 5 tounicode, 6 info, then per-page pairs.
        val objects = mutableListOf<ByteArray>()
        fun obj(body: String): Int { objects += body.toByteArray(Charsets.ISO_8859_1); return objects.size }
        obj("") // 1 catalog placeholder
        obj("") // 2 pages placeholder
        obj("<< /Type /Font /Subtype /Type0 /BaseFont /CangxiaUnicode /Encoding /Identity-H /DescendantFonts [4 0 R] /ToUnicode 5 0 R >>")
        obj("<< /Type /Font /Subtype /CIDFontType2 /BaseFont /CangxiaUnicode /CIDSystemInfo << /Registry (Adobe) /Ordering (Identity) /Supplement 0 >> /CIDToGIDMap /Identity /DW 1000 >>")
        val cmap = buildString {
            append("/CIDInit /ProcSet findresource begin\n12 dict begin\nbegincmap\n/CIDSystemInfo << /Registry (Adobe) /Ordering (UCS) /Supplement 0 >> def\n/CMapName /Adobe-Identity-UCS def\n/CMapType 2 def\n")
            append("1 begincodespacerange\n<0000> <FFFF>\nendcodespacerange\n")
            val list = usedChars.toList()
            list.chunked(100).forEach { chunk ->
                append("${chunk.size} beginbfchar\n")
                chunk.forEach { c -> append("<%04X> <%04X>\n".format(c.code, c.code)) }
                append("endbfchar\n")
            }
            append("endcmap\nCMapName currentdict /CMap defineresource pop\nend\nend")
        }
        val cmapBytes = cmap.toByteArray(Charsets.ISO_8859_1)
        objects += ("<< /Length ${cmapBytes.size} >>\nstream\n".toByteArray(Charsets.ISO_8859_1) + cmapBytes + "\nendstream".toByteArray(Charsets.ISO_8859_1))
        val first = chapters.first()
        val infoTitle = hex16(first.title.ifBlank { "\u4ED3\u5315" })
        val created = if (first.createdAt > 0) pdfDate(first.createdAt) else "D:20260101000000"
        obj("<< /Title <$infoTitle> /Creator (Cangxia) /Producer (Cangxia) /CreationDate ($created) >>")
        val pageObjNums = mutableListOf<Int>()
        val startObj = objects.size + 1
        pages.forEachIndexed { pi, pg ->
            val contentNum = startObj + pi * 2
            val pageNum = contentNum + 1
            pageObjNums += pageNum
            val xobjects = if (pg.images.isEmpty()) "" else " /XObject << " + pg.images.indices.joinToString(" ") { i -> "/Im$i ${contentNum + 2 + i} 0 R" } + " >>"
            // page object appended after content+images below; reserve its number now via ordering trick:
            // we append content, then images, then page — so compute page number accordingly.
            val imageStart = contentNum + 1
            val pageNumber = imageStart + pg.images.size
            pageObjNums[pi] = pageNumber
            val contentBytes = pg.content.toString().toByteArray(Charsets.ISO_8859_1)
            val compressed = deflate(contentBytes)
            objects += ("<< /Length ${compressed.size} /Filter /FlateDecode >>\nstream\n".toByteArray(Charsets.ISO_8859_1) + compressed + "\nendstream".toByteArray(Charsets.ISO_8859_1))
            require(objects.size == contentNum) { "content obj numbering" }
            pg.images.forEach { img ->
                objects += ("<< /Type /XObject /Subtype /Image /Width ${img.width} /Height ${img.height} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${img.bytes.size} >>\nstream\n".toByteArray(Charsets.ISO_8859_1) + img.bytes + "\nendstream".toByteArray(Charsets.ISO_8859_1))
            }
            val xo = if (pg.images.isEmpty()) "" else " /XObject << " + pg.images.indices.joinToString(" ") { i -> "/Im$i ${imageStart + i} 0 R" } + " >>"
            objects += "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${PAGE_W.toInt()} ${PAGE_H.toInt()}] /Contents $contentNum 0 R /Resources << /Font << /F1 3 0 R >>$xo >> >>".toByteArray(Charsets.ISO_8859_1)
            require(objects.size == pageNumber) { "page obj numbering ${objects.size} vs $pageNumber" }
        }
        objects[0] = "<< /Type /Catalog /Pages 2 0 R >>".toByteArray(Charsets.ISO_8859_1)
        objects[1] = ("<< /Type /Pages /Kids [" + pageObjNums.joinToString(" ") { "$it 0 R" } + "] /Count ${pageObjNums.size} >>").toByteArray(Charsets.ISO_8859_1)
        val out = ByteArrayOutputStream()
        out.write("%PDF-1.4\n".toByteArray(Charsets.ISO_8859_1))
        val offsets = mutableListOf<Int>()
        objects.forEachIndexed { i, body ->
            offsets += out.size()
            out.write("${i + 1} 0 obj\n".toByteArray(Charsets.ISO_8859_1))
            out.write(body)
            out.write("\nendobj\n".toByteArray(Charsets.ISO_8859_1))
        }
        val xref = out.size()
        out.write("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n".toByteArray(Charsets.ISO_8859_1))
        offsets.forEach { out.write("%010d 00000 n \n".format(it).toByteArray(Charsets.ISO_8859_1)) }
        out.write("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R /Info 6 0 R >>\nstartxref\n$xref\n%%EOF\n".toByteArray(Charsets.ISO_8859_1))
        return out.toByteArray()
    }

    fun parsePdf(bytes: ByteArray): List<RestoredNote> {
        val asText = bytes.toString(Charsets.ISO_8859_1)
        data class Stream(val dict: String, val data: ByteArray)
        val streams = mutableListOf<Stream>()
        var idx = 0
        while (true) {
            val s = asText.indexOf("stream", idx)
            if (s < 0) break
            // Skip the "stream" inside "endstream".
            if (s >= 3 && asText.substring(s - 3, s) == "end") { idx = s + 6; continue }
            val dictStart = maxOf(0, s - 600)
            val dict = asText.substring(dictStart, s)
            var dataStart = s + 6
            if (dataStart < bytes.size && bytes[dataStart] == '\n'.code.toByte()) dataStart++
            else if (dataStart + 1 < bytes.size && bytes[dataStart] == '\r'.code.toByte()) dataStart += 2
            val e = asText.indexOf("endstream", dataStart)
            if (e < 0) break
            var dataEnd = e
            if (dataEnd > dataStart && bytes[dataEnd - 1] == '\n'.code.toByte()) dataEnd--
            if (dataEnd > dataStart && bytes[dataEnd - 1] == '\r'.code.toByte()) dataEnd--
            streams += Stream(dict, bytes.copyOfRange(dataStart, dataEnd))
            idx = e + 9
        }
        class Builder {
            var title = ""; var createdAt = 0L; var tags = ""; var warehousePath = ""
            val lines = mutableListOf<String>(); val images = mutableListOf<Pair<String, ByteArray>>()
        }
        val builders = mutableListOf<Builder>()
        var current: Builder? = null
        fun ensure(): Builder = current ?: Builder().also { current = it; builders += it }
        // Image XObjects are separate streams (emitted after their page's content),
        // so file order alone would attach a chapter's image to the last chapter on
        // the page. Content streams draw images with `/ImN Do` in reading order:
        // queue image bytes in file order and consume them at the Do markers, which
        // our writer emits in the same order.
        val imageQueue = ArrayDeque<ByteArray>()
        streams.forEach { if ("/Subtype /Image" in it.dict && "/DCTDecode" in it.dict) imageQueue.addLast(it.data) }
        var imageCounter = 0
        for (stream in streams) {
            if ("/Subtype /Image" in stream.dict) continue
            val payload = if ("/FlateDecode" in stream.dict) inflateOrNull(stream.data) ?: continue else stream.data
            // Type0/Identity-H fonts (ours) address text in 2-byte codes; simple fonts use 1-byte.
            val identityH = asText.contains("/Identity-H")
            val text = extractTextLines(payload.toString(Charsets.ISO_8859_1), forceUtf16 = identityH)
            for (line in text) {
                if (line.startsWith(IMAGE_DO_MARKER)) {
                    val data = imageQueue.removeFirstOrNull() ?: continue
                    imageCounter++
                    ensure().images += "cximg$imageCounter.jpg" to data
                } else if (line.startsWith(META_PREFIX)) {
                    val parts = line.removePrefix(META_PREFIX).split("\t")
                    val b = Builder()
                    b.createdAt = parts.getOrNull(0)?.toLongOrNull() ?: 0L
                    b.tags = parts.getOrNull(1).orEmpty()
                    b.warehousePath = parts.getOrNull(2).orEmpty()
                    // Images seen before this chapter's first content belong to the previous chapter
                    // only when a previous one exists; our writer emits objects in draw order, so a
                    // fresh builder simply starts empty and earlier images stayed with their chapter.
                    builders += b; current = b
                } else {
                    ensure().lines += line
                }
            }
        }
        while (imageQueue.isNotEmpty()) {
            imageCounter++
            ensure().images += "cximg$imageCounter.jpg" to imageQueue.removeFirst()
        }
        val notes = builders.mapNotNull { b ->
            val nonBlank = b.lines
            val title = nonBlank.firstOrNull()?.trim().orEmpty()
            val rest = if (nonBlank.isNotEmpty()) nonBlank.drop(1) else emptyList()
            val paragraphs = rest.joinToString("\n").split(Regex("\n\\s*\n")).map { it.trim() }.filter { it.isNotEmpty() }
            if (title.isBlank() && paragraphs.isEmpty() && b.images.isEmpty()) null
            else RestoredNote(title = title, paragraphs = paragraphs, images = b.images, createdAt = b.createdAt, tags = b.tags, warehousePath = b.warehousePath)
        }
        return notes
    }

    private fun extractTextLines(content: String, forceUtf16: Boolean = false): List<String> {
        val lines = mutableListOf<String>()
        // Hex strings <...> Tj (our writer: UTF-16BE) and literal strings (...) Tj (external PDFs).
        val hexRe = Regex("<([0-9A-Fa-f\\s]+)>\\s*Tj")
        val litRe = Regex("\\(((?:\\\\.|[^\\\\()])*)\\)\\s*Tj")
        val events = mutableListOf<Pair<Int, String>>()
        hexRe.findAll(content).forEach { m ->
            val hex = m.groupValues[1].replace(Regex("\\s"), "")
            val decoded = decodeHexText(hex, forceUtf16)
            if (decoded.isNotBlank()) events += m.range.first to decoded
        }
        litRe.findAll(content).forEach { m ->
            val decoded = decodeLiteral(m.groupValues[1])
            if (decoded.isNotBlank()) events += m.range.first to decoded
        }
        Regex("""/(\S+)\s+Do\b""").findAll(content).forEach { m ->
            events += m.range.first to IMAGE_DO_MARKER
        }
        events.sortBy { it.first }
        return events.map { it.second }
    }

    private fun decodeHexText(hex: String, forceUtf16: Boolean = false): String {
        if (hex.length < 2 || hex.length % 2 != 0) return ""
        val bytes = ByteArray(hex.length / 2) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
        // Our writer uses UTF-16BE two-byte codes; external simple-font PDFs may use
        // plain 1-byte ASCII. Identity-H (Type0) documents are always two-byte here.
        val utf16 = runCatching { bytes.toString(Charsets.UTF_16BE) }.getOrDefault("")
        if (forceUtf16 && bytes.size % 2 == 0) return utf16
        if (bytes.size >= 2 && bytes[0] == 0.toByte()) return utf16
        val ascii = bytes.toString(Charsets.ISO_8859_1)
        // Printable ASCII only (tab allowed); any control or >=128 byte means the
        // two-byte reading is the plausible one (Chinese UTF-16BE almost always has one).
        val printableAscii = ascii.all { it == '\t' || it.code in 32..126 }
        return if (printableAscii) ascii else utf16
    }

    private fun decodeLiteral(raw: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                when (val n = raw[i + 1]) {
                    'n' -> sb.append('\n'); 'r' -> sb.append('\r'); 't' -> sb.append('\t')
                    '(', ')', '\\' -> sb.append(n)
                    in '0'..'7' -> {
                        var j = i + 1; var value = 0; var digits = 0
                        while (j < raw.length && digits < 3 && raw[j] in '0'..'7') { value = value * 8 + (raw[j] - '0'); j++; digits++ }
                        sb.append(value.toChar()); i = j; continue
                    }
                    else -> sb.append(n)
                }
                i += 2
            } else { sb.append(c); i++ }
        }
        return sb.toString()
    }

    private fun hex16(s: String): String {
        val bytes = s.toByteArray(Charsets.UTF_16BE)
        return bytes.joinToString("") { "%02X".format(it) }
    }

    private fun wrap(line: String, title: Boolean = false): List<String> {
        val maxW = PAGE_W - MARGIN * 2
        val font = if (title) 13f else FONT
        val out = mutableListOf<String>()
        var cur = StringBuilder(); var w = 0f
        fun charW(c: Char): Float = if (c.code > 0x2E7F) font else font * .55f
        for (c in line) {
            val cw = charW(c)
            if (w + cw > maxW && cur.isNotEmpty()) { out += cur.toString(); cur = StringBuilder(); w = 0f }
            cur.append(c); w += cw
        }
        if (cur.isNotEmpty() || out.isEmpty()) out += cur.toString()
        return out
    }

    private fun deflate(data: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        deflater.setInput(data); deflater.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            if (n > 0) out.write(buf, 0, n)
        }
        deflater.end()
        return out.toByteArray()
    }

    private fun inflateOrNull(data: ByteArray): ByteArray? = runCatching {
        InflaterInputStream(data.inputStream()).use { it.readBytes() }
    }.getOrNull()

    private fun pdfDate(epochMs: Long): String {
        val dt = java.time.Instant.ofEpochMilli(epochMs).atZone(java.time.ZoneOffset.UTC)
        return "D:%04d%02d%02d%02d%02d%02d".format(dt.year, dt.monthValue, dt.dayOfMonth, dt.hour, dt.minute, dt.second)
    }

    /** JPEG logical size from its SOF markers (pure), null when unparsable. */
    fun jpegSize(bytes: ByteArray): Pair<Int, Int>? {
        if (bytes.size < 4 || bytes[0] != 0xFF.toByte() || bytes[1] != 0xD8.toByte()) return null
        var i = 2
        while (i + 9 < bytes.size) {
            if (bytes[i] != 0xFF.toByte()) { i++; continue }
            val marker = bytes[i + 1].toInt() and 0xFF
            if (marker in 0xC0..0xCF && marker !in setOf(0xC4, 0xC8, 0xCC)) {
                val h = ((bytes[i + 5].toInt() and 0xFF) shl 8) or (bytes[i + 6].toInt() and 0xFF)
                val w = ((bytes[i + 7].toInt() and 0xFF) shl 8) or (bytes[i + 8].toInt() and 0xFF)
                return if (w > 0 && h > 0) w to h else null
            }
            if (marker == 0xD9 || marker == 0xDA) break
            val len = ((bytes[i + 2].toInt() and 0xFF) shl 8) or (bytes[i + 3].toInt() and 0xFF)
            if (len < 2) break
            i += 2 + len
        }
        return null
    }
}
