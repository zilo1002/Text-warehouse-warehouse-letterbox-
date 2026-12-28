package com.zilo1002.cangxia.ui.preview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.zilo1002.cangxia.data.NoteTableCell
import com.zilo1002.cangxia.data.NoteTableData
import com.zilo1002.cangxia.data.TableBorderStyle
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

private fun gifBytes(magic: String, w: Int, h: Int): ByteArray {
        val head = magic.toByteArray(Charsets.US_ASCII)
        val size = byteArrayOf((w and 0xFF).toByte(), ((w shr 8) and 0xFF).toByte(), (h and 0xFF).toByte(), ((h shr 8) and 0xFF).toByte())
        return head + size + byteArrayOf(0, 0, 0) + byteArrayOf(1, 2, 3)
    }

    @Test
    fun gifSizeReadsTheLogicalScreenSizeAndRejectsNonGifs() {
        assertEquals(320 to 240, DocxExport.gifSize(gifBytes("GIF89a", 320, 240)))
        assertEquals(16 to 16, DocxExport.gifSize(gifBytes("GIF87a", 16, 16)))
        assertNull(DocxExport.gifSize(byteArrayOf(1, 2, 3)))
        assertNull(DocxExport.gifSize(gifBytes("GIF89a", 0, 240)))
        assertNull(DocxExport.gifSize(byteArrayOf(0x89.toByte(), 0x50.toByte()) + ByteArray(20)))
    }

    @Test
    fun gifPicturesEmbedTheOriginalFileAsGif() {
        val gif = gifBytes("GIF89a", 48, 48)
        val gifBlocks = listOf(
            DocxExport.Block.Para("before"),
            DocxExport.Block.Picture(gif, png = false, widthPx = 48, heightPx = 48, gif = true),
        )
        val out = ByteArrayOutputStream()
        DocxExport.write(gifBlocks, out)
        val entries = HashMap<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries[entry.name] = zip.readBytes()
            }
        }
        assertTrue(entries.containsKey("word/media/image1.gif"))
        assertTrue(entries.getValue("word/media/image1.gif").contentEquals(gif))
        assertTrue(String(entries.getValue("[Content_Types].xml"), Charsets.UTF_8).contains("image/gif"))
        assertTrue(DocxExport.documentXml(gifBlocks).contains("r:embed=\"rIdImg1\""))
    }

    @Test
    fun tableExportsAsRealWordTableWithFillBordersAndSpans() {
        val table = NoteTableData(
            rows = 2, cols = 2,
            cells = listOf(
                listOf(NoteTableCell("甲", fillColorHex = "#FFE4B5", colSpan = 2), null),
                listOf(NoteTableCell("乙", rowSpan = 1), NoteTableCell("")),
            ),
            borderStyle = TableBorderStyle.DASHED, borderWidthDp = 2f, borderColorHex = "#356B57",
        )
        val xml = DocxExport.documentXml(listOf(DocxExport.Block.Para("前"), DocxExport.Block.Table(table), DocxExport.Block.Para("后")))
        assertTrue(xml.contains("<w:tbl>"))
        assertTrue(xml.contains("<w:gridSpan w:val=\"2\"/>"))
        assertTrue(xml.contains("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"FFE4B5\"/>"))
        assertTrue(xml.contains("w:val=\"dashed\""))
        assertTrue(xml.contains("w:color=\"356B57\""))
        assertTrue(xml.contains("甲"))
        assertTrue(xml.contains("乙"))
    }

    @Test
    fun emptyTableStillShowsAsBorderedGridEverywhere() {
        val empty = NoteTableData.empty(2, 3)
        val xml = DocxExport.tableXml(empty)
        assertEquals(2, Regex("<w:tr>").findAll(xml).count())
        assertEquals(6, Regex("<w:tc>").findAll(xml).count())
        assertTrue(xml.contains("<w:tblBorders>"))
        val lines = DocxExport.tableTextLines(empty)
        assertEquals(5, lines.size)
        assertTrue(lines.all { it.startsWith("+") || it.startsWith("|") })
        val filled = DocxExport.tableTextLines(NoteTableData.fromRows(listOf(listOf("甲", "b"), listOf("", "乙乙"))))
        assertTrue(filled.any { it.contains("甲") && it.contains("b") })
        assertTrue(filled.any { it.contains("乙乙") })
    }
}
