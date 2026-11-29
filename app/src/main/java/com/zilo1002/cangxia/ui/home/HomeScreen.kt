package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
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
import android.content.Intent
import android.provider.Settings
import com.zilo1002.cangxia.UpdateInstaller
import android.animation.ValueAnimator
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.BackupManager
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.CangxiaViewModel
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.util.formatDateTime
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.material.icons.filled.Search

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
    var backupDialogOpen by remember { mutableStateOf(false) }
    var backupBusy by remember { mutableStateOf(false) }
    val backupStatus by viewModel.backupStatus.collectAsState()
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
    // Search input is debounced; keyword filtering runs on a background dispatcher so typing
    // stays smooth with many letters. Without a query the cheap tag/sort result is used directly.
    var debouncedQuery by remember { mutableStateOf("") }
    LaunchedEffect(query) {
        if (query.isBlank()) debouncedQuery = "" else {
            delay(SEARCH_DEBOUNCE_MS)
            debouncedQuery = query
        }
    }
    val activeSearchTerms = remember(debouncedQuery) { searchTerms(debouncedQuery) }
    val unsearchedNotes = remember(notes, selectedTag, oldestFirst) { filterHomeNotes(notes, "", selectedTag, oldestFirst) }
    var searchedNotes by remember { mutableStateOf<List<Note>?>(null) }
    LaunchedEffect(notes, debouncedQuery, selectedTag, oldestFirst) {
        searchedNotes = if (debouncedQuery.isBlank()) null
        else withContext(Dispatchers.Default) { filterHomeNotes(notes, debouncedQuery, selectedTag, oldestFirst) }
    }
    val visibleNotes = if (debouncedQuery.isBlank()) unsearchedNotes else searchedNotes ?: unsearchedNotes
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
    val backupFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) scope.launch {
            backupBusy = true
            viewModel.enableAutoBackup(uri)
                .onSuccess { Toast.makeText(context, "自动备份已开启，已完成第一次备份", Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, "自动备份失败：${it.message ?: "文件夹不可写"}", Toast.LENGTH_LONG).show() }
            backupBusy = false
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
        DeleteSelectionDialog(
            count = selectedNoteIds.size,
            onConfirm = {
                val ids = selectedNoteIds.toList()
                deleteSelectionOpen = false
                scope.launch {
                    ids.forEach { viewModel.deleteNote(it) }
                    selectedNoteIds = emptySet(); selectionMode = false
                    Toast.makeText(context, "已删除 ${ids.size} 条记录", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { deleteSelectionOpen = false },
        )
    }

    if (tagBrowserOpen) {
        TagBrowserDialog(
            notes = notes,
            onOpenTag = { tag -> selectedTag = tag; query = ""; searchOpen = false; viewMode = "list"; tagBrowserOpen = false },
            onRenameTag = { tag -> renameTagSource = tag; renameTagInput = tag },
            onDeleteTag = { tag -> deleteTagTarget = tag },
            onDismiss = { tagBrowserOpen = false },
        )
    }
    renameTagSource?.let { oldTag ->
        RenameTagDialog(
            input = renameTagInput,
            onInputChange = { renameTagInput = it },
            onSave = {
                val newTag = renameTagInput.trim().removePrefix("#")
                scope.launch { runCatching { viewModel.renameTag(oldTag, newTag) }.onFailure { Toast.makeText(context, "标签未能更新", Toast.LENGTH_LONG).show() } }
                if (selectedTag == oldTag) selectedTag = newTag
                renameTagSource = null
            },
            onDismiss = { renameTagSource = null },
        )
    }
    deleteTagTarget?.let { tag ->
        DeleteTagDialog(
            tag = tag,
            onConfirm = {
                scope.launch { runCatching { viewModel.deleteTag(tag) }.onFailure { Toast.makeText(context, "标签未能移除", Toast.LENGTH_LONG).show() } }
                if (selectedTag == tag) selectedTag = null
                deleteTagTarget = null
            },
            onDismiss = { deleteTagTarget = null },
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
        SettingsDialog(
            section = settingsSection,
            diaryLockEnabled = diaryLockEnabled,
            onDiaryLockChange = onDiaryLockChange,
            onPaletteChange = onPaletteChange,
            onDismiss = { settingsOpen = false },
        )
    }
    if (backupDialogOpen) {
        BackupDialog(
            status = backupStatus,
            busy = backupBusy,
            onExport = { exportLauncher.launch("cangxia-backup.zip") },
            onRestore = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) },
            onAutoBackupChange = { enabled ->
                if (enabled) backupFolderLauncher.launch(null)
                else {
                    viewModel.disableAutoBackup()
                    Toast.makeText(context, "已关闭自动备份，已有的备份文件会保留", Toast.LENGTH_SHORT).show()
                }
            },
            onChangeFolder = { backupFolderLauncher.launch(null) },
            onBackupNow = {
                scope.launch {
                    backupBusy = true
                    viewModel.runAutoBackupNow()
                        .onSuccess { Toast.makeText(context, "已备份到文件夹", Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, "备份失败：${it.message ?: "文件夹不可写"}", Toast.LENGTH_LONG).show() }
                    backupBusy = false
                }
            },
            onDismiss = { backupDialogOpen = false },
        )
    }
    restoreSummary?.let { summary ->
        fun restore(replaceConflicts: Boolean) {
            val uri = restoreUri
            restoreSummary = null
            restoreUri = null
            if (uri != null) scope.launch {
                runCatching { viewModel.restoreBackup(uri, replaceConflicts) }
                    .onSuccess { result ->
                        val message = if (replaceConflicts) "已恢复 ${result.imported} 条，替换 ${result.replaced} 条，跳过 ${result.skipped} 条"
                            else "已恢复 ${result.imported} 条，跳过 ${result.skipped} 条重复记录"
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
                    .onFailure { Toast.makeText(context, "恢复失败：${it.message ?: "备份无效"}", Toast.LENGTH_LONG).show() }
            }
        }
        RestoreSummaryDialog(
            summary = summary,
            onSkipDuplicates = { restore(false) },
            onReplaceConflicts = { restore(true) },
            onDismiss = { restoreSummary = null; restoreUri = null },
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HomeDrawerContent(
                allNotesSelected = viewMode == "list" && query.isBlank(),
                mediaSelected = viewMode == "media",
                onAllNotes = {
                    viewMode = "list"; query = ""; selectedTag = null; searchOpen = false
                    scope.launch { drawerState.close() }
                },
                onCalendar = { scope.launch { drawerState.close(); onCalendarClick() } },
                onMedia = { viewMode = "media"; scope.launch { drawerState.close() } },
                onAppearance = { settingsSection = "appearance"; settingsOpen = true; scope.launch { drawerState.close() } },
                onSecurity = { settingsSection = "security"; settingsOpen = true; scope.launch { drawerState.close() } },
                onTags = { tagBrowserOpen = true; scope.launch { drawerState.close() } },
                onBackup = { scope.launch { drawerState.close() }; backupDialogOpen = true },
                onExportText = { scope.launch { drawerState.close(); exportTextLauncher.launch("仓匣-记录.txt") } },
                onInstallUpdate = {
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
                },
                onShare = {
                    scope.launch { drawerState.close() }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "我在用「仓匣」记录和收藏文字：从信封开始写，把日记收进信桶里。")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "分享仓匣"))
                },
                onAbout = { settingsSection = "about"; settingsOpen = true; scope.launch { drawerState.close() } },
            )
        },
    ) {
    Scaffold(
        containerColor = CangxiaBackground,
        topBar = {
            HomeTopBar(
                onOpenDrawer = { scope.launch { drawerState.open() } },
                searchOpen = searchOpen,
                onToggleSearch = { searchOpen = !searchOpen; if (!searchOpen) query = "" },
                query = query,
                onQueryChange = { query = it },
                onCalendarClick = onCalendarClick,
                mindMapGrouping = mindMapGrouping,
                oldestFirst = oldestFirst,
                onViewModeChange = { viewMode = it },
                onToggleMindMapGrouping = { mindMapGrouping = if (mindMapGrouping == "tag") "time" else "tag" },
                onToggleSort = { oldestFirst = !oldestFirst },
                selectionMode = selectionMode,
                selectedCount = selectedNoteIds.size,
                allCandidatesSelected = selectionCandidates.isNotEmpty() && selectionCandidates.all { it.id in selectedNoteIds },
                onExitSelection = { selectionMode = false; selectedNoteIds = emptySet() },
                onToggleSelectAll = {
                    val ids = selectionCandidates.map { it.id }
                    selectedNoteIds = if (ids.all { it in selectedNoteIds }) emptySet() else selectAllNotes(ids)
                },
                onDeleteSelected = { if (selectedNoteIds.isNotEmpty()) deleteSelectionOpen = true },
                showBackupReminder = backupStatus?.showReminder == true,
                onReminderBackup = { backupDialogOpen = true },
                onReminderDismiss = { viewModel.dismissBackupReminder() },
            )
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
                                NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds, searchTerms = activeSearchTerms)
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
                            items(taggedNotes, key = { "${tag}-${it.id}" }) { note -> NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds, searchTerms = activeSearchTerms)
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
                                    Box(Modifier.weight(1f)) { NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds, searchTerms = activeSearchTerms) }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }
                    else -> items(visibleNotes, key = { it.id }) { note ->
                        NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds, searchTerms = activeSearchTerms)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
    }
}
