package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.Image
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import android.graphics.BitmapFactory
import android.content.Intent
import android.provider.Settings
import com.zilo1002.cangxia.UpdateInstaller
import android.media.MediaMetadataRetriever
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.util.formatDateTime
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Home list = the letter bucket. Newest first by creation time.
 * The orange + button starts a new letter from an envelope.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: CangxiaViewModel,
    onCreateClick: () -> Unit,
    onNoteClick: (Note) -> Unit,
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
    var viewMode by remember { mutableStateOf("list") }
    var oldestFirst by remember { mutableStateOf(false) }
    var dateGrouping by remember { mutableStateOf("day") }
    var timelineYear by remember { mutableStateOf<Int?>(null) }
    var timelineMonth by remember { mutableStateOf<Int?>(null) }
    var timelineDay by remember { mutableStateOf<Int?>(null) }
    var mindMapGrouping by remember { mutableStateOf("tag") }
    var stackIndex by remember { mutableIntStateOf(0) }
    var stackRevealed by remember { mutableStateOf(false) }
    var envelopePreviewNote by remember { mutableStateOf<Note?>(null) }
    var envelopeOpenStage by remember { mutableIntStateOf(0) }
    val visibleNotes = notes
        .let { list -> if (oldestFirst) list.sortedBy { it.createdAt } else list }
        .filter { note -> selectedTag == null || selectedTag in tagsOf(note) }
        .filter { note -> query.isBlank() || note.title.contains(query, true) || note.body.contains(query, true) || note.tags.contains(query, true) }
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
        Dialog(
            onDismissRequest = { envelopePreviewNote = null; envelopeOpenStage = 0 },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xFF28241F)).clickable {
                    if (envelopeOpenStage < 2) envelopeOpenStage += 1
                    else {
                        envelopePreviewNote = null
                        envelopeOpenStage = 0
                        onNoteClick(selected)
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                if (envelopeOpenStage < 2) {
                    // A dimmed stack stays behind the selected envelope as it floats forward.
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        repeat(3) { i ->
                            Box(
                                Modifier.fillMaxWidth(.78f).height(22.dp)
                                    .graphicsLayer { rotationZ = (i - 1) * 1.4f }
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(listOf(Color(0xFF8E7960), Color(0xFFA99070), Color(0xFF75644F))[i])
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(.88f).padding(horizontal = 18.dp)
                            .shadow(28.dp, RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp)).background(CangxiaPaper)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (envelopeOpenStage == 1) {
                            Box(Modifier.fillMaxWidth(.83f).height(180.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFFFFCF5)).padding(16.dp)) {
                                Column {
                                    Text(formatDateTime(selected.createdAt), color = CangxiaMuted, style = MaterialTheme.typography.labelSmall)
                                    Spacer(Modifier.height(12.dp))
                                    Text(selected.title.ifBlank { "一封信" }, color = CangxiaInk, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(selected.body, color = CangxiaInk, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        EnvelopeArt(
                            style = EnvelopeStyle.fromKey(selected.envelopeStyle),
                            modifier = Modifier.fillMaxWidth().height(if (envelopeOpenStage == 0) 188.dp else 145.dp),
                            colorHex = selected.envelopeColorHex,
                            imageFileName = selected.envelopeBackgroundPath,
                            cropX = selected.envelopeCropX,
                            cropY = selected.envelopeCropY,
                            patternKey = selected.envelopePatternKey,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(if (envelopeOpenStage == 0) "信封已浮起 · 再点一下打开" else "信封半开 · 再点一下展开", color = CangxiaMuted, style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().background(Color(0xFFFFFCF5)).clickable(enabled = false) { }.padding(horizontal = 24.dp, vertical = 32.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("信", style = MaterialTheme.typography.labelLarge, color = CangxiaMuted, modifier = Modifier.weight(1f))
                            IconButton(onClick = { envelopePreviewNote = null; envelopeOpenStage = 0 }) {
                                Icon(Icons.Default.Close, contentDescription = "关闭", tint = CangxiaInk)
                            }
                        }
                        Text(formatDateTime(selected.createdAt), style = MaterialTheme.typography.labelMedium, color = CangxiaMuted)
                        Spacer(Modifier.height(18.dp))
                        Text(selected.title.ifBlank { "未命名" }, style = MaterialTheme.typography.headlineSmall, color = CangxiaInk)
                        Spacer(Modifier.height(18.dp))
                        androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.weight(1f)) {
                            item { Text(selected.body, style = MaterialTheme.typography.bodyLarge, color = CangxiaInk) }
                        }
                        Text("点一下进入完整阅读页", style = MaterialTheme.typography.labelSmall, color = CangxiaMuted, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
                    }
                }
                if (envelopeOpenStage < 2) {
                    IconButton(onClick = { envelopePreviewNote = null; envelopeOpenStage = 0 }, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "返回信桶", tint = Color.White)
                    }
                }
            }
        }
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
                        DropdownMenuItem(text = { Text("网格视图") }, onClick = { viewMode = "grid"; menuExpanded = false })
                        DropdownMenuItem(text = { Text("按日期时间轴") }, onClick = { viewMode = "timeline"; timelineYear = null; timelineMonth = null; timelineDay = null; menuExpanded = false })
                        DropdownMenuItem(text = { Text("思维导图（${if (mindMapGrouping == "tag") "标签" else "时间"}）") }, onClick = { viewMode = "mindmap"; menuExpanded = false })
                        DropdownMenuItem(text = { Text("导图分支：${if (mindMapGrouping == "tag") "按标签" else "按时间"}") }, onClick = { mindMapGrouping = if (mindMapGrouping == "tag") "time" else "tag"; viewMode = "mindmap"; menuExpanded = false })
                        DropdownMenuItem(text = { Text("日期索引：${when(dateGrouping) { "year" -> "年"; "month" -> "月"; else -> "日" }}") }, onClick = { dateGrouping = when(dateGrouping) { "day" -> "month"; "month" -> "year"; else -> "day" }; menuExpanded = false })
                        DropdownMenuItem(text = { Text("信封叠放") }, onClick = { viewMode = "stack"; stackRevealed = false; menuExpanded = false })
                        DropdownMenuItem(text = { Text("信封网格") }, onClick = { viewMode = "envelopes"; menuExpanded = false })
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
            if (galleryAttachments.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("还没有手绘、照片或视频", color = CangxiaMuted)
                }
            } else {
                val groups = galleryAttachments.groupBy { attachment ->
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
                                    MediaTile(attachment = attachment, onClick = {
                                        notes.firstOrNull { it.id == attachment.noteId }?.let(onNoteClick)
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
            // Keep the stack in chronological order regardless of the list's sort toggle:
            // index 0 is newest, so Older moves forward and Newer moves backward.
            val stackNotes = visibleNotes.sortedByDescending { it.createdAt }
            val index = stackIndex.coerceIn(0, stackNotes.lastIndex)
            val selected = stackNotes[index]
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(24.dp))
                Text("信桶 · ${visibleNotes.size} 封", style = MaterialTheme.typography.titleMedium, color = CangxiaMuted)
                Box(
                    modifier = Modifier.fillMaxWidth().height(220.dp).clickable { stackRevealed = !stackRevealed },
                    contentAlignment = Alignment.Center,
                ) {
                    (2 downTo 1).forEach { depth ->
                        Box(
                            Modifier.fillMaxWidth(.84f).height(150.dp)
                                .graphicsLayer { rotationZ = if (depth == 1) 4f else -4f; translationY = (depth * 10).dp.toPx() }
                                .clip(RoundedCornerShape(14.dp)).background(if (depth == 1) Color(0xFFE8DFD0) else Color(0xFFD8CBB8))
                                .border(1.dp, CangxiaBorder, RoundedCornerShape(14.dp)),
                        )
                    }
                    EnvelopeArt(
                        style = EnvelopeStyle.fromKey(selected.envelopeStyle),
                        colorHex = selected.envelopeColorHex,
                        imageFileName = selected.envelopeBackgroundPath,
                        cropX = selected.envelopeCropX, cropY = selected.envelopeCropY,
                        patternKey = selected.envelopePatternKey,
                        modifier = Modifier.fillMaxWidth(.9f).height(160.dp),
                    )
                }
                Text("点信封查看内容", style = MaterialTheme.typography.labelMedium, color = CangxiaMuted)
                if (stackRevealed) {
                    Spacer(Modifier.height(12.dp))
                    Text(formatDateTime(selected.createdAt), style = MaterialTheme.typography.labelMedium, color = CangxiaMuted)
                    Text(selected.title.ifBlank { selected.body.lineSequence().firstOrNull().orEmpty() }.ifBlank { "未命名" }, style = MaterialTheme.typography.titleMedium, color = CangxiaInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(selected.body, style = MaterialTheme.typography.bodyMedium, color = CangxiaInk, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    androidx.compose.material3.TextButton(onClick = { onNoteClick(selected) }) { Text("打开这封信") }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.TextButton(onClick = { stackIndex = stackIndexTowardOlder(index, stackNotes.size); stackRevealed = false }, enabled = index < stackNotes.lastIndex) { Text("较旧") }
                    Text("${index + 1} / ${stackNotes.size}", color = CangxiaMuted)
                    androidx.compose.material3.TextButton(onClick = { stackIndex = stackIndexTowardNewer(index); stackRevealed = false }, enabled = index > 0) { Text("较新") }
                }
            }
        } else if (viewMode == "envelopes") {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp),
            ) {
                items(visibleNotes.size, key = { visibleNotes[it].id }) { index ->
                    val note = visibleNotes[index]
                    Column(
                        modifier = Modifier.padding(6.dp).clip(RoundedCornerShape(12.dp))
                            .background(CangxiaPaper).border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp))
                            .clickable { envelopePreviewNote = note; envelopeOpenStage = 0 }.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        EnvelopeArt(style = EnvelopeStyle.fromKey(note.envelopeStyle), modifier = Modifier.fillMaxWidth().height(110.dp), colorHex = note.envelopeColorHex, imageFileName = note.envelopeBackgroundPath, cropX = note.envelopeCropX, cropY = note.envelopeCropY, patternKey = note.envelopePatternKey)
                        Spacer(Modifier.height(8.dp))
                        Text(note.title.ifBlank { note.body.lineSequence().firstOrNull().orEmpty() }.ifBlank { "未命名" }, maxLines = 1, overflow = TextOverflow.Ellipsis, color = CangxiaInk)
                        Text("点开查看", style = MaterialTheme.typography.labelSmall, color = CangxiaMuted)
                    }
                }
            }
        } else if (viewMode == "grid") {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 10.dp),
            ) {
                items(visibleNotes.size, key = { visibleNotes[it].id }) { index ->
                    val note = visibleNotes[index]
                    Box(Modifier.padding(5.dp)) {
                        NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { onNoteClick(note) })
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            ) {
                when (viewMode) {
                    "timeline" -> {
                        val datedNotes = visibleNotes.mapNotNull { note ->
                            runCatching { note to Instant.ofEpochMilli(note.createdAt).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull()
                        }.filter { (_, date) ->
                            (timelineYear == null || date.year == timelineYear) &&
                                (timelineMonth == null || date.monthValue == timelineMonth) &&
                                (timelineDay == null || date.dayOfMonth == timelineDay)
                        }
                        item(key = "timeline-breadcrumb") {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                                androidx.compose.material3.TextButton(onClick = { timelineYear = null; timelineMonth = null; timelineDay = null }) { Text("全部年份") }
                                timelineYear?.let { year ->
                                    Text("›", color = CangxiaMuted)
                                    androidx.compose.material3.TextButton(onClick = { timelineMonth = null; timelineDay = null }) { Text("${year}年") }
                                }
                                timelineMonth?.let { month ->
                                    Text("›", color = CangxiaMuted)
                                    androidx.compose.material3.TextButton(onClick = { timelineDay = null }) { Text("${month}月") }
                                }
                                timelineDay?.let { day -> Text("› ${day}日", color = CangxiaMuted) }
                            }
                        }
                        when {
                            timelineYear == null -> datedNotes.groupBy { it.second.year }.forEach { (year, yearNotes) ->
                                item(key = "timeline-year-$year") {
                                    androidx.compose.material3.TextButton(onClick = { timelineYear = year }) {
                                        Text("${year}年 · ${yearNotes.size} 条", style = MaterialTheme.typography.titleSmall, color = CangxiaInk)
                                    }
                                }
                            }
                            timelineMonth == null -> datedNotes.groupBy { it.second.monthValue }.forEach { (month, monthNotes) ->
                                item(key = "timeline-month-$month") {
                                    androidx.compose.material3.TextButton(onClick = { timelineMonth = month }) {
                                        Text("${timelineYear}年${month}月 · ${monthNotes.size} 条", style = MaterialTheme.typography.titleSmall, color = CangxiaInk)
                                    }
                                }
                            }
                            timelineDay == null -> datedNotes.groupBy { it.second.dayOfMonth }.forEach { (day, dayNotes) ->
                                item(key = "timeline-day-$day") {
                                    androidx.compose.material3.TextButton(onClick = { timelineDay = day }) {
                                        Text("${timelineYear}年${timelineMonth}月${day}日 · ${dayNotes.size} 条", style = MaterialTheme.typography.titleSmall, color = CangxiaInk)
                                    }
                                }
                            }
                            else -> items(datedNotes.map { it.first }, key = { it.id }) { note ->
                                NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { onNoteClick(note) })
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
                            items(taggedNotes, key = { "${tag}-${it.id}" }) { note -> NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { onNoteClick(note) })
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
                                    Box(Modifier.weight(1f)) { NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty()) { onNoteClick(note) } }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }
                    else -> items(visibleNotes, key = { it.id }) { note ->
                        NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { onNoteClick(note) })
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
    }
}

/** Stack entries are newest-first: advancing the index reveals an older letter. */
internal fun stackIndexTowardOlder(index: Int, size: Int): Int =
    if (size <= 0) 0 else (index + 1).coerceAtMost(size - 1)

/** Stack entries are newest-first: decreasing the index reveals a newer letter. */
internal fun stackIndexTowardNewer(index: Int): Int = (index - 1).coerceAtLeast(0)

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
private fun MediaTile(attachment: Attachment, onClick: () -> Unit) {
    val context = LocalContext.current
    val thumbnail by produceState<ImageBitmap?>(initialValue = null, attachment.path, attachment.kind) {
        value = withContext(Dispatchers.IO) { loadAttachmentThumbnail(context, attachment) }
    }
    Column(
        modifier = Modifier.width(100.dp).clip(RoundedCornerShape(10.dp))
            .background(CangxiaPaper).border(1.dp, CangxiaBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(4.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteCard(note: Note, attachments: List<Attachment>, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CangxiaPaper)
            .border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatDateTime(note.createdAt),
                style = MaterialTheme.typography.labelMedium,
                color = CangxiaMuted,
                modifier = Modifier.weight(1f),
            )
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
        val voices = attachments.filter { it.kind == "voice" }
        val media = attachments.filter { it.kind in setOf("drawing", "photo", "video") }.take(3)
        if (voices.isNotEmpty() || media.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                voices.forEach { voice ->
                    val seconds = voice.extra.substringBefore("|xfm=").toIntOrNull() ?: 0
                    Text("♫ ${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}", style = MaterialTheme.typography.labelSmall, color = CangxiaMuted)
                }
                media.forEach { attachment ->
                    MediaMiniThumbnail(attachment = attachment, onClick = onClick)
                }
                if (attachments.count { it.kind in setOf("drawing", "photo", "video") } > media.size) {
                    Text("+${attachments.count { it.kind in setOf("drawing", "photo", "video") } - media.size}", style = MaterialTheme.typography.labelSmall, color = CangxiaMuted)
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
                            color = CangxiaMuted,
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
                color = CangxiaMuted,
            )
        }
    }
}
