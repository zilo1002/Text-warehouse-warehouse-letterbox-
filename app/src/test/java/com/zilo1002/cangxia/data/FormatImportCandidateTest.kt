package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class FormatImportCandidateTest {
    @Test fun importsUtf8TextAndMarkdown() {
        val txt = FormatRestore.parseAny("第一行\n\n第二段 🌱".toByteArray(Charsets.UTF_8), "note.txt")!!.single()
        assertEquals("note", txt.title)
        assertTrue(txt.paragraphs.joinToString("\n").contains("第二段 🌱"))

        val md = FormatRestore.parseAny("# 我的标题\n\n正文 **加粗**".toByteArray(Charsets.UTF_8), "memo.md")!!.single()
        assertEquals("我的标题", md.title)
        assertTrue(md.paragraphs.joinToString("\n").contains("正文 **加粗**"))
    }

    @Test fun importsDocxOoxmlAndExplicitlyRejectsLegacyDoc() {
        val xml = """<?xml version="1.0" encoding="UTF-8"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:r><w:t>第一段</w:t></w:r></w:p><w:p><w:r><w:t>Word正文</w:t></w:r></w:p></w:body></w:document>"""
        val bytes = ByteArrayOutputStream().also { output ->
            ZipOutputStream(output).use { zip ->
                zip.putNextEntry(ZipEntry("word/document.xml")); zip.write(xml.toByteArray(Charsets.UTF_8)); zip.closeEntry()
            }
        }.toByteArray()
        val imported = FormatRestore.parseAny(bytes, "report.docx")!!.single()
        assertEquals("report", imported.title)
        assertEquals(listOf("第一段", "Word正文"), imported.paragraphs)
        assertNull(FormatRestore.parseAny(bytes, "report.doc"))
    }

    @Test fun importsEpubPackage() {
        val bytes = EpubCodec.buildEpub(listOf(EpubCodec.ChapterIn(title = "书页", paragraphs = listOf("EPUB内容"))))
        val imported = FormatRestore.parseAny(bytes, "book.epub")!!.single()
        assertEquals("书页", imported.title)
        assertTrue(imported.paragraphs.any { it.contains("EPUB内容") })
    }

    @Test fun classifyOnlyRealBackupsGoToBackupPath() {
        val backup = zipBytes(mapOf("manifest.json" to "{\"formatVersion\":2,\"notes\":[]}"))
        assertEquals(FormatRestore.ImportKind.BACKUP_ZIP, FormatRestore.classify(backup, "backup.zip"))
        assertNull(FormatRestore.parseAny(backup, "backup.zip"))

        val damagedBackupLookalike = zipBytes(mapOf("media/photo.png" to byteArrayOf(1, 2, 3)))
        assertEquals(FormatRestore.ImportKind.BACKUP_LIKE, FormatRestore.classify(damagedBackupLookalike, "backup.zip"))

        val unknownZip = zipBytes(mapOf("random/data.bin" to byteArrayOf(4, 5, 6)))
        assertEquals(FormatRestore.ImportKind.UNKNOWN, FormatRestore.classify(unknownZip, "other.zip"))
        assertNull(FormatRestore.parseAny(unknownZip, "other.zip"))
    }

    @Test fun importsDocxEmbeddedPicturesWithTheirParagraphs() {
        val document = """<?xml version="1.0" encoding="UTF-8"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><w:body><w:p><w:r><w:t>前图</w:t></w:r></w:p><w:p><w:r><w:drawing><a:blip r:embed="rId5"/></w:drawing></w:r></w:p><w:p><w:r><w:t>后图</w:t></w:r></w:p></w:body></w:document>"""
        val rels = """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId5" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/pic%20one.png"/></Relationships>"""
        val imageBytes = byteArrayOf(9, 8, 7, 6)
        val bytes = zipBytes(mapOf(
            "word/document.xml" to document,
            "word/_rels/document.xml.rels" to rels,
            "word/media/pic one.png" to imageBytes,
        ))
        val imported = FormatRestore.parseAny(bytes, "report.docx")!!.single()
        assertEquals(listOf("前图", EpubCodec.IMG_PREFIX + "pic one.png", "后图"), imported.paragraphs)
        assertEquals(1, imported.images.size)
        assertEquals("pic one.png", imported.images.single().first)
        assertTrue(imported.images.single().second.contentEquals(imageBytes))
    }

    @Test fun importsOtherAppEpubStructure() {
        val container = """<container><rootfiles><rootfile media-type='application/oebps-package+xml' full-path='OEBPS/content.opf'/></rootfiles></container>"""
        val opf = """<package><manifest><item media-type='application/xhtml+xml' href='Text/chapter%201.xhtml' id='c1'/></manifest><spine><itemref idref='c1'/></spine></package>"""
        val chapter = """<html><head><title>外部标题</title></head><body><ul><li>列表一行</li></ul><p>前 <img src='../Images/pic%20one.png'/> 后</p><blockquote>引用一行</blockquote><p>&#x4E2D;&#25991;</p><p>甲&nbsp;乙</p></body></html>"""
        val imageBytes = byteArrayOf(3, 2, 1)
        val bytes = zipBytes(mapOf(
            "META-INF/container.xml" to container,
            "OEBPS/content.opf" to opf,
            "OEBPS/Text/chapter 1.xhtml" to chapter,
            "OEBPS/Images/pic one.png" to imageBytes,
        ))
        val imported = FormatRestore.parseAny(bytes, "other.epub")!!.single()
        assertEquals("外部标题", imported.title)
        assertTrue("列表一行" in imported.paragraphs)
        assertTrue("引用一行" in imported.paragraphs)
        assertTrue("中文" in imported.paragraphs)
        assertTrue("甲 乙" in imported.paragraphs)
        assertTrue(imported.paragraphs.any { it.contains("前") })
        assertTrue(imported.paragraphs.any { it.contains("后") })
        assertTrue(imported.paragraphs.contains(EpubCodec.IMG_PREFIX + "pic one.png"))
        assertEquals(1, imported.images.size)
        assertTrue(imported.images.single().second.contentEquals(imageBytes))
    }

    // 2.5.2.9 real-device regression batch: EPUB/Word/Markdown from other apps all failed
    // through the shared import path, so these cover the common entry point by content type.

    @Test fun importsUtf8BomUtf16AndGbkText() {
        val mdText = "# 编码测试\n\n正文内容在这里。"

        val withBom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + mdText.toByteArray(Charsets.UTF_8)
        val bomNote = FormatRestore.parseAny(withBom, "bom.md")!!.single()
        assertEquals("编码测试", bomNote.title)
        assertTrue(bomNote.paragraphs.joinToString("\n").contains("正文内容在这里"))

        val utf16Bom = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + mdText.toByteArray(Charsets.UTF_16LE)
        val utf16Note = FormatRestore.parseAny(utf16Bom, "utf16.md")!!.single()
        assertEquals("编码测试", utf16Note.title)
        assertTrue(utf16Note.paragraphs.joinToString("\n").contains("正文内容在这里"))

        val gbk = mdText.toByteArray(charset("GBK"))
        val gbkNote = FormatRestore.parseAny(gbk, "gbk.md")!!.single()
        assertEquals("编码测试", gbkNote.title)
        assertTrue(gbkNote.paragraphs.joinToString("\n").contains("正文内容在这里"))
    }

    @Test fun importsEpubChapterWhoseTextLivesInDivs() {
        val container = """<container><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""
        val opf = """<package><manifest><item id="c1" href="chapter1.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="c1"/></spine></package>"""
        val chapter = """<html><head><title>Div 章节</title></head><body><div>第一段藏在 div 里</div><div>第二段也在 div 里</div></body></html>"""
        val bytes = zipBytes(mapOf(
            "META-INF/container.xml" to container,
            "OEBPS/content.opf" to opf,
            "OEBPS/chapter1.xhtml" to chapter,
        ))
        val imported = FormatRestore.parseAny(bytes, "divs.epub")!!.single()
        assertTrue(imported.paragraphs.any { it.contains("第一段藏在 div 里") })
        assertTrue(imported.paragraphs.any { it.contains("第二段也在 div 里") })
    }

    @Test fun importsEpubWhenSpineMappingMissesManifest() {
        val container = """<container><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""
        // spine points at a manifest href that does not exist in the package (stale export),
        // while the real chapter file sits under a different name.
        val opf = """<package><manifest><item id="c1" href="Text/missing.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="c1"/></spine></package>"""
        val chapter = """<html><head><title>真章节</title></head><body><p>回落扫描到的正文</p></body></html>"""
        val bytes = zipBytes(mapOf(
            "META-INF/container.xml" to container,
            "OEBPS/content.opf" to opf,
            "OEBPS/Text/actual.xhtml" to chapter,
        ))
        val imported = FormatRestore.parseAny(bytes, "stale-spine.epub")!!.single()
        assertTrue(imported.paragraphs.any { it.contains("回落扫描到的正文") })
    }

    @Test fun importsDocxWhenSaxRefusesUndefinedEntity() {
        // An undefined entity makes the platform SAX parser fail the document on device;
        // the regex extraction of w:t must still recover the text.
        val xml = """<?xml version="1.0" encoding="UTF-8"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:r><w:t>甲&undefined;乙</w:t></w:r></w:p><w:p><w:r><w:t>第二段</w:t></w:r></w:p></w:body></w:document>"""
        val bytes = zipBytes(mapOf("./word/document.xml" to xml))
        val imported = FormatRestore.parseAny(bytes, "entity.docx")!!.single()
        assertTrue(imported.paragraphs.any { it.contains("甲") && it.contains("乙") })
        assertTrue(imported.paragraphs.any { it.contains("第二段") })
    }

    @Test fun extensionFallbackClassifiesWhenZipSniffingIsEmpty() {
        // A file whose bytes are not walkable as a zip still classifies by extension, so the
        // typed parser (not the backup path) reports the failure.
        assertEquals(FormatRestore.ImportKind.EPUB, FormatRestore.classify(byteArrayOf(1, 2, 3, 4), "mystery.epub"))
        assertEquals(FormatRestore.ImportKind.DOCX, FormatRestore.classify(byteArrayOf(1, 2, 3, 4), "mystery.docx"))
        val parseError = importFailure { FormatRestore.parseTyped(byteArrayOf(1, 2, 3, 4), "mystery.epub") }
        assertEquals(FormatRestore.ImportErrorKind.PARSE, parseError.kind)
    }

    @Test fun parseTypedSeparatesUnsupportedAndParseFailures() {
        val legacy = importFailure { FormatRestore.parseTyped("not really a doc".toByteArray(Charsets.UTF_8), "old.doc") }
        assertEquals(FormatRestore.ImportErrorKind.UNSUPPORTED, legacy.kind)

        val containerOnly = zipBytes(mapOf(
            "META-INF/container.xml" to """<container><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>""",
        ))
        val broken = importFailure { FormatRestore.parseTyped(containerOnly, "broken.epub") }
        assertEquals(FormatRestore.ImportErrorKind.PARSE, broken.kind)
    }

    @Test fun pickerMimeTypesCoverOtherAppVariants() {
        val types = FormatRestore.IMPORT_MIME_TYPES.toList()
        assertTrue(types.contains("application/epub+zip"))
        assertTrue(types.contains("application/x-epub+zip"))
        assertTrue(types.contains("application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
        assertTrue(types.contains("application/msword"))
        assertTrue(types.contains("text/plain"))
        assertTrue(types.contains("text/markdown"))
        assertTrue(types.contains("*/*"))
        assertFalse(types.isEmpty())
    }

    @Test fun importsDocxTableAsPlaceholderParagraphInOrder() {
        val xml = """<?xml version="1.0" encoding="UTF-8"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""" +
            """<w:p><w:r><w:t>Before</w:t></w:r></w:p>""" +
            """<w:tbl><w:tblPr><w:tblW w:w="0"/></w:tblPr>""" +
            """<w:tr><w:tc><w:p><w:r><w:t>Alpha</w:t></w:r></w:p><w:p><w:r><w:t>Line2</w:t></w:r></w:p></w:tc>""" +
            """<w:tc><w:p><w:r><w:t>Beta</w:t></w:r></w:p></w:tc></w:tr>""" +
            """<w:tr><w:tc><w:p><w:r><w:t>Gamma</w:t></w:r></w:p></w:tc><w:tc><w:p/></w:tc></w:tr></w:tbl>""" +
            """<w:p><w:r><w:t>After</w:t></w:r></w:p></w:body></w:document>"""
        val bytes = zipBytes(mapOf("word/document.xml" to xml))
        val imported = FormatRestore.parseAny(bytes, "table.docx")!!.single()
        assertEquals(3, imported.paragraphs.size)
        assertEquals("Before", imported.paragraphs[0])
        assertEquals("After", imported.paragraphs[2])
        val placeholder = imported.paragraphs[1]
        assertTrue(placeholder.startsWith(EpubCodec.TABLE_PREFIX))
        assertFalse(placeholder.contains('|'))
        // ASCII cell text survives url-encoding verbatim; both cell paragraphs are present.
        assertTrue(placeholder.contains("Alpha"))
        assertTrue(placeholder.contains("Line2"))
        assertTrue(placeholder.contains("Beta"))
        assertTrue(placeholder.contains("Gamma"))
        assertNotNull(NoteTableData.decode(placeholder.removePrefix(EpubCodec.TABLE_PREFIX)))
    }

    @Test fun importsDocxTableThroughRegexFallback() {
        // Undefined entity refuses SAX, so the regex path must build the same placeholder.
        val xml = """<?xml version="1.0" encoding="UTF-8"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""" +
            """<w:p><w:r><w:t>Head&undefined;</w:t></w:r></w:p>""" +
            """<w:tbl><w:tr><w:tc><w:p><w:r><w:t>CellOne</w:t></w:r></w:p></w:tc>""" +
            """<w:tc><w:p><w:r><w:t>CellTwo</w:t></w:r></w:p></w:tc></w:tr></w:tbl>""" +
            """</w:body></w:document>"""
        val bytes = zipBytes(mapOf("word/document.xml" to xml))
        val imported = FormatRestore.parseAny(bytes, "table-fallback.docx")!!.single()
        val placeholder = imported.paragraphs.single { it.startsWith(EpubCodec.TABLE_PREFIX) }
        assertTrue(placeholder.contains("CellOne"))
        assertTrue(placeholder.contains("CellTwo"))
        assertNotNull(NoteTableData.decode(placeholder.removePrefix(EpubCodec.TABLE_PREFIX)))
    }

    @Test fun importsEpubTableAsPlaceholderParagraphInOrder() {
        val container = """<container><rootfiles><rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/></rootfiles></container>"""
        val opf = """<package><manifest><item id="c1" href="chapter1.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="c1"/></spine></package>"""
        val chapter = """<html><head><title>Table Chapter</title></head><body><p>Before</p>""" +
            """<table><caption>CapText</caption><thead><tr><th>HeadA</th><th>HeadB</th></tr></thead>""" +
            """<tbody><tr><td><p>Para1</p><p>Para2</p></td><td>Plain</td></tr></tbody></table>""" +
            """<p>After</p></body></html>"""
        val bytes = zipBytes(mapOf(
            "META-INF/container.xml" to container,
            "OEBPS/content.opf" to opf,
            "OEBPS/chapter1.xhtml" to chapter,
        ))
        val imported = FormatRestore.parseAny(bytes, "table.epub")!!.single()
        assertEquals(listOf("Before", "CapText"), imported.paragraphs.take(2))
        assertEquals("After", imported.paragraphs.last())
        val placeholder = imported.paragraphs.single { it.startsWith(EpubCodec.TABLE_PREFIX) }
        assertTrue(placeholder.contains("HeadA"))
        assertTrue(placeholder.contains("Para1"))
        assertTrue(placeholder.contains("Para2"))
        assertTrue(placeholder.contains("Plain"))
        assertNotNull(NoteTableData.decode(placeholder.removePrefix(EpubCodec.TABLE_PREFIX)))
    }

    @Test fun emptyImportedTablesAreSkippedAndNestedTablesFlatten() {
        val xml = """<?xml version="1.0" encoding="UTF-8"?><w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>""" +
            """<w:tbl><w:tr><w:tc><w:p/></w:tc><w:tc><w:p><w:r><w:t> </w:t></w:r></w:p></w:tc></w:tr></w:tbl>""" +
            """<w:tbl><w:tr><w:tc><w:p><w:r><w:t>Outer</w:t></w:r></w:p>""" +
            """<w:tbl><w:tr><w:tc><w:p><w:r><w:t>Inner</w:t></w:r></w:p></w:tc></w:tr></w:tbl>""" +
            """</w:tc></w:tr></w:tbl><w:p><w:r><w:t>Tail</w:t></w:r></w:p></w:body></w:document>"""
        val bytes = zipBytes(mapOf("word/document.xml" to xml))
        val imported = FormatRestore.parseAny(bytes, "nested.docx")!!.single()
        val placeholders = imported.paragraphs.filter { it.startsWith(EpubCodec.TABLE_PREFIX) }
        assertEquals(1, placeholders.size)
        assertTrue(placeholders.single().contains("Outer"))
        assertTrue(placeholders.single().contains("Inner"))
        assertEquals("Tail", imported.paragraphs.last())
    }

    private fun importFailure(block: () -> Unit): FormatRestore.ImportException {
        try {
            block()
        } catch (e: FormatRestore.ImportException) {
            return e
        }
        error("expected ImportException")
    }

    private fun zipBytes(entries: Map<String, Any>): ByteArray = ByteArrayOutputStream().also { output ->
        ZipOutputStream(output).use { zip ->
            for ((name, value) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(when (value) {
                    is ByteArray -> value
                    is String -> value.toByteArray(Charsets.UTF_8)
                    else -> error("unsupported test entry")
                })
                zip.closeEntry()
            }
        }
    }.toByteArray()

    @Test fun rejectsInvalidUtf8OrBinaryRatherThanCreatingGibberish() {
        assertNull(FormatRestore.parseAny(byteArrayOf(0, 1, 0, 2), "broken.txt"))
        assertNull(FormatRestore.parseAny(byteArrayOf(0xC3.toByte(), 0x28), "broken.txt"))
    }
}
