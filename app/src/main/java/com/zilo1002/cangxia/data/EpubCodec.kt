package com.zilo1002.cangxia.data

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** A note reconstructed from an EPUB/PDF restore. */
data class RestoredNote(
    val title: String,
    val paragraphs: List<String>,
    val images: List<Pair<String, ByteArray>> = emptyList(),
    val createdAt: Long = 0L,
    val tags: String = "",
    val warehousePath: String = "",
)

/**
 * Minimal valid EPUB3 writer/parser (pure JVM, unit-tested).
 * Structure: mimetype (stored, first), META-INF/container.xml, OEBPS/content.opf,
 * OEBPS/nav.xhtml and one chapter XHTML per note. Restore metadata (time, tags,
 * warehouse path) rides in per-chapter <meta> tags our parser reads back.
 */
object EpubCodec {
    fun buildEpub(chapters: List<ChapterIn>, bookTitle: String = ""): ByteArray {
        require(chapters.isNotEmpty()) { "no chapters" }
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            val mime = "application/epub+zip".toByteArray(Charsets.UTF_8)
            zip.putNextEntry(ZipEntry("mimetype").apply { method = ZipEntry.STORED; size = mime.size.toLong(); crc = crc32(mime) })
            zip.write(mime); zip.closeEntry()
            zip.putNextEntry(ZipEntry("META-INF/container.xml"))
            zip.write(CONTAINER.toByteArray(Charsets.UTF_8)); zip.closeEntry()
            val manifest = StringBuilder()
            val spine = StringBuilder()
            val navLinks = StringBuilder()
            chapters.forEachIndexed { index, ch ->
                val file = "chapter${index + 1}.xhtml"
                manifest.append("""<item id="chap${index + 1}" href="$file" media-type="application/xhtml+xml"/>""")
                spine.append("""<itemref idref="chap${index + 1}"/>""")
                navLinks.append("""<li><a href="$file">${esc(ch.title.ifBlank { "\uFF08\u65E0\u6807\u9898\uFF09" })}</a></li>""")
                ch.images.forEach { (name, _) -> manifest.append("""<item id="img${index + 1}-${escAttr(name)}" href="images/${escAttr(name)}" media-type="${mediaType(name)}"/>""") }
                zip.putNextEntry(ZipEntry("OEBPS/$file"))
                zip.write(chapterXhtml(ch).toByteArray(Charsets.UTF_8)); zip.closeEntry()
                for ((name, bytes) in ch.images) {
                    zip.putNextEntry(ZipEntry("OEBPS/images/$name"))
                    zip.write(bytes); zip.closeEntry()
                }
            }
            val title = bookTitle.ifBlank { chapters.firstOrNull()?.title?.ifBlank { null } ?: "\u4ED3\u5315" }
            val opf = """<?xml version="1.0" encoding="UTF-8"?>
<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="bookid">
<metadata xmlns:dc="http://purl.org/dc/elements/1.1/">
<dc:identifier id="bookid">urn:cangxia:epub</dc:identifier>
<dc:title>${esc(title)}</dc:title>
<dc:language>zh-CN</dc:language>
</metadata>
<manifest><item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>$manifest</manifest>
<spine>$spine</spine>
</package>"""
            zip.putNextEntry(ZipEntry("OEBPS/content.opf"))
            zip.write(opf.toByteArray(Charsets.UTF_8)); zip.closeEntry()
            val nav = """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html><html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops"><head><title>\u76EE\u5F55</title></head>
<body><nav epub:type="toc"><ol>$navLinks</ol></nav></body></html>"""
            zip.putNextEntry(ZipEntry("OEBPS/nav.xhtml"))
            zip.write(nav.toByteArray(Charsets.UTF_8)); zip.closeEntry()
        }
        return out.toByteArray()
    }

    fun parseEpub(bytes: ByteArray): List<RestoredNote> {
        // 2.5.2.9: share FormatRestore's zip reader (normalized entry names, central-directory
        // fallback). Other-app EPUBs that the streaming reader walks badly on device, or whose
        // entry names carry a "./" prefix, still open here.
        val entries = readZipEntries(bytes)
        val container = findEntryText(entries, "META-INF/container.xml")?.second
        val opfPathRaw = container?.let { text ->
            Regex("""<(?:[A-Za-z0-9_-]+:)?rootfile\b[^>]*>""", RegexOption.IGNORE_CASE)
                .find(text)?.let { tagAttr(it.value, "full-path") }
        }
        // Fall back to whichever .opf is present when the container pointer is absent or stale.
        val opfEntry = opfPathRaw?.let { findEntryText(entries, percentDecodePath(it).substringBefore('#')) }
            ?: entries.entries.firstOrNull { it.key.lowercase().endsWith(".opf") }
                ?.let { it.key to it.value.toString(Charsets.UTF_8) }
            ?: error("bad epub container")
        val opfPath = opfEntry.first
        val opfDir = opfPath.substringBeforeLast('/', "")
        val opf = opfEntry.second
        // 2.5.2.8: other apps order OPF attributes differently and may use single quotes, so
        // read each <item>/<itemref> tag on its own and pull attributes out by name.
        val manifest = Regex("""<(?:[A-Za-z0-9_-]+:)?item\b[^>]*/?>""", RegexOption.IGNORE_CASE)
            .findAll(opf).mapNotNull { m ->
                val id = tagAttr(m.value, "id")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val href = tagAttr(m.value, "href")?.let { percentDecodePath(it).substringBefore('#') } ?: return@mapNotNull null
                if (href.isBlank()) null else id to href
            }.toMap()
        val spineIds = Regex("""<(?:[A-Za-z0-9_-]+:)?itemref\b[^>]*/?>""", RegexOption.IGNORE_CASE)
            .findAll(opf).mapNotNull { tagAttr(it.value, "idref")?.takeIf { id -> id.isNotBlank() } }.toList()
        val chapterIds = spineIds.ifEmpty {
            manifest.entries.filter { (_, href) ->
                val clean = href.lowercase()
                (clean.endsWith(".xhtml") || clean.endsWith(".html")) && !clean.substringAfterLast('/').startsWith("nav")
            }.map { it.key }
        }
        val base = if (opfDir.isBlank()) "" else "$opfDir/"
        fun chapterNote(actualPath: String, xhtml: String): RestoredNote {
            val chapterDir = actualPath.substringBeforeLast('/', "")
            return parseChapter(xhtml) { src -> resolveEpubImage(entries, base, chapterDir, src) }
        }
        val mapped = chapterIds.mapNotNull { id ->
            val href = manifest[id] ?: return@mapNotNull null
            // 2.5.2.9: real exports disagree on href shape (absolute, OPF-relative, or with a
            // case-mismatched path). Try every plausible spelling before giving up on the chapter.
            val candidates = linkedSetOf(
                normalizeZipPath(base + href),
                normalizeZipPath(href),
                normalizeZipPath("$opfDir/$href"),
            )
            val found = candidates.firstNotNullOfOrNull { candidate -> findEntryText(entries, candidate) }
                ?: return@mapNotNull null
            chapterNote(found.first, found.second)
        }
        fun hasBodyText(notes: List<RestoredNote>): Boolean =
            notes.any { note -> note.paragraphs.any { it.isNotBlank() && !it.startsWith(IMG_PREFIX) } }
        if (hasBodyText(mapped)) return mapped
        // 2.5.2.9: when the spine/manifest mapping yields no text (stale hrefs, wrong-case paths,
        // chapters outside the spine), scan the package's own chapter files in archive order.
        val scanned = entries.entries.mapNotNull { (key, data) ->
            val lower = key.lowercase()
            val fileName = lower.substringAfterLast('/')
            val isChapter = lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm")
            if (!isChapter || fileName.startsWith("nav") || fileName.contains("container")) return@mapNotNull null
            chapterNote(key, data.toString(Charsets.UTF_8))
        }
        return scanned.ifEmpty { mapped }
    }

    /** Entry lookup by normalized path, falling back to a case-insensitive key match. */
    private fun findEntryText(entries: Map<String, ByteArray>, path: String): Pair<String, String>? {
        val normalized = normalizeZipPath(path)
        entries[normalized]?.let { return normalized to it.toString(Charsets.UTF_8) }
        val hit = entries.entries.firstOrNull { it.key.equals(normalized, ignoreCase = true) } ?: return null
        return hit.key to hit.value.toString(Charsets.UTF_8)
    }

    private fun resolveEpubImage(entries: Map<String, ByteArray>, base: String, chapterDir: String, src: String): ByteArray? {
        val decoded = percentDecodePath(src.substringBefore('#')).removePrefix("/")
        if (decoded.isBlank()) return null
        val clean = decoded.substringAfterLast('/')
        val candidates = listOf(
            joinZipPath(chapterDir, decoded),
            joinZipPath(base, decoded),
            decoded,
            joinZipPath(chapterDir, "images/$clean"),
            joinZipPath(base, "images/$clean"),
            "images/$clean",
        )
        for (candidate in candidates) entries[candidate]?.let { return it }
        return entries.entries.firstOrNull { entry ->
            entry.key == clean || entry.key.endsWith("/images/$clean") || entry.key.endsWith("/$clean")
        }?.value
    }

    private fun joinZipPath(dir: String, path: String): String =
        normalizeZipPath(if (dir.isBlank()) path else "$dir/$path")

    private fun normalizeZipPath(path: String): String {
        val parts = mutableListOf<String>()
        for (part in path.removePrefix("/").split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts += part
            }
        }
        return parts.joinToString("/")
    }

    private fun percentDecodePath(value: String): String {
        val out = ByteArrayOutputStream()
        var i = 0
        while (i < value.length) {
            val c = value[i]
            val hex = if (c == '%' && i + 2 < value.length) value.substring(i + 1, i + 3).toIntOrNull(16) else null
            if (hex != null) {
                out.write(hex); i += 3
            } else {
                out.write(c.toString().toByteArray(Charsets.UTF_8)); i++
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun tagAttr(tag: String, name: String): String? =
        Regex("""\b""" + Regex.escape(name) + """\s*=\s*(?:"([^"]*)"|'([^']*)')""", RegexOption.IGNORE_CASE)
            .find(tag)?.let { it.groupValues[1].ifBlank { it.groupValues[2] } }

    private fun parseChapter(xhtml: String, imageBytes: (String) -> ByteArray?): RestoredNote {
        // 2.5.2.8: own-export metadata may arrive in either attribute order or quote style.
        val metaValues = mutableMapOf<String, String>()
        Regex("""<(?:[A-Za-z0-9_-]+:)?meta\b[^>]*/?>""", RegexOption.IGNORE_CASE).findAll(xhtml).forEach { m ->
            val name = tagAttr(m.value, "name") ?: return@forEach
            val content = tagAttr(m.value, "content").orEmpty()
            metaValues[name] = unesc(content)
        }
        fun headingText(tag: String): String =
            Regex("""<$tag\b[^>]*>(.*?)</$tag\s*>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .find(xhtml)?.let { unesc(stripTags(it.groupValues[1])).trim() }.orEmpty()
        val h1 = headingText("h1")
        val h2 = headingText("h2")
        val docTitle = Regex("""<title\b[^>]*>(.*?)</title\s*>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .find(xhtml)?.let { unesc(stripTags(it.groupValues[1])).trim() }.orEmpty()
        val title = h1.ifBlank { h2 }.ifBlank { docTitle }
        val skipHeadingText = if (h1.isBlank()) h2 else ""
        val paragraphs = mutableListOf<String>()
        val images = mutableListOf<Pair<String, ByteArray>>()
        fun addImage(src: String) {
            val clean = percentDecodePath(src.substringBefore('#')).substringAfterLast('/')
            if (clean.isBlank()) return
            imageBytes(src)?.let { images += clean to it }
            paragraphs += "\u0001IMG:$clean"
        }
        fun appendText(fragment: String) {
            val text = unesc(stripTags(fragment)).trim()
            if (text.isNotEmpty()) paragraphs += text
        }
        var skippedHeading = false
        val imgTag = Regex("""<img\b[^>]*>""", RegexOption.IGNORE_CASE)
        // Imported tables become one TABLE_PREFIX placeholder paragraph (see tablePlaceholder),
        // in document order; a caption rides as its own paragraph just before it.
        fun emitTable(tableHtml: String) {
            Regex("""<caption\b[^>]*>(.*?)</caption\s*>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .find(tableHtml)?.let { appendText(it.groupValues[1]) }
            tablePlaceholder(parseHtmlTableRows(tableHtml))?.let { paragraphs += it }
        }
        // Text/image fragment with any tables inside split out in order (a table wrapped in
        // a div/section must not be flattened into the surrounding text).
        fun processFragment(fragment: String, skipText: Boolean) {
            var rest = fragment
            while (true) {
                val start = TABLE_START.find(rest) ?: break
                val span = findTableSpan(rest, start.range.first) ?: break
                processFragment(rest.substring(0, span.first), skipText)
                emitTable(rest.substring(span))
                rest = rest.substring(span.last + 1)
            }
            var last = 0
            imgTag.findAll(rest).forEach { im ->
                if (!skipText) appendText(rest.substring(last, im.range.first))
                tagAttr(im.value, "src")?.let { addImage(it) }
                last = im.range.last + 1
            }
            if (!skipText) appendText(rest.substring(last))
        }
        // 2.5.2.8: chapters from other apps carry real text in li/blockquote/headings too,
        // not only <p>. Images nested inside a block keep their position among its text.
        // 2.5.2.9: also read div/section/article/pre blocks (some exporters put the whole
        // chapter text in a bare <div> with no <p> at all).
        val blockRegex = Regex(
            """<(p|h2|h3|h4|h5|h6|li|blockquote|div|section|article|pre)\b[^>]*>(.*?)</\1\s*>|<img\b[^>]*>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
        )
        // Scan blocks and top-level tables together so a bare <table> between paragraphs
        // keeps its place instead of vanishing (it matches no block tag above).
        var scanPos = 0
        while (scanPos < xhtml.length) {
            val block = blockRegex.find(xhtml, scanPos)
            val table = TABLE_START.find(xhtml, scanPos)
            if (table != null && (block == null || table.range.first < block.range.first)) {
                val span = findTableSpan(xhtml, table.range.first)
                if (span == null) {
                    scanPos = table.range.last + 1
                } else {
                    emitTable(xhtml.substring(span))
                    scanPos = span.last + 1
                }
                continue
            }
            val m = block ?: break
            scanPos = m.range.last + 1
            val tagName = m.groupValues.getOrNull(1).orEmpty().lowercase()
            if (tagName.isBlank()) {
                tagAttr(m.value, "src")?.let { addImage(it) }
                continue
            }
            val inner = m.groupValues[2]
            val isSkippedHeading = tagName == "h2" && !skippedHeading && skipHeadingText.isNotEmpty() &&
                unesc(stripTags(inner)).trim() == skipHeadingText
            if (isSkippedHeading) skippedHeading = true
            processFragment(inner, isSkippedHeading)
        }
        // 2.5.2.9: a chapter whose text sits in bare body text (no block tags at all) still
        // imports: strip scripts/styles and tag markup, keep the lines.
        if (paragraphs.none { it.isNotBlank() && !it.startsWith(IMG_PREFIX) }) {
            val bodyHtml = Regex("""<body\b[^>]*>(.*?)</body\s*>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
                .find(xhtml)?.groupValues?.getOrNull(1) ?: xhtml
            val noScript = bodyHtml
                .replace(Regex("""<script\b[^>]*>.*?</script\s*>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "\n")
                .replace(Regex("""<style\b[^>]*>.*?</style\s*>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), "\n")
                .replace(Regex("""</(p|div|li|h[1-6]|blockquote|section|article|pre|tr)\s*>""", RegexOption.IGNORE_CASE), "\n")
            unesc(stripTags(noScript)).lines().forEach { line ->
                val trimmed = line.trim()
                if (trimmed.isNotEmpty() && trimmed != title) paragraphs += trimmed
            }
        }
        return RestoredNote(
            title = title,
            paragraphs = paragraphs,
            images = images,
            createdAt = metaValues["cangxia:createdAt"].orEmpty().toLongOrNull() ?: 0L,
            tags = metaValues["cangxia:tags"].orEmpty(),
            warehousePath = metaValues["cangxia:warehouse"].orEmpty(),
        )
    }

    private fun chapterXhtml(ch: ChapterIn): String {
        val body = StringBuilder()
        body.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        body.append("<!DOCTYPE html><html xmlns=\"http://www.w3.org/1999/xhtml\"><head><title>${esc(ch.title)}</title>")
        body.append("""<meta name="cangxia:createdAt" content="${ch.createdAt}"/>""")
        body.append("""<meta name="cangxia:tags" content="${escAttr(ch.tags)}"/>""")
        body.append("""<meta name="cangxia:warehouse" content="${escAttr(ch.warehousePath)}"/>""")
        body.append("</head><body>")
        body.append("<h1>${esc(ch.title)}</h1>")
        for (p in ch.paragraphs) {
            if (p.startsWith(IMG_PREFIX)) {
                val name = p.removePrefix(IMG_PREFIX)
                if (ch.images.any { it.first == name }) body.append("""<p><img src="images/${escAttr(name)}" alt=""/></p>""")
            } else if (p.startsWith(TABLE_PREFIX)) {
                NoteTableData.decode(p.removePrefix(TABLE_PREFIX))?.let { table ->
                    // Real table with the table's own border/fill/spans; an empty table
                    // still shows as a bordered grid (NONE border falls back to solid here
                    // so an exported empty table never vanishes).
                    val borderStyle = when (table.borderStyle) {
                        TableBorderStyle.NONE -> "solid"
                        TableBorderStyle.SOLID -> "solid"
                        TableBorderStyle.DASHED -> "dashed"
                        TableBorderStyle.DOTTED -> "dotted"
                        TableBorderStyle.DOUBLE -> "double"
                    }
                    val borderColor = table.borderColorHex?.takeIf { it.matches(Regex("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")) } ?: "#999999"
                    val border = "${table.borderWidthDp}px $borderStyle $borderColor"
                    body.append("<table style=\"border-collapse:collapse;border:$border;\">")
                    for (r in 0 until table.rows) {
                        body.append("<tr>")
                        var c = 0
                        while (c < table.cols) {
                            val anchor = table.anchorOf(r, c)
                            val cell = if (anchor != null && anchor.first == r && anchor.second == c) table.cellAt(r, c) else null
                            if (cell == null) {
                                c++
                                continue
                            }
                            val fill = cell.fillColorHex?.takeIf { it.matches(Regex("#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?")) }
                            body.append("<td")
                            if (cell.colSpan > 1) body.append(" colspan=\"${cell.colSpan}\"")
                            if (cell.rowSpan > 1) body.append(" rowspan=\"${cell.rowSpan}\"")
                            body.append(" style=\"border:$border;padding:4px 6px;")
                            if (fill != null) body.append("background:$fill;")
                            body.append("\">")
                            body.append(esc(cell.text).replace("\n", "<br/>").ifEmpty { "&#160;" })
                            body.append("</td>")
                            c += cell.colSpan.coerceAtLeast(1)
                        }
                        body.append("</tr>")
                    }
                    body.append("</table>")
                }
            } else if (p == DIVIDER) {
                body.append("<p>· · ·</p>")
            } else if (p.isNotBlank()) {
                body.append("<p>${esc(p)}</p>")
            }
        }
        body.append("</body></html>")
        return body.toString()
    }

    const val IMG_PREFIX = "\u0001IMG:"

    /**
     * Imported-table placeholder paragraph: TABLE_PREFIX + NoteTableData.encode() (url-encoded,
     * no '|'), standing alone in RestoredNote.paragraphs exactly like an IMG_PREFIX image
     * paragraph. Note creation must decode it (NoteTableData.decode) into a table block instead
     * of appending it as body text.
     */
    const val TABLE_PREFIX = "\u0001TABLE:"
    const val DIVIDER = "\u0000DIVIDER"

    private val TABLE_START = Regex("""<table\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val TABLE_TAG = Regex("""<(/?)table\b[^>]*>""", RegexOption.IGNORE_CASE)

    /** Span of the <table> starting at [start], counting nested tables; null if unclosed. */
    private fun findTableSpan(html: String, start: Int): IntRange? {
        var depth = 0
        for (m in TABLE_TAG.findAll(html, start)) {
            if (m.groupValues[1] == "/") {
                depth--
                if (depth == 0) return start..m.range.last
            } else if (!m.value.endsWith("/>")) {
                depth++
            } else if (depth == 0) {
                return start..m.range.last // self-closing <table/>: empty, skipped downstream
            }
        }
        return null
    }

    /**
     * Rows of an imported HTML table: th/td cells in order, cell paragraphs joined with
     * newlines, a nested table flattened into the text of the cell holding it.
     */
    internal fun parseHtmlTableRows(tableHtml: String): List<List<String>> {
        val rows = mutableListOf<MutableList<String>>()
        var row: MutableList<String>? = null
        var cell: StringBuilder? = null
        var depth = 0
        fun finishCell() {
            cell?.let { row?.add(normalizeImportedCell(it.toString())) }
            cell = null
        }
        fun finishRow() {
            finishCell()
            row?.takeIf { it.isNotEmpty() }?.let { rows += it }
            row = null
        }
        val token = Regex(
            """<(/?)(table|tr|td|th|p|div|li|br)\b[^>]*>|([^<]+)""",
            RegexOption.IGNORE_CASE,
        )
        for (m in token.findAll(tableHtml)) {
            val text = m.groupValues[3]
            if (text.isNotEmpty()) {
                cell?.append(unesc(text))
                continue
            }
            val closing = m.groupValues[1] == "/"
            when (m.groupValues[2].lowercase()) {
                "table" -> if (closing) depth-- else if (!m.value.endsWith("/>")) depth++
                "tr" -> if (depth == 1) {
                    if (closing) finishRow() else { finishRow(); row = mutableListOf() }
                } else cell?.append(' ')
                "td", "th" -> if (depth == 1) {
                    if (closing) finishCell() else {
                        finishCell()
                        if (row == null) row = mutableListOf()
                        cell = StringBuilder()
                    }
                } else cell?.append(' ')
                // Paragraph-ish breaks inside a cell stay line breaks; nested-table ones flatten.
                else -> cell?.append(if (depth <= 1) '\n' else ' ')
            }
        }
        finishRow()
        return rows
    }

    /** Flattened imported cell text: trimmed lines, inner spacing collapsed, joined by newline. */
    internal fun normalizeImportedCell(text: String): String =
        text.lines()
            .map { it.replace(Regex("[ \t\u00A0]+"), " ").trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")

    /**
     * TABLE_PREFIX placeholder for imported [rows], or null for an empty table (no rows, or
     * every cell blank) so empty tables are skipped instead of becoming blank blocks.
     */
    internal fun tablePlaceholder(rows: List<List<String>>): String? {
        val cleaned = rows
            .map { row -> row.map { normalizeImportedCell(it) } }
            .dropLastWhile { row -> row.all { it.isBlank() } }
        if (cleaned.isEmpty() || cleaned.all { row -> row.all { it.isBlank() } }) return null
        return TABLE_PREFIX + NoteTableData.fromRows(cleaned).encode()
    }

    data class ChapterIn(
        val title: String,
        val paragraphs: List<String>,
        val images: List<Pair<String, ByteArray>> = emptyList(),
        val createdAt: Long = 0L,
        val tags: String = "",
        val warehousePath: String = "",
    )

    private const val CONTAINER = """<?xml version="1.0" encoding="UTF-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container"><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""

    private fun crc32(bytes: ByteArray): Long {
        val crc = java.util.zip.CRC32(); crc.update(bytes); return crc.value
    }

    private fun mediaType(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"; "jpg", "jpeg" -> "image/jpeg"; "gif" -> "image/gif"
        "webp" -> "image/webp"; "svg" -> "image/svg+xml"; else -> "application/octet-stream"
    }

    private fun esc(s: String): String = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    private fun escAttr(s: String): String = esc(s).replace("\"", "&quot;")
    private fun stripTags(s: String): String =
        s.replace(Regex("""<br\b[^>]*>""", RegexOption.IGNORE_CASE), "\n").replace(Regex("<[^>]+>"), "")
    private fun unesc(s: String): String {
        var result = Regex("""&#x([0-9a-fA-F]+);""").replace(s) { m ->
            m.groupValues[1].toIntOrNull(16)?.let { code ->
                runCatching { String(Character.toChars(code)) }.getOrDefault(m.value)
            } ?: m.value
        }
        result = Regex("""&#(\d+);""").replace(result) { m ->
            m.groupValues[1].toIntOrNull()?.let { code ->
                runCatching { String(Character.toChars(code)) }.getOrDefault(m.value)
            } ?: m.value
        }
        return result
            .replace("&nbsp;", " ")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'")
            .replace("&amp;", "&")
    }
}
