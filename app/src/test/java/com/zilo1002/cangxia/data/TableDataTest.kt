package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 插入表格 core: grid ops keep spans consistent; codec round-trips through an attachment extra. */
class TableDataTest {

    private fun texts(t: NoteTableData): List<List<String?>> =
        t.cells.map { row -> row.map { it?.text } }

    @Test
    fun emptyDefaultsToThreeByThree() {
        val t = NoteTableData.empty()
        assertEquals(3, t.rows)
        assertEquals(3, t.cols)
        assertTrue(t.cells.all { row -> row.all { it != null && it.text.isEmpty() } })
    }

    @Test
    fun fromRowsPadsRaggedImportRows() {
        val t = NoteTableData.fromRows(listOf(listOf("a", "b", "c"), listOf("d")))
        assertEquals(2, t.rows)
        assertEquals(3, t.cols)
        assertEquals(listOf(listOf("a", "b", "c"), listOf("d", "", "")), texts(t))
        assertEquals(3, NoteTableData.fromRows(emptyList()).rows)
    }

    @Test
    fun insertRowAboveAndBelowSelected() {
        val t = NoteTableData.fromRows(listOf(listOf("a"), listOf("b")))
        assertEquals(listOf(listOf("a"), listOf(""), listOf("b")), texts(t.insertRowBelow(0, 0)))
        assertEquals(listOf(listOf("a"), listOf(""), listOf("b")), texts(t.insertRowAbove(1, 0)))
    }

    @Test
    fun insertColLeftAndRightSelected() {
        val t = NoteTableData.fromRows(listOf(listOf("a", "b")))
        assertEquals(listOf(listOf("a", "", "b")), texts(t.insertColRight(0, 0)))
        assertEquals(listOf(listOf("a", "", "b")), texts(t.insertColLeft(0, 1)))
    }

    @Test
    fun deleteRowAndColGuardTheLastOne() {
        val t = NoteTableData.fromRows(listOf(listOf("a", "b"), listOf("c", "d")))
        assertEquals(listOf(listOf("c", "d")), texts(t.deleteRow(0, 0)))
        assertEquals(listOf(listOf("b"), listOf("d")), texts(t.deleteCol(0, 0)))
        val single = NoteTableData.fromRows(listOf(listOf("only")))
        assertEquals(single, single.deleteRow(0, 0))
        assertEquals(single, single.deleteCol(0, 0))
    }

    @Test
    fun splitSingleCellAddsAColumnAndWidensOtherRows() {
        val t = NoteTableData.fromRows(listOf(listOf("a", "b"), listOf("c", "d")))
            .setCellFill(0, 0, "#F6E7C8")
            .splitCell(0, 0)
        assertEquals(3, t.cols)
        assertEquals("a", t.cellAt(0, 0)?.text)
        assertEquals("", t.cellAt(0, 1)?.text)
        assertEquals("#F6E7C8", t.cellAt(0, 1)?.fillColorHex)
        assertEquals("b", t.cellAt(0, 2)?.text)
        // The row below keeps its widths: c now spans the split column too.
        assertEquals(2, t.cellAt(1, 0)?.colSpan)
        assertNull(t.cellAt(1, 1))
        assertEquals("d", t.cellAt(1, 2)?.text)
    }

    @Test
    fun splitSpannedCellDividesTheSpan() {
        val spanned = NoteTableData(
            rows = 1, cols = 4,
            cells = listOf(listOf(NoteTableCell("wide", colSpan = 4), null, null, null)),
        ).splitCell(0, 2)
        assertEquals(4, spanned.cols)
        assertEquals(2, spanned.cellAt(0, 0)?.colSpan)
        assertEquals(2, spanned.cellAt(0, 2)?.colSpan)
        assertEquals("", spanned.cellAt(0, 2)?.text)
    }

    @Test
    fun insertRowInsideRowSpanExtendsTheSpan() {
        val t = NoteTableData(
            rows = 2, cols = 2,
            cells = listOf(
                listOf(NoteTableCell("tall", rowSpan = 2), NoteTableCell("a")),
                listOf(null, NoteTableCell("b")),
            ),
        ).insertRowBelow(0, 1)
        assertEquals(3, t.rows)
        assertEquals(3, t.cellAt(0, 0)?.rowSpan)
        assertNull(t.cellAt(1, 0))
        assertEquals("", t.cellAt(1, 1)?.text)
        assertEquals("b", t.cellAt(2, 1)?.text)
    }

    @Test
    fun deleteAnchorRowKeepsSpanningCellContent() {
        val t = NoteTableData(
            rows = 2, cols = 2,
            cells = listOf(
                listOf(NoteTableCell("tall", rowSpan = 2), NoteTableCell("a")),
                listOf(null, NoteTableCell("b")),
            ),
        ).deleteRow(0, 0)
        assertEquals(1, t.rows)
        assertEquals("tall", t.cellAt(0, 0)?.text)
        assertEquals(1, t.cellAt(0, 0)?.rowSpan)
        assertEquals("b", t.cellAt(0, 1)?.text)
    }

    @Test
    fun setTextFillAndBorder() {
        val t = NoteTableData.empty(2, 2)
            .setCellText(1, 1, "hello")
            .setCellFill(1, 1, "#d4e4f7")
            .setCellFill(0, 0, "not-a-colour")
            .setBorder(style = TableBorderStyle.DASHED, widthDp = 2.2f, colorHex = "#a63d40")
        assertEquals("hello", t.cellAt(1, 1)?.text)
        assertEquals("#D4E4F7", t.cellAt(1, 1)?.fillColorHex)
        assertNull(t.cellAt(0, 0)?.fillColorHex)
        assertEquals(TableBorderStyle.DASHED, t.borderStyle)
        assertEquals(2f, t.borderWidthDp, 0f)
        assertEquals("#A63D40", t.borderColorHex)
        assertNull(t.setBorder(clearColor = true).borderColorHex)
        assertNull(t.setCellFill(1, 1, null).cellAt(1, 1)?.fillColorHex)
    }

    @Test
    fun codecRoundTripsAndStaysExtraSafe() {
        val t = NoteTableData.fromRows(listOf(listOf("标题|anchor=x", "b\n第二行"), listOf("c", "d")))
            .setCellFill(0, 1, "#F8D7DA")
            .setBorder(style = TableBorderStyle.DOUBLE, widthDp = 3f, colorHex = "#356B57")
            .splitCell(1, 0)
        val encoded = t.encode()
        assertFalse(encoded.contains('|'))
        assertFalse(encoded.contains("|anchor="))
        assertEquals(t, NoteTableData.decode(encoded))
    }

    @Test
    fun decodeIsTolerant() {
        assertNull(NoteTableData.decode(null))
        assertNull(NoteTableData.decode(""))
        assertNull(NoteTableData.decode("not a table"))
        assertNull(NoteTableData.decode("%7Bbroken"))
        val raw = NoteTableData.fromRows(listOf(listOf("x"))).toJson()
        assertEquals("x", NoteTableData.decode(raw)?.cellAt(0, 0)?.text)
        // Unknown border style / width snap back to defaults instead of failing.
        val odd = NoteTableData.decode(
            """{"rows":1,"cols":1,"bs":"wavy","bw":9,"cells":[[{"t":"y"}]]}""",
        )
        assertEquals(TableBorderStyle.SOLID, odd?.borderStyle)
        assertEquals(4f, odd?.borderWidthDp ?: -1f, 0f)
    }

    @Test
    fun rangeFillAndRangeDelete() {
        val t = NoteTableData.fromRows(
            listOf(listOf("a", "b", "c"), listOf("d", "e", "f"), listOf("g", "h", "i")),
        )
        val filled = t.setFillForRange(0, 1, 1, 2, "#D7E8D4")
        assertEquals("#D7E8D4", filled.cellAt(0, 1)?.fillColorHex)
        assertEquals("#D7E8D4", filled.cellAt(1, 2)?.fillColorHex)
        assertNull(filled.cellAt(0, 0)?.fillColorHex)
        assertNull(filled.cellAt(2, 2)?.fillColorHex)
        // Deleting selected rows/cols keeps at least one.
        assertEquals(1, t.deleteRows(0, 2).rows)
        assertEquals(1, t.deleteCols(0, 2).cols)
        val shrunk = t.deleteRows(0, 1).deleteCols(1, 2)
        assertEquals(1, shrunk.rows)
        assertEquals(1, shrunk.cols)
        assertEquals("g", shrunk.cellAt(0, 0)?.text)
        // Selection-edge inserts land outside the selected block.
        assertEquals(4, t.insertRowAtIndex(3).rows)
        assertEquals(4, t.insertColAtIndex(0).cols)
        assertEquals("a", t.insertColAtIndex(0).cellAt(0, 1)?.text)
    }

    @Test
    fun cornerResizeRoundTripsAndOldPayloadDefaults() {
        val t = NoteTableData.fromRows(listOf(listOf("a", "b"))).setSize(0.8f, 1.6f)
        val back = NoteTableData.decode(t.encode())
        assertEquals(0.8f, back?.widthFraction ?: -1f, 0.0001f)
        assertEquals(1.6f, back?.rowHeightScale ?: -1f, 0.0001f)
        assertEquals(t, back)
        // Payloads from before the corner handle: no wf/rhs keys.
        val old = NoteTableData.decode(
            """{"rows":1,"cols":1,"cells":[[{"t":"x"}]]}""",
        )
        assertEquals(NoteTableData.DEFAULT_WIDTH_FRACTION, old?.widthFraction ?: -1f, 0f)
        assertEquals(1f, old?.rowHeightScale ?: -1f, 0f)
        // Clamps: width 25%..100%, row height 0.6x..2.5x, also on decode.
        val clamped = t.setSize(0.05f, 9f)
        assertEquals(NoteTableData.MIN_WIDTH_FRACTION, clamped.widthFraction, 0f)
        assertEquals(NoteTableData.MAX_ROW_HEIGHT_SCALE, clamped.rowHeightScale, 0f)
        val wide = NoteTableData.decode(
            """{"rows":1,"cols":1,"wf":3,"rhs":0.1,"cells":[[{"t":"x"}]]}""",
        )
        assertEquals(1f, wide?.widthFraction ?: -1f, 0f)
        assertEquals(NoteTableData.MIN_ROW_HEIGHT_SCALE, wide?.rowHeightScale ?: -1f, 0f)
        // Resize survives grid ops (rebuild copies the fields).
        assertEquals(0.8f, t.insertRowAtIndex(1).widthFraction, 0f)
    }
}
