package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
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

    @Test fun rejectsInvalidUtf8OrBinaryRatherThanCreatingGibberish() {
        assertNull(FormatRestore.parseAny(byteArrayOf(0, 1, 0, 2), "broken.txt"))
        assertNull(FormatRestore.parseAny(byteArrayOf(0xC3.toByte(), 0x28), "broken.txt"))
    }
}
