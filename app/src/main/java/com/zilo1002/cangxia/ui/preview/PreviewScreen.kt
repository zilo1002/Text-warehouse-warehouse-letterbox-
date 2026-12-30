package com.zilo1002.cangxia.ui.preview

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow

import com.zilo1002.cangxia.ui.editor.features.voiceDurationFromExtra

import com.zilo1002.cangxia.ui.photo.EdgeToEdgeWhile
import com.zilo1002.cangxia.ui.photo.FULL_SCREEN_MAX_PX
import com.zilo1002.cangxia.ui.photo.FullPhotoBackdrop
import com.zilo1002.cangxia.ui.photo.hasPhotoBackground
import com.zilo1002.cangxia.ui.photo.photoPalette
import com.zilo1002.cangxia.ui.photo.rememberPhotoBackdrop
import com.zilo1002.cangxia.ui.photo.rememberPhotoScrimPercent
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.Brush
import com.zilo1002.cangxia.util.tr

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.graphics.RectF
import android.media.MediaMetadataRetriever
import android.graphics.Paint
import android.graphics.Typeface
import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import android.widget.VideoView
import androidx.core.content.FileProvider
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Share
import com.zilo1002.cangxia.ui.theme.christmasReaderBand
import androidx.compose.ui.focus.focusRequester
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.StickerLayer
import com.zilo1002.cangxia.data.NoteRevision
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.ui.CangxiaViewModel
import com.zilo1002.cangxia.ui.editor.NoteBackgroundImage
import com.zilo1002.cangxia.ui.editor.features.paperCreases
import com.zilo1002.cangxia.ui.editor.features.ReaderMedia
import com.zilo1002.cangxia.ui.editor.features.MediaBleedBounds
import com.zilo1002.cangxia.ui.editor.features.ProvideMediaBleed
import com.zilo1002.cangxia.ui.editor.features.mediaBleedHost
import com.zilo1002.cangxia.data.MediaLayout
import com.zilo1002.cangxia.data.MediaAlign
import com.zilo1002.cangxia.data.MediaFrame
import com.zilo1002.cangxia.ui.editor.features.PlantBorderDecoration
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.ui.editor.features.foldPanels
import com.zilo1002.cangxia.ui.editor.features.foldPaperHeightDp
import com.zilo1002.cangxia.ui.editor.features.foldPaperWidthFraction
import com.zilo1002.cangxia.ui.editor.features.PaperPatternDecoration
import com.zilo1002.cangxia.ui.editor.features.paperRuling
import com.zilo1002.cangxia.ui.paper.paperRowsBlock
import com.zilo1002.cangxia.ui.editor.features.rememberFontFamily
import androidx.compose.ui.text.font.FontFamily
import com.zilo1002.cangxia.ui.editor.features.moodEmoji
import com.zilo1002.cangxia.ui.editor.features.VoicePlayer
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.themeBackdrop
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaEyeProtectBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaNoteInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.ui.theme.isLighthouseLetter
import com.zilo1002.cangxia.ui.theme.isSunsetPostbox
import com.zilo1002.cangxia.ui.theme.isChristmasB
import com.zilo1002.cangxia.ui.theme.OutlinedThemeIcon
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.util.formatDate
import com.zilo1002.cangxia.util.formatDateTime
import com.zilo1002.cangxia.util.formatDateTimeSeconds
import androidx.compose.runtime.produceState
import androidx.compose.ui.layout.layout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.luminance

/** Parses "#RRGGBB" / "#AARRGGBB" (or the same without "#"); [fallback] on bad input. */
private fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val argb = when (clean.length) {
            6 -> "FF$clean"
            8 -> clean
            else -> return fallback
        }
        Color(argb.toLong(16))
    } catch (_: Exception) {
        fallback
    }
}

/** 2.4.9.6: the already-loaded copy of a letter, so the reader's first frame is the letter itself
 *  instead of a blank default-paper frame that flips when the database read lands. */
internal fun seedNoteFor(noteId: Long, notes: List<Note>): Note? = notes.firstOrNull { it.id == noteId }

/** 2.4.9.6: one letter's attachments from the already-loaded stream, in display order. */
internal fun seedAttachmentsFor(noteId: Long, all: List<Attachment>): List<Attachment> =
    all.filter { it.noteId == noteId }.sortedBy { it.position }

/** Split a note's comma-joined tags into a clean list (no '#', no blanks). */
private fun tagsOf(note: Note): List<String> =
    note.tags.split(",")
        .map { it.trim().removePrefix("#") }
        .filter { it.isNotEmpty() }

/** 2.4.0 阅读翻页方式 (ordinary notes; templates keep their own reading).
 *  2.4.9.3: PAN/SIMULATE removed at her request; a stored PAN/SIMULATE falls back to SCROLL. */
private enum class ReaderFlipMode { SCROLL, FLIP, VOLUME }

/** 2.4.0 左右翻页的覆盖效果. */
private enum class ReaderFlipCover { SMOOTH, COVER, NONE }

/**
 * Preview is the LAST step of the flow and is read-only.
 * It renders the saved note faithfully: its background, font, mood,
 * tags, attachments (in position order) and fold panels.
 * The eye icon toggles eye protection: a warm beige background.
 *
 * Background precedence (same rule as the editor): an explicitly chosen
 * background (any key other than "paper") wins over eye protection;
 * eye protection only recolors the default paper background.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreviewScreen(
    noteId: Long,
    viewModel: CangxiaViewModel,
    onBack: () -> Unit,
    /** Opens the editor, carrying the reader's current scroll offset (px) so it lands on this passage. */
    onEdit: (Int) -> Unit,
    /** The editor's scroll offset (px) when saving opened this reader; null = the saved reading place. */
    initialScrollPx: Int? = null,
    onDeleted: () -> Unit,
    /** True in the right-hand pane of 双栏阅读: the back arrow becomes a close button that empties the pane. */
    inPane: Boolean = false,
    /** 1.6.6: show the paper's fold creases (only for a letter opened from 信封抽取 / 信封叠放). */
    showFold: Boolean = false,
) {
    var note by remember(noteId) { mutableStateOf(seedNoteFor(noteId, viewModel.notes.value)) }
    // 2.0.8: the first tick after opening keeps one history version of the letter before it.
    var tickedSinceOpen by remember { mutableStateOf(false) }
    var attachments by remember(noteId) { mutableStateOf(seedAttachmentsFor(noteId, viewModel.allAttachments.value)) }
    val eyeProtection by viewModel.eyeProtection.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingReminder by remember { mutableStateOf<PendingNoteReminder?>(null) }
    val exactAlarmSettingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val request = pendingReminder
        pendingReminder = null
        if (request != null && com.zilo1002.cangxia.data.NoteReminders.canScheduleExact(context)) {
            val result = com.zilo1002.cangxia.data.NoteReminders.schedule(context, request.noteId, request.title, request.atMillis, request.mode)
            if (result == com.zilo1002.cangxia.data.NoteReminders.ScheduleResult.SCHEDULED) Toast.makeText(context, tr(R.string.note_reminder_saved), Toast.LENGTH_SHORT).show()
            else Toast.makeText(context, tr(R.string.note_reminder_failed), Toast.LENGTH_LONG).show()
        } else if (request != null) Toast.makeText(context, tr(R.string.note_reminder_exact_required), Toast.LENGTH_LONG).show()
    }
    fun applyReminder(request: PendingNoteReminder) {
        when (com.zilo1002.cangxia.data.NoteReminders.schedule(context, request.noteId, request.title, request.atMillis, request.mode)) {
            com.zilo1002.cangxia.data.NoteReminders.ScheduleResult.SCHEDULED -> Toast.makeText(context, tr(R.string.note_reminder_saved), Toast.LENGTH_SHORT).show()
            com.zilo1002.cangxia.data.NoteReminders.ScheduleResult.EXACT_ALARM_PERMISSION_REQUIRED -> {
                pendingReminder = request
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    runCatching { exactAlarmSettingsLauncher.launch(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))) }
                        .onFailure { Toast.makeText(context, tr(R.string.note_reminder_exact_required), Toast.LENGTH_LONG).show(); pendingReminder = null }
                } else {
                    Toast.makeText(context, tr(R.string.note_reminder_exact_required), Toast.LENGTH_LONG).show()
                    pendingReminder = null
                }
            }
            com.zilo1002.cangxia.data.NoteReminders.ScheduleResult.NOTIFICATIONS_DISABLED -> Toast.makeText(context, tr(R.string.note_reminder_notifications_off), Toast.LENGTH_LONG).show()
            else -> Toast.makeText(context, tr(R.string.note_reminder_failed), Toast.LENGTH_LONG).show()
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val request = pendingReminder
        pendingReminder = null
        if (granted && request != null && com.zilo1002.cangxia.data.NoteReminders.canNotify(context)) applyReminder(request)
        else if (request != null) Toast.makeText(context, tr(R.string.note_reminder_permission_denied), Toast.LENGTH_LONG).show()
    }
    fun requestReminderPermission(request: PendingNoteReminder) {
        if (Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            pendingReminder = request
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (!com.zilo1002.cangxia.data.NoteReminders.canNotify(context)) {
            Toast.makeText(context, tr(R.string.note_reminder_notifications_off), Toast.LENGTH_LONG).show()
        } else applyReminder(request)
    }
    var menuExpanded by remember { mutableStateOf(false) }
    var reminderModeOpen by remember { mutableStateOf(false) }
    // 1.9.0: 导出 PDF first asks for the layout (columns, alignment, paper, text size), then where to save.
    var pdfOptions by remember { mutableStateOf(PdfOptions()) }
    var pdfPaperPicked by remember { mutableStateOf(false) }
    var showPdfOptions by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    // 2.0.1 导出 PDF: the options sheet shows the first page live; 保存 writes the PDF to the cache and asks where
    // to put it. Tapping the page opens every page full size (with its own 保存).
    var pdfReadyFile by remember { mutableStateOf<File?>(null) }
    var pdfPreviewFile by remember { mutableStateOf<File?>(null) }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val ready = pdfReadyFile
        pdfReadyFile = null
        if (uri != null && ready != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out -> ready.inputStream().use { it.copyTo(out) } }
                        ?: error(tr(R.string.pdf_create_failed))
                }
            }
                .onSuccess { pdfPreviewFile = null; Toast.makeText(context, tr(R.string.pdf_saved), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, tr(R.string.pdf_save_failed, it.message ?: tr(R.string.error_file_not_writable)), Toast.LENGTH_LONG).show() }
        }
    }
    fun pdfFileName(saved: Note): String {
        val stem = saved.title.ifBlank { tr(R.string.pdf_default_stem) }.replace(Regex("[\\/:*?\"<>|]"), "_").take(36)
        return tr(R.string.pdf_file_name, stem)
    }
    // 2.2.7: what the live-page PDF was last written from (set inside the PDF lock once the file is complete).
    // 2.3.2: the live page and 预览 run through one PdfPipeline: a newer live page only stops an older live page, 预览
    // is never cancelled by one, and a failure toasts its real reason (2.3.1 swallowed it and left the page blank).
    val pdfThumbWritten = remember { java.util.concurrent.atomic.AtomicReference<PdfWriteKey?>(null) }
    val pdfPipeline = remember { PdfPipeline() }
    var pdfPreparing by remember { mutableStateOf(false) }
    /** Writes the PDF for [chosen] to a cache file (one PDF job at a time), or null with a toast. */
    suspend fun writePdfToCache(saved: Note, chosen: PdfOptions, name: String): File? {
        val forPdf = attachments.toList()
        val wanted = PdfWriteKey(saved to forPdf, chosen)
        val result = pdfPipeline.export(PdfJobs.WRITE_TIMEOUT_MS) { checkpoint ->
            // A fresh name per write: the enlarged preview remembers its file, so reusing one fixed path let a
            // rewrite truncate the PDF under a live renderer (3/4-column enlarged previews failing). Older files
            // for this note + kind are removed first, under the same lock that writes.
            val dir = File(context.cacheDir, "pdf").apply { mkdirs() }
            val prefix = "$name-${saved.id}-"
            dir.listFiles()?.filter { it.name.startsWith(prefix) }?.forEach { runCatching { it.delete() } }
            val file = File(dir, "$prefix${System.currentTimeMillis()}.pdf")
            val thumbFile = File(context.cacheDir, "pdf/thumb-${saved.id}.pdf")
            PdfJobs.run {
                // 2.2.7: the live page already wrote this exact PDF — copy it instead of writing it again.
                val reused = canReusePdf(pdfThumbWritten.get(), wanted, thumbFile.isFile && thumbFile.length() > 0) &&
                    runCatching { thumbFile.copyTo(file, overwrite = true); true }.getOrDefault(false)
                if (!reused) writeNotePdf(context, android.net.Uri.fromFile(file), saved, forPdf, chosen, checkpoint)
                // A PDF that reads back with no pages is a failed write, not a blank preview.
                check(file.isFile && file.length() > 0 && pdfPageCount(file) > 0) { tr(R.string.pdf_create_failed) }
            }
            file
        }
        return when (result) {
            is PdfResult.Done -> result.value
            is PdfResult.Failed -> {
                val message = if (result.error is PdfTimeoutException) tr(R.string.pdf_timeout)
                    else tr(R.string.pdf_save_failed, PdfPipeline.shortReason(result.error))
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                null
            }
            PdfResult.Superseded -> null
        }
    }
    val pdfThumbNote = note
    val pdfThumbAttachments = attachments.toList()
    val pdfThumb: (suspend (PdfOptions) -> PdfResult<PdfThumb?>)? = remember(pdfThumbNote, pdfThumbAttachments, pdfPipeline) {
        pdfThumbNote?.let { saved ->
            val render: suspend (PdfOptions) -> PdfResult<PdfThumb?> = { chosen ->
                pdfPipeline.thumb { checkpoint ->
                    val file = File(context.cacheDir, "pdf/thumb-${saved.id}.pdf").apply { parentFile?.mkdirs() }
                    PdfJobs.run {
                        // First-page-only now: never mark this file reusable as the full export, and do not pay for
                        // a page count (pages = 0 means unknown) just to label the thumbnail.
                        pdfThumbWritten.set(null)
                        writeNotePdf(context, android.net.Uri.fromFile(file), saved, pdfThumbAttachments, chosen, checkpoint, firstPageOnly = true)
                        renderPdfPage(file, 0, 720)?.let { PdfThumb(it, 0) }
                    }
                }
            }
            render
        }
    }
    fun openPdfPreview(chosen: PdfOptions) {
        if (pdfPreparing) return
        if (chosen.paper != pdfOptions.paper) pdfPaperPicked = true
        pdfOptions = chosen
        val saved = note ?: return
        pdfPreparing = true
        scope.launch {
            try {
                writePdfToCache(saved, chosen, "preview")?.let { showPdfOptions = false; pdfPreviewFile = it }
            } finally {
                pdfPreparing = false
            }
        }
    }
    /** Bottom-right 导出 in the options sheet: write the full PDF and go straight to choosing where to save it. */
    fun exportPdf(chosen: PdfOptions) {
        if (pdfPreparing) return
        if (chosen.paper != pdfOptions.paper) pdfPaperPicked = true
        pdfOptions = chosen
        val saved = note ?: return
        pdfPreparing = true
        scope.launch {
            try {
                writePdfToCache(saved, chosen, "export")?.let { file ->
                    showPdfOptions = false
                    pdfReadyFile = file
                    pdfLauncher.launch(pdfFileName(saved))
                }
            } finally {
                pdfPreparing = false
            }
        }
    }
    if (showPdfOptions) {
        PdfOptionsDialog(
            initial = pdfOptions,
            preview = pdfThumb,
            onDismiss = { showPdfOptions = false },
            onOpenPreview = { chosen -> openPdfPreview(chosen) },
            // Bottom-right 导出 writes the PDF and asks where to save it; tapping the thumbnail still opens the preview.
            onSave = { chosen -> exportPdf(chosen) },
            templateLetter = note?.templateId?.isNotEmpty() == true,
            preparing = pdfPreparing,
        )
    }
    pdfPreviewFile?.let { file ->
        PdfPreviewDialog(
            file = file,
            onBack = { pdfPreviewFile = null; showPdfOptions = true },
            onSave = {
                note?.let { saved ->
                    pdfReadyFile = file
                    pdfLauncher.launch(pdfFileName(saved))
                }
            },
        )
    }
    var showDeleteDialog by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    // 1.9.4 搜索本篇: query, the current match (global index over the body) and where the scroll viewport sits.
    var searchOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var searchQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var searchIndex by remember { mutableStateOf(0) }
    // 2.4.9.0: the search match the reader last jumped to; a re-layout (switching reading mode,
    // opening 阅读设置) re-reports the same match and must not pull the page back to it.
    var jumpedMatch by remember { mutableStateOf<Pair<String, Int>?>(null) }
    // 2.4.9.1: the SCROLL branch owns its ScrollState, recreated on each entry and seeded with the
    // carried offset (scrollSessionInitial, or the saved place on first open), so re-entering SCROLL
    // draws the right passage on the first frame.
    var readerScroll by remember { mutableStateOf(ScrollState(0)) }
    // 2.5.5: windowed lazy state for very long plain notes (see LongReaderItems). The sliced /
    // whole-column readers measured one layout tens of thousands of px tall and crashed on device.
    val longLazyState = androidx.compose.foundation.lazy.rememberLazyListState()
    var longRestored by remember(noteId) { mutableStateOf(false) }
    var longDisplayPage by remember(noteId) { mutableIntStateOf(0) }
    var scrollSession by remember { mutableStateOf(0) }
    var scrollSessionInitial by remember { mutableStateOf(0) }
    var viewportTop by remember { mutableStateOf(0f) }
    var viewportHeight by remember { mutableStateOf(0) }
    // 2.4.0 阅读设置: flip mode, side-swipe cover effect, landscape and the remembered position (per note).
    val readerPrefs = remember { context.getSharedPreferences("cangxia_prefs", Context.MODE_PRIVATE) }
    var readingMode by remember { mutableStateOf(runCatching { ReaderFlipMode.valueOf(readerPrefs.getString("reader_mode", "SCROLL") ?: "SCROLL") }.getOrDefault(ReaderFlipMode.SCROLL)) }
    var flipCover by remember { mutableStateOf(runCatching { ReaderFlipCover.valueOf(readerPrefs.getString("reader_cover", "SMOOTH") ?: "SMOOTH") }.getOrDefault(ReaderFlipCover.SMOOTH)) }
    var landscapeReading by remember { mutableStateOf(readerPrefs.getBoolean("reader_landscape", false)) }
    var rememberPosition by remember { mutableStateOf(readerPrefs.getBoolean("reader_remember_position", true)) }
    var showReaderSettings by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showNoteInfo by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    // Saving into a paged mode: seed the page from the editor's offset (page height estimated
    // from the window; the anchor effect below corrects it once measured) so the first frame is
    // already the passage being edited instead of page 0 flashing before the landing.
    var readerPage by remember(noteId) {
        mutableStateOf(
            if (initialScrollPx != null && initialScrollPx > 0 && readingMode != ReaderFlipMode.SCROLL) {
                val metrics = context.resources.displayMetrics
                val estPageHeightPx = (metrics.heightPixels - 120f * metrics.density).toInt().coerceAtLeast(1)
                initialScrollPx / estPageHeightPx
            } else 0,
        )
    }
    var readerTotalHeightPx by remember(noteId) { mutableStateOf(0) }
    var readerPageHeightPx by remember(noteId) { mutableStateOf(0) }
    var readerPageWidthPx by remember(noteId) { mutableStateOf(0) }
    var pendingReaderPage by remember(noteId) { mutableStateOf<Int?>(null) }
    var readerDragPx by remember(noteId) { mutableStateOf(0f) }
    var readerPosRestored by remember(noteId) { mutableStateOf(false) }
    var primarySliceTopY by remember(noteId) { mutableStateOf(0f) }
    // 2.4.8.9: px offset to carry into the next reading mode (set by onMode below); applied once
    // the new mode has measured, so switching modes lands on the same passage.
    // Seeded with the editor's offset after a save: paged modes land on it via the anchor effect,
    // the long reader restores from it, and the plain scroll column seeds from it below.
    var readerAnchorOffset by remember(noteId) { mutableStateOf(initialScrollPx) }
    // 2.4.9.2: switches land page-top aligned (ReadingPaging.landPage) with no in-page shift, so the
    // slice grid stays exact for every flip after a switch and the last page always shows its tail.
    var readerTurnJob by remember { mutableStateOf<Job?>(null) }
    // 2.4.8.9: must be remembered - a fresh Animatable per composition reset the turn progress
    // to 0 on every frame, so FLIP/VOLUME turns never animated in the UI and jumped.
    val readerAnim = remember { Animatable(0f) }
    fun readerPosKey(): String = "reader_pos_$noteId"
    fun turnReaderPage(target: Int, animate: Boolean, startProg: Float = 0f) {
        val count = com.zilo1002.cangxia.data.ReadingPaging.pageCount(readerTotalHeightPx, readerPageHeightPx)
        val t = target.coerceIn(0, (count - 1).coerceAtLeast(0))
        if (t == readerPage && pendingReaderPage == null) return
        // 2.4.9.2: any turn ends the pending switch landing - from here the reader owns the page.
        readerAnchorOffset = null
        if (!animate || (readingMode == ReaderFlipMode.FLIP && flipCover == ReaderFlipCover.NONE)) {
            readerTurnJob?.cancel()
            readerTurnJob = null
            readerAnchorOffset = null
            readerPage = t
            pendingReaderPage = null
            readerDragPx = 0f
        } else {
            // 2.4.8.9: cancel any turn still running, and always clear the pending page when this
            // turn ends (committed or cancelled) while it is still the current turn, so a cancelled
            // animation can never leave the source and target slices stuck overlapped on screen.
            readerTurnJob?.cancel()
            pendingReaderPage = t
            val job = scope.launch {
                val mine = currentCoroutineContext()[Job]
                try {
                    // 2.4.9.3: a drag release continues from the dragged fraction instead of
                    // restarting at 0 - restarting snapped the pages back to rest for a frame
                    // (the visible jump in her recording) before animating forward again.
                    val from = startProg.coerceIn(0f, 1f)
                    readerAnim.snapTo(from)
                    readerAnim.animateTo(1f, tween((280f * (1f - from)).toInt().coerceIn(60, 280)))
                    readerPage = t
                    readerAnchorOffset = null
                } finally {
                    if (readerTurnJob == mine) {
                        pendingReaderPage = null
                        readerTurnJob = null
                        readerDragPx = 0f
                    }
                }
            }
            readerTurnJob = job
        }
    }
    // 2.4.0 横屏阅读: landscape only for the full-screen reader; restored on exit.
    DisposableEffect(landscapeReading, inPane) {
        val activity = context as? android.app.Activity
        if (landscapeReading && !inPane) {
            activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
        onDispose {
            if (landscapeReading && !inPane) {
                activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }
    DisposableEffect(readingMode, readerPage, readerTotalHeightPx, readerPageHeightPx) {
        if (readingMode == ReaderFlipMode.VOLUME) {
            com.zilo1002.cangxia.data.VolumePageKeys.handler = { dir ->
                val count = com.zilo1002.cangxia.data.ReadingPaging.pageCount(readerTotalHeightPx, readerPageHeightPx)
                val t = com.zilo1002.cangxia.data.ReadingPaging.step(readerPage, dir, count)
                if (t != readerPage) { turnReaderPage(t, true); true } else false
            }
        }
        onDispose {
            if (readingMode == ReaderFlipMode.VOLUME) com.zilo1002.cangxia.data.VolumePageKeys.handler = null
        }
    }
    LaunchedEffect(readerScroll.maxValue, readerPageHeightPx, readerTotalHeightPx, readingMode, rememberPosition) {
        // After a save the editor's offset wins over the saved place (and applies even when
        // 记住位置 is off — it is switch continuity, not a remembered place); it also becomes
        // the saved place, so leaving and reopening does not jump back to the pre-edit spot.
        val carried = initialScrollPx
        if (!readerPosRestored && (rememberPosition || carried != null) && readingMode == ReaderFlipMode.SCROLL && readerScroll.maxValue > 0) {
            val saved = carried ?: readerPrefs.getInt(readerPosKey(), 0)
            if (saved > 0) readerScroll.scrollTo(saved.coerceIn(0, readerScroll.maxValue))
            if (carried != null && rememberPosition) readerPrefs.edit().putInt(readerPosKey(), carried).apply()
            readerPosRestored = true
        }
        if (!readerPosRestored && (rememberPosition || carried != null) && readingMode != ReaderFlipMode.SCROLL && readerPageHeightPx > 0 && readerTotalHeightPx > 0) {
            // 2.4.9.2: seed the pending anchor instead of landing once here; the anchor effect below
            // owns the landing and recomputes it whenever the measured heights change, until the
            // reader turns a page.
            readerAnchorOffset = carried ?: readerPrefs.getInt(readerPosKey(), 0)
            if (carried != null && rememberPosition) readerPrefs.edit().putInt(readerPosKey(), carried).apply()
            readerPosRestored = true
        }
    }
    // The scroll seed can be clamped by an early short layout (media still settling); once the
    // column is tall enough to hold the carried offset, settle on it exactly. One-shot, and only
    // for the plain scroll column — paged/long readers land via the anchor above.
    LaunchedEffect(noteId, initialScrollPx) {
        val target = initialScrollPx ?: return@LaunchedEffect
        if (target <= 0 || readingMode != ReaderFlipMode.SCROLL) return@LaunchedEffect
        val reached = kotlinx.coroutines.withTimeoutOrNull(1_500) {
            // maxValue starts at Int.MAX_VALUE before the first layout; that sentinel must not
            // count as "tall enough" or the settle fires before the column exists.
            androidx.compose.runtime.snapshotFlow { readerScroll.maxValue }.first { it >= target && it != Int.MAX_VALUE }
            true
        }
        if (reached == true && readerScroll.value != target) readerScroll.scrollTo(target)
    }
    // 2.4.8.9: carry the reading place across a mode switch (anchor set in onMode). The one-shot
    // restore above only runs on first open, so switching SCROLL/paged used to land at page 0 /
    // scroll 0 and the passage being read vanished. Applied once the new mode can measure: page
    // height and total height for paged modes, the scroll range for SCROLL.
    LaunchedEffect(readingMode, readerPageHeightPx, readerTotalHeightPx, readerScroll.maxValue, readerAnchorOffset) {
        val anchor = readerAnchorOffset ?: return@LaunchedEffect
        if (readingMode != ReaderFlipMode.SCROLL && readerPageHeightPx > 0 && readerTotalHeightPx > 0) {
            // 2.4.9.2: the anchor stays pending until the reader actually turns/drags (those clear
            // it) and is recomputed on every measured-height change, so a landing made with a stale
            // page height/total - the switch frame is drawn before anything re-measures - is repaired
            // to the same carried offset instead of staying on the wrong page for the whole session.
            readerPage = com.zilo1002.cangxia.data.ReadingPaging.landPage(anchor, readerPageHeightPx, readerTotalHeightPx)
        }
        // Entering SCROLL needs no effect: onMode seeds a fresh ScrollState with the carried offset.
    }
    // 2.4.9.2: if the measured content shrank (async font/image settle, width change) after a turn
    // landed on a now-nonexistent page, pull back to the last real page - otherwise the slice sits
    // past the end of the content and the reader is stuck on a blank page. The paged composition
    // also clamps what it draws, so this only keeps the saved place honest.
    LaunchedEffect(readingMode, readerPageHeightPx, readerTotalHeightPx, readerAnchorOffset, pendingReaderPage, readerPage) {
        if (readingMode == ReaderFlipMode.SCROLL || readerAnchorOffset != null || pendingReaderPage != null) return@LaunchedEffect
        if (readerPageHeightPx > 0 && readerTotalHeightPx > 0) {
            val clamped = com.zilo1002.cangxia.data.ReadingPaging.clampPage(readerPage, readerTotalHeightPx, readerPageHeightPx)
            if (clamped != readerPage) readerPage = clamped
        }
    }
    LaunchedEffect(readerScroll.isScrollInProgress, readingMode, rememberPosition) {
        if (!readerScroll.isScrollInProgress && readingMode == ReaderFlipMode.SCROLL && rememberPosition && note != null) {
            readerPrefs.edit().putInt(readerPosKey(), readerScroll.value).apply()
        }
    }
    LaunchedEffect(readerPage, readerPageHeightPx, readingMode, rememberPosition) {
        if (readingMode != ReaderFlipMode.SCROLL && rememberPosition && readerPageHeightPx > 0 && note != null) {
            readerPrefs.edit().putInt(readerPosKey(), readerPage * readerPageHeightPx).apply()
        }
    }
    var showHistoryDialog by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var revisions by remember { mutableStateOf<List<NoteRevision>>(emptyList()) }
    var selectedRevision by remember { mutableStateOf<NoteRevision?>(null) }

    LaunchedEffect(noteId) {
        val (loadedNote, loadedAttachments) = viewModel.loadNoteWithAttachments(noteId)
        note = loadedNote
        attachments = loadedAttachments
    }
    // A just-saved letter may not be in the seed yet (new letter: no row in the loaded list;
    // edited letter: the pre-edit copy), so the first frame would show the "…" placeholder or
    // the old text and then pop to the saved one. The live streams carry the saved row as soon
    // as the write lands — adopt it whenever it is newer than what is showing.
    val liveSeedNotes by viewModel.notes.collectAsState()
    val liveSeedAttachments by viewModel.allAttachments.collectAsState()
    LaunchedEffect(liveSeedNotes, liveSeedAttachments) {
        val fresh = seedNoteFor(noteId, liveSeedNotes) ?: return@LaunchedEffect
        if (note == null || fresh.updatedAt > (note?.updatedAt ?: 0L)) {
            note = fresh
            attachments = seedAttachmentsFor(noteId, liveSeedAttachments)
        }
    }

    val current = note
    val backgroundKey = current?.backgroundKey ?: "paper"
    val (plainBackgroundColor, plainPaperTextColor) = backgroundColors(backgroundKey)
    // 2.4.9.6 sheets replication: default paper follows the cat theme ground + ink.
    val catPaperColors = com.zilo1002.cangxia.ui.editor.features.catThemePaperColors(backgroundKey, com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current, panel = false)
    // 2.4.9.7 方案 A: 阅读页默认纸跟随纸笺极简的纸白 + 墨色；模板信、自选纸与照片背景不变。
    val paperMinimalPaperColors = if (current?.templateId.isNullOrEmpty()) {
        com.zilo1002.cangxia.ui.editor.features.paperMinimalPaperColors(backgroundKey, com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current, panel = false)
    } else null
    // 2.5.2.8: 四套全局主题默认纸阅读面同样落 paper 色（圣诞是奶油信纸面）。
    val globalPaperColors = com.zilo1002.cangxia.ui.editor.features.globalThemePaperColors(backgroundKey, com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current, panel = false)
    // 2.5.5.2: 场景系列主题（深海灯塔信/落日邮筒）默认纸跟随同样优先于纸笺极简/小猫（pattern 互斥）。
    val scenePaperColors = com.zilo1002.cangxia.ui.editor.features.sceneThemePaperColors(backgroundKey, com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current, panel = false)
    val followPaperColors = globalPaperColors ?: scenePaperColors ?: paperMinimalPaperColors ?: catPaperColors
    val backgroundColor = followPaperColors?.first ?: plainBackgroundColor
    val paperTextColor = followPaperColors?.second ?: plainPaperTextColor
    // 1.6.4: an uploaded picture covers the whole reader (the whole pane in 双栏阅读), fixed behind the scrolling text.
    val photoPath = current?.envelopeBackgroundPath.orEmpty()
    val hasPhoto = hasPhotoBackground(backgroundKey, photoPath)
    val catFollow = followPaperColors != null && globalPaperColors == null && scenePaperColors == null && !hasPhoto
    val paperMinimalFollow = paperMinimalPaperColors != null && !hasPhoto
    // 2.5.5.8 三套场景主题（非照片）阅读页按设计稿排顶栏：灯塔 返回/薄荷星/⋮，落日 返回/书签/⋮，
    // 圣诞 深绿框带上 返回/星/分享，标题与日期落在框带中央。星与书签即置顶开关；编辑、护眼、历史收进 ⋮。
    val readerScenePalette = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current
    val readerSceneChrome = !hasPhoto && (readerScenePalette.isLighthouseLetter || readerScenePalette.isSunsetPostbox || readerScenePalette.isChristmasB)
    val christmasBand = readerSceneChrome && readerScenePalette.isChristmasB && !inPane
    val photoBackdrop = if (hasPhoto) rememberPhotoBackdrop(photoPath, FULL_SCREEN_MAX_PX) else null
    val scrimPercent = rememberPhotoScrimPercent()
    val photoColors = photoBackdrop?.let { remember(it, scrimPercent) { photoPalette(it.luminance, scrimPercent) } }
    val backgroundTextColor = photoColors?.text ?: paperTextColor
    val chromeColor = photoColors?.text ?: CangxiaInk
    // In the reader pane the list sits beside it, so the window stays as it is; full screen goes edge to edge.
    // 1.9.1: full screen always goes edge to edge, like the editor (1.9.0), so both top bars sit at the same height.
    EdgeToEdgeWhile(enabled = !inPane, lightIcons = photoColors?.lightText ?: (christmasBand || com.zilo1002.cangxia.ui.editor.features.isSoftPaper(paperTextColor)))
    // Keep the selected paper while applying the warm eye-protection tint to every background.
    // 2.4.9.6: with no letter seeded yet, start from the theme background (not the default paper
    // colour) so the first frame cannot flash a different paper before the letter arrives.
    val pageBackground = if (current == null) CangxiaBackground else if (eyeProtection) {
        Color(
            red = backgroundColor.red * 0.64f + CangxiaEyeProtectBackground.red * 0.36f,
            green = backgroundColor.green * 0.64f + CangxiaEyeProtectBackground.green * 0.36f,
            blue = backgroundColor.blue * 0.64f + CangxiaEyeProtectBackground.blue * 0.36f,
            alpha = backgroundColor.alpha,
        )
    } else backgroundColor
    val fontColorHex = current?.fontColorHex ?: "#1F1E1D"
    val fontColor = parseHexColor(fontColorHex, backgroundTextColor)
    // Same rule as the editor: on a dark background the default ink is
    // unreadable, so fall back to the background's light text colour
    // unless the user picked a font colour.
    // 与编辑器同一口径：主题字体颜色只管界面文字，阅读里的笔记字色只认编辑里保存的颜色；
    // 没选过（哨兵）就用纸面自带字色，绝不回落到主题字体颜色。
    val chosenTextColor =
        if (fontColorHex.equals("#1F1E1D", ignoreCase = true) &&
            backgroundTextColor != CangxiaNoteInk
        ) {
            backgroundTextColor
        } else {
            fontColor
        }
    // 2.5.1.4: 阅读页顶栏是界面外表面，主题字体不再按顶栏底色翻色（图标细描边不变）；
    // 正文仍走下面 effectiveTextColor 的笔记内翻色。
    val chromeBackground = if (hasPhoto) photoColors?.scrim ?: pageBackground else pageBackground
    val chromeDisplayColor = chromeColor
    // 2.2.9: whatever colour was chosen, on a dark paper / picture the text turns light (and dark on a light one).
    val effectiveTextColor = com.zilo1002.cangxia.ui.theme.readableInk(
        chosenTextColor,
        if (photoColors != null) (if (photoColors.lightText) Color.Black else Color.White) else pageBackground,
    )
    val hintColor = if (backgroundTextColor != CangxiaNoteInk) {
        backgroundTextColor.copy(alpha = 0.6f)
    } else {
        CangxiaMuted
    }
    // 与编辑器同一口径：主题字体只管界面文字，阅读里的笔记内容只用编辑里保存的字体；
    // 没选过就保持系统默认，不回落到主题字体。
    val noteFontKey = current?.fontFamily ?: "default"
    val effectiveFontKey = com.zilo1002.cangxia.ui.theme.noteContentFontKey(noteFontKey)
    val (textFontFamily, textFontWeight) = rememberFontFamily(effectiveFontKey)
    val lineAlign = remember(current?.textAlign) { com.zilo1002.cangxia.data.LineAlign.parse(current?.textAlign) }
    val paraSpec = remember(current?.paraStyle) { com.zilo1002.cangxia.data.ParaStyle.parse(current?.paraStyle) }
    val textAlignment = com.zilo1002.cangxia.ui.editor.features.textAlignOf(lineAlign.base)
    // 2.2.5 纸张书写习惯: the same line height, spacing, margins and rules as the editor (see PaperWriting).
    val readerPaper = current?.backgroundKey ?: "paper"
    val paperWriting = com.zilo1002.cangxia.data.PaperWriting.of(readerPaper)
    val paperLineEm = com.zilo1002.cangxia.data.PaperWriting.lineHeightEm(readerPaper, paraSpec.lineHeightAll)
    val readerFontSp = current?.fontSizeSp ?: 18f
    val readerDensity = androidx.compose.ui.platform.LocalDensity.current
    // Measured wrap media/table heights + row widths (px): beside chunk fits media height.
    val wrapMediaHeights = remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }
    val wrapRowWidths = remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }
    // 2.2.6 版面适配纸: the rules follow the laid-out lines (whole-pixel rows, the letter's line colour / thickness).
    // 2.4.9.7 方案 A: 默认纸在纸笺极简下同样落细横线信纸（lined 行距 + 线色 #E6DFD2）。
    val paperMinimalReaderLineEm = com.zilo1002.cangxia.data.PaperWriting.lineHeightEm("lined", paraSpec.lineHeightAll)
    val readerRuling: com.zilo1002.cangxia.ui.paper.PaperRulingSpec? =
        if ((!paperWriting.ruled && !paperMinimalFollow) || hasPhotoBackground(readerPaper, current?.envelopeBackgroundPath.orEmpty())) null else with(readerDensity) {
            com.zilo1002.cangxia.ui.paper.PaperRulingSpec(
                key = if (paperMinimalFollow && !paperWriting.ruled) "lined" else readerPaper,
                lineHPx = com.zilo1002.cangxia.ui.paper.PaperRulingSpec.linePx(readerFontSp.sp.toPx(), if (paperMinimalFollow && !paperWriting.ruled) paperMinimalReaderLineEm else paperLineEm),
                textPx = readerFontSp.sp.toPx(),
                style = if (paperMinimalFollow && !paperWriting.ruled) com.zilo1002.cangxia.data.RuleStyle(color = (com.zilo1002.cangxia.data.RuleStyle.ALPHA shl 24) or 0xE6DFD2, widthScale = com.zilo1002.cangxia.data.RuleStyle.of(paraSpec).widthScale) else com.zilo1002.cangxia.data.RuleStyle.of(paraSpec),
                textLeftPx = 0f,
            )
        }
    val fontSizeSp = current?.fontSizeSp ?: 18f

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { CleanDialogWindow(); ThemeText(tr(R.string.delete_letter_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = { ThemeText(tr(R.string.delete_letter_body), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    scope.launch {
                        if (viewModel.deleteNote(noteId)) {
                            Toast.makeText(context, tr(R.string.deleted), Toast.LENGTH_SHORT).show()
                            onDeleted()
                        } else {
                            Toast.makeText(context, tr(R.string.letter_no_longer_exists), Toast.LENGTH_SHORT).show()
                            onBack()
                        }
                    }
                }) { ThemeText(tr(R.string.delete), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        )
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { CleanDialogWindow(); ThemeText(tr(R.string.history_title, revisions.size), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = {
                if (revisions.isEmpty()) ThemeText(tr(R.string.history_empty), backgroundForOutline = MaterialTheme.colorScheme.surface)
                else LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(revisions, key = { it.id }) { revision ->
                        Column(Modifier.fillMaxWidth().clickable { selectedRevision = revision; showHistoryDialog = false }.padding(vertical = 10.dp)) {
                            ThemeText(revision.title.ifBlank { tr(R.string.untitled_short) }, style = MaterialTheme.typography.titleSmall, color = CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface, outlineEnabledOverride = false)
                            ThemeText(formatDateTime(revision.savedAt), style = MaterialTheme.typography.labelSmall, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                            ThemeText(revision.body.take(100), maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface, outlineEnabledOverride = false)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHistoryDialog = false }) { ThemeText(tr(R.string.close), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        )
    }
    selectedRevision?.let { revision ->
        AlertDialog(
            onDismissRequest = { selectedRevision = null },
            title = { CleanDialogWindow(); ThemeText(revision.title.ifBlank { tr(R.string.untitled_version) }, backgroundForOutline = MaterialTheme.colorScheme.surface, outlineEnabledOverride = false) },
            text = { Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                ThemeText(tr(R.string.history_saved_at, formatDateTime(revision.savedAt)), style = MaterialTheme.typography.labelMedium, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                Spacer(Modifier.height(12.dp))
                ThemeText(revision.body, color = CangxiaInk, backgroundForOutline = MaterialTheme.colorScheme.surface, outlineEnabledOverride = false)
            } },
            confirmButton = { TextButton(onClick = {
                scope.launch {
                    val restored = viewModel.restoreRevision(noteId, revision.id)
                    if (restored) {
                        val loaded = viewModel.loadNoteWithAttachments(noteId)
                        note = loaded.first
                        attachments = loaded.second
                        revisions = viewModel.noteRevisions(noteId)
                        Toast.makeText(context, tr(R.string.history_restored), Toast.LENGTH_SHORT).show()
                    }
                    selectedRevision = null
                }
            }) { ThemeText(tr(R.string.history_restore), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
            dismissButton = { TextButton(onClick = { selectedRevision = null }) { ThemeText(tr(R.string.back), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        )
    }

    val searchSegments = remember(current?.body) { InlineMediaAnchors.parse(current?.body.orEmpty()) }
    val activeQuery = if (searchOpen) searchQuery.trim() else ""
    // Matches per text segment (stable lists, so each paragraph only redraws when the query changes).
    val segmentMatches = remember(searchSegments, activeQuery) {
        searchSegments.map { seg ->
            if (seg.divider != null || seg.anchorId != null) emptyList()
            else com.zilo1002.cangxia.data.TextSearch.find(seg.text.orEmpty(), activeQuery)
        }
    }
    val searchMatchCount = segmentMatches.sumOf { it.size }
    val isLongPlainReader = com.zilo1002.cangxia.data.LongReaderItems.isLong(current?.body?.length ?: 0)
    val longReaderItems = remember(searchSegments, segmentMatches, isLongPlainReader) {
        if (isLongPlainReader) com.zilo1002.cangxia.data.LongReaderItems.build(searchSegments, segmentMatches) else emptyList()
    }
    val scrollScope = rememberCoroutineScope()
    /** Where the reader is now, in content px, for handing to the editor so it opens on this passage. */
    fun currentReaderOffsetPx(): Int = when {
        readingMode == ReaderFlipMode.SCROLL && !isLongPlainReader -> readerScroll.value
        readingMode != ReaderFlipMode.SCROLL && readerPageHeightPx > 0 -> readerPage * readerPageHeightPx
        // Long scroll reader: its place is kept in prefs on every scroll stop (the lazy list's
        // pixel offset is only known inside longReaderContent).
        else -> readerPrefs.getInt(readerPosKey(), 0)
    }
    BackHandler(enabled = searchOpen) { searchOpen = false; searchQuery = ""; searchIndex = 0 }
    // 2.2.9 笔记密码: a locked letter opens only with its own pattern. 2.3.0: it stays open only while a screen of this
    // letter is showing; leaving it locks it again.
    DisposableEffect(noteId) {
        com.zilo1002.cangxia.data.NoteLock.hold(noteId)
        onDispose { com.zilo1002.cangxia.data.NoteLock.release(noteId) }
    }
    if (reminderModeOpen && current != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { reminderModeOpen = false },
            title = { CleanDialogWindow(); ThemeText(tr(R.string.note_reminder_set), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = { Column {
                androidx.compose.material3.TextButton(onClick = { reminderModeOpen = false; chooseNoteReminder(context, current.id, current.title, "notification") { at -> requestReminderPermission(PendingNoteReminder(current.id, current.title, at, "notification")) } }) { ThemeText(tr(R.string.note_reminder_notification), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                androidx.compose.material3.TextButton(onClick = { reminderModeOpen = false; chooseNoteReminder(context, current.id, current.title, "alarm") { at -> requestReminderPermission(PendingNoteReminder(current.id, current.title, at, "alarm")) } }) { ThemeText(tr(R.string.note_reminder_alarm), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            } },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { reminderModeOpen = false }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        )
    }
    if (current != null && !com.zilo1002.cangxia.data.NoteLock.isOpen(current)) {
        com.zilo1002.cangxia.ui.lock.NoteUnlockGate(
            title = current.title,
            lockHash = current.lockHash,
            onUnlocked = { com.zilo1002.cangxia.data.NoteLock.markOpen(current.id) },
            onCancel = onBack,
        )
        return
    }
    var lockDialog by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<com.zilo1002.cangxia.ui.lock.PatternMode?>(null) }
    lockDialog?.let { mode ->
        com.zilo1002.cangxia.ui.lock.PatternLockDialog(
            mode = mode,
            currentHash = current?.lockHash.orEmpty(),
            onResult = { hash ->
                lockDialog = null
                scope.launch {
                    if (viewModel.setLockHash(noteId, hash)) {
                        if (hash.isNotEmpty()) com.zilo1002.cangxia.data.NoteLock.markOpen(noteId)
                        note = viewModel.loadNoteWithAttachments(noteId).first ?: note
                        Toast.makeText(context, tr(if (hash.isEmpty()) R.string.note_lock_removed else R.string.note_lock_saved), Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { lockDialog = null },
        )
    }
    var exportChooser by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    // 2.2.9 Word: the same letter as a .docx (title, paragraphs, template fields, pictures), saved or shared.
    var docxReadyFile by remember { mutableStateOf<File?>(null) }
    val docxLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(DocxExport.MIME)) { uri ->
        val ready = docxReadyFile
        docxReadyFile = null
        if (uri != null && ready != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out -> ready.inputStream().use { it.copyTo(out) } } ?: error(tr(R.string.docx_failed))
                }
            }.onSuccess { Toast.makeText(context, tr(R.string.docx_saved), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, tr(R.string.docx_failed), Toast.LENGTH_LONG).show() }
        }
    }
    // 2.5.1.7 单篇 epub: 阅读右上角导出里加 epub 模式, 直接经 BookExport 写出 (带锁且已在阅读里解锁的才行).
    val epubLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BookExport.EPUB_MIME)) { uri ->
        if (uri != null) scope.launch {
            runCatching { viewModel.exportSelected(uri, setOf(noteId), "epub") }
                .onSuccess { Toast.makeText(context, tr(R.string.export_book_done), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, tr(R.string.error_cannot_write_selected), Toast.LENGTH_LONG).show() }
        }
    }
    val txtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) scope.launch {
            runCatching { viewModel.exportSelected(uri, setOf(noteId), "txt") }
                .onSuccess { Toast.makeText(context, tr(R.string.export_book_done), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, tr(R.string.error_cannot_write_selected), Toast.LENGTH_LONG).show() }
        }
    }
    fun exportDocx(share: Boolean) {
        val saved = note ?: return
        val forDoc = attachments.toList()
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { DocxExport.writeToCache(context, saved, forDoc) } }
                .onSuccess { file ->
                    if (share) DocxExport.share(context, file)
                    else { docxReadyFile = file; docxLauncher.launch(file.name) }
                }
                .onFailure { Toast.makeText(context, tr(R.string.docx_failed), Toast.LENGTH_LONG).show() }
        }
    }
    if (exportChooser) {
        ExportChooserDialog(
            onPdf = {
                exportChooser = false
                // 2.2.6: the PDF starts on the letter's own paper size (A4 / A5 / Letter / …).
                if (!pdfPaperPicked) pdfOptions = pdfOptions.copy(paper = PdfPaper.fromFoldSize(note?.foldPaperSize))
                showPdfOptions = true
            },
            onWord = { exportChooser = false; exportDocx(false) },
            onEpub = {
                exportChooser = false
                val stem = note?.title?.trim()?.replace(Regex("[\\/:*?\"<>|]"), "_")?.take(36)?.ifBlank { null } ?: "cangxia"
                epubLauncher.launch("$stem.epub")
            },
            onText = {
                exportChooser = false
                val stem = note?.title?.trim()?.replace(Regex("[\\/:*?\"<>|]"), "_")?.take(36)?.ifBlank { null } ?: "cangxia"
                txtLauncher.launch("$stem.txt")
            },
            onDismiss = { exportChooser = false },
        )
    }
    // 2.4.0: a plain letter's header, paper and unanchored media as one reusable column — drawn once in
    // scroll mode, and as clipped slices (only the committed page reports search matches) in paged modes.
    // 2.5.5: the plain reader's header, shared by the column reader and the windowed long reader.
    @Composable
    fun readerHeader() {
        val c = current ?: return
        // 1.9.4: without a title, the created / modified lines take the title's place, beside the mood emoji.
        val untitled = c.title.isBlank()
        // 2.2.7 字数 after the creation time.
        val readerWordCount = remember(c.body) { com.zilo1002.cangxia.data.WordCount.of(c) }
        // 2.5.5.8 圣诞框带已显示标题与日期时，纸面不再重复标题行。
        val bandHeader = christmasBand && !untitled
        if (!bandHeader) Row(verticalAlignment = Alignment.CenterVertically) {
            // 1.6.8: a letter without a title shows no title line (no 无标题 placeholder).
            if (untitled) Column(Modifier.weight(1f)) {
                ThemeText(tr(R.string.created_at, formatDateTime(c.createdAt)) + " · " + tr(R.string.word_count, readerWordCount), style = MaterialTheme.typography.labelMedium, color = hintColor, backgroundForOutline = pageBackground)
                ThemeText(tr(R.string.modified_at, formatDateTime(c.updatedAt)), style = MaterialTheme.typography.labelSmall, color = hintColor, backgroundForOutline = pageBackground)
            } else Text(
                text = c.title,
                // 2.4.9.7 方案 A: 纸笺极简下标题约 22sp；没选过字体时用系统衬线回退（思源宋体未随包内置）。
                style = MaterialTheme.typography.titleLarge.copy(
                    color = effectiveTextColor,
                    fontFamily = if (paperMinimalFollow && effectiveFontKey == "default") FontFamily.Serif else textFontFamily,
                    fontWeight = textFontWeight,
                    fontSize = if (paperMinimalFollow) 22.sp else (fontSizeSp + 4).sp,
                    textAlign = textAlignment,
                ),
                modifier = Modifier.weight(1f),
            )
            val moodIcon = moodEmoji(c.mood)
            if (moodIcon.isNotEmpty()) {
                Text(
                    text = moodIcon,
                    fontSize = 28.sp,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        if (!untitled && !bandHeader) {
            Spacer(modifier = Modifier.height(4.dp))
            ThemeText(tr(R.string.created_at, formatDateTime(c.createdAt)) + " · " + tr(R.string.word_count, readerWordCount), style = MaterialTheme.typography.labelMedium, color = hintColor, backgroundForOutline = pageBackground)
            ThemeText(tr(R.string.modified_at, formatDateTime(c.updatedAt)), style = MaterialTheme.typography.labelSmall, color = hintColor, backgroundForOutline = pageBackground)
        }
        // 2.5.5.8 深海灯塔信：标题与日期下一道小灯塔发光分隔线（设计稿）。
        if (readerSceneChrome && readerScenePalette.isLighthouseLetter && scenePaperColors != null && c.templateId.isNullOrEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            com.zilo1002.cangxia.ui.theme.LighthouseTitleDivider()
        }
        val tags = tagsOf(c)
        if (tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            ) {
                for (tag in tags) {
                    Box(
                        modifier = Modifier
                            .border(1.dp, CangxiaBorder, RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "#$tag",
                            fontFamily = textFontFamily,
                            fontWeight = textFontWeight,
                            fontSize = 14.sp,
                            color = effectiveTextColor,
                        )
                    }
                }
            }
        }
    }

    // 2.5.5: the plain reader's body style, shared by both readers above.
    @Composable
    fun readerBodyStyle(): androidx.compose.ui.text.TextStyle {
        val baseStyle = MaterialTheme.typography.bodyLarge
        return remember(
            baseStyle, effectiveTextColor, textFontFamily, textFontWeight, fontSizeSp, textAlignment,
            readerRuling, paperWriting, paperLineEm, paraSpec, readerPaper,
        ) {
        baseStyle.copy(
            color = effectiveTextColor,
            fontFamily = textFontFamily,
            fontWeight = textFontWeight,
            fontSize = fontSizeSp.sp,
            textAlign = textAlignment,
        ).let { st ->
            var out = st
            if (readerRuling != null) out = out.copy(
                lineHeight = with(readerDensity) { (readerRuling.lineHPx - .01f).toSp() },
                lineHeightStyle = com.zilo1002.cangxia.ui.paper.PaperRulingSpec.LINE_STYLE,
            ) else if (paperWriting.lineHeightEm != null || paperWriting.ruled) out = out.copy(lineHeight = (fontSizeSp * paperLineEm).sp)
            if (paraSpec.letterSpacingAll == null) {
                val ls = com.zilo1002.cangxia.data.PaperWriting.letterSpacingEm(readerPaper, null, paraSpec.lineHeightAll)
                if (ls != 0f) out = out.copy(letterSpacing = ls.em)
            }
            out
        }
        }
    }

    @Composable
    fun plainContent(primary: Boolean) {
        val c = current ?: return
        Column {
                readerHeader()
                Spacer(modifier = Modifier.height(16.dp))
                val inlineSegments = searchSegments
                val inlineAttachments = attachments.mapNotNull { attachment ->
                    InlineMediaAnchors.anchorIdFromExtra(attachment.extra)?.let { it to attachment }
                }.toMap()
                val referencedAnchorIds = inlineSegments.mapNotNull { it.anchorId }.toSet()
                Box(
                    modifier = Modifier
                        .fillMaxWidth(foldPaperWidthFraction(c.foldPaperSize))
                        .heightIn(min = foldPaperHeightDp(c.foldPaperSize))
                        .align(Alignment.CenterHorizontally)
                        .then(if (catFollow) Modifier.themeBackdrop(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current, drawBackground = false, catLedgeInsetDp = 22f, catAlpha = .96f) else Modifier),
                ) {
                    // With an uploaded picture there is no boxed page: the text sits on the full-screen picture.
                    if (!hasPhoto && !catFollow) Box(Modifier.matchParentSize().background(backgroundColor))
                    PaperPatternDecoration(backgroundKey, Modifier.matchParentSize(), textRules = true)
                    // 2.2.6 版面适配纸: below the last line the page goes on ruled, on the same grid as the text.
                    var readerRulesBelow by remember { mutableStateOf(0f) }
                    if (readerRuling != null) com.zilo1002.cangxia.ui.paper.PaperRowsBelow(readerRuling, readerRulesBelow, Modifier.matchParentSize())
                    Column(modifier = Modifier.onSizeChanged { readerRulesBelow = it.height.toFloat() }.padding(if (backgroundKey == "plantBorder") 26.dp else 0.dp).padding(horizontal = paperWriting.sidePaddingDp.dp)) {
                        val bodyStyle = readerBodyStyle()
                        // 2.5.1.1 环绕: a picture/GIF may sit behind or beside the following text paragraph;
                        // the paragraph it wraps is consumed here so it is not drawn twice. Search-match
                        // bases keep accumulating per segment exactly as the plain loop did.
                        val paraSegment: @Composable (com.zilo1002.cangxia.data.InlineMediaSegment, List<IntRange>, Int) -> Unit = { seg, segMatches, segBase ->
                            val text = seg.text.orEmpty()
                            if (text.isNotEmpty()) androidx.compose.foundation.text.selection.SelectionContainer {
                                // 2.5.4: SelectionContainer lays its direct children out at the same origin
                                // (it uses SimpleLayout), so the 2.5.3 chunks printed on top of each other
                                // as thick black bars on device. A Column inside the container stacks them
                                // for real while selection still spans the whole segment.
                                Column {
                                // 2.5.3: a long imported note must never become one giant text layout
                                // (an 83k-word Word import flash-crashed on open). Split the segment
                                // into bounded chunks inside the same selection container; each chunk
                                // keeps its own body offset, first line, and chunk-local search matches.
                                for ((chunkStart, chunkEnd) in com.zilo1002.cangxia.data.ReaderTextSplit.chunks(text)) {
                                    val chunkMatches = segMatches.mapNotNull { range ->
                                        val lo = maxOf(range.first, chunkStart)
                                        val hi = minOf(range.last + 1, chunkEnd)
                                        if (lo < hi) (lo - chunkStart) until (hi - chunkStart) else null
                                    }
                                    val chunkCurrent = run {
                                        val gi = searchIndex - segBase
                                        if (gi !in segMatches.indices) -1 else {
                                            val r = segMatches[gi]
                                            if (r.first < chunkStart || r.first >= chunkEnd) -1
                                            else chunkMatches.indexOfFirst { it.first == r.first - chunkStart }
                                        }
                                    }
                                    com.zilo1002.cangxia.ui.editor.features.ParaText(
                                        rawText = text.substring(chunkStart, chunkEnd),
                                        firstLine = com.zilo1002.cangxia.data.LineAlign.lineOf(c.body, seg.start + chunkStart),
                                        segmentStart = seg.start + chunkStart,
                                        align = lineAlign,
                                        para = paraSpec,
                                        style = bodyStyle,
                                        ruling = readerRuling,
                                        onToggleChoice = { at ->
                                            val id = c.id
                                            val snapshot = !tickedSinceOpen
                                            tickedSinceOpen = true
                                            scope.launch {
                                                viewModel.toggleChoice(id, at, snapshot)?.let { saved -> note = saved }
                                            }
                                        },
                                        matches = chunkMatches,
                                        currentMatch = chunkCurrent,
                                        onCurrentMatchTop = if (chunkMatches.isEmpty() || !primary) null else matchTop@{ top ->
                                            val key = searchQuery to searchIndex
                                            if (jumpedMatch == key) return@matchTop
                                            jumpedMatch = key
                                            if (readingMode != ReaderFlipMode.SCROLL) {
                                                val off = (top - primarySliceTopY).toInt()
                                                val count = com.zilo1002.cangxia.data.ReadingPaging.pageCount(readerTotalHeightPx, readerPageHeightPx)
                                                val pg = com.zilo1002.cangxia.data.ReadingPaging.pageOf(off, readerPageHeightPx, count)
                                                readerAnchorOffset = null
                                                if (pg != readerPage) { pendingReaderPage = null; readerPage = pg }
                                            } else {
                                                val target = readerScroll.value + (top - viewportTop) - viewportHeight / 3f
                                                scrollScope.launch { readerScroll.animateScrollTo(target.toInt().coerceIn(0, readerScroll.maxValue)) }
                                            }
                                        },
                                    )
                                }
                                }
                            }
                        }
                        var matchBase = 0
                        var segIndex = 0
                        while (segIndex < inlineSegments.size) {
                            val segment = inlineSegments[segIndex]
                            val matches = segmentMatches.getOrElse(segIndex) { emptyList() }
                            val base = matchBase
                            matchBase += matches.size
                            var consumeNext = false
                            var consumedMatches = 0
                            val divider = segment.divider
                            // Wrap run: preceding text + (float + following text)+
                            // rendered as ONE flow (same line breaking as the
                            // editor), not above/beside/below blocks.
                            fun readerWrapMediaAt(index: Int): ReaderWrapMedia? {
                                val seg = inlineSegments.getOrNull(index) ?: return null
                                val att = seg.anchorId?.let { inlineAttachments[it] } ?: return null
                                inlineSegments.getOrNull(index + 1)
                                    ?.takeIf { it.anchorId == null && it.divider == null } ?: return null
                                val effKind = com.zilo1002.cangxia.data.MediaKinds.effectiveKind(att.kind, att.path)
                                val layout = if (att.kind == "drawing") MediaLayout.DEFAULT else MediaLayout.parse(att.extra)
                                // Every wrap mode, one flow (mirrors the editor).
                                return when {
                                    effKind == "photo" || effKind == "gif" -> ReaderWrapMedia(
                                        index, att,
                                        com.zilo1002.cangxia.data.MediaWrapLayout.flowFraction(layout),
                                        com.zilo1002.cangxia.data.MediaWrapLayout.besideGapDp(layout),
                                        com.zilo1002.cangxia.data.MediaWrapLayout.mediaOnRight(layout),
                                        layout,
                                        com.zilo1002.cangxia.data.MediaWrapLayout.flowKind(layout),
                                    )
                                    effKind == "table" -> {
                                        val data = com.zilo1002.cangxia.data.NoteTableData.decode(
                                            com.zilo1002.cangxia.data.InlineMediaAnchors.semanticExtra(att.extra),
                                        ) ?: return null
                                        ReaderWrapMedia(
                                            index, att, data.widthFraction, 12, false, layout,
                                            if (data.widthFraction >= 0.999f)
                                                com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BLOCK
                                            else com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BESIDE,
                                        )
                                    }
                                    else -> null
                                }
                            }
                            val runMedias = ArrayList<ReaderWrapMedia>()
                            var runCursor = if (segment.anchorId == null && segment.divider == null) segIndex + 1 else segIndex
                            while (true) {
                                val media = readerWrapMediaAt(runCursor) ?: break
                                runMedias += media
                                runCursor += 2
                            }
                            if (runMedias.isNotEmpty()) {
                                val startsWithText = segment.anchorId == null && segment.divider == null
                                val textIndices = ArrayList<Int>()
                                if (startsWithText) textIndices += segIndex
                                for (media in runMedias) textIndices += media.segmentIndex + 1
                                val runStart = segment.start
                                val mergedText = textIndices.joinToString("") { inlineSegments[it].text.orEmpty() }
                                val tokens = runMedias.map { inlineSegments[it.segmentIndex].token.orEmpty() }
                                val insertions = ArrayList<Int>()
                                var acc = if (startsWithText) segment.text.orEmpty().length else 0
                                for (media in runMedias) {
                                    insertions += acc
                                    acc += inlineSegments[media.segmentIndex + 1].text.orEmpty().length
                                }
                                // Search matches shifted into merged coordinates.
                                val mergedMatches = ArrayList<IntRange>()
                                var matchShift = 0
                                for (ti in textIndices) {
                                    for (r in segmentMatches.getOrElse(ti) { emptyList() }) {
                                        mergedMatches += (r.first + matchShift) until (r.last + 1 + matchShift)
                                    }
                                    matchShift += inlineSegments[ti].text.orEmpty().length
                                }
                                val mergedBase = if (startsWithText) base else matchBase
                                val mergedCurrent = (searchIndex - mergedBase).takeIf { it in mergedMatches.indices } ?: -1
                                val mergedPara = remember(paraSpec, runStart, tokens, insertions) {
                                    fun shift(a0: Int, b0: Int): Pair<Int, Int> {
                                        val a = com.zilo1002.cangxia.data.WrapFlowMerge.localOffset(runStart, tokens, insertions, a0)
                                        val b = com.zilo1002.cangxia.data.WrapFlowMerge.localOffset(runStart, tokens, insertions, b0)
                                        return a to maxOf(a, b)
                                    }
                                    paraSpec.copy(
                                        highlights = paraSpec.highlights.map { h -> val (a, b) = shift(h.start, h.end); h.copy(start = a, end = b) },
                                        marks = paraSpec.marks.map { m -> val (a, b) = shift(m.start, m.end); m.copy(start = a, end = b) },
                                    )
                                }
                                val runKey = runMedias.joinToString("-") { inlineSegments[it.segmentIndex].anchorId ?: it.segmentIndex.toString() }
                                // Seed from the shared geometry cache: first
                                // reader frame after saving already reserves
                                // the picture band instead of flashing text
                                // under the picture, then jumping.
                                val rowW = wrapRowWidths[runKey]
                                    ?: com.zilo1002.cangxia.ui.editor.features.WrapMediaGeometryCache.rowWidth(runKey) ?: 0
                                androidx.compose.runtime.key("wrap-run-" + runKey) {
                                    Box(Modifier.fillMaxWidth()
                                        .onSizeChanged {
                                            com.zilo1002.cangxia.ui.editor.features.WrapMediaGeometryCache.recordRowWidth(runKey, it.width)
                                            if (kotlin.math.abs((wrapRowWidths[runKey] ?: 0) - it.width) > 2) wrapRowWidths[runKey] = it.width
                                        }) {
                                        com.zilo1002.cangxia.ui.editor.features.WrapFlowText(
                                            text = mergedText,
                                            textStyle = bodyStyle,
                                            firstLine = com.zilo1002.cangxia.data.LineAlign.lineOf(c.body, runStart),
                                            align = lineAlign,
                                            para = mergedPara,
                                            exclusions = runMedias.mapIndexed { i, media ->
                                                com.zilo1002.cangxia.ui.editor.features.WrapExclusion(
                                                    insertionOffset = insertions[i],
                                                    widthPx = if (media.kind != com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BESIDE) 0
                                                        else if (rowW > 0) (rowW * media.fraction).toInt() +
                                                            with(readerDensity) { media.gapDp.dp.toPx() }.toInt() else 0,
                                                    heightPx = wrapMediaHeights[inlineSegments[media.segmentIndex].anchorId ?: "seg${media.segmentIndex}"]
                                                        ?: com.zilo1002.cangxia.ui.editor.features.wrapEstimatedMediaHeightPx(
                                                            com.zilo1002.cangxia.ui.editor.features.WrapMediaGeometryCache.aspect(inlineSegments[media.segmentIndex].anchorId ?: "seg${media.segmentIndex}")
                                                                ?: com.zilo1002.cangxia.ui.editor.features.WrapMediaGeometryCache.aspect(media.attachment.path),
                                                            (rowW * media.fraction).toInt(),
                                                        ),
                                                    mediaOnRight = media.onRight,
                                                    kind = media.kind,
                                                )
                                            },
                                            matches = mergedMatches,
                                            currentMatch = mergedCurrent,
                                            onCurrentMatchTop = if (mergedMatches.isEmpty() || !primary) null else matchTop@{ top ->
                                                val key = searchQuery to searchIndex
                                                if (jumpedMatch == key) return@matchTop
                                                jumpedMatch = key
                                                if (readingMode != ReaderFlipMode.SCROLL) {
                                                    val off = (top - primarySliceTopY).toInt()
                                                    val count = com.zilo1002.cangxia.data.ReadingPaging.pageCount(readerTotalHeightPx, readerPageHeightPx)
                                                    val pg = com.zilo1002.cangxia.data.ReadingPaging.pageOf(off, readerPageHeightPx, count)
                                                    readerAnchorOffset = null
                                                    if (pg != readerPage) { pendingReaderPage = null; readerPage = pg }
                                                } else {
                                                    val target = readerScroll.value + (top - viewportTop) - viewportHeight / 3f
                                                    scrollScope.launch { readerScroll.animateScrollTo(target.toInt().coerceIn(0, readerScroll.maxValue)) }
                                                }
                                            },
                                            onToggleChoice = { localAt ->
                                                val id = c.id
                                                val at = com.zilo1002.cangxia.data.WrapFlowMerge.bodyOffset(runStart, tokens, insertions, localAt)
                                                val snapshot = !tickedSinceOpen
                                                tickedSinceOpen = true
                                                scope.launch {
                                                    viewModel.toggleChoice(id, at, snapshot)?.let { saved -> note = saved }
                                                }
                                            },
                                            // Reader plain text (ParaText) spans the full paper
                                            // width, no inset: the wrap flow must too, or
                                            // inserting a picture narrows the text column and
                                            // the paper (A3/A4/A5/原版输出 alike) looks resized.
                                            horizontalPadDp = 0.dp,
                                            verticalPadDp = 0.dp,
                                            mediaSlot = { index, topPx ->
                                                val media = runMedias[index]
                                                val att = media.attachment
                                                val mediaKey = inlineSegments[media.segmentIndex].anchorId ?: "seg${media.segmentIndex}"
                                                Box(
                                                    Modifier.fillMaxWidth(media.fraction)
                                                        .align(when {
                                                            media.kind == com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BESIDE ->
                                                                if (media.onRight) Alignment.TopEnd else Alignment.TopStart
                                                            media.layout.align == com.zilo1002.cangxia.data.MediaAlign.RIGHT -> Alignment.TopEnd
                                                            media.layout.align == com.zilo1002.cangxia.data.MediaAlign.LEFT -> Alignment.TopStart
                                                            else -> Alignment.TopCenter
                                                        })
                                                        .offset(y = with(readerDensity) { topPx.toDp() })
                                                        .onSizeChanged {
                                                            com.zilo1002.cangxia.ui.editor.features.WrapMediaGeometryCache.recordMedia(mediaKey, it.width, it.height)
                                                            if (kotlin.math.abs((wrapMediaHeights[mediaKey] ?: 0) - it.height) > 2) wrapMediaHeights[mediaKey] = it.height
                                                        },
                                                ) {
                                                    if (com.zilo1002.cangxia.data.MediaKinds.effectiveKind(att.kind, att.path) == "table") {
                                                        com.zilo1002.cangxia.data.NoteTableData.decode(
                                                            com.zilo1002.cangxia.data.InlineMediaAnchors.semanticExtra(att.extra),
                                                        )?.let { table ->
                                                            com.zilo1002.cangxia.ui.editor.features.TableBlockView(data = table, editable = false, textColor = effectiveTextColor, onChange = {}, onDelete = {}, onLayerChange = {})
                                                        }
                                                    } else {
                                                        ReaderMedia(
                                                            kind = att.kind, fileName = att.path,
                                                            layout = media.layout.copy(align = com.zilo1002.cangxia.data.MediaAlign.FILL, widthPercent = 100),
                                                            captionColor = effectiveTextColor.copy(alpha = .72f),
                                                            rotation = if (att.kind == "drawing") 0f else com.zilo1002.cangxia.data.MediaTools.rotationFromExtra(att.extra),
                                                        )
                                                    }
                                                }
                                            },
                                        )
                                    }
                                }
                                matchBase += mergedMatches.size - if (startsWithText) matches.size else 0
                                segIndex = runCursor
                                continue
                            }
                            if (divider != null) {
                                com.zilo1002.cangxia.ui.editor.features.DividerLine(divider, Modifier.paperRowsBlock(readerRuling))
                            } else if (segment.anchorId == null) {
                                paraSegment(segment, matches, base)
                            } else {
                                val attachment = inlineAttachments[segment.anchorId]
                                if (attachment == null) {
                                    Text(segment.token.orEmpty(), color = effectiveTextColor, fontSize = fontSizeSp.sp)
                                } else {
                                    val effKind = com.zilo1002.cangxia.data.MediaKinds.effectiveKind(attachment.kind, attachment.path)
                                    val mediaLayout = if (attachment.kind == "drawing") MediaLayout.DEFAULT else MediaLayout.parse(attachment.extra)
                                    val wrap = if (effKind == "photo" || effKind == "gif") mediaLayout.wrap else com.zilo1002.cangxia.data.MediaWrap.INLINE
                                    // 2.5.1.2: one shared pairing judgement with the editor (MediaWrapLayout) —
                                    // BESIDE covers shrunk INLINE as well as SQUARE / TIGHT, on the media's own side.
                                    val pairing = if (effKind == "photo" || effKind == "gif") com.zilo1002.cangxia.data.MediaWrapLayout.pairing(mediaLayout) else com.zilo1002.cangxia.data.MediaWrapLayout.Pairing.STACKED
                                    val nextSegment = inlineSegments.getOrNull(segIndex + 1)?.takeIf { it.anchorId == null && it.divider == null }
                                    val nextMatches = if (nextSegment != null) segmentMatches.getOrElse(segIndex + 1) { emptyList() } else emptyList()
                                    val nextBase = matchBase
                                    when {
                                        wrap == com.zilo1002.cangxia.data.MediaWrap.BEHIND && nextSegment != null -> {
                                            // 置底式: the picture is the background of the text block, full
                                            // opacity (no dimming), filling the block; text drawn over it.
                                            Box(Modifier.fillMaxWidth()) {
                                                Box(Modifier.matchParentSize()) { ReaderMedia(kind = attachment.kind, fileName = attachment.path, layout = mediaLayout.copy(align = com.zilo1002.cangxia.data.MediaAlign.FILL, widthPercent = 100), captionColor = effectiveTextColor.copy(alpha = .72f), rotation = if (attachment.kind == "drawing") 0f else com.zilo1002.cangxia.data.MediaTools.rotationFromExtra(attachment.extra)) }
                                                paraSegment(nextSegment, nextMatches, nextBase)
                                            }
                                            consumeNext = true; consumedMatches = nextMatches.size
                                        }
                                        pairing == com.zilo1002.cangxia.data.MediaWrapLayout.Pairing.BESIDE && nextSegment != null -> {
                                            val frac = com.zilo1002.cangxia.data.MediaWrapLayout.besideFraction(mediaLayout) ?: .5f
                                            val besideLayout = mediaLayout.copy(align = com.zilo1002.cangxia.data.MediaAlign.FILL, widthPercent = 100)
                                            val besideMedia: @Composable () -> Unit = {
                                                ReaderMedia(kind = attachment.kind, fileName = attachment.path, layout = besideLayout, captionColor = effectiveTextColor.copy(alpha = .72f), rotation = if (attachment.kind == "drawing") 0f else com.zilo1002.cangxia.data.MediaTools.rotationFromExtra(attachment.extra))
                                            }
                                            // 四周式/紧密式： first chunk beside the picture, remainder
                                            // full-width below it. Sub-segments keep body offsets, and
                                            // search matches split/shift with the chunks.
                                            val segText = nextSegment.text.orEmpty()
                                            val wrapKey = segment.anchorId ?: "seg$segIndex"
                                            val measuredH = wrapMediaHeights[wrapKey] ?: 0
                                            val rowW = wrapRowWidths[wrapKey] ?: 0
                                            val besideCap = if (measuredH > 0 && rowW > 0) {
                                                val colW = (rowW * (1f - frac)).toInt() -
                                                    with(readerDensity) { (com.zilo1002.cangxia.data.MediaWrapLayout.besideGapDp(mediaLayout) + 32).dp.toPx() }.toInt()
                                                com.zilo1002.cangxia.data.MediaWrapLayout.besideCapFor(
                                                    measuredH,
                                                    with(readerDensity) { (fontSizeSp * paperLineEm).sp.toPx() },
                                                    colW,
                                                    with(readerDensity) { fontSizeSp.sp.toPx() },
                                                )
                                            } else 36
                                            val splitAt = com.zilo1002.cangxia.data.MediaWrapLayout.wrapSplitOffset(segText, besideCap)
                                            val besideSeg = nextSegment.copy(
                                                text = segText.take(splitAt),
                                                endExclusive = nextSegment.start + splitAt,
                                            )
                                            val belowSeg = nextSegment.copy(
                                                text = segText.drop(splitAt),
                                                start = nextSegment.start + splitAt,
                                            )
                                            val besideMatches = nextMatches.mapNotNull { r ->
                                                val lo = r.first; val hi = minOf(r.last + 1, splitAt)
                                                if (lo < splitAt && lo < hi) lo until hi else null
                                            }
                                            val belowMatches = nextMatches.mapNotNull { r ->
                                                if (r.first >= splitAt) (r.first - splitAt) until (r.last + 1 - splitAt) else null
                                            }
                                            // Key by anchor + wrap mode + size so a mode switch rebuilds
                                            // cleanly instead of reusing the old layout (overlap/blank).
                                            androidx.compose.runtime.key("wrap-" + segment.anchorId + "-" + mediaLayout.wrap.key + "-" + if (com.zilo1002.cangxia.data.MediaWrapLayout.mediaOnRight(mediaLayout)) "r" else "l") {
                                            Column(Modifier.fillMaxWidth()) {
                                                Row(Modifier.fillMaxWidth().onSizeChanged { if (kotlin.math.abs((wrapRowWidths[wrapKey] ?: 0) - it.width) > 2) wrapRowWidths[wrapKey] = it.width }) {
                                                    if (com.zilo1002.cangxia.data.MediaWrapLayout.mediaOnRight(mediaLayout)) {
                                                        Box(Modifier.weight((1f - frac).coerceAtLeast(.1f))) {
                                                            paraSegment(besideSeg, besideMatches, nextBase)
                                                        }
                                                        Spacer(modifier = Modifier.width(com.zilo1002.cangxia.data.MediaWrapLayout.besideGapDp(mediaLayout).dp))
                                                        Box(Modifier.weight(frac).onSizeChanged { if (kotlin.math.abs((wrapMediaHeights[wrapKey] ?: 0) - it.height) > 2) wrapMediaHeights[wrapKey] = it.height }) { besideMedia() }
                                                    } else {
                                                        Box(Modifier.weight(frac).onSizeChanged { if (kotlin.math.abs((wrapMediaHeights[wrapKey] ?: 0) - it.height) > 2) wrapMediaHeights[wrapKey] = it.height }) { besideMedia() }
                                                        Spacer(modifier = Modifier.width(com.zilo1002.cangxia.data.MediaWrapLayout.besideGapDp(mediaLayout).dp))
                                                        Box(Modifier.weight((1f - frac).coerceAtLeast(.1f))) {
                                                            paraSegment(besideSeg, besideMatches, nextBase)
                                                        }
                                                    }
                                                }
                                                if (belowSeg.text.orEmpty().isNotEmpty()) {
                                                    paraSegment(belowSeg, belowMatches, nextBase + besideMatches.size)
                                                }
                                            }
                                            }
                                            consumeNext = true; consumedMatches = nextMatches.size
                                        }
                                        // 表格旁边写字: reader mirrors the editor — first chunk of
                                        // the following text beside the grid (58%), rest below.
                                        // Blank following text keeps the full-width table.
                                        effKind == "table" && nextSegment != null && nextSegment.text.orEmpty().any { it != '\n' } -> {
                                            val segText = nextSegment.text.orEmpty()
                                            val tableKey = segment.anchorId ?: "seg$segIndex"
                                            val tableWfEarly = com.zilo1002.cangxia.data.NoteTableData.decode(com.zilo1002.cangxia.data.InlineMediaAnchors.semanticExtra(attachment.extra))
                                                ?.widthFraction ?: com.zilo1002.cangxia.data.NoteTableData.DEFAULT_WIDTH_FRACTION
                                            val measuredTableH = wrapMediaHeights[tableKey] ?: 0
                                            val tableRowW = wrapRowWidths[tableKey] ?: 0
                                            val tableCap = if (measuredTableH > 0 && tableRowW > 0) {
                                                val colW = (tableRowW * (1f - tableWfEarly)).toInt() -
                                                    with(readerDensity) { 44.dp.toPx() }.toInt()
                                                com.zilo1002.cangxia.data.MediaWrapLayout.besideCapFor(
                                                    measuredTableH,
                                                    with(readerDensity) { (fontSizeSp * paperLineEm).sp.toPx() },
                                                    colW,
                                                    with(readerDensity) { fontSizeSp.sp.toPx() },
                                                )
                                            } else 28
                                            val splitAt = com.zilo1002.cangxia.data.MediaWrapLayout.wrapSplitOffset(segText, tableCap)
                                            val besideSeg = nextSegment.copy(
                                                text = segText.take(splitAt),
                                                endExclusive = nextSegment.start + splitAt,
                                            )
                                            val belowSeg = nextSegment.copy(
                                                text = segText.drop(splitAt),
                                                start = nextSegment.start + splitAt,
                                            )
                                            val besideMatches = nextMatches.mapNotNull { r ->
                                                val lo = r.first; val hi = minOf(r.last + 1, splitAt)
                                                if (lo < splitAt && lo < hi) lo until hi else null
                                            }
                                            val belowMatches = nextMatches.mapNotNull { r ->
                                                if (r.first >= splitAt) (r.first - splitAt) until (r.last + 1 - splitAt) else null
                                            }
                                            val tableData = com.zilo1002.cangxia.data.NoteTableData.decode(com.zilo1002.cangxia.data.InlineMediaAnchors.semanticExtra(attachment.extra))
                                            val tableWf = tableData?.widthFraction
                                                ?: com.zilo1002.cangxia.data.NoteTableData.DEFAULT_WIDTH_FRACTION
                                            androidx.compose.runtime.key("table-wrap-" + segment.anchorId) {
                                            Column(Modifier.fillMaxWidth()) {
                                                if (tableWf >= 0.999f) {
                                                    tableData?.let { table ->
                                                        com.zilo1002.cangxia.ui.editor.features.TableBlockView(data = table, editable = false, textColor = effectiveTextColor, onChange = {}, onDelete = {}, onLayerChange = {})
                                                    }
                                                    paraSegment(nextSegment, nextMatches, nextBase)
                                                } else {
                                                    Row(Modifier.fillMaxWidth().onSizeChanged { if (kotlin.math.abs((wrapRowWidths[tableKey] ?: 0) - it.width) > 2) wrapRowWidths[tableKey] = it.width }) {
                                                        Box(Modifier.weight(tableWf).onSizeChanged { if (kotlin.math.abs((wrapMediaHeights[tableKey] ?: 0) - it.height) > 2) wrapMediaHeights[tableKey] = it.height }) {
                                                            tableData?.let { table ->
                                                                com.zilo1002.cangxia.ui.editor.features.TableBlockView(data = table, editable = false, textColor = effectiveTextColor, onChange = {}, onDelete = {}, onLayerChange = {})
                                                            }
                                                        }
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Box(Modifier.weight(1f - tableWf)) {
                                                            paraSegment(besideSeg, besideMatches, nextBase)
                                                        }
                                                    }
                                                    if (belowSeg.text.orEmpty().isNotEmpty()) {
                                                        paraSegment(belowSeg, belowMatches, nextBase + besideMatches.size)
                                                    }
                                                }
                                            }
                                            }
                                            consumeNext = true; consumedMatches = nextMatches.size
                                        }
                                        else -> Column(Modifier.fillMaxWidth().paperRowsBlock(readerRuling)) {
                                            when (effKind) {
                                                "voice" -> VoicePlayer(
                                                    fileName = attachment.path,
                                                    durationSec = voiceDurationFromExtra(attachment.extra),
                                                    onDelete = null,
                                                )
                                                "drawing", "photo", "video", "gif" -> ReaderMedia(kind = attachment.kind, fileName = attachment.path, layout = mediaLayout, captionColor = effectiveTextColor.copy(alpha = .72f), rotation = if (attachment.kind == "drawing") 0f else com.zilo1002.cangxia.data.MediaTools.rotationFromExtra(attachment.extra))
                                                "table" -> com.zilo1002.cangxia.data.NoteTableData.decode(com.zilo1002.cangxia.data.InlineMediaAnchors.semanticExtra(attachment.extra))?.let { table ->
                                                    Box(Modifier.fillMaxWidth(table.widthFraction)) {
                                                        com.zilo1002.cangxia.ui.editor.features.TableBlockView(data = table, editable = false, textColor = effectiveTextColor, onChange = {}, onDelete = {}, onLayerChange = {})
                                                    }
                                                }
                                                "sticker" -> Text(attachment.extra.substringBefore("|"), fontSize = 48.sp)
                                                else -> Text(segment.token.orEmpty(), color = effectiveTextColor, fontSize = fontSizeSp.sp)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                    }
                                }
                            }
                            if (consumeNext) matchBase += consumedMatches
                            segIndex += if (consumeNext) 2 else 1
                        }
                    }
                    if (backgroundKey == "plantBorder") PlantBorderDecoration(Modifier.matchParentSize())
                    // 1.6.6: real paper creases (not a dashed line), only when the letter was pulled from
                    // 信封抽取 / 信封叠放 — the fold belongs to the letter-in-an-envelope experience.
                    val panels = foldPanels(c.fold)
                    if (showFold && panels > 1) {
                        Box(Modifier.matchParentSize().paperCreases(panels, if (hasPhoto) Color(0xFF808080) else backgroundColor))
                    }
                    // 1.8.9 贴纸层: stickers placed over the letter, where they were put in the editor.
                    val placedStickers = remember(c.stickers) { com.zilo1002.cangxia.data.StickerLayer.parse(c.stickers) }
                    com.zilo1002.cangxia.ui.editor.features.StickerLayerView(placedStickers, Modifier.matchParentSize())
                }
                val unanchoredAttachments = attachments.filter { attachment ->
                    InlineMediaAnchors.anchorIdFromExtra(attachment.extra)?.let { it !in referencedAnchorIds } ?: true
                }
                if (unanchoredAttachments.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    for (attachment in unanchoredAttachments) {
                        when (attachment.kind) {
                            // Preview is read-only: voice playback is enabled,
                            // but its editor-only delete action is hidden.
                            "voice" -> VoicePlayer(
                                fileName = attachment.path,
                                durationSec = voiceDurationFromExtra(attachment.extra),
                                onDelete = null,
                            )
                            "drawing", "photo", "video", "gif" -> ReaderMedia(
                                kind = attachment.kind, fileName = attachment.path,
                                layout = if (attachment.kind == "drawing") MediaLayout.DEFAULT else MediaLayout.parse(attachment.extra),
                                captionColor = effectiveTextColor.copy(alpha = .72f),
                                rotation = if (attachment.kind == "drawing") 0f else com.zilo1002.cangxia.data.MediaTools.rotationFromExtra(attachment.extra),
                            )
                            "table" -> com.zilo1002.cangxia.data.NoteTableData.decode(com.zilo1002.cangxia.data.InlineMediaAnchors.semanticExtra(attachment.extra))?.let { table ->
                                Box(Modifier.fillMaxWidth(table.widthFraction)) {
                                    com.zilo1002.cangxia.ui.editor.features.TableBlockView(data = table, editable = false, textColor = effectiveTextColor, onChange = {}, onDelete = {}, onLayerChange = {})
                                }
                            }
                            "sticker" -> Text(
                                text = attachment.extra.substringBefore("|"),
                                fontSize = 48.sp,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
        }
    }

    // 2.5.5: windowed reader for very long plain notes. A LazyColumn composes only the chunks near
    // the viewport, so opening an ~83k imported note never measures or draws one giant layout
    // (2.5.2.9 / 2.5.4 both flash-crashed on device exactly there; local Robolectric cannot see it).
    // Paged modes turn by scrolling one page height at a time over the same list, with page numbers
    // from a TextMeasurer height estimate per chunk; the slice/flip animations degrade to that
    // scroll for long notes only, and inline media is stacked instead of beside/behind-wrapped.
    @Composable
    fun longReaderContent(paged: Boolean, modifier: Modifier = Modifier) {
        val c = current ?: return
        val items = longReaderItems
        val bodyStyle = readerBodyStyle()
        val measurer = androidx.compose.ui.text.rememberTextMeasurer()
        val inlineAttachments = remember(attachments) {
            attachments.mapNotNull { attachment ->
                InlineMediaAnchors.anchorIdFromExtra(attachment.extra)?.let { it to attachment }
            }.toMap()
        }
        val referencedAnchorIds = remember(searchSegments) { searchSegments.mapNotNull { it.anchorId }.toSet() }
        val unanchoredAttachments = attachments.filter { attachment ->
            InlineMediaAnchors.anchorIdFromExtra(attachment.extra)?.let { it !in referencedAnchorIds } ?: true
        }
        val itemTops = remember(noteId) { mutableMapOf<Int, Float>() }
        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val pageWidthPx = with(readerDensity) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
            val pageHeightPx = with(readerDensity) { maxHeight.toPx() }.toInt().coerceAtLeast(1)
            val paperWidthPx = (pageWidthPx * foldPaperWidthFraction(c.foldPaperSize)).toInt().coerceAtLeast(1)
            val sidePadDp = (if (backgroundKey == "plantBorder") 26.dp else 0.dp) + paperWriting.sidePaddingDp.dp
            val textWidthPx = (paperWidthPx - with(readerDensity) { sidePadDp.toPx() }.toInt() * 2).coerceAtLeast(1)
            val soft = com.zilo1002.cangxia.ui.editor.features.isSoftPaper(effectiveTextColor)
            // Estimated item heights (lazy index 0 is the header item): chunk text is measured once
            // per width/style with the same transformed text ParaText draws; media/divider heights
            // are rough by necessity (their real heights depend on the media itself).
            val estHeights = remember(items, textWidthPx, bodyStyle, soft, c.body, searchSegments) {
                val hs = IntArray(items.size + 1)
                hs[0] = with(readerDensity) { 170.dp.toPx().toInt() }
                items.forEachIndexed { i, item ->
                    hs[i + 1] = when (item) {
                        is com.zilo1002.cangxia.data.LongReaderItems.TextChunk -> {
                            val seg = searchSegments[item.segmentIndex]
                            val segText = seg.text.orEmpty()
                            val txt = segText.substring(
                                item.chunkStart.coerceIn(0, segText.length),
                                item.chunkEnd.coerceIn(0, segText.length),
                            )
                            val formatted = com.zilo1002.cangxia.ui.editor.features.formattedTransformed(
                                txt,
                                com.zilo1002.cangxia.data.LineAlign.lineOf(c.body, seg.start + item.chunkStart),
                                seg.start + item.chunkStart, lineAlign, paraSpec, soft,
                            )
                            measurer.measure(
                                formatted.text, style = bodyStyle,
                                constraints = androidx.compose.ui.unit.Constraints(maxWidth = textWidthPx),
                            ).size.height
                        }
                        is com.zilo1002.cangxia.data.LongReaderItems.DividerItem ->
                            with(readerDensity) { 24.dp.toPx().toInt() }
                        is com.zilo1002.cangxia.data.LongReaderItems.MediaItem ->
                            with(readerDensity) { (320.dp + 8.dp).toPx().toInt() }
                    }.coerceAtLeast(1)
                }
                hs
            }
            val estStarts = remember(estHeights) {
                IntArray(estHeights.size).also { starts ->
                    var acc = 0
                    for (idx in estHeights.indices) { starts[idx] = acc; acc += estHeights[idx] }
                }
            }
            val estTotalPx = remember(estHeights) { estHeights.sum() }
            // Publish the estimated total so page counting, clamping, volume keys and the saved
            // place (all keyed on readerTotalHeightPx) keep working for long notes.
            LaunchedEffect(estTotalPx) { if (estTotalPx > 0) readerTotalHeightPx = estTotalPx }
            fun scrollToPixelOffset(offsetPx: Int) {
                val li = com.zilo1002.cangxia.data.LongReaderItems.indexForPixelOffset(estStarts, estHeights, offsetPx)
                if (li >= 0) {
                    val within = (offsetPx - estStarts[li]).coerceAtLeast(0)
                    scope.launch { longLazyState.scrollToItem(li, within) }
                }
            }
            // Opening place / mode-switch carry-over in scroll mode (the plain ScrollState seed
            // does not apply to the lazy list).
            LaunchedEffect(paged, readingMode, estHeights) {
                if (!paged && readingMode == ReaderFlipMode.SCROLL && !longRestored) {
                    val anchor = readerAnchorOffset
                        ?: if (scrollSession == 0 && rememberPosition) readerPrefs.getInt(readerPosKey(), 0)
                        else scrollSessionInitial
                    if (anchor > 0) scrollToPixelOffset(anchor)
                    longRestored = true
                    if (readerAnchorOffset != null) readerAnchorOffset = null
                }
            }
            // Paged turns (volume keys, drag, settings landing) all land by setting readerPage.
            LaunchedEffect(readerPage, paged, estHeights, pageHeightPx) {
                if (paged) scrollToPixelOffset(readerPage * pageHeightPx)
            }
            // Search: jump straight to the chunk holding the current match; ParaText then refines
            // the offset to the match's own line once that chunk composes.
            LaunchedEffect(searchIndex, activeQuery, items) {
                if (activeQuery.isNotEmpty()) {
                    val itemIdx = com.zilo1002.cangxia.data.LongReaderItems.indexForGlobalMatch(
                        searchSegments, segmentMatches, items, searchIndex,
                    )
                    if (itemIdx >= 0) scope.launch { longLazyState.scrollToItem(itemIdx + 1, 0) }
                }
            }
            LaunchedEffect(longLazyState.isScrollInProgress, paged, rememberPosition, estStarts) {
                if (!paged && !longLazyState.isScrollInProgress && rememberPosition && longRestored) {
                    val idx = longLazyState.firstVisibleItemIndex
                    val px = estStarts.getOrElse(idx) { 0 } + longLazyState.firstVisibleItemScrollOffset
                    readerPrefs.edit().putInt(readerPosKey(), px).apply()
                }
            }
            LaunchedEffect(longLazyState, estStarts, pageHeightPx, estTotalPx) {
                if (paged) {
                    androidx.compose.runtime.snapshotFlow {
                        longLazyState.firstVisibleItemIndex to longLazyState.firstVisibleItemScrollOffset
                    }.collect { (idx, off) ->
                        val px = estStarts.getOrElse(idx) { 0 } + off
                        longDisplayPage = com.zilo1002.cangxia.data.ReadingPaging.pageOf(
                            px, pageHeightPx, com.zilo1002.cangxia.data.ReadingPaging.pageCount(estTotalPx, pageHeightPx),
                        )
                    }
                }
            }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Box(
                    Modifier
                        .fillMaxHeight().width(with(readerDensity) { paperWidthPx.toDp() })
                        .then(if (catFollow) Modifier.themeBackdrop(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current, drawBackground = false, catLedgeInsetDp = 22f, catAlpha = .96f) else Modifier),
                ) {
                    if (!hasPhoto && !catFollow) Box(Modifier.matchParentSize().background(backgroundColor))
                    PaperPatternDecoration(backgroundKey, Modifier.matchParentSize(), textRules = true)
                    LazyColumn(
                        state = longLazyState,
                        modifier = Modifier.fillMaxSize().padding(horizontal = sidePadDp),
                    ) {
                        item(key = "header") {
                            Column {
                                readerHeader()
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                        itemsIndexed(items, key = { _, item -> item.key }) { lazyPos, item ->
                            val lazyIndex = lazyPos + 1
                            when (item) {
                                is com.zilo1002.cangxia.data.LongReaderItems.TextChunk -> {
                                    val seg = searchSegments[item.segmentIndex]
                                    val segText = seg.text.orEmpty()
                                    val chunkText = segText.substring(
                                        item.chunkStart.coerceIn(0, segText.length),
                                        item.chunkEnd.coerceIn(0, segText.length),
                                    )
                                    val segMatches = segmentMatches.getOrElse(item.segmentIndex) { emptyList() }
                                    val chunkMatches = segMatches.mapNotNull { range ->
                                        val lo = maxOf(range.first, item.chunkStart)
                                        val hi = minOf(range.last + 1, item.chunkEnd)
                                        if (lo < hi) (lo - item.chunkStart) until (hi - item.chunkStart) else null
                                    }
                                    val gi = searchIndex - item.matchBase
                                    val chunkCurrent = if (gi in segMatches.indices) {
                                        val r = segMatches[gi]
                                        if (r.first >= item.chunkStart && r.first < item.chunkEnd) {
                                            chunkMatches.indexOfFirst { it.first == r.first - item.chunkStart }
                                        } else -1
                                    } else -1
                                    androidx.compose.foundation.text.selection.SelectionContainer {
                                        com.zilo1002.cangxia.ui.editor.features.ParaText(
                                            rawText = chunkText,
                                            firstLine = com.zilo1002.cangxia.data.LineAlign.lineOf(c.body, seg.start + item.chunkStart),
                                            segmentStart = seg.start + item.chunkStart,
                                            align = lineAlign,
                                            para = paraSpec,
                                            style = bodyStyle,
                                            ruling = readerRuling,
                                            onToggleChoice = { at ->
                                                val id = c.id
                                                val snapshot = !tickedSinceOpen
                                                tickedSinceOpen = true
                                                scope.launch {
                                                    viewModel.toggleChoice(id, at, snapshot)?.let { saved -> note = saved }
                                                }
                                            },
                                            matches = chunkMatches,
                                            currentMatch = chunkCurrent,
                                            onCurrentMatchTop = if (chunkMatches.isEmpty()) null else matchTop@{ top ->
                                                val key = searchQuery to searchIndex
                                                if (jumpedMatch == key) return@matchTop
                                                jumpedMatch = key
                                                val within = (top - (itemTops[lazyIndex] ?: top)).toInt().coerceAtLeast(0)
                                                scope.launch { longLazyState.scrollToItem(lazyIndex, within) }
                                            },
                                            modifier = Modifier.onGloballyPositioned { coords ->
                                                itemTops[lazyIndex] = coords.positionInRoot().y
                                            },
                                        )
                                    }
                                }
                                is com.zilo1002.cangxia.data.LongReaderItems.DividerItem -> {
                                    val divider = searchSegments[item.segmentIndex].divider
                                    if (divider != null) {
                                        com.zilo1002.cangxia.ui.editor.features.DividerLine(divider, Modifier.paperRowsBlock(readerRuling))
                                    }
                                }
                                is com.zilo1002.cangxia.data.LongReaderItems.MediaItem -> {
                                    val seg = searchSegments[item.segmentIndex]
                                    val attachment = inlineAttachments[seg.anchorId]
                                    if (attachment == null) {
                                        Text(seg.token.orEmpty(), color = effectiveTextColor, fontSize = fontSizeSp.sp)
                                    } else {
                                        Column(Modifier.fillMaxWidth().paperRowsBlock(readerRuling)) {
                                            val effKind = com.zilo1002.cangxia.data.MediaKinds.effectiveKind(attachment.kind, attachment.path)
                                            val mediaLayout = if (attachment.kind == "drawing") MediaLayout.DEFAULT else MediaLayout.parse(attachment.extra)
                                            when (effKind) {
                                                "voice" -> VoicePlayer(
                                                    fileName = attachment.path,
                                                    durationSec = voiceDurationFromExtra(attachment.extra),
                                                    onDelete = null,
                                                )
                                                "drawing", "photo", "video", "gif" -> ReaderMedia(kind = attachment.kind, fileName = attachment.path, layout = mediaLayout, captionColor = effectiveTextColor.copy(alpha = .72f), rotation = if (attachment.kind == "drawing") 0f else com.zilo1002.cangxia.data.MediaTools.rotationFromExtra(attachment.extra))
                                                "table" -> com.zilo1002.cangxia.data.NoteTableData.decode(com.zilo1002.cangxia.data.InlineMediaAnchors.semanticExtra(attachment.extra))?.let { table ->
                                                    Box(Modifier.fillMaxWidth(table.widthFraction)) {
                                                        com.zilo1002.cangxia.ui.editor.features.TableBlockView(data = table, editable = false, textColor = effectiveTextColor, onChange = {}, onDelete = {}, onLayerChange = {})
                                                    }
                                                }
                                                "sticker" -> Text(attachment.extra.substringBefore("|"), fontSize = 48.sp)
                                                else -> Text(seg.token.orEmpty(), color = effectiveTextColor, fontSize = fontSizeSp.sp)
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                    }
                                }
                            }
                        }
                        items(unanchoredAttachments, key = { attachment -> "u-${attachment.id}" }) { attachment ->
                            Column {
                                when (attachment.kind) {
                                    "voice" -> VoicePlayer(
                                        fileName = attachment.path,
                                        durationSec = voiceDurationFromExtra(attachment.extra),
                                        onDelete = null,
                                    )
                                    "drawing", "photo", "video", "gif" -> ReaderMedia(
                                        kind = attachment.kind, fileName = attachment.path,
                                        layout = if (attachment.kind == "drawing") MediaLayout.DEFAULT else MediaLayout.parse(attachment.extra),
                                        captionColor = effectiveTextColor.copy(alpha = .72f),
                                        rotation = if (attachment.kind == "drawing") 0f else com.zilo1002.cangxia.data.MediaTools.rotationFromExtra(attachment.extra),
                                    )
                                    "table" -> com.zilo1002.cangxia.data.NoteTableData.decode(com.zilo1002.cangxia.data.InlineMediaAnchors.semanticExtra(attachment.extra))?.let { table ->
                                        com.zilo1002.cangxia.ui.editor.features.TableBlockView(data = table, editable = false, textColor = effectiveTextColor, onChange = {}, onDelete = {}, onLayerChange = {})
                                    }
                                    "sticker" -> Text(text = attachment.extra.substringBefore("|"), fontSize = 48.sp)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                        item(key = "end") {
                            Column {
                                Spacer(modifier = Modifier.height(24.dp))
                                Spacer(Modifier.navigationBarsPadding())
                            }
                        }
                    }
                    if (backgroundKey == "plantBorder") PlantBorderDecoration(Modifier.matchParentSize())
                    val panels = foldPanels(c.fold)
                    if (showFold && panels > 1) {
                        Box(Modifier.matchParentSize().paperCreases(panels, if (hasPhoto) Color(0xFF808080) else backgroundColor))
                    }
                    // Placed stickers are positioned against the whole note height in the plain
                    // reader; over a windowed viewport they would land in the wrong place, so the
                    // long reader leaves them to the editor instead of misplacing them here.
                }
                if (paged) {
                    val count = com.zilo1002.cangxia.data.ReadingPaging.pageCount(estTotalPx, pageHeightPx)
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart).offset(x = (-14).dp)
                            .background(pageBackground.copy(alpha = .92f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 7.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ThemeText(text = (longDisplayPage + 1).toString(), color = effectiveTextColor, fontSize = 12.sp, backgroundForOutline = pageBackground)
                        ThemeText(text = "/", color = effectiveTextColor, fontSize = 12.sp, backgroundForOutline = pageBackground)
                        ThemeText(text = count.toString(), color = effectiveTextColor, fontSize = 12.sp, backgroundForOutline = pageBackground)
                    }
                    if (com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == "christmas_b") {
                        com.zilo1002.cangxia.ui.theme.ChristmasBow(
                            Modifier.align(Alignment.TopEnd).padding(14.dp).size(34.dp)
                        )
                    }
                }
            }
        }
    }

    /** One clipped page of [plainContent]: the full column shifted so page [index] fills the paged viewport.
     *  2.4.9.2 root cause of the covered-text/blank-page reports: wrapContentHeight defaults to
     *  CenterVertically alignment and its reported height is coerced to the incoming (one-page)
     *  constraints even with unbounded = true (which only unbounds measuring the child), so a
     *  multi-page note was centred in the viewport - shifted up by (total - pageHeight) / 2 on
     *  every page. Page 0 showed the note's middle, flips reached the ending pages early and the
     *  last pages drew past the end (blank), whatever page the landing maths picked.
     *  Alignment.Top keeps the slice grid exact. */

    @Composable
    fun readerSlice(index: Int, primary: Boolean, xPx: Int, yPx: Int, pageHeightPx: Int) {
        Box(Modifier.fillMaxSize().clipToBounds()) {
            Box(
                Modifier.fillMaxWidth().wrapContentHeight(unbounded = true, align = Alignment.Top)
                    .offset { IntOffset(xPx, yPx - index * pageHeightPx) }
                    .onGloballyPositioned { if (primary) primarySliceTopY = it.positionInRoot().y }
                    .onSizeChanged { if (primary) readerTotalHeightPx = it.height }
            ) {
                Column(Modifier.fillMaxWidth()) {
                    plainContent(primary)
                }
            }
        }
    }

    if (showReaderSettings) {
        ReaderSettingsDialog(
            mode = readingMode,
            cover = flipCover,
            landscape = landscapeReading,
            rememberPos = rememberPosition,
            onMode = { mode ->
                if (mode != readingMode) {
                    // 2.4.9.2: carry the exact content offset at the top of the viewport. Into a
                    // paged mode the effect lands on the page holding it, top aligned; into SCROLL
                    // a fresh ScrollState is seeded with it, so neither direction first flashes a
                    // stale position or restarts at a page top.
                    if (mode == ReaderFlipMode.SCROLL) {
                        scrollSessionInitial = if (readerPageHeightPx > 0) readerPage * readerPageHeightPx
                            else readerPrefs.getInt(readerPosKey(), 0)
                        scrollSession++
                        readerAnchorOffset = null
                    } else {
                        val carried = if (readingMode == ReaderFlipMode.SCROLL) readerScroll.value
                            else if (readerPageHeightPx > 0) readerPage * readerPageHeightPx
                            else readerPrefs.getInt(readerPosKey(), 0)
                        readerAnchorOffset = carried
                        // 2.4.9.2: land on the carried passage's page right now, page-top aligned, not
                        // in the effect after the first frame - the first paged frame otherwise drew
                        // the stale page slice, whose text covered the passage being read. The pending
                        // anchor effect above recomputes this landing once the new mode has measured
                        // (the heights known here can be stale), until the reader turns a page.
                        if (readerPageHeightPx > 0 && readerTotalHeightPx > 0) {
                            readerPage = com.zilo1002.cangxia.data.ReadingPaging.landPage(
                                carried, readerPageHeightPx, readerTotalHeightPx
                            )
                        } else if (readerPageHeightPx > 0) {
                            readerPage = com.zilo1002.cangxia.data.ReadingPaging.pageOf(carried, readerPageHeightPx, Int.MAX_VALUE)
                        }
                    }
                    readerTurnJob?.cancel()
                    readerTurnJob = null
                    pendingReaderPage = null
                    readerDragPx = 0f
                    readingMode = mode
                    readerPrefs.edit().putString("reader_mode", mode.name).apply()
                }
            },
            onCover = { flipCover = it; readerPrefs.edit().putString("reader_cover", it.name).apply() },
            onLandscape = { landscapeReading = it; readerPrefs.edit().putBoolean("reader_landscape", it).apply() },
            onRememberPos = { rememberPosition = it; readerPrefs.edit().putBoolean("reader_remember_position", it).apply() },
            onDismiss = { showReaderSettings = false },
        )
    }
    if (showNoteInfo) {
        current?.let { c ->
            val infoTemplate by produceState<String?>(null, c.templateId) {
                value = if (c.templateId.isEmpty()) null
                else com.zilo1002.cangxia.ui.templates.TemplateCatalog.entry(c.templateId)?.let { context.getString(it.nameRes) }
                    ?: withContext(Dispatchers.IO) { com.zilo1002.cangxia.ui.templates.TemplateCatalog.get(context, c.templateId)?.displayName?.takeIf { it.isNotEmpty() } }
            }
            val info = remember(c.id, c.updatedAt, attachments) { com.zilo1002.cangxia.data.NoteInfo.build(c, attachments) }
            NoteInfoDialog(info = info, templateName = infoTemplate, onDismiss = { showNoteInfo = false })
        }
    }
    Box(Modifier.fillMaxSize()) {
    if (hasPhoto) {
        FullPhotoBackdrop(photoBackdrop, photoColors?.scrim ?: Color.Transparent, current?.envelopeCropX ?: .5f, current?.envelopeCropY ?: .5f, fallback = pageBackground)
    }
    Scaffold(
        containerColor = if (hasPhoto) Color.Transparent else pageBackground,
        topBar = {
            Column(
                modifier = Modifier
                    .then(if (photoColors != null) Modifier.background(Brush.verticalGradient(listOf(photoColors.scrim.copy(alpha = (photoColors.scrim.alpha + .25f).coerceAtMost(.7f)), Color.Transparent))) else Modifier)
                    .then(if (christmasBand) Modifier.christmasReaderBand() else Modifier)
                    .statusBarsPadding()
                    .fillMaxWidth(),
            ) {
            // 1.9.4: back / title on the left, the four actions as one evenly spaced group on the right.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val sceneTint = if (christmasBand) readerScenePalette.effectiveBackdropInk else chromeColor
                val sceneGround = if (christmasBand) Color(0xFF14342A) else chromeBackground
                val togglePin: () -> Unit = {
                    note?.let { saved ->
                        val wasPinned = saved.pinnedAt > 0L
                        scope.launch {
                            if (viewModel.setPinned(saved.id, !wasPinned)) {
                                note = viewModel.loadNoteWithAttachments(noteId).first ?: saved
                                Toast.makeText(context, tr(if (wasPinned) R.string.unpinned_toast else R.string.pinned_toast), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
                val shareCard: () -> Unit = {
                    note?.let { saved ->
                        val cardAttachments = attachments.toList()
                        scope.launch {
                            runCatching { withContext(Dispatchers.IO) { renderNoteCardImage(context, saved, cardAttachments) } }
                                .mapCatching { file -> shareNoteCardImage(context, file) }
                                .onFailure { Toast.makeText(context, tr(R.string.share_card_failed, it.message ?: tr(R.string.try_again_later)), Toast.LENGTH_LONG).show() }
                        }
                    }
                }
                if (readerSceneChrome) {
                    IconButton(onClick = onBack) {
                        OutlinedThemeIcon(
                            if (inPane) Icons.Default.Close else Icons.Default.ArrowBack,
                            contentDescription = if (inPane) tr(R.string.close_reader) else stringResource(R.string.back),
                            tint = sceneTint,
                            background = sceneGround,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    val pinnedNow = (note?.pinnedAt ?: 0L) > 0L
                    IconButton(onClick = togglePin) {
                        OutlinedThemeIcon(
                            when {
                                readerScenePalette.isSunsetPostbox -> if (pinnedNow) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder
                                else -> if (pinnedNow) Icons.Filled.Star else Icons.Outlined.StarBorder
                            },
                            contentDescription = tr(if (pinnedNow) R.string.unpin_note else R.string.pin_note),
                            tint = when {
                                readerScenePalette.isLighthouseLetter -> com.zilo1002.cangxia.ui.theme.LighthouseMint
                                readerScenePalette.isChristmasB && christmasBand -> readerScenePalette.accent
                                else -> sceneTint
                            },
                            background = sceneGround,
                        )
                    }
                    if (readerScenePalette.isChristmasB) IconButton(onClick = shareCard) {
                        OutlinedThemeIcon(Icons.Outlined.Share, contentDescription = tr(R.string.share_card), tint = sceneTint, background = sceneGround)
                    }
                } else {
                IconButton(onClick = onBack) {
                    OutlinedThemeIcon(
                        if (inPane) Icons.Default.Close else Icons.Default.ArrowBack,
                        contentDescription = if (inPane) tr(R.string.close_reader) else stringResource(R.string.back),
                        tint = chromeColor,
                        background = chromeBackground,
                    )
                }
                ThemeText(
                    text = tr(R.string.reader_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = chromeDisplayColor,
                    backgroundForOutline = chromeBackground,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 4.dp, end = 8.dp),
                )
                IconButton(
                    onClick = {
                        viewModel.toggleEyeProtection()
                        val msg = if (!eyeProtection) {
                            context.getString(R.string.eye_protection_on)
                        } else {
                            context.getString(R.string.eye_protection_off)
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                ) {
                    OutlinedThemeIcon(
                        if (eyeProtection) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = stringResource(R.string.eye_protection),
                        tint = chromeColor,
                        background = chromeBackground,
                    )
                }
                IconButton(onClick = {
                    scope.launch {
                        revisions = viewModel.noteRevisions(noteId)
                        showHistoryDialog = true
                    }
                }) {
                    OutlinedThemeIcon(Icons.Default.History, contentDescription = tr(R.string.history_cd), tint = chromeColor, background = chromeBackground)
                }
                IconButton(onClick = { if (note != null) onEdit(currentReaderOffsetPx()) }) {
                    OutlinedThemeIcon(Icons.Default.Edit, contentDescription = tr(R.string.edit), tint = if (hasPhoto) chromeColor else CangxiaAccentDark, background = chromeBackground)
                }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        OutlinedThemeIcon(Icons.Default.MoreVert, contentDescription = tr(R.string.more_actions), tint = if (readerSceneChrome) sceneTint else chromeColor, background = if (christmasBand) Color(0xFF14342A) else chromeBackground)
                    }
                    // 2.6.0: reader menu 上下滑动 (default, capped + scrollable) or 全显 (all items at once).
                    val readerMenuFull = com.zilo1002.cangxia.ui.theme.UserTheme.currentCustomConfig()
                        ?.readerMenuStyleEnum == com.zilo1002.cangxia.ui.theme.ReaderMenuStyle.FULL
                    val readerMenuItems: @Composable () -> Unit = {
                        if (readerSceneChrome) {
                            // 2.5.5.8 场景主题顶栏按设计稿精简：编辑 / 护眼 / 历史版本收进这里，入口不丢。
                            DropdownMenuItem(text = { ThemeText(tr(R.string.edit), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menuExpanded = false; if (note != null) onEdit(currentReaderOffsetPx()) })
                            DropdownMenuItem(text = { ThemeText(stringResource(R.string.eye_protection), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = {
                                menuExpanded = false
                                viewModel.toggleEyeProtection()
                                Toast.makeText(context, context.getString(if (!eyeProtection) R.string.eye_protection_on else R.string.eye_protection_off), Toast.LENGTH_SHORT).show()
                            })
                            DropdownMenuItem(text = { ThemeText(tr(R.string.history_cd), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = {
                                menuExpanded = false
                                scope.launch {
                                    revisions = viewModel.noteRevisions(noteId)
                                    showHistoryDialog = true
                                }
                            })
                        }
                        DropdownMenuItem(text = { ThemeText(tr(R.string.search), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = {
                            menuExpanded = false
                            searchOpen = true
                        })
                        // 2.4.0 阅读设置 / 笔记信息.
                        DropdownMenuItem(text = { ThemeText(tr(R.string.reader_settings_title), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menuExpanded = false; showReaderSettings = true })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.note_info), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menuExpanded = false; showNoteInfo = true })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.note_reminder_set), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menuExpanded = false; reminderModeOpen = true })
                        // 1.8.6 置顶: pinned letters list first on every home view.
                        val pinned = (note?.pinnedAt ?: 0L) > 0L
                        DropdownMenuItem(text = { ThemeText(tr(if (pinned) R.string.unpin_note else R.string.pin_note), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = {
                            menuExpanded = false
                            note?.let { saved ->
                                scope.launch {
                                    if (viewModel.setPinned(saved.id, !pinned)) {
                                        note = viewModel.loadNoteWithAttachments(noteId).first ?: saved
                                        Toast.makeText(context, tr(if (pinned) R.string.unpinned_toast else R.string.pinned_toast), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.share_card), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = {
                            menuExpanded = false
                            // 1.8.1: the card is drawn, encoded and written off the main thread; only the share sheet opens here.
                            note?.let { saved ->
                                val cardAttachments = attachments.toList()
                                scope.launch {
                                    runCatching { withContext(Dispatchers.IO) { renderNoteCardImage(context, saved, cardAttachments) } }
                                        .mapCatching { file -> shareNoteCardImage(context, file) }
                                        .onFailure { Toast.makeText(context, tr(R.string.share_card_failed, it.message ?: tr(R.string.try_again_later)), Toast.LENGTH_LONG).show() }
                                }
                            }
                        })
                        // 2.3.0: one 「导出」 entry; PDF / Word (save or share) are chosen in the next step.
                        DropdownMenuItem(text = { ThemeText(tr(R.string.export_menu), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menuExpanded = false; if (note != null) exportChooser = true })
                        // 2.2.9 笔记连线密码: set / change / remove this letter's own pattern.
                        if (note?.lockHash.isNullOrEmpty()) {
                            DropdownMenuItem(text = { ThemeText(tr(R.string.note_lock_set), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menuExpanded = false; lockDialog = com.zilo1002.cangxia.ui.lock.PatternMode.SET })
                        } else {
                            DropdownMenuItem(text = { ThemeText(tr(R.string.note_lock_change), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menuExpanded = false; lockDialog = com.zilo1002.cangxia.ui.lock.PatternMode.CHANGE })
                            DropdownMenuItem(text = { ThemeText(tr(R.string.note_lock_remove), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menuExpanded = false; lockDialog = com.zilo1002.cangxia.ui.lock.PatternMode.REMOVE })
                        }
                        // 2.2.7 复制全文: title + body as plain text (media / dividers left out; template fields stay "label：value" lines).
                        DropdownMenuItem(text = { ThemeText(tr(R.string.copy_all_text), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = {
                            menuExpanded = false
                            note?.let { saved ->
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText(tr(R.string.copy_all_text), readerPlainText(saved)))
                                Toast.makeText(context, tr(R.string.copied), Toast.LENGTH_SHORT).show()
                            }
                        })
                        DropdownMenuItem(text = { ThemeText(tr(R.string.delete_this_letter), backgroundForOutline = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current)) }, onClick = { menuExpanded = false; showDeleteDialog = true })
                    }
                    if (readerMenuFull) {
                        if (menuExpanded) {
                            androidx.compose.ui.window.Popup(
                                alignment = Alignment.TopEnd,
                                onDismissRequest = { menuExpanded = false },
                                properties = androidx.compose.ui.window.PopupProperties(focusable = true),
                            ) {
                                androidx.compose.material3.Surface(
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                    color = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                                    shadowElevation = 8.dp,
                                ) {
                                    Column(Modifier.padding(vertical = 8.dp)) { readerMenuItems() }
                                }
                            }
                        }
                    } else {
                        DropdownMenu(
                            expanded = menuExpanded, onDismissRequest = { menuExpanded = false },
                            // 上下滑动版: five items visible (5 x 48dp + menu padding), scroll for the rest.
                            modifier = Modifier.heightIn(max = 256.dp),
                            containerColor = com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor(com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current),
                            tonalElevation = 0.dp,
                        ) { readerMenuItems() }
                    }
                }
            }
            // 2.5.5.8 圣诞阅读页：标题与日期落在深绿框带中央（设计稿「致未来的自己 / 12月24日」），纸面上不再重复。
            if (christmasBand && current != null && current.title.isNotBlank()) {
                Column(Modifier.fillMaxWidth().padding(start = 64.dp, end = 64.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        current.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                        color = readerScenePalette.accent,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    Text(
                        com.zilo1002.cangxia.util.formatDate(current.createdAt),
                        style = MaterialTheme.typography.labelMedium,
                        color = readerScenePalette.effectiveBackdropInk,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            if (searchOpen) {
                ReaderSearchBar(
                    query = searchQuery,
                    onQuery = { searchQuery = it; searchIndex = 0 },
                    position = if (searchMatchCount == 0) 0 else searchIndex + 1,
                    count = searchMatchCount,
                    color = chromeDisplayColor,
                    background = chromeBackground,
                    onPrevious = { searchIndex = com.zilo1002.cangxia.data.TextSearch.step(searchIndex, searchMatchCount, -1).coerceAtLeast(0) },
                    onNext = { searchIndex = com.zilo1002.cangxia.data.TextSearch.step(searchIndex, searchMatchCount, 1).coerceAtLeast(0) },
                    onClose = { searchOpen = false; searchQuery = ""; searchIndex = 0 },
                )
            }
            }
        },
    ) { padding ->
        if (current == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                ThemeText(
                    text = "…",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CangxiaMuted,
                    backgroundForOutline = pageBackground,
                )
            }
        } else {
            val bleedBounds = remember { MediaBleedBounds() }
            ProvideMediaBleed(bleedBounds) {
            // 2.4.0: the template lookup sits above the scroll column so paged reading can tell plain letters apart.
            val letterTemplate by produceState<com.zilo1002.cangxia.data.templates.LetterTemplate?>(
                com.zilo1002.cangxia.ui.templates.TemplateCatalog.peekLoaded(current.templateId), current.templateId,
            ) {
                value = if (current.templateId.isEmpty()) null
                else withContext(Dispatchers.IO) { com.zilo1002.cangxia.ui.templates.TemplateCatalog.get(context, current.templateId) }
            }
            val shownTemplate = letterTemplate
            val pagedReading = (shownTemplate == null || com.zilo1002.cangxia.ui.templates.TemplateRenderers.get(shownTemplate.id) == null) && !inPane && readingMode != ReaderFlipMode.SCROLL
            val useLongReader = isLongPlainReader && (shownTemplate == null || com.zilo1002.cangxia.ui.templates.TemplateRenderers.get(shownTemplate.id) == null)
            if (useLongReader && pagedReading) {
                // 2.5.5: paged long notes scroll one page height over the windowed list instead of
                // slicing one whole-note column (the 2.5.4 crash path). Turn = set readerPage.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp)
                        .onGloballyPositioned { viewportTop = it.positionInRoot().y; viewportHeight = it.size.height }
                        .onSizeChanged { readerPageWidthPx = it.width; readerPageHeightPx = it.height }
                        .pointerInput(readingMode, readerPage) {
                            if (readingMode == ReaderFlipMode.FLIP) {
                                detectHorizontalDragGestures(
                                    onDragStart = { readerAnchorOffset = null; readerDragPx = 0f },
                                    onDragEnd = {
                                        val drag = readerDragPx
                                        if (kotlin.math.abs(drag) > readerPageWidthPx * .18f) {
                                            turnReaderPage(readerPage - kotlin.math.sign(drag).toInt(), false)
                                        }
                                        readerDragPx = 0f
                                    },
                                    onDragCancel = { readerDragPx = 0f },
                                ) { change, amount ->
                                    change.consume()
                                    readerDragPx += amount
                                }
                            }
                        },
                ) {
                    longReaderContent(paged = true, modifier = Modifier.fillMaxSize())
                }
            } else if (pagedReading) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp)
                        .onGloballyPositioned { viewportTop = it.positionInRoot().y; viewportHeight = it.size.height }
                        .onSizeChanged { readerPageWidthPx = it.width; readerPageHeightPx = it.height }
                        // 2.4.8.9: do not key on the total height - it changes while slice content
                        // settles (async images), and restarting the gesture detector mid-drag
                        // cancelled the drag (page snapped back). State reads
                        // inside the detector stay current without the key.
                        .pointerInput(readingMode, readerPage) {
                            when (readingMode) {
                                ReaderFlipMode.FLIP -> detectHorizontalDragGestures(
                                    onDragStart = { readerAnchorOffset = null; readerDragPx = 0f },
                                    onDragEnd = {
                                        val drag = readerDragPx
                                        if (kotlin.math.abs(drag) > readerPageWidthPx * .18f) {
                                            // 2.4.9.3: continue the turn from the dragged fraction instead of
                                            // restarting at 0 - restarting (and zeroing readerDragPx here)
                                            // snapped both pages back to rest for a frame before animating,
                                            // the visible jump in her recording. The turn clears it in finally.
                                            val frac = if (readerPageWidthPx > 0) kotlin.math.abs(drag) / readerPageWidthPx else 0f
                                            turnReaderPage(readerPage - kotlin.math.sign(drag).toInt(), true, frac)
                                        } else {
                                            readerDragPx = 0f
                                        }
                                    },
                                    onDragCancel = { readerDragPx = 0f },
                                ) { change, amount ->
                                    change.consume()
                                    readerDragPx += amount
                                    val cand = readerPage - kotlin.math.sign(readerDragPx).toInt()
                                    val count = com.zilo1002.cangxia.data.ReadingPaging.pageCount(readerTotalHeightPx, readerPageHeightPx)
                                    if (cand !in 0 until count) readerDragPx = 0f
                                }
                                else -> Unit
                            }
                        },
                ) {
                    // 2.4.9.2: page geometry for drawing/counts comes from this composition's own
                    // constraints, not the onSizeChanged state - that state lags a layout pass (and
                    // can be stale from before a switch), so count, slice offsets and flip targets
                    // disagreed for the frames after switching. The state is still written for use
                    // outside composition (turns, saving the place).
                    val pageHeightPxNow = with(readerDensity) { maxHeight.toPx() }.toInt().coerceAtLeast(0)
                    val pageWidthPxNow = with(readerDensity) { maxWidth.toPx() }.toInt().coerceAtLeast(0)
                    val pageCountNow = com.zilo1002.cangxia.data.ReadingPaging.pageCount(readerTotalHeightPx, pageHeightPxNow)
                    // Never draw past the last real page: a stale page past a shrunk total drew a blank.
                    val pageNow = com.zilo1002.cangxia.data.ReadingPaging.clampPage(readerPage, readerTotalHeightPx, pageHeightPxNow)
                    val pending = pendingReaderPage?.coerceIn(0, (pageCountNow - 1).coerceAtLeast(0))
                    val dragCand = if (readerDragPx != 0f) {
                        (pageNow - kotlin.math.sign(readerDragPx).toInt()).coerceIn(0, (pageCountNow - 1).coerceAtLeast(0))
                    } else pageNow
                    val targetPage = pending ?: dragCand.takeIf { it != pageNow }
                    var sourceX = 0
                    var sourceY = 0
                    var targetX = 0
                    var targetY = 0
                    var targetVisible = targetPage != null
                    if (targetPage != null) {
                        val dir = if (targetPage > pageNow) 1 else -1
                        if (pending != null) {
                            val prog = readerAnim.value
                            when (readingMode) {
                                ReaderFlipMode.FLIP -> when (flipCover) {
                                    ReaderFlipCover.SMOOTH -> { sourceX = (-dir * prog * pageWidthPxNow).toInt(); targetX = ((1f - prog) * dir * pageWidthPxNow).toInt() }
                                    ReaderFlipCover.COVER -> { targetX = ((1f - prog) * dir * pageWidthPxNow).toInt() }
                                    ReaderFlipCover.NONE -> { targetVisible = false }
                                }
                                else -> { sourceY = (-dir * prog * pageHeightPxNow).toInt(); targetY = ((1f - prog) * dir * pageHeightPxNow).toInt() }
                            }
                        } else {
                            when (readingMode) {
                                ReaderFlipMode.FLIP -> when (flipCover) {
                                    ReaderFlipCover.SMOOTH -> { sourceX = readerDragPx.toInt(); targetX = (readerDragPx + dir * pageWidthPxNow).toInt() }
                                    ReaderFlipCover.COVER -> { targetX = (readerDragPx + dir * pageWidthPxNow).toInt() }
                                    ReaderFlipCover.NONE -> { targetVisible = false }
                                }
                                else -> Unit
                            }
                        }
                    }
                    readerSlice(pageNow, true, sourceX, sourceY, pageHeightPxNow)
                    if (targetPage != null && targetVisible) {
                        readerSlice(targetPage, false, targetX, targetY, pageHeightPxNow)
                    }
                    // 2.5.2.8 圣诞: 设计稿里金色页码在深绿底上；这里的页码牌落在奶油纸面上半透明白底上，
                    // 金色(#D9A83C)在奶油上对比不足，故圣诞也走墨色（可读性优先于金色复刻），取舍在此写明。
                    // Ordinary paged reading: keep the page count in the left-side gutter shown
                    // in the user's reference, with the current page above the total. The old
                    // bottom-center badge covered the last line of reading text.
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart).offset(x = (-14).dp)
                            .background(pageBackground.copy(alpha = .92f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 7.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ThemeText(text = ((pending ?: pageNow) + 1).toString(), color = effectiveTextColor, fontSize = 12.sp, backgroundForOutline = pageBackground)
                        // Keep the separator opaque and in the same ink color; it must not fade away against the paper.
                        ThemeText(text = "/", color = effectiveTextColor, fontSize = 12.sp, backgroundForOutline = pageBackground)
                        ThemeText(text = pageCountNow.toString(), color = effectiveTextColor, fontSize = 12.sp, backgroundForOutline = pageBackground)
                    }
                    // 2.5.2.8 圣诞夜雪松金: 阅读页右上角一枚蔓越莓红小蝴蝶结（效果图落点），只在该主题出现。
                    if (com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == "christmas_b") {
                        com.zilo1002.cangxia.ui.theme.ChristmasBow(
                            Modifier.align(Alignment.TopEnd).padding(14.dp).size(34.dp)
                        )
                    }
                }
            } else if (useLongReader) {
                // 2.5.5: scroll-mode long notes use the same windowed list (never a whole column).
                longReaderContent(paged = false, modifier = Modifier.fillMaxSize().mediaBleedHost(bleedBounds).padding(padding))
            } else {
            // 2.4.9.1: one ScrollState per SCROLL entry, seeded so the first frame already shows the
            // carried passage (the saved place on first open); publishes itself as readerScroll.
            val scrollState = remember(scrollSession) {
                ScrollState(
                    // First entry after a save seeds from the editor's offset, ahead of the saved place.
                    if (scrollSession == 0 && initialScrollPx != null) initialScrollPx.coerceAtLeast(0)
                    else if (scrollSession == 0 && rememberPosition) readerPrefs.getInt(readerPosKey(), 0).coerceAtLeast(0)
                    else scrollSessionInitial.coerceAtLeast(0)
                )
            }
            LaunchedEffect(scrollSession) { readerScroll = scrollState }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .mediaBleedHost(bleedBounds)
                    .padding(padding)
                    .onGloballyPositioned { viewportTop = it.positionInRoot().y; viewportHeight = it.size.height }
                    .verticalScroll(scrollState)
                    .readableWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                // 2.5.5.4: B/D 全局主题阅读页场景条（D顶部落日横幅、B夜海岸条）——仅默认纸普通阅读、非照片非模板时出现。
                if (scenePaperColors != null && !hasPhoto && current.templateId.isNullOrEmpty()) {
                    val scenePalette = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current
                    // 2.5.5.8 灯塔海景按设计稿挪到正文之后（见下方收尾），顶部只留落日横幅。
                    if (scenePalette.isSunsetPostbox) {
                        com.zilo1002.cangxia.ui.theme.SunsetReadingBanner()
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
                // 2.5.5.5 圣诞最终组合版阅读页：圣诞树邮票 + 邮戳（效果图阅读页纸面右上）。仅默认纸普通阅读。
                if (globalPaperColors != null && com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.isChristmasB && !hasPhoto && current.templateId.isNullOrEmpty()) {
                    // 2.5.5.6 邮票区垫暖晕纸纹（滚动列里整页纸纹的集中落点，透明低存在感）。
                    Box(Modifier.fillMaxWidth()) {
                        com.zilo1002.cangxia.ui.theme.ChristmasReadingGlow(Modifier.matchParentSize())
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                            com.zilo1002.cangxia.ui.theme.ChristmasStamp()
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                // 2.2.0 模板市集: a template letter is drawn by its template, edge to edge across the page.
                // 2.2.0 月度回顾: the month's numbers come from the letters on this device (read again when they change).
                val liveNotes by viewModel.notes.collectAsState()
                val reviewMonth = remember(shownTemplate, current.title, current.body, current.createdAt) {
                    shownTemplate?.let { com.zilo1002.cangxia.ui.templates.TemplateExport.reviewMonth(it, current) }
                }
                val monthStats by produceState<com.zilo1002.cangxia.data.templates.MonthStats?>(null, reviewMonth, liveNotes) {
                    value = reviewMonth?.let { viewModel.monthStats(it) }
                }
                if (shownTemplate != null && com.zilo1002.cangxia.ui.templates.TemplateRenderers.get(shownTemplate.id) != null) {
                    Box(
                        Modifier
                            .layout { measurable, constraints ->
                                val bleed = 16.dp.roundToPx()
                                val w = constraints.maxWidth + bleed * 2
                                val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
                                layout(constraints.maxWidth, placeable.height) { placeable.place(-bleed, 0) }
                            },
                    ) {
                        if (current.backgroundKey != shownTemplate.background) {
                            if (!hasPhoto) Box(Modifier.matchParentSize().background(backgroundColor))
                            PaperPatternDecoration(backgroundKey, Modifier.matchParentSize())
                        }
                        if (shownTemplate.id == com.zilo1002.cangxia.data.templates.COLLECTION_TEMPLATE) {
                            // 2.2.4 收集册: an album to flip through (share and PDF still draw the still pages).
                            val anchors = remember(attachments) { com.zilo1002.cangxia.ui.templates.templatePhotoAnchors(attachments) }
                            com.zilo1002.cangxia.ui.templates.CollectionAlbum(
                                body = current.body,
                                photoOf = { anchors[it] },
                                title = current.title,
                                fontFamily = if (shownTemplate.fontOverride(current.fontFamily) != null) textFontFamily else null,
                                // 2.4.1: long-press one picture/video in the album -> confirm dialog (in CollectionAlbum)
                                // -> remove just that anchor from its page, delete its attachment and file, reload the letter.
                                onDeleteMedia = { anchor ->
                                    val att = attachments.firstOrNull { com.zilo1002.cangxia.data.InlineMediaAnchors.anchorIdFromExtra(it.extra) == anchor }
                                    val parsed = com.zilo1002.cangxia.data.templates.CollectionBook.parse(current.body)
                                    val eIdx = parsed.indexOfFirst { anchor in it.anchors }
                                    if (att != null && eIdx >= 0) {
                                        val newBody = com.zilo1002.cangxia.data.templates.CollectionBook.serialise(
                                            parsed.toMutableList().also { it[eIdx] = it[eIdx].withAnchors(it[eIdx].anchors - anchor) },
                                        )
                                        scope.launch {
                                            viewModel.saveNote(current.id, current.title, newBody, current.envelopeStyle)
                                            viewModel.deleteAttachment(att)
                                            runCatching { com.zilo1002.cangxia.data.MediaFiles.delete(context, att.path) }
                                            val (loadedNote, loadedAttachments) = viewModel.loadNoteWithAttachments(noteId)
                                            note = loadedNote
                                            attachments = loadedAttachments
                                        }
                                    }
                                },
                            )
                        } else androidx.compose.foundation.text.selection.SelectionContainer { com.zilo1002.cangxia.ui.templates.TemplateLetter(
                            template = shownTemplate,
                            note = current,
                            attachments = attachments,
                            month = monthStats,
                            lightInk = effectiveTextColor.luminance() > .5f,
                            onToggleChoice = { at ->
                                val id = current.id
                                val snapshot = !tickedSinceOpen
                                tickedSinceOpen = true
                                scope.launch { viewModel.toggleChoice(id, at, snapshot)?.let { saved -> note = saved } }
                            },
                        ) }
                        val placedStickers = remember(current.stickers) { com.zilo1002.cangxia.data.StickerLayer.parse(current.stickers) }
                        com.zilo1002.cangxia.ui.editor.features.StickerLayerView(placedStickers, Modifier.matchParentSize())
                    }
                } else {
                plainContent(true)
                }
                // 2.5.5.8 三套场景主题的阅读收尾（仅默认纸普通阅读、非照片非模板）：
                // 灯塔——灯塔海景 + 珊瑚左/薄荷右圆钮与「页 / 总页」（按一屏翻动）；落日——细线橄榄枝；圣诞——松枝红果压纸边的大蝴蝶结。
                if (readerSceneChrome && (scenePaperColors != null || globalPaperColors != null) && current.templateId.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    when {
                        readerScenePalette.isLighthouseLetter -> {
                            com.zilo1002.cangxia.ui.theme.LighthouseReadingCoast()
                            val screen = viewportHeight.coerceAtLeast(1)
                            val screens = ((scrollState.maxValue + screen - 1) / screen + 1).coerceAtLeast(1)
                            val screenNow = (if (scrollState.value >= scrollState.maxValue) screens else scrollState.value / screen + 1).coerceIn(1, screens)
                            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(0xFFE77E72))
                                        .clickable { scope.launch { scrollState.animateScrollTo((scrollState.value - screen).coerceAtLeast(0)) } },
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Default.KeyboardArrowLeft, contentDescription = tr(R.string.reader_prev_screen), tint = Color.White) }
                                Text("$screenNow / $screens", color = hintColor, style = MaterialTheme.typography.labelLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f))
                                Box(
                                    Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).background(com.zilo1002.cangxia.ui.theme.LighthouseMint)
                                        .clickable { scope.launch { scrollState.animateScrollTo((scrollState.value + screen).coerceAtMost(scrollState.maxValue)) } },
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Default.KeyboardArrowRight, contentDescription = tr(R.string.reader_next_screen), tint = Color(0xFF0E1A37)) }
                            }
                        }
                        readerScenePalette.isSunsetPostbox -> com.zilo1002.cangxia.ui.theme.SunsetReadingFooter()
                        readerScenePalette.isChristmasB -> com.zilo1002.cangxia.ui.theme.ChristmasPaperEdge()
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                Spacer(Modifier.navigationBarsPadding())
            }
            }
            }
        }
    }
    }
}


/** Half the height a box covers once rotated (any angle): the half diagonal, so a turned sticker is never cut. */
private fun rotatedHalfExtent(box: RectF): Float = kotlin.math.hypot(box.width(), box.height()) / 2f

/** 2.0.0: the letter's own text colour when it reads on white paper, else the usual ink. */
internal fun printableInk(hex: String): Int {
    val c = runCatching { android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex") }.getOrNull()
        ?: return android.graphics.Color.rgb(31, 30, 29)
    val lum = (0.299 * android.graphics.Color.red(c) + 0.587 * android.graphics.Color.green(c) + 0.114 * android.graphics.Color.blue(c)) / 255.0
    return if (lum > 0.6) android.graphics.Color.rgb(31, 30, 29) else c or 0xFF000000.toInt()
}

/** Draws the letter's share card and writes it to the share cache (call off the main thread). */
internal fun renderNoteCardImage(context: Context, note: Note, attachments: List<Attachment>): File {
    // 2.2.0 模板市集: a template letter is shared exactly as the reader draws it.
    com.zilo1002.cangxia.ui.templates.TemplateExport.cardBitmap(context, note, attachments)?.let { return saveShareCard(context, note, it) }
    val margin = 100f
    // 2.2.5: the card is the letter's own paper, in the letter's font, with ink that reads on it.
    val paperKey = ExportPaper.paperKey(note)
    val face = ExportPaper.typeface(context, note)
    val cardInk = ExportPaper.ink(note)
    val eyebrow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (ExportPaper.isDark(paperKey)) ExportPaper.subInk(note) else android.graphics.Color.rgb(156, 74, 46); textSize = 26f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = cardInk; textSize = 48f
        typeface = ExportPaper.bold(face)
    }
    val meta = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (ExportPaper.isDark(paperKey)) ExportPaper.subInk(note) else android.graphics.Color.rgb(105, 101, 94); textSize = 26f }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardInk; textSize = 34f }
    val blocks = buildShareCardBlocks(note.body, attachments)
    // 2.0.0: the text as the reader draws it (formatting, ☐ / ○), at the phone's proportions so stickers line up.
    val richScale = 880f / RichCanvasText.editorTextWidthDp(context)
    val richAlign = com.zilo1002.cangxia.data.LineAlign.parse(note.textAlign)
    val richPara = com.zilo1002.cangxia.data.ParaStyle.parse(note.paraStyle)
    val richInk = cardInk
    val richLineEm = ExportPaper.lineHeightEm(note, richPara)
    val richSpacing = ExportPaper.letterSpacingEm(note, richPara)
    val richLayouts = blocks.associateWith { block ->
        if (block is ShareCardBlock.Text) RichCanvasText.layout(
            block.value, com.zilo1002.cangxia.data.LineAlign.lineOf(note.body, block.start), block.start,
            richAlign, richPara, 880f, richScale, note.fontSizeSp, richInk, RichCanvasText.alignmentOf(richAlign.base),
            softPaper = ExportPaper.isDark(paperKey), typeface = face, lineHeightEm = richLineEm, letterSpacingEm = richSpacing,
        ) else null
    }
    val estimatedContent = blocks.sumOf { block ->
        when (block) {
            is ShareCardBlock.Text -> (richLayouts[block]?.height ?: 0).toFloat()
            is ShareCardBlock.Media -> shareCardMediaHeightFor(block.attachment)
            is ShareCardBlock.MissingMedia -> SHARE_CARD_MISSING_MEDIA_HEIGHT
        }.toDouble()
    }.toFloat()
    val tags = note.tags.split(',').map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }
    // 2.0.1: the card is tall enough for the 贴纸层 too (stickers placed below the last line were cut off before).
    val cardStickers = StickerLayer.parse(note.stickers)
    val titleLineCount = wrapPdfText(note.title.trim(), titlePaint, 880f).filter { it.isNotBlank() }.take(2).size
    val bodyTopEstimate = 126f + 58f + 60f * titleLineCount + 12f + meta.textSize + 32f
    val stickerPad = 16f * richScale
    val stickersBottom = StickerCanvas.boxes(cardStickers, 880f + stickerPad * 2, RichCanvasText.editorPageWidthDp(context))
        .maxOfOrNull { (_, box) -> rotatedHalfExtent(box) + box.centerY() } ?: 0f
    val stickerHeight = if (cardStickers.isEmpty()) 0f else bodyTopEstimate - stickerPad + stickersBottom + 140f
    // 2.3.0: the card is exactly as tall as the whole letter (header, every line, every picture, the rows a ruled paper
    // adds after a picture, the tags). Before, a fixed 490 px header guess (short by a second title line) and a 6000 px
    // cap cut long letters off. A very long letter is drawn whole and scaled down to fit [SHARE_CARD_MAX_HEIGHT_PX].
    val cardRowPx = note.fontSizeSp * richScale * richLineEm
    val mediaCount = blocks.count { it !is ShareCardBlock.Text }
    val ruledSlack = if (com.zilo1002.cangxia.data.PaperWriting.of(paperKey).ruled) mediaCount * cardRowPx else 0f
    val tagsHeight = if (tags.isNotEmpty()) meta.textSize + 24f else 0f
    val fullHeight = bodyTopEstimate + estimatedContent + ruledSlack + tagsHeight + SHARE_CARD_BOTTOM_PX
    val height = kotlin.math.ceil(maxOf(fullHeight, stickerHeight, 1440f)).toInt()
    val (bitmapW, bitmapH) = shareImageSize(1080f, height.toFloat())
    val bitmap = Bitmap.createBitmap(bitmapW, bitmapH, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.scale(bitmapW / 1080f, bitmapH / height.toFloat())
    ShareCardDebug.logicalHeight = height
    canvas.drawColor(android.graphics.Color.rgb(240, 238, 230))
    val card = RectF(52f, 52f, 1028f, height - 52f)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = com.zilo1002.cangxia.ui.paper.PaperArt.baseColor(paperKey) }
    canvas.drawRoundRect(card, 28f, 28f, cardPaint)
    canvas.save()
    canvas.clipPath(android.graphics.Path().apply { addRoundRect(card, 28f, 28f, android.graphics.Path.Direction.CW) })
    canvas.translate(card.left, card.top)
    com.zilo1002.cangxia.ui.paper.PaperArt.drawPage(canvas, paperKey, card.width(), card.height(), richScale, ruling = false)
    canvas.restore()
    val cardRuled = com.zilo1002.cangxia.data.PaperWriting.of(paperKey).ruled
    var y = 126f
    canvas.drawText(tr(R.string.card_eyebrow), margin, y, eyebrow)
    y += 58f
    wrapPdfText(note.title.trim(), titlePaint, 880f).filter { it.isNotBlank() }.take(2).forEach { line ->
        canvas.drawText(line, margin, y + titlePaint.textSize, titlePaint)
        y += 60f
    }
    y += 12f
    val date = com.zilo1002.cangxia.util.formatDate(note.createdAt)
    val mood = com.zilo1002.cangxia.ui.editor.features.moodEmoji(note.mood).let { if (it.isBlank()) "" else " · $it" }
    canvas.drawText(date + mood, margin, y + meta.textSize, meta)
    y += meta.textSize + 32f

    val mediaLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(105, 101, 94); textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(240, 238, 230) }
    val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(105, 101, 94); textSize = 28f }
    val contentBottom = height - 112f
    var truncated = false

    fun drawFallbackTile(label: String, tile: RectF, glyph: String? = null) {
        canvas.drawRoundRect(tile, 18f, 18f, tilePaint)
        if (glyph != null) {
            val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(31, 30, 29); textSize = 76f }
            canvas.drawText(glyph, tile.left + 28f, tile.centerY() + 26f, glyphPaint)
            canvas.drawText(label, tile.left + 140f, tile.centerY() + fallbackPaint.textSize / 2f, fallbackPaint)
        } else {
            canvas.drawText(label, tile.left + 28f, tile.centerY() + fallbackPaint.textSize / 2f, fallbackPaint)
        }
    }

    fun drawMedia(attachment: Attachment) {
        val label = attachmentLabel(attachment)
        canvas.drawText(label, margin, y + mediaLabelPaint.textSize, mediaLabelPaint)
        y += mediaLabelPaint.textSize + 10f
        val table = decodeTableAttachment(attachment)
        if (table != null) {
            // 2.5.7.6: a table draws as a real grid (fill, borders, cell text), not a fallback tile.
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardInk; textSize = 30f; typeface = face }
            y += drawTableRows(canvas, table, margin, y, 880f, cardInk, paint, 0 until table.rows.coerceAtLeast(1)) + 24f
            return
        }
        val visual = com.zilo1002.cangxia.data.MediaKinds.effectiveKind(attachment.kind, attachment.path) in listOf("photo", "drawing", "video", "gif")
        val tileHeight = if (visual) 220f else 112f
        val tile = RectF(margin, y, 980f, y + tileHeight)
        canvas.drawRoundRect(tile, 18f, 18f, tilePaint)
        val image = if (visual) loadPdfAttachmentBitmap(context, attachment) else null
        if (image != null) {
            val scale = minOf(tile.width() / image.width, tile.height() / image.height)
            val drawWidth = image.width * scale
            val drawHeight = image.height * scale
            val destination = RectF(
                tile.centerX() - drawWidth / 2f, tile.centerY() - drawHeight / 2f,
                tile.centerX() + drawWidth / 2f, tile.centerY() + drawHeight / 2f,
            )
            val rounded = android.graphics.Path().apply { addRoundRect(tile, 18f, 18f, android.graphics.Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(rounded)
            canvas.drawBitmap(image, null, destination, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            image.recycle()
        } else when (attachment.kind) {
            "voice" -> {
                if (!File(context.filesDir, "media/${attachment.path}").isFile) {
                    drawFallbackTile(tr(R.string.voice_file_unreadable), tile)
                } else {
                    val centerY = tile.centerY()
                    val playPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(217, 119, 87) }
                    canvas.drawCircle(tile.left + 56f, centerY, 30f, playPaint)
                    val triangle = android.graphics.Path().apply {
                        moveTo(tile.left + 49f, centerY - 13f); lineTo(tile.left + 49f, centerY + 13f)
                        lineTo(tile.left + 70f, centerY); close()
                    }
                    canvas.drawPath(triangle, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
                    val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(156, 74, 46); strokeWidth = 5f; strokeCap = Paint.Cap.ROUND }
                    for (i in 0 until 34) {
                        val x = tile.left + 112f + i * 18f
                        val amplitude = 10f + ((i * 17 + attachment.id.toInt()) % 31)
                        canvas.drawLine(x, centerY - amplitude, x, centerY + amplitude, wavePaint)
                    }
                    val seconds = voiceDurationFromExtra(attachment.extra).takeIf { it > 0 }
                    if (seconds != null) canvas.drawText(tr(R.string.seconds_short, seconds), tile.right - 90f, centerY + 10f, fallbackPaint)
                }
            }
            "sticker" -> {
                val sticker = InlineMediaAnchors.semanticExtra(attachment.extra).takeIf { it.isNotBlank() }
                drawFallbackTile(if (sticker == null) tr(R.string.sticker_unreadable) else tr(R.string.kind_sticker), tile, sticker)
            }
            else -> drawFallbackTile(tr(R.string.media_file_unreadable, label), tile)
        }
        y += tileHeight + 24f
    }

    val stickerBodyTop = y
    val availableContentHeight = (contentBottom - y).coerceAtLeast(0f)
    val overflowExpected = estimatedContent > availableContentHeight
    for (block in blocks) {
        val available = (contentBottom - y).coerceAtLeast(0f)
        when (block) {
            is ShareCardBlock.Text -> {
                val layout = richLayouts[block] ?: continue
                val limit = contentBottom - (if (overflowExpected) SHARE_CARD_ELLIPSIS_RESERVE else 0f)
                var cut = false
                for (line in 0 until layout.lineCount) {
                    val lh = RichCanvasText.lineHeight(layout, line)
                    if (y + lh > limit) { cut = true; break }
                    // 2.2.5: the paper's rule (横线 / 方格 / 田字格) under this very line.
                    if (cardRuled) com.zilo1002.cangxia.ui.paper.PaperArt.drawRuleRow(canvas, paperKey, card.left + 24f, y, card.width() - 48f, lh, note.fontSizeSp * richScale, richScale, margin, ExportPaper.ruleStyle(note))
                    RichCanvasText.drawLine(canvas, layout, line, margin, y)
                    y += lh
                }
                if (cut) {
                    truncated = true
                    break
                }
            }
            is ShareCardBlock.Media -> {
                val needed = shareCardMediaHeightFor(block.attachment)
                if (needed + (if (overflowExpected) SHARE_CARD_ELLIPSIS_RESERVE else 0f) > available) {
                    truncated = true
                    break
                }
                drawMedia(block.attachment)
                // 2.2.6 版面适配纸: the text after a picture resumes on the paper's row grid.
                if (cardRuled) y = stickerBodyTop + com.zilo1002.cangxia.data.PaperWriting.snapToRows(y - stickerBodyTop,
                    note.fontSizeSp * richScale * ExportPaper.lineHeightEm(note, com.zilo1002.cangxia.data.ParaStyle.parse(note.paraStyle)))
            }
            is ShareCardBlock.MissingMedia -> {
                if (SHARE_CARD_MISSING_MEDIA_HEIGHT + (if (overflowExpected) SHARE_CARD_ELLIPSIS_RESERVE else 0f) > available) {
                    truncated = true
                    break
                }
                canvas.drawText(tr(R.string.kind_media), margin, y + mediaLabelPaint.textSize, mediaLabelPaint)
                y += mediaLabelPaint.textSize + 10f
                val tile = RectF(margin, y, 980f, y + 96f)
                drawFallbackTile(tr(R.string.media_unavailable), tile)
                y += 120f
            }
        }
    }
    ShareCardDebug.truncated = truncated
    if (truncated) {
        canvas.drawText("…", margin, y + bodyPaint.textSize, meta)
    } else if (tags.isNotEmpty() && y + 36f <= contentBottom) {
        canvas.drawText(tags.take(4).joinToString("  ") { "#$it" }, margin, y + meta.textSize, meta)
    }

    // 2.0.0: the 贴纸层 over the text, kept inside the card.
    if (cardStickers.isNotEmpty()) {
        canvas.save()
        // Kept on the card (its rounded paper), wherever they were placed.
        canvas.clipRect(card)
        for ((sticker, box) in StickerCanvas.boxes(cardStickers, 880f + stickerPad * 2, RichCanvasText.editorPageWidthDp(context))) {
            box.offset(margin - stickerPad, stickerBodyTop - stickerPad)
            StickerCanvas.draw(context, canvas, sticker, box)
        }
        canvas.restore()
    }

    return saveShareCard(context, note, bitmap)
}

/**
 * Writes a share card to the share cache and recycles it.
 * 1.8.1: the card is fully opaque, so a high-quality JPEG looks the same as the old PNG and encodes much faster.
 * 2.0.3: a new file name every time, so the share sheet (and the app it goes to) never shows an older card it
 * kept for the same address; the earlier cards of this letter are removed.
 */
private fun saveShareCard(context: Context, note: Note, bitmap: Bitmap): File {
    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
    dir.listFiles { f -> f.name.startsWith("letter-${note.id}.") || f.name.startsWith("letter-${note.id}-") }?.forEach { it.delete() }
    val file = File(dir, "letter-${note.id}-${System.currentTimeMillis()}.jpg")
    file.outputStream().buffered().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
    bitmap.recycle()
    return file
}

/** Opens the share sheet for a card written by [renderNoteCardImage]. */
private fun shareNoteCardImage(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = android.content.ClipData.newUri(context.contentResolver, tr(R.string.share_card_clip_label), uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(share, tr(R.string.share_this_letter)))
}

/** 2.3.1: what 「导出」 offers, in order: PDF and Word. */
internal val EXPORT_CHOICES: List<Int> = listOf(R.string.export_pdf, R.string.save_as_docx, R.string.export_epub, R.string.export_txt)

/** 2.2.7 复制全文: the title, a blank line, then the body without media / divider tokens. */
internal fun readerPlainText(note: Note): String {
    val body = InlineMediaAnchors.withoutTokens(note.body).lines().joinToString("\n") { it.trimEnd() }.trim('\n')
    return listOf(note.title.trim(), body).filter { it.isNotEmpty() }.joinToString("\n\n")
}

/**
 * [liveGen] (the options sheet's live page only): the job gives up as soon as a newer PDF is wanted. Every job stops
 * between pages when its thread is interrupted (its coroutine was cancelled or ran out of time).
 */
/** Thrown by drawNotePdf when a first-page-only job has filled page 1. */
private class FirstPageComplete : RuntimeException("first page complete")

private fun writeNotePdf(context: Context, destination: Uri, note: Note, attachments: List<Attachment>, options: PdfOptions = PdfOptions(), stop: () -> Unit = {}, firstPageOnly: Boolean = false) {
    // 2.3.2: [stop] (from PdfPipeline) throws between pages when the job is cancelled or a newer live page is wanted.
    val checkpoint = { stop() }
    // 2.2.0 模板市集: a template letter is printed as the reader draws it; 2.2.6: paged by its content (TemplatePagination).
    if (com.zilo1002.cangxia.ui.templates.TemplateExport.writePdf(context, destination, note, attachments, options.paper, checkpoint, firstPageOnly)) return
    if (options.paper == PdfPaper.ORIGINAL) {
        // 2.2.6 原版输出: exactly as the editor shows it — its page width, its 16 dp margins, its wrapping, one page
        // as long as the letter (measured first, then written).
        val width = RichCanvasText.editorPageWidthDp(context).toInt()
        val single = options.copy(columns = 1)
        if (firstPageOnly) {
            // The dialog never offers ORIGINAL (it maps it to A4); keep this path to a single draw regardless.
            drawNotePdf(context, destination, note, attachments, single, width, 14000, 16f, checkpoint, firstPageOnly)
            return
        }
        val used = drawNotePdf(context, null, note, attachments, single, width, 14000, 16f, checkpoint)
        drawNotePdf(context, destination, note, attachments, single, width, kotlin.math.ceil(used + 16f).toInt().coerceIn(120, 14000), 16f, checkpoint)
        return
    }
    drawNotePdf(context, destination, note, attachments, options, options.paper.widthPt, options.paper.heightPt, if (options.columns >= 3) 36f else 48f, checkpoint, firstPageOnly)
}

/** Draws a plain letter's PDF on pages [pageWidth] × [pageHeight] pt; writes it to [destination] (null: only measure). Returns the y reached. */
private fun drawNotePdf(
    context: Context, destination: Uri?, note: Note, attachments: List<Attachment>, options: PdfOptions,
    pageWidth: Int, pageHeight: Int, margin: Float, checkpoint: () -> Unit = {}, firstPageOnly: Boolean = false,
): Float {
    val pdf = PdfDocument()
    // 1.9.0 导出 PDF 选项: paper, columns (一栏 to 四栏), alignment, text size, date line.
    val pageContentWidth = pageWidth - margin * 2
    val columnGap = 18f
    val contentWidth = (pageContentWidth - columnGap * (options.columns - 1)) / options.columns
    var column = 0
    var columnTop = margin
    fun columnLeft() = margin + column * (contentWidth + columnGap)
    // 2.2.5: the letter's paper on every page, its font, and ink that reads on that paper.
    val paperKey = ExportPaper.paperKey(note)
    val face = ExportPaper.typeface(context, note)
    val darkPaper = ExportPaper.isDark(paperKey)
    val pdfInk = ExportPaper.ink(note)
    val pdfSub = if (darkPaper) ExportPaper.subInk(note) else android.graphics.Color.rgb(105, 101, 94)
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pdfInk; textSize = 23f; typeface = ExportPaper.bold(face) }
    val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pdfSub; textSize = 11f }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pdfInk; textSize = 15f * options.textScale; typeface = face ?: Typeface.create(Typeface.DEFAULT, Typeface.NORMAL) }
    val mediaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pdfSub; textSize = 12f }
    val paperDp = contentWidth / RichCanvasText.editorTextWidthDp(context)
    // 2.3.1: the paper is drawn once as a picture and that same picture is placed on every page. Drawn as shapes it was
    // thousands of see-through dots per page (纸张质感), which made the PDF huge and its preview crawl or never appear.
    val paperRaster = if (ExportPaper.printsPaper(note)) com.zilo1002.cangxia.ui.paper.PaperRaster(paperKey, pageWidth.toFloat(), pageHeight.toFloat(), paperDp, ruling = false) else null
    fun paintPaper(c: android.graphics.Canvas) {
        paperRaster?.draw(c)
    }
    var pageNumber = 1
    var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
    var canvas = page.canvas
    paintPaper(canvas)
    var pageOpen = true
    var y = margin
    // 2.0.0: the text at the phone's proportions (it wraps where it wrapped there, 中/大/小 scale it), so the 贴纸层
    // lands on the same words. The body is one flow down the columns and pages; each column piece of it is kept, and
    // a page draws the stickers whose centre falls in its pieces just before it closes.
    val placed = StickerLayer.parse(note.stickers)
    val textWidthDp = RichCanvasText.editorTextWidthDp(context)
    val pageWidthDp = RichCanvasText.editorPageWidthDp(context)
    val richScale = contentWidth / textWidthDp
    val flowScale = richScale * options.textScale
    data class FlowPiece(val flowStart: Float, val flowEnd: Float, val yStart: Float, val left: Float)
    val pagePieces = ArrayList<FlowPiece>()
    var bodyStarted = false
    var pieceFlow = 0f
    var pieceY = margin
    fun closePiece() {
        if (!bodyStarted) return
        val end = pieceFlow + (y - pieceY)
        pagePieces += FlowPiece(pieceFlow, end, pieceY, columnLeft())
        pieceFlow = end
    }
    fun drawStickersOnPage(last: Boolean = false) {
        if (placed.isNotEmpty()) for (sticker in placed) {
            // Flow position of the centre: dp from the page box top, less the field's 16 dp padding.
            val fc = (sticker.y - 16f) * flowScale
            val piece = pagePieces.firstOrNull { fc >= it.flowStart && fc < it.flowEnd }
                ?: pagePieces.firstOrNull()?.takeIf { pageNumber == 1 && fc < it.flowStart }
                ?: pagePieces.lastOrNull()?.takeIf { last && fc >= it.flowEnd && it.yStart + (fc - it.flowStart) < pageHeight }
                ?: continue
            val pad = 16f * richScale
            val boxWidth = pageWidthDp * richScale
            val w = sticker.w * richScale * options.textScale
            val h = sticker.h * richScale * options.textScale
            val cx = piece.left - pad + sticker.x * boxWidth
            val cy = piece.yStart + (fc - piece.flowStart)
            StickerCanvas.draw(context, canvas, sticker, android.graphics.RectF(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2))
        }
        pagePieces.clear()
    }
    fun newPage() {
        checkpoint()
        if (firstPageOnly && pageOpen) throw FirstPageComplete()
        if (pageOpen) { closePiece(); drawStickersOnPage(); pdf.finishPage(page) }
        pageNumber++
        page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        canvas = page.canvas
        paintPaper(canvas)
        pageOpen = true
        y = margin
        column = 0
        columnTop = margin
        pieceY = y
    }
    /** Next column, or the first column of a new page after the last one. */
    fun advance() {
        checkpoint()
        if (column < options.columns - 1) {
            closePiece()
            column++
            y = columnTop
            pieceY = y
        } else newPage()
    }
    try {
        if (note.title.isNotBlank()) {
            canvas.drawText(note.title.take(if (options.columns > 1) 80 else 50), margin, y + titlePaint.textSize, titlePaint)
            y += titlePaint.textSize + 12f
        }
        if (options.showDate) {
            canvas.drawText(formatDateTime(note.createdAt), margin, y + metaPaint.textSize, metaPaint)
            y += metaPaint.textSize + 24f
        } else y += 12f
        columnTop = y
        bodyStarted = true
        pieceY = y
        val anchored = attachments.mapNotNull { attachment ->
            InlineMediaAnchors.anchorIdFromExtra(attachment.extra)?.let { it to attachment }
        }.toMap()
        val rendered = mutableSetOf<Long>()
        val lineHeight = bodyPaint.textSize * 1.65f
        val richAlign = com.zilo1002.cangxia.data.LineAlign.parse(note.textAlign)
        val richPara = com.zilo1002.cangxia.data.ParaStyle.parse(note.paraStyle)
        val richInk = pdfInk
        val pdfRuled = com.zilo1002.cangxia.data.PaperWriting.of(paperKey).ruled
        val pdfLineEm = ExportPaper.lineHeightEm(note, richPara)
        val pdfSpacing = ExportPaper.letterSpacingEm(note, richPara)
        val baseAlign = when (options.align) {
            PdfAlign.CENTER -> android.text.Layout.Alignment.ALIGN_CENTER
            PdfAlign.RIGHT -> android.text.Layout.Alignment.ALIGN_OPPOSITE
            else -> RichCanvasText.alignmentOf(richAlign.base).takeIf { options.align == PdfAlign.LEFT } ?: android.text.Layout.Alignment.ALIGN_NORMAL
        }
        /** 2.2.6 版面适配纸: after a picture / divider the next line starts on the column's row grid. */
        fun snapToRows() {
            if (!pdfRuled) return
            val row = note.fontSizeSp * richScale * options.textScale * pdfLineEm
            y = columnTop + com.zilo1002.cangxia.data.PaperWriting.snapToRows(y - columnTop, row)
        }
        fun drawTextChunk(text: String, start: Int = -1) {
            if (start < 0) {
                for (paragraph in text.split('\n')) {
                    val lines = wrapPdfText(paragraph, bodyPaint, contentWidth)
                    lines.forEachIndexed { index, line ->
                        if (index % 16 == 0) checkpoint()
                        if (y + lineHeight > pageHeight - margin) advance()
                        if (line.isNotEmpty()) drawAlignedPdfLine(canvas, line, columnLeft(), contentWidth, y + bodyPaint.textSize, bodyPaint, options.align, index == lines.lastIndex)
                        y += lineHeight
                    }
                }
                return
            }
            checkpoint()
            val layout = RichCanvasText.layout(
                text, com.zilo1002.cangxia.data.LineAlign.lineOf(note.body, start), start, richAlign, richPara,
                contentWidth, richScale * options.textScale, note.fontSizeSp, richInk, baseAlign,
                justify = options.align == PdfAlign.JUSTIFY || options.align == PdfAlign.DISTRIBUTE,
                softPaper = darkPaper, typeface = face, lineHeightEm = pdfLineEm, letterSpacingEm = pdfSpacing,
            )
            // 两端对齐 / 分散对齐: platform INTER_WORD only stretches Latin word spacing, so CJK lines are spread by
            // character here (justified lines everywhere except a paragraph's last; 分散对齐 spreads those too, and
            // for Latin text only the last line needs the manual spread).
            val cjkDominant = RichCanvasText.isCjkDominant(text)
            for (line in 0 until layout.lineCount) {
                if (line % 16 == 0) checkpoint()
                val lh = RichCanvasText.lineHeight(layout, line)
                if (y + lh > pageHeight - margin) advance()
                // 2.2.5: the paper's rule under this line (横线 / 方格 / 田字格 follow the text, column by column).
                if (pdfRuled) com.zilo1002.cangxia.ui.paper.PaperArt.drawRuleRow(canvas, paperKey, columnLeft() - 4f, y, contentWidth + 8f, lh, note.fontSizeSp * richScale * options.textScale, paperDp, columnLeft(), ExportPaper.ruleStyle(note))
                val lastLine = RichCanvasText.isParagraphLastLine(layout, line)
                val spread = when (options.align) {
                    PdfAlign.JUSTIFY -> cjkDominant && !lastLine
                    PdfAlign.DISTRIBUTE -> cjkDominant || lastLine
                    else -> false
                }
                if (!(spread && RichCanvasText.drawSpreadLine(canvas, layout, line, columnLeft(), y))) {
                    RichCanvasText.drawLine(canvas, layout, line, columnLeft(), y)
                }
                y += lh
            }
        }
        fun drawMedia(attachment: Attachment) {
            checkpoint()
            if (y + 42f > pageHeight - margin) advance()
            canvas.drawText(attachmentLabel(attachment), columnLeft(), y + mediaPaint.textSize, mediaPaint)
            y += mediaPaint.textSize + 8f
            val table = decodeTableAttachment(attachment)
            if (table != null) {
                // 2.5.7.6: real grid in the reading PDF too, row by row across pages.
                val paint = Paint(bodyPaint)
                val rowHeights = tableRowHeights(table, contentWidth, paint)
                for (r in rowHeights.indices) {
                    if (y + rowHeights[r] > pageHeight - margin) advance()
                    y += drawTableRows(canvas, table, columnLeft(), y, contentWidth, pdfInk, paint, r..r)
                }
                y += 14f
                return
            }
            val bitmap = loadPdfAttachmentBitmap(context, attachment)
            // 1.6.6: the picture's own layout (width, alignment, frame, caption); BLEED = full content width here.
            val layout = if (attachment.kind == "photo" || attachment.kind == "video" || attachment.kind == "gif" || com.zilo1002.cangxia.data.MediaKinds.isGifPath(attachment.path)) MediaLayout.parse(attachment.extra) else MediaLayout.DEFAULT
            if (bitmap != null) {
                try {
                    val maxWidth = contentWidth * layout.widthFraction
                    var maxHeight = minOf(250f, pageHeight - margin - y)
                    if (maxHeight < 48f) {
                        advance()
                        maxHeight = minOf(250f, pageHeight - margin - y)
                    }
                    val scale = minOf(maxWidth / bitmap.width, maxHeight / bitmap.height)
                    val drawWidth = bitmap.width * scale
                    val drawHeight = bitmap.height * scale
                    if (y + drawHeight > pageHeight - margin) advance()
                    val left = when (layout.align) {
                        MediaAlign.LEFT -> columnLeft()
                        MediaAlign.RIGHT -> columnLeft() + contentWidth - drawWidth
                        else -> columnLeft() + (contentWidth - drawWidth) / 2f
                    }
                    val rect = RectF(left, y, left + drawWidth, y + drawHeight)
                    val radius = if (layout.rounded && layout.frame != MediaFrame.POLAROID) 8f else 0f
                    // 1.6.7: the picture's turn (旋转, 15° steps) around its centre, frame included.
                    val turn = if (attachment.kind == "photo" || attachment.kind == "video" || attachment.kind == "gif" || com.zilo1002.cangxia.data.MediaKinds.isGifPath(attachment.path)) com.zilo1002.cangxia.data.MediaTools.rotationFromExtra(attachment.extra) else 0f
                    val turnSave = canvas.save()
                    if (turn != 0f) canvas.rotate(turn, rect.centerX(), rect.centerY())
                    when (layout.frame) {
                        MediaFrame.POLAROID -> canvas.drawRect(RectF(rect.left - 6f, rect.top - 6f, rect.right + 6f, rect.bottom + 18f),
                            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.rgb(250, 249, 245); setShadowLayer(3f, 0f, 1f, android.graphics.Color.argb(60, 0, 0, 0)) })
                        MediaFrame.SHADOW -> canvas.drawRoundRect(RectF(rect.left + 2f, rect.top + 3f, rect.right + 2f, rect.bottom + 4f), radius, radius,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(40, 0, 0, 0) })
                        else -> Unit
                    }
                    canvas.save()
                    if (radius > 0f) canvas.clipPath(android.graphics.Path().apply { addRoundRect(rect, radius, radius, android.graphics.Path.Direction.CW) })
                    canvas.drawBitmap(bitmap, null, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                    canvas.restore()
                    if (layout.frame == MediaFrame.THIN) canvas.drawRoundRect(rect, radius, radius,
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f; color = android.graphics.Color.argb(80, 31, 30, 29) })
                    canvas.restoreToCount(turnSave)
                    y += drawHeight + (if (layout.frame == MediaFrame.POLAROID) 24f else 14f)
                    if (layout.caption.isNotBlank()) {
                        val captionPaint = Paint(bodyPaint).apply { textSize = bodyPaint.textSize * .82f; color = android.graphics.Color.rgb(110, 105, 96) }
                        wrapPdfText(layout.caption, captionPaint, maxWidth).forEach { line ->
                            if (y + lineHeight > pageHeight - margin) advance()
                            val w = captionPaint.measureText(line)
                            val x = when (layout.align) { MediaAlign.LEFT -> columnLeft(); MediaAlign.RIGHT -> columnLeft() + contentWidth - w; else -> columnLeft() + (contentWidth - w) / 2f }
                            canvas.drawText(line, x, y + captionPaint.textSize, captionPaint)
                            y += captionPaint.textSize + 6f
                        }
                        y += 8f
                    }
                } finally {
                    bitmap.recycle()
                }
            } else {
                val detail = when (attachment.kind) {
                    "voice" -> tr(R.string.pdf_voice_duration, voiceDurationFromExtra(attachment.extra))
                    "sticker" -> attachment.extra.substringBefore("|").ifBlank { tr(R.string.kind_sticker) }
                    "video" -> tr(R.string.pdf_video_unavailable)
                    else -> tr(R.string.pdf_media_unavailable)
                }
                canvas.drawText(detail.take(70), columnLeft(), y + bodyPaint.textSize, bodyPaint)
                y += lineHeight + 10f
            }
        }
        for (segment in InlineMediaAnchors.parse(note.body)) {
            if (segment.divider != null) {
                // 分割线.
                if (y + 24f > pageHeight - margin) advance()
                val dp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = runCatching { android.graphics.Color.parseColor("#" + segment.divider!!.colorHex.removePrefix("#")) }.getOrDefault(android.graphics.Color.GRAY)
                    strokeWidth = 1.2f
                }
                canvas.drawLine(columnLeft(), y + 12f, columnLeft() + contentWidth, y + 12f, dp)
                y += 24f
                snapToRows()
            } else if (segment.anchorId == null) {
                drawTextChunk(segment.text.orEmpty(), segment.start)
            } else {
                val attachment = anchored[segment.anchorId]
                if (attachment == null) drawTextChunk(segment.token.orEmpty())
                else {
                    drawMedia(attachment)
                    rendered += attachment.id
                    snapToRows()
                }
            }
        }
        attachments.filter { attachment ->
            val anchor = InlineMediaAnchors.anchorIdFromExtra(attachment.extra)
            anchor == null || anchor !in InlineMediaAnchors.parse(note.body).mapNotNull { it.anchorId }.toSet()
        }.forEachIndexed { index, attachment ->
            if (attachment.id !in rendered) {
                if (y + 42f > pageHeight - margin) advance()
                canvas.drawText(tr(R.string.pdf_attachment_n, index + 1), columnLeft(), y + mediaPaint.textSize, mediaPaint)
                y += 4f
                drawMedia(attachment)
            }
        }
        closePiece()
        drawStickersOnPage(last = true)
        pdf.finishPage(page)
        pageOpen = false
        if (destination != null) {
            context.contentResolver.openOutputStream(destination)?.use { pdf.writeTo(it) }
                ?: error(tr(R.string.pdf_create_failed))
        }
        return y
    } catch (e: FirstPageComplete) {
        // First page only: finish page 1 here, exactly once, and write just that page.
        closePiece()
        drawStickersOnPage(last = true)
        pdf.finishPage(page)
        pageOpen = false
        if (destination != null) {
            context.contentResolver.openOutputStream(destination)?.use { pdf.writeTo(it) }
                ?: error(tr(R.string.pdf_create_failed))
        }
        return y
    } finally {
        if (pageOpen) pdf.finishPage(page)
        pdf.close()
        paperRaster?.release()
    }
}

private fun attachmentLabel(attachment: Attachment): String = when (com.zilo1002.cangxia.data.MediaKinds.effectiveKind(attachment.kind, attachment.path)) {
    "photo" -> tr(R.string.kind_photo)
    "gif" -> tr(R.string.kind_gif)
    "drawing" -> tr(R.string.kind_drawing)
    "video" -> tr(R.string.kind_video)
    "voice" -> tr(R.string.kind_voice)
    "sticker" -> tr(R.string.kind_sticker)
    "table" -> tr(R.string.kind_table)
    else -> tr(R.string.kind_media)
}

/** The decoded table of a kind="table" attachment, else null. */
private fun decodeTableAttachment(attachment: Attachment): com.zilo1002.cangxia.data.NoteTableData? =
    if (attachment.kind == "table") {
        com.zilo1002.cangxia.data.NoteTableData.decode(InlineMediaAnchors.semanticExtra(attachment.extra))
    } else null

/** Share-card height for [attachment]: tables size by their grid, other media as before. */
private fun shareCardMediaHeightFor(attachment: Attachment): Float {
    val table = decodeTableAttachment(attachment) ?: return shareCardMediaHeight(attachment.kind)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 30f }
    // Label line (24 + 10) + grid + trailing gap (24), matching drawMedia.
    return 34f + tableRowHeights(table, 880f, paint).sum() + 24f
}

/** Row heights for [table] drawn [width] wide with cell text in [paint]. */
private fun tableRowHeights(
    table: com.zilo1002.cangxia.data.NoteTableData,
    width: Float,
    paint: Paint,
): List<Float> {
    val cols = table.cols.coerceAtLeast(1)
    val colW = width / cols
    val lineH = paint.textSize * 1.25f
    return (0 until table.rows.coerceAtLeast(1)).map { r ->
        var lines = 1
        var c = 0
        while (c < cols) {
            val anchor = table.anchorOf(r, c)
            val cell = if (anchor != null && anchor.first == r && anchor.second == c) table.cellAt(r, c) else null
            if (cell != null && cell.text.isNotEmpty()) {
                val cellW = colW * cell.colSpan.coerceAtLeast(1) - 16f
                lines = maxOf(lines, wrapPdfText(cell.text, paint, cellW.coerceAtLeast(20f)).size)
            }
            c += (cell?.colSpan ?: 1).coerceAtLeast(1)
        }
        maxOf(lineH + 18f, lines * lineH + 18f)
    }
}

/**
 * Draws [rows] of [table] as a grid at ([left], [top]), [width] wide: fill shading,
 * borders in the table's style/width/colour (NONE falls back to a visible line so an
 * empty table still shows), cell text in [paint]. Returns the height drawn.
 */
private fun drawTableRows(
    canvas: android.graphics.Canvas,
    table: com.zilo1002.cangxia.data.NoteTableData,
    left: Float,
    top: Float,
    width: Float,
    ink: Int,
    paint: Paint,
    rows: IntRange,
): Float {
    val cols = table.cols.coerceAtLeast(1)
    val colW = width / cols
    val heights = tableRowHeights(table, width, paint)
    val borderColor = table.borderColorHex?.let {
        runCatching { android.graphics.Color.parseColor(it) }.getOrNull()
    } ?: android.graphics.Color.rgb(153, 153, 153)
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = borderColor
        strokeWidth = (table.borderWidthDp * width / 360f).coerceIn(1f, 8f)
        pathEffect = when (table.borderStyle) {
            com.zilo1002.cangxia.data.TableBorderStyle.DASHED ->
                android.graphics.DashPathEffect(floatArrayOf(14f, 10f), 0f)
            com.zilo1002.cangxia.data.TableBorderStyle.DOTTED ->
                android.graphics.DashPathEffect(floatArrayOf(2f, 9f), 0f)
            else -> null
        }
    }
    val textPaint = Paint(paint).apply { color = ink }
    val lineH = paint.textSize * 1.25f
    var y = top
    for (r in rows) {
        val rowH = heights.getOrElse(r) { lineH + 18f }
        var c = 0
        while (c < cols) {
            val anchor = table.anchorOf(r, c)
            val cell = if (anchor != null && anchor.first == r && anchor.second == c) table.cellAt(r, c) else null
            val span = (cell?.colSpan ?: 1).coerceAtLeast(1)
            val cellLeft = left + c * colW
            val cellRight = left + (c + span) * colW
            val rect = RectF(cellLeft, y, cellRight, y + rowH)
            cell?.fillColorHex?.let { hex ->
                runCatching { android.graphics.Color.parseColor(hex) }.getOrNull()?.let { fill ->
                    canvas.drawRect(rect, Paint().apply { color = fill })
                }
            }
            canvas.drawRect(rect, borderPaint)
            if (table.borderStyle == com.zilo1002.cangxia.data.TableBorderStyle.DOUBLE) {
                canvas.drawRect(RectF(rect.left + 4f, rect.top + 4f, rect.right - 4f, rect.bottom - 4f), borderPaint)
            }
            if (cell != null && cell.text.isNotEmpty()) {
                val lines = wrapPdfText(cell.text, textPaint, (rect.width() - 16f).coerceAtLeast(20f))
                lines.forEachIndexed { i, line ->
                    canvas.drawText(line, rect.left + 8f, y + 9f + textPaint.textSize + i * lineH, textPaint)
                }
            }
            c += span
        }
        y += rowH
    }
    return y - top
}

private fun loadPdfAttachmentBitmap(context: Context, attachment: Attachment): Bitmap? {
    val file = File(context.filesDir, "media/${attachment.path}")
    if (!file.isFile) return null
    if (attachment.kind == "video") {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            if (android.os.Build.VERSION.SDK_INT >= 27) {
                retriever.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 480, 600)
            } else {
                retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { frame ->
                    val scale = minOf(480f / frame.width, 600f / frame.height, 1f)
                    if (scale < 1f) Bitmap.createScaledBitmap(frame, (frame.width * scale).toInt(), (frame.height * scale).toInt(), true).also { frame.recycle() } else frame
                }
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
    if (attachment.kind != "photo" && attachment.kind != "drawing" && attachment.kind != "gif" && !com.zilo1002.cangxia.data.MediaKinds.isGifPath(attachment.path)) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1600) sample *= 2
    return BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
}

private fun wrapPdfText(text: String, paint: Paint, maxWidth: Float): List<String> {
    val result = mutableListOf<String>()
    text.split('\n').forEach { paragraph ->
        if (paragraph.isEmpty()) {
            result += ""
        } else {
            var line = ""
            paragraph.forEach { character ->
                val candidate = line + character
                if (line.isNotEmpty() && paint.measureText(candidate) > maxWidth) {
                    result += line
                    line = character.toString()
                } else line = candidate
            }
            result += line
        }
    }
    return result
}


/** 1.9.4 搜索本篇: a field under the reader's top bar, with 2/5, previous / next and close. */
@Composable
private fun ReaderSearchBar(
    query: String,
    onQuery: (String) -> Unit,
    position: Int,
    count: Int,
    color: Color,
    background: Color? = null,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .border(1.dp, color.copy(alpha = .35f), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            if (query.isEmpty()) ThemeText(tr(R.string.reader_search_hint), color = color.copy(alpha = .5f), fontSize = 15.sp, maxLines = 1, backgroundForOutline = background)
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = color, fontSize = 15.sp),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(color),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onNext() }),
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
        }
        if (query.isNotBlank()) {
            ThemeText(
                text = if (count == 0) tr(R.string.reader_search_none) else "$position/$count",
                color = color.copy(alpha = .7f), backgroundForOutline = background,
                fontSize = 13.sp,
                maxLines = 1,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
        IconButton(onClick = onPrevious, enabled = count > 1) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = tr(R.string.reader_search_previous), tint = color.copy(alpha = if (count > 1) 1f else .35f))
        }
        IconButton(onClick = onNext, enabled = count > 1) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = tr(R.string.reader_search_next), tint = color.copy(alpha = if (count > 1) 1f else .35f))
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Default.Close, contentDescription = tr(R.string.search_close), tint = color)
        }
    }
}

/** 2.3.0 「导出」: PDF (its options sheet and preview follow) or Word. 2.3.1: only these two (no 分享 Word). */
@Composable
private fun ExportChooserDialog(onPdf: () -> Unit, onWord: () -> Unit, onDismiss: () -> Unit, onEpub: () -> Unit = {}, onText: () -> Unit = {}) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { CleanDialogWindow(); ThemeText(tr(R.string.export_menu), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            Column {
                for ((label, action) in EXPORT_CHOICES.map { it to (when (it) { R.string.export_pdf -> onPdf; R.string.export_epub -> onEpub; R.string.export_txt -> onText; else -> onWord }) }) {
                    ThemeText(
                        tr(label), style = MaterialTheme.typography.bodyLarge, backgroundForOutline = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().clickable(onClick = action).padding(vertical = 14.dp, horizontal = 4.dp),
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

/** 2.4.0 阅读设置: 翻页方式 (普通笔记), 左右翻页覆盖效果, 横屏阅读, 记住阅读位置. */
@Composable
private fun ReaderSettingsDialog(
    mode: ReaderFlipMode,
    cover: ReaderFlipCover,
    landscape: Boolean,
    rememberPos: Boolean,
    onMode: (ReaderFlipMode) -> Unit,
    onCover: (ReaderFlipCover) -> Unit,
    onLandscape: (Boolean) -> Unit,
    onRememberPos: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    @Composable
    fun ModeRow(label: String, selected: Boolean, onPick: () -> Unit) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable(onClick = onPick).padding(vertical = 2.dp),
        ) {
            androidx.compose.material3.RadioButton(selected = selected, onClick = onPick)
            Spacer(Modifier.size(6.dp))
            ThemeText(label, style = MaterialTheme.typography.bodyLarge, backgroundForOutline = MaterialTheme.colorScheme.surface)
        }
    }
    @Composable
    fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        ) {
            ThemeText(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { CleanDialogWindow(); ThemeText(tr(R.string.reader_settings_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    ModeRow(tr(R.string.reading_mode_scroll), mode == ReaderFlipMode.SCROLL) { onMode(ReaderFlipMode.SCROLL) }
                    ModeRow(tr(R.string.reading_mode_flip), mode == ReaderFlipMode.FLIP) { onMode(ReaderFlipMode.FLIP) }
                    ModeRow(tr(R.string.reading_mode_volume), mode == ReaderFlipMode.VOLUME) { onMode(ReaderFlipMode.VOLUME) }
                    if (mode == ReaderFlipMode.FLIP) {
                        Spacer(Modifier.height(10.dp))
                        ThemeText(tr(R.string.reading_cover_title), style = MaterialTheme.typography.titleSmall, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        Spacer(Modifier.height(2.dp))
                        ModeRow(tr(R.string.reading_cover_smooth), cover == ReaderFlipCover.SMOOTH) { onCover(ReaderFlipCover.SMOOTH) }
                        ModeRow(tr(R.string.reading_cover_cover), cover == ReaderFlipCover.COVER) { onCover(ReaderFlipCover.COVER) }
                        ModeRow(tr(R.string.reading_cover_none), cover == ReaderFlipCover.NONE) { onCover(ReaderFlipCover.NONE) }
                    }
                    Spacer(Modifier.height(10.dp))
                    SwitchRow(tr(R.string.reader_landscape), landscape, onLandscape)
                    SwitchRow(tr(R.string.reader_remember_position), rememberPos, onRememberPos)
                }
            }
        },
        confirmButton = {},
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { ThemeText(tr(R.string.done), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}

/** 2.4.0 笔记信息: the note's own details — title, times, words, tags, template, paper, mood, media, pin/lock. */
@Composable
private fun NoteInfoDialog(info: com.zilo1002.cangxia.data.NoteInfo, templateName: String?, onDismiss: () -> Unit) {
    @Composable
    fun InfoRow(label: String, value: String) {
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
            ThemeText(label, style = MaterialTheme.typography.labelLarge, color = CangxiaMuted, modifier = Modifier.weight(.38f), backgroundForOutline = MaterialTheme.colorScheme.surface)
            ThemeText(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(.62f), backgroundForOutline = MaterialTheme.colorScheme.surface)
        }
    }
    fun yesNo(b: Boolean): String = tr(if (b) R.string.note_info_yes else R.string.note_info_no)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { CleanDialogWindow(); ThemeText(tr(R.string.note_info), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                InfoRow(tr(R.string.note_info_title), info.title.ifBlank { tr(R.string.untitled_short) })
                InfoRow(tr(R.string.created_at, ""), formatDateTimeSeconds(info.createdAt))
                InfoRow(tr(R.string.modified_at, ""), formatDateTimeSeconds(info.updatedAt))
                InfoRow(tr(R.string.word_count, info.wordCount), "")
                InfoRow(tr(R.string.note_info_tags), if (info.tags.isEmpty()) "-" else info.tags.joinToString(" ") { "#$it" })
                val tpl = templateName?.takeIf { it.isNotEmpty() } ?: info.templateId.takeIf { it.isNotEmpty() }
                if (tpl != null) InfoRow(tr(R.string.note_info_template), tpl)
                if (info.foldPaperSize.isNotEmpty()) InfoRow(tr(R.string.note_info_paper), info.foldPaperSize)
                val mood = moodEmoji(info.mood)
                if (mood.isNotEmpty()) InfoRow(tr(R.string.note_info_mood), mood)
                val kindLabels = listOf(
                    "photo" to R.string.kind_photo,
                    "gif" to R.string.kind_gif,
                    "video" to R.string.kind_video,
                    "voice" to R.string.kind_voice,
                    "drawing" to R.string.kind_drawing,
                    "sticker" to R.string.kind_sticker,
                )
                val parts = kindLabels.mapNotNull { (k, res) -> info.counts[k]?.takeIf { it > 0 }?.let { "${tr(res)} $it" } }
                InfoRow(tr(R.string.note_info_attachments), if (parts.isEmpty()) "-" else parts.joinToString(" · "))
                InfoRow(tr(R.string.note_info_pinned), yesNo(info.pinned))
                InfoRow(tr(R.string.note_info_locked), yesNo(info.locked))
            }
        },
        confirmButton = {},
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { ThemeText(tr(R.string.done), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
    )
}


private data class PendingNoteReminder(val noteId: Long, val title: String, val atMillis: Long, val mode: String)

private fun chooseNoteReminder(context: Context, noteId: Long, title: String, mode: String, onTimePicked: (Long) -> Unit) {
    val now = java.util.Calendar.getInstance()
    android.app.DatePickerDialog(context, { _, year, month, day ->
        android.app.TimePickerDialog(context, { _, hour, minute ->
            val at = java.util.Calendar.getInstance().apply { set(year, month, day, hour, minute, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis
            if (at > System.currentTimeMillis()) onTimePicked(at)
            else android.widget.Toast.makeText(context, tr(R.string.note_reminder_future), android.widget.Toast.LENGTH_LONG).show()
        }, now.get(java.util.Calendar.HOUR_OF_DAY), now.get(java.util.Calendar.MINUTE), true).show()
    }, now.get(java.util.Calendar.YEAR), now.get(java.util.Calendar.MONTH), now.get(java.util.Calendar.DAY_OF_MONTH)).show()
}

internal data class ReaderWrapMedia(
    val segmentIndex: Int,
    val attachment: com.zilo1002.cangxia.data.Attachment,
    val fraction: Float,
    val gapDp: Int,
    val onRight: Boolean,
    val layout: MediaLayout,
    val kind: com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind =
        com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BESIDE,
)
