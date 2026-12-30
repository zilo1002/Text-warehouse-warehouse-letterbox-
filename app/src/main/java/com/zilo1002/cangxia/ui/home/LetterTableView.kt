package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.Attachment
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.ui.photo.hasPhotoBackground
import com.zilo1002.cangxia.ui.photo.photoBackground
import com.zilo1002.cangxia.ui.photo.cardPhoto
import com.zilo1002.cangxia.ui.photo.rememberCardPhoto
import com.zilo1002.cangxia.ui.photo.rememberPhotoBackdrop
import com.zilo1002.cangxia.ui.photo.PhotoBackdrop
import com.zilo1002.cangxia.ui.photo.PhotoBackdropCache
import com.zilo1002.cangxia.ui.photo.CARD_MAX_PX
import androidx.compose.ui.BiasAlignment
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import com.zilo1002.cangxia.ui.editor.features.rememberFontFamily
import com.zilo1002.cangxia.ui.editor.features.moodEmoji
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.readingCardTextColor
import com.zilo1002.cangxia.ui.theme.cardContentInkOnGround
import com.zilo1002.cangxia.ui.theme.readingCardFontKey
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.opaqueOver
import com.zilo1002.cangxia.ui.theme.themeCardSurfaceColor
import com.zilo1002.cangxia.util.formatDate
import com.zilo1002.cangxia.util.tr
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import com.zilo1002.cangxia.data.TableData
import com.zilo1002.cangxia.data.TableField
import com.zilo1002.cangxia.data.TableFieldStore
import com.zilo1002.cangxia.data.TableFieldType
import com.zilo1002.cangxia.data.TableFields
import com.zilo1002.cangxia.data.TableOption

// ───────────────────────────── 表格 Table ─────────────────────────────

private val DateColumnWidth = 116.dp
private val MoodColumnWidth = 52.dp
private val LengthColumnWidth = 60.dp
private val TagsColumnWidth = 104.dp
private val MinTitleWidth = 150.dp
private val AddColumnWidth = 40.dp
private const val TABLE_THUMB_PX = 96

/** 2.2.7: a column's width by what it holds. */
private fun columnWidth(f: TableField): Dp = when (f.type) {
    null -> when (f.id) {
        TableFields.MOOD -> MoodColumnWidth
        TableFields.TAGS -> TagsColumnWidth
        TableFields.LENGTH -> LengthColumnWidth
        else -> DateColumnWidth
    }
    TableFieldType.TEXT -> 128.dp
    TableFieldType.NUMBER -> 76.dp
    TableFieldType.DATE -> 100.dp
    TableFieldType.SELECT -> 100.dp
    TableFieldType.MULTI -> 136.dp
    TableFieldType.CHECKBOX -> 64.dp
    TableFieldType.RATING -> 92.dp
}

private fun builtInLabelRes(id: String): Int = when (id) {
    TableFields.MOOD -> R.string.table_col_mood
    TableFields.TAGS -> R.string.table_col_tags
    TableFields.LENGTH -> R.string.table_col_length
    TableFields.UPDATED -> R.string.table_col_updated
    else -> R.string.table_col_date
}

internal fun tableFieldLabel(f: TableField): String = f.name.ifEmpty { if (f.builtIn) tr(builtInLabelRes(f.id)) else "" }

private fun typeLabelRes(t: TableFieldType): Int = when (t) {
    TableFieldType.TEXT -> R.string.table_type_text
    TableFieldType.NUMBER -> R.string.table_type_number
    TableFieldType.DATE -> R.string.table_type_date
    TableFieldType.SELECT -> R.string.table_type_select
    TableFieldType.MULTI -> R.string.table_type_multi
    TableFieldType.CHECKBOX -> R.string.table_type_checkbox
    TableFieldType.RATING -> R.string.table_type_rating
}

private fun sortColumnOf(f: TableField): LetterTableColumn? = when (f.id) {
    TableFields.CREATED -> LetterTableColumn.DATE
    TableFields.MOOD -> LetterTableColumn.MOOD
    TableFields.LENGTH -> LetterTableColumn.LENGTH
    else -> null
}

/**
 * 表格: dense rows, 标题 first (fixed), then the columns the writer chose (2.2.7 表格字段): built-in 日期 / 心情 / 标签 /
 * 字数 / 修改时间 and their own fields. Tapping a sortable header sorts by it (again: reverses); long-pressing a header
 * (or tapping one that does not sort) opens its menu; 「+」 at the end adds a field or brings a removed one back.
 * Tapping a field cell edits that letter's value. On a narrow screen the table scrolls sideways.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LetterTable(
    notes: List<Note>,
    selectedIds: Set<Long>,
    searchTerms: List<String>,
    onClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    modifier: Modifier = Modifier,
    /** 2.2.3: a 标签 column, only once the writer has tagged a letter (or added it back by hand). */
    showTags: Boolean = false,
    /** 2.5.2.7: right-swipe on a row sets importance, for every note type. */
    onSetImportance: (Long, Int) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val flow = remember { TableFieldStore.flow(context) }
    val stored by flow.collectAsState()
    val table: TableData = stored ?: TableData(TableFields.defaults())
    var sortColumn by rememberSaveable { mutableStateOf<LetterTableColumn?>(null) }
    var ascending by rememberSaveable { mutableStateOf(false) }
    val lengths = remember(notes) { notes.associate { it.id to noteLength(it) } }
    val rows = remember(notes, sortColumn, ascending, lengths) {
        sortColumn?.let { sortLetterRows(notes, it, ascending, lengthOf = { n -> lengths[n.id] ?: noteLength(n) }) } ?: notes
    }
    val columns = table.fields.filter { !it.hidden && (it.id != TableFields.TAGS || showTags || it.pinned) }
    // 2.5.1.6 表格与卡片同源: 每行垫当前主题的卡片材质填充(实色/毛玻璃/透明,浓度与卡片同一套),
    // 选中再叠强调色; meta 按「行底 over 底图各底色」判定。表头来源与表头文字规则不动。
    val tablePalette = CangxiaPalettes.current
    val rowFill = themeCardSurfaceColor(tablePalette)
    val backdropGrounds = UserTheme.currentBackdropOutlineGrounds()
    var menuFor by remember { mutableStateOf<String?>(null) }
    var addMenu by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<TableField?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<TableField?>(null) }
    var cell by remember { mutableStateOf<Pair<Note, TableField>?>(null) }
    var importanceFor by remember { mutableStateOf<Note?>(null) }
    fun sortBy(c: LetterTableColumn) = nextTableSort(sortColumn, ascending, c).let { (col, a) -> sortColumn = col; ascending = a }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val fixed = columns.fold(0.dp) { acc, f -> acc + columnWidth(f) } + AddColumnWidth + 24.dp
        val tableWidth = maxOf(maxWidth, fixed + MinTitleWidth)
        val titleWidth = tableWidth - fixed
        val hScroll = rememberScrollState()
        Box(Modifier.fillMaxSize().horizontalScroll(hScroll)) {
            LazyColumn(Modifier.width(tableWidth).fillMaxHeight()) {
                stickyHeader(key = "table-header") {
                    Row(
                        Modifier.width(tableWidth).background(CangxiaPaper).padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderCell(tr(R.string.table_col_title), LetterTableColumn.TITLE, sortColumn, ascending, Modifier.width(titleWidth), onSort = { c -> c?.let { sortBy(it) } })
                        for (f in columns) {
                            Box(Modifier.width(columnWidth(f))) {
                                val sortable = sortColumnOf(f)
                                HeaderCell(
                                    tableFieldLabel(f), sortable, sortColumn, ascending, Modifier.fillMaxWidth().padding(end = 6.dp),
                                    onSort = { c -> if (c != null) sortBy(c) else { menuFor = f.id } },
                                    onLongPress = { menuFor = f.id },
                                )
                                DropdownMenu(expanded = menuFor == f.id, onDismissRequest = { menuFor = null },
                                containerColor = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                                tonalElevation = 0.dp,
                    ) {
                                    DropdownMenuItem(text = { ThemeText(tr(R.string.table_edit_field), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = tablePalette.outlineColor) }, onClick = { menuFor = null; editing = f })
                                    DropdownMenuItem(text = { ThemeText(tr(R.string.table_move_left), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = tablePalette.outlineColor) }, enabled = columns.first().id != f.id, onClick = {
                                        menuFor = null; TableFieldStore.updateFields(context) { TableFields.moved(it, f.id, -1) }
                                    })
                                    DropdownMenuItem(text = { ThemeText(tr(R.string.table_move_right), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = tablePalette.outlineColor) }, enabled = columns.last().id != f.id, onClick = {
                                        menuFor = null; TableFieldStore.updateFields(context) { TableFields.moved(it, f.id, 1) }
                                    })
                                    if (f.builtIn) DropdownMenuItem(text = { ThemeText(tr(R.string.table_hide_field), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = tablePalette.outlineColor) }, onClick = {
                                        menuFor = null
                                        if (sortColumnOf(f) == sortColumn) sortColumn = null
                                        TableFieldStore.updateFields(context) { TableFields.visibility(it, f.id, false) }
                                    })
                                    else DropdownMenuItem(text = { ThemeText(tr(R.string.table_delete_field), color = Color(0xFFB3261E), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = tablePalette.outlineColor) }, onClick = { menuFor = null; deleting = f })
                                }
                            }
                        }
                        Box(Modifier.width(AddColumnWidth)) {
                            ThemeText(
                                "+", fontSize = 20.sp, color = CangxiaMuted, textAlign = androidx.compose.ui.text.style.TextAlign.Center, backgroundForOutline = CangxiaPaper, chosenOutline = tablePalette.outlineColor,
                                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
                                    val removed = table.fields.filter { it.hidden || (it.id == TableFields.TAGS && !showTags && !it.pinned) }
                                    if (removed.isEmpty()) creating = true else addMenu = true
                                }.semantics { contentDescription = tr(R.string.table_add_field) }.padding(vertical = 8.dp),
                            )
                            DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false },
                                containerColor = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                                tonalElevation = 0.dp,
                    ) {
                                DropdownMenuItem(text = { ThemeText(tr(R.string.table_new_field), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = tablePalette.outlineColor) }, onClick = { addMenu = false; creating = true })
                                val removed = table.fields.filter { it.hidden || (it.id == TableFields.TAGS && !showTags && !it.pinned) }
                                if (removed.isNotEmpty()) {
                                    ThemeText(tr(R.string.table_removed_fields), style = MaterialTheme.typography.labelSmall, color = CangxiaMuted, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = tablePalette.outlineColor)
                                    for (r in removed) DropdownMenuItem(text = { ThemeText(tableFieldLabel(r), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = tablePalette.outlineColor) }, onClick = {
                                        addMenu = false
                                        TableFieldStore.updateFields(context) { TableFields.visibility(it, r.id, true) }
                                    })
                                }
                            }
                        }
                    }
                    HorizontalDivider(Modifier.width(tableWidth), color = CangxiaBorder)
                }
                items(rows, key = { it.id }) { note ->
                    val selected = note.id in selectedIds
                    val values = table.values[note.id].orEmpty()
                    val rowGrounds = backdropGrounds.map { ground ->
                        val filled = opaqueOver(rowFill, ground)
                        if (selected) opaqueOver(CangxiaAccent.copy(alpha = .18f), filled) else filled
                    }
                    Row(
                        Modifier
                            .width(tableWidth)
                            .background(rowFill)
                            .background(if (selected) CangxiaAccent.copy(alpha = .18f) else Color.Transparent)
                            .importanceSwipe(enabled = !selected) { importanceFor = note }
                            .combinedClickable(onClick = { onClick(note) }, onLongClick = { onLongClick(note) }, role = Role.Button)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val (titlePaper, titlePaperText) = backgroundColors(note.backgroundKey)
                        val (readingFamily, readingWeight) = rememberFontFamily(readingCardFontKey(note.fontFamily))
                        // 2.5.5.2: 表格行底就是主题卡面，标题色按实际行底判定（深底回退到与时间同色的主题墨）。
                        val titleInk = cardContentInkOnGround(note.fontColorHex, titlePaperText, opaqueOver(rowFill, tablePalette.background), tablePalette.ink)
                        val thumb = if (hasPhotoBackground(note.backgroundKey, note.envelopeBackgroundPath)) rememberPhotoBackdrop(note.envelopeBackgroundPath, TABLE_THUMB_PX) else null
                        if (thumb != null) {
                            // 表格 keeps its dense rows: the uploaded background is only a small square before the title.
                            Box(Modifier.size(20.dp).clip(RoundedCornerShape(4.dp)).photoBackground(thumb, Color.Transparent, note.envelopeCropX, note.envelopeCropY))
                            Spacer(Modifier.width(6.dp))
                        }
                        // 2.5.2.7: the five dots ride right after the title; the title gives up their
                        // 61dp (+8dp gap) only when importance is set, so unset rows never shift.
                        val importanceReserve = if (note.importance.coerceIn(0, 5) > 0) 69.dp else 0.dp
                        Text(highlightedTitle(note, searchTerms), Modifier.width((if (thumb != null) titleWidth - 26.dp else titleWidth) - importanceReserve).padding(end = 8.dp), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = readingFamily, fontWeight = readingWeight), color = titleInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        ImportanceDots(note.importance, modifier = Modifier.padding(end = 8.dp))
                        for (f in columns) {
                            val w = Modifier.width(columnWidth(f))
                            when (f.id) {
                                TableFields.CREATED -> ThemeText(formatDate(note.createdAt), w, style = MaterialTheme.typography.bodySmall, color = CangxiaMuted, maxLines = 1, backgroundsForOutline = rowGrounds, chosenOutline = tablePalette.outlineColor)
                                TableFields.UPDATED -> ThemeText(formatDate(note.updatedAt), w, style = MaterialTheme.typography.bodySmall, color = CangxiaMuted, maxLines = 1, backgroundsForOutline = rowGrounds, chosenOutline = tablePalette.outlineColor)
                                TableFields.MOOD -> ThemeText(moodEmoji(note.mood).ifEmpty { "—" }, w, style = MaterialTheme.typography.bodyMedium, color = CangxiaMuted, backgroundsForOutline = rowGrounds, chosenOutline = tablePalette.outlineColor)
                                // Letters without a tag leave the cell blank.
                                TableFields.TAGS -> ThemeText(HomeTagBar.tableCell(note), w.padding(end = 8.dp),
                                    style = MaterialTheme.typography.bodySmall, color = CangxiaMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, backgroundsForOutline = rowGrounds, chosenOutline = tablePalette.outlineColor)
                                TableFields.LENGTH -> ThemeText((lengths[note.id] ?: 0).toString(), w, style = MaterialTheme.typography.bodySmall, color = CangxiaMuted, maxLines = 1, backgroundsForOutline = rowGrounds, chosenOutline = tablePalette.outlineColor)
                                else -> Box(
                                    w.padding(end = 6.dp).combinedClickable(
                                        onClick = {
                                            if (f.type == TableFieldType.CHECKBOX) TableFieldStore.setValue(context, note.id, f.id, if (values[f.id] == "1") "" else "1")
                                            else cell = note to f
                                        },
                                        onLongClick = { onLongClick(note) },
                                    ),
                                ) { FieldCell(f, values[f.id], rowGrounds) }
                            }
                        }
                    }
                    HorizontalDivider(Modifier.width(tableWidth), color = CangxiaBorder.copy(alpha = .6f), thickness = .5.dp)
                }
                item(key = "table-bottom") { Spacer(Modifier.height(88.dp)) }
            }
        }
    }
    if (creating || editing != null) {
        FieldEditorDialog(
            field = editing,
            onDismiss = { creating = false; editing = null },
            onSave = { name, type, options ->
                val current = editing
                val ok = if (current == null) TableFieldStore.updateFields(context) {
                    TableFields.added(it, TableField(TableFields.newId(), name, type, options = options))
                } else TableFieldStore.updateFields(context) { TableFields.edited(it, current.id, name, options) }
                if (ok) { creating = false; editing = null }
            },
        )
    }
    deleting?.let { f ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            text = { CleanDialogWindow(); ThemeText(tr(R.string.table_delete_field_confirm, tableFieldLabel(f)), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = tablePalette.outlineColor) },
            confirmButton = {
                TextButton(onClick = { deleting = null; TableFieldStore.update(context) { TableFields.deleted(it, f.id) } }) {
                    ThemeText(tr(R.string.delete), color = Color(0xFFB3261E), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = tablePalette.outlineColor)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = tablePalette.outlineColor) } },
        )
    }
    importanceFor?.let { note ->
        ImportanceDialog(noteId = note.id, initialImportance = note.importance, onDismiss = { importanceFor = null }, onSave = onSetImportance)
    }
    val openCell = cell
    val cellField = openCell?.let { (_, f0) -> table.fields.firstOrNull { it.id == f0.id } }
    if (openCell != null && cellField != null) {
        val note = openCell.first
        val f = cellField
        CellEditorDialog(
            field = f,
            value = table.values[note.id]?.get(f.id),
            onDismiss = { cell = null },
            onSet = { raw -> TableFieldStore.setValue(context, note.id, f.id, raw); cell = null },
            onEditField = { cell = null; editing = f },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeaderCell(
    label: String,
    column: LetterTableColumn?,
    sortColumn: LetterTableColumn?,
    ascending: Boolean,
    modifier: Modifier,
    onSort: (LetterTableColumn?) -> Unit,
    onLongPress: (() -> Unit)? = null,
) {
    val active = column != null && sortColumn == column
    val arrow = if (!active) "" else if (ascending) " ▲" else " ▼"
    val description = when {
        column == null -> label
        !active -> tr(R.string.table_sort_by, label)
        ascending -> tr(R.string.table_sorted_ascending, label)
        else -> tr(R.string.table_sorted_descending, label)
    }
    ThemeText(
        text = label + arrow,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
        color = if (active) CangxiaInk else CangxiaMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .combinedClickable(role = Role.Button, onClick = { onSort(column) }, onLongClick = onLongPress)
            .semantics { contentDescription = description; heading() }
            .padding(vertical = 12.dp),
        backgroundForOutline = CangxiaPaper,
    )
}

private fun optionColor(o: TableOption): Color = Color(TableFields.OPTION_COLORS[o.color.coerceIn(0, TableFields.OPTION_COLORS.size - 1)])

@Composable
private fun OptionChip(o: TableOption, modifier: Modifier = Modifier) {
    ThemeText(
        o.name, style = MaterialTheme.typography.labelSmall, color = CangxiaInk, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(optionColor(o)).padding(horizontal = 6.dp, vertical = 2.dp),
        backgroundForOutline = optionColor(o),
    )
}

/** A field value as the table shows it. */
@Composable
private fun FieldCell(f: TableField, value: String?, rowGrounds: List<Color> = emptyList()) {
    val style = MaterialTheme.typography.bodySmall
    when (f.type) {
        TableFieldType.SELECT -> f.options.firstOrNull { it.id == value }?.let { OptionChip(it) }
        TableFieldType.MULTI -> {
            val picked = value?.split(',')?.mapNotNull { id -> f.options.firstOrNull { it.id == id } }.orEmpty()
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                picked.take(2).forEach { OptionChip(it, Modifier.widthIn(max = 56.dp)) }
                if (picked.size > 2) ThemeText("+${picked.size - 2}", style = style, color = CangxiaMuted, backgroundsForOutline = rowGrounds)
            }
        }
        TableFieldType.CHECKBOX -> Box(
            Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)).border(1.dp, CangxiaMuted, RoundedCornerShape(3.dp))
                .background(if (value == "1") CangxiaAccentDark else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) { if (value == "1") Text("✓", fontSize = 11.sp, color = CangxiaPaper) }
        TableFieldType.RATING -> {
            val n = value?.toIntOrNull() ?: 0
            Text("★".repeat(n) + "☆".repeat(5 - n), style = style, color = if (n > 0) Color(0xFFC9932E) else CangxiaBorder, maxLines = 1)
        }
        else -> Text(value.orEmpty(), style = style, color = CangxiaInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** 新建字段 / 编辑字段: name, type (new fields only) and the options of 单选 / 多选. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldEditorDialog(field: TableField?, onDismiss: () -> Unit, onSave: (String, TableFieldType?, List<TableOption>) -> Unit) {
    var name by remember { mutableStateOf(field?.name.orEmpty()) }
    var type by remember { mutableStateOf(field?.type ?: TableFieldType.TEXT) }
    var options by remember { mutableStateOf(field?.options.orEmpty()) }
    val builtIn = field?.builtIn == true
    val canSave = builtIn || TableFields.cleanName(name).isNotEmpty()
    val placeholder: (@Composable () -> Unit)? = if (builtIn) { { ThemeText(tableFieldLabel(field!!.copy(name = "")), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) } } else null
    val supporting: (@Composable () -> Unit)? = if (builtIn) { { ThemeText(tr(R.string.table_builtin_name_hint), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) } } else null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { CleanDialogWindow(); ThemeText(tr(if (field == null) R.string.table_new_field else R.string.table_edit_field), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { ThemeText(tr(R.string.table_field_name), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) },
                    placeholder = placeholder,
                    supportingText = supporting,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!builtIn) {
                    Spacer(Modifier.height(12.dp))
                    ThemeText(tr(R.string.table_field_type), style = MaterialTheme.typography.labelMedium, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor)
                    Spacer(Modifier.height(6.dp))
                    if (field == null) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (t in TableFieldType.entries) {
                            val on = t == type
                            ThemeText(
                                tr(typeLabelRes(t)), fontSize = 14.sp, color = if (on) CangxiaPaper else CangxiaInk, backgroundForOutline = if (on) CangxiaAccentDark else MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor,
                                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(if (on) CangxiaAccentDark else Color.Transparent)
                                    .border(1.dp, if (on) CangxiaAccentDark else CangxiaBorder, RoundedCornerShape(16.dp))
                                    .clickable { type = t }.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    } else ThemeText(tr(typeLabelRes(type)), style = MaterialTheme.typography.bodyMedium, color = CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor)
                    if (type.hasOptions) {
                        Spacer(Modifier.height(12.dp))
                        ThemeText(tr(R.string.table_field_options), style = MaterialTheme.typography.labelMedium, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor)
                        options.forEachIndexed { i, o ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                                Box(
                                    Modifier.size(22.dp).clip(CircleShape).background(optionColor(o)).border(1.dp, CangxiaBorder, CircleShape)
                                        .clickable {
                                            options = options.toMutableList().also { it[i] = o.copy(color = (o.color + 1) % TableFields.OPTION_COLORS.size) }
                                        }.semantics { contentDescription = tr(R.string.table_option_color) },
                                )
                                Spacer(Modifier.width(8.dp))
                                OutlinedTextField(
                                    value = o.name,
                                    onValueChange = { v -> options = options.toMutableList().also { it[i] = o.copy(name = v.take(40)) } },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                ThemeText(
                                    "✕", color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor,
                                    modifier = Modifier.clickable { options = options.filterIndexed { j, _ -> j != i } }
                                        .semantics { contentDescription = tr(R.string.table_remove_option) }.padding(10.dp),
                                )
                            }
                        }
                        if (options.size < TableFields.MAX_OPTIONS) TextButton(onClick = {
                            options = options + TableOption(TableFields.newId('o'), tr(R.string.table_option_n, options.size + 1), options.size % TableFields.OPTION_COLORS.size)
                        }) { ThemeText("+ " + tr(R.string.table_add_option), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) }
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = canSave, onClick = { onSave(name, if (field == null) type else field.type, options) }) { ThemeText(tr(R.string.save), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) } },
        dismissButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) } },
    )
}

/** Edits one letter's value of field [field] (all types but 复选框, which toggles in the cell). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CellEditorDialog(field: TableField, value: String?, onDismiss: () -> Unit, onSet: (String) -> Unit, onEditField: () -> Unit) {
    val clear: @Composable () -> Unit = { TextButton(onClick = { onSet("") }) { ThemeText(tr(R.string.table_clear_value), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) } }
    when (field.type) {
        TableFieldType.DATE -> {
            val initial = value?.let { runCatching { java.time.LocalDate.parse(it).atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli() }.getOrNull() }
            val state = rememberDatePickerState(initialSelectedDateMillis = initial ?: System.currentTimeMillis())
            DatePickerDialog(
                onDismissRequest = onDismiss,
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { ms -> onSet(java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString()) } ?: onDismiss()
                    }) { ThemeText(tr(R.string.save), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) }
                },
                dismissButton = { Row { clear(); TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) } } },
            ) { DatePicker(state = state) }
        }
        TableFieldType.TEXT, TableFieldType.NUMBER -> {
            var text by remember { mutableStateOf(value.orEmpty()) }
            val number = field.type == TableFieldType.NUMBER
            val valid = !number || text.isBlank() || TableFields.cleanValue(TableFieldType.NUMBER, text) != null
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { CleanDialogWindow(); ThemeText(tableFieldLabel(field), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) },
                text = {
                    OutlinedTextField(
                        value = text, onValueChange = { text = it.take(TableFields.MAX_TEXT) },
                        singleLine = number, isError = !valid,
                        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = { TextButton(enabled = valid, onClick = { onSet(text) }) { ThemeText(tr(R.string.save), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) } },
                dismissButton = { Row { clear(); TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) } } },
            )
        }
        TableFieldType.SELECT, TableFieldType.MULTI -> {
            val multi = field.type == TableFieldType.MULTI
            var picked by remember { mutableStateOf(value?.split(',')?.filter { it.isNotEmpty() }?.toSet().orEmpty()) }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { CleanDialogWindow(); ThemeText(tableFieldLabel(field), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) },
                text = {
                    Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                        if (field.options.isEmpty()) {
                            ThemeText(tr(R.string.table_no_options), style = MaterialTheme.typography.bodyMedium, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor)
                            TextButton(onClick = onEditField) { ThemeText(tr(R.string.table_edit_field), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) }
                        }
                        for (o in field.options) Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                if (multi) picked = if (o.id in picked) picked - o.id else picked + o.id
                                else onSet(if (o.id in picked) "" else o.id)
                            }.padding(vertical = 4.dp),
                        ) {
                            if (multi) Checkbox(checked = o.id in picked, onCheckedChange = null)
                            else Text(if (o.id in picked) "●" else "○", color = CangxiaAccentDark, modifier = Modifier.padding(horizontal = 12.dp))
                            OptionChip(o)
                        }
                    }
                },
                confirmButton = {
                    if (multi) TextButton(onClick = { onSet(field.options.filter { it.id in picked }.joinToString(",") { it.id }) }) { ThemeText(tr(R.string.save), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) }
                    else TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) }
                },
                dismissButton = { if (multi) Row { clear(); TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) } } else clear() },
            )
        }
        TableFieldType.RATING -> {
            val n = value?.toIntOrNull() ?: 0
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { CleanDialogWindow(); ThemeText(tableFieldLabel(field), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) },
                text = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (i in 1..5) Text(
                            if (i <= n) "★" else "☆", fontSize = 30.sp, color = if (i <= n) Color(0xFFC9932E) else CangxiaMuted,
                            modifier = Modifier.clickable { onSet(i.toString()) }.padding(4.dp),
                        )
                    }
                },
                confirmButton = { TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface, chosenOutline = CangxiaPalettes.current.outlineColor) } },
                dismissButton = clear,
            )
        }
        else -> androidx.compose.runtime.LaunchedEffect(Unit) { onDismiss() }
    }
}
