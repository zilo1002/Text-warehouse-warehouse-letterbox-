package com.zilo1002.cangxia.data

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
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
        val entries = LinkedHashMap<String, ByteArray>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) entries[entry.name] = zip.readBytes()
                zip.closeEntry(); entry = zip.nextEntry
            }
        }
        val container = entries["META-INF/container.xml"]?.toString(Charsets.UTF_8) ?: error("bad epub container")
        val opfPath = Regex("""full-path="([^"]+)"""").find(container)?.groupValues[1] ?: error("bad epub opf path")
        val opfDir = opfPath.substringBeforeLast('/', "")
        val opf = entries[opfPath]?.toString(Charsets.UTF_8) ?: error("missing opf")
        val manifest = Regex("""<item[^>]*\bid="([^"]+)"[^>]*\bhref="([^"]+)"[^>]*\bmedia-type="([^"]+)"|<item[^>]*\bhref="([^"]+)"[^>]*\bid="([^"]+)"[^>]*\bmedia-type="([^"]+)\"""")
            .findAll(opf).mapNotNull { m ->
                val href = m.groupValues.getOrNull(2)?.ifBlank { m.groupValues[4] }.orEmpty()
                val id = m.groupValues.getOrNull(1)?.ifBlank { m.groupValues[5] }.orEmpty()
                if (href.isBlank() || id.isBlank()) null else id to href
            }.toMap()
        val spineIds = Regex("""<itemref[^>]*\bidref="([^"]+)"""").findAll(opf).map { it.groupValues[1] }.toList()
        val base = if (opfDir.isBlank()) "" else "$opfDir/"
        return spineIds.mapNotNull { id ->
            val href = manifest[id] ?: return@mapNotNull null
            val xhtml = entries[base + href]?.toString(Charsets.UTF_8) ?: return@mapNotNull null
            parseChapter(xhtml) { src ->
                val clean = src.substringAfterLast('/')
                entries[base + "images/$clean"] ?: entries.values.firstOrNull { it === entries[base + href] }?.let { null }
                    ?: entries.entries.firstOrNull { it.key.endsWith("/images/$clean") || it.key == "images/$clean" }?.value
                    ?: entries[base + src] ?: entries[src]
            }
        }
    }

    private fun parseChapter(xhtml: String, imageBytes: (String) -> ByteArray?): RestoredNote {
        fun meta(name: String): String =
            Regex("""<meta[^>]*name="$name"[^>]*content="([^"]*)"|<meta[^>]*content="([^"]*)"[^>]*name="$name\"""").find(xhtml)
                ?.let { it.groupValues[1].ifBlank { it.groupValues[2] } }.orEmpty()
        val title = Regex("""<h1[^>]*>(.*?)</h1>""", RegexOption.DOT_MATCHES_ALL).find(xhtml)?.let { unesc(stripTags(it.groupValues[1])).trim() }.orEmpty()
        val paragraphs = mutableListOf<String>()
        val images = mutableListOf<Pair<String, ByteArray>>()
        Regex("""<p[^>]*>(.*?)</p>|<img[^>]*\bsrc="([^"]+)"[^>]*/?>""", RegexOption.DOT_MATCHES_ALL).findAll(xhtml).forEach { m ->
            val img = m.groupValues.getOrNull(2).orEmpty()
            if (img.isNotBlank()) {
                imageBytes(img)?.let { images += img.substringAfterLast('/') to it }
                paragraphs += "\u0001IMG:${img.substringAfterLast('/')}"
            } else {
                val inner = m.groupValues[1]
                // <p><img/></p> is consumed as one <p> match, so images nested in a
                // paragraph must be lifted out here or they (and their slot) are lost.
                Regex("""<img[^>]*\bsrc="([^"]+)"""").findAll(inner).forEach { im ->
                    val src = im.groupValues[1]
                    imageBytes(src)?.let { images += src.substringAfterLast('/') to it }
                    paragraphs += "\u0001IMG:${src.substringAfterLast('/')}"
                }
                val text = unesc(stripTags(inner)).trim()
                if (text.isNotEmpty()) paragraphs += text
            }
        }
        return RestoredNote(
            title = title,
            paragraphs = paragraphs,
            images = images,
            createdAt = meta("cangxia:createdAt").toLongOrNull() ?: 0L,
            tags = meta("cangxia:tags"),
            warehousePath = meta("cangxia:warehouse"),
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
    const val DIVIDER = "\u0000DIVIDER"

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
    private fun stripTags(s: String): String = s.replace(Regex("<[^>]+>"), "")
    private fun unesc(s: String): String = s
        .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'")
        .replace("&amp;", "&")
}
