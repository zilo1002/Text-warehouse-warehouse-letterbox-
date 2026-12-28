package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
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
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TableBlockView(
    data: NoteTableData,
    editable: Boolean,
    textColor: Color,
    onChange: (NoteTableData) -> Unit,
    onDelete: () -> Unit,
    onLayerChange: (Int) -> Unit,
) {
    // Selection is a rectangle (start..end, either corner order). It lives in plain
    // remember state keyed by nothing, so it survives onChange handing back a new
    // NoteTableData identity after every operation; coordinates are clamped to the
    // current grid when read.
    var selStart by remember { mutableStateOf(0 to 0) }
    var selEnd by remember { mutableStateOf(0 to 0) }
    var panelOpen by remember { mutableStateOf(true) }
    var editing by remember { mutableStateOf(false) }
    var lastTapAt by remember { mutableStateOf(0L) }
    var lastTapCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // Rendered cell bounds in grid coordinates, for tap / long-press-drag hit testing.
    val cellRects = remember { mutableStateMapOf<Pair<Int, Int>, Rect>() }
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
    val currentSelection by rememberUpdatedState(selStart to selEnd)
    fun hitCell(point: Offset): Pair<Int, Int>? =
        cellRects.entries.firstOrNull {
            it.key.first in 0 until currentData.rows && it.key.second in 0 until currentData.cols &&
                it.value.contains(point)
        }?.key

    Column(Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .onGloballyPositioned { gridCoords = it }
                .then(
                    if (!editable) Modifier
                    else Modifier
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val hit = hitCell(offset) ?: return@detectTapGestures
                                val anchor = currentData.anchorOf(hit.first, hit.second) ?: hit
                                val now = System.currentTimeMillis()
                                val (curStart, curEnd) = currentSelection
                                if (anchor == lastTapCell && now - lastTapAt < 400L && curStart == curEnd) {
                                    editing = true
                                } else {
                                    selStart = hit
                                    selEnd = hit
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
                                    hitCell(offset)?.let { selStart = it; selEnd = it }
                                    panelOpen = true
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    hitCell(change.position)?.let { selEnd = it }
                                },
                            )
                        },
                ),
        ) {
            Column(Modifier.fillMaxWidth()) {
                for (r in 0 until data.rows) {
                    Row(Modifier.fillMaxWidth()) {
                        var c = 0
                        while (c < data.cols) {
                            val anchor = data.anchorOf(r, c)
                            val cell = anchor?.let { data.cellAt(it.first, it.second) }
                            val isAnchorHere = anchor != null && anchor.first == r && anchor.second == c
                            val spanCols = if (isAnchorHere) (cell?.colSpan ?: 1) else 1
                            val fill = tableHexColor(cell?.fillColorHex)
                            val isSelected = editable && anchor != null &&
                                anchor.first + (cell?.rowSpan ?: 1) - 1 >= r1 && anchor.first <= r2 &&
                                anchor.second + (cell?.colSpan ?: 1) - 1 >= c1 && anchor.second <= c2
                            Box(
                                Modifier
                                    .weight(spanCols.toFloat())
                                    .heightIn(min = 38.dp)
                                    .onGloballyPositioned { coords ->
                                        val grid = gridCoords
                                        if (grid != null && grid.isAttached) {
                                            val topLeft = grid.localPositionOf(coords, Offset.Zero)
                                            cellRects[r to c] = Rect(topLeft, androidx.compose.ui.geometry.Size(
                                                coords.size.width.toFloat(), coords.size.height.toFloat(),
                                            ))
                                        }
                                    }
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

        if (editable) {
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
                        fontSize = 14.sp,
                        backgroundForOutline = CangxiaAccentSoft,
                        chosenOutline = CangxiaPalettes.current.outlineColor,
                    )
                }
            }
            if (panelOpen) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = themeMenuSurfaceColor(CangxiaPalettes.current),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CangxiaBorder),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TablePanelLabel(tr(R.string.table_select_hint))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TableChip(tr(R.string.table_edit_cell)) { editing = true }
                            TableChip(tr(R.string.table_insert_row_above)) { onChange(data.insertRowAtIndex(r1)) }
                            TableChip(tr(R.string.table_insert_row_below)) { onChange(data.insertRowAtIndex(r2 + 1)) }
                            TableChip(tr(R.string.table_insert_col_left)) { onChange(data.insertColAtIndex(c1)) }
                            TableChip(tr(R.string.table_insert_col_right)) { onChange(data.insertColAtIndex(c2 + 1)) }
                            TableChip(tr(R.string.table_delete_row), enabled = data.rows > 1) {
                                onChange(data.deleteRows(r1, r2))
                                selStart = r1.coerceAtMost(data.rows - 2).coerceAtLeast(0) to c1
                                selEnd = selStart
                            }
                            TableChip(tr(R.string.table_delete_col), enabled = data.cols > 1) {
                                onChange(data.deleteCols(c1, c2))
                                selStart = r1 to c1.coerceAtMost(data.cols - 2).coerceAtLeast(0)
                                selEnd = selStart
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
        }
    }

    if (editing) {
        var draft by remember(selAnchor, data) { mutableStateOf(data.cellAt(selAnchor.first, selAnchor.second)?.text ?: "") }
        AlertDialog(
            onDismissRequest = { editing = false },
            containerColor = themeMenuSurfaceColor(CangxiaPalettes.current),
            title = { ThemeText(tr(R.string.table_edit_cell), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { ThemeText(tr(R.string.table_cell_hint), color = CangxiaMuted, backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onChange(data.setCellText(selAnchor.first, selAnchor.second, draft))
                    editing = false
                }) { ThemeText(tr(R.string.save), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) {
                    ThemeText(tr(R.string.cancel), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor)
                }
            },
        )
    }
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
