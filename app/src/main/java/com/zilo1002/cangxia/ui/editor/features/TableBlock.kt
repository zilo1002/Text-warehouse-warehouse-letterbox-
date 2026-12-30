package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.NoteTableData
import com.zilo1002.cangxia.data.TableBorderStyle
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaAccentSoft
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor
import com.zilo1002.cangxia.util.tr

private val TABLE_FILL_SWATCHES = listOf(
    "#F6E7C8", "#F8D7DA", "#FDEBD0", "#D7E8D4", "#D4E4F7", "#E6DCF5", "#E8E8E8", "#C9BBA6",
)
private val TABLE_BORDER_SWATCHES = listOf(
    "#8A7B68", "#1F1E1D", "#B7791F", "#A63D40", "#356B57", "#3E6DA3", "#7A5C9E", "#FFFFFF",
)

internal fun tableHexColor(hex: String?): Color? {
    val h = hex?.trim()?.removePrefix("#") ?: return null
    val v = h.toLongOrNull(16) ?: return null
    return when (h.length) {
        6 -> Color(0xFF000000 or v)
        8 -> Color(v)
        else -> null
    }
}

/**
 * Editor table block. Cell text is note content, so it renders in [textColor] with plain Text
 * (never theme font/colour/outline); the action panel is interface chrome and uses ThemeText.
 * [onLayerChange]: -2 置于底层， -1 下移一层， +1 上移一层， +2 置于顶层 (move among body blocks).
 */
/** Rectangular cell selection (start..end, either corner order), lifted to the editor so the
 *  floating 表格工具 entry and its sheet act on the same selection the grid shows. */
data class TableCellRange(val start: Pair<Int, Int>, val end: Pair<Int, Int>) {
    fun count(rows: Int, cols: Int): Int {
        val r = (maxOf(start.first, end.first).coerceIn(0, rows - 1) - minOf(start.first, end.first).coerceIn(0, rows - 1) + 1)
        val c = (maxOf(start.second, end.second).coerceIn(0, cols - 1) - minOf(start.second, end.second).coerceIn(0, cols - 1) + 1)
        return r * c
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TableBlockView(
    data: NoteTableData,
    editable: Boolean,
    textColor: Color,
    onChange: (NoteTableData) -> Unit,
    onDelete: () -> Unit,
    onLayerChange: (Int) -> Unit,
    /** Controlled selection from the editor (floating tools); null = keep it internal. */
    selection: TableCellRange? = null,
    onSelectionChange: ((TableCellRange) -> Unit)? = null,
    /** Tapped / long-pressed: this table becomes the floating tools' active table. */
    onActivate: () -> Unit = {},
    /** Inline bar+panel under the grid. The editor turns this off: the bar floats under the table. */
    inlineTools: Boolean = true,
    /** This table is the selected one: show the floating 表格工具 bar under the grid. */
    isActive: Boolean = false,
    /** Floating bar tapped: open the full operations panel (editor bottom sheet). */
    onOpenTools: () -> Unit = {},
    onPositioned: (LayoutCoordinates) -> Unit = {},
) {
    // Selection is a rectangle (start..end, either corner order). It lives in plain
    // remember state keyed by nothing, so it survives onChange handing back a new
    // NoteTableData identity after every operation; coordinates are clamped to the
    // current grid when read.
    var internalSelStart by remember { mutableStateOf(0 to 0) }
    var internalSelEnd by remember { mutableStateOf(0 to 0) }
    val selStart = selection?.start ?: internalSelStart
    val selEnd = selection?.end ?: internalSelEnd
    // pointerInput(Unit) below never restarts: always call the latest callbacks.
    val currentActivate by rememberUpdatedState(onActivate)
    val currentSelectionChange by rememberUpdatedState(onSelectionChange)
    fun setSelection(start: Pair<Int, Int>, end: Pair<Int, Int>) {
        internalSelStart = start
        internalSelEnd = end
        currentSelectionChange?.invoke(TableCellRange(start, end))
    }
    var panelOpen by remember { mutableStateOf(true) }
    var editing by remember { mutableStateOf(false) }
    var lastTapAt by remember { mutableStateOf(0L) }
    var lastTapCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // Rendered cell sizes for tap / long-press-drag hit testing. Sizes come from
    // onSizeChanged, which fires on first layout unconditionally. (The old rect
    // map was filled in cell onGloballyPositioned only when the parent grid
    // coordinates were already set; children position before the parent, the
    // callback never re-fired, the map stayed empty and taps never selected.)
    val cellSizes = remember { mutableStateMapOf<Pair<Int, Int>, androidx.compose.ui.unit.IntSize>() }
    // Floating bar Y (px from grid top): stuck directly under the table frame.
    var barOffsetY by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density).toFloat()
    val navBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    var gridCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val r1 = minOf(selStart.first, selEnd.first).coerceIn(0, data.rows - 1)
    val r2 = maxOf(selStart.first, selEnd.first).coerceIn(0, data.rows - 1)
    val c1 = minOf(selStart.second, selEnd.second).coerceIn(0, data.cols - 1)
    val c2 = maxOf(selStart.second, selEnd.second).coerceIn(0, data.cols - 1)
    val selAnchor = data.anchorOf(r1, c1) ?: (r1 to c1)
    val selCell = data.cellAt(selAnchor.first, selAnchor.second)
    val selectedCount = (r2 - r1 + 1) * (c2 - c1 + 1)
    val borderColor = tableHexColor(data.borderColorHex) ?: CangxiaBorder

    val currentData by rememberUpdatedState(data)
    // Selection-handle drag state, captured at drag start: the anchor corner
    // stays fixed and the finger point is start point + accumulated drag, so
    // the handle moving under the finger as the selection grows doesn't skew it.
    var handleAnchor by remember { mutableStateOf(0 to 0) }
    var handleStartX by remember { mutableFloatStateOf(0f) }
    var handleStartY by remember { mutableFloatStateOf(0f) }
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }
    val currentSelection by rememberUpdatedState(selStart to selEnd)
    // Column widths from any row's cells (spans divide evenly), row heights
    // from the tallest cell in the row; fall back to even division.
    fun colWidthPx(c: Int): Float {
        val d = currentData
        val gridW = gridCoords?.size?.width?.toFloat() ?: 0f
        return (0 until d.rows).firstNotNullOfOrNull { r ->
            cellSizes[r to c]?.let { size ->
                val span = d.cellAt(r, c)?.colSpan?.takeIf { d.anchorOf(r, c) == (r to c) } ?: 1
                size.width.toFloat() / span
            }
        } ?: if (d.cols > 0) gridW / d.cols else 0f
    }
    fun rowHeightPx(r: Int): Float {
        val d = currentData
        val gridH = gridCoords?.size?.height?.toFloat() ?: 0f
        return (0 until d.cols).mapNotNull { c -> cellSizes[r to c]?.height?.toFloat() }
            .maxOrNull() ?: if (d.rows > 0) gridH / d.rows else 0f
    }
    fun hitCell(point: Offset): Pair<Int, Int>? {
        val d = currentData
        val gridW = gridCoords?.size?.width?.toFloat() ?: 0f
        val gridH = gridCoords?.size?.height?.toFloat() ?: 0f
        if (gridW <= 0f || gridH <= 0f) return null
        var x = 0f
        var col = d.cols - 1
        for (c in 0 until d.cols) {
            val w = colWidthPx(c)
            if (point.x < x + w || c == d.cols - 1) { col = c; break }
            x += w
        }
        var y = 0f
        var row = d.rows - 1
        for (r in 0 until d.rows) {
            val h = rowHeightPx(r)
            if (point.y < y + h || r == d.rows - 1) { row = r; break }
            y += h
        }
        return row to col
    }
    // Selection rectangle's bottom-right corner in grid px: where Jin's dot sits.
    val selRightPx = (0..c2).sumOf { colWidthPx(it).toDouble() }.toFloat()
    val selBottomPx = (0..r2).sumOf { rowHeightPx(it).toDouble() }.toFloat()
    // pointerInput(Unit) never restarts: read the latest corner through these.
    val currentSelRightPx by rememberUpdatedState(selRightPx)
    val currentSelBottomPx by rememberUpdatedState(selBottomPx)

    Column(Modifier.fillMaxWidth()) {
      Box(Modifier.fillMaxWidth().zIndex(if (isActive) 10f else 0f)) {
        Box(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    gridCoords = coords
                    onPositioned(coords)
                    // Jin: the tools bar sticks directly under the table frame
                    // when the table is selected — always at the grid's bottom
                    // edge, no pinning to the viewport.
                    val target = coords.size.height.toFloat()
                    if (kotlin.math.abs(target - barOffsetY) > 1f) barOffsetY = target
                }
                .then(
                    if (!editable) Modifier
                    else Modifier
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                currentActivate()
                                val hit = hitCell(offset) ?: return@detectTapGestures
                                val anchor = currentData.anchorOf(hit.first, hit.second) ?: hit
                                val now = System.currentTimeMillis()
                                val (curStart, curEnd) = currentSelection
                                if (anchor == lastTapCell && now - lastTapAt < 400L && curStart == curEnd) {
                                    editing = true
                                } else {
                                    setSelection(hit, hit)
                                }
                                lastTapAt = now
                                lastTapCell = anchor
                            }
                        }
                        .pointerInput(Unit) {
                            // Long-press then drag: rectangular multi-cell selection
                            // (plain drag would fight the editor's scroll).
                            detectDragGesturesAfterLongPress(
                                onDragStart = { offset ->
                                    currentActivate()
                                    hitCell(offset)?.let { setSelection(it, it) }
                                    panelOpen = true
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    hitCell(change.position)?.let { setSelection(currentSelection.first, it) }
                                },
                            )
                        },
                ),
        ) {
            Column(Modifier.fillMaxWidth()) {
                for (r in 0 until data.rows) {
                    // Jin: 等宽高 — columns share width by weight, and every cell
                    // in a row stretches to the tallest cell's height so bottoms
                    // line up in a clean grid instead of staggering like steps.
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                        var c = 0
                        while (c < data.cols) {
                            val anchor = data.anchorOf(r, c)
                            val cell = anchor?.let { data.cellAt(it.first, it.second) }
                            val isAnchorHere = anchor != null && anchor.first == r && anchor.second == c
                            val spanCols = if (isAnchorHere) (cell?.colSpan ?: 1) else 1
                            val fill = tableHexColor(cell?.fillColorHex)
                            // Jin: tapping elsewhere/blank deselects — the frame
                            // shows only while this table is the active one.
                            val isSelected = editable && isActive && anchor != null &&
                                anchor.first + (cell?.rowSpan ?: 1) - 1 >= r1 && anchor.first <= r2 &&
                                anchor.second + (cell?.colSpan ?: 1) - 1 >= c1 && anchor.second <= c2
                            Box(
                                Modifier
                                    .weight(spanCols.toFloat())
                                    .fillMaxHeight()
                                    .heightIn(min = (38f * data.rowHeightScale).dp)
                                    .onSizeChanged { cellSizes[r to c] = it }
                                    .then(if (fill != null) Modifier.background(fill) else Modifier)
                                    .drawTableBorders(
                                        style = data.borderStyle,
                                        widthDp = data.borderWidthDp,
                                        color = borderColor,
                                        top = anchor == null || anchor.first == r,
                                        bottom = anchor == null || r == anchor.first + (cell?.rowSpan ?: 1) - 1,
                                        left = anchor == null || anchor.second == c,
                                        right = anchor == null || c + spanCols - 1 == anchor.second + (cell?.colSpan ?: 1) - 1,
                                    )
                                    .then(
                                        if (isSelected) Modifier.background(CangxiaAccent.copy(alpha = .16f))
                                            .border(2.dp, CangxiaAccent)
                                        else Modifier,
                                    )
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                            ) {
                                if (isAnchorHere && cell != null && cell.text.isNotEmpty()) {
                                    Text(cell.text, color = textColor, fontSize = 14.sp, lineHeight = 19.sp)
                                }
                            }
                            c += spanCols
                        }
                    }
                }
            }
        }
        if (editable && isActive) {
            // Floating under the selected table: overlay, pushes nothing down.
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CangxiaAccentSoft,
                border = androidx.compose.foundation.BorderStroke(1.dp, CangxiaAccent),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, barOffsetY.toInt() + with(density) { 6.dp.roundToPx() }) }
                    .clip(RoundedCornerShape(12.dp))
                    .pointerInput(Unit) {
                        // Swallow every event: a tap here must only open the tools
                        // sheet, never reach the text field under the bar.
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                    .clickable { onActivate(); onOpenTools() },
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ThemeText(
                        tr(R.string.table_tools) + "  ·  " + tr(R.string.table_selected_count, selectedCount),
                        color = CangxiaInk,
                        fontSize = 13.sp,
                        backgroundForOutline = CangxiaAccentSoft,
                        chosenOutline = CangxiaPalettes.current.outlineColor,
                    )
                    ThemeText(
                        "▾",
                        color = CangxiaInk,
                        fontSize = 24.sp,
                        backgroundForOutline = CangxiaAccentSoft,
                        chosenOutline = CangxiaPalettes.current.outlineColor,
                    )
                }
            }
        }
        if (editable && isActive) {
            // Excel-style selection handle: dot on the SELECTED rectangle's
            // bottom-right corner (Jin circled it). Dragging it extends the
            // selection — right = more columns, down = more rows — with live
            // highlight and 已选 N 格. It consumes its drag (no editor scroll
            // fight) and activating clears text focus, so no keyboard pops.
            Box(
                Modifier
                    .offset {
                        IntOffset(
                            (selRightPx - with(density) { 18.dp.toPx() }).toInt(),
                            (selBottomPx - with(density) { 18.dp.toPx() }).toInt(),
                        )
                    }
                    .size(36.dp)
                    .zIndex(11f)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = {
                                currentActivate()
                                val (curStart, curEnd) = currentSelection
                                val d = currentData
                                handleAnchor = minOf(curStart.first, curEnd.first).coerceIn(0, d.rows - 1) to
                                    minOf(curStart.second, curEnd.second).coerceIn(0, d.cols - 1)
                                handleStartX = currentSelRightPx
                                handleStartY = currentSelBottomPx
                                dragAccumX = 0f
                                dragAccumY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumX += dragAmount.x
                                dragAccumY += dragAmount.y
                                hitCell(
                                    Offset(handleStartX + dragAccumX, handleStartY + dragAccumY),
                                )?.let { setSelection(handleAnchor, it) }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(CangxiaAccent)
                        .border(2.dp, Color.White, CircleShape),
                )
            }
        }
      }

        if (editable && inlineTools) {
            Spacer(Modifier.height(6.dp))
            // Always-visible entry right under the grid: the tools are never hidden
            // behind "tap a cell first and hope a panel appears".
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CangxiaAccentSoft,
                border = androidx.compose.foundation.BorderStroke(1.dp, CangxiaAccent),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .clickable { panelOpen = !panelOpen },
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ThemeText(
                        tr(R.string.table_tools) + "  ·  " + tr(R.string.table_selected_count, selectedCount),
                        color = CangxiaInk,
                        fontSize = 13.sp,
                        backgroundForOutline = CangxiaAccentSoft,
                        chosenOutline = CangxiaPalettes.current.outlineColor,
                    )
                    ThemeText(
                        if (panelOpen) "▴" else "▾",
                        color = CangxiaInk,
                        fontSize = 24.sp,
                        backgroundForOutline = CangxiaAccentSoft,
                        chosenOutline = CangxiaPalettes.current.outlineColor,
                    )
                }
            }
            if (panelOpen) {
                Spacer(Modifier.height(6.dp))
                TableToolsPanel(
                    data = data,
                    range = TableCellRange(selStart, selEnd),
                    onRangeChange = { setSelection(it.start, it.end) },
                    onChange = onChange,
                    onDelete = onDelete,
                    onLayerChange = onLayerChange,
                    onEditCell = { editing = true },
                )
            }
        }
    }

    if (editing) {
        TableCellEditDialog(data, selAnchor, onChange) { editing = false }
    }

}


/**
 * The full table operations panel: edit cell, insert/delete rows/cols around the selection,
 * split, fill colour (whole selection), border style/width/colour, layer moves, delete table.
 * Rendered inline under the grid or in the editor's floating-tools bottom sheet.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TableToolsPanel(
    data: NoteTableData,
    range: TableCellRange,
    onRangeChange: (TableCellRange) -> Unit,
    onChange: (NoteTableData) -> Unit,
    onDelete: () -> Unit,
    onLayerChange: (Int) -> Unit,
    onEditCell: () -> Unit,
) {
    val r1 = minOf(range.start.first, range.end.first).coerceIn(0, data.rows - 1)
    val r2 = maxOf(range.start.first, range.end.first).coerceIn(0, data.rows - 1)
    val c1 = minOf(range.start.second, range.end.second).coerceIn(0, data.cols - 1)
    val c2 = maxOf(range.start.second, range.end.second).coerceIn(0, data.cols - 1)
    val selAnchor = data.anchorOf(r1, c1) ?: (r1 to c1)
    val selCell = data.cellAt(selAnchor.first, selAnchor.second)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = themeMenuSurfaceColor(CangxiaPalettes.current),
        border = androidx.compose.foundation.BorderStroke(1.dp, CangxiaBorder),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Jin: 功能不用非在一页显示，可以左右切换 — three swipeable pages.
          val pagerState = rememberPagerState(pageCount = { 3 })
          HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
            if (page == 0) {
            TablePanelLabel(tr(R.string.table_select_hint))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TableChip(tr(R.string.table_edit_cell)) { onEditCell() }
                TableChip(tr(R.string.table_insert_row_above)) { onChange(data.insertRowAtIndex(r1)) }
                TableChip(tr(R.string.table_insert_row_below)) { onChange(data.insertRowAtIndex(r2 + 1)) }
                TableChip(tr(R.string.table_insert_col_left)) { onChange(data.insertColAtIndex(c1)) }
                TableChip(tr(R.string.table_insert_col_right)) { onChange(data.insertColAtIndex(c2 + 1)) }
                TableChip(tr(R.string.table_delete_row), enabled = data.rows > 1) {
                    onChange(data.deleteRows(r1, r2))
                    val nr = r1.coerceAtMost(data.rows - 2).coerceAtLeast(0)
                    onRangeChange(TableCellRange(nr to c1, nr to c1))
                }
                TableChip(tr(R.string.table_delete_col), enabled = data.cols > 1) {
                    onChange(data.deleteCols(c1, c2))
                    val nc = c1.coerceAtMost(data.cols - 2).coerceAtLeast(0)
                    onRangeChange(TableCellRange(r1 to nc, r1 to nc))
                }
                TableChip(tr(R.string.table_split_cell)) { onChange(data.splitCell(selAnchor.first, selAnchor.second)) }
            }
            TablePanelLabel(tr(R.string.table_fill_color))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TableChip(tr(R.string.table_fill_none), selected = selCell?.fillColorHex == null) {
                    onChange(data.setFillForRange(r1, c1, r2, c2, null))
                }
                TABLE_FILL_SWATCHES.forEach { hex ->
                    TableSwatch(hex, selected = selCell?.fillColorHex.equals(hex, ignoreCase = true)) {
                        onChange(data.setFillForRange(r1, c1, r2, c2, hex))
                    }
                }
            }
            }
            if (page == 1) {
            TablePanelLabel(tr(R.string.table_border_style))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    TableBorderStyle.NONE to R.string.table_border_none,
                    TableBorderStyle.SOLID to R.string.table_border_solid,
                    TableBorderStyle.DASHED to R.string.table_border_dashed,
                    TableBorderStyle.DOTTED to R.string.table_border_dotted,
                    TableBorderStyle.DOUBLE to R.string.table_border_double,
                ).forEach { (style, label) ->
                    TableChip(tr(label), selected = data.borderStyle == style) {
                        onChange(data.setBorder(style = style))
                    }
                }
            }
            TablePanelLabel(tr(R.string.table_border_width))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                NoteTableData.WIDTH_CHOICES.forEach { w ->
                    TableChip(
                        if (w % 1f == 0f) w.toInt().toString() else w.toString(),
                        selected = data.borderWidthDp == w,
                    ) { onChange(data.setBorder(widthDp = w)) }
                }
            }
            TablePanelLabel(tr(R.string.table_border_color))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TABLE_BORDER_SWATCHES.forEach { hex ->
                    TableSwatch(hex, selected = data.borderColorHex.equals(hex, ignoreCase = true)) {
                        onChange(data.setBorder(colorHex = hex))
                    }
                }
            }
            }
            if (page == 2) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TableChip(tr(R.string.table_layer_up)) { onLayerChange(1) }
                TableChip(tr(R.string.table_layer_down)) { onLayerChange(-1) }
                TableChip(tr(R.string.table_layer_top)) { onLayerChange(2) }
                TableChip(tr(R.string.table_layer_bottom)) { onLayerChange(-2) }
                TableChip(tr(R.string.table_delete), danger = true) { onDelete() }
            }
            }
            }
          }
          Row(
              Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
          ) {
              repeat(3) { i ->
                  Box(
                      Modifier.padding(horizontal = 3.dp).size(if (pagerState.currentPage == i) 8.dp else 6.dp)
                          .clip(CircleShape)
                          .background(if (pagerState.currentPage == i) CangxiaAccent else CangxiaBorder),
                  )
              }
          }
        }
    }
}

/** Edit one cell's text (the selection anchor). */
@Composable
fun TableCellEditDialog(
    data: NoteTableData,
    anchor: Pair<Int, Int>,
    onChange: (NoteTableData) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(anchor, data) { mutableStateOf(data.cellAt(anchor.first, anchor.second)?.text ?: "") }
    val inputFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { inputFocus.requestFocus() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = themeMenuSurfaceColor(CangxiaPalettes.current),
        title = { CleanDialogWindow(); ThemeText(tr(R.string.table_edit_cell), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { ThemeText(tr(R.string.table_cell_hint), color = CangxiaMuted, backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current)) },
                modifier = Modifier.fillMaxWidth().focusRequester(inputFocus),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onChange(data.setCellText(anchor.first, anchor.second, draft))
                onDismiss()
            }) { ThemeText(tr(R.string.save), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                ThemeText(tr(R.string.cancel), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor)
            }
        },
    )
}

@Composable
private fun TablePanelLabel(text: String) {
    ThemeText(
        text,
        color = CangxiaMuted,
        fontSize = 12.sp,
        backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current),
        chosenOutline = CangxiaPalettes.current.outlineColor,
    )
}

@Composable
private fun TableChip(
    label: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = if (selected) CangxiaAccentSoft else Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) CangxiaAccent else CangxiaBorder,
        ),
        modifier = Modifier.clip(RoundedCornerShape(50.dp)).clickable(enabled = enabled, onClick = onClick),
    ) {
        ThemeText(
            label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            color = when {
                !enabled -> CangxiaMuted
                danger -> MaterialTheme.colorScheme.error
                else -> CangxiaInk
            },
            fontSize = 12.sp,
            maxLines = 1,
            softWrap = false,
            backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current),
            chosenOutline = CangxiaPalettes.current.outlineColor,
        )
    }
}

@Composable
private fun TableSwatch(hex: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(tableHexColor(hex) ?: Color.Transparent)
            .border(if (selected) 2.dp else 1.dp, if (selected) CangxiaAccent else CangxiaBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {}
}

/** Draws the requested cell edges in the table border style (dashed/dotted/double included). */
private fun Modifier.drawTableBorders(
    style: TableBorderStyle,
    widthDp: Float,
    color: Color,
    top: Boolean,
    bottom: Boolean,
    left: Boolean,
    right: Boolean,
): Modifier {
    if (style == TableBorderStyle.NONE) return this
    return drawBehind {
        val w = widthDp.dp.toPx().coerceAtLeast(1f)
        val effect = when (style) {
            TableBorderStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))
            TableBorderStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(w, w * 2.2f))
            else -> null
        }
        val cap = if (style == TableBorderStyle.DOTTED) StrokeCap.Round else StrokeCap.Butt
        fun line(from: Offset, to: Offset) =
            drawLine(color, from, to, strokeWidth = w, cap = cap, pathEffect = effect)
        val inset = if (style == TableBorderStyle.DOUBLE) w + 2.dp.toPx() else 0f
        fun edges(off: Float) {
            if (top) line(Offset(0f, off + w / 2), Offset(size.width, off + w / 2))
            if (bottom) line(Offset(0f, size.height - off - w / 2), Offset(size.width, size.height - off - w / 2))
            if (left) line(Offset(off + w / 2, 0f), Offset(off + w / 2, size.height))
            if (right) line(Offset(size.width - off - w / 2, 0f), Offset(size.width - off - w / 2, size.height))
        }
        edges(0f)
        if (style == TableBorderStyle.DOUBLE) edges(inset)
    }
}
