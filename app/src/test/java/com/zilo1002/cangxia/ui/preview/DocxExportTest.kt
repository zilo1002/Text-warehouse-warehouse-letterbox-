package com.zilo1002.cangxia.ui.preview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

/** 2.2.9 导出 Word: a valid package, escaped text, pictures that never straddle a page. */
class DocxExportTest {
    private val blocks = listOf(
        DocxExport.Block.Para("Title & <more>", title = true),
        DocxExport.Block.Para("\u6536\u4FE1\u4EBA\uFF1A\u5C0F\u660E", label = "\u6536\u4FE1\u4EBA", keepNext = true),
        DocxExport.Block.Picture(byteArrayOf(1, 2, 3), png = true, widthPx = 400, heightPx = 300),
        DocxExport.Block.Divider,
        DocxExport.Block.Picture(byteArrayOf(4, 5), png = false, widthPx = 300, heightPx = 900),
        DocxExport.Block.Para("after"),
    )

    @Test
    fun thePackageHasEveryPart() {
        val out = ByteArrayOutputStream()
        DocxExport.write(blocks, out)
        val names = ArrayList<String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip -> while (true) { val e = zip.nextEntry ?: break; names += e.name } }
        assertEquals("[Content_Types].xml", names.first())
        assertTrue(names.containsAll(listOf("_rels/.rels", "word/document.xml", "word/_rels/document.xml.rels", "word/media/image1.png", "word/media/image2.jpeg")))
    }

    @Test
    fun textIsEscapedAndLabelsAreBold() {
        val xml = DocxExport.documentXml(blocks)
        assertTrue(xml.contains("Title &amp; &lt;more&gt;"))
        assertTrue(xml.contains("<w:keepLines/>"))
        assertTrue(xml.contains("<w:keepNext/>"))
        assertTrue(xml.contains("<w:b/><w:sz w:val=\"24\"/><w:szCs w:val=\"24\"/></w:rPr><w:t xml:space=\"preserve\">\u6536\u4FE1\u4EBA\uFF1A</w:t>"))
        assertTrue(xml.contains("r:embed=\"rIdImg2\""))
        assertEquals("ab", DocxExport.xml("a\u0001b"))
    }

    @Test
    fun smallPicturesFitTwoToAPageAndALargeOneStandsAlone() {
        val (w1, h1, large1) = DocxExport.pictureSize(400, 300)
        assertTrue(!large1 && w1 > 0 && h1 > 0)
        val (_, h2, large2) = DocxExport.pictureSize(300, 900)
        assertTrue(large2)
        val (_, hMax, _) = DocxExport.pictureSize(10, 10_000)
        assertTrue(hMax <= 13958L * 635L)
        // The large picture starts a page and the paragraph after it starts the next one.
        val xml = DocxExport.documentXml(blocks)
        assertEquals(2, Regex("<w:pageBreakBefore/>").findAll(xml).count())
        assertTrue(h2 > h1)
    }
}
