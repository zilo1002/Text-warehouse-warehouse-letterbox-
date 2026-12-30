package com.zilo1002.cangxia.ui.calendar

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText

import com.zilo1002.cangxia.util.trPlural

import com.zilo1002.cangxia.util.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.home.toggleSelectedNote
import com.zilo1002.cangxia.ui.home.selectAllNotes
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.zilo1002.cangxia.ui.CangxiaViewModel
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaAccentSoft
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.util.formatDate
import com.zilo1002.cangxia.util.formatYearMonth
import com.zilo1002.cangxia.util.weekdayHeaders
import java.time.LocalDate
import java.time.YearMonth

/**
 * Calendar view: month grid, today highlighted, tap a date to list
 * that day's letters. Days with letters get a small dot.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(
    viewModel: CangxiaViewModel,
    onNoteClick: (Note) -> Unit,
    onBack: () -> Unit,
) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    val selectedDateState = remember { mutableStateOf(LocalDate.now()) }
    var selectedDate by selectedDateState
    // Stable across recompositions so unchanged day cells can skip recomposing.
    val onDayClick = remember(selectedDateState) { { date: LocalDate -> selectedDateState.value = date } }
    val daysWithNotes by viewModel.daysWithNotes.collectAsState()
    // 1.8.1: one query per picked day (not a new one on every recomposition).
    val dayNotesFlow = remember(selectedDate) { viewModel.notesOnDay(selectedDate) }
    val dayNotesRaw by dayNotesFlow.collectAsState(initial = emptyList())
    // 2.2.9 笔记连线密码: a locked letter shows its title and a lock, never its text.
    val dayNotes = remember(dayNotesRaw) { dayNotesRaw.map { com.zilo1002.cangxia.data.NoteLock.masked(it, tr(R.string.note_locked_preview)) } }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    // 2.2.6: the system back key / gesture leaves selection first (clears it, stays on the calendar).
    androidx.activity.compose.BackHandler(enabled = selectionMode) { selectionMode = false; selectedIds = emptySet() }
    var confirmDelete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { CleanDialogWindow(); ThemeText(tr(R.string.delete_selection_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = { ThemeText(trPlural(R.plurals.delete_selection_body, selectedIds.size), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        confirmButton = { androidx.compose.material3.TextButton(onClick = {
            val ids = selectedIds.toList(); confirmDelete = false
            scope.launch { val moved = ids.count { runCatching { viewModel.deleteNote(it) }.getOrDefault(false) }; selectedIds = emptySet(); selectionMode = false
                Toast.makeText(context, trPlural(R.plurals.deleted_n_letters, moved), Toast.LENGTH_SHORT).show() }
        }) { ThemeText(tr(R.string.delete), color = MaterialTheme.colorScheme.error, backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmDelete = false }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )

    val today = LocalDate.now()
    // Memoized month grid (at most 6 weeks x 7 = 42 cells, Monday-first): each cell's date,
    // today flag and has-notes lookup (incl. the date-string key) are computed once per
    // month / days-with-notes / day change, not per cell on every recomposition.
    // Selection is deliberately not a key: tapping a day only flips two cells' isSelected.
    val weeks = remember(month, daysWithNotes, today) {
        val firstDay = month.atDay(1)
        // Monday-first grid: Monday = 1 … Sunday = 7.
        val leadingBlanks = (firstDay.dayOfWeek.value - 1) % 7
        val daysInMonth = month.lengthOfMonth()
        val cells = List(leadingBlanks + daysInMonth) { index ->
            val dayNumber = index - leadingBlanks + 1
            if (dayNumber in 1..daysInMonth) {
                val date = month.atDay(dayNumber)
                CalendarCell(dayNumber, date, isToday = date == today, hasNotes = daysWithNotes.contains(date.toString()))
            } else null
        }
        // Pad a short final week to 7 cells, as before.
        cells.chunked(7).map { week -> if (week.size == 7) week else week + List(7 - week.size) { null } }
    }
    val weekdayHeaderTexts = remember(java.util.Locale.getDefault()) { weekdayHeaders(java.util.Locale.getDefault()) }
    val monthTitle = remember(month, java.util.Locale.getDefault()) { formatYearMonth(month.year, month.monthValue) }
    val selectedDateTitle = remember(selectedDate, java.util.Locale.getDefault(), java.time.ZoneId.systemDefault()) {
        formatDate(selectedDate.atStartOfDay().atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())
    }
    // Day-list filtering for the select-all toggle, computed once per list/selection change
    // instead of twice (click handler + label) on every recomposition.
    val allDayNotesSelected = remember(dayNotes, selectedIds) {
        dayNotes.isNotEmpty() && dayNotes.all { it.id in selectedIds }
    }

    Scaffold(
        containerColor = CangxiaBackground,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 2.2.6: while selecting, the top-left button is ✘ (leave selection, stay on the calendar).
                if (selectionMode) IconButton(onClick = { selectionMode = false; selectedIds = emptySet() }) {
                    Icon(Icons.Default.Close, contentDescription = tr(R.string.exit_selection), tint = CangxiaInk)
                } else IconButton(onClick = onBack) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = CangxiaInk,
                    )
                }
                ThemeText(
                    text = if (selectionMode) trPlural(R.plurals.selected_count, selectedIds.size) else stringResource(R.string.calendar_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = CangxiaInk,
                    modifier = Modifier.weight(1f),
                    maxLines = if (selectionMode) 1 else Int.MAX_VALUE,
                    softWrap = !selectionMode,
                backgroundForOutline = CangxiaBackground,)
                if (selectionMode) {
                    androidx.compose.material3.TextButton(onClick = {
                        selectedIds = if (allDayNotesSelected) emptySet() else selectAllNotes(dayNotes.map { it.id })
                    }) { ThemeText(if (allDayNotesSelected) tr(R.string.deselect_all) else tr(R.string.select_all), backgroundForOutline = CangxiaBackground) }
                    IconButton(onClick = { if (selectedIds.isNotEmpty()) confirmDelete = true }) { Icon(Icons.Default.Delete, tr(R.string.delete_selected), tint = MaterialTheme.colorScheme.error) }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .readableWidth()
                .padding(horizontal = 16.dp),
        ) {
            item(key = "calendar-header") {
                // Month switcher.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { month = month.minusMonths(1) }) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = stringResource(R.string.prev_month),
                            tint = CangxiaInk,
                        )
                    }
                    ThemeText(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = CangxiaInk,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                    backgroundForOutline = CangxiaBackground,)
                    IconButton(onClick = { month = month.plusMonths(1) }) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = stringResource(R.string.next_month),
                            tint = CangxiaInk,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                // Weekday header.
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdayHeaderTexts.forEach { day ->
                        ThemeText(
                            text = day,
                            style = MaterialTheme.typography.labelMedium,
                            color = CangxiaMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        backgroundForOutline = CangxiaBackground,)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                // Day grid: precomputed cells; a cell recomposes only when its own
                // model/selection changes (see CalendarDayCell).
                Column {
                    weeks.forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { cell ->
                                CalendarDayCell(
                                    cell = cell,
                                    isSelected = cell != null && cell.date == selectedDate,
                                    onDayClick = onDayClick,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                ThemeText(
                    text = selectedDateTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = CangxiaInk,
                backgroundForOutline = CangxiaBackground,)
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (dayNotes.isEmpty()) {
                item(key = "calendar-empty") {
                    ThemeText(
                        text = stringResource(R.string.calendar_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = CangxiaMuted,
                        modifier = Modifier.padding(vertical = 16.dp),
                    backgroundForOutline = CangxiaBackground,)
                }
            } else {
                items(dayNotes, key = { it.id }) { note ->
                    val isNoteSelected = note.id in selectedIds
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CangxiaPaper)
                            .border(if (isNoteSelected) 2.dp else 1.dp, if (isNoteSelected) CangxiaAccent else CangxiaBorder, RoundedCornerShape(12.dp))
                            .combinedClickable(onClick = {
                                if (selectionMode) selectedIds = toggleSelectedNote(selectedIds, note.id) else onNoteClick(note)
                            }, onLongClick = { selectionMode = true; selectedIds = toggleSelectedNote(selectedIds, note.id) })
                            .padding(16.dp),
                    ) {
                        if (note.title.isNotBlank()) Text(
                            text = note.title.trim(),
                            style = MaterialTheme.typography.titleMedium,
                            color = CangxiaInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val calendarBody = remember(note.body) { com.zilo1002.cangxia.ui.home.previewBody(note.body) }
                        if (calendarBody.isNotEmpty()) Spacer(modifier = Modifier.height(4.dp))
                        if (calendarBody.isNotEmpty()) Text(
                            text = calendarBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CangxiaInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
            item(key = "calendar-bottom-spacer") { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

/** One precomputed day cell of the month grid; null cells are the leading/trailing blanks. */
private data class CalendarCell(
    val dayNumber: Int,
    val date: LocalDate,
    val isToday: Boolean,
    val hasNotes: Boolean,
)

/**
 * A single day cell. Its inputs are the memoized [CalendarCell], its own selection flag and a
 * stable click callback, so unchanged cells skip recomposition when the screen recomposes
 * (selection mode, day list loading, dialogs, …). Rendering is unchanged from the inline grid.
 */
@Composable
private fun CalendarDayCell(
    cell: CalendarCell?,
    isSelected: Boolean,
    onDayClick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        if (cell != null) {
            val cellBackground = when {
                isSelected -> CangxiaAccent
                cell.isToday -> CangxiaAccentSoft
                else -> CangxiaBackground
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(cellBackground)
                    .clickable { onDayClick(cell.date) }
                    .padding(6.dp),
            ) {
                ThemeText(
                    text = cell.dayNumber.toString(),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (cell.isToday || isSelected) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Normal
                    },
                    color = CangxiaInk,
                backgroundForOutline = cellBackground,)
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            if (cell.hasNotes) CangxiaAccentDark
                            else CangxiaBackground,
                        ),
                )
            }
        }
    }
}
