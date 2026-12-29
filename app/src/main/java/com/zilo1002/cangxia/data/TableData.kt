package com.zilo1002.cangxia.data

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Editor table block （插入表格）: a grid of cells with fill colours, row/col spans and a
 * table-level border. Named [NoteTableData] because `TableData` already belongs to the home
 * 表格 view fields (TableFields.kt). Pure JVM (no Android / org.json) so ops and the codec are
 * unit-testable; the codec is hand-rolled JSON, URL-encoded so it can ride in an attachment
 * `extra` semantic part without ever containing '|' or "|anchor=".
 */

enum class TableBorderStyle(val key: String) {
    NONE("none"), SOLID("solid"), DASHED("dashed"), DOTTED("dotted"), DOUBLE("double");

    companion object {
        fun of(key: String?): TableBorderStyle = entries.firstOrNull { it.key == key } ?: SOLID
    }
}

data class NoteTableCell(
    val text: String = "",
    /** "#RRGGBB" / "#AARRGGBB", null = no fill (paper shows through). */
    val fillColorHex: String? = null,
    val rowSpan: Int = 1,
    val colSpan: Int = 1,
)

/**
 * [cells] is the full [rows] x [cols] grid: an anchor cell holds its [NoteTableCell], positions
 * covered by another cell's span are null. Every op returns a normalized copy (spans clamped to
 * the grid, overlaps dropped first-wins, holes filled with empty cells), so the invariant
 * "every position is either an anchor or covered by exactly one anchor" always holds.
 */
data class NoteTableData(
    val rows: Int,
    val cols: Int,
    val cells: List<List<NoteTableCell?>>,
    val borderStyle: TableBorderStyle = TableBorderStyle.SOLID,
    val borderWidthDp: Float = 1f,
    /** Null = follow the theme border colour. */
    val borderColorHex: String? = null,
    /**
     * Table width as a fraction of the note content width, set by dragging the
     * bottom-right corner handle (Jin: 像电脑那样拖动那个点自由选择表格）.
     * Default keeps the beside-writing layout: grid 58%, text column the rest.
     * 1f = full width, following text goes below instead of beside.
     */
    val widthFraction: Float = DEFAULT_WIDTH_FRACTION,
    /** Row-height multiplier from the same corner drag (vertical). 1f = default. */
    val rowHeightScale: Float = 1f,
) {
    /** The anchor cell at (r, c), or null when covered / out of range. */
    fun cellAt(r: Int, c: Int): NoteTableCell? = cells.getOrNull(r)?.getOrNull(c)

    /** Coordinates of the anchor covering (r, c); (r, c) itself when it is an anchor. */
    fun anchorOf(r: Int, c: Int): Pair<Int, Int>? {
        if (r !in 0 until rows || c !in 0 until cols) return null
        if (cellAt(r, c) != null) return r to c
        for (ar in 0..r) for (ac in 0..c) {
            val cell = cellAt(ar, ac) ?: continue
            if (r < ar + cell.rowSpan && c < ac + cell.colSpan) return ar to ac
        }
        return r to c
    }

    // ---- pure ops -------------------------------------------------------

    fun insertRowAbove(selRow: Int, selCol: Int = 0): NoteTableData {
        val (ar, _) = anchorOf(selRow, selCol) ?: return this
        return insertRowAt(ar)
    }

    fun insertRowBelow(selRow: Int, selCol: Int = 0): NoteTableData {
        val (ar, ac) = anchorOf(selRow, selCol) ?: return this
        return insertRowAt(ar + (cellAt(ar, ac)?.rowSpan ?: 1))
    }

    fun insertColLeft(selRow: Int, selCol: Int): NoteTableData {
        val (_, ac) = anchorOf(selRow, selCol) ?: return this
        return insertColAt(ac)
    }

    fun insertColRight(selRow: Int, selCol: Int): NoteTableData {
        val (ar, ac) = anchorOf(selRow, selCol) ?: return this
        return insertColAt(ac + (cellAt(ar, ac)?.colSpan ?: 1))
    }

    /** Deletes the selected cell's anchor row. A spanning cell keeps its content, span shrinks. */
    fun deleteRow(selRow: Int, selCol: Int = 0): NoteTableData {
        if (rows <= 1) return this
        val (d, _) = anchorOf(selRow, selCol) ?: return this
        return deleteRowAt(d)
    }

    /** Deletes every row in [first]..[last], always keeping at least one row. */
    fun deleteRows(first: Int, last: Int): NoteTableData {
        var result = this
        for (d in last.coerceAtMost(rows - 1) downTo first.coerceAtLeast(0)) {
            if (result.rows <= 1) break
            result = result.deleteRowAt(d)
        }
        return result
    }

    private fun deleteRowAt(d: Int): NoteTableData {
        if (rows <= 1 || d !in 0 until rows) return this
        val moved = anchors().mapNotNull { a ->
            when {
                a.r < d -> if (a.r + a.cell.rowSpan > d) a.copy(cell = a.cell.copy(rowSpan = a.cell.rowSpan - 1)) else a
                a.r == d -> if (a.cell.rowSpan > 1) a.copy(cell = a.cell.copy(rowSpan = a.cell.rowSpan - 1)) else null
                else -> a.copy(r = a.r - 1)
            }
        }
        return rebuild(rows - 1, cols, moved)
    }

    fun deleteCol(selRow: Int, selCol: Int): NoteTableData {
        if (cols <= 1) return this
        val (_, d) = anchorOf(selRow, selCol) ?: return this
        return deleteColAt(d)
    }

    /** Deletes every column in [first]..[last], always keeping at least one column. */
    fun deleteCols(first: Int, last: Int): NoteTableData {
        var result = this
        for (d in last.coerceAtMost(cols - 1) downTo first.coerceAtLeast(0)) {
            if (result.cols <= 1) break
            result = result.deleteColAt(d)
        }
        return result
    }

    private fun deleteColAt(d: Int): NoteTableData {
        if (cols <= 1 || d !in 0 until cols) return this
        val moved = anchors().mapNotNull { a ->
            when {
                a.c < d -> if (a.c + a.cell.colSpan > d) a.copy(cell = a.cell.copy(colSpan = a.cell.colSpan - 1)) else a
                a.c == d -> if (a.cell.colSpan > 1) a.copy(cell = a.cell.copy(colSpan = a.cell.colSpan - 1)) else null
                else -> a.copy(c = a.c - 1)
            }
        }
        return rebuild(rows, cols - 1, moved)
    }

    /**
     * Splits the selected cell horizontally into two side-by-side cells. A spanned cell divides
     * its span; a single cell gains a new column (other rows' cells widen to keep their width,
     * like Word). The new right cell is empty and inherits the fill.
     */
    fun splitCell(selRow: Int, selCol: Int): NoteTableData {
        val (ar, ac) = anchorOf(selRow, selCol) ?: return this
        val cell = cellAt(ar, ac) ?: return this
        if (cell.colSpan > 1) {
            val leftSpan = (cell.colSpan / 2).coerceAtLeast(1)
            val moved = anchors().flatMap { a ->
                if (a.r == ar && a.c == ac) listOf(
                    a.copy(cell = cell.copy(colSpan = leftSpan)),
                    Anchor(ar, ac + leftSpan, NoteTableCell(fillColorHex = cell.fillColorHex, rowSpan = cell.rowSpan, colSpan = cell.colSpan - leftSpan)),
                ) else listOf(a)
            }
            return rebuild(rows, cols, moved)
        }
        if (cols >= MAX_COLS) return this
        val moved = anchors().flatMap { a ->
            when {
                a.r == ar && a.c == ac -> listOf(
                    a,
                    Anchor(ar, ac + 1, NoteTableCell(fillColorHex = cell.fillColorHex, rowSpan = cell.rowSpan)),
                )
                a.c > ac -> listOf(a.copy(c = a.c + 1))
                // Cells starting at or crossing the split column in other rows widen by one.
                a.c + a.cell.colSpan > ac -> listOf(a.copy(cell = a.cell.copy(colSpan = a.cell.colSpan + 1)))
                else -> listOf(a)
            }
        }
        return rebuild(rows, cols + 1, moved)
    }

    fun setCellText(selRow: Int, selCol: Int, text: String): NoteTableData =
        updateCell(selRow, selCol) { it.copy(text = text) }

    fun setCellFill(selRow: Int, selCol: Int, fillColorHex: String?): NoteTableData =
        updateCell(selRow, selCol) { it.copy(fillColorHex = normalizeHex(fillColorHex)) }

    /** Fill colour for every anchor cell intersecting the rectangle (multi-cell selection). */
    fun setFillForRange(firstRow: Int, firstCol: Int, lastRow: Int, lastCol: Int, fillColorHex: String?): NoteTableData {
        val hex = normalizeHex(fillColorHex)
        val moved = anchors().map { a ->
            val intersects = a.r + a.cell.rowSpan - 1 >= firstRow && a.r <= lastRow &&
                a.c + a.cell.colSpan - 1 >= firstCol && a.c <= lastCol
            if (intersects) a.copy(cell = a.cell.copy(fillColorHex = hex)) else a
        }
        return rebuild(rows, cols, moved)
    }

    /** Insert a row at an absolute index (selection-edge inserts); spans crossing it grow. */
    fun insertRowAtIndex(index: Int): NoteTableData = insertRowAt(index)

    /** Insert a column at an absolute index (selection-edge inserts); spans crossing it grow. */
    fun insertColAtIndex(index: Int): NoteTableData = insertColAt(index)

    /** Corner-drag resize, clamped: width 25%..100% of content, row height 0.6x..2.5x. */
    fun setSize(widthFraction: Float, rowHeightScale: Float): NoteTableData = copy(
        widthFraction = widthFraction.coerceIn(MIN_WIDTH_FRACTION, MAX_WIDTH_FRACTION),
        rowHeightScale = rowHeightScale.coerceIn(MIN_ROW_HEIGHT_SCALE, MAX_ROW_HEIGHT_SCALE),
    )

    fun setBorder(
        style: TableBorderStyle? = null,
        widthDp: Float? = null,
        colorHex: String? = null,
        clearColor: Boolean = false,
    ): NoteTableData = copy(
        borderStyle = style ?: borderStyle,
        borderWidthDp = widthDp?.let { w -> WIDTH_CHOICES.minByOrNull { kotlin.math.abs(it - w) } ?: borderWidthDp } ?: borderWidthDp,
        borderColorHex = if (clearColor) null else normalizeHex(colorHex) ?: borderColorHex,
    )

    private fun updateCell(selRow: Int, selCol: Int, change: (NoteTableCell) -> NoteTableCell): NoteTableData {
        val (ar, ac) = anchorOf(selRow, selCol) ?: return this
        val moved = anchors().map { a -> if (a.r == ar && a.c == ac) a.copy(cell = change(a.cell)) else a }
        return rebuild(rows, cols, moved)
    }

    private fun insertRowAt(index: Int): NoteTableData {
        if (rows >= MAX_ROWS) return this
        val at = index.coerceIn(0, rows)
        val moved = anchors().map { a ->
            when {
                a.r >= at -> a.copy(r = a.r + 1)
                a.r + a.cell.rowSpan > at -> a.copy(cell = a.cell.copy(rowSpan = a.cell.rowSpan + 1))
                else -> a
            }
        }
        return rebuild(rows + 1, cols, moved)
    }

    private fun insertColAt(index: Int): NoteTableData {
        if (cols >= MAX_COLS) return this
        val at = index.coerceIn(0, cols)
        val moved = anchors().map { a ->
            when {
                a.c >= at -> a.copy(c = a.c + 1)
                a.c + a.cell.colSpan > at -> a.copy(cell = a.cell.copy(colSpan = a.cell.colSpan + 1))
                else -> a
            }
        }
        return rebuild(rows, cols + 1, moved)
    }

    private data class Anchor(val r: Int, val c: Int, val cell: NoteTableCell)

    private fun anchors(): List<Anchor> = buildList {
        for (r in 0 until rows) for (c in 0 until cols) cellAt(r, c)?.let { add(Anchor(r, c, it)) }
    }

    /** Rebuilds the grid from anchors, normalizing spans/overlaps/holes. */
    private fun rebuild(newRows: Int, newCols: Int, anchors: List<Anchor>): NoteTableData {
        val rCount = newRows.coerceIn(1, MAX_ROWS)
        val cCount = newCols.coerceIn(1, MAX_COLS)
        val grid = MutableList(rCount) { MutableList<NoteTableCell?>(cCount) { null } }
        val covered = Array(rCount) { BooleanArray(cCount) }
        for (a in anchors.sortedWith(compareBy({ it.r }, { it.c }))) {
            if (a.r !in 0 until rCount || a.c !in 0 until cCount || covered[a.r][a.c]) continue
            val rs = a.cell.rowSpan.coerceIn(1, rCount - a.r)
            val cs = a.cell.colSpan.coerceIn(1, cCount - a.c)
            grid[a.r][a.c] = a.cell.copy(
                fillColorHex = normalizeHex(a.cell.fillColorHex),
                rowSpan = rs,
                colSpan = cs,
            )
            for (r in a.r until a.r + rs) for (c in a.c until a.c + cs) covered[r][c] = true
        }
        for (r in 0 until rCount) for (c in 0 until cCount) {
            if (!covered[r][c]) grid[r][c] = NoteTableCell()
        }
        return copy(rows = rCount, cols = cCount, cells = grid.map { it.toList() })
    }

    /** Normalized copy of this table (for data built by hand / imports). */
    fun normalized(): NoteTableData = rebuild(rows, cols, anchors())

    // ---- codec ----------------------------------------------------------

    /** URL-encoded JSON: safe as an attachment `extra` semantic part (never contains '|'). */
    fun encode(): String = URLEncoder.encode(toJson(), "UTF-8")

    fun toJson(): String = buildString {
        append("{\"v\":1,\"rows\":").append(rows)
        append(",\"cols\":").append(cols)
        append(",\"bs\":").append(jsonString(borderStyle.key))
        append(",\"bw\":").append(borderWidthDp)
        borderColorHex?.let { append(",\"bc\":").append(jsonString(it)) }
        if (widthFraction != DEFAULT_WIDTH_FRACTION) append(",\"wf\":").append(widthFraction)
        if (rowHeightScale != 1f) append(",\"rhs\":").append(rowHeightScale)
        append(",\"cells\":[")
        cells.forEachIndexed { r, row ->
            if (r > 0) append(',')
            append('[')
            row.forEachIndexed { c, cell ->
                if (c > 0) append(',')
                if (cell == null) append("null") else {
                    append("{\"t\":").append(jsonString(cell.text))
                    cell.fillColorHex?.let { append(",\"f\":").append(jsonString(it)) }
                    if (cell.rowSpan != 1) append(",\"rs\":").append(cell.rowSpan)
                    if (cell.colSpan != 1) append(",\"cs\":").append(cell.colSpan)
                    append('}')
                }
            }
            append(']')
        }
        append("]}")
    }

    companion object {
        const val MAX_ROWS = 100
        const val MAX_COLS = 30
        const val DEFAULT_WIDTH_FRACTION = 0.58f
        const val MIN_WIDTH_FRACTION = 0.25f
        const val MAX_WIDTH_FRACTION = 1f
        const val MIN_ROW_HEIGHT_SCALE = 0.6f
        const val MAX_ROW_HEIGHT_SCALE = 2.5f
        val WIDTH_CHOICES = listOf(0.5f, 1f, 1.5f, 2f, 3f, 4f)

        fun empty(rows: Int = 3, cols: Int = 3): NoteTableData {
            val r = rows.coerceIn(1, MAX_ROWS)
            val c = cols.coerceIn(1, MAX_COLS)
            return NoteTableData(r, c, List(r) { List(c) { NoteTableCell() } })
        }

        /** For imported files: rows of plain cell texts, ragged rows padded with empty cells. */
        fun fromRows(rows: List<List<String>>): NoteTableData {
            val clean = rows.take(MAX_ROWS)
            if (clean.isEmpty()) return empty()
            val cols = clean.maxOf { it.size }.coerceIn(1, MAX_COLS)
            return NoteTableData(
                rows = clean.size,
                cols = cols,
                cells = clean.map { row -> List(cols) { c -> NoteTableCell(text = row.getOrElse(c) { "" }) } },
            )
        }

        /** Tolerant decode of [encode] output (also accepts raw JSON); null when unusable. */
        fun decode(encoded: String?): NoteTableData? {
            val raw = encoded?.trim().orEmpty()
            if (raw.isEmpty()) return null
            val json = if (raw.startsWith("{")) raw else runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrNull() ?: return null
            val root = JsonParser(json).parse() as? Map<*, *> ?: return null
            val rows = (root["rows"] as? Number)?.toInt() ?: return null
            val cols = (root["cols"] as? Number)?.toInt() ?: return null
            if (rows !in 1..MAX_ROWS || cols !in 1..MAX_COLS) return null
            val cellRows = root["cells"] as? List<*> ?: return null
            val grid = List(rows) { r ->
                val row = cellRows.getOrNull(r) as? List<*>
                List(cols) { c ->
                    when (val v = row?.getOrNull(c)) {
                        null -> null
                        is Map<*, *> -> NoteTableCell(
                            text = v["t"] as? String ?: "",
                            fillColorHex = normalizeHex(v["f"] as? String),
                            rowSpan = (v["rs"] as? Number)?.toInt() ?: 1,
                            colSpan = (v["cs"] as? Number)?.toInt() ?: 1,
                        )
                        is String -> NoteTableCell(text = v)
                        else -> NoteTableCell()
                    }
                }
            }
            // A grid of all-null means the payload was not really a table.
            if (grid.all { row -> row.all { it == null } }) return null
            return NoteTableData(
                rows = rows,
                cols = cols,
                cells = grid,
                borderStyle = TableBorderStyle.of(root["bs"] as? String),
                borderWidthDp = (root["bw"] as? Number)?.toFloat() ?: 1f,
                borderColorHex = normalizeHex(root["bc"] as? String),
                // Old payloads have no wf/rhs: defaults (58% beside layout, 1x rows).
                widthFraction = ((root["wf"] as? Number)?.toFloat() ?: DEFAULT_WIDTH_FRACTION)
                    .coerceIn(MIN_WIDTH_FRACTION, MAX_WIDTH_FRACTION),
                rowHeightScale = ((root["rhs"] as? Number)?.toFloat() ?: 1f)
                    .coerceIn(MIN_ROW_HEIGHT_SCALE, MAX_ROW_HEIGHT_SCALE),
            ).normalized().let { it.copy(borderWidthDp = WIDTH_CHOICES.minByOrNull { w -> kotlin.math.abs(w - it.borderWidthDp) } ?: 1f) }
        }

        internal fun normalizeHex(hex: String?): String? {
            val h = hex?.trim()?.uppercase() ?: return null
            return if (h.matches(Regex("#[0-9A-F]{6}")) || h.matches(Regex("#[0-9A-F]{8}"))) h else null
        }

        private fun jsonString(s: String): String = buildString {
            append('"')
            for (ch in s) when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch < ' ') append("\\u%04x".format(ch.code)) else append(ch)
            }
            append('"')
        }
    }
}

/** Minimal JSON reader (objects/arrays/strings/numbers/bool/null); tolerant, returns null on error. */
private class JsonParser(private val s: String) {
    private var i = 0

    fun parse(): Any? = runCatching {
        val v = value()
        ws()
        if (i != s.length) null else v
    }.getOrNull()

    private fun ws() { while (i < s.length && s[i].isWhitespace()) i++ }

    private fun value(): Any? {
        ws()
        if (i >= s.length) error("eof")
        return when (s[i]) {
            '{' -> obj()
            '[' -> arr()
            '"' -> str()
            't' -> { expect("true"); true }
            'f' -> { expect("false"); false }
            'n' -> { expect("null"); null }
            else -> num()
        }
    }

    private fun expect(word: String) {
        if (!s.startsWith(word, i)) error("bad literal")
        i += word.length
    }

    private fun obj(): Map<String, Any?> {
        i++ // {
        val map = mutableMapOf<String, Any?>()
        ws()
        if (i < s.length && s[i] == '}') { i++; return map }
        while (true) {
            ws()
            val key = str()
            ws()
            if (i >= s.length || s[i] != ':') error("expected :")
            i++
            map[key] = value()
            ws()
            if (i >= s.length) error("eof in object")
            when (s[i]) {
                ',' -> i++
                '}' -> { i++; return map }
                else -> error("expected , or }")
            }
        }
    }

    private fun arr(): List<Any?> {
        i++ // [
        val list = mutableListOf<Any?>()
        ws()
        if (i < s.length && s[i] == ']') { i++; return list }
        while (true) {
            list.add(value())
            ws()
            if (i >= s.length) error("eof in array")
            when (s[i]) {
                ',' -> i++
                ']' -> { i++; return list }
                else -> error("expected , or ]")
            }
        }
    }

    private fun str(): String {
        if (i >= s.length || s[i] != '"') error("expected string")
        i++
        val sb = StringBuilder()
        while (i < s.length) {
            when (val ch = s[i++]) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (i >= s.length) error("bad escape")
                    when (val e = s[i++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (i + 4 > s.length) error("bad unicode escape")
                            sb.append(s.substring(i, i + 4).toInt(16).toChar())
                            i += 4
                        }
                        else -> error("bad escape $e")
                    }
                }
                else -> sb.append(ch)
            }
        }
        error("unterminated string")
    }

    private fun num(): Double {
        val start = i
        while (i < s.length && s[i] in "-+0123456789.eE") i++
        if (start == i) error("bad value")
        return s.substring(start, i).toDouble()
    }
}
