package com.zilo1002.cangxia.ui.trash

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.Trash
import com.zilo1002.cangxia.ui.CangxiaViewModel
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.util.tr
import com.zilo1002.cangxia.util.trPlural
import kotlinx.coroutines.launch

/** What a trashed letter is called in the list: its title, else its first non-empty line. */
internal fun trashItemTitle(note: Note): String =
    note.title.trim().ifBlank { com.zilo1002.cangxia.ui.home.searchableBody(note.body).lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty() }

/** 1.8.0 回收站: deleted letters wait 30 days; restore them or delete them for good. */
@Composable
fun TrashScreen(viewModel: CangxiaViewModel, onBack: () -> Unit) {
    val trashRaw by viewModel.trash.collectAsState()
    // 2.2.9 笔记连线密码: a locked letter shows its title and a lock, never its text.
    val notes = remember(trashRaw) { trashRaw?.map { com.zilo1002.cangxia.data.NoteLock.masked(it, tr(R.string.note_locked_preview)) } }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var confirmForever by remember { mutableStateOf<Note?>(null) }
    var confirmEmpty by remember { mutableStateOf(false) }
    val now = remember(notes) { System.currentTimeMillis() }

    Scaffold(
        containerColor = CangxiaBackground,
        topBar = {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk)
                }
                ThemeText(tr(R.string.trash_title), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.weight(1f), backgroundForOutline = CangxiaBackground)
                if (!notes.isNullOrEmpty()) {
                    TextButton(onClick = { confirmEmpty = true }) {
                        ThemeText(tr(R.string.trash_empty_all), color = MaterialTheme.colorScheme.error, backgroundForOutline = CangxiaBackground)
                    }
                }
            }
        },
    ) { padding ->
        if (notes == null) {
            // 2.5.5.8 进入回收站弹一下: while the trash list is still loading, show only the page
            // ground (no empty-state text) — the empty state flashing in and out was the bounce.
            Box(Modifier.fillMaxSize().padding(padding).background(CangxiaBackground))
        } else if (notes.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ThemeText(tr(R.string.trash_empty), color = CangxiaInk, fontSize = 17.sp, backgroundForOutline = CangxiaBackground)
                    Spacer(Modifier.height(8.dp))
                    ThemeText(tr(R.string.trash_hint), color = CangxiaMuted, fontSize = 13.sp, textAlign = TextAlign.Center, backgroundForOutline = CangxiaBackground)
                }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding).readableWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    ThemeText(
                        tr(R.string.trash_hint), color = CangxiaMuted, fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    backgroundForOutline = CangxiaBackground,)
                }
                items(notes, key = { it.id }) { note ->
                    // 2.5.1.8 回收站顿一下: 标题要整篇解析正文 (searchableBody), 此前每次重组都重算,
                    // 长篇笔记多时进页明显卡; 按条目缓存一次, 内容没变不重算。掩码映射本身只是浅拷贝,
                    // DAO 侧也只是按 deletedAt 排序的单表查询, 不是卡点。
                    val displayTitle = remember(note.id, note.title, note.body) { trashItemTitle(note) }
                    Column(
                        Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .background(CangxiaPaper, RoundedCornerShape(12.dp))
                            .border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp))
                            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                    ) {
                        ThemeText(
                            displayTitle.ifBlank { tr(R.string.untitled_short) },
                            color = CangxiaInk, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        backgroundForOutline = CangxiaPaper,)
                        Spacer(Modifier.height(4.dp))
                        val days = Trash.daysLeft(note.deletedAt, now)
                        ThemeText(trPlural(R.plurals.trash_days_left, days), color = CangxiaMuted, fontSize = 12.sp, backgroundForOutline = CangxiaPaper)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { confirmForever = note }) {
                                ThemeText(tr(R.string.trash_delete_forever), color = MaterialTheme.colorScheme.error, backgroundForOutline = CangxiaPaper)
                            }
                            TextButton(onClick = {
                                scope.launch {
                                    if (viewModel.restoreNote(note.id)) {
                                        Toast.makeText(context, tr(R.string.trash_restored), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }) { ThemeText(tr(R.string.trash_restore), color = CangxiaInk, backgroundForOutline = CangxiaPaper) }
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    confirmForever?.let { note ->
        AlertDialog(
            onDismissRequest = { confirmForever = null },
            title = { CleanDialogWindow(); ThemeText(tr(R.string.trash_delete_forever_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = { ThemeText(tr(R.string.trash_delete_forever_body), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            confirmButton = {
                TextButton(onClick = {
                    confirmForever = null
                    scope.launch {
                        if (viewModel.deleteNoteForever(note.id)) {
                            Toast.makeText(context, tr(R.string.deleted_forever), Toast.LENGTH_SHORT).show()
                        }
                    }
                }) { ThemeText(tr(R.string.trash_delete_forever), color = MaterialTheme.colorScheme.error, backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
            dismissButton = { TextButton(onClick = { confirmForever = null }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        )
    }
    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { CleanDialogWindow(); ThemeText(tr(R.string.trash_empty_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = { ThemeText(trPlural(R.plurals.trash_empty_body, notes?.size ?: 0), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            confirmButton = {
                TextButton(onClick = {
                    confirmEmpty = false
                    scope.launch {
                        viewModel.emptyTrash()
                        Toast.makeText(context, tr(R.string.deleted_forever), Toast.LENGTH_SHORT).show()
                    }
                }) { ThemeText(tr(R.string.trash_empty_all), color = MaterialTheme.colorScheme.error, backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
            dismissButton = { TextButton(onClick = { confirmEmpty = false }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        )
    }
}
