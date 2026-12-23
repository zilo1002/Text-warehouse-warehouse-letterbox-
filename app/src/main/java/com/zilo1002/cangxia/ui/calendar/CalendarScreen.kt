package com.zilo1002.cangxia.ui.calendar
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
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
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
        title = { ThemeText(tr(R.string.delete_selection_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = { ThemeText(trPlural(R.plurals.delete_selection_body, selectedIds.size), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        confirmButton = { androidx.compose.material3.TextButton(onClick = {
            val ids = selectedIds.toList(); confirmDelete = false
            scope.launch { val moved = ids.count { runCatching { viewModel.deleteNote(it) }.getOrDefault(false) }; selectedIds = emptySet(); selectionMode = false
                Toast.makeText(context, trPlural(R.plurals.deleted_n_letters, moved), Toast.LENGTH_SHORT).show() }
        }) { ThemeText(tr(R.string.delete), color = MaterialTheme.colorScheme.error, backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = { confirmDelete = false }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )

    val today = LocalDate.now()
    val firstDay = month.atDay(1)
    // Monday-first grid: Monday = 1 … Sunday = 7.
    val leadingBlanks = (firstDay.dayOfWeek.value - 1) % 7
    val daysInMonth = month.lengthOfMonth()
    val cells = (0 until leadingBlanks + daysInMonth).toList()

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
                        selectedIds = if (dayNotes.isNotEmpty() && dayNotes.all { it.id in selectedIds }) emptySet() else selectAllNotes(dayNotes.map { it.id })
                    }) { ThemeText(if (dayNotes.isNotEmpty() && dayNotes.all { it.id in selectedIds }) tr(R.string.deselect_all) else tr(R.string.select_all), backgroundForOutline = CangxiaBackground) }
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
            item {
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
                        text = formatYearMonth(month.year, month.monthValue),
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
                    weekdayHeaders(java.util.Locale.getDefault()).forEach { day ->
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
                // Day grid.
                Column {
                    cells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { index ->
                                val dayNumber = index - leadingBlanks + 1
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (dayNumber in 1..daysInMonth) {
                                        val date = month.atDay(dayNumber)
                                        val isToday = date == today
                                        val isSelected = date == selectedDate
                                        val hasNotes = daysWithNotes.contains(date.toString())
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isSelected -> CangxiaAccent
                                                        isToday -> CangxiaAccentSoft
                                                        else -> CangxiaBackground
                                                    },
                                                )
                                                .clickable { selectedDate = date }
                                                .padding(6.dp),
                                        ) {
                                            ThemeText(
                                                text = dayNumber.toString(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isToday || isSelected) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Normal
                                                },
                                                color = CangxiaInk,
                                            backgroundForOutline = when { isSelected -> CangxiaAccent; isToday -> CangxiaAccentSoft; else -> CangxiaBackground },)
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (hasNotes) CangxiaAccentDark
                                                        else CangxiaBackground,
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                            // Pad a short final week to 7 cells.
                            repeat(7 - week.size) {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                ThemeText(
                    text = formatDate(
                        selectedDate.atStartOfDay()
                            .atZone(java.time.ZoneId.systemDefault())
                            .toInstant().toEpochMilli(),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = CangxiaInk,
                backgroundForOutline = CangxiaBackground,)
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (dayNotes.isEmpty()) {
                item {
                    ThemeText(
                        text = stringResource(R.string.calendar_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = CangxiaMuted,
                        modifier = Modifier.padding(vertical = 16.dp),
                    backgroundForOutline = CangxiaBackground,)
                }
            } else {
                items(dayNotes, key = { it.id }) { note ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CangxiaPaper)
                            .border(if (note.id in selectedIds) 2.dp else 1.dp, if (note.id in selectedIds) CangxiaAccent else CangxiaBorder, RoundedCornerShape(12.dp))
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
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
