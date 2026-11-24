package com.zilo1002.cangxia.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Note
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
import java.time.LocalDate
import java.time.YearMonth

/**
 * Calendar view: month grid, today highlighted, tap a date to list
 * that day's letters. Days with letters get a small dot.
 */
@Composable
fun CalendarScreen(
    viewModel: CangxiaViewModel,
    onNoteClick: (Note) -> Unit,
    onBack: () -> Unit,
) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val daysWithNotes by viewModel.daysWithNotes.collectAsState()
    val dayNotes by viewModel.notesOnDay(selectedDate).collectAsState(initial = emptyList())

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
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = CangxiaInk,
                    )
                }
                Text(
                    text = stringResource(R.string.calendar_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = CangxiaInk,
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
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
                    Text(
                        text = formatYearMonth(month.year, month.monthValue),
                        style = MaterialTheme.typography.titleMedium,
                        color = CangxiaInk,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                    )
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
                    listOf("一", "二", "三", "四", "五", "六", "日").forEach { day ->
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelMedium,
                            color = CangxiaMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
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
                                            Text(
                                                text = dayNumber.toString(),
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (isToday || isSelected) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Normal
                                                },
                                                color = CangxiaInk,
                                            )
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
                Text(
                    text = formatDate(
                        selectedDate.atStartOfDay()
                            .atZone(java.time.ZoneId.systemDefault())
                            .toInstant().toEpochMilli(),
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = CangxiaInk,
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (dayNotes.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.calendar_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = CangxiaMuted,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
            } else {
                items(dayNotes, key = { it.id }) { note ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CangxiaPaper)
                            .border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp))
                            .clickable { onNoteClick(note) }
                            .padding(16.dp),
                    ) {
                        Text(
                            text = note.title.ifBlank { stringResource(R.string.untitled) },
                            style = MaterialTheme.typography.titleMedium,
                            color = CangxiaInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = note.body,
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
