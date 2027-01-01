package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.ui.theme.OpaqueOverlayDialog

import com.zilo1002.cangxia.util.formatAs

import com.zilo1002.cangxia.util.DateStyle

import com.zilo1002.cangxia.util.trPlural

import com.zilo1002.cangxia.util.tr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.BackupManager
import com.zilo1002.cangxia.data.FormatRestore
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.CommentGroups
import com.zilo1002.cangxia.data.Warehouse
import com.zilo1002.cangxia.data.WarehouseTree
import com.zilo1002.cangxia.ui.CangxiaViewModel
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import androidx.compose.runtime.saveable.listSaver
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.ui.editor.features.rememberFontFamily
import com.zilo1002.cangxia.ui.theme.readingCardFontKey
import com.zilo1002.cangxia.ui.theme.cardContentInkOnGround
import com.zilo1002.cangxia.ui.theme.themeBackdrop
import com.zilo1002.cangxia.ui.theme.themeGlassBlur
import com.zilo1002.cangxia.ui.theme.themeGlassWash
import com.zilo1002.cangxia.ui.theme.themeCardSurfaceColor
import com.zilo1002.cangxia.ui.theme.opaqueOver
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.userThemePicture
import com.zilo1002.cangxia.ui.theme.toHexRgb
import com.zilo1002.cangxia.ui.theme.isPaperMinimal
import com.zilo1002.cangxia.ui.theme.isLighthouseLetter
import com.zilo1002.cangxia.ui.theme.isSunsetPostbox
import com.zilo1002.cangxia.ui.theme.isChristmasB
import com.zilo1002.cangxia.ui.theme.isDeskCreamPink
import com.zilo1002.cangxia.ui.theme.isNeoBrutalism
import com.zilo1002.cangxia.ui.theme.isPlushStarBlue
import com.zilo1002.cangxia.ui.theme.hasGlobalThemeChrome
import com.zilo1002.cangxia.ui.theme.globalThemeCardShadow
import com.zilo1002.cangxia.ui.theme.plushStitchEdge
import com.zilo1002.cangxia.ui.theme.DeskRoseDeep
import com.zilo1002.cangxia.ui.theme.DeskStickyYellow
import com.zilo1002.cangxia.ui.theme.NeoEmphasis
import com.zilo1002.cangxia.ui.theme.NeoKeyYellow
import com.zilo1002.cangxia.ui.theme.NeoOutline
import com.zilo1002.cangxia.ui.theme.PlushDeepSea
import com.zilo1002.cangxia.ui.theme.PlushEarPink
import com.zilo1002.cangxia.ui.theme.OutlinedThemeIcon
import com.zilo1002.cangxia.ui.theme.readableInk
import com.zilo1002.cangxia.ui.theme.PaperMinimalEnvelopeBackground
import com.zilo1002.cangxia.ui.theme.PaperMinimalWaxSeal
import java.time.LocalDate
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Person
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaInkOnThemeBackdrop
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import android.net.Uri
import android.widget.Toast
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.material.icons.filled.Search

/**
 * Home list = the letter bucket. Newest first by creation time.
 * The orange + button opens the editor directly (no envelope step since 1.5.7).
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: CangxiaViewModel,
    onCreateClick: () -> Unit,
    /** 2.0.1: long-press on + → 普通笔记 / 清单. */
    /** 2.2.0: long-press ➕ → 模板市集. */
    onOpenTemplateMarket: () -> Unit = onCreateClick,
    onNoteClick: (Note) -> Unit,
    onStackNoteClick: (Note) -> Unit,
    onCalendarClick: () -> Unit,
    onPaletteChange: (String) -> Unit,
    diaryLockEnabled: Boolean,
    onDiaryLockChange: (Boolean) -> Unit,
    twoPaneToggleVisible: Boolean = false,
    twoPaneEnabled: Boolean = false,
    onTwoPaneChange: (Boolean) -> Unit = {},
    onAboutClick: () -> Unit = {},
    /** 2.3.0 使用手册. */
    onManualClick: () -> Unit = {},
    onTrashClick: () -> Unit = {},
    onUpdateBannerOpen: () -> Unit = {},
) {
    val updateBanner by viewModel.updateBanner.collectAsState()
    val notesRaw by viewModel.notes.collectAsState()
    // 2.2.9 笔记连线密码: lists and cards show a locked letter's title and a lock, never its text or pictures.
    val notes = remember(notesRaw) { notesRaw.map { com.zilo1002.cangxia.data.NoteLock.masked(it, tr(R.string.note_locked_preview)) } }
    val lockedIds = remember(notesRaw) { notesRaw.filter { it.lockHash.isNotEmpty() }.map { it.id }.toSet() }
    // 2.5.1.7 邮仓 / 评论 / 夜间 / 应用锁状态
    val warehouses by viewModel.warehouses.collectAsState()
    val allComments by viewModel.allComments.collectAsState()
    val selectedWarehouseId by viewModel.selectedWarehouse.collectAsState()
    val nightMode by viewModel.nightMode.collectAsState()
    val appLockEnabled by viewModel.appLockEnabled.collectAsState()
    val appQuestions by viewModel.appSecurityQuestions.collectAsState()
    val commentsByNote = remember(allComments) { CommentGroups.byNote(allComments) }
    val homeScrollTop by viewModel.homeScrollTop.collectAsState()
    val galleryAttachmentsRaw by viewModel.galleryAttachments.collectAsState()
    val galleryAttachments = remember(galleryAttachmentsRaw, lockedIds) { galleryAttachmentsRaw.filter { it.noteId !in lockedIds } }
    val allAttachments by viewModel.allAttachments.collectAsState()
    val attachmentsByNote = remember(allAttachments, lockedIds) { allAttachments.filter { it.noteId !in lockedIds }.groupBy { it.noteId } }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // 2.5.2.7: one shared importance saver for every home view (all note types and templates).
    // 2.5.2.8: 四套全局主题设计稿里的底部提示条（已标为重要 N · 撤销）——系统 Toast 不能换色，
    // 用 Scaffold 的 SnackbarHost 落专用面并带撤销；其它主题用默认 Snackbar，行为一致只是外观默认。
    val importanceSnackbarHostState = remember { SnackbarHostState() }
    val setNoteImportance: (Long, Int) -> Unit = { id, level ->
        val previous = notesRaw.firstOrNull { it.id == id }?.importance ?: 0
        scope.launch {
            viewModel.setNoteImportance(id, level)
            if (level != previous) {
                val message = if (level == 0) {
                    context.getString(R.string.importance_hint_cleared)
                } else {
                    context.getString(R.string.importance_hint_set, level)
                }
                val result = importanceSnackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = context.getString(R.string.m2_draw_undo),
                    duration = SnackbarDuration.Short,
                    withDismissAction = true,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.setNoteImportance(id, previous)
                }
            }
        }
    }
    var backupDialogOpen by remember { mutableStateOf(false) }
    var newWarehouseParent by remember { mutableStateOf<Long?>(null) }
    var renameWarehouseTarget by remember { mutableStateOf<Warehouse?>(null) }
    var deleteWarehouseTarget by remember { mutableStateOf<Warehouse?>(null) }
    var moveDialogOpen by remember { mutableStateOf(false) }
    var exportDialogOpen by remember { mutableStateOf(false) }
    var pendingExportIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingExportFormat by remember { mutableStateOf("zip") }
    var appLockDialogOpen by remember { mutableStateOf(false) }
    var clearCacheSize by remember { mutableStateOf<Long?>(null) }
    // Entry-frame isolation: these two overlays' open flags live in state
    // holders read ONLY inside their tiny host composables below, never in
    // HomeScreen's own scope. Reading them here made flipping either flag
    // recompose this whole ~2000-line body (every remember check, lambda and
    // drawer/scaffold parameter) in the very frame the overlay first
    // composes - half the entry frame-skip on tapping 编辑 / 开屏动画.
    val splashOpenState = remember { mutableStateOf(false) }
    val userThemeOpenState = remember { mutableStateOf(false) }
    val userThemeSavedIdState = remember { mutableStateOf<String?>(null) }
    var backupBusy by remember { mutableStateOf(false) }
    val backupStatus by viewModel.backupStatus.collectAsState()
    val eyeAutoEnabled by viewModel.eyeAutoEnabled.collectAsState()
    val eyeAutoStartMinute by viewModel.eyeAutoStartMinute.collectAsState()
    val eyeAutoEndMinute by viewModel.eyeAutoEndMinute.collectAsState()
    var tagBrowserOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var settingsSection by remember { mutableStateOf("about") }
    // 2.2.3: the chosen tag (the 标签分类 row on top of the list views) is kept across launches.
    val tagBarPreference = remember { HomeTagBarPreference(context.getSharedPreferences("cangxia_preferences", android.content.Context.MODE_PRIVATE)) }
    var selectedTag by rememberSaveable { mutableStateOf(tagBarPreference.selected()) }
    var tagBarOpen by rememberSaveable { mutableStateOf(tagBarPreference.isOpen()) }
    LaunchedEffect(selectedTag) {
        tagBarPreference.setSelected(selectedTag)
        // A tag picked elsewhere (标签管理) opens the row so the filter is never hidden.
        if (selectedTag != null && !tagBarOpen) { tagBarOpen = true; tagBarPreference.setOpen(true) }
    }
    var renameTagSource by remember { mutableStateOf<String?>(null) }
    var renameTagInput by remember { mutableStateOf("") }
    var deleteTagTarget by remember { mutableStateOf<String?>(null) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    // Saved instance state may still hold 1.5.x's "stack" (信封叠放, the random draw): it opens as 信封抽取.
    // 1.6.3: the list-type layout (列表 / 网格 / 表格 / 动态) is remembered across launches; the pile, draw and
    // media views are not, so the app never reopens on them.
    val preferences = remember { context.getSharedPreferences("cangxia_preferences", android.content.Context.MODE_PRIVATE) }
    val layoutPreference = remember(preferences) { HomeLayoutPreference(preferences) }
    val momentsGridPreference = remember(preferences) { MomentsGridPreference(preferences) }
    var momentsGridSlots by remember { mutableIntStateOf(momentsGridPreference.get()) }
    val momentsDynamicBackgroundPreference = remember(preferences) { MomentsDynamicBackgroundPreference(preferences) }
    var momentsDynamicBackgroundEnabled by remember { mutableStateOf(momentsDynamicBackgroundPreference.get()) }
    val signaturePreference = remember(preferences) { SignaturePreference(preferences) }
    var signature by remember { mutableStateOf(signaturePreference.get()) }
    val avatarPreference = remember(preferences) { ProfileAvatarPreference(preferences) }
    var profileAvatarFile by remember { mutableStateOf(avatarPreference.get()) }
    val momentsCoverPreference = remember(preferences) { MomentsCoverPreference(preferences) }
    var momentsCoverPath by remember { mutableStateOf(momentsCoverPreference.path()) }
    var momentsCoverKind by remember { mutableStateOf(momentsCoverPreference.kind()) }
    var momentsCoverFramePath by remember { mutableStateOf(momentsCoverPreference.framePath()) }
    val momentsCoverVideoTransformPreference = remember(preferences) { MomentsCoverVideoTransformPreference(preferences) }
    var momentsCoverVideoTransform by remember(momentsCoverPath) {
        mutableStateOf(momentsCoverVideoTransformPreference.get(momentsCoverPath))
    }
    LaunchedEffect(momentsCoverPath, momentsCoverKind, momentsCoverVideoTransform) {
        val path = momentsCoverPath
        if (momentsCoverKind == "video" && !path.isNullOrBlank()) {
            kotlinx.coroutines.delay(250)
            momentsCoverVideoTransformPreference.set(path, momentsCoverVideoTransform)
        }
    }
    // Older saved video covers predate the persistent representative-frame cache; create it once on upgrade.
    LaunchedEffect(momentsCoverPath, momentsCoverKind, momentsCoverFramePath) {
        val video = momentsCoverPath
        if (momentsCoverKind == "video" && !video.isNullOrBlank() && momentsCoverFramePath.isNullOrBlank()) {
            val frame = withContext(Dispatchers.IO) { MomentsCoverFrame.extractAndStore(context, video) }
            if (!frame.isNullOrBlank() && momentsCoverPath == video) {
                momentsCoverFramePath = frame
                momentsCoverPreference.set(video, "video", frame)
            }
        }
    }
    // 2.5.2.7: decode the moments cover while HomeScreen stays composed across view switches, so
    // switching into 朋友圈视图 renders the finished background on its first frame instead of
    // showing the palette surface while the header decodes it on entry.
    val preloadedMomentsCoverBitmap by produceState<ImageBitmap?>(null, momentsCoverPath, momentsCoverKind, momentsCoverFramePath) {
        value = withContext(Dispatchers.IO) {
            runCatching { loadMomentsCoverBitmap(context, momentsCoverPath, momentsCoverKind, momentsCoverFramePath) }.getOrNull()
        }
    }
    var viewMode by rememberSaveable(stateSaver = HomeViewModeSaver) { mutableStateOf(layoutPreference.get()) }
    fun chooseViewMode(mode: String) {
        viewMode = mode
        layoutPreference.remember(mode)
    }
    // 2.2.4 排序: the order chosen from the 排序 button, kept across launches.
    val sortPreference = remember(preferences) { HomeSortPreference(preferences) }
    var homeSort by remember { mutableStateOf(sortPreference.get()) }
    // 2.4.1 grouping: the sectioning chosen from the menu below sort, kept across launches.
    val groupPreference = remember(preferences) { HomeGroupPreference(preferences) }
    var homeGroup by remember { mutableStateOf(groupPreference.get()) }
    var dateGrouping by rememberSaveable { mutableStateOf("day") }
    val timelineGranularityPreference = remember(preferences) { TimelineGranularityPreference(preferences) }
    var timelineGranularity by remember { mutableStateOf(timelineGranularityPreference.get()) }
    fun chooseTimelineGranularity(option: TimelineGranularity) {
        timelineGranularity = option
        timelineGranularityPreference.remember(option)
    }
    // 2.5.1.1 三级红点: the silent check runs when the home screen appears, so the ☰ button and the
    // drawer entry can light up before 关于仓匣 is ever opened. 2.5.1.5: it also re-runs on ON_RESUME
    // (returning to a still-composed home screen), is throttled only by a short interval from the last
    // successful fetch, and records that timestamp only after a successful fetch — a release published
    // later the same day is therefore discovered without any tap, and a failed check neither lights a
    // dot nor clears a known pending one.
    val installedUpdateVersion = remember { com.zilo1002.cangxia.data.UpdateNotice.installedVersion(context) }
    var pendingUpdateVersion by remember { mutableStateOf(com.zilo1002.cangxia.data.UpdateNotice.pendingVersion(context)) }
    var seenUpdateVersion by remember { mutableStateOf(com.zilo1002.cangxia.data.UpdateNotice.seenVersion(context)) }
    val showUpdateRedDot = com.zilo1002.cangxia.data.UpdateNotice.shouldShowRedDot(installedUpdateVersion, pendingUpdateVersion, seenUpdateVersion)
    var silentCheckTick by remember { mutableIntStateOf(0) }
    val updateLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(updateLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) silentCheckTick++
        }
        updateLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { updateLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(silentCheckTick) {
        if (silentCheckTick == 0) return@LaunchedEffect
        if (!com.zilo1002.cangxia.data.UpdateNotice.shouldRunSilentCheck(context, System.currentTimeMillis())) return@LaunchedEffect
        val release = withContext(Dispatchers.IO) { runCatching { com.zilo1002.cangxia.data.OnlineUpdate.fetchLatest(context) }.getOrNull() } ?: return@LaunchedEffect
        com.zilo1002.cangxia.data.UpdateNotice.recordSilentCheck(context, System.currentTimeMillis())
        if (com.zilo1002.cangxia.data.compareVersionNames(release.versionName, installedUpdateVersion) > 0) {
            com.zilo1002.cangxia.data.UpdateNotice.recordDiscovered(context, release.versionName)
            pendingUpdateVersion = release.versionName
        } else {
            com.zilo1002.cangxia.data.UpdateNotice.clearDiscovered(context)
            pendingUpdateVersion = null
            seenUpdateVersion = null
        }
    }
    // 2.5.1.1 timeline phone place: refreshed only when the settings switch is on. 2.5.1.2: the
    // timeline header carries a visible chooser row (the settings switch alone left the weather/
    // place line undiscoverable in 2.5.1.1) — 手机定位 (asked only when the writer taps it) or a
    // hand-typed place; manual wins while chosen. Re-read switch + choice when settings closes.
    var timelineSyncEnabled by remember { mutableStateOf(com.zilo1002.cangxia.data.DevicePlaceStore.syncEnabled(context)) }
    var deviceTimelinePlace by remember { mutableStateOf<com.zilo1002.cangxia.data.PhotoLocation?>(null) }
    var timelinePlaceChoice by remember { mutableStateOf(com.zilo1002.cangxia.data.DevicePlaceStore.choice(context)) }
    var placeChooserOpen by remember { mutableStateOf(false) }
    var placeManualOpen by remember { mutableStateOf(false) }
    var placeManualText by remember { mutableStateOf("") }
    var placeManualError by remember { mutableStateOf<String?>(null) }
    var placeManualBusy by remember { mutableStateOf(false) }
    // 2.5.1.5 手机定位修复: explicit re-fetch ticks. The refresh effect below used to key only on
    // (syncEnabled, source) — granting permission or re-picking the phone in the chooser set the
    // same values, the effect never re-ran, and no fresh position was ever fetched.
    var timelinePlaceRefreshTick by remember { mutableIntStateOf(0) }
    var timelinePlaceNoticeRequested by remember { mutableStateOf(false) }
    var showTimelinePlaceUpdated by remember { mutableStateOf(false) }
    val timelinePlacePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants.values.any { it }) {
            com.zilo1002.cangxia.data.DevicePlaceStore.setDeviceEnabled(context, true)
            timelineSyncEnabled = true
            timelinePlaceChoice = com.zilo1002.cangxia.data.DevicePlaceStore.choice(context)
            timelinePlaceNoticeRequested = true
            timelinePlaceRefreshTick++
        } else {
            timelinePlaceNoticeRequested = false
            showTimelinePlaceUpdated = false
            com.zilo1002.cangxia.data.DevicePlaceStore.setDeviceEnabled(context, false)
            timelineSyncEnabled = false
            timelinePlaceChoice = com.zilo1002.cangxia.data.DevicePlaceStore.choice(context)
            android.widget.Toast.makeText(context, tr(R.string.timeline_place_denied), android.widget.Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(settingsOpen) {
        if (!settingsOpen) {
            timelineSyncEnabled = com.zilo1002.cangxia.data.DevicePlaceStore.syncEnabled(context)
            timelinePlaceChoice = com.zilo1002.cangxia.data.DevicePlaceStore.choice(context)
            timelinePlaceRefreshTick++
        }
    }
    LaunchedEffect(timelineSyncEnabled, timelinePlaceChoice.source, timelinePlaceRefreshTick) {
        val reportThisRefresh = timelinePlaceNoticeRequested && timelineSyncEnabled &&
            timelinePlaceChoice.source == com.zilo1002.cangxia.data.TimelinePlaceSource.DEVICE
        timelinePlaceNoticeRequested = false
        showTimelinePlaceUpdated = false
        if (timelineSyncEnabled) {
            val explicit = timelinePlaceRefreshTick > 0
            val outcome = withContext(Dispatchers.IO) {
                com.zilo1002.cangxia.data.DevicePlaceStore.refreshWithOutcome(context, force = explicit)
            }
            deviceTimelinePlace = outcome.place
            if (com.zilo1002.cangxia.data.TimelinePlaceLogic.shouldShowLocationUpdatedNotice(
                    userRequested = reportThisRefresh,
                    deviceSyncEnabled = timelineSyncEnabled,
                    source = timelinePlaceChoice.source,
                    outcome = outcome,
                )) {
                showTimelinePlaceUpdated = true
                kotlinx.coroutines.delay(2200)
                showTimelinePlaceUpdated = false
            }
        } else {
            deviceTimelinePlace = null
        }
    }
    val effectiveTimelinePlace = com.zilo1002.cangxia.data.TimelinePlaceLogic.effective(
        timelinePlaceChoice, deviceTimelinePlace, timelineSyncEnabled,
    )
    var selectionMode by rememberSaveable { mutableStateOf(false) }
    var selectedNoteIds by rememberSaveable(stateSaver = SelectedNoteIdsSaver) { mutableStateOf<Set<Long>>(emptySet()) }
    // 2.2.6: in multi-select the system back key / gesture leaves selection (clears it, stays on the list); the bar has ✘ at its top left.
    androidx.activity.compose.BackHandler(enabled = selectionMode) { selectionMode = false; selectedNoteIds = emptySet() }
    // Drawer open: back closes it and stays on home instead of leaving the app.
    androidx.activity.compose.BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.snapTo(DrawerValue.Closed) } }
    // 2.0.9: letters deleted or moved elsewhere drop out of the selection.
    LaunchedEffect(notes) {
        if (notes.isNotEmpty() && selectedNoteIds.isNotEmpty()) {
            val alive = notes.mapTo(HashSet()) { it.id }
            val kept = selectedNoteIds.filterTo(HashSet()) { it in alive }
            if (kept.size != selectedNoteIds.size) selectedNoteIds = kept
        }
    }
    // 2.0.9: letters that have been in the trash for 30 days are cleared whenever 仓匣 comes back to the front.
    val trashLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(trashLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) viewModel.purgeExpiredTrash()
        }
        trashLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { trashLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var deleteSelectionOpen by remember { mutableStateOf(false) }
    var bulkTagsOpen by remember { mutableStateOf(false) }
    var bulkLockOpen by remember { mutableStateOf(false) }
    var mindMapGrouping by rememberSaveable { mutableStateOf("tag") }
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
    // 2.5.1.7 邮仓过滤: 0 = 全部记录看全部, 选中的仓只看直属笔记 (masked 列表保留 warehouseId)
    val warehouseNotes = remember(notes, selectedWarehouseId) { WarehouseTree.visibleNotes(notes, selectedWarehouseId) }
    val allTags = remember(warehouseNotes) { HomeTagBar.allTags(warehouseNotes) }
    // A remembered tag no letter carries any more goes back to 全部 (once the letters have loaded).
    LaunchedEffect(allTags) {
        if (warehouseNotes.isNotEmpty() && selectedTag != null && HomeTagBar.validSelection(selectedTag, allTags) == null) selectedTag = null
    }
    val unsearchedNotes = remember(warehouseNotes, selectedTag, homeSort) { filterHomeNotes(warehouseNotes, "", selectedTag, homeSort) }
    var searchedNotes by remember { mutableStateOf<List<Note>?>(null) }
    LaunchedEffect(warehouseNotes, debouncedQuery, selectedTag, homeSort) {
        searchedNotes = if (debouncedQuery.isBlank()) null
        else withContext(Dispatchers.Default) { filterHomeNotes(warehouseNotes, debouncedQuery, selectedTag, homeSort) }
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
    // 2.5.5.1: a multi-file selection plans first; backups keep the one-backup conflict dialog,
    // single files import one-by-one afterwards, and the final counts/failures land in one summary.
    var pendingImportPlan by remember { mutableStateOf<FormatRestore.BatchPlan?>(null) }
    var multiImportSummary by remember { mutableStateOf<String?>(null) }

    fun releaseImportPermissions(uris: List<Uri>) {
        uris.forEach { uri ->
            runCatching { context.contentResolver.releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        }
    }

    suspend fun finishMultiImport(
        plan: FormatRestore.BatchPlan,
        backupResult: BackupManager.RestoreResult?,
        backupFailures: List<FormatRestore.ImportFailure>,
        backupsSkipped: Int,
        backupCancelled: Boolean,
        replaceConflicts: Boolean,
    ) {
        try {
            val singles = viewModel.restoreImportSingles(plan.singles)
            val failures = plan.failures + backupFailures + singles.failures
            val lines = mutableListOf(tr(R.string.import_batch_summary, singles.importedFiles, singles.importedNotes, failures.size))
            if (backupResult != null) {
                lines += if (replaceConflicts) tr(R.string.restore_result_replace, backupResult.imported, backupResult.replaced, backupResult.skipped)
                    else tr(R.string.restore_result_skip, backupResult.imported, backupResult.skipped)
            }
            if (backupsSkipped > 0) lines += tr(R.string.import_batch_backup_skipped, backupsSkipped)
            if (backupCancelled) lines += tr(R.string.import_batch_backup_cancelled)
            failures.forEach { lines += "${it.name}: ${it.message}" }
            multiImportSummary = lines.joinToString("\n")
        } finally {
            releaseImportPermissions(
                plan.singles.map { it.source } + plan.backups.map { it.source } +
                    plan.failures.mapNotNull { it.source }
            )
        }
    }
    // 2.5.1.7 二层导出: Zip(全保真) / pdf / epub 三个保存启动器, 目标由 pendingExport* 在回调时读当前状态
    val zipExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            runCatching { viewModel.exportSelected(uri, pendingExportIds, "zip") }
                .onSuccess { Toast.makeText(context, tr(R.string.backup_exported), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, tr(R.string.export_failed, it.message ?: tr(R.string.error_file_not_writable)), Toast.LENGTH_LONG).show() }
        }
    }
    val pdfExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) scope.launch {
            runCatching { viewModel.exportSelected(uri, pendingExportIds, "pdf") }
                .onSuccess { Toast.makeText(context, tr(R.string.export_book_done), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, tr(R.string.export_failed, it.message ?: tr(R.string.error_file_not_writable)), Toast.LENGTH_LONG).show() }
        }
    }
    val txtExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) scope.launch {
            runCatching { viewModel.exportSelected(uri, pendingExportIds, "txt") }
                .onSuccess { Toast.makeText(context, tr(R.string.export_book_done), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, tr(R.string.export_failed, it.message ?: tr(R.string.error_file_not_writable)), Toast.LENGTH_LONG).show() }
        }
    }
    val epubExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/epub+zip")) { uri ->
        if (uri != null) scope.launch {
            runCatching { viewModel.exportSelected(uri, pendingExportIds, "epub") }
                .onSuccess { Toast.makeText(context, tr(R.string.export_book_done), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, tr(R.string.export_failed, it.message ?: tr(R.string.error_file_not_writable)), Toast.LENGTH_LONG).show() }
        }
    }
    // 2.5.5.1: one selection may carry several files. A single pick keeps the existing
    // inspect -> summary dialog -> restore path exactly; several picks go through the batch plan.
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val picked = uris.distinct()
        if (picked.isEmpty()) return@rememberLauncherForActivityResult
        if (picked.size == 1) {
            val uri = picked.single()
            scope.launch {
                runCatching { viewModel.inspectBackup(uri) }
                    .onSuccess { summary -> restoreUri = uri; restoreSummary = summary }
                    // 2.5.2.9: a categorized single-file import error speaks for itself; only a real
                    // backup failure keeps the backup wording.
                    .onFailure { error ->
                        val message = (error as? FormatRestore.ImportException)?.message
                            ?: tr(R.string.backup_unreadable, error.message ?: tr(R.string.error_invalid_format))
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
            }
        } else {
            picked.forEach { uri ->
                runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            }
            scope.launch {
                val plan = viewModel.planImportBatch(picked)
                var backupFailures = emptyList<FormatRestore.ImportFailure>()
                var backupsSkipped = 0
                when (FormatRestore.batchBackupAction(plan.backups.size)) {
                    FormatRestore.BatchBackupAction.RESTORE_ONE -> {
                        val item = plan.backups.single()
                        var summary: BackupManager.Summary? = null
                        try {
                            summary = viewModel.inspectBackup(item.source)
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            val message = (e as? FormatRestore.ImportException)?.message
                                ?: tr(R.string.backup_unreadable, e.message ?: tr(R.string.error_invalid_format))
                            backupFailures = listOf(FormatRestore.ImportFailure(item.name, FormatRestore.ImportErrorKind.PARSE, message, source = item.source))
                        }
                        if (summary != null) {
                            pendingImportPlan = plan
                            restoreUri = item.source
                            restoreSummary = summary
                            return@launch
                        }
                    }
                    FormatRestore.BatchBackupAction.SKIP_MULTIPLE -> backupsSkipped = plan.backups.size
                    FormatRestore.BatchBackupAction.NONE -> {}
                }
                finishMultiImport(plan, null, backupFailures, backupsSkipped, false, false)
            }
        }
    }
    val profileAvatarLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val copied = withContext(Dispatchers.IO) { com.zilo1002.cangxia.data.MediaFiles.copyUri(context, uri) }
            if (copied != null) {
                val old = profileAvatarFile
                profileAvatarFile = copied
                avatarPreference.set(copied)
                if (!old.isNullOrBlank() && old != copied) com.zilo1002.cangxia.data.MediaFiles.delete(context, old)
            } else Toast.makeText(context, tr(R.string.profile_media_failed), Toast.LENGTH_LONG).show()
        }
    }
    val momentsCoverLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val kind = if (context.contentResolver.getType(uri).orEmpty().startsWith("video/")) "video" else "photo"
            val copied = withContext(Dispatchers.IO) { com.zilo1002.cangxia.data.MediaFiles.copyUri(context, uri) }
            if (copied != null) {
                val frame = if (kind == "video") withContext(Dispatchers.IO) { MomentsCoverFrame.extractAndStore(context, copied) } else null
                val old = momentsCoverPath
                val oldFrame = momentsCoverFramePath
                momentsCoverPath = copied
                momentsCoverKind = kind
                momentsCoverFramePath = frame
                momentsCoverPreference.set(copied, kind, frame)
                if (!old.isNullOrBlank() && old != copied) com.zilo1002.cangxia.data.MediaFiles.delete(context, old)
                if (!oldFrame.isNullOrBlank() && oldFrame != frame) com.zilo1002.cangxia.data.MediaFiles.delete(context, oldFrame)
            } else Toast.makeText(context, tr(R.string.profile_media_failed), Toast.LENGTH_LONG).show()
        }
    }
    val backupFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) scope.launch {
            backupBusy = true
            viewModel.enableAutoBackup(uri)
                .onSuccess { Toast.makeText(context, tr(R.string.auto_backup_on), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, tr(R.string.auto_backup_failed, it.message ?: tr(R.string.error_folder_not_writable)), Toast.LENGTH_LONG).show() }
            backupBusy = false
        }
    }
    if (deleteSelectionOpen) {
        DeleteSelectionDialog(
            count = selectedNoteIds.size,
            onConfirm = {
                val ids = selectedNoteIds.toList()
                deleteSelectionOpen = false
                scope.launch {
                    val moved = ids.count { runCatching { viewModel.deleteNote(it) }.getOrDefault(false) }
                    selectedNoteIds = emptySet(); selectionMode = false
                    Toast.makeText(context, trPlural(R.plurals.deleted_n_letters, moved), Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { deleteSelectionOpen = false },
        )
    }

    if (tagBrowserOpen) {
        TagBrowserDialog(
            notes = notes,
            onOpenTag = { tag -> selectedTag = tag; query = ""; searchOpen = false; viewMode = layoutPreference.get(); tagBrowserOpen = false },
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
                val newTag = com.zilo1002.cangxia.data.TagText.single(renameTagInput)
                // 2.0.8: the filter follows only once the rename is saved.
                scope.launch {
                    runCatching { viewModel.renameTag(oldTag, newTag) }
                        .onSuccess { if (selectedTag == oldTag) selectedTag = newTag }
                        .onFailure { Toast.makeText(context, tr(R.string.tag_update_failed), Toast.LENGTH_LONG).show() }
                }
                renameTagSource = null
            },
            onDismiss = { renameTagSource = null },
        )
    }
    deleteTagTarget?.let { tag ->
        DeleteTagDialog(
            tag = tag,
            onConfirm = {
                scope.launch {
                    runCatching { viewModel.deleteTag(tag) }
                        .onSuccess { if (selectedTag == tag) selectedTag = null }
                        .onFailure { Toast.makeText(context, tr(R.string.tag_remove_failed), Toast.LENGTH_LONG).show() }
                }
                deleteTagTarget = null
            },
            onDismiss = { deleteTagTarget = null },
        )
    }

    // 2.2.9 清理缓存: asks first (with the size), then frees only cache files and says how much.
    clearCacheSize?.let { bytes ->
        OpaqueOverlayDialog(
            ownWindow = true,
            onDismissRequest = { clearCacheSize = null },
            title = { ThemeText(tr(R.string.clear_cache), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = { ThemeText(tr(R.string.clear_cache_confirm, android.text.format.Formatter.formatShortFileSize(context, bytes)), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    clearCacheSize = null
                    scope.launch {
                        val freed = withContext(Dispatchers.IO) { com.zilo1002.cangxia.util.CacheCleaner.clear(context) }
                        Toast.makeText(context, tr(R.string.clear_cache_done, android.text.format.Formatter.formatShortFileSize(context, freed)), Toast.LENGTH_SHORT).show()
                    }
                }) { ThemeText(tr(R.string.clear_cache_action), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { clearCacheSize = null }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        )
    }
    // 2.5.1.2: timeline weather/place source chooser, opened only by tapping the timeline header
    // row (never on entering the timeline). Phone location asks its permission only here, on tap.
    if (placeChooserOpen) {
        OpaqueOverlayDialog(
            onDismissRequest = { placeChooserOpen = false },
            title = { ThemeText(tr(R.string.timeline_place_chooser_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = {
                Column {
                    androidx.compose.material3.TextButton(onClick = {
                        placeChooserOpen = false
                        if (com.zilo1002.cangxia.data.DevicePlaceStore.hasPermission(context)) {
                            com.zilo1002.cangxia.data.DevicePlaceStore.setDeviceEnabled(context, true)
                            timelineSyncEnabled = true
                            timelinePlaceChoice = com.zilo1002.cangxia.data.DevicePlaceStore.choice(context)
                            timelinePlaceNoticeRequested = true
                            timelinePlaceRefreshTick++
                        } else {
                            timelinePlacePermissionLauncher.launch(
                                arrayOf(
                                    android.Manifest.permission.ACCESS_COARSE_LOCATION,
                                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                                ),
                            )
                        }
                    }) { ThemeText(tr(R.string.timeline_place_use_device), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                    androidx.compose.material3.TextButton(onClick = {
                        placeChooserOpen = false
                        placeManualError = null
                        placeManualOpen = true
                    }) { ThemeText(tr(R.string.timeline_place_use_manual), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { placeChooserOpen = false }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
        )
    }
    if (placeManualOpen) {
        OpaqueOverlayDialog(
            onDismissRequest = { if (!placeManualBusy) placeManualOpen = false },
            title = { ThemeText(tr(R.string.timeline_place_manual_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = {
                Column {
                    androidx.compose.material3.OutlinedTextField(
                        value = placeManualText,
                        onValueChange = { placeManualText = it; placeManualError = null },
                        label = { ThemeText(tr(R.string.timeline_place_manual_hint), backgroundForOutline = MaterialTheme.colorScheme.surface) },
                        singleLine = true,
                        isError = placeManualError != null,
                        enabled = !placeManualBusy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    placeManualError?.let { error ->
                        ThemeText(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    val typed = placeManualText.trim()
                    if (typed.isEmpty()) {
                        placeManualError = tr(R.string.timeline_place_manual_empty)
                    } else if (!placeManualBusy) {
                        placeManualBusy = true
                        scope.launch {
                            val outcome = withContext(Dispatchers.IO) {
                                com.zilo1002.cangxia.data.DevicePlaceStore.geocodeName(context, typed)
                            }
                            placeManualBusy = false
                            when (outcome) {
                                is com.zilo1002.cangxia.data.DevicePlaceStore.GeocodeOutcome.Found -> {
                                    com.zilo1002.cangxia.data.DevicePlaceStore.chooseManual(context, outcome.place)
                                    timelinePlaceChoice = com.zilo1002.cangxia.data.DevicePlaceStore.choice(context)
                                    placeManualOpen = false
                                    placeManualText = ""
                                }
                                com.zilo1002.cangxia.data.DevicePlaceStore.GeocodeOutcome.NotFound ->
                                    placeManualError = tr(R.string.timeline_place_geo_failed)
                                com.zilo1002.cangxia.data.DevicePlaceStore.GeocodeOutcome.Unavailable ->
                                    placeManualError = tr(R.string.timeline_place_geo_unavailable)
                            }
                        }
                    }
                }) { ThemeText(tr(R.string.timeline_place_choose), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { if (!placeManualBusy) placeManualOpen = false }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
        )
    }
    SplashSettingsHost(splashOpenState)
    if (settingsOpen) {
        SettingsDialog(
            section = settingsSection,
            onPaletteChange = onPaletteChange,
            // 2.6.5.2: preload the editor's picture (IO) before opening, so the editor's first
            // frame is the whole page - picture and controls - never a half-filled shell.
            onCustomTheme = { scope.launch { withContext(Dispatchers.IO) { com.zilo1002.cangxia.ui.theme.UserTheme.preloadPicture(context, null) }; userThemeSavedIdState.value = null; userThemeOpenState.value = true; settingsOpen = false } },
            onCustomThemeForSaved = { id -> scope.launch { withContext(Dispatchers.IO) { com.zilo1002.cangxia.ui.theme.UserTheme.preloadPicture(context, id) }; userThemeSavedIdState.value = id; userThemeOpenState.value = true; settingsOpen = false } },
            onApplySavedTheme = { id -> if (com.zilo1002.cangxia.ui.theme.UserTheme.applySavedTheme(context, id)) onPaletteChange(com.zilo1002.cangxia.ui.theme.UserTheme.KEY) },
            eyeAutoEnabled = eyeAutoEnabled,
            onEyeAutoEnabledChange = viewModel::setEyeAutoEnabled,
            eyeAutoStartMinute = eyeAutoStartMinute,
            eyeAutoEndMinute = eyeAutoEndMinute,
            onEyeAutoStartChange = viewModel::setEyeAutoStartMinute,
            onEyeAutoEndChange = viewModel::setEyeAutoEndMinute,
            signature = signature,
            avatarFileName = profileAvatarFile,
            onChooseAvatar = { profileAvatarLauncher.launch(arrayOf("image/*")) },
            onRemoveAvatar = {
                profileAvatarFile?.let { com.zilo1002.cangxia.data.MediaFiles.delete(context, it) }
                profileAvatarFile = null
                avatarPreference.set(null)
            },
            onSignatureChange = { value ->
                signature = value.take(SignaturePreference.MAX_LENGTH)
                signaturePreference.set(signature)
            },
            nightMode = nightMode,
            onNightModeChange = viewModel::setNightMode,
            onAppLockClick = { settingsOpen = false; appLockDialogOpen = true },
            appLockEnabled = appLockEnabled,
            onRemoveAppLock = { viewModel.clearAppLock() },
            appLockQuestionsCount = appQuestions.size,
            onDismiss = { settingsOpen = false },
        )
    }
    if (backupDialogOpen) {
        BackupDialog(
            status = backupStatus,
            busy = backupBusy,
            onExport = { exportDialogOpen = true },
            onRestore = { importLauncher.launch(FormatRestore.IMPORT_MIME_TYPES) },
            onAutoBackupChange = { enabled ->
                if (enabled) backupFolderLauncher.launch(null)
                else {
                    viewModel.disableAutoBackup()
                    Toast.makeText(context, tr(R.string.auto_backup_off), Toast.LENGTH_SHORT).show()
                }
            },
            onChangeFolder = { backupFolderLauncher.launch(null) },
            onBackupNow = {
                scope.launch {
                    backupBusy = true
                    viewModel.runAutoBackupNow()
                        .onSuccess { Toast.makeText(context, tr(R.string.backed_up_to_folder), Toast.LENGTH_SHORT).show() }
                        .onFailure { Toast.makeText(context, tr(R.string.backup_failed, it.message ?: tr(R.string.error_folder_not_writable)), Toast.LENGTH_LONG).show() }
                    backupBusy = false
                }
            },
            onDismiss = { backupDialogOpen = false },
        )
    }
    newWarehouseParent?.let { parent ->
        WarehouseNameDialog(
            title = tr(if (parent == 0L) R.string.warehouse_new else R.string.warehouse_new_child),
            initial = "",
            onDismiss = { newWarehouseParent = null },
            onConfirm = { name ->
                newWarehouseParent = null
                scope.launch { viewModel.createWarehouse(name, parent) }
            },
        )
    }
    renameWarehouseTarget?.let { target ->
        WarehouseNameDialog(
            title = tr(R.string.warehouse_rename),
            initial = target.name,
            onDismiss = { renameWarehouseTarget = null },
            onConfirm = { name ->
                renameWarehouseTarget = null
                scope.launch { viewModel.renameWarehouse(target.id, name) }
            },
        )
    }
    deleteWarehouseTarget?.let { target ->
        val deleteCount = notesRaw.count { it.warehouseId in WarehouseTree.subtreeIds(warehouses, target.id) }
        WarehouseDeleteDialog(
            body = if (target.parentId == 0L) tr(R.string.warehouse_delete_body_level1, deleteCount) else tr(R.string.warehouse_delete_body_level2, deleteCount),
            onDismiss = { deleteWarehouseTarget = null },
            onConfirm = {
                deleteWarehouseTarget = null
                scope.launch { viewModel.deleteWarehouse(target.id) }
            },
        )
    }
    if (moveDialogOpen) {
        val moveTargets = mutableListOf(0L to tr(R.string.drawer_all))
        for (w in WarehouseTree.childrenOf(warehouses, 0L)) {
            moveTargets += w.id to w.name
            for (child in WarehouseTree.childrenOf(warehouses, w.id)) {
                moveTargets += child.id to (w.name + " / " + child.name)
            }
        }
        WarehouseMoveDialog(
            count = selectedNoteIds.size,
            targets = moveTargets,
            onDismiss = { moveDialogOpen = false },
            onPick = { id ->
                moveDialogOpen = false
                scope.launch { viewModel.moveNotes(selectedNoteIds, id) }
                selectedNoteIds = emptySet(); selectionMode = false
            },
        )
    }
    if (exportDialogOpen) {
        ExportBackupDialog(
            notes = notes,
            onDismiss = { exportDialogOpen = false },
            onExport = { ids, format ->
                exportDialogOpen = false
                pendingExportIds = ids
                pendingExportFormat = format
                when (format) {
                    "pdf" -> pdfExportLauncher.launch("cangxia.pdf")
                    "epub" -> epubExportLauncher.launch("cangxia.epub")
                    "txt" -> txtExportLauncher.launch("cangxia.txt")
                    else -> zipExportLauncher.launch("cangxia-backup.zip")
                }
            },
        )
    }
    if (bulkTagsOpen) {
        BatchTagsDialog(existingTags = allTags, onDismiss = { bulkTagsOpen = false }, onApply = { add ->
            scope.launch {
                notesRaw.filter { it.id in selectedNoteIds }.forEach { note ->
                    val merged = (com.zilo1002.cangxia.data.TagText.split(note.tags) + add).distinct()
                    viewModel.setNoteTags(note.id, merged.joinToString(","))
                }
                bulkTagsOpen = false
            }
        })
    }
    if (bulkLockOpen) {
        com.zilo1002.cangxia.ui.lock.PatternLockDialog(
            mode = com.zilo1002.cangxia.ui.lock.PatternMode.SET,
            currentHash = "",
            onResult = { hash -> scope.launch { notesRaw.filter { it.id in selectedNoteIds }.forEach { viewModel.setLockHash(it.id, hash) }; bulkLockOpen = false } },
            onDismiss = { bulkLockOpen = false },
        )
    }
    if (appLockDialogOpen) {
        com.zilo1002.cangxia.ui.lock.AppLockSettingsDialog(
            enabled = appLockEnabled,
            questions = appQuestions,
            onSavePattern = { viewModel.setAppPattern(it) },
            onSaveQuestions = { viewModel.setAppSecurityQuestions(it) },
            onDismiss = { appLockDialogOpen = false },
        )
    }
    restoreSummary?.let { summary ->
        fun restoreBatchBackup(replaceConflicts: Boolean) {
            val plan = pendingImportPlan ?: return
            val uri = restoreUri ?: return
            val item = plan.backups.singleOrNull()
            scope.launch {
                var result: BackupManager.RestoreResult? = null
                var failures = emptyList<FormatRestore.ImportFailure>()
                try {
                    result = viewModel.restoreBackup(uri, replaceConflicts)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    pendingImportPlan = null; restoreSummary = null; restoreUri = null
                    releaseImportPermissions(plan.singles.map { it.source } + plan.backups.map { it.source })
                    throw e
                } catch (e: Exception) {
                    val message = (e as? FormatRestore.ImportException)?.message
                        ?: tr(R.string.restore_failed, e.message ?: tr(R.string.error_invalid_backup))
                    failures = listOf(
                        FormatRestore.ImportFailure(
                            item?.name ?: uri.lastPathSegment.orEmpty(),
                            FormatRestore.ImportErrorKind.PARSE,
                            message,
                        )
                    )
                }
                pendingImportPlan = null; restoreSummary = null; restoreUri = null
                // 2.5.6.7/2.5.8.3: a restored backup may have brought avatar + signature + moments background; show them now.
                if (result != null) {
                    signature = signaturePreference.get(); profileAvatarFile = avatarPreference.get()
                    momentsCoverPath = momentsCoverPreference.path(); momentsCoverKind = momentsCoverPreference.kind()
                    momentsCoverFramePath = momentsCoverPreference.framePath()
                    momentsDynamicBackgroundEnabled = momentsDynamicBackgroundPreference.get()
                }
                finishMultiImport(plan, result, failures, 0, false, replaceConflicts)
            }
        }
        fun restore(replaceConflicts: Boolean) {
            if (pendingImportPlan != null) { restoreBatchBackup(replaceConflicts); return }
            val uri = restoreUri
            restoreSummary = null
            restoreUri = null
            if (uri != null) scope.launch {
                runCatching { viewModel.restoreBackup(uri, replaceConflicts) }
                    .onSuccess { result ->
                        // 2.5.6.7/2.5.8.3: a restored backup may have brought avatar + signature + moments background; show them now.
                        signature = signaturePreference.get(); profileAvatarFile = avatarPreference.get()
                        momentsCoverPath = momentsCoverPreference.path(); momentsCoverKind = momentsCoverPreference.kind()
                        momentsCoverFramePath = momentsCoverPreference.framePath()
                        momentsDynamicBackgroundEnabled = momentsDynamicBackgroundPreference.get()
                        val message = if (replaceConflicts) tr(R.string.restore_result_replace, result.imported, result.replaced, result.skipped)
                            else tr(R.string.restore_result_skip, result.imported, result.skipped)
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
                    .onFailure { error ->
                        val message = (error as? FormatRestore.ImportException)?.message
                            ?: tr(R.string.restore_failed, error.message ?: tr(R.string.error_invalid_backup))
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
            }
        }
        RestoreSummaryDialog(
            summary = summary,
            onSkipDuplicates = { restore(false) },
            onReplaceConflicts = { restore(true) },
            onDismiss = {
                val plan = pendingImportPlan
                if (plan != null) {
                    pendingImportPlan = null; restoreSummary = null; restoreUri = null
                    scope.launch { finishMultiImport(plan, null, emptyList(), 0, true, false) }
                } else {
                    restoreSummary = null; restoreUri = null
                }
            },
        )
    }
    multiImportSummary?.let { body ->
        MultiImportSummaryDialog(body = body, onDismiss = { multiImportSummary = null })
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // Only the ☰ button opens the menu; edge swipes don't. Once open, swipe/tap-outside still closes it.
        // Instant drawer, no slide/drag: sliding overlapped drawer text over
        // home text every frame (ghosting). Opaque scrim hides home fully.
        gesturesEnabled = false,
        scrimColor = com.zilo1002.cangxia.ui.theme.CangxiaBackground.copy(alpha = 1f),
        drawerContent = {
            HomeDrawerContent(
                allNotesSelected = viewMode in PersistedLayoutModes && query.isBlank(),
                mediaSelected = viewMode == "media",
                // 2.5.5.3 左侧菜单点开跳一下: 抽屉收完再打开目标（await close 后才改状态）。
                // 原写法是同时启动收抽屉动画并翻开弹窗/切视图，目标页首帧与抽屉滑动叠在一起就跳。
                // 凡在抽屉里点开弹窗、切视图或进笔记的入口都走这里同一顺序；手册/关于保持原 snapTo
                // （1.8.8 注释：立刻打开且不播收起动画，避免主页先闪），日历/回收站是整页导航、
                // 分享是系统选择器盖屏，均不在此列。
                onAllNotes = {
                    scope.launch {
                        drawerState.snapTo(DrawerValue.Closed)
                        viewMode = layoutPreference.get(); query = ""; selectedTag = null; searchOpen = false
                        viewModel.selectWarehouse(0L)
                    }
                },
                onCalendar = { onCalendarClick() },
                onMedia = { scope.launch { drawerState.snapTo(DrawerValue.Closed); viewMode = "media" } },
                onAppearance = { scope.launch { drawerState.snapTo(DrawerValue.Closed); settingsSection = "appearance"; settingsOpen = true } },
                onSecurity = { scope.launch { drawerState.snapTo(DrawerValue.Closed); settingsSection = "security"; settingsOpen = true } },
                onTags = { scope.launch { drawerState.snapTo(DrawerValue.Closed); tagBrowserOpen = true } },
                onBackup = { scope.launch { drawerState.snapTo(DrawerValue.Closed); viewModel.refreshBackupStatus(); backupDialogOpen = true } },
                onManual = { onManualClick(); scope.launch { drawerState.snapTo(DrawerValue.Closed) } },
                onTrash = { onTrashClick() },
                onClearCache = {
                    // 2.6.5.9: clear in place - the drawer stays open under the confirm dialog (its
                    // own window), so home is never shown/redrawn between tap, confirm and toast.
                    scope.launch {
                        clearCacheSize = withContext(Dispatchers.IO) { com.zilo1002.cangxia.util.CacheCleaner.size(context) }
                    }
                },
                onSplash = { scope.launch { drawerState.snapTo(DrawerValue.Closed); splashOpenState.value = true } },
                onShare = {
                    scope.launch { drawerState.snapTo(DrawerValue.Closed) }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, tr(R.string.share_app_text))
                    }
                    context.startActivity(Intent.createChooser(shareIntent, tr(R.string.share_app_title)))
                },
                // 1.8.8: open 关于 at once and drop the drawer without its closing slide, so home never flashes first.
                onAbout = { onAboutClick(); scope.launch { drawerState.snapTo(DrawerValue.Closed) } },
                showUpdateRedDot = showUpdateRedDot,
                warehouses = warehouses,
                notes = notes,
                selectedWarehouseId = selectedWarehouseId,
                onOpenNote = { note -> scope.launch { drawerState.snapTo(DrawerValue.Closed); handleNoteClick(note) } },
                onNewDiary = { warehouseId ->
                    scope.launch {
                        drawerState.snapTo(DrawerValue.Closed)
                        viewModel.selectWarehouse(warehouseId)
                        onCreateClick()
                    }
                },
                onSelectWarehouse = { id ->
                    scope.launch {
                        drawerState.snapTo(DrawerValue.Closed)
                        viewModel.selectWarehouse(id)
                    }
                },
                onNewWarehouse = { parentId ->
                    scope.launch { drawerState.snapTo(DrawerValue.Closed); newWarehouseParent = parentId }
                },
                onRenameWarehouse = { w ->
                    scope.launch { drawerState.snapTo(DrawerValue.Closed); renameWarehouseTarget = w }
                },
                onDeleteWarehouse = { w ->
                    scope.launch { drawerState.snapTo(DrawerValue.Closed); deleteWarehouseTarget = w }
                },
                signature = displayAuthor(signature, stringResource(R.string.feed_default_author)),
                avatarFileName = profileAvatarFile,
                // 头像在抽屉头里：原来不关抽屉直接开设置，抽屉还开着就叠上弹窗同样跳一下，一并收完再开。
                onAvatarClick = { scope.launch { drawerState.snapTo(DrawerValue.Closed); settingsSection = "appearance"; settingsOpen = true } },
            )
        },
    ) {
    // 2.5.1.6 毛玻璃置底: the whole backdrop stack (colour/pattern, picture, frosted wash and the
    // API31+ blur) lives in this content-free sibling Box behind the Scaffold. Blur wraps the
    // element AND its descendants, so it must never wrap the Scaffold/content itself — that was
    // the "glass on top" bug (content blurred/hidden under the layer). The wash is drawn last
    // inside the backdrop stack (over pattern+picture), still under every piece of content.
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize()
                .themeGlassBlur(CangxiaPalettes.current)
                .themeBackdrop(CangxiaPalettes.current, drawGlassWash = false)
                .userThemePicture()
                .themeGlassWash(CangxiaPalettes.current),
        )
    Scaffold(
        // 1.9.0 主题: the theme's colour and backdrop pattern behind the letters (drawn by the
        // background-only Box above since 2.5.1.6); the Scaffold itself stays transparent.
        containerColor = Color.Transparent,
        snackbarHost = {
            // 2.5.2.8 提示条专用面：毛绒深海蓝药丸（粉字撤销）、粗野主义黄倾斜条黑框硬影、
            // 奶油粉奶油黄便签微斜、圣诞奶油信纸面；其它主题保持 Material 默认。
            val hintPalette = CangxiaPalettes.current
            SnackbarHost(hostState = importanceSnackbarHostState) { data ->
                when {
                    hintPalette.isPlushStarBlue -> Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(50.dp),
                        containerColor = PlushDeepSea,
                        contentColor = Color.White,
                        actionContentColor = PlushEarPink,
                        dismissActionContentColor = Color.White,
                        modifier = Modifier.plushStitchEdge(hintPalette, 50f),
                    )
                    hintPalette.isNeoBrutalism -> Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(2.dp),
                        containerColor = NeoKeyYellow,
                        contentColor = NeoOutline,
                        actionContentColor = NeoEmphasis,
                        dismissActionContentColor = NeoOutline,
                        modifier = Modifier.graphicsLayer { rotationZ = 2f }.globalThemeCardShadow(hintPalette),
                    )
                    hintPalette.isDeskCreamPink -> Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(6.dp),
                        containerColor = DeskStickyYellow,
                        contentColor = CangxiaInk,
                        actionContentColor = DeskRoseDeep,
                        dismissActionContentColor = CangxiaInk,
                        modifier = Modifier.graphicsLayer { rotationZ = -1.2f },
                    )
                    hintPalette.isChristmasB -> Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(12.dp),
                        containerColor = hintPalette.paper,
                        contentColor = hintPalette.ink,
                        actionContentColor = hintPalette.accent,
                        dismissActionContentColor = hintPalette.ink,
                    )
                    else -> Snackbar(snackbarData = data)
                }
            }
        },
        topBar = {
            // 2.4.9.7 方案 A: month/count subtitle, only under 纸笺极简 (HomeTopBar double-checks the gate).
            val paperSubtitle = if (CangxiaPalettes.current.isPaperMinimal) {
                trPlural(R.plurals.home_paper_count, notes.size, LocalDate.now().formatAs(DateStyle.YEAR_MONTH), notes.size)
            } else null
            // 2.6.0: custom-theme selection actions — style/position only while custom theme active.
            val customSelCfg = com.zilo1002.cangxia.ui.theme.UserTheme.currentCustomConfig()
            val customSelStyled = customSelCfg != null &&
                (customSelCfg.selectionStyleEnum != com.zilo1002.cangxia.ui.theme.SelectionStyle.NORMAL ||
                    customSelCfg.selectionPositionEnum != com.zilo1002.cangxia.ui.theme.SelectionPosition.TOP_RIGHT)
            val customSelAtBottom = customSelStyled && customSelCfg != null && customSelCfg.selectionPositionEnum.isBottom
            HomeTopBar(
                onOpenDrawer = { scope.launch { drawerState.snapTo(DrawerValue.Open) } },
                searchOpen = searchOpen,
                onToggleSearch = { searchOpen = !searchOpen; if (!searchOpen) query = "" },
                query = query,
                onQueryChange = { query = it },
                onCalendarClick = onCalendarClick,
                mindMapGrouping = mindMapGrouping,
                homeSort = homeSort,
                homeGroup = homeGroup,
                onViewModeChange = { chooseViewMode(it) },
                currentViewMode = viewMode,
                onToggleMindMapGrouping = { mindMapGrouping = if (mindMapGrouping == "tag") "time" else "tag" },
                onSortChange = { homeSort = it; sortPreference.set(it) },
                onGroupChange = { homeGroup = it; groupPreference.set(it) },
                selectionMode = selectionMode,
                selectedCount = selectedNoteIds.size,
                allCandidatesSelected = selectionCandidates.isNotEmpty() && selectionCandidates.all { it.id in selectedNoteIds },
                onExitSelection = { selectionMode = false; selectedNoteIds = emptySet() },
                onToggleSelectAll = {
                    val ids = selectionCandidates.map { it.id }
                    selectedNoteIds = if (ids.all { it in selectedNoteIds }) emptySet() else selectAllNotes(ids)
                },
                onDeleteSelected = { if (selectedNoteIds.isNotEmpty()) deleteSelectionOpen = true },
                onMoveSelected = { if (selectedNoteIds.isNotEmpty()) moveDialogOpen = true },
                onBulkTags = { if (selectedNoteIds.isNotEmpty()) bulkTagsOpen = true },
                onBulkLock = { if (selectedNoteIds.isNotEmpty()) bulkLockOpen = true },
                showBackupReminder = backupStatus?.showReminder == true,
                drawerOpen = drawerState.isOpen,
                onReminderBackup = { backupDialogOpen = true },
                onReminderDismiss = { viewModel.dismissBackupReminder() },
                twoPaneToggleVisible = twoPaneToggleVisible,
                twoPaneEnabled = twoPaneEnabled,
                onTwoPaneChange = onTwoPaneChange,
                updateBannerVersion = updateBanner?.versionName,
                onUpdateBannerOpen = { viewModel.dismissUpdateBanner(); onUpdateBannerOpen() },
                onUpdateBannerDismiss = { viewModel.dismissUpdateBanner() },
                paperMinimalSubtitle = paperSubtitle,
                showUpdateRedDot = showUpdateRedDot,
                selectionActionsAtBottom = customSelAtBottom || (!customSelStyled && (CangxiaPalettes.current.category ==
                    com.zilo1002.cangxia.ui.theme.PaletteCategory.GLOBAL ||
                    CangxiaPalettes.current.category == com.zilo1002.cangxia.ui.theme.PaletteCategory.EYE)),
                customSelectionCfg = if (customSelStyled && !customSelAtBottom) customSelCfg else null,
            )
        },
        floatingActionButton = {
            // 2.0.1: tap = new note; long-press opens 普通笔记 / 模板市集 (2.2.0; 清单 is now template 01).
            var createMenu by remember { mutableStateOf(false) }
            val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
            // 2.5.2.8 四套全局主题 FAB：奶油粉玫红键帽、星际蓝小怪贴纸、粗野主义黄键硬阴影、圣诞金键。
            val fabPalette = CangxiaPalettes.current
            val fabNeo = fabPalette.isNeoBrutalism
            val fabInteraction = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val fabPressed by fabInteraction.collectIsPressedAsState()
            // 全局/护眼主题多选: the four actions ride in a bottom capsule left of the + button.
            val fabCustomSelCfg = com.zilo1002.cangxia.ui.theme.UserTheme.currentCustomConfig()
            val fabCustomSelStyled = fabCustomSelCfg != null &&
                (fabCustomSelCfg.selectionStyleEnum != com.zilo1002.cangxia.ui.theme.SelectionStyle.NORMAL ||
                    fabCustomSelCfg.selectionPositionEnum != com.zilo1002.cangxia.ui.theme.SelectionPosition.TOP_RIGHT)
            val fabCustomSelAtBottom = selectionMode && fabCustomSelStyled && fabCustomSelCfg != null &&
                fabCustomSelCfg.selectionPositionEnum.isBottom
            // 2.6.6.0 右下: the actions take the + button's place, and the + button hides while selecting.
            val fabCustomSelRight = fabCustomSelAtBottom && fabCustomSelCfg != null &&
                fabCustomSelCfg.selectionPositionEnum == com.zilo1002.cangxia.ui.theme.SelectionPosition.BOTTOM_RIGHT
            val selectionCapsule = selectionMode && !fabCustomSelStyled && (
                fabPalette.category == com.zilo1002.cangxia.ui.theme.PaletteCategory.GLOBAL ||
                    fabPalette.category == com.zilo1002.cangxia.ui.theme.PaletteCategory.EYE
                )
            Row(
                // 2.6.6.0: Scaffold puts its FAB slot 16dp in from the right, so a full-width row here
                // started 16dp off the left edge (左下 buttons were cut off). Shift it back.
                Modifier.fillMaxWidth().offset(x = 16.dp).padding(start = 16.dp, end = 20.dp),
                verticalAlignment = if (fabCustomSelAtBottom) Alignment.Bottom else Alignment.CenterVertically,
            ) {
            if (fabCustomSelAtBottom && !fabCustomSelRight && fabCustomSelCfg != null) {
                StyledSelectionActions(
                    cfg = fabCustomSelCfg,
                    onBulkTags = { if (selectedNoteIds.isNotEmpty()) bulkTagsOpen = true },
                    onBulkLock = { if (selectedNoteIds.isNotEmpty()) bulkLockOpen = true },
                    onMoveSelected = { if (selectedNoteIds.isNotEmpty()) moveDialogOpen = true },
                    onDeleteSelected = { if (selectedNoteIds.isNotEmpty()) deleteSelectionOpen = true },
                )
                Spacer(Modifier.weight(1f))
            } else if (fabCustomSelRight && fabCustomSelCfg != null) {
                Spacer(Modifier.weight(1f))
                StyledSelectionActions(
                    cfg = fabCustomSelCfg,
                    onBulkTags = { if (selectedNoteIds.isNotEmpty()) bulkTagsOpen = true },
                    onBulkLock = { if (selectedNoteIds.isNotEmpty()) bulkLockOpen = true },
                    onMoveSelected = { if (selectedNoteIds.isNotEmpty()) moveDialogOpen = true },
                    onDeleteSelected = { if (selectedNoteIds.isNotEmpty()) deleteSelectionOpen = true },
                )
            } else if (selectionCapsule) {
                SelectionActionCapsule(
                    modifier = Modifier.weight(1f),
                    onBulkTags = { if (selectedNoteIds.isNotEmpty()) bulkTagsOpen = true },
                    onBulkLock = { if (selectedNoteIds.isNotEmpty()) bulkLockOpen = true },
                    onMoveSelected = { if (selectedNoteIds.isNotEmpty()) moveDialogOpen = true },
                    onDeleteSelected = { if (selectedNoteIds.isNotEmpty()) deleteSelectionOpen = true },
                )
                Spacer(Modifier.size(12.dp))
            } else {
                Spacer(Modifier.weight(1f))
            }
            // 2.6.6.1: while notes are being selected the + button goes away (every theme, every position).
            if (!selectionMode) Box(modifier = if (fabNeo) Modifier.globalThemeCardShadow(fabPalette) else Modifier) {
                androidx.compose.material3.Surface(
                    shape = when {
                        fabPalette.isPaperMinimal || fabPalette.isPlushStarBlue || fabPalette.isChristmasB || fabPalette.isLighthouseLetter || fabPalette.isSunsetPostbox -> androidx.compose.foundation.shape.CircleShape
                        fabPalette.isDeskCreamPink -> androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                        fabNeo -> androidx.compose.foundation.shape.RoundedCornerShape(2.dp)
                        else -> androidx.compose.material3.FloatingActionButtonDefaults.shape
                    },
                    // 2.0.5 主题: new themes set their own on-accent colour; 毛玻璃 gets a frosted violet button.
                    color = when {
                        fabPalette.isPlushStarBlue -> Color.Transparent
                        fabPalette.isDeskCreamPink -> com.zilo1002.cangxia.ui.theme.DeskRose
                        fabNeo -> com.zilo1002.cangxia.ui.theme.NeoKeyYellow
                        else -> CangxiaPalettes.current.card.let { if (it.glass) CangxiaAccent.copy(alpha = .62f) else CangxiaAccent }
                    },
                    contentColor = when {
                        fabPalette.isDeskCreamPink || fabPalette.isLighthouseLetter || fabPalette.isSunsetPostbox -> Color.White
                        fabNeo -> com.zilo1002.cangxia.ui.theme.NeoOutline
                        else -> CangxiaPalettes.current.card.onAccent ?: CangxiaInk
                    },
                    border = when {
                        fabNeo -> androidx.compose.foundation.BorderStroke(2.5.dp, com.zilo1002.cangxia.ui.theme.NeoOutline)
                        CangxiaPalettes.current.card.glass -> androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .6f))
                        else -> null
                    },
                    shadowElevation = if (fabNeo || fabPalette.isPlushStarBlue) 0.dp else 6.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .graphicsLayer {
                                when {
                                    fabPalette.isDeskCreamPink && fabPressed -> translationY = 3.dp.toPx()
                                    fabNeo && fabPressed -> { translationX = 3.dp.toPx(); translationY = 3.dp.toPx() }
                                    fabPalette.isPlushStarBlue && fabPressed -> { scaleX = .92f; scaleY = .92f }
                                }
                            }
                            .combinedClickable(
                                interactionSource = fabInteraction,
                                indication = if (fabPalette.hasGlobalThemeChrome) null else androidx.compose.foundation.LocalIndication.current,
                                onClickLabel = stringResource(R.string.create_note),
                                onClick = onCreateClick,
                                onLongClick = {
                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    createMenu = true
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (fabPalette.isPlushStarBlue) {
                            com.zilo1002.cangxia.ui.theme.PlushMonsterFabIcon()
                        } else if (fabPalette.isLighthouseLetter) {
                            // 2.5.5.8 设计稿：珊瑚圆钮配白羽毛笔。
                            com.zilo1002.cangxia.ui.theme.LighthouseQuillIcon()
                        } else {
                            Icon(Icons.Default.Add, contentDescription = stringResource(R.string.create_note))
                        }
                    }
                }
                androidx.compose.material3.DropdownMenu(expanded = createMenu, onDismissRequest = { createMenu = false },
                                containerColor = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                                tonalElevation = 0.dp,
                    ) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { ThemeText(stringResource(R.string.create_plain_note), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                        onClick = { createMenu = false; onCreateClick() },
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { ThemeText(stringResource(R.string.template_market_title), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current), chosenOutline = CangxiaPalettes.current.outlineColor) },
                        onClick = { createMenu = false; onOpenTemplateMarket() },
                    )
                }
            }
            }
        },
        bottomBar = {
            // 2.4.9.7 方案 A: 纸笺极简底部悬浮深色胶囊导航；多选时让位给选择栏。
            // 「我的」没有独立页面，点它打开现有抽屉（与左上角菜单同一入口）。
            val palette = CangxiaPalettes.current
            if (palette.isPaperMinimal && !selectionMode) {
                val destination = paperMinimalNavDestination(viewMode)
                Box(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Surface(shape = RoundedCornerShape(50.dp), color = palette.ink, shadowElevation = 8.dp) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            val items = listOf(
                                Triple("home", Icons.Default.Home, R.string.nav_paper_home),
                                Triple("grid", Icons.Default.GridView, R.string.nav_paper_grid),
                                Triple("envelope", Icons.Default.Mail, R.string.nav_paper_envelope),
                                Triple("mine", Icons.Default.Person, R.string.nav_paper_mine),
                            )
                            items.forEach { (dest, icon, labelRes) ->
                                val selected = dest == destination
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        if (dest == "mine") scope.launch { drawerState.snapTo(DrawerValue.Open) }
                                        else paperMinimalNavMode(dest)?.let { chooseViewMode(it) }
                                    }.padding(horizontal = 14.dp, vertical = 2.dp),
                                ) {
                                    OutlinedThemeIcon(icon, contentDescription = stringResource(labelRes), tint = if (selected) palette.paper else palette.paper.copy(alpha = .58f), background = palette.ink, modifier = Modifier.size(22.dp))
                                    // 2.4.9.8: 标签是文字，胶囊底色（palette.ink）上看不清时自动翻色；图标走细描边、原色不变。
                                    ThemeText(stringResource(labelRes), style = MaterialTheme.typography.labelSmall, color = readableInk(if (selected) palette.paper else palette.paper.copy(alpha = .58f), palette.ink), maxLines = 1, backgroundForOutline = palette.ink)
                                }
                            }
                        }
                    }
                }
            } else if (palette.isChristmasB && !selectionMode) {
                // 2.5.5.5 圣诞最终组合版主页底栏：拐杖糖/双铃铛红蝴蝶结/圣诞球/圣诞帽（效果图四图标），
                // 深松绿托盘 + 金色顶线；日历走 onCalendarClick 真开日历，标签走现有标签管理，设置开抽屉。
                // 2.5.5.8 设计稿：纸面下框边一排松枝红果、正中大红蝴蝶结压住纸边，下面才是四图标底栏，
                // 标签按图写「信笺 / 日历 / 标签 / 设置」。
                Column(Modifier.fillMaxWidth()) {
                    com.zilo1002.cangxia.ui.theme.ChristmasPaperEdge(heightDp = 34)
                Column(Modifier.fillMaxWidth().background(com.zilo1002.cangxia.ui.theme.themeEditorToolbarSurfaceColor(palette))) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(palette.accent.copy(alpha = .65f)))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        val christmasItems = listOf(
                            Triple("cane", R.string.nav_letters, "home"),
                            Triple("bells", R.string.calendar_title, "calendar"),
                            Triple("bauble", R.string.tag_bar_title, "tags"),
                            Triple("hat", R.string.nav_settings, "mine"),
                        )
                        christmasItems.forEach { (kind, labelRes, dest) ->
                            val selected = dest == "home" && paperMinimalNavDestination(viewMode) == "home"
                            val tintColor = if (selected) palette.accent else palette.effectiveBackdropInk
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    when (dest) {
                                        "calendar" -> onCalendarClick()
                                        "tags" -> tagBrowserOpen = true
                                        "mine" -> scope.launch { drawerState.snapTo(DrawerValue.Open) }
                                        else -> chooseViewMode(HomeViewMode.LIST)
                                    }
                                }.padding(horizontal = 16.dp, vertical = 4.dp),
                            ) {
                                com.zilo1002.cangxia.ui.theme.ChristmasNavIcon(kind)
                                ThemeText(stringResource(labelRes), style = MaterialTheme.typography.labelSmall, color = tintColor, maxLines = 1, backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeEditorToolbarSurfaceColor(palette))
                                Box(Modifier.padding(top = 3.dp).size(width = 18.dp, height = 2.5.dp).background(if (selected) palette.accent else Color.Transparent, RoundedCornerShape(2.dp)))
                            }
                        }
                    }
                }
                }
            } else if ((palette.isLighthouseLetter || palette.isSunsetPostbox) && !selectionMode) {
                // 2.5.5.4: B/D 全局主题底部导航（图里底栏三图标）——B主页/档案盒/设置，D主页/书签/人物，选中图珊瑚/焦橙加下划线。
                // 2.5.5.8 按设计稿：只有图标不带字（字留给读屏），选中的房子是实心强调色 + 下划线，
                // 其余为细线图标——B 收纳盒/齿轮奶油线，D 书签/人像酒红棕线。
                val sceneBarItems = if (palette.isLighthouseLetter) listOf(
                    Triple("home", androidx.compose.material.icons.Icons.Outlined.Home, R.string.nav_paper_home),
                    Triple("media", androidx.compose.material.icons.Icons.Outlined.Inventory2, R.string.drawer_media),
                    Triple("mine", androidx.compose.material.icons.Icons.Outlined.Settings, R.string.nav_settings),
                ) else listOf(
                    Triple("home", androidx.compose.material.icons.Icons.Outlined.Home, R.string.nav_paper_home),
                    Triple("bookmark", androidx.compose.material.icons.Icons.Outlined.BookmarkBorder, R.string.tags_manage),
                    Triple("mine", androidx.compose.material.icons.Icons.Outlined.Person, R.string.nav_paper_mine),
                )
                Column(Modifier.fillMaxWidth().background(com.zilo1002.cangxia.ui.theme.themeEditorToolbarSurfaceColor(palette))) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(palette.border))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        sceneBarItems.forEach { (dest, icon, labelRes) ->
                            val selected = when (dest) {
                                "home" -> paperMinimalNavDestination(viewMode) == "home"
                                "media" -> viewMode == HomeViewMode.MEDIA
                                else -> false
                            }
                            val tintColor = if (selected) palette.accent else palette.ink
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    when (dest) {
                                        "mine" -> scope.launch { drawerState.snapTo(DrawerValue.Open) }
                                        "media" -> chooseViewMode(HomeViewMode.MEDIA)
                                        "bookmark" -> tagBrowserOpen = true
                                        else -> chooseViewMode(HomeViewMode.LIST)
                                    }
                                }.padding(horizontal = 22.dp, vertical = 6.dp),
                            ) {
                                val shownIcon = if (dest == "home" && selected) androidx.compose.material.icons.Icons.Filled.Home else icon
                                OutlinedThemeIcon(shownIcon, contentDescription = stringResource(labelRes), tint = tintColor, background = com.zilo1002.cangxia.ui.theme.themeEditorToolbarSurfaceColor(palette), modifier = Modifier.size(26.dp))
                                Box(Modifier.padding(top = 5.dp).size(width = 28.dp, height = 2.5.dp).background(if (selected) palette.accent else Color.Transparent, RoundedCornerShape(2.dp)))
                            }
                        }
                    }
                }
            }
        },
    ) { scaffoldPadding ->
        // 2.2.3 标签分类: the tag row sits on top of 列表 / 网格 / 瀑布流 / 卡片 / 动态 once a tag exists.
        Column(Modifier.fillMaxSize().padding(scaffoldPadding)) {
        if (HomeTagBar.shows(viewMode, allTags) && !selectionMode) {
            HomeTagFilterBar(
                tags = allTags,
                selected = selectedTag,
                open = tagBarOpen,
                onToggle = {
                    val (open, tag) = HomeTagBar.afterToggle(tagBarOpen, selectedTag)
                    tagBarOpen = open; tagBarPreference.setOpen(open); selectedTag = tag
                },
                onSelect = { selectedTag = it },
                modifier = Modifier.readableWidth(),
            )
        }
        // 2.5.1.7 二级邮仓入口: 选中的一级仓有二级仓时列在内容上方, 直属笔记为空时也能进二级仓;
        // 二级仓本身 canHostChild 为 false, 不再往下建三级.
        val selectedWarehouseObj = WarehouseTree.byId(warehouses, selectedWarehouseId)
        if (WarehouseTree.canHostChild(selectedWarehouseObj) && !selectionMode) {
            val childWarehouses = WarehouseTree.childrenOf(warehouses, selectedWarehouseId)
            if (childWarehouses.isNotEmpty()) {
                androidx.compose.foundation.lazy.LazyRow(
                    modifier = Modifier.readableWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(childWarehouses, key = { it.id }) { child ->
                        androidx.compose.material3.Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = themeCardSurfaceColor(CangxiaPalettes.current),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CangxiaBorder),
                            modifier = Modifier.clickable { viewModel.selectWarehouse(child.id) },
                        ) {
                            ThemeText(child.name, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = CangxiaPalettes.current.ink)
                        }
                    }
                }
            }
        }
        Box(Modifier.weight(1f)) {
        val padding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        // 2.0.6: a new letter resets every view's scroll so home shows the top, where it is listed.
        androidx.compose.runtime.key(homeScrollTop) {
        if (notes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 32.dp),
                ) {
                    ThemeText(text = stringResource(R.string.home_empty_title), style = MaterialTheme.typography.titleLarge, color = CangxiaInkOnThemeBackdrop, backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
                    Spacer(modifier = Modifier.height(8.dp))
                    ThemeText(text = stringResource(R.string.home_empty_body), style = MaterialTheme.typography.bodyLarge, color = CangxiaMuted, backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
                }
            }
        } else if (visibleNotes.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                ThemeText(tr(R.string.no_matching_letters), color = CangxiaMuted, backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
            }
        } else if (viewMode == "media") {
            // 1.8.1: grouped once per change of letters / media, and laid out lazily (only visible tiles compose).
            // Frame-skip fix: that grouping (every attachment, plus the notes-by-id map) used to run
            // synchronously on the main thread in the first media frame. It now runs on
            // Dispatchers.Default via produceState; the first frame shows the plain background
            // instead of the empty text, and later input changes keep showing the previous groups
            // until the new ones land (produceState retains its value across key changes).
            // Thumbnails were already off-main: MediaTile -> rememberAttachmentThumbnail decodes
            // on Dispatchers.IO through the shared WaterfallThumbCache LRU.
            val mediaData by produceState<Pair<Map<LocalDate, List<com.zilo1002.cangxia.data.Attachment>>, Map<Long, Note>>?>(
                null, visibleNotes, galleryAttachments, notes,
            ) {
                value = withContext(Dispatchers.Default) {
                    val zone = ZoneId.systemDefault()
                    val visibleNoteIds = visibleNotes.mapTo(HashSet()) { it.id }
                    val groups = galleryAttachments.filter { it.noteId in visibleNoteIds }.groupBy { attachment ->
                        Instant.ofEpochMilli(attachment.createdAt).atZone(zone).toLocalDate().withDayOfMonth(1)
                    }
                    groups to notes.associateBy { it.id }
                }
            }
            val mediaGroups = mediaData?.first
            val notesById = mediaData?.second ?: emptyMap()
            if (mediaGroups == null) {
                Box(Modifier.fillMaxSize().padding(padding))
            } else if (mediaGroups.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    ThemeText(tr(R.string.media_empty), color = CangxiaMuted, backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
                }
            } else {
                // Same look as before: 100 dp tiles packed from the start, 8 dp apart, a month title over each group.
                LazyVerticalGrid(
                    columns = GridCells.FixedSize(100.dp),
                    modifier = Modifier.fillMaxSize().padding(padding).readableWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    mediaGroups.forEach { (month, monthItems) ->
                        item(key = "media-month-$month", span = { GridItemSpan(maxLineSpan) }, contentType = "media-month") {
                            ThemeText(month.formatAs(DateStyle.YEAR_MONTH), style = MaterialTheme.typography.titleSmall, color = CangxiaMuted, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp), backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
                        }
                        gridItems(monthItems, key = { "media-${it.id}" }, contentType = { "media-tile" }) { attachment ->
                            Box(Modifier.padding(bottom = 8.dp)) {
                                MediaTile(attachment = attachment, isSelected = attachment.noteId in selectedNoteIds, onLongClick = {
                                    notesById[attachment.noteId]?.let { startSelection(it.id) }
                                }, onClick = {
                                    notesById[attachment.noteId]?.let(::handleNoteClick)
                                })
                            }
                        }
                        // 8 dp under the last row + 6 dp = the 14 dp gap between months.
                        item(key = "media-gap-$month", span = { GridItemSpan(maxLineSpan) }, contentType = "media-gap") {
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                    item(key = "media-end", span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(80.dp)) }
                }
            }
        } else if (viewMode == HomeViewMode.GRID) {
            LetterGrid(
                notes = visibleNotes, attachmentsByNote = attachmentsByNote, selectedIds = selectedNoteIds, searchTerms = activeSearchTerms,
                onClick = ::handleNoteClick, onLongClick = { startSelection(it.id) }, onSetImportance = setNoteImportance,
                modifier = Modifier.padding(padding),
            )
        } else if (viewMode == HomeViewMode.WATERFALL) {
            LetterWaterfall(
                notes = visibleNotes, attachmentsByNote = attachmentsByNote, selectedIds = selectedNoteIds, searchTerms = activeSearchTerms,
                onClick = ::handleNoteClick, onLongClick = { startSelection(it.id) }, onSetImportance = setNoteImportance,
                modifier = Modifier.padding(padding),
            )
        } else if (viewMode == HomeViewMode.CARDS) {
            LetterCards(
                notes = visibleNotes, attachmentsByNote = attachmentsByNote, selectedIds = selectedNoteIds, searchTerms = activeSearchTerms,
                onClick = ::handleNoteClick, onLongClick = { startSelection(it.id) }, onSetImportance = setNoteImportance,
                modifier = Modifier.padding(padding),
            )
        } else if (viewMode == HomeViewMode.TABLE) {
            LetterTable(
                notes = visibleNotes, selectedIds = selectedNoteIds, searchTerms = activeSearchTerms,
                showTags = HomeTagBar.tableShowsTags(allTags),
                onClick = ::handleNoteClick, onLongClick = { startSelection(it.id) }, onSetImportance = setNoteImportance,
                modifier = Modifier.padding(padding),
            )
        } else if (viewMode == HomeViewMode.FEED) {
            LetterFeed(
                notes = visibleNotes,
                attachmentsByNote = attachmentsByNote,
                author = displayAuthor(signature, stringResource(R.string.feed_default_author)),
                avatarFileName = profileAvatarFile,
                selectedIds = selectedNoteIds, searchTerms = activeSearchTerms,
                onClick = ::handleNoteClick, onLongClick = { startSelection(it.id) }, onSetImportance = setNoteImportance,
                modifier = Modifier.padding(padding),
            )
        } else if (viewMode == HomeViewMode.MOMENTS) {
            // 2.5.1.7 朋友圈视图: 评论只在这里显示 (带时间, 可文字/媒体), 阅读页和其他视图不显示.
            MomentsView(
                notes = visibleNotes,
                attachmentsByNote = attachmentsByNote,
                commentsByNote = commentsByNote,
                lockedIds = lockedIds,
                author = displayAuthor(signature, stringResource(R.string.feed_default_author)),
                avatarFileName = profileAvatarFile,
                coverPath = momentsCoverPath,
                coverKind = momentsCoverKind,
                coverFramePath = momentsCoverFramePath,
                preloadedCoverBitmap = preloadedMomentsCoverBitmap,
                dynamicBackgroundEnabled = momentsDynamicBackgroundEnabled,
                onDynamicBackgroundChange = { enabled ->
                    momentsDynamicBackgroundEnabled = enabled
                    momentsDynamicBackgroundPreference.set(enabled)
                },
                coverVideoTransform = momentsCoverVideoTransform,
                onCoverVideoTransformChange = { transform -> momentsCoverVideoTransform = transform },
                onChangeCover = { momentsCoverLauncher.launch(arrayOf("image/*", "video/*")) },
                onBack = { chooseViewMode(HomeViewMode.CARDS) },
                selectedIds = selectedNoteIds,
                onClick = ::handleNoteClick,
                onLongClick = { startSelection(it.id) },
                onSetImportance = setNoteImportance,
                // 2.5.1.8: 直接把挂起的发送交给朋友圈行内处理 (落库结果决定清草稿/提示失败)。
                onAddComment = { noteId, text, uri -> viewModel.addComment(noteId, text, uri) },
                onDeleteComment = { scope.launch { viewModel.deleteComment(it) } },
                gridSlots = momentsGridSlots,
                onGridSlotsChange = { slots -> momentsGridSlots = slots; momentsGridPreference.set(slots) },
                modifier = Modifier.padding(padding),
            )
        } else if (letterStackModeFor(viewMode) != null) {
            // 信封抽取 / 信封叠放: the bundled CSS-3D letter pile (WebView). Envelopes exist only here; their colour
            // comes from each note's own paper. The third tap opens the note in the normal reader.
            val palette = CangxiaPalettes.current
            val themeJson = remember(palette.key, palette.isPaperMinimal) {
                letterStackThemeJson(
                    // 2.4.9.7 方案 A: 纸笺极简的叠放页底色略深一档，火漆印只用火漆色；其他主题原样。
                    background = if (palette.isPaperMinimal) PaperMinimalEnvelopeBackground.toHexRgb() else palette.background.toHexRgb(),
                    paper = palette.paper.toHexRgb(),
                    ink = palette.ink.toHexRgb(), muted = palette.muted.toHexRgb(), dark = palette.isDark,
                    paperMinimal = palette.isPaperMinimal,
                    waxSeal = if (palette.isPaperMinimal) PaperMinimalWaxSeal.toHexRgb() else null,
                )
            }
            LetterStackWebView(
                notes = visibleNotes,
                mode = letterStackModeFor(viewMode) ?: LetterStackMode.DRAW,
                themeJson = themeJson,
                onOpenNote = { note ->
                    if (selectionMode) {
                        selectedNoteIds = toggleSelectedNote(selectedNoteIds, note.id)
                        false
                    } else {
                        onStackNoteClick(note)
                        true
                    }
                },
                onLongPressNote = { note -> startSelection(note.id) },
                onSetImportance = setNoteImportance,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).readableWidth().padding(horizontal = 16.dp),
            ) {
                when (viewMode) {
                    "timeline" -> {
                        // 2.5.1.1: 年/月/日 lives in a small menu at the row's top-right (persisted via
                        // TimelineGranularityPreference); every mode keeps the reference entry shape below
                        // and only the group header changes (今天/昨天, 1~12月, 今年/去年/短或全年份).
                        // 2.5.1.2: the reference header in the circled area above the first group —
                        // today's big date with its festival/solar-term name, then the weather+place
                        // line (chosen source, else today's notes' own cache, else a tappable prompt).
                        item(key = "timeline-today") {
                            val todayDate = LocalDate.now(ZoneId.systemDefault())
                            val todayFestival = com.zilo1002.cangxia.data.FestivalCalendar.festivalOn(todayDate)
                            var todayDeviceLine by remember(effectiveTimelinePlace?.lat, effectiveTimelinePlace?.lng, effectiveTimelinePlace?.name) {
                                mutableStateOf<String?>(null)
                            }
                            LaunchedEffect(effectiveTimelinePlace?.lat, effectiveTimelinePlace?.lng, effectiveTimelinePlace?.name) {
                                val place = effectiveTimelinePlace ?: run { todayDeviceLine = null; return@LaunchedEffect }
                                val dateIso = todayDate.toString()
                                val weather = com.zilo1002.cangxia.data.DeviceWeatherCache.get(context, place.lat, place.lng, dateIso)
                                    ?: withContext(Dispatchers.IO) { com.zilo1002.cangxia.data.NoteWeatherStore.fetchArchive(place.lat, place.lng, dateIso) }
                                        ?.also { com.zilo1002.cangxia.data.DeviceWeatherCache.put(context, place.lat, place.lng, dateIso, it) }
                                todayDeviceLine = com.zilo1002.cangxia.data.NoteWeatherStore.deviceLine(
                                    com.zilo1002.cangxia.data.PhotoLocationStore.labelFor(place.lat, place.lng, place.name),
                                    weather,
                                )
                            }
                            val todayFallback = remember(visibleNotes) {
                                com.zilo1002.cangxia.data.NoteWeatherStore.groupLine(
                                    visibleNotes.filter {
                                        Instant.ofEpochMilli(it.createdAt).atZone(ZoneId.systemDefault()).toLocalDate() == todayDate
                                    },
                                )
                            }
                            val todayLine = todayDeviceLine ?: todayFallback
                            Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    ThemeText(
                                        todayDate.formatAs(DateStyle.MONTH_DAY),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = CangxiaInkOnThemeBackdrop,
                                        backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(),
                                        chosenOutline = CangxiaPalettes.current.outlineColor,
                                    )
                                    if (todayFestival != null) {
                                        Spacer(Modifier.width(8.dp))
                                        ThemeText(
                                            tr(todayFestival.labelRes),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = CangxiaInkOnThemeBackdrop,
                                            modifier = Modifier.padding(bottom = 4.dp),
                                            backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(),
                                            chosenOutline = CangxiaPalettes.current.outlineColor,
                                        )
                                    }
                                }
                                if (todayLine != null) {
                                    ThemeText(
                                        todayLine,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CangxiaInkOnThemeBackdrop,
                                        modifier = Modifier.padding(top = 2.dp).clickable {
                                            if (timelineSyncEnabled && timelinePlaceChoice.source == com.zilo1002.cangxia.data.TimelinePlaceSource.DEVICE && com.zilo1002.cangxia.data.DevicePlaceStore.hasPermission(context)) {
                                                timelinePlaceNoticeRequested = true
                                                timelinePlaceRefreshTick++
                                            }
                                            placeChooserOpen = true
                                        },
                                        backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(),
                                        chosenOutline = CangxiaPalettes.current.outlineColor,
                                    )
                                } else {
                                    ThemeText(
                                        tr(R.string.timeline_place_not_set),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CangxiaAccent,
                                        modifier = Modifier.padding(top = 2.dp).clickable {
                                            if (timelineSyncEnabled && timelinePlaceChoice.source == com.zilo1002.cangxia.data.TimelinePlaceSource.DEVICE && com.zilo1002.cangxia.data.DevicePlaceStore.hasPermission(context)) {
                                                timelinePlaceNoticeRequested = true
                                                timelinePlaceRefreshTick++
                                            }
                                            placeChooserOpen = true
                                        },
                                        backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(),
                                        chosenOutline = CangxiaPalettes.current.outlineColor,
                                    )
                                }
                                if (showTimelinePlaceUpdated) {
                                    ThemeText(
                                        tr(R.string.timeline_place_updated),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CangxiaMuted,
                                        modifier = Modifier.padding(top = 2.dp),
                                        backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(),
                                        chosenOutline = CangxiaPalettes.current.outlineColor,
                                    )
                                }
                            }
                        }
                        item(key = "timeline-granularity") {
                            var granularityMenuOpen by remember { mutableStateOf(false) }
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.weight(1f))
                                Box {
                                    val granularityShape = RoundedCornerShape(18.dp)
                                    val granularityInk = UserTheme.backdropInk()
                                    val menuSurface = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(CangxiaPalettes.current)
                                    val menuGround = opaqueOver(menuSurface, UserTheme.currentBackdropEffectiveColor())
                                    val menuInk = readableInk(CangxiaPalettes.current.ink, menuGround)
                                    androidx.compose.material3.TextButton(
                                        onClick = { granularityMenuOpen = true },
                                        modifier = Modifier.border(1.dp, granularityInk.copy(alpha = .72f), granularityShape),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    ) {
                                        ThemeText(tr(timelineGranularity.labelRes) + " ▾", color = granularityInk, backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
                                    }
                                    androidx.compose.material3.DropdownMenu(expanded = granularityMenuOpen, onDismissRequest = { granularityMenuOpen = false },
                                        containerColor = menuSurface,
                                        tonalElevation = 0.dp,
                                    ) {
                                        TimelineGranularity.values().forEach { option ->
                                            androidx.compose.material3.DropdownMenuItem(
                                                text = { ThemeText(tr(option.labelRes), color = menuInk, backgroundForOutline = menuGround, chosenOutline = CangxiaPalettes.current.outlineColor) },
                                                trailingIcon = if (option == timelineGranularity) {
                                                    {
                                                        Icon(
                                                            androidx.compose.material.icons.Icons.Default.Check,
                                                            contentDescription = null,
                                                            tint = CangxiaAccent,
                                                        )
                                                    }
                                                } else null,
                                                onClick = { chooseTimelineGranularity(option); granularityMenuOpen = false },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        timelineGroups(
                            visibleNotes,
                            timelineGranularity,
                            today = LocalDate.now(ZoneId.systemDefault()),
                            shortYear = com.zilo1002.cangxia.util.NoteTimeFormat.shortYear,
                        ).forEach { group ->
                            item(key = "timeline-head-${group.key}") {
                                TimelineGroupHeader(
                                    group = group,
                                    devicePlace = effectiveTimelinePlace,
                                    showFestival = timelineGranularity == TimelineGranularity.DAY,
                                )
                            }
                            items(group.notes, key = { "timeline-${group.key}-${it.id}" }) { note ->
                                TimelineNoteRow(
                                    note = note,
                                    attachments = attachmentsByNote[note.id].orEmpty(),
                                    onClick = { handleNoteClick(note) },
                                    onLongClick = { startSelection(note.id) },
                                    isSelected = note.id in selectedNoteIds,
                                    searchTerms = activeSearchTerms,
                                    onSetImportance = setNoteImportance,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }
                    "tags" -> {
                        val groups = linkedMapOf<String, MutableList<Note>>()
                        visibleNotes.forEach { note ->
                            val tags = tagsOf(note).ifEmpty { listOf(tr(R.string.untagged)) }
                            tags.forEach { tag -> groups.getOrPut(tag) { mutableListOf() }.add(note) }
                        }
                        groups.forEach { (tag, taggedNotes) ->
                            item(key = "tag-$tag") {
                                ThemeText(tr(R.string.my_letters_tag, tag), style = MaterialTheme.typography.titleSmall, color = CangxiaInkOnThemeBackdrop, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp), backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
                            }
                            items(taggedNotes, key = { "${tag}-${it.id}" }) { note -> NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds, searchTerms = activeSearchTerms, onSetImportance = setNoteImportance)
                                Spacer(modifier = Modifier.height(12.dp)) }
                        }
                    }
                    "mindmap" -> {
                        // 2.2.4: the 排序 choice never touches the mind map — its branches and their letters keep the
                        // order they always had (newest created first, pinned on top).
                        val mindMapNotes = pinnedFirst(HomeSorting.sort(visibleNotes, HomeSort.DEFAULT))
                        val groups = linkedMapOf<String, MutableList<Note>>()
                        mindMapNotes.forEach { note ->
                            val branches = if (mindMapGrouping == "tag") {
                                tagsOf(note).ifEmpty { listOf(tr(R.string.untagged)) }.map { "#$it" }
                            } else {
                                val date = Instant.ofEpochMilli(note.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
                                listOf(when (dateGrouping) {
                                    "year" -> date.formatAs(DateStyle.YEAR)
                                    "month" -> date.formatAs(DateStyle.YEAR_MONTH)
                                    else -> date.formatAs(DateStyle.DATE)
                                })
                            }
                            branches.forEach { branch -> groups.getOrPut(branch) { mutableListOf() }.add(note) }
                        }
                        item(key = "mindmap-root") {
                            ThemeText(tr(R.string.my_letters), style = MaterialTheme.typography.titleMedium, color = CangxiaInkOnThemeBackdrop, modifier = Modifier.padding(vertical = 12.dp), backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
                        }
                        groups.forEach { (branch, branchNotes) ->
                            item(key = "mindmap-branch-$branch") {
                                ThemeText("└  $branch", style = MaterialTheme.typography.titleSmall, color = CangxiaInkOnThemeBackdrop, modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 6.dp), backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
                            }
                            items(branchNotes, key = { "branch-$branch-${it.id}" }) { note ->
                                Row(modifier = Modifier.padding(start = 24.dp)) {
                                    ThemeText("✉", color = CangxiaAccent, modifier = Modifier.padding(end = 8.dp, top = 12.dp), backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
                                    Box(Modifier.weight(1f)) { NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds, searchTerms = activeSearchTerms, onSetImportance = setNoteImportance) }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }
                    else -> {
                        if (homeGroup == HomeGroup.NONE) {
                            items(visibleNotes, key = { it.id }) { note ->
                                NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds, searchTerms = activeSearchTerms, onSetImportance = setNoteImportance)
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        } else {
                            // Grouped list: pinned letters stay on top without a header; the rest
                            // are sectioned by year/month/day/tag, in the order sort chose.
                            val (pinnedNotes, groupedNotes) = visibleNotes.partition { it.pinnedAt > 0 }
                            if (pinnedNotes.isNotEmpty()) {
                                items(pinnedNotes, key = { it.id }) { note ->
                                    NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds, searchTerms = activeSearchTerms, onSetImportance = setNoteImportance)
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                            homeGroups(groupedNotes, homeGroup, tr(R.string.untagged)).forEach { group ->
                                item(key = "home-group-head-${homeGroup.key}-${group.key}") {
                                    ThemeText(trPlural(R.plurals.group_count, group.notes.size, group.label, group.notes.size), style = MaterialTheme.typography.titleSmall, color = CangxiaInkOnThemeBackdrop, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp), backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
                                }
                                items(group.notes, key = { "home-group-${homeGroup.key}-${group.key}-${it.id}" }) { note ->
                                    NoteCard(note = note, attachments = attachmentsByNote[note.id].orEmpty(), onClick = { handleNoteClick(note) }, onLongClick = { startSelection(note.id) }, isSelected = note.id in selectedNoteIds, searchTerms = activeSearchTerms, onSetImportance = setNoteImportance)
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
        }
        }
        }
    }
    }
    }
    // The custom-theme editor is a same-window overlay (not a Dialog window),
    // so it must be composed AFTER the drawer/home content or the home page
    // draws over it and tapping 编辑 appears to do nothing (2.6.2 regression:
    // it sat with the Dialog-window declarations before ModalNavigationDrawer).
    UserThemeOverlayHost(userThemeOpenState, userThemeSavedIdState, onPaletteChange)
}

/** 2.5.1.1 timeline group header: the group label, then the weather+place line when there is one.
 *  The phone-synced line (only with the settings switch on and a readable phone place) wins; its
 *  weather is looked up for the group's representative date and cached per date. Otherwise the
 *  first weathered / located note in the group supplies the line; with neither, the line is omitted. */
@Composable
private fun TimelineGroupHeader(group: TimelineGroup, devicePlace: com.zilo1002.cangxia.data.PhotoLocation?, showFestival: Boolean = false) {
    val context = LocalContext.current
    var deviceLine by remember(group.key, devicePlace?.lat, devicePlace?.lng, devicePlace?.name) { mutableStateOf<String?>(null) }
    LaunchedEffect(group.key, devicePlace?.lat, devicePlace?.lng, devicePlace?.name) {
        val place = devicePlace ?: run { deviceLine = null; return@LaunchedEffect }
        val dateIso = com.zilo1002.cangxia.data.NoteWeatherStore.representativeDateIso(group.notes) ?: return@LaunchedEffect
        val weather = com.zilo1002.cangxia.data.DeviceWeatherCache.get(context, place.lat, place.lng, dateIso)
            ?: withContext(Dispatchers.IO) { com.zilo1002.cangxia.data.NoteWeatherStore.fetchArchive(place.lat, place.lng, dateIso) }
                ?.also { com.zilo1002.cangxia.data.DeviceWeatherCache.put(context, place.lat, place.lng, dateIso, it) }
        deviceLine = com.zilo1002.cangxia.data.NoteWeatherStore.deviceLine(
            com.zilo1002.cangxia.data.PhotoLocationStore.labelFor(place.lat, place.lng, place.name),
            weather,
        )
    }
    val line = deviceLine ?: com.zilo1002.cangxia.data.NoteWeatherStore.groupLine(group.notes)
    Column(Modifier.padding(top = 12.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            ThemeText(
                trPlural(R.plurals.group_count, group.notes.size, group.label, group.notes.size),
                style = MaterialTheme.typography.titleMedium,
                color = CangxiaInkOnThemeBackdrop,
                backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(),
                chosenOutline = CangxiaPalettes.current.outlineColor,
            )
            if (showFestival) {
                val repDate = remember(group.key) {
                    group.notes.maxByOrNull { it.createdAt }?.let {
                        Instant.ofEpochMilli(it.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()
                    }
                }
                val fest = repDate?.let { com.zilo1002.cangxia.data.FestivalCalendar.festivalOn(it) }
                if (fest != null) {
                    Spacer(Modifier.width(6.dp))
                    ThemeText(
                        tr(fest.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = CangxiaInkOnThemeBackdrop,
                        modifier = Modifier.padding(bottom = 2.dp),
                        backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(),
                        chosenOutline = CangxiaPalettes.current.outlineColor,
                    )
                }
            }
        }
        if (line != null) {
            ThemeText(line, style = MaterialTheme.typography.bodySmall, color = CangxiaInkOnThemeBackdrop, modifier = Modifier.padding(top = 2.dp), backgroundsForOutline = UserTheme.currentBackdropOutlineGrounds(), chosenOutline = CangxiaPalettes.current.outlineColor)
        }
    }
}

/** 2.5.1.1 timeline entry (reference shape, kept in the app's own theme colours): time on the left,
 *  the first media block above the text, the preview text, then the tags row. Same in 按日/按月/按年 —
 *  only the group header above changes. Tap opens, long-press selects, as before. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineNoteRow(
    note: Note,
    attachments: List<com.zilo1002.cangxia.data.Attachment>,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    isSelected: Boolean,
    searchTerms: List<String>,
    /** 2.5.2.7: right-swipe sets importance in the timeline too. */
    onSetImportance: (Long, Int) -> Unit = { _, _ -> },
) {
    var importanceDialog by remember(note.id) { mutableStateOf(false) }
    val zone = ZoneId.systemDefault()
    val timeText = remember(note.createdAt) {
        val pattern = if (com.zilo1002.cangxia.util.NoteTimeFormat.hour12) "h:mm a" else "HH:mm"
        Instant.ofEpochMilli(note.createdAt).atZone(zone)
            .format(DateTimeFormatter.ofPattern(pattern, java.util.Locale.getDefault()))
    }
    val firstMedia = remember(attachments) {
        attachments
            .filter { com.zilo1002.cangxia.data.MediaKinds.effectiveKind(it.kind, it.path) in setOf("photo", "gif", "drawing", "video") && it.path.isNotBlank() }
            .sortedWith(compareBy<com.zilo1002.cangxia.data.Attachment> { it.position }.thenBy { it.createdAt }.thenBy { it.id })
            .firstOrNull()
    }
    val preview = remember(note.body, note.title, searchTerms) {
        if (searchTerms.isEmpty()) previewBody(note.body).ifBlank { note.title.trim() }
        else searchSnippet(searchableBody(note.body), searchTerms)
    }
    // 纠正口径: 时间轴行内的正文预览同样镜像阅读字体/有效色; 时间与标签是 meta 不变。
    val (rowPaper, rowPaperText) = backgroundColors(note.backgroundKey)
    val (readingFamily, readingWeight) = rememberFontFamily(readingCardFontKey(note.fontFamily))
    // 2.5.5.2: 时间轴行实际底（显式材质填充或透明垫在主题底上）先算好，正文预览按该实际底判定内容色。
    val palette = CangxiaPalettes.current
    val rowFill = if (palette.card.material != null && note.backgroundKey != "photo") themeCardSurfaceColor(palette) else Color.Transparent
    val rowContentInk = cardContentInkOnGround(note.fontColorHex, rowPaperText, opaqueOver(rowFill, palette.background), palette.ink)
    val previewText = if (searchTerms.isEmpty() || preview.isEmpty()) {
        androidx.compose.ui.text.AnnotatedString(preview)
    } else {
        highlightSearchMatches(
            preview,
            searchTerms,
            androidx.compose.ui.text.SpanStyle(
                background = CangxiaAccent.copy(alpha = .38f),
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            ),
        )
    }
    // 2.5.1.6: an explicitly picked card material fills this row too (photo backs never do);
    // the row's interface meta (time/tags/own weather line) is judged against the fill composited
    // over each backdrop ground. The preview text below stays reading-mode content (excluded).
    val metaGrounds = if (rowFill == Color.Transparent) UserTheme.currentBackdropOutlineGrounds() else UserTheme.currentBackdropOutlineGrounds().map { opaqueOver(rowFill, it) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(rowFill)
            .then(if (isSelected) Modifier.border(2.dp, CangxiaAccent, RoundedCornerShape(12.dp)) else Modifier)
            .importanceSwipe(enabled = !isSelected) { importanceDialog = true }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // 2.5.1.6: the left time is interface meta on the backdrop itself — it used to be plain
        // muted-slate text with no outline path at all (dark on dark, invisible). It now follows
        // the theme ink exactly like the date rows (custom chosen literal, else base/built-in
        // fallback via CangxiaInkOnThemeBackdrop), through the same ThemeText/typography path as
        // the headers; being labelMedium it takes the finest outline tier (themeTextOutlineWidthDp
        // clamps small sizes to the 0.7dp minimum in ThemeText).
        ThemeText(
            timeText,
            style = MaterialTheme.typography.labelMedium,
            color = CangxiaInkOnThemeBackdrop,
            modifier = Modifier.width(56.dp).padding(top = 2.dp),
            backgroundsForOutline = metaGrounds,
            chosenOutline = palette.outlineColor,
        )
        Column(Modifier.weight(1f)) {
            if (firstMedia != null) {
                val thumb = rememberAttachmentThumbnail(firstMedia)
                Box(
                    Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp))
                        .background(CangxiaBorder.copy(alpha = .35f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (thumb != null) {
                        androidx.compose.foundation.Image(
                            bitmap = thumb,
                            contentDescription = null,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (com.zilo1002.cangxia.data.MediaKinds.effectiveKind(firstMedia.kind, firstMedia.path) == "video") {
                        Text(
                            "▶", color = Color.White,
                            modifier = Modifier.background(Color(0x77000000), RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            if (preview.isNotEmpty()) {
                if (firstMedia != null) Spacer(Modifier.height(8.dp))
                Text(
                    previewText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = readingFamily,
                    fontWeight = readingWeight,
                    color = rowContentInk,
                    maxLines = 4,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            val tags = tagsOf(note)
            if (tags.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                ThemeText(
                    tags.joinToString(" ") { "#$it" },
                    style = MaterialTheme.typography.labelMedium,
                    color = CangxiaInkOnThemeBackdrop,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    backgroundsForOutline = metaGrounds,
                    chosenOutline = palette.outlineColor,
                )
            }
            // 2.5.1.2: this note's own saved place/weather, small under its tags (the phone's
            // current weather is never read as this note's — that only lives in the headers).
            val ownLine = remember(note.id, note.locationLat, note.locationLng, note.locationName, note.weatherText, note.weatherTempC) {
                com.zilo1002.cangxia.data.NoteWeatherStore.groupLine(listOf(note))
            }
            if (ownLine != null) {
                Spacer(Modifier.height(2.dp))
                ThemeText(
                    ownLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = CangxiaInkOnThemeBackdrop,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    backgroundsForOutline = metaGrounds,
                    chosenOutline = palette.outlineColor,
                )
            }
            // 2.5.2.7: set importance shows under the preview/tags/own line, in the same row family;
            // unset renders nothing, so the timeline row keeps its exact height.
            if (note.importance.coerceIn(0, 5) > 0) {
                Spacer(Modifier.height(4.dp))
                ImportanceDots(note.importance)
            }
        }
        MoodCardIcon(note.mood, modifier = Modifier.padding(start = 6.dp, top = 2.dp), fontSize = 18.sp)
    }
    if (importanceDialog) {
        ImportanceDialog(noteId = note.id, initialImportance = note.importance, onDismiss = { importanceDialog = false }, onSave = onSetImportance)
    }
}

/** Multi-select survives rotation and fold/unfold; ids are stored as a plain list. */
internal val SelectedNoteIdsSaver = listSaver<Set<Long>, Long>(
    save = { it.toList() },
    restore = { it.toSet() },
)

/**
 * Entry-frame isolation hosts (see the state declarations in [HomeScreen]):
 * the open flags are read here, in these two-line scopes, so opening the
 * custom-theme editor or the splash settings recomposes only the host plus
 * the overlay itself - the home body underneath (drawer, scaffold, note
 * lists) is not re-executed in the entry frame. The theme host must stay
 * composed after the drawer/home content (see its call site) or home draws
 * over the same-window overlay.
 */
@Composable
private fun UserThemeOverlayHost(
    openState: MutableState<Boolean>,
    savedIdState: MutableState<String?>,
    onPaletteChange: (String) -> Unit,
) {
    if (openState.value) UserThemeDialog(
        savedThemeId = savedIdState.value,
        onSaved = { openState.value = false; savedIdState.value = null; onPaletteChange(com.zilo1002.cangxia.ui.theme.UserTheme.KEY) },
        onDismiss = { openState.value = false; savedIdState.value = null },
    )
}

@Composable
private fun SplashSettingsHost(openState: MutableState<Boolean>) {
    if (openState.value) com.zilo1002.cangxia.ui.splash.SplashSettingsScreen(onDismiss = { openState.value = false })
}
