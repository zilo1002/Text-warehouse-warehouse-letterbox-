package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.Image
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import android.graphics.BitmapFactory
import android.content.Intent
import android.provider.Settings
import com.zilo1002.cangxia.UpdateInstaller
import android.media.MediaMetadataRetriever
import android.animation.ValueAnimator
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import kotlin.math.ln
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.BackupManager
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.ui.CangxiaViewModel
import com.zilo1002.cangxia.ui.editor.EnvelopeStyle
import com.zilo1002.cangxia.ui.editor.EnvelopeArt
import com.zilo1002.cangxia.ui.editor.displayName
import com.zilo1002.cangxia.ui.editor.features.moodEmoji
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.ui.editor.NoteBackgroundImage
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.util.formatDateTime
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Home list = the letter bucket. Newest first by creation time.
 * The orange + button starts a new letter from an envelope.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: CangxiaViewModel,
    onCreateClick: () -> Unit,
    onNoteClick: (Note) -> Unit,
    onStackNoteClick: (Note) -> Unit,
    onCalendarClick: () -> Unit,
    onPaletteChange: (String) -> Unit,
    diaryLockEnabled: Boolean,
    onDiaryLockChange: (Boolean) -> Unit,
) {
    val notes by viewModel.notes.collectAsState()
    val galleryAttachments by viewModel.galleryAttachments.collectAsState()
    val allAttachments by viewModel.allAttachments.collectAsState()
    val attachmentsByNote = remember(allAttachments) { allAttachments.groupBy { it.noteId } }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menuExpanded by remember { mutableStateOf(false) }
    var backupMenuExpanded by remember { mutableStateOf(false) }
    var tagBrowserOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var settingsSection by remember { mutableStateOf("about") }
    var selectedTag by remember { mutableStateOf<String?>(null) }
    var renameTagSource by remember { mutableStateOf<String?>(null) }
    var renameTagInput by remember { mutableStateOf("") }
    var deleteTagTarget by remember { mutableStateOf<String?>(null) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var viewMode by rememberSaveable { mutableStateOf("list") }
    var oldestFirst by remember { mutableStateOf(false) }
    var dateGrouping by remember { mutableStateOf("day") }
    var timelineGranularity by rememberSaveable { mutableStateOf(TimelineGranularity.DAY) }
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedNoteIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var deleteSelectionOpen by remember { mutableStateOf(false) }
    var mindMapGrouping by remember { mutableStateOf("tag") }
    var envelopePreviewNote by remember { mutableStateOf<Note?>(null) }
    var selectedStackNoteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var stackPullingNoteId by remember { mutableStateOf<Long?>(null) }
    val envelopeStackListState = rememberLazyListState()
    var envelopeOpenStage by remember { mutableIntStateOf(0) }
    val visibleNotes = notes
        .let { list -> if (oldestFirst) list.sortedBy { it.createdAt } else list }
        .filter { note -> selectedTag == null || selectedTag in tagsOf(note) }
        .filter { note -> query.isBlank() || note.title.contains(query, true) || note.body.contains(query, true) || note.tags.contains(query, true) }
    val selectionCandidates = remember(viewMode, visibleNotes, galleryAttachments) {
        if (viewMode == "media") {
            val ids = galleryAttachments.map { it.noteId }.toSet()
            visibleNotes.filter { it.id in ids }
        } else visibleNotes
    }
    fun startSelection(noteId: Long) {
        selectionMode = true
        selectedNoteIds = toggleSelectedNote(selectedNoteIds, noteId)
    }
    fun handleNoteClick(note: Note) {
        if (selectionMode) selectedNoteIds = toggleSelectedNote(selectedNoteIds, note.id)
        else onNoteClick(note)
    }
    var restoreSummary by remember { mutableStateOf<BackupManager.Summary?>(null) }
    var restoreUri by remember { mutableStateOf<Uri?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            runCatching { viewModel.exportBackup(uri) }
                .onSuccess { Toast.makeText(context, "备份已导出", Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, "导出失败：${it.message ?: "文件不可写"}", Toast.LENGTH_LONG).show() }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching { viewModel.inspectBackup(uri) }
                .onSuccess { summary -> restoreUri = uri; restoreSummary = summary }
                .onFailure { Toast.makeText(context, "无法读取备份：${it.message ?: "文件格式无效"}", Toast.LENGTH_LONG).show() }
        }
    }
    val exportTextLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val text = notes.sortedByDescending { it.createdAt }.joinToString("\n\n────────────\n\n") { note ->
                        buildString {
                            append(formatDateTime(note.createdAt)).append("\n")
                            if (note.title.isNotBlank()) append(note.title).append("\n")
                            append(note.body)
                            if (note.tags.isNotBlank()) append("\n\n标签：").append(note.tags)
                        }
                    }
                    val output = context.contentResolver.openOutputStream(uri) ?: error("无法写入所选文件")
                    output.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
                }
            }.onSuccess { Toast.makeText(context, "记录已另存为文本", Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, "另存失败：${it.message ?: "文件不可写"}", Toast.LENGTH_LONG).show() }
        }
    }
    val updateApkLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == android.app.Activity.RESULT_OK && uri != null) scope.launch {
            runCatching { withContext(Dispatchers.IO) { UpdateInstaller.installSelected(context, uri) } }
                .onFailure { Toast.makeText(context, it.message ?: "无法启动更新安装", Toast.LENGTH_LONG).show() }
        }
    }
    if (deleteSelectionOpen) {
        AlertDialog(
            onDismissRequest = { deleteSelectionOpen = false },
            title = { Text("删除所选记录？") },
            text = { Text("将永久删除 ${selectedNoteIds.size} 条记录及其附件，无法撤销。") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    val ids = selectedNoteIds.toList()
                    deleteSelectionOpen = false
                    scope.launch {
                        ids.forEach { viewModel.deleteNote(it) }
                        selectedNoteIds = emptySet(); selectionMode = false
                        Toast.makeText(context, "已删除 ${ids.size} 条记录", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { deleteSelectionOpen = false }) { Text("取消") } },
        )
    }

    if (tagBrowserOpen) {
        val tags = notes.flatMap(::tagsOf).distinct().sorted()
        AlertDialog(
            onDismissRequest = { tagBrowserOpen = false },
            title = { Text("标签管理") },
            text = {
                if (tags.isEmpty()) Text("还没有添加标签。")
                else Column {
                    Text("重命名或移除标签；移除标签不会删除记录。", color = CangxiaMuted)
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(tags, key = { it }) { tag ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.TextButton(
                                    onClick = { selectedTag = tag; query = ""; searchOpen = false; viewMode = "list"; tagBrowserOpen = false },
                                    modifier = Modifier.weight(1f),
                                ) { Text("#$tag · ${tagsOf(notes.filter { tag in tagsOf(it) }.firstOrNull() ?: return@TextButton).size}") }
                                androidx.compose.material3.TextButton(onClick = { renameTagSource = tag; renameTagInput = tag }) { Text("改名") }
                                androidx.compose.material3.TextButton(onClick = { deleteTagTarget = tag }) { Text("移除") }
                            }
                        }
                    }
                }
            },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { tagBrowserOpen = false }) { Text("完成") } },
        )
    }
    renameTagSource?.let { oldTag ->
        AlertDialog(
            onDismissRequest = { renameTagSource = null },
            title = { Text("重命名标签") },
            text = { OutlinedTextField(value = renameTagInput, onValueChange = { renameTagInput = it }, singleLine = true, label = { Text("新标签名") }) },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    enabled = renameTagInput.trim().removePrefix("#").isNotBlank() && ',' !in renameTagInput,
                    onClick = {
                        val newTag = renameTagInput.trim().removePrefix("#")
                        scope.launch { runCatching { viewModel.renameTag(oldTag, newTag) }.onFailure { Toast.makeText(context, "标签未能更新", Toast.LENGTH_LONG).show() } }
                        if (selectedTag == oldTag) selectedTag = newTag
                        renameTagSource = null
                    },
                ) { Text("保存") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { renameTagSource = null }) { Text("取消") } },
        )
    }
    deleteTagTarget?.let { tag ->
        AlertDialog(
            onDismissRequest = { deleteTagTarget = null },
            title = { Text("移除 #$tag？") },
            text = { Text("只会从记录中移除这个标签，记录内容不会删除。") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    scope.launch { runCatching { viewModel.deleteTag(tag) }.onFailure { Toast.makeText(context, "标签未能移除", Toast.LENGTH_LONG).show() } }
                    if (selectedTag == tag) selectedTag = null
                    deleteTagTarget = null
                }) { Text("移除标签") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { deleteTagTarget = null }) { Text("取消") } },
        )
    }
    envelopePreviewNote?.let { selected ->
        EnvelopeOpeningDialog(
            note = selected,
            stage = envelopeOpenStage,
            onStageChange = { envelopeOpenStage = it },
            onClose = { envelopePreviewNote = null; envelopeOpenStage = 0; selectedStackNoteId = null; stackPullingNoteId = null },
            onRead = {
                envelopePreviewNote = null
                envelopeOpenStage = 0
                selectedStackNoteId = null
                stackPullingNoteId = null
                onStackNoteClick(selected)
            },
        )
    }

    if (settingsOpen) {
        val selectedPalette = CangxiaPalettes.current.key
        AlertDialog(
            onDismissRequest = { settingsOpen = false },
            title = { Text(when (settingsSection) { "appearance" -> "界面颜色"; "security" -> "日记锁"; else -> "关于仓匣" }) },
            text = {
                when (settingsSection) {
                    "appearance" -> Column {
                        Text("只更改应用界面，不会改动每封信的外观。")
                        Spacer(Modifier.height(8.dp))
                        CangxiaPalettes.options.forEach { palette ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onPaletteChange(palette.key) }.padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = selectedPalette == palette.key, onClick = { onPaletteChange(palette.key) })
                                Box(Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(palette.accent).border(1.dp, palette.border, RoundedCornerShape(6.dp)))
                                Text(palette.name, modifier = Modifier.padding(start = 10.dp))
                            }
                        }
                    }
                    "security" -> Column {
                        Text("用设备的屏幕锁验证后才能查看日记；仓匣不会保存你的锁屏密码。")
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("启用日记锁", modifier = Modifier.weight(1f))
                            Switch(checked = diaryLockEnabled, onCheckedChange = onDiaryLockChange)
                        }
                    }
                    else -> Text("记录默认保存在此设备。备份文件由你选择保存位置；应用不会自动上传记录。")
                }
            },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { settingsOpen = false }) { Text("完成") } },
        )
    }
    restoreSummary?.let { summary ->
        AlertDialog(
            onDismissRequest = { restoreSummary = null; restoreUri = null },
            title = { Text("恢复本地备份") },
            text = { Text("格式 v${summary.formatVersion} · ${summary.noteCount} 条记录 · ${summary.mediaCount} 个媒体文件 · ${summary.conflictCount} 条编号冲突。选择如何处理冲突记录。") },
            confirmButton = {
                Row {
                    androidx.compose.material3.TextButton(onClick = {
                        val uri = restoreUri
                        restoreSummary = null
                        restoreUri = null
                        if (uri != null) scope.launch {
                            runCatching { viewModel.restoreBackup(uri, false) }
                                .onSuccess { result -> Toast.makeText(context, "已恢复 ${result.imported} 条，跳过 ${result.skipped} 条重复记录", Toast.LENGTH_LONG).show() }
                                .onFailure { Toast.makeText(context, "恢复失败：${it.message ?: "备份无效"}", Toast.LENGTH_LONG).show() }
                        }
                    }) { Text("跳过重复项") }
                    if (summary.conflictCount > 0) androidx.compose.material3.TextButton(onClick = {
                        val uri = restoreUri
                        restoreSummary = null
                        restoreUri = null
                        if (uri != null) scope.launch {
                            runCatching { viewModel.restoreBackup(uri, true) }
                                .onSuccess { result -> Toast.makeText(context, "已恢复 ${result.imported} 条，替换 ${result.replaced} 条，跳过 ${result.skipped} 条", Toast.LENGTH_LONG).show() }
                                .onFailure { Toast.makeText(context, "恢复失败：${it.message ?: "备份无效"}", Toast.LENGTH_LONG).show() }
                        }
                    }) { Text("替换冲突项") }
                }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { restoreSummary = null; restoreUri = null }) { Text("取消") } },
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = CangxiaBackground) {
                Text("仓匣 · 我的日记", style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp))
                NavigationDrawerItem(label = { Text("全部记录") }, selected = viewMode == "list" && query.isBlank(), onClick = {
                    viewMode = "list"; query = ""; selectedTag = null; searchOpen = false
                    scope.launch { drawerState.close() }
                }, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text("日历") }, selected = false, onClick = {
                    scope.launch { drawerState.close(); onCalendarClick() }
                }, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text("媒体") }, selected = viewMode == "media", onClick = {
                    viewMode = "media"; scope.launch { drawerState.close() }
                }, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text("界面颜色") }, selected = false, onClick = {
                    settingsSection = "appearance"; settingsOpen = true; scope.launch { drawerState.close() }
                }, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text("日记锁") }, selected = false, onClick = {
                    settingsSection = "security"; settingsOpen = true; scope.launch { drawerState.close() }
                }, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text("标签管理") }, selected = false, onClick = {
                    tagBrowserOpen = true; scope.launch { drawerState.close() }
                }, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text("备份与恢复") }, selected = false, onClick = {
                    scope.launch { drawerState.close(); backupMenuExpanded = true }
                }, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text("另存为文本文件") }, selected = false, onClick = {
                    scope.launch { drawerState.close(); exportTextLauncher.launch("仓匣-记录.txt") }
                }, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text("安装更新包") }, selected = false, onClick = {
                    scope.launch { drawerState.close() }
                    if (android.os.Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
                        Toast.makeText(context, "请允许仓匣安装外部更新包，返回后再选择 APK。", Toast.LENGTH_LONG).show()
                        context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
                    } else {
                        updateApkLauncher.launch(
                            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                                addCategory(Intent.CATEGORY_OPENABLE)
                                type = "application/vnd.android.package-archive"
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                            },
                        )
                    }
                }, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text("分享应用程序") }, selected = false, onClick = {
                    scope.launch { drawerState.close() }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "我在用「仓匣」记录和收藏文字：从信封开始写，把日记收进信桶里。")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "分享仓匣"))
                }, modifier = Modifier.padding(horizontal = 12.dp))
                NavigationDrawerItem(label = { Text("设置 / 关于") }, selected = false, onClick = {
                    settingsSection = "about"; settingsOpen = true; scope.launch { drawerState.close() }
                }, modifier = Modifier.padding(horizontal = 12.dp))
            }
        },
    ) {
    Scaffold(
        containerColor = CangxiaBackground,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                    Text("☰", color = CangxiaInk, fontSize = 22.sp)
                }
                Text(
                    text = stringResource(R.string.home_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = CangxiaInk,
                    modifier = Modifier.padding(start = 8.dp),
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = { searchOpen = !searchOpen; if (!searchOpen) query = "" }) {
                    Text("⌕", color = CangxiaInk, fontSize = 24.sp)
                }
                IconButton(onClick = onCalendarClick) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = stringResource(R.string.calendar_title),
                        tint = CangxiaInk,
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Text("⋮", color = CangxiaInk, fontSize = 24.sp)
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text("列表视图") }, onClick = { viewMode = "list"; menuExpanded = false })
                        DropdownMenuItem(text = { Text("时间轴视图") }, onClick = { viewMode = "timeline"; menuExpanded = false })
                        DropdownMenuItem(text = { Text("思维导图（${if (mindMapGrouping == "tag") "标签" else "时间"}）") }, onClick = { viewMode = "mindmap"; menuExpanded = false })
                        DropdownMenuItem(text = { Text("导图分支：${if (mindMapGrouping == "tag") "按标签" else "按时间"}") }, onClick = { mindMapGrouping = if (mindMapGrouping == "tag") "time" else "tag"; viewMode = "mindmap"; menuExpanded = false })
                        DropdownMenuItem(text = { Text("信封叠放") }, onClick = { viewMode = "stack"; menuExpanded = false })
                        DropdownMenuItem(text = { Text("媒体视图") }, onClick = { viewMode = "media"; menuExpanded = false })
                        DropdownMenuItem(text = { Text(if (oldestFirst) "排序：最旧优先" else "排序：最新优先") }, onClick = { oldestFirst = !oldestFirst; menuExpanded = false })
                        DropdownMenuItem(text = { Text("备份与恢复") }, onClick = {
                            menuExpanded = false
                            backupMenuExpanded = true
                        })
                    }
                    DropdownMenu(expanded = backupMenuExpanded, onDismissRequest = { backupMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text("导出备份") }, onClick = {
                            backupMenuExpanded = false
                            exportLauncher.launch("cangxia-backup.zip")
                        })
                        DropdownMenuItem(text = { Text("恢复备份") }, onClick = {
                            backupMenuExpanded = false
                            importLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                        })
                    }
                }
                }
                if (searchOpen) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        singleLine = true,
                        label = { Text("搜索标题、正文或标签") },
                    )
                }
                if (selectionMode) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { selectionMode = false; selectedNoteIds = emptySet() }) {
                            Icon(Icons.Default.Close, contentDescription = "退出选择")
                        }
                        Text("已选 ${selectedNoteIds.size} 条", modifier = Modifier.weight(1f), color = CangxiaInk)
                        androidx.compose.material3.TextButton(onClick = {
                            val ids = selectionCandidates.map { it.id }
                            selectedNoteIds = if (ids.all { it in selectedNoteIds }) emptySet() else selectAllNotes(ids)
                        }) { Text(if (selectionCandidates.isNotEmpty() && selectionCandidates.all { it.id in selectedNoteIds }) "取消全选" else "全选") }
                        IconButton(onClick = { if (selectedNoteIds.isNotEmpty()) deleteSelectionOpen = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "删除所选", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateClick,
                containerColor = CangxiaAccent,
                // Ink "+" on terracotta: 5.33:1, AA. White on terracotta
                // would only be 3.12:1, so the icon is ink, not white.
                contentColor = CangxiaInk,
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = stringResource(R.string.create_note),
                )
            }
        },
    ) { padding ->
        if (notes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 32.dp),
                ) {
                    Text(text = stringResource(R.string.home_empty_title), style = MaterialTheme.typography.titleLarge, color = CangxiaInk)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = stringResource(R.string.home_empty_body), style = MaterialTheme.typography.bodyLarge, color = CangxiaMuted)
                }
            }
        } else if (visibleNotes.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("没有匹配的记录", color = CangxiaMuted)
            }
        } else if (viewMode == "media") {
            val visibleNoteIds = visibleNotes.map { it.id }.toSet()
            val visibleGalleryAttachments = galleryAttachments.filter { it.noteId in visibleNoteIds }
            if (visibleGalleryAttachments.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("还没有手绘、照片或视频", color = CangxiaMuted)
                }
            } else {
                val groups = visibleGalleryAttachments.groupBy { attachment ->
                    Instant.ofEpochMilli(attachment.createdAt).atZone(ZoneId.systemDefault()).toLocalDate().withDayOfMonth(1)
                }
                LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                    groups.forEach { (month, monthItems) ->
                        item(key = "media-month-$month") {
                            Text(month.format(DateTimeFormatter.ofPattern("yyyy年M月")), style = MaterialTheme.typography.titleSmall, color = CangxiaMuted, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
                        }
                        item(key = "media-grid-$month") {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                monthItems.forEach { attachment ->
                                    MediaTile(attachment = attachment, isSelected = attachment.noteId in selectedNoteIds, onLongClick = {
                                        notes.firstOrNull { it.id == attachment.noteId }?.let { startSelection(it.id) }
                                    }, onClick = {
                                        notes.firstOrNull { it.id == attachment.noteId }?.let(::handleNoteClick)
                                    })
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        }
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        } else if (viewMode == "stack") {
            // Keep the reference's layered, perspective pile, but map every envelope to a real note.
            // A selected envelope lifts out of the pile before the existing three-step note opening.
            val stackNotes = envelopeStackNotes(visibleNotes)
            BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(padding).background(Color.White)) {
                // The simpler phone composition uses a clean white tabletop and parks the pile
                // in its upper-left corner. Keep the web reference's perspective when it fits,
                // but keep the list scrollable so the entire archive remains reachable.
                LazyColumn(
                    state = envelopeStackListState,
                    modifier = Modifier.fillMaxWidth(STACK_PILE_WIDTH_FRACTION).fillMaxHeight(STACK_PILE_VIEWPORT_FRACTION)
                        .align(Alignment.TopStart).padding(start = STACK_PILE_LEFT_INSET_DP.dp, top = STACK_PILE_TOP_INSET_DP.dp)
                        .graphicsLayer {
                            rotationX = STACK_PILE_ROTATION_X_DEGREES
                            rotationZ = STACK_PILE_ROTATION_Z_DEGREES
                            transformOrigin = TransformOrigin(.5f, .82f)
                            cameraDistance = STACK_PILE_CAMERA_DISTANCE_DP * density
                        },
                    contentPadding = PaddingValues(start = 8.dp, top = 8.dp, end = 20.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy((-stackEnvelopeOverlapDp(stackNotes.size)).dp),
                ) {
                    itemsIndexed(stackNotes, key = { _, note -> note.id }) { stackIndex, note ->
                        val isSelected = selectedStackNoteId == note.id
                        val isPulling = stackEnvelopeIsPulling(note.id, stackPullingNoteId)
                        val pull by animateFloatAsState(
                            targetValue = if (isPulling) 1f else 0f,
                            animationSpec = tween(durationMillis = if (ValueAnimator.areAnimatorsEnabled()) 520 else 0),
                            label = "envelope-pull-${note.id}",
                        )
                        val tilt = (((note.id % 5L) - 2L).toFloat() * 1.1f)
                        Box(
                            modifier = Modifier.fillMaxWidth().height(STACK_ENVELOPE_SLOT_HEIGHT_DP.dp)
                                .zIndex(stackEnvelopeZIndex(stackNotes.size, stackIndex, isPulling))
                                .semantics {
                                    contentDescription = "信封：${note.title.ifBlank { "未命名" }}，创建于 ${formatDateTime(note.createdAt)}"
                                }
                                .graphicsLayer {
                                    // Small per-envelope steps create the diagonal exposed edge
                                    // while leaving a broad, independent touch target on each card.
                                    rotationX = 2f * (1f - pull)
                                    rotationY = -2f * (1f - pull)
                                    rotationZ = tilt * (1f - pull)
                                    translationX = (stackEnvelopeDiagonalOffsetDp(stackIndex) + pull * 22f).dp.toPx()
                                    // Positive Y moves toward the bottom/front edge of the tabletop.
                                    // Raise Z as well so the selected card clears every card above it.
                                    translationY = stackEnvelopePullTranslationYDp(pull).dp.toPx()
                                    scaleX = 1f + pull * .08f
                                    scaleY = 1f + pull * .08f
                                    cameraDistance = 22f * density
                                }
                                .shadow((8f + pull * 18f).dp, RoundedCornerShape(13.dp), clip = false)
                                .combinedClickable(
                                    onClick = {
                                        if (selectionMode) {
                                            selectedNoteIds = toggleSelectedNote(selectedNoteIds, note.id)
                                        } else if (stackPullingNoteId == null) {
                                            // Resolve by the stable note ID attached to this rendered card,
                                            // not by a potentially stale/reordered list position.
                                            selectEnvelopeStackNote(stackNotes, note.id)?.let { selected ->
                                                selectedStackNoteId = selected.id
                                                stackPullingNoteId = selected.id
                                                scope.launch {
                                                    delay(if (ValueAnimator.areAnimatorsEnabled()) 520 else 0)
                                                    envelopePreviewNote = selectEnvelopeStackNote(stackNotes, selected.id)
                                                    envelopeOpenStage = 0
                                                }
                                            }
                                        }
                                    },
                                    onLongClick = { startSelection(note.id) },
                                    role = Role.Button,
                                )
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .then(if (isSelected || note.id in selectedNoteIds) Modifier.border(2.dp, CangxiaAccent, RoundedCornerShape(13.dp)) else Modifier),
                        ) {
                            StackEnvelopeArt(
                                tintHex = rememberEnvelopeStackTint(note),
                                imageFileName = note.envelopeBackgroundPath.takeIf { note.backgroundKey == "photo" }.orEmpty(),
                                modifier = Modifier.fillMaxWidth().height(STACK_ENVELOPE_ART_HEIGHT_DP.dp).clip(RoundedCornerShape(13.dp)),
                            )
                        }
                    }
                    item { Spacer(Modifier.height(88.dp)) }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            ) {
                when (viewMode) {
                    "timeline" -> {
                        item(key = "timeline-granularity") {
                            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TimelineGranularity.values().forEach { option ->
                                    androidx.compose.material3.FilterChip(
                                        selected = timelineGranularity == option,
                                        onClick = { timelineGranularity = option },
                                        label = { Text("按${option.label}") },
                                    )
                                }
                            }
                        }
                        timelineGroups(visibleNotes, timelineGranularity).forEach { group ->
                            item(key = "timeline-head-${group.key}") {
                                Text("${group.label} · ${group.notes.size} 条", style = MaterialTheme.typography.titleSmall, color = CangxiaInk, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                            }
                            items(group.notes, key = { "timeline-${group.key}-${it.id}" }) { note ->
                                NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds)
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                    "tags" -> {
                        val groups = linkedMapOf<String, MutableList<Note>>()
                        visibleNotes.forEach { note ->
                            val tags = tagsOf(note).ifEmpty { listOf("未分类") }
                            tags.forEach { tag -> groups.getOrPut(tag) { mutableListOf() }.add(note) }
                        }
                        groups.forEach { (tag, taggedNotes) ->
                            item(key = "tag-$tag") {
                                Text("我的记录  →  #$tag", style = MaterialTheme.typography.titleSmall, color = CangxiaMuted, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                            }
                            items(taggedNotes, key = { "${tag}-${it.id}" }) { note -> NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds)
                                Spacer(modifier = Modifier.height(12.dp)) }
                        }
                    }
                    "mindmap" -> {
                        val groups = linkedMapOf<String, MutableList<Note>>()
                        visibleNotes.forEach { note ->
                            val branches = if (mindMapGrouping == "tag") {
                                tagsOf(note).ifEmpty { listOf("未分类") }.map { "#$it" }
                            } else {
                                val date = Instant.ofEpochMilli(note.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
                                listOf(when (dateGrouping) {
                                    "year" -> date.format(DateTimeFormatter.ofPattern("yyyy年"))
                                    "month" -> date.format(DateTimeFormatter.ofPattern("yyyy年M月"))
                                    else -> date.format(DateTimeFormatter.ofPattern("yyyy年M月d日"))
                                })
                            }
                            branches.forEach { branch -> groups.getOrPut(branch) { mutableListOf() }.add(note) }
                        }
                        item(key = "mindmap-root") {
                            Text("我的记录", style = MaterialTheme.typography.titleMedium, color = CangxiaInk, modifier = Modifier.padding(vertical = 12.dp))
                        }
                        groups.forEach { (branch, branchNotes) ->
                            item(key = "mindmap-branch-$branch") {
                                Text("└  $branch", style = MaterialTheme.typography.titleSmall, color = CangxiaMuted, modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 6.dp))
                            }
                            items(branchNotes, key = { "branch-$branch-${it.id}" }) { note ->
                                Row(modifier = Modifier.padding(start = 24.dp)) {
                                    Text("✉", color = CangxiaAccent, modifier = Modifier.padding(end = 8.dp, top = 12.dp))
                                    Box(Modifier.weight(1f)) { NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds) }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }
                    else -> items(visibleNotes, key = { it.id }) { note ->
                        NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
    }
}

/** Phone pile sits on a white tabletop; retain the tilted reference pose when it fits. */
internal const val STACK_PILE_ROTATION_X_DEGREES = 35f
internal const val STACK_PILE_ROTATION_Z_DEGREES = 6f
internal const val STACK_PILE_CAMERA_DISTANCE_DP = 1800f
internal const val STACK_PILE_VIEWPORT_FRACTION = .78f
internal const val STACK_PILE_WIDTH_FRACTION = .92f
internal const val STACK_PILE_LEFT_INSET_DP = 8f
internal const val STACK_PILE_TOP_INSET_DP = 8f
internal const val STACK_ENVELOPE_SLOT_HEIGHT_DP = 184f
internal const val STACK_ENVELOPE_ART_HEIGHT_DP = 176f
internal const val STACK_ENVELOPE_OVERLAP_DP = 58f
internal const val STACK_ENVELOPE_MIN_TOUCH_BAND_DP = 72f
internal const val STACK_ENVELOPE_COMPRESSION_PER_E_FOLD_DP = 6.4f
internal const val STACK_ENVELOPE_PULL_DISTANCE_DP = 82f

/** A pulled envelope rises above every resting envelope, regardless of its pile index. */
internal fun stackEnvelopeZIndex(noteCount: Int, index: Int, isPulling: Boolean): Float =
    if (isPulling) noteCount.toFloat() + 10f else (noteCount - index).toFloat()

/** Animation state is keyed by the stable note ID rendered by the envelope. */
internal fun stackEnvelopeIsPulling(noteId: Long, pullingNoteId: Long?): Boolean = noteId == pullingNoteId

/** Positive Y is toward the lower/front edge of the tabletop; negative Y retreats up the screen. */
internal fun stackEnvelopePullTranslationYDp(progress: Float): Float =
    STACK_ENVELOPE_PULL_DISTANCE_DP * progress.coerceIn(0f, 1f)

/**
 * Reduce the layer pitch logarithmically as the archive grows, without a total pile-height cap.
 * Keep at least a 72dp exposed band so older envelopes remain individually tappable; the LazyColumn
 * continues to scroll for arbitrarily large collections.
 */
internal fun stackEnvelopeOverlapDp(noteCount: Int): Float {
    val count = noteCount.coerceAtLeast(1).toFloat()
    val initialPitch = STACK_ENVELOPE_SLOT_HEIGHT_DP - STACK_ENVELOPE_OVERLAP_DP
    val pitch = (initialPitch - ln(count) * STACK_ENVELOPE_COMPRESSION_PER_E_FOLD_DP)
        .coerceAtLeast(STACK_ENVELOPE_MIN_TOUCH_BAND_DP)
    return STACK_ENVELOPE_SLOT_HEIGHT_DP - pitch
}

/** Exposed visual/touch band as a fraction of the envelope artwork for this collection size. */
internal fun stackEnvelopeVisibleFraction(noteCount: Int): Float =
    ((STACK_ENVELOPE_SLOT_HEIGHT_DP - stackEnvelopeOverlapDp(noteCount)) / STACK_ENVELOPE_ART_HEIGHT_DP)
        .coerceIn(0f, 1f)

/** Slight horizontal progression gives the pile the reference's diagonal, layered edge. */
internal fun stackEnvelopeDiagonalOffsetDp(index: Int): Float = index.coerceAtLeast(0).coerceAtMost(8) * 3f

/** The physical envelope pile stays newest-first while each envelope remains independently tappable. */
internal fun envelopeStackNotes(notes: List<Note>): List<Note> = notes.sortedByDescending { it.createdAt }

internal fun selectEnvelopeStackNote(notes: List<Note>, noteId: Long): Note? =
    notes.firstOrNull { it.id == noteId }

/** The visible/hit-tested LazyColumn item index maps directly to that real record, never a random pick. */
internal fun envelopeStackNoteAtPosition(notes: List<Note>, hitTestedIndex: Int): Note? =
    notes.getOrNull(hitTestedIndex)

@Composable
private fun MediaMiniThumbnail(attachment: Attachment, onClick: () -> Unit) {
    val context = LocalContext.current
    val thumbnail by produceState<ImageBitmap?>(initialValue = null, attachment.path, attachment.kind) {
        value = withContext(Dispatchers.IO) { loadAttachmentThumbnail(context, attachment) }
    }
    Box(Modifier.size(42.dp).clip(RoundedCornerShape(6.dp)).background(CangxiaBackground).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        thumbnail?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            ?: Text(if (attachment.kind == "video") "▶" else "✎", color = CangxiaMuted, style = MaterialTheme.typography.labelSmall)
    }
}

private fun loadAttachmentThumbnail(context: android.content.Context, attachment: Attachment): ImageBitmap? = runCatching {
    val file = MediaFiles.file(context, attachment.path)
    if (!file.isFile) return@runCatching null
    val bitmap = if (attachment.kind == "video") {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } finally {
            retriever.release()
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 512) sample *= 2
        BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    }
    bitmap?.asImageBitmap()
}.getOrNull()

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun MediaTile(attachment: Attachment, onClick: () -> Unit, onLongClick: () -> Unit, isSelected: Boolean) {
    val context = LocalContext.current
    val thumbnail by produceState<ImageBitmap?>(initialValue = null, attachment.path, attachment.kind) {
        value = withContext(Dispatchers.IO) { loadAttachmentThumbnail(context, attachment) }
    }
    Column(
        modifier = Modifier.width(100.dp).clip(RoundedCornerShape(10.dp))
            .background(CangxiaPaper).border(if (isSelected) 2.dp else 1.dp, if (isSelected) CangxiaAccent else CangxiaBorder, RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(7.dp)).background(CangxiaBackground), contentAlignment = Alignment.Center) {
            thumbnail?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                ?: Text(if (attachment.kind == "video") "▶ 视频" else "手绘", color = CangxiaMuted)
            if (attachment.kind == "video") {
                Text("▶", color = Color.White, modifier = Modifier.align(Alignment.Center).background(Color(0x77000000), RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
        Text(when (attachment.kind) { "photo" -> "照片"; "video" -> "视频"; else -> "手绘" }, style = MaterialTheme.typography.labelSmall, color = CangxiaMuted)
    }
}

/** Split a note's comma-joined tags into a clean list (no '#', no blanks). */
private fun tagsOf(note: Note): List<String> =
    note.tags.split(",")
        .map { it.trim().removePrefix("#") }
        .filter { it.isNotEmpty() }

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(note: Note, attachments: List<Attachment>, onClick: () -> Unit, onLongClick: () -> Unit = {}, isSelected: Boolean = false) {
    val (noteSurfaceColor, noteTextColor) = backgroundColors(note.backgroundKey)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(noteSurfaceColor)
            .border(if (isSelected) 2.dp else 1.dp, if (isSelected) CangxiaAccent else CangxiaBorder, RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        if (note.backgroundKey == "photo" && note.envelopeBackgroundPath.isNotBlank()) {
            NoteBackgroundImage(note.envelopeBackgroundPath, Modifier.fillMaxSize(), ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color(0xAAFFFFFF)))
        }
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("创建：${formatDateTime(note.createdAt)}", style = MaterialTheme.typography.labelMedium, color = noteTextColor.copy(alpha = .78f))
                Text("修改：${formatDateTime(note.updatedAt)}", style = MaterialTheme.typography.labelSmall, color = noteTextColor.copy(alpha = .78f))
            }
            val moodIcon = moodEmoji(note.mood)
            if (moodIcon.isNotEmpty()) {
                Text(
                    text = moodIcon,
                    fontSize = 20.sp,
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = note.title.ifBlank { stringResource(R.string.untitled) },
            style = MaterialTheme.typography.titleMedium,
            color = noteTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = note.body,
            style = MaterialTheme.typography.bodyMedium,
            color = noteTextColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        val voices = attachments.filter { it.kind == "voice" }
        val media = attachments.filter { it.kind in setOf("drawing", "photo", "video") }.take(3)
        if (voices.isNotEmpty() || media.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                voices.forEach { voice ->
                    val seconds = voice.extra.substringBefore("|xfm=").toIntOrNull() ?: 0
                    Text("♫ ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}", style = MaterialTheme.typography.labelSmall, color = noteTextColor.copy(alpha = .78f))
                }
                media.forEach { attachment ->
                    MediaMiniThumbnail(attachment = attachment, onClick = onClick)
                }
                if (attachments.count { it.kind in setOf("drawing", "photo", "video") } > media.size) {
                    Text("+${attachments.count { it.kind in setOf("drawing", "photo", "video") } - media.size}", style = MaterialTheme.typography.labelSmall, color = noteTextColor.copy(alpha = .78f))
                }
            }
        }
        val tags = tagsOf(note)
        if (tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (tag in tags) {
                    Box(
                        modifier = Modifier
                            .border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelMedium,
                            color = noteTextColor.copy(alpha = .78f),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(CangxiaAccent),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = EnvelopeStyle.fromKey(note.envelopeStyle).displayName(),
                style = MaterialTheme.typography.labelMedium,
                color = noteTextColor.copy(alpha = .78f),
            )
        }
        }
    }
}
