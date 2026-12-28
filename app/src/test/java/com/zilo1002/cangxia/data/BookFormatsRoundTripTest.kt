package com.zilo1002.cangxia.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 2.5.1.7 epub/pdf restore round-trips (pure JVM codecs).
 * Our own exports must read back title/paragraphs/images/time/tags/warehouse;
 * external PDFs are best-effort (literal Tj strings), never promised beyond that.
 */
class BookFormatsRoundTripTest {

    @Test fun epubRoundTripChineseEnglishImageAndMeta() {
        val img = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 1, 2, 3, 0xFF.toByte(), 0xD9.toByte())
        val bytes = EpubCodec.buildEpub(listOf(
            EpubCodec.ChapterIn(
                title = "第一封信",
                paragraphs = listOf("你好，世界。", "Hello <world> & friends.", EpubCodec.IMG_PREFIX + "img1.png", "末段。"),
                images = listOf("img1.png" to img),
                createdAt = 1_700_000_000_000L,
                tags = "读书,旅行",
                warehousePath = "旅行/日本",
            ),
        ))
        assertTrue(bytes.isNotEmpty())
        val notes = EpubCodec.parseEpub(bytes)
        assertEquals(1, notes.size)
        val note = notes.single()
        assertEquals("第一封信", note.title)
        assertEquals(1_700_000_000_000L, note.createdAt)
        assertEquals("读书,旅行", note.tags)
        assertEquals("旅行/日本", note.warehousePath)
        assertTrue(note.paragraphs.contains("你好，世界。"))
        assertTrue(note.paragraphs.contains("Hello <world> & friends."))
        assertTrue(note.paragraphs.contains("末段。"))
        assertTrue(note.paragraphs.contains(EpubCodec.IMG_PREFIX + "img1.png"))
        assertEquals(1, note.images.size)
        assertEquals("img1.png", note.images.single().first)
        assertArrayEquals(img, note.images.single().second)
    }

    @Test fun epubRoundTripKeepsChapterOrder() {
        val bytes = EpubCodec.buildEpub(listOf(
            EpubCodec.ChapterIn(title = "甲", paragraphs = listOf("一")),
            EpubCodec.ChapterIn(title = "乙", paragraphs = listOf("二")),
            EpubCodec.ChapterIn(title = "丙", paragraphs = listOf("三")),
        ), bookTitle = "合集")
        assertEquals(listOf("甲", "乙", "丙"), EpubCodec.parseEpub(bytes).map { it.title })
    }

    @Test fun pdfRoundTripChineseEnglishAndMeta() {
        val bytes = PdfTextCodec.buildPdf(listOf(
            PdfTextCodec.ChapterIn(
                title = "夜航",
                paragraphs = listOf("短句一行。", "Another short line."),
                createdAt = 1_700_000_100_000L,
                tags = "夜,船",
                warehousePath = "日记",
            ),
        ))
        assertTrue(bytes.toString(Charsets.ISO_8859_1).startsWith("%PDF-"))
        val notes = PdfTextCodec.parsePdf(bytes)
        assertEquals(1, notes.size)
        val note = notes.single()
        assertEquals("夜航", note.title)
        assertEquals(1_700_000_100_000L, note.createdAt)
        assertEquals("夜,船", note.tags)
        assertEquals("日记", note.warehousePath)
        val joined = note.paragraphs.joinToString("") { it.replace("\n", "") }
        assertTrue(joined.contains("短句一行。"))
        assertTrue(joined.contains("Another short line."))
    }

    @Test fun pdfRoundTripKeepsChaptersAndCarriesImageBytes() {
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 9, 8, 7, 0xFF.toByte(), 0xD9.toByte())
        val bytes = PdfTextCodec.buildPdf(
            listOf(
                PdfTextCodec.ChapterIn(title = "甲篇", paragraphs = listOf("正文甲")),
                PdfTextCodec.ChapterIn(title = "乙篇", paragraphs = listOf("正文乙")),
            ),
            imagesPerChapter = listOf(listOf(PdfTextCodec.JpegImage(jpeg, 10, 10)), emptyList()),
        )
        val notes = PdfTextCodec.parsePdf(bytes)
        assertEquals(listOf("甲篇", "乙篇"), notes.map { it.title })
        assertEquals(1, notes[0].images.size)
        assertEquals(0xFF.toByte(), notes[0].images.single().second[0])
        assertEquals(0xD8.toByte(), notes[0].images.single().second[1])
        assertTrue(notes[1].images.isEmpty())
        assertTrue(notes[0].paragraphs.joinToString("").contains("正文甲"))
        assertTrue(notes[1].paragraphs.joinToString("").contains("正文乙"))
    }

    @Test fun externalPdfLiteralTextIsExtractedBestEffort() {
        // A hand-made minimal external PDF: uncompressed stream, literal-string Tj only.
        val content = "BT (Hello external) Tj ET"
        val pdf = "%PDF-1.4\n1 0 obj<</Length ${content.length}>>stream\n$content\nendstream\ntrailer<<>>\n%%EOF"
        val notes = PdfTextCodec.parsePdf(pdf.toByteArray(Charsets.ISO_8859_1))
        assertEquals(1, notes.size)
        assertEquals("Hello external", notes.single().title)
    }

    @Test fun garbageBytesParseToNothingInsteadOfCrashing() {
        assertTrue(PdfTextCodec.parsePdf(byteArrayOf(1, 2, 3, 4)).isEmpty())
        assertTrue(PdfTextCodec.parsePdf(ByteArray(0)).isEmpty())
    }

    @Test fun resolveWarehouseIdMapsPathToExistingWarehouse() {
        val warehouses = listOf(
            Warehouse(id = 1, name = "旅行", parentId = 0),
            Warehouse(id = 2, name = "日本", parentId = 1),
            Warehouse(id = 3, name = "工作", parentId = 0),
        )
        assertEquals(0L, FormatRestore.resolveWarehouseId(warehouses, ""))
        assertEquals(1L, FormatRestore.resolveWarehouseId(warehouses, "旅行"))
        assertEquals(2L, FormatRestore.resolveWarehouseId(warehouses, "旅行/日本"))
        assertEquals(1L, FormatRestore.resolveWarehouseId(warehouses, "旅行/不存在"))
        assertEquals(0L, FormatRestore.resolveWarehouseId(warehouses, "不存在子仓"))
    }

    @Test fun epubTableParagraphExportsAndReimportsAsTable() {
        val table = NoteTableData.fromRows(listOf(listOf("甲", "乙"), listOf("丙", "")))
        val bytes = EpubCodec.buildEpub(listOf(
            EpubCodec.ChapterIn(
                title = "带表格",
                paragraphs = listOf("前文", EpubCodec.TABLE_PREFIX + table.encode(), "后文"),
            ),
        ))
        val notes = EpubCodec.parseEpub(bytes)
        assertEquals(1, notes.size)
        val placeholder = notes.single().paragraphs.single { it.startsWith(EpubCodec.TABLE_PREFIX) }
        val back = NoteTableData.decode(placeholder.removePrefix(EpubCodec.TABLE_PREFIX))
        assertEquals("甲", back?.cellAt(0, 0)?.text)
        assertEquals("乙", back?.cellAt(0, 1)?.text)
        assertEquals("丙", back?.cellAt(1, 0)?.text)
    }
}
