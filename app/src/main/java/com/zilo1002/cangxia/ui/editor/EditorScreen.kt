package com.zilo1002.cangxia.ui.editor

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText

import com.zilo1002.cangxia.data.LineAlign
import com.zilo1002.cangxia.data.ParaStyle
import com.zilo1002.cangxia.ui.editor.features.DividerPickerSheet
import com.zilo1002.cangxia.ui.editor.features.EditorDividerBlock
import com.zilo1002.cangxia.ui.editor.features.ParaTextField
import com.zilo1002.cangxia.ui.editor.features.WrapTextField
import com.zilo1002.cangxia.ui.editor.features.WrapExclusion
import com.zilo1002.cangxia.ui.editor.features.DEFAULT_PAPER_SIZE
import androidx.compose.foundation.layout.offset
import com.zilo1002.cangxia.ui.editor.features.formattedTransformation
import com.zilo1002.cangxia.data.PastedAlignment
import com.zilo1002.cangxia.ui.editor.features.textAlignOf
import com.zilo1002.cangxia.ui.editor.features.closeMediaToolbarOnOutsideTouch
import com.zilo1002.cangxia.ui.editor.features.windowBoundsOrNull
import com.zilo1002.cangxia.ui.photo.EdgeToEdgeWhile
import com.zilo1002.cangxia.ui.photo.FULL_SCREEN_MAX_PX
import com.zilo1002.cangxia.ui.photo.FullPhotoBackdrop
import com.zilo1002.cangxia.ui.photo.hasPhotoBackground
import com.zilo1002.cangxia.ui.photo.photoPalette
import com.zilo1002.cangxia.ui.photo.rememberPhotoBackdrop
import com.zilo1002.cangxia.ui.photo.rememberPhotoScrimPercent
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.graphics.Brush
import com.zilo1002.cangxia.util.tr

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.SideEffect
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.ui.CangxiaViewModel
import com.zilo1002.cangxia.ui.draftKey
import com.zilo1002.cangxia.ui.draftToRestore
import com.zilo1002.cangxia.ui.editor.features.BackgroundPickerSheet
import com.zilo1002.cangxia.ui.editor.NoteBackgroundPickerSheet
import com.zilo1002.cangxia.ui.editor.features.BulletPickerSheet
import com.zilo1002.cangxia.ui.editor.features.nextBulletForLine
import com.zilo1002.cangxia.ui.editor.features.numberedLineMarker
import com.zilo1002.cangxia.ui.editor.features.DrawingPad
import com.zilo1002.cangxia.ui.editor.features.FoldPanel
import com.zilo1002.cangxia.ui.editor.features.PlantBorderDecoration
import com.zilo1002.cangxia.ui.editor.features.PaperPatternDecoration
import com.zilo1002.cangxia.ui.editor.features.paperRuling
import com.zilo1002.cangxia.ui.paper.paperRowsBlock
import com.zilo1002.cangxia.ui.editor.features.FontPanel
import com.zilo1002.cangxia.ui.editor.features.MoodPickerSheet
import com.zilo1002.cangxia.ui.editor.features.TagEditor
import com.zilo1002.cangxia.ui.editor.features.VoiceRecorderSheet
import com.zilo1002.cangxia.ui.editor.features.MediaBleedBounds
import com.zilo1002.cangxia.ui.editor.features.ProvideMediaBleed
import com.zilo1002.cangxia.ui.editor.features.mediaBleedHost
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.ui.editor.features.bulletForLine
import com.zilo1002.cangxia.ui.editor.features.rememberFontFamily
import com.zilo1002.cangxia.ui.editor.features.moodEmoji
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaEyeProtectBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaNoteInk
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.isChristmasB
import com.zilo1002.cangxia.ui.theme.isSunsetPostbox
import com.zilo1002.cangxia.ui.theme.isLighthouseLetter
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.util.formatDate
import com.zilo1002.cangxia.util.applyClockTime
import kotlinx.coroutines.Dispatchers
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.zilo1002.cangxia.data.EditHistory
import com.zilo1002.cangxia.data.PlacedSticker
import com.zilo1002.cangxia.data.StickerLayer
import com.zilo1002.cangxia.ui.editor.features.EmojiPanel
import com.zilo1002.cangxia.ui.editor.features.StickerArt
import com.zilo1002.cangxia.ui.editor.features.StickerDragGhost
import com.zilo1002.cangxia.ui.editor.features.StickerDragState
import com.zilo1002.cangxia.ui.editor.features.StickerHitArea
import com.zilo1002.cangxia.ui.editor.features.StickerLayerView
import com.zilo1002.cangxia.ui.editor.features.StickerPanel
import com.zilo1002.cangxia.ui.editor.features.newSticker
import kotlinx.coroutines.launch
import java.util.UUID
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.withContext

/** 1.8.9 上一步 / 下一步: what one undo step restores. */
private data class EditorSnapshot(
    val text: String,
    val selection: TextRange,
    val attachments: List<EditorAttachment>,
    val stickers: List<PlacedSticker>,
    val paraStyle: String,
    val textAlign: String,
    /** 2.2.0 换模板: the template and the look it set, so 上一步 takes a template change back. */
    val look: TemplateLook = TemplateLook(),
)

/** 2.2.0: what choosing a template sets on a letter (its body is never touched). */
internal data class TemplateLook(val templateId: String = "", val backgroundKey: String = "", val fontFamily: String = "", val fontColorHex: String = "")

/** Only the cursor moved: not a step of its own. */
private fun sameEditorContent(a: EditorSnapshot, b: EditorSnapshot): Boolean =
    a.text == b.text && a.attachments == b.attachments && a.stickers == b.stickers &&
        a.paraStyle == b.paraStyle && a.textAlign == b.textAlign && a.look == b.look

/**
 * Rich editor (milestone 2).
 * Title optional, body required. Rich drafts auto-save locally while typing,
 * including styling and attachment placement. Saving goes to preview as the LAST step — never
 * straight back to home. Editing never changes createdAt.
 *
 * Background precedence: an explicitly chosen background (any key other
 * than "paper") wins over eye protection; eye protection only recolors
 * the default paper background.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    noteId: Long?,
    viewModel: CangxiaViewModel,
    /** Saved letter id + the editor's scroll offset (px), so the reader opens where writing left off. */
    onSaved: (Long, Int) -> Unit,
    /** The reader's scroll offset (px) when editing was opened from it; null = start at the top. */
    initialScrollPx: Int? = null,
    onBack: () -> Unit,
    /** 1.9.1: the letter was emptied and deleted for good on leaving. */
    onDeleted: () -> Unit = onBack,
    /** 2.0.1: "checklist" starts a new letter as a to-do list (its first line a ○ item); 2.2.0: a template id ("09") starts a letter from that template. */
    template: String = "",
    /** 2.2.0 换模板: opens the template market to pick a template for this letter. */
    onChangeTemplate: (() -> Unit)? = null,
    /** 2.2.0: the template picked in the market ("none" = back to plain paper), or null. */
    pickedTemplate: String? = null,
    onPickedTemplateUsed: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // One token per editor session (kept across rotation / process death): every 新建 opens blank.
    val newSession = rememberSaveable { UUID.randomUUID().toString().replace("-", "").take(16) }
    val key = draftKey(noteId, newSession)
    val eyeProtection by viewModel.eyeProtection.collectAsState()
    val savedNotes by viewModel.notes.collectAsState()
    val existingTags = remember(savedNotes) { savedNotes.flatMap { com.zilo1002.cangxia.data.TagText.split(it.tags) }.distinct().sorted() }
    // 2.5.5.8 编辑页切换邮仓: the same warehouse list the home drawer reads, so a warehouse created
    // here appears in the home left menu as soon as it exists.
    val warehouses by viewModel.warehouses.collectAsState()
    val selectedWarehouse by viewModel.selectedWarehouse.collectAsState()

    var title by remember { mutableStateOf("") }
    var bodyState by remember { mutableStateOf(TextFieldValue("")) }
    // 2.2.9 笔记连线密码: the lock of a letter not yet opened with its pattern in this run ("" = open).
    var lockGateHash by remember { mutableStateOf("") }
    // 2.3.0: an unlocked letter stays open while its editor is showing (see NoteLock.hold).
    androidx.compose.runtime.DisposableEffect(noteId) {
        val id = noteId ?: -1L
        com.zilo1002.cangxia.data.NoteLock.hold(id)
        onDispose { com.zilo1002.cangxia.data.NoteLock.release(id) }
    }
    var lockGateTitle by remember { mutableStateOf("") }
    // 1.5.7: no envelope is chosen when writing. The stored style is kept untouched for old notes;
    // the stack view derives every envelope from the note's own paper colour instead.
    var envelopeStyle by remember { mutableStateOf("plain") }
    var envelopeColorHex by remember { mutableStateOf("#FFFFFF") }
    var envelopeBackgroundPath by remember { mutableStateOf("") }
    var envelopeCropX by remember { mutableStateOf(0.5f) }
    var envelopeCropY by remember { mutableStateOf(0.5f) }
    var envelopePatternKey by remember { mutableStateOf("none") }
    var createdAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var timestampEdited by remember { mutableStateOf(false) }
    var showCreatedDatePicker by remember { mutableStateOf(false) }
    var showCreatedTimeDialog by remember { mutableStateOf(false) }
    var timeInput by remember { mutableStateOf("") }
    var timeInputError by remember { mutableStateOf(false) }
    // 2.5.5.8: the date just picked waits here until the time dialog confirms; cancelling the
    // time dialog discards it instead of quietly writing the date.
    var pendingCreatedAt by remember { mutableStateOf<Long?>(null) }
    // 2.5.5.8 编辑页切换邮仓: this letter's warehouse (null until loaded; a new letter starts at the
    // home-selected warehouse and carries it into the draft like the other rich fields).
    var noteWarehouseId by remember { mutableStateOf<Long?>(null) }
    var showWarehousePicker by remember { mutableStateOf(false) }
    val localZone = remember { ZoneId.systemDefault() }
    var loaded by remember { mutableStateOf(false) }
    // 1.6.2: the title and body also live in saved instance state, so a configuration change (fold/unfold,
    // rotation, window resize) can't drop text typed in the moments before the debounced draft auto-save.
    // After the draft reloads, these win. Very long bodies rely on the draft alone (saved-state size limit).
    var instanceTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var instanceBody by rememberSaveable { mutableStateOf<String?>(null) }
    var instanceCursor by rememberSaveable { mutableStateOf(-1) }
    var draftSaved by remember { mutableStateOf(false) }
    var showBodyError by remember { mutableStateOf(false) }
    var showDraftPreview by remember { mutableStateOf(false) }
    // Once saving starts, auto-save stops, so a late draft write can never outlive the saved letter.
    var saving by remember { mutableStateOf(false) }
    // 2.5.2.8 上班猫奶油粉: 保存喷发只在保存瞬间播一次（爱心/星星/爪印），播完自动关。
    var deskSaveBurst by remember { mutableStateOf(false) }
    // The letter column's scroll, seeded with the reader's offset when editing was opened from
    // the reader so the switch lands on the same passage instead of jumping back to the top.
    // Declared here (not beside the column) so save() can hand the offset back to the reader.
    val editorScroll = rememberScrollState(initialScrollPx?.coerceAtLeast(0) ?: 0)
    // The seed alone is not enough: the body loads async, and the first (near-empty) layout
    // clamps the scroll value to that short content's range. Once loaded, wait until the column
    // is tall enough to hold the carried offset, then settle on it; a letter shorter than the
    // offset simply lands at its end. One-shot per editor entry.
    LaunchedEffect(loaded, initialScrollPx) {
        val target = initialScrollPx ?: return@LaunchedEffect
        if (!loaded || target <= 0) return@LaunchedEffect
        val reached = kotlinx.coroutines.withTimeoutOrNull(1_500) {
            // maxValue starts at Int.MAX_VALUE before the first layout; that sentinel must not
            // count as "tall enough" or the settle fires before the loaded column exists.
            snapshotFlow { editorScroll.maxValue }.first { it >= target && it != Int.MAX_VALUE }
            true
        }
        if (reached == true) editorScroll.scrollTo(target)
        else if (editorScroll.maxValue > 0) editorScroll.scrollTo(minOf(target, editorScroll.maxValue))
    }

    var mood by remember { mutableStateOf("") }
    // 2.5.1.1 照片定位/天气: the note's one place (first filled wins) and its cached weather word.
    var noteLat by remember { mutableStateOf(0.0) }
    var noteLng by remember { mutableStateOf(0.0) }
    var notePlaceName by remember { mutableStateOf("") }
    var noteWeatherText by remember { mutableStateOf("") }
    var noteWeatherTemp by remember { mutableStateOf(0.0) }
    val pendingPlaceAsks = remember { mutableStateListOf<com.zilo1002.cangxia.data.PhotoLocation>() }
    var tags by remember { mutableStateOf<List<String>>(emptyList()) }
    var showTags by remember { mutableStateOf(false) }
    var backgroundKey by remember { mutableStateOf("paper") }
    var fontFamily by remember { mutableStateOf("default") }
    var fontSizeSp by remember { mutableStateOf(18f) }
    var fontColorHex by remember { mutableStateOf("#1F1E1D") }
    var textAlign by remember { mutableStateOf("left") }
    // 1.8.6: 首行缩进 / 段落背景 / 字体高亮 (see ParaStyle) and the divider whose delete button shows.
    var paraStyle by remember { mutableStateOf("") }
    var selectedDivider by remember { mutableStateOf<Int?>(null) }
    // 1.6.8: 取消标题 — a letter without a title hides the title field (an empty title is stored as before).
    var showTitle by remember { mutableStateOf(true) }
    // 2.2.0 模板市集: the template this letter is laid out with ("" = plain letter).
    var templateId by remember { mutableStateOf("") }
    var fold by remember { mutableStateOf("none") }
    // New letters default to 原版输出; a letter being edited keeps its own size (loaded below).
    var foldPaperSize by remember { mutableStateOf(DEFAULT_PAPER_SIZE) }
    val attachments = remember { mutableStateListOf<EditorAttachment>() }
    // 1.6.7: which inserted picture / video shows the floating toolbar, and where each one is on screen.
    var selectedMedia by remember { mutableStateOf<String?>(null) }
    val mediaCoordinates = remember { mutableMapOf<String, androidx.compose.ui.layout.LayoutCoordinates>() }
    // Measured wrap media/table heights + row widths (px) so the beside chunk fits
    // the media height instead of running below it leaving a blank gap.
    val wrapMediaHeights = remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }
    val wrapRowWidths = remember { androidx.compose.runtime.mutableStateMapOf<String, Int>() }
    var sheet by remember { mutableStateOf<String?>(null) }
    // 1.8.9 贴纸层: stickers floating over the letter (emoji dragged out of 表情, pictures from 贴纸).
    var stickers by remember { mutableStateOf<List<PlacedSticker>>(emptyList()) }
    var selectedSticker by remember { mutableStateOf<String?>(null) }
    val stickerHit = remember { StickerHitArea() }
    val stickerDrag = remember { StickerDragState() }
    // 1.8.9: 表情 / 贴纸 are panels docked in place of the toolbar (so an emoji can be dragged onto the letter).
    var panel by remember { mutableStateOf<String?>(null) }
    // [0] screen root, [1] the letter's body box, [2] the visible scroll area.
    val layoutRefs = remember { arrayOfNulls<LayoutCoordinates>(3) }
    // Unsaved media removed while editing: deleted for good only once the letter is saved (so 上一步 can bring it back).
    val discardedFiles = remember { mutableListOf<String>() }
    // 2.0.8: background pictures and drawn stickers made in this session; any the letter does not keep are deleted
    // when it is saved or discarded.
    val sessionFiles = remember { mutableSetOf<String>() }
    var drawMode by remember { mutableStateOf("sticker") }
    // 2.5.7.5: the sticker being doodled on (double-tap a 表情/贴纸 to draw over it).
    var doodleSticker by remember { mutableStateOf<PlacedSticker?>(null) }
    // Floating 表格工具 bar under the selected table: acts on the tapped table,
    // selection kept per table anchor so grid and sheet always agree.
    var activeTableKey by remember { mutableStateOf<String?>(null) }
    val tableSelections = remember { androidx.compose.runtime.mutableStateMapOf<String, com.zilo1002.cangxia.ui.editor.features.TableCellRange>() }
    var tableToolsOpen by remember { mutableStateOf(false) }
    var tableEditing by remember { mutableStateOf(false) }
    val envelopeImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val copied = withContext(Dispatchers.IO) { MediaFiles.copyUri(context, uri) }
            if (copied != null) {
                sessionFiles += copied
                envelopeBackgroundPath = copied
                backgroundKey = "photo"
                envelopeCropX = 0.5f
                envelopeCropY = 0.5f
            } else Toast.makeText(context, tr(R.string.image_unreadable), Toast.LENGTH_SHORT).show()
        }
    }

    // 1.9.1: what the letter looked like when opened (before any draft), to ask about unsaved changes on leaving.
    fun editorSignature(): String = listOf(
        title.trim(), bodyState.text, envelopeStyle, envelopeColorHex, envelopeBackgroundPath, envelopeCropX, envelopeCropY,
        envelopePatternKey, mood, tags.joinToString(","), backgroundKey, fontFamily, fontSizeSp, fontColorHex, textAlign,
        paraStyle, fold, foldPaperSize, if (timestampEdited) createdAt else 0L, noteWarehouseId ?: -2L, StickerLayer.encode(stickers), templateId, noteLat, noteLng, notePlaceName, noteWeatherText, noteWeatherTemp,
        attachments.joinToString("|") { "${it.kind}#${it.path}#${it.extra}#${it.stickerEmoji}#${it.anchorId}#${it.layout.encode()}#${it.scale},${it.rotation},${it.offsetX},${it.offsetY}" },
    ).joinToString("\u0001")
    var baselineSignature by remember { mutableStateOf<String?>(null) }
    // Load the letter being edited, or a locally auto-saved draft if one
    // exists (a draft wins for the newest edits). Rich draft fields and
    // attachment placement are restored from richJson; saved media files
    // remain referenced from the existing note rows.
    LaunchedEffect(noteId) {
        // A new letter never inherits text from an earlier 新建: leftover drafts of other new-letter sessions
        // (and 1.5.x's shared "new" draft) are cleared; only this session's own draft can come back.
        if (noteId == null || noteId <= 0) viewModel.deleteStaleNewDrafts(keep = key)
        if (noteId == null || noteId <= 0) noteWarehouseId = viewModel.selectedWarehouse.value
        val draft = draftToRestore(key, viewModel.loadDraft(key))
        if (noteId != null && noteId > 0) {
            val (note, savedAttachments) = viewModel.loadNoteWithAttachments(noteId)
            note?.let {
                if (!com.zilo1002.cangxia.data.NoteLock.isOpen(it)) { lockGateHash = it.lockHash; lockGateTitle = it.title }
                createdAt = it.createdAt
                noteWarehouseId = it.warehouseId
                timestampEdited = false
                mood = it.mood
                tags = parseTags(it.tags)
                backgroundKey = com.zilo1002.cangxia.data.PaperWriting.resolveKey(it.backgroundKey)
                fontFamily = it.fontFamily
                fontSizeSp = it.fontSizeSp
                fontColorHex = it.fontColorHex
                textAlign = it.textAlign
                paraStyle = it.paraStyle
                stickers = StickerLayer.parse(it.stickers)
                templateId = it.templateId
                noteLat = it.locationLat; noteLng = it.locationLng; notePlaceName = it.locationName
                noteWeatherText = it.weatherText; noteWeatherTemp = it.weatherTempC
                fold = it.fold
                foldPaperSize = it.foldPaperSize
                envelopeColorHex = it.envelopeColorHex
                envelopeBackgroundPath = it.envelopeBackgroundPath
                envelopeCropX = it.envelopeCropX
                envelopeCropY = it.envelopeCropY
                envelopePatternKey = it.envelopePatternKey
                attachments.clear()
                attachments.addAll(savedAttachments.map(EditorAttachment::fromAttachment))
                if (draft == null) {
                    title = it.title
                    // 2.2.9 自动编号: lists the old numbering typed become live lists (only the space after a marker changes).
                    bodyState = TextFieldValue(com.zilo1002.cangxia.data.NumberedLists.migrate(it.body))
                    envelopeStyle = it.envelopeStyle
                }
            }
        }
        // 2.0.1 清单: a fresh checklist opens on its first ○ item (unchanged, so leaving it blank still discards it).
        val freshChecklist = template == CHECKLIST_TEMPLATE && (noteId == null || noteId <= 0) && draft == null && instanceBody == null
        if (freshChecklist) bodyState = TextFieldValue(CHECKLIST_START, TextRange(CHECKLIST_START.length))
        // 2.2.0 模板市集: a new letter from a template opens with the template's look and its field lines.
        val freshTemplate = if ((noteId == null || noteId <= 0) && draft == null && instanceBody == null && template != CHECKLIST_TEMPLATE && template.isNotEmpty()) {
            withContext(Dispatchers.IO) { com.zilo1002.cangxia.ui.templates.TemplateCatalog.get(context, template) }
        } else null
        if (freshTemplate != null) {
            templateId = freshTemplate.id
            backgroundKey = freshTemplate.background
            fontFamily = freshTemplate.fontFamily
            fontColorHex = freshTemplate.textColor
            val lang = com.zilo1002.cangxia.data.templates.templateLanguage(context.resources.configuration.locales[0])
            val start = freshTemplate.skeleton(lang)
            val firstLineEnd = start.indexOf('\n').let { if (it < 0) start.length else it }
            bodyState = TextFieldValue(start, TextRange(firstLineEnd))
            com.zilo1002.cangxia.ui.templates.TemplateMarketPrefs.markUsed(context, freshTemplate.id)
        }
        if (baselineSignature == null) baselineSignature = editorSignature()
        if (draft != null) {
            title = draft.title
            bodyState = TextFieldValue(com.zilo1002.cangxia.data.NumberedLists.migrate(draft.body))
            envelopeStyle = draft.envelopeStyle
            runCatching {
                val rich = JSONObject(draft.richJson)
                mood = rich.optString("mood", mood)
                tags = parseTags(rich.optString("tags", tags.joinToString(",")))
                backgroundKey = com.zilo1002.cangxia.data.PaperWriting.resolveKey(rich.optString("backgroundKey", backgroundKey))
                fontFamily = rich.optString("fontFamily", fontFamily)
                fontSizeSp = rich.optDouble("fontSizeSp", fontSizeSp.toDouble()).toFloat()
                fontColorHex = rich.optString("fontColorHex", fontColorHex)
                textAlign = rich.optString("textAlign", textAlign)
                paraStyle = rich.optString("paraStyle", paraStyle)
                if (rich.has("stickers")) stickers = StickerLayer.parse(rich.optString("stickers"))
                templateId = rich.optString("templateId", templateId)
                fold = rich.optString("fold", fold)
                foldPaperSize = rich.optString("foldPaperSize", foldPaperSize)
                envelopeColorHex = rich.optString("envelopeColorHex", envelopeColorHex)
                envelopeBackgroundPath = rich.optString("envelopeBackgroundPath", envelopeBackgroundPath)
                createdAt = rich.optLong("createdAt", createdAt)
                if (rich.has("warehouseId")) { val w = rich.optLong("warehouseId", -1L); if (w >= 0L) noteWarehouseId = w }
                timestampEdited = rich.optBoolean("timestampEdited", false)
                envelopeCropX = rich.optDouble("envelopeCropX", envelopeCropX.toDouble()).toFloat().coerceIn(0f, 1f)
                envelopeCropY = rich.optDouble("envelopeCropY", envelopeCropY.toDouble()).toFloat().coerceIn(0f, 1f)
                envelopePatternKey = rich.optString("envelopePatternKey", envelopePatternKey)
                if (rich.has("locationLat") || rich.has("locationName")) {
                    noteLat = rich.optDouble("locationLat", noteLat); noteLng = rich.optDouble("locationLng", noteLng); notePlaceName = rich.optString("locationName", notePlaceName)
                    noteWeatherText = rich.optString("weatherText", noteWeatherText); noteWeatherTemp = rich.optDouble("weatherTempC", noteWeatherTemp)
                }
                val savedAttachments = if (noteId != null && noteId > 0) viewModel.loadNoteWithAttachments(noteId).second else emptyList()
                val entries = rich.optJSONArray("attachments") ?: JSONArray()
                attachments.clear()
                for (i in 0 until entries.length()) {
                    val entry = entries.getJSONObject(i)
                    val item = EditorAttachment(
                        kind = entry.optString("kind"), path = entry.optString("path"),
                        extra = entry.optString("extra"), stickerEmoji = entry.optString("stickerEmoji"),
                        anchorId = entry.optString("anchorId").takeIf { it.isNotBlank() },
                        scale = entry.optDouble("scale", 1.0).toFloat(),
                        rotation = entry.optDouble("rotation", 0.0).toFloat(),
                        offsetX = entry.optDouble("offsetX", 0.0).toFloat(),
                        offsetY = entry.optDouble("offsetY", 0.0).toFloat(),
                        layout = com.zilo1002.cangxia.data.MediaLayout.parse(entry.optString("layout")),
                        saved = savedAttachments.firstOrNull { saved -> saved.kind == entry.optString("kind") && saved.path == entry.optString("path") && (saved.kind != "sticker" || saved.extra.substringBefore("|") == entry.optString("stickerEmoji")) },
                    )
                    attachments.add(item)
                }
            }
        }
        instanceTitle?.let { title = it }
        instanceBody?.let { body -> bodyState = TextFieldValue(body, TextRange(instanceCursor.coerceIn(0, body.length))) }
        showTitle = title.isNotBlank() || bodyState.text.isEmpty() || freshChecklist || templateId.isNotEmpty()
        loaded = true
    }
    // 1.6.8: lines aligned on their own keep their alignment while lines are added or removed above them.
    val alignTrackedText = remember { arrayOfNulls<String>(1) }
    /** Keeps per-line alignment / paragraph choices and character marks with their text across one edit. */
    fun remapStyles(previous: String, now: String) {
        run {
            var spec = LineAlign.parse(textAlign)
            if (spec.lines.isNotEmpty()) spec = spec.remapped(previous, now)
            // Pasted several lines: keep each line's alignment from where it was copied (quote left, author right).
            val inserted = PastedAlignment.insertedText(previous, now)
            if (inserted.length >= 2 && inserted.contains('\n')) {
                clipboardWithHtml(context)?.let { (plain, html) -> spec = PastedAlignment.apply(spec, previous, now, plain, html) }
            }
            val encoded = spec.encode()
            if (encoded != textAlign) textAlign = encoded
            // 1.8.6: indent / background choices stay on their lines, highlights on their characters.
            if (paraStyle.isNotEmpty()) {
                val para = ParaStyle.parse(paraStyle).remapped(previous, now).encode()
                if (para != paraStyle) paraStyle = para
            }
        }
    }
    LaunchedEffect(bodyState.text, loaded) {
        val now = bodyState.text
        if (!loaded) { alignTrackedText[0] = null; return@LaunchedEffect }
        val previous = alignTrackedText[0]
        alignTrackedText[0] = now
        if (previous != null && previous != now) remapStyles(previous, now)
    }

    /**
     * 2.2.9 自动编号: after an edit ([before] → [value]) every numbered paragraph shows its place in its list. Each
     * number change is applied as its own small edit, so alignment, paragraph choices, marks and the cursor stay put.
     */
    fun renumbered(value: TextFieldValue, before: String): TextFieldValue {
        val edits = com.zilo1002.cangxia.data.NumberedLists.edits(value.text)
        if (edits.isEmpty() || !loaded) return value
        val tracked = alignTrackedText[0]
        if (tracked != null && tracked != value.text) remapStyles(tracked, value.text) else if (tracked == null && before != value.text) remapStyles(before, value.text)
        var text = value.text
        var selStart = value.selection.start
        var selEnd = value.selection.end
        for (e in edits) {
            val next = text.substring(0, e.start) + e.text + text.substring(e.end)
            remapStyles(text, next)
            val d = e.text.length - (e.end - e.start)
            fun shift(o: Int) = when { o >= e.end -> o + d; o > e.start -> e.start + minOf(o - e.start, e.text.length); else -> o }
            selStart = shift(selStart); selEnd = shift(selEnd)
            text = next
        }
        alignTrackedText[0] = text
        return TextFieldValue(text, TextRange(selStart.coerceIn(0, text.length), selEnd.coerceIn(0, text.length)))
    }
    SideEffect {
        if (loaded) {
            instanceTitle = title
            instanceBody = bodyState.text.takeIf { it.length <= EDITOR_INSTANCE_TEXT_MAX_CHARS }
            instanceCursor = bodyState.selection.end
        }
    }

    // Rich local draft auto-save, including metadata and media placement.
    // 1.8.1: copied only when the attachments change, not on every recomposition.
    val attachmentSnapshot = remember { derivedStateOf { attachments.toList() } }.value
    LaunchedEffect(title, bodyState.text, envelopeStyle, envelopeColorHex, envelopeBackgroundPath, envelopeCropX, envelopeCropY, envelopePatternKey, mood, tags, backgroundKey, fontFamily, fontSizeSp, fontColorHex, textAlign, paraStyle, fold, foldPaperSize, createdAt, timestampEdited, noteWarehouseId, attachmentSnapshot, stickers, templateId, noteLat, noteLng, notePlaceName, noteWeatherText, noteWeatherTemp) {
        if (!loaded || saving) return@LaunchedEffect
        delay(600)
        if (saving) return@LaunchedEffect
        if (title.isNotBlank() || bodyState.text.isNotBlank() || attachmentSnapshot.isNotEmpty() || stickers.isNotEmpty() || timestampEdited) {
            val rich = JSONObject()
                .put("mood", mood).put("tags", tags.joinToString(","))
                .put("backgroundKey", backgroundKey).put("fontFamily", fontFamily)
                .put("fontSizeSp", fontSizeSp).put("fontColorHex", fontColorHex)
                .put("textAlign", textAlign).put("paraStyle", paraStyle).put("fold", fold).put("foldPaperSize", foldPaperSize).put("envelopeColorHex", envelopeColorHex).put("envelopeBackgroundPath", envelopeBackgroundPath)
                .put("envelopeCropX", envelopeCropX).put("envelopeCropY", envelopeCropY)
                .put("envelopePatternKey", envelopePatternKey)
                .put("createdAt", createdAt).put("timestampEdited", timestampEdited).put("warehouseId", noteWarehouseId ?: -1L)
                .put("stickers", StickerLayer.encode(stickers))
                .put("templateId", templateId)
                .put("locationLat", noteLat).put("locationLng", noteLng).put("locationName", notePlaceName)
                .put("weatherText", noteWeatherText).put("weatherTempC", noteWeatherTemp)
            val attachmentJson = JSONArray()
            attachmentSnapshot.forEach { item ->
                attachmentJson.put(JSONObject().put("kind", item.kind).put("path", item.path)
                    .put("extra", item.extra).put("stickerEmoji", item.stickerEmoji)
                    .put("anchorId", item.anchorId ?: "")
                    .put("scale", item.scale).put("rotation", item.rotation)
                    .put("offsetX", item.offsetX).put("offsetY", item.offsetY)
                    .put("layout", item.layout.encode()))
            }
            rich.put("attachments", attachmentJson)
            viewModel.saveDraft(key, title, bodyState.text, envelopeStyle, rich.toString())
            draftSaved = true
        }
    }

    /** Insert [insert] at the cursor (replacing any selection), cursor after it. */
    fun insertAtCursor(insert: String) {
        val cur = bodyState
        val start = minOf(cur.selection.start, cur.selection.end)
            .coerceIn(0, cur.text.length)
        val end = maxOf(cur.selection.start, cur.selection.end)
            .coerceIn(0, cur.text.length)
        val newText = cur.text.substring(0, start) + insert + cur.text.substring(end)
        bodyState = TextFieldValue(newText, TextRange(start + insert.length))
    }

    /** 2.5.1.1: fill the note's place from [candidate] (first wins) and kick off its weather lookup. */
    fun applyNotePlace(candidate: com.zilo1002.cangxia.data.PhotoLocation) {
        val filled = com.zilo1002.cangxia.data.PhotoLocationStore.firstWins(noteLat, noteLng, notePlaceName, candidate) ?: return
        if (filled.lat == noteLat && filled.lng == noteLng && filled.name == notePlaceName) return
        noteLat = filled.lat; noteLng = filled.lng; notePlaceName = filled.name
        val dateIso = java.time.Instant.ofEpochMilli(createdAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
        scope.launch {
            val weather = withContext(Dispatchers.IO) { com.zilo1002.cangxia.data.NoteWeatherStore.fetchArchive(filled.lat, filled.lng, dateIso) }
            if (weather != null && noteWeatherText.isBlank()) { noteWeatherText = weather.text; noteWeatherTemp = weather.tempC }
        }
    }

    /** 2.5.1.1: a freshly copied photo may carry EXIF place — ask, auto-fill, or skip per the setting. */
    fun offerPhotoPlace(fileName: String) {
        scope.launch {
            val raw = withContext(Dispatchers.IO) { com.zilo1002.cangxia.data.PhotoLocationStore.readExif(context, fileName) } ?: return@launch
            val named = withContext(Dispatchers.IO) {
                val name = com.zilo1002.cangxia.data.PhotoLocationStore.resolvePlaceName(context, raw)
                raw.copy(name = name)
            }
            when (com.zilo1002.cangxia.data.PhotoLocationStore.decide(named, noteLat, noteLng, notePlaceName, com.zilo1002.cangxia.data.PhotoLocationStore.autoFillEnabled(context))) {
                com.zilo1002.cangxia.data.PhotoLocationDecision.FILL -> applyNotePlace(named)
                com.zilo1002.cangxia.data.PhotoLocationDecision.ASK -> pendingPlaceAsks.add(named)
                com.zilo1002.cangxia.data.PhotoLocationDecision.SKIP -> Unit
            }
        }
    }

    /** Place a durable, editable anchor in the body at the current cursor. */
    fun insertInlineAttachment(item: EditorAttachment) {
        var anchorId: String
        do {
            anchorId = UUID.randomUUID().toString().replace("-", "").take(12)
        } while (attachments.any { it.anchorId == anchorId })
        insertAtCursor(InlineMediaAnchors.token(item.kind, anchorId))
        attachments.add(item.copy(anchorId = anchorId))
    }

    /**
     * 2.5.7.5 表格图层: move the table's token among the body segments —
     * -1/+1 swap with the neighbouring segment, -2/+2 go to the very
     * bottom/top of the letter. Segment raw slices partition the body
     * exactly, so reordering them loses nothing.
     */
    fun moveTableLayer(anchorId: String, delta: Int) {
        val body = bodyState.text
        val segments = InlineMediaAnchors.parse(body)
        val from = segments.indexOfFirst { it.anchorId == anchorId }
        if (from < 0) return
        val slices = segments.map { body.substring(it.start, it.endExclusive) }.toMutableList()
        val slice = slices.removeAt(from)
        val to = when (delta) {
            -2 -> 0
            2 -> slices.size
            else -> (from + delta).coerceIn(0, slices.size)
        }
        slices.add(to, slice)
        val text = slices.joinToString("")
        if (text != body) bodyState = TextFieldValue(text, TextRange(bodyState.selection.start.coerceIn(0, text.length)))
    }

    /**
     * Body change handler: plain typing passes through, plus bullet
     * continuation — when the user presses Enter at the end of a bulleted
     * line, the next bullet starts the new line (numbers count up);
     * Enter on a line holding only a bullet removes that bullet.
     */
    fun onBodyChange(newValue: TextFieldValue) {
        val old = bodyState
        var value = newValue
        // 2.0.3: ☐ / ○ are ticked by the field's own touch handling (ParaTextField onToggleChoice), not by where the cursor lands.
        if (newValue.text.length == old.text.length + 1) {
            val cursor = newValue.selection.start
            if (cursor in 1..newValue.text.length && newValue.text[cursor - 1] == '\n') {
                val lineStart = if (cursor <= 1) {
                    0
                } else {
                    newValue.text.lastIndexOf('\n', startIndex = cursor - 2)
                        .let { if (it < 0) 0 else it + 1 }
                }
                val line = newValue.text.substring(lineStart, cursor - 1)
                // 2.2.2: the line above tells "i." (Roman) from "i." (the letter after h.).
                val previousLine = if (lineStart >= 1) {
                    val ps = newValue.text.lastIndexOf('\n', startIndex = lineStart - 2).let { if (it < 0) 0 else it + 1 }
                    newValue.text.substring(ps, lineStart - 1)
                } else null
                val next = com.zilo1002.cangxia.data.ChoiceMarks.nextForLine(line) ?: nextBulletForLine(line, previousLine)
                if (next != null) {
                    value = if (next.isEmpty()) {
                        // Empty bullet line: drop the bullet, keep the newline.
                        val text = newValue.text.substring(0, lineStart) +
                            newValue.text.substring(cursor - 1)
                        TextFieldValue(text, TextRange(lineStart + 1))
                    } else {
                        // Hand-typed "1.22" / "7.abc": no separator after the marker, so
                        // NumberedLists would not claim that line and the inserted item would
                        // renumber to 1. Slip a plain space in after the marker (renumbering
                        // turns it into TAG); the typed number stays the list's offset.
                        val marker = numberedLineMarker(line, previousLine)
                        if (marker != null && !marker.hasSeparator) {
                            val at = lineStart + marker.end
                            val text = newValue.text.substring(0, at) + " " +
                                newValue.text.substring(at, cursor) +
                                next + newValue.text.substring(cursor)
                            TextFieldValue(text, TextRange(cursor + 1 + next.length))
                        } else {
                            val text = newValue.text.substring(0, cursor) +
                                next + newValue.text.substring(cursor)
                            TextFieldValue(text, TextRange(cursor + next.length))
                        }
                    }
                }
            }
        }
        bodyState = renumbered(value, old.text)
        showBodyError = false
    }

    fun insertBullet(symbol: String) {
        sheet = null
        if (!com.zilo1002.cangxia.ui.editor.features.isNumberedBullet(symbol)) {
            insertAtCursor(bulletForLine(symbol, 0) + " ")
            return
        }
        // 2.2.9 自动编号: a numbered style goes at the start of the cursor's paragraph (replacing its own number, if
        // it has one); the number itself comes from the paragraph's place in its list.
        val before = bodyState.text
        val cursor = bodyState.selection.start.coerceIn(0, before.length)
        val lineStart = if (cursor == 0) 0 else before.lastIndexOf('\n', cursor - 1) + 1
        val lineEnd = before.indexOf('\n', lineStart).let { if (it < 0) before.length else it }
        val lead = before.substring(lineStart, lineEnd).let { it.length - it.trimStart(' ', '\u3000', '\t').length }
        val at = lineStart + lead
        val existing = com.zilo1002.cangxia.data.NumberedLists.items(before).firstOrNull { it.markerStart == at }
        val removeEnd = existing?.let { it.markerEnd + 1 } ?: at
        val marker = com.zilo1002.cangxia.data.NumberedLists.marker(symbol, 1)
        val text = before.substring(0, at) + marker + before.substring(removeEnd)
        val d = marker.length - (removeEnd - at)
        fun shift(o: Int) = if (o >= removeEnd) o + d else if (o > at) at + marker.length else o
        bodyState = renumbered(TextFieldValue(text, TextRange(shift(bodyState.selection.start), shift(bodyState.selection.end))), before)
    }

    /** 1.8.6: removes the 分割线 token stored at [start, end) (only if it is still there). */
    fun removeDivider(start: Int, end: Int) {
        val text = bodyState.text
        if (start < 0 || end > text.length || start >= end || com.zilo1002.cangxia.data.DividerToken.parse(text.substring(start, end)) == null) return
        val updated = text.removeRange(start, end)
        fun shift(offset: Int) = when {
            offset <= start -> offset
            offset >= end -> offset - (end - start)
            else -> start
        }
        bodyState = TextFieldValue(updated, TextRange(shift(bodyState.selection.start), shift(bodyState.selection.end)))
        selectedDivider = null
    }

    /** Remove an attachment: drop it from the editor, delete the stored row and the file. */
    fun removeAttachment(index: Int) {
        val item = attachments.getOrNull(index) ?: return
        item.anchorId?.let { anchor ->
            val text = InlineMediaAnchors.remove(bodyState.text, anchor)
            bodyState = bodyState.copy(text = text, selection = TextRange(bodyState.selection.start.coerceAtMost(text.length), bodyState.selection.end.coerceAtMost(text.length)))
        }
        attachments.removeAt(index)
        if (item.saved == null && item.path.isNotBlank()) discardedFiles += item.path
    }

    /** Copy picked photo/video URIs into filesDir/media and attach them. */
    fun onMediaPicked(uris: List<Uri>) {
        scope.launch {
            var failed = 0
            for (uri in uris) {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val name = withContext(Dispatchers.IO) { MediaFiles.copyUri(context, uri) }
                if (name == null) {
                    failed++
                    continue
                }
                // 2.2.4 收集册: every picture picked from the media bar is a new page of its own.
                // 2.4.0: a video picked the same way becomes a video page (first frame as its cover).
                if (templateId == com.zilo1002.cangxia.data.templates.COLLECTION_TEMPLATE) {
                    var anchorId: String
                    do {
                        anchorId = UUID.randomUUID().toString().replace("-", "").take(12)
                    } while (attachments.any { it.anchorId == anchorId })
                    val pickedKind = com.zilo1002.cangxia.data.MediaKinds.kindForPicked(mime, name)
                    val isVideo = pickedKind == "video"
                    if (pickedKind == "photo") offerPhotoPlace(name)
                    attachments.add(EditorAttachment(kind = pickedKind, path = name, anchorId = anchorId))
                    val pages = com.zilo1002.cangxia.data.templates.CollectionBook.parse(bodyState.text)
                        .filter { it.anchorId != null || it.text.isNotEmpty() }
                    val entry = com.zilo1002.cangxia.data.templates.CollectionEntry(anchorId, videos = if (isVideo) setOf(anchorId) else emptySet())
                    val text = com.zilo1002.cangxia.data.templates.CollectionBook.serialise(pages + entry)
                    bodyState = TextFieldValue(text, TextRange(text.length))
                    continue
                }
                val pickedKind = com.zilo1002.cangxia.data.MediaKinds.kindForPicked(mime, name)
                if (pickedKind == "photo") offerPhotoPlace(name)
                insertInlineAttachment(
                    EditorAttachment(
                        kind = pickedKind,
                        path = name,
                    ),
                )
            }
            if (failed > 0) {
                Toast.makeText(
                    context,
                    context.getString(R.string.m2_media_copy_failed),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val voicePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            sheet = "voice"
        } else {
            Toast.makeText(
                context,
                context.getString(R.string.m2_voice_permission_denied),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    fun openVoiceRecorder() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            sheet = "voice"
        } else {
            voicePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    /** 2.5.5.8 编辑页切换邮仓: retargets this letter (unsaved edits stay in the editor untouched).
     *  A letter already saved moves at once (warehouse only, updatedAt untouched), and the next save
     *  carries the same warehouse, so the switch and the edits land together; a new letter simply
     *  saves into the target warehouse when it is saved. */
    fun switchWarehouse(targetId: Long) {
        noteWarehouseId = targetId
        val existingId = noteId?.takeIf { it > 0 } ?: return
        scope.launch { viewModel.moveNotes(listOf(existingId), targetId) }
    }

    fun save() {
        if (bodyState.text.isBlank()) {
            showBodyError = true
            return
        }
        if (saving) return
        saving = true
        scope.launch {
            try {
                val savedEnvelopeColor = envelopeColorHex
                val id = viewModel.saveNoteFull(
                    id = noteId?.takeIf { it > 0 },
                    title = title.trim(),
                    body = bodyState.text,
                    envelopeStyle = envelopeStyle,
                    mood = mood,
                    tags = tags.joinToString(","),
                    backgroundKey = backgroundKey,
                    fontFamily = fontFamily,
                    fontSizeSp = fontSizeSp,
                    fontColorHex = fontColorHex,
                    textAlign = textAlign,
                    fold = fold,
                    foldPaperSize = foldPaperSize,
                    envelopeColorHex = savedEnvelopeColor,
                    envelopeBackgroundPath = envelopeBackgroundPath,
                    envelopeCropX = envelopeCropX,
                    envelopeCropY = envelopeCropY,
                    envelopePatternKey = envelopePatternKey,
                    pendingAttachments = attachments.mapIndexed { index, item ->
                        item.toPending(index)
                    },
                    createdAt = if (noteId == null && !timestampEdited) System.currentTimeMillis() else createdAt,
                    paraStyle = paraStyle,
                    stickers = StickerLayer.encode(stickers),
                    templateId = templateId,
                    locationLat = noteLat, locationLng = noteLng, locationName = notePlaceName,
                    weatherText = noteWeatherText, weatherTempC = noteWeatherTemp,
                    warehouseId = noteWarehouseId,
                )
                if (noteWeatherText.isBlank() && (noteLat != 0.0 || noteLng != 0.0)) {
                    val lat0 = noteLat; val lng0 = noteLng
                    val dateIso0 = java.time.Instant.ofEpochMilli(if (noteId == null && !timestampEdited) System.currentTimeMillis() else createdAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()
                    scope.launch {
                        val weather = withContext(Dispatchers.IO) { com.zilo1002.cangxia.data.NoteWeatherStore.fetchArchive(lat0, lng0, dateIso0) }
                        if (weather != null) viewModel.updateNoteWeather(id, weather.text, weather.tempC)
                    }
                }
                // Media removed while writing (and not brought back with 上一步) is deleted now.
                val kept = attachments.map { it.path }.toSet() + envelopeBackgroundPath +
                    StickerLayer.drawnFiles(StickerLayer.encode(stickers))
                val gone = (discardedFiles + sessionFiles).filter { it.isNotBlank() && it !in kept }.distinct()
                if (gone.isNotEmpty()) withContext(Dispatchers.IO) { gone.forEach { MediaFiles.delete(context, it) } }
                viewModel.deleteDraft(key)
                // 2.5.2.8 上班猫奶油粉: 保存迸发一拍爱心/星星/爪印再离开（其它主题即时离开不变）。
                if (com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == "desk_cream_pink") {
                    deskSaveBurst = true
                    kotlinx.coroutines.delay(650)
                }
                onSaved(id, editorScroll.value)
            } catch (e: kotlinx.coroutines.CancellationException) {
                saving = false
                throw e
            } catch (e: Exception) {
                // 2.0.8: stay in the editor with the draft instead of crashing; the user can save again.
                saving = false
                Toast.makeText(context, tr(R.string.editor_save_failed), Toast.LENGTH_LONG).show()
            }
        }
    }

    // 1.8.9 上一步 / 下一步: the state is recorded half a second after each change settles.
    val history = remember { EditHistory<EditorSnapshot>(same = ::sameEditorContent) }
    var canUndo by remember { mutableStateOf(false) }
    var canRedo by remember { mutableStateOf(false) }
    fun liveSnapshot() = EditorSnapshot(
        bodyState.text, bodyState.selection, attachments.toList(), stickers, paraStyle, textAlign,
        TemplateLook(templateId, backgroundKey, fontFamily, fontColorHex),
    )
    LaunchedEffect(loaded) {
        if (!loaded) return@LaunchedEffect
        history.reset(liveSnapshot())
        snapshotFlow { liveSnapshot() }.collectLatest { snap ->
            val pending = history.isPending(snap)
            canUndo = history.canUndo || pending
            canRedo = history.canRedo && !pending
            delay(500)
            history.record(snap)
            canUndo = history.canUndo
            canRedo = history.canRedo
        }
    }
    fun applySnapshot(snap: EditorSnapshot) {
        // The restored text comes with its own alignment / paragraph choices: don't remap them as an edit.
        alignTrackedText[0] = snap.text
        val len = snap.text.length
        bodyState = TextFieldValue(snap.text, TextRange(snap.selection.start.coerceIn(0, len), snap.selection.end.coerceIn(0, len)))
        attachments.clear()
        attachments.addAll(snap.attachments)
        stickers = snap.stickers
        paraStyle = snap.paraStyle
        textAlign = snap.textAlign
        if (snap.look.backgroundKey.isNotEmpty()) {
            templateId = snap.look.templateId
            backgroundKey = snap.look.backgroundKey
            fontFamily = snap.look.fontFamily
            fontColorHex = snap.look.fontColorHex
        }
        selectedSticker = null
        selectedMedia = null
        selectedDivider = null
    }
    fun undo() {
        history.undo(liveSnapshot())?.let(::applySnapshot)
        canUndo = history.canUndo
        canRedo = history.canRedo
    }
    fun redo() {
        history.redo(liveSnapshot())?.let(::applySnapshot)
        canUndo = history.canUndo
        canRedo = history.canRedo
    }

    // 2.2.0: a template letter's title field hints what goes there (活动 / 片名 …).
    val editorTemplate by produceState<com.zilo1002.cangxia.data.templates.LetterTemplate?>(null, templateId) {
        value = if (templateId.isEmpty()) null else withContext(Dispatchers.IO) { com.zilo1002.cangxia.ui.templates.TemplateCatalog.get(context, templateId) }
    }
    val templateTitleHint = editorTemplate?.field("title")?.let { f ->
        val lang = com.zilo1002.cangxia.data.templates.templateLanguage(context.resources.configuration.locales[0])
        f.hint(lang).ifEmpty { f.label(lang) }
    }?.takeIf { it.isNotEmpty() }

    // 2.2.4 收集册 / 图片框: pictures chosen for a page or an image field are inserted media like any photo (an
    // attachment with an anchor, its token in the body), so saving, 上一步, backups and the reader all treat them alike.
    fun newAnchorId(): String {
        var anchor: String
        do {
            anchor = UUID.randomUUID().toString().replace("-", "").take(12)
        } while (attachments.any { it.anchorId == anchor })
        return anchor
    }
    fun dropAttachmentByAnchor(anchor: String) {
        val index = attachments.indexOfFirst { it.anchorId == anchor }
        if (index < 0) return
        val item = attachments.removeAt(index)
        if (item.saved == null && item.path.isNotBlank()) discardedFiles += item.path
    }
    fun setCollectionEntries(list: List<com.zilo1002.cangxia.data.templates.CollectionEntry>) {
        val text = com.zilo1002.cangxia.data.templates.CollectionBook.serialise(list)
        bodyState = TextFieldValue(text, TextRange(text.length))
        showBodyError = false
    }
    fun collectionRows(): MutableList<com.zilo1002.cangxia.data.templates.CollectionEntry> =
        com.zilo1002.cangxia.data.templates.CollectionBook.parse(bodyState.text)
            .ifEmpty { listOf(com.zilo1002.cangxia.data.templates.CollectionEntry()) }.toMutableList()
    // 2.2.7: a picked picture joins the page's pictures (at most CollectionBook.MAX_PHOTOS).
    // 2.4.0: a page may hold a video instead; its first frame is its cover everywhere (saved as a video attachment).
    fun setCollectionImage(row: Int, path: String, isVideo: Boolean = false) {
        val list = collectionRows()
        while (list.size <= row) list += com.zilo1002.cangxia.data.templates.CollectionEntry()
        if (list[row].anchors.size >= com.zilo1002.cangxia.data.templates.CollectionBook.MAX_PHOTOS) return
        val anchor = newAnchorId()
        val templateKind = if (isVideo) "video" else if (com.zilo1002.cangxia.data.MediaKinds.isGifPath(path)) "gif" else "photo"
        if (templateKind == "photo") offerPhotoPlace(path)
        attachments.add(EditorAttachment(kind = templateKind, path = path, anchorId = anchor))
        val joined = list[row].withAnchors(list[row].anchors + anchor)
        list[row] = if (isVideo) joined.copy(videos = joined.videos + anchor) else joined
        setCollectionEntries(list)
    }
    fun clearCollectionImages(row: Int) {
        val list = collectionRows()
        if (row !in list.indices) return
        list[row].anchors.forEach { dropAttachmentByAnchor(it) }
        list[row] = list[row].withAnchors(emptyList())
        setCollectionEntries(list)
    }
    // 2.4.1: long-press one picture/video of a page -> confirm (in CollectionBookEditor) -> remove just that anchor.
    fun removeCollectionMedia(row: Int, mediaIndex: Int) {
        val list = collectionRows()
        if (row !in list.indices) return
        val anchor = list[row].anchors.getOrNull(mediaIndex) ?: return
        dropAttachmentByAnchor(anchor)
        list[row] = list[row].withAnchors(list[row].anchors - anchor)
        setCollectionEntries(list)
    }
    fun removeCollectionPage(row: Int) {
        val list = collectionRows()
        if (row !in list.indices) return
        list.removeAt(row).anchors.forEach { dropAttachmentByAnchor(it) }
        setCollectionEntries(list)
    }
    fun setFieldImage(fieldKey: String, path: String) {
        val field = editorTemplate?.field(fieldKey) ?: return
        val anchor = newAnchorId()
        val lang = com.zilo1002.cangxia.data.templates.templateLanguage(context.resources.configuration.locales[0])
        val (text, old) = com.zilo1002.cangxia.data.templates.withImageField(field, bodyState.text, anchor, lang)
        old?.let { dropAttachmentByAnchor(it) }
        val fieldKind = if (com.zilo1002.cangxia.data.MediaKinds.isGifPath(path)) "gif" else "photo"
        if (fieldKind == "photo") offerPhotoPlace(path)
        attachments.add(EditorAttachment(kind = fieldKind, path = path, anchorId = anchor))
        bodyState = TextFieldValue(text, TextRange(text.length))
        showBodyError = false
    }
    val templateImagePicker = com.zilo1002.cangxia.ui.templates.rememberTemplateImagePicker(
        onPicked = { tag, path ->
        when {
            tag.startsWith("page:") -> tag.removePrefix("page:").toIntOrNull()?.let { setCollectionImage(it, path) }
            tag.startsWith("field:") -> setFieldImage(tag.removePrefix("field:"), path)
            // 2.3.2 相框: a picture for the template's free space, kept as a 「相框：」 line.
            tag == "frame" -> {
                val anchor = newAnchorId()
                val lang = com.zilo1002.cangxia.data.templates.templateLanguage(context.resources.configuration.locales[0])
                val text = com.zilo1002.cangxia.data.templates.withFrameLine(bodyState.text, anchor, lang)
                val frameKind = if (com.zilo1002.cangxia.data.MediaKinds.isGifPath(path)) "gif" else "photo"
                if (frameKind == "photo") offerPhotoPlace(path)
                attachments.add(EditorAttachment(kind = frameKind, path = path, anchorId = anchor))
                bodyState = TextFieldValue(text, TextRange(text.length))
                showBodyError = false
            }
        }
        },
        // 2.4.0: 收集册 pages pick pictures or videos; image fields and frames stay pictures (media launchers are page-only).
        onPickedMedia = { tag, path, isVideo ->
            if (tag.startsWith("page:")) tag.removePrefix("page:").toIntOrNull()?.let { setCollectionImage(it, path, isVideo) }
            else Unit
        },
    )

    // 2.2.0 换模板: only the look changes (template, paper, font, ink); the text and pictures stay exactly as they are.
    // 上一步 takes it back like any other change.
    LaunchedEffect(pickedTemplate, loaded) {
        val picked = pickedTemplate ?: return@LaunchedEffect
        if (!loaded) return@LaunchedEffect
        if (picked == com.zilo1002.cangxia.ui.templates.TemplateMarketPrefs.NO_TEMPLATE) {
            templateId = ""
        } else {
            val t = withContext(Dispatchers.IO) { com.zilo1002.cangxia.ui.templates.TemplateCatalog.get(context, picked) }
            if (t != null) {
                templateId = t.id
                backgroundKey = t.background
                fontFamily = t.fontFamily
                fontColorHex = t.textColor
                showTitle = true
                com.zilo1002.cangxia.ui.templates.TemplateMarketPrefs.markUsed(context, t.id)
            }
        }
        onPickedTemplateUsed()
    }

    /**
     * 1.8.9: puts a sticker on the letter. [window] is where an emoji / sticker was dropped (ignored unless it is
     * over the visible letter); null places it in the middle of what is on screen.
     */
    fun placeSticker(kind: String, value: String, window: Offset?) {
        val box = layoutRefs[1]?.takeIf { it.isAttached } ?: return
        val viewport = layoutRefs[2]?.takeIf { it.isAttached }
        if (box.size.width <= 0) return
        val target = if (window != null) {
            val vp = viewport ?: return
            val topLeft = vp.localToWindow(Offset.Zero)
            val inView = window.x >= topLeft.x && window.y >= topLeft.y &&
                window.x <= topLeft.x + vp.size.width && window.y <= topLeft.y + vp.size.height
            if (!inView) return
            window
        } else {
            viewport?.let { it.localToWindow(Offset(it.size.width / 2f, it.size.height / 2f)) } ?: box.localToWindow(Offset(box.size.width / 2f, 160f))
        }
        val local = box.windowToLocal(target)
        if (window != null && (local.x < 0f || local.y < 0f || local.x > box.size.width || local.y > box.size.height)) return
        val density = context.resources.displayMetrics.density
        val x = (local.x / box.size.width).coerceIn(0f, 1f)
        val y = local.y.coerceIn(0f, box.size.height.toFloat()) / density
        scope.launch {
            val aspect = if (kind != PlacedSticker.KIND_EMOJI) {
                StickerArt.load(context, kind, value)?.let { it.width.toFloat() / it.height.coerceAtLeast(1) } ?: 1f
            } else 1f
            val sticker = newSticker(stickers, kind, value, x, y, aspect)
            stickers = stickers + sticker
            selectedSticker = sticker.id
            selectedMedia = null
        }
    }
    stickerDrag.onDrop = { kind, value, window -> placeSticker(kind, value, window) }
    val keyboard = LocalSoftwareKeyboardController.current
    // Switching to another app and back used to bounce the whole page: the retained
    // focus reopened the keyboard after the return transition, shrinking the editor
    // viewport a beat later. Put the keyboard away when the activity pauses, so the
    // return lands on the same full-height page; tapping the text brings it back.
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, keyboard, focusManager) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                // Clear focus too, not just hide: with focus retained the IME inset could
                // still be non-zero (or snap back) on return and the toolbar jumped.
                // Focus cleared here means the return inset is already 0; tapping the
                // text refocuses and brings the keyboard back (2.5.7.2 no-bounce kept).
                focusManager.clearFocus(force = true)
                keyboard?.hide()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // Typing again (the keyboard comes up) puts the 表情 / 贴纸 panel away.
    val imeShown = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(imeShown) { if (imeShown) panel = null }
    // 1.9.1 leaving the editor: an emptied letter asks to be deleted (for good, not to 回收站); changes not saved
    // ask whether to save. The panel / sticker handler below is composed later, so it still goes first.
    var exitDialog by remember { mutableStateOf<String?>(null) }
    val isExisting = noteId != null && noteId > 0
    fun isEmptyLetter() = bodyState.text.isBlank() && title.isBlank() && attachments.isEmpty() && stickers.isEmpty()
    fun discardAndLeave() {
        scope.launch {
            viewModel.deleteDraft(key)
            val unsaved = attachments.filter { it.saved == null && it.path.isNotBlank() }.map { it.path } +
                sessionFiles.filter { it.isNotBlank() }
            if (unsaved.isNotEmpty()) withContext(Dispatchers.IO) { unsaved.distinct().forEach { MediaFiles.delete(context, it) } }
            onBack()
        }
    }
    fun requestExit() {
        if (saving) return
        when {
            !loaded -> onBack()
            isEmptyLetter() && isExisting -> exitDialog = "empty"
            isEmptyLetter() -> discardAndLeave()
            baselineSignature != null && editorSignature() != baselineSignature -> exitDialog = "unsaved"
            else -> { scope.launch { viewModel.deleteDraft(key) }; onBack() }
        }
    }
    BackHandler(enabled = loaded && !saving) { requestExit() }
    when (exitDialog) {
        "empty" -> AlertDialog(
            onDismissRequest = { exitDialog = null },
            title = { CleanDialogWindow(); ThemeText(tr(R.string.editor_empty_delete_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = { ThemeText(tr(R.string.editor_empty_delete_body), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            confirmButton = {
                TextButton(onClick = {
                    exitDialog = null
                    scope.launch {
                        viewModel.deleteDraft(key)
                        noteId?.let { viewModel.deleteNoteForever(it) }
                        onDeleted()
                    }
                }) { ThemeText(tr(R.string.editor_empty_delete_confirm), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
            dismissButton = { TextButton(onClick = { exitDialog = null }) { ThemeText(tr(R.string.editor_keep_editing), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        )
        "unsaved" -> AlertDialog(
            onDismissRequest = { exitDialog = null },
            title = { CleanDialogWindow(); ThemeText(tr(R.string.editor_unsaved_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = { ThemeText(tr(R.string.editor_unsaved_body), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            confirmButton = { TextButton(onClick = { exitDialog = null; save() }) { ThemeText(tr(R.string.editor_unsaved_save), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
            dismissButton = {
                Row {
                    TextButton(onClick = { exitDialog = null; discardAndLeave() }) { ThemeText(tr(R.string.editor_unsaved_discard), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                    TextButton(onClick = { exitDialog = null }) { ThemeText(tr(R.string.m2_cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                }
            },
        )
    }
    BackHandler(enabled = panel != null || selectedSticker != null) {
        if (selectedSticker != null) selectedSticker = null else panel = null
    }

    // 2.4.9.7 方案 A: 纸笺极简 + 默认纸时光标用焦糖色（模板信、照片背景、自选纸不跟随）。
    val paperMinimalCursor = if (templateId.isEmpty() && !hasPhotoBackground(backgroundKey, envelopeBackgroundPath)) {
        com.zilo1002.cangxia.ui.editor.features.paperMinimalPaperColors(backgroundKey, com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current, panel = true)?.let { com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.accent }
    } else null
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        cursorColor = paperMinimalCursor ?: MaterialTheme.colorScheme.primary,
    )
    // 2.5.4: bound every editor text field. A long imported note (83k words, no media tokens) was a
    // single segment handed to one field, which laid out the whole body at once and crashed on open.
    val bodySegments = remember(bodyState.text) { InlineMediaAnchors.parseForEditor(bodyState.text) }
    // 1.8.1: each text segment's first line and field key, worked out once per text change in one pass
    // (same values as before: the nearest media anchor before / after the segment, and its index).
    val segmentLines = remember(bodySegments, bodyState.text) {
        val text = bodyState.text
        var line = 0
        var scanned = 0
        bodySegments.map { segment ->
            val start = segment.start.coerceIn(0, text.length)
            if (start < scanned) { line = 0; scanned = 0 }
            while (scanned < start) { if (text[scanned] == '\n') line++; scanned++ }
            line
        }
    }
    val segmentFieldKeys = remember(bodySegments) {
        val count = bodySegments.size
        val before = arrayOfNulls<String>(count)
        val after = arrayOfNulls<String>(count)
        var last: String? = null
        for (index in 0 until count) { before[index] = last; bodySegments[index].anchorId?.let { last = it } }
        var next: String? = null
        for (index in count - 1 downTo 0) { after[index] = next; bodySegments[index].anchorId?.let { next = it } }
        List(count) { index -> "text-${before[index].orEmpty()}-${after[index].orEmpty()}-$index" }
    }
    val attachmentsByAnchor = attachments.mapNotNull { item -> item.anchorId?.let { it to item } }.toMap()
    val inlineAttachmentIndexes = bodySegments.mapNotNull { segment ->
        segment.anchorId?.let { id -> attachments.indexOfFirst { it.anchorId == id }.takeIf { it >= 0 } }
    }.toSet()
    val fallbackAttachmentIndexes = attachments.indices.filterNot { it in inlineAttachmentIndexes }
    val hasRenderableInlineMedia = inlineAttachmentIndexes.isNotEmpty()
    val paraSpec = remember(paraStyle) { ParaStyle.parse(paraStyle) }
    // 1.8.6: dividers and paragraph backgrounds need the block layout (one field per text run, drawn backgrounds).
    val hasDividers = remember(bodySegments) { bodySegments.any { it.divider != null } }
    // 2.0.3: once the block layout is used it stays for this editing session, so removing the last ☐ / ○ (or
    // background) does not swap the text field out from under the keyboard mid-edit.
    var blockLayoutSticky by remember { mutableStateOf(false) }
    // 2.2.6 版面适配纸: ruled / grid papers always lay the body out in blocks, so the rules follow the real text lines.
    // 2.4.9.7 方案 A: 纸笺极简 + 默认纸时跟随纸白/墨色，并强制版面适配让细横线对齐真实行；模板信不用。
    val paperMinimalPaperColorsEarly = if (templateId.isEmpty() && !hasPhotoBackground(backgroundKey, envelopeBackgroundPath)) {
        com.zilo1002.cangxia.ui.editor.features.paperMinimalPaperColors(backgroundKey, com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current, panel = true)
    } else null
    val paperMinimalFollow = paperMinimalPaperColorsEarly != null
    // 2.5.5.8 三套场景主题默认纸按设计稿是横线信纸（低对比细线），与纸笺极简同法合成横线、强制版面适配对齐真实行。
    val scenePaletteEarly = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current
    val sceneRuleRgb: Int? = if (templateId.isEmpty() && !hasPhotoBackground(backgroundKey, envelopeBackgroundPath) &&
        com.zilo1002.cangxia.data.PaperWriting.resolveKey(backgroundKey) in setOf("paper", "")) {
        when {
            scenePaletteEarly.isLighthouseLetter -> 0x34466C
            scenePaletteEarly.isSunsetPostbox -> 0xE6C291
            scenePaletteEarly.isChristmasB -> 0xE2CFA6
            else -> null
        }
    } else null
    val syntheticLined = paperMinimalFollow || sceneRuleRgb != null
    val needsBlockLayout = syntheticLined || hasRenderableInlineMedia || hasDividers || paraSpec.backgrounds.isNotEmpty() || com.zilo1002.cangxia.data.ChoiceMarks.containsChoice(bodyState.text) ||
        // 2.5.4: a long body always edits in blocks (bounded fields from parseForEditor above), never
        // as one whole-body text field; blockLayoutSticky then keeps it there for the session.
        bodyState.text.length > com.zilo1002.cangxia.data.ReaderTextSplit.MAX_CHARS ||
        (com.zilo1002.cangxia.data.PaperWriting.of(backgroundKey).ruled && !hasPhotoBackground(backgroundKey, envelopeBackgroundPath))
    if (needsBlockLayout && !blockLayoutSticky) SideEffect { blockLayoutSticky = true }
    val useBlockLayout = needsBlockLayout || blockLayoutSticky

    // Page background + text colour (see the precedence note above).
    val (plainBackgroundColor, plainPaperTextColor) = backgroundColors(backgroundKey)
    // 2.4.9.6 sheets replication: default paper follows the cat theme panel + ink.
    val catPaperColors = com.zilo1002.cangxia.ui.editor.features.catThemePaperColors(backgroundKey, com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current, panel = true)
    // 2.5.2.8: 四套全局主题默认纸跟随主题 paper+ink，优先于纸笺极简/小猫（主题互斥，不会同时命中）。
    val globalPaperColors = com.zilo1002.cangxia.ui.editor.features.globalThemePaperColors(backgroundKey, com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current, panel = true)
    // 2.5.5.2: 场景系列主题默认纸跟随（pattern 互斥，不会与全局/纸笺极简/小猫同时命中）。
    val scenePaperColors = com.zilo1002.cangxia.ui.editor.features.sceneThemePaperColors(backgroundKey, com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current, panel = true)
    // 2.4.9.7: 纸笺极简跟随色优先于小猫跟随色（两者主题互斥，实际不会同时命中）。
    val followPaperColors = globalPaperColors ?: scenePaperColors ?: paperMinimalPaperColorsEarly ?: catPaperColors
    val backgroundColor = followPaperColors?.first ?: plainBackgroundColor
    val paperTextColor = followPaperColors?.second ?: plainPaperTextColor
    // 1.6.4: an uploaded picture covers the whole screen behind the editor; text colour follows the picture.
    val hasPhoto = hasPhotoBackground(backgroundKey, envelopeBackgroundPath)
    // 2.5.5.8 三套场景主题（非照片背景）按设计稿排编辑页顶栏与底栏。
    val sceneEditorChrome = !hasPhoto && (scenePaletteEarly.isLighthouseLetter || scenePaletteEarly.isSunsetPostbox || scenePaletteEarly.isChristmasB)
    val catFollow = followPaperColors != null && globalPaperColors == null && scenePaperColors == null && !hasPhoto
    val photoBackdrop = if (hasPhoto) rememberPhotoBackdrop(envelopeBackgroundPath, FULL_SCREEN_MAX_PX) else null
    val scrimPercent = rememberPhotoScrimPercent()
    val photoColors = photoBackdrop?.let { remember(it, scrimPercent) { photoPalette(it.luminance, scrimPercent) } }
    val backgroundTextColor = photoColors?.text ?: paperTextColor
    val chromeColor = photoColors?.text ?: CangxiaInk
    // 1.9.0: the editor always draws edge to edge, so the keyboard's insets animate with it and the toolbar rides up
    // together with the keyboard (with the window resized for the keyboard, the toolbar only jumped up afterwards).
    EdgeToEdgeWhile(enabled = true, lightIcons = photoColors?.lightText ?: ((sceneEditorChrome && scenePaletteEarly.isChristmasB) || com.zilo1002.cangxia.ui.editor.features.isSoftPaper(backgroundTextColor)))
    // Eye protection applies to every selected paper, not just the default one.
    // Blend a warm paper tone underneath the chosen color so its texture and identity remain visible.
    val pageBackground = if (eyeProtection) {
        Color(
            red = backgroundColor.red * 0.64f + CangxiaEyeProtectBackground.red * 0.36f,
            green = backgroundColor.green * 0.64f + CangxiaEyeProtectBackground.green * 0.36f,
            blue = backgroundColor.blue * 0.64f + CangxiaEyeProtectBackground.blue * 0.36f,
            alpha = backgroundColor.alpha,
        )
    } else backgroundColor
    val fontColor = parseHexColor(fontColorHex, CangxiaNoteInk)
    // On a dark background the default ink is unreadable, so fall back to
    // the background's own light text colour — unless the user picked a
    // font colour, in which case their choice stands.
    // 主题字体颜色只管界面文字，不管编辑里的笔记字色：笔记只认编辑里选的颜色；
    // 没选过（哨兵 "#1F1E1D"）就用纸面自带字色，绝不回落到主题字体颜色。
    val chosenTextColor =
        if (fontColorHex.equals("#1F1E1D", ignoreCase = true) &&
            backgroundTextColor != CangxiaNoteInk
        ) {
            backgroundTextColor
        } else {
            fontColor
        }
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
    // 主题字体只管界面文字；编辑里的标题/正文只用编辑字体设置，没选过就保持系统默认。
    val effectiveFontKey = com.zilo1002.cangxia.ui.theme.noteContentFontKey(fontFamily)
    val (textFontFamily, textFontWeight) = rememberFontFamily(effectiveFontKey)
    val lineAlign = remember(textAlign) { LineAlign.parse(textAlign) }
    val textAlignment = textAlignOf(lineAlign.base)
    // 2.2.5 纸张书写习惯: the paper sets the line height (横线 / 方格 / 田字格 pitch), the spacing (田字格 cells) and
    // the side margins (宣纸 / 和纸); the writer's own 行间距 / 字间距 still win. The rules follow the text lines.
    val paperWriting = com.zilo1002.cangxia.data.PaperWriting.of(backgroundKey)
    val paperLineEm = com.zilo1002.cangxia.data.PaperWriting.lineHeightEm(backgroundKey, paraSpec.lineHeightAll)
    val rulingDensity = androidx.compose.ui.platform.LocalDensity.current
    // 2.2.6 版面适配纸: rules drawn from the text's own lines, whole-pixel rows, the writer's line colour / thickness.
    // 2.4.9.7 方案 A: 默认纸在纸笺极简下合成横线信纸（lined 行距 + 线色 #E6DFD2），对齐真实文本行。
    val paperMinimalLineEm = com.zilo1002.cangxia.data.PaperWriting.lineHeightEm("lined", paraSpec.lineHeightAll)
    val rulingSpec: com.zilo1002.cangxia.ui.paper.PaperRulingSpec? = if ((!paperWriting.ruled && !syntheticLined) || hasPhoto) null else with(rulingDensity) {
        com.zilo1002.cangxia.ui.paper.PaperRulingSpec(
            key = if (syntheticLined && !paperWriting.ruled) "lined" else backgroundKey,
            lineHPx = com.zilo1002.cangxia.ui.paper.PaperRulingSpec.linePx(fontSizeSp.sp.toPx(), if (syntheticLined && !paperWriting.ruled) paperMinimalLineEm else paperLineEm),
            textPx = fontSizeSp.sp.toPx(),
            style = if (syntheticLined && !paperWriting.ruled) com.zilo1002.cangxia.data.RuleStyle(color = (com.zilo1002.cangxia.data.RuleStyle.ALPHA shl 24) or (sceneRuleRgb ?: 0xE6DFD2), widthScale = com.zilo1002.cangxia.data.RuleStyle.of(paraSpec).widthScale) else com.zilo1002.cangxia.data.RuleStyle.of(paraSpec),
            textLeftPx = 16.dp.toPx(),
        )
    }
    var rulesBelowPx by remember { mutableStateOf(0f) }
    val paperStyle: (androidx.compose.ui.text.TextStyle) -> androidx.compose.ui.text.TextStyle = { base ->
        var st = base
        if (rulingSpec != null) {
            // Exactly one whole-pixel row per line, glyphs centred in it, first / last line untrimmed.
            st = st.copy(
                lineHeight = with(rulingDensity) { (rulingSpec.lineHPx - .01f).toSp() },
                lineHeightStyle = com.zilo1002.cangxia.ui.paper.PaperRulingSpec.LINE_STYLE,
            )
        } else if (paperWriting.lineHeightEm != null || paperWriting.ruled) st = st.copy(lineHeight = (fontSizeSp * paperLineEm).sp)
        if (paraSpec.letterSpacingAll == null) {
            // 2.2.6: on 方格 / 田字格 the spacing keeps one character per cell whatever 行间距 is.
            val ls = com.zilo1002.cangxia.data.PaperWriting.letterSpacingEm(backgroundKey, null, paraSpec.lineHeightAll)
            if (ls != 0f) st = st.copy(letterSpacing = ls.em)
        }
        st
    }
    val paperRuleModifier: Modifier = if (!paperWriting.ruled || hasPhoto) Modifier else with(rulingDensity) {
        Modifier.paperRuling(backgroundKey, (fontSizeSp * paperLineEm).sp.toPx(), fontSizeSp.sp.toPx(), 16.dp.toPx(), 16.dp.toPx())
    }
    // 1.8.7 柔光高亮: light text (dark paper) draws highlights and paragraph blocks as a soft glow.
    val softPaper = com.zilo1002.cangxia.ui.editor.features.isSoftPaper(effectiveTextColor)
    // 2.2.0 模板市集: empty field lines show the template's example in grey after the colon.
    val fieldHintTemplate = editorTemplate
    val fieldHintLang = remember { com.zilo1002.cangxia.data.templates.templateLanguage(context.resources.configuration.locales[0]) }
    fun withFieldHints(
        t: androidx.compose.ui.text.input.VisualTransformation,
        continuesBefore: Boolean = false,
        continuesAfter: Boolean = false,
    ): androidx.compose.ui.text.input.VisualTransformation =
        if (fieldHintTemplate == null) t else FieldHintTransformation(t, fieldHintTemplate, fieldHintLang, hintColor, continuesBefore, continuesAfter)
    val singleFieldTransformation = remember(lineAlign, paraSpec, softPaper, fieldHintTemplate, hintColor) {
        withFieldHints(formattedTransformation(0, 0, lineAlign, paraSpec, softPaper))
    }

    if (lockGateHash.isNotEmpty()) {
        com.zilo1002.cangxia.ui.lock.NoteUnlockGate(
            title = lockGateTitle,
            lockHash = lockGateHash,
            onUnlocked = { noteId?.let { com.zilo1002.cangxia.data.NoteLock.markOpen(it) }; lockGateHash = "" },
            onCancel = onBack,
        )
        return
    }
    val editorView = androidx.compose.ui.platform.LocalView.current
    CompositionLocalProvider(
        LocalEditorScroll provides EditorScrollRef(editorScroll) { layoutRefs[2]?.takeIf { it.isAttached } },
        // Without a text toolbar, double-tap / long-press selection in the body
        // fields had no copy/cut/paste menu to act on the selection.
        androidx.compose.ui.platform.LocalTextToolbar provides androidx.compose.runtime.remember(editorView) {
            EditorTextToolbar(editorView)
        },
    ) {
    Box(Modifier.fillMaxSize().onGloballyPositioned { layoutRefs[0] = it }) {
    if (hasPhoto) {
        FullPhotoBackdrop(photoBackdrop, photoColors?.scrim ?: Color.Transparent, envelopeCropX, envelopeCropY, fallback = pageBackground)
    }
    Scaffold(
        // Content insets stay system-bars only: Scaffold's contentWindowInsets
        // pads the content, it does NOT move the bottomBar. The bottomBar itself
        // consumes navigationBars ∪ ime below, so the toolbar tracks the
        // keyboard top frame by frame and falls back to the navigation bar.
        // The editor route is NOT wrapped in SystemBarsFrame.
        contentWindowInsets = WindowInsets.systemBars,
        containerColor = if (hasPhoto) Color.Transparent else pageBackground,
        topBar = {
            // 2.5.5.8 夜雪松金编辑页顶栏按设计稿落深松绿带、奶油字（返回 / 居中写信 / 保存）。
            val christmasBar = sceneEditorChrome && scenePaletteEarly.isChristmasB
            EditorTopBar(
                contentColor = if (christmasBar) scenePaletteEarly.effectiveBackdropInk else chromeColor,
                background = if (christmasBar) com.zilo1002.cangxia.ui.theme.themeEditorToolbarSurfaceColor(scenePaletteEarly) else photoColors?.scrim ?: pageBackground,
                modifier = if (photoColors != null) Modifier
                    .background(Brush.verticalGradient(listOf(photoColors.scrim.copy(alpha = (photoColors.scrim.alpha + .25f).coerceAtMost(.7f)), Color.Transparent)))
                    .statusBarsPadding() else if (christmasBar) Modifier.background(com.zilo1002.cangxia.ui.theme.themeEditorToolbarSurfaceColor(scenePaletteEarly)).statusBarsPadding() else Modifier.statusBarsPadding(),
                sceneChrome = sceneEditorChrome,
                onPalette = { sheet = "noteBackground" },
                isEditing = noteId != null && noteId > 0,
                mood = mood,
                eyeProtection = eyeProtection,
                onBack = { requestExit() },
                onMoodClick = { sheet = "mood" },
                onPreviewClick = { showDraftPreview = true },
                onToggleEyeProtection = {
                    viewModel.toggleEyeProtection()
                    val msg = if (!eyeProtection) {
                        context.getString(R.string.eye_protection_on)
                    } else {
                        context.getString(R.string.eye_protection_off)
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
                onSave = ::save,
                showTitle = showTitle,
                onToggleTitle = { if (showTitle) { title = ""; showTitle = false } else showTitle = true },
                onSwitchWarehouse = { showWarehousePicker = true },
            )
        },
        bottomBar = {
            Column(
                Modifier.windowInsetsPadding(
                    WindowInsets.navigationBars.union(WindowInsets.ime),
                ),
            ) {
            if (catFollow) {
                // 2.4.9.6: the sheet's wobbly rule above the toolbar.
                Box(Modifier.fillMaxWidth().height(12.dp).drawBehind {
                    val wave = androidx.compose.ui.graphics.Path()
                    var xx = 0f
                    wave.moveTo(0f, size.height / 2)
                    while (xx < size.width) {
                        xx += 22.dp.toPx()
                        wave.lineTo(xx, size.height / 2 + kotlin.math.sin(xx * .05f) * 1.6.dp.toPx())
                    }
                    drawPath(wave, com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.accent.copy(alpha = .6f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                })
            }
            when (panel) {
                "emoji" -> EmojiPanel(
                    onPicked = { insertAtCursor(it) },
                    drag = stickerDrag,
                    onClose = { panel = null },
                )
                "sticker" -> StickerPanel(
                    onPlace = { placeSticker(PlacedSticker.KIND_ART, it, null) },
                    drag = stickerDrag,
                    onClose = { panel = null },
                )
                else -> EditorToolbar(
                    onVoice = ::openVoiceRecorder,
                    onMediaPicked = ::onMediaPicked,
                    onToggleTags = { showTags = !showTags },
                    onOpenSheet = { key ->
                        if (key == "emoji" || key == "sticker") {
                            keyboard?.hide()
                            panel = key
                        } else if (key == "tableStyle") {
                            // 表格样式: same tools panel + selection as the floating
                            // bar, for the active table, else the last table in the
                            // note; no table yet -> hint, nothing opens.
                            val target = attachments.firstOrNull { it.kind == "table" && it.anchorId != null && it.anchorId == activeTableKey }
                                ?: attachments.lastOrNull { it.kind == "table" && it.anchorId != null }
                            if (target == null) {
                                Toast.makeText(context, tr(R.string.table_style_none), Toast.LENGTH_SHORT).show()
                            } else {
                                activeTableKey = target.anchorId
                                focusManager.clearFocus(force = true)
                                keyboard?.hide()
                                tableToolsOpen = true
                            }
                        } else sheet = key
                    },
                    photoPalette = photoColors,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    onUndo = ::undo,
                    onRedo = ::redo,
                    onChangeTemplate = onChangeTemplate,
                    tagsActive = showTags,
                    sceneChrome = sceneEditorChrome,
                    onSave = ::save,
                )
            }
            }
        },
    ) { padding ->
        val bleedBounds = remember { MediaBleedBounds() }
        // Floating table bar reserve below the grid (bar ~46dp + 6dp offset):
        // taps below that are "elsewhere" and deselect the table.
        val tableBarReservePx = with(LocalDensity.current) { 56.dp.toPx() }
        ProvideMediaBleed(bleedBounds) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .mediaBleedHost(bleedBounds)
                // 1.6.7: a touch anywhere outside the selected picture / video closes its floating toolbar.
                .closeMediaToolbarOnOutsideTouch(
                    active = selectedMedia != null,
                    inside = { selectedMedia?.let { mediaCoordinates[it] }?.windowBoundsOrNull() },
                    onClose = { selectedMedia = null },
                )
                // 1.8.9: a touch anywhere outside the selected sticker (and its handles) deselects it.
                .closeMediaToolbarOnOutsideTouch(
                    active = selectedSticker != null,
                    inside = { stickerHit.windowBounds() },
                    onClose = { selectedSticker = null },
                )
                // Tapping away from the selected table (blank, other text, another
                // table) deselects it: frame, handle and floating bar all hide.
                // Bounds stretch just below the grid to cover the floating bar itself.
                .closeMediaToolbarOnOutsideTouch(
                    active = activeTableKey != null,
                    inside = {
                        activeTableKey?.let { key ->
                            attachments.firstOrNull { it.anchorId == key }?.mediaKey
                        }?.let { mediaCoordinates[it] }?.windowBoundsOrNull()?.let { b ->
                            androidx.compose.ui.geometry.Rect(b.left, b.top, b.right, b.bottom + tableBarReservePx)
                        }
                    },
                    onClose = { activeTableKey = null; tableToolsOpen = false },
                )
                .padding(padding)
                .onGloballyPositioned { layoutRefs[2] = it }
                .verticalScroll(editorScroll)
                .readableWidth()
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 1.9.3: tight date / time buttons so the mood emoji at the end of the row always fits.
                TextButton(
                    onClick = { showCreatedDatePicker = true },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minWidth = 1.dp),
                ) {
                    ThemeText(formatDate(createdAt), style = MaterialTheme.typography.labelMedium, color = if (hasPhoto) chromeColor else CangxiaInk, backgroundForOutline = if (hasPhoto) photoColors?.scrim ?: pageBackground else pageBackground, forceOutline = CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY)
                }
                TextButton(
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    modifier = Modifier.defaultMinSize(minWidth = 1.dp),
                    onClick = {
                    pendingCreatedAt = createdAt
                    timeInput = com.zilo1002.cangxia.util.clockTimeText(createdAt, localZone)
                    timeInputError = false
                    showCreatedTimeDialog = true
                }) {
                    // 2.3.0: in the 12-hour clock when 主题 → 时间显示 says so (the edit box keeps HH:mm).
                    ThemeText(java.time.Instant.ofEpochMilli(createdAt).atZone(localZone).toLocalTime()
                        .format(DateTimeFormatter.ofPattern(com.zilo1002.cangxia.util.NoteTimeFormat.timePatternForSeconds(com.zilo1002.cangxia.util.NoteTimeFormat.hour12, Locale.getDefault()), Locale.getDefault())), style = MaterialTheme.typography.labelMedium, color = if (hasPhoto) chromeColor else CangxiaInk, backgroundForOutline = if (hasPhoto) photoColors?.scrim ?: pageBackground else pageBackground, forceOutline = CangxiaPalettes.current.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY)
                }
                if (draftSaved) {
                    ThemeText(
                        text = stringResource(R.string.editor_draft_saved),
                        style = MaterialTheme.typography.labelMedium,
                        color = hintColor,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        modifier = Modifier.weight(1f).padding(start = 4.dp),
                    backgroundForOutline = if (hasPhoto) photoColors?.scrim ?: pageBackground else pageBackground,)
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                val moodIcon = moodEmoji(mood)
                if (moodIcon.isNotEmpty()) {
                    Text(
                        text = moodIcon,
                        fontSize = 24.sp,
                        modifier = Modifier
                            .clickable { sheet = "mood" }
                            .padding(start = 8.dp),
                    )
                }
            }
            if (showTitle) {
            TextField(
                value = title,
                onValueChange = { title = it },
                placeholder = {
                    Text(
                        text = templateTitleHint ?: stringResource(R.string.editor_title_hint),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = if ((paperMinimalFollow || sceneRuleRgb != null) && effectiveFontKey == "default") FontFamily.Serif else textFontFamily,
                            fontWeight = textFontWeight,
                        ),
                        color = hintColor,
                    )
                },
                // 2.4.9.7 方案 A: 纸笺极简下信件标题约 22sp；字体没选过时用系统衬线回退（思源宋体是云字体、未随包内置）。
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    color = effectiveTextColor,
                    fontFamily = if ((paperMinimalFollow || sceneRuleRgb != null) && effectiveFontKey == "default") FontFamily.Serif else textFontFamily,
                    fontWeight = textFontWeight,
                    fontSize = if (paperMinimalFollow) 22.sp else (fontSizeSp + 4).sp,
                    textAlign = textAlignment,
                ),
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(1.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(CangxiaBorder),
            )
            }
            if (showTags || tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                TagEditor(tags = tags, existingTags = existingTags, onTagsChange = { tags = it })
            }
            // 2.2.4 图片框: a writer's template with image boxes offers a picture place for each one.
            val imageFields = editorTemplate?.fields?.filter { it.image }.orEmpty()
            if (imageFields.isNotEmpty() && templateId != com.zilo1002.cangxia.data.templates.COLLECTION_TEMPLATE) {
                val fieldLang = remember { com.zilo1002.cangxia.data.templates.templateLanguage(context.resources.configuration.locales[0]) }
                Spacer(modifier = Modifier.height(8.dp))
                com.zilo1002.cangxia.ui.templates.TemplateImageFieldsBar(
                    fields = imageFields.map { f ->
                        val anchor = com.zilo1002.cangxia.data.templates.imageFieldLine(f, bodyState.text).second
                        Triple(f.key, f.label(fieldLang), anchor?.let { a -> attachments.firstOrNull { it.anchorId == a }?.path })
                    },
                    onPick = { key -> templateImagePicker.launch("field:$key") },
                )
            }
            // 2.2.5 竖排信笺 左对齐 / 右对齐: where the vertical columns sit when reading (kept with the letter).
            if (templateId == com.zilo1002.cangxia.data.templates.VERTICAL_LETTER_TEMPLATE) {
                val side = paraSpec.verticalSide ?: ParaStyle.SIDE_RIGHT
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(tr(R.string.vertical_side_title), fontSize = 13.sp, color = hintColor, modifier = Modifier.padding(end = 10.dp), backgroundForOutline = if (hasPhoto) photoColors?.scrim ?: pageBackground else pageBackground)
                    for ((value, label) in listOf(ParaStyle.SIDE_LEFT to R.string.vertical_side_left, ParaStyle.SIDE_RIGHT to R.string.vertical_side_right)) {
                        val on = side == value
                        val shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
                        ThemeText(
                            tr(label), fontSize = 13.sp, color = if (on) Color.White else effectiveTextColor,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .then(Modifier.clip(shape))
                                .background(if (on) CangxiaAccentDark else Color.Transparent)
                                .then(Modifier.border(1.dp, if (on) CangxiaAccentDark else CangxiaBorder, shape))
                                .clickable { paraStyle = paraSpec.copy(verticalSide = value).encode() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        backgroundForOutline = if (on) CangxiaAccentDark else if (hasPhoto) photoColors?.scrim ?: pageBackground else pageBackground,)
                    }
                }
            }
            // 2.3.2 模板颜色 and 相框: the template's text / accent / line colours (kept with the letter) and pictures
            // for its free space.
            if (templateId.isNotEmpty() && templateId != com.zilo1002.cangxia.data.templates.COLLECTION_TEMPLATE) {
                Spacer(modifier = Modifier.height(8.dp))
                com.zilo1002.cangxia.ui.templates.TemplateColorBar(
                    ink = paraSpec.tplInk, accent = paraSpec.tplAccent, line = paraSpec.tplLine,
                    textColor = effectiveTextColor, hintColor = hintColor,
                    onChange = { ink, accent, line -> paraStyle = paraSpec.copy(tplInk = ink, tplAccent = accent, tplLine = line).encode() },
                    onAddPhoto = { templateImagePicker.launch("frame") },
                )
            }
            // 2.3.0 倒数纪念日: the moment, repeat, reminder and 同步日历 (each writes its field line in the body).
            if (templateId == com.zilo1002.cangxia.data.templates.COUNTDOWN_TEMPLATE) {
                val cdTemplate = editorTemplate
                if (cdTemplate != null) {
                    val cdLang = remember { com.zilo1002.cangxia.data.templates.templateLanguage(context.resources.configuration.locales[0]) }
                    Spacer(modifier = Modifier.height(8.dp))
                    com.zilo1002.cangxia.ui.templates.CountdownEditorBar(
                        template = cdTemplate, body = bodyState.text, lang = cdLang,
                        textColor = effectiveTextColor, hintColor = hintColor,
                        onBody = { text -> bodyState = TextFieldValue(text, TextRange(text.length)) },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            // 1.8.9: the page grows with the text (it was a fixed 640 dp box scrolling inside the screen's scroll,
            // which kept the cursor handle from reaching the last characters). Stickers are placed on this box.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 640.dp)
                    .onGloballyPositioned { layoutRefs[1] = it }
                    // With an uploaded picture the page is transparent: the picture behind the whole screen shows.
                    .background(if (hasPhoto) Color.Transparent else backgroundColor)
                    // 2.4.9.6: the sheet's yellow wobbly margin line inside the paper.
                    .then(if (catFollow) Modifier.drawBehind {
                        val margin = androidx.compose.ui.graphics.Path()
                        var yy = 0f
                        margin.moveTo(30.dp.toPx(), 0f)
                        while (yy < size.height) {
                            yy += 26.dp.toPx()
                            margin.lineTo(30.dp.toPx() + kotlin.math.sin(yy * .02f) * 2.dp.toPx(), minOf(yy, size.height))
                        }
                        drawPath(margin, com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.accent.copy(alpha = .55f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    } else Modifier),

            ) {
                // 2.5.5.4: B/D 全局主题编辑页场景层落在正文纸面 Box 内（星点/灯塔波纹、落日山丘橄榄枝），只在边距底部可见。
                if ((scenePaperColors != null || globalPaperColors != null) && !hasPhoto && templateId.isEmpty() && !eyeProtection) {
                    com.zilo1002.cangxia.ui.theme.SceneEditorDecoration(CangxiaPalettes.current, Modifier.matchParentSize())
                }
                if (!backgroundKey.startsWith("custom:") && backgroundKey != "photo") {
                    PaperPatternDecoration(backgroundKey, Modifier.matchParentSize(), textRules = templateId != com.zilo1002.cangxia.data.templates.COLLECTION_TEMPLATE)
                }
                // 2.2.6 版面适配纸: below the last block the page goes on ruled, on the same grid as the text.
                if (rulingSpec != null && templateId != com.zilo1002.cangxia.data.templates.COLLECTION_TEMPLATE) {
                    com.zilo1002.cangxia.ui.paper.PaperRowsBelow(rulingSpec, rulesBelowPx, Modifier.matchParentSize())
                }
                if (templateId == com.zilo1002.cangxia.data.templates.COLLECTION_TEMPLATE) {
                    // 2.2.4 收集册: pages instead of one text field (the body still holds them, see CollectionBook).
                    com.zilo1002.cangxia.ui.templates.CollectionBookEditor(
                        entries = com.zilo1002.cangxia.data.templates.CollectionBook.parse(bodyState.text),
                        photoOf = { a -> attachments.firstOrNull { it.anchorId == a }?.path },
                        onChange = { setCollectionEntries(it) },
                        onPickImage = { row ->
                            val have = com.zilo1002.cangxia.data.templates.CollectionBook.parse(bodyState.text).getOrNull(row)?.anchors?.size ?: 0
                            val room = com.zilo1002.cangxia.data.templates.CollectionBook.MAX_PHOTOS - have
                            if (room <= 0) Toast.makeText(context, context.getString(R.string.collection_max_images, com.zilo1002.cangxia.data.templates.CollectionBook.MAX_PHOTOS), Toast.LENGTH_SHORT).show()
                            else templateImagePicker.launchManyMedia("page:$row", room)
                        },
                        onClearImages = { row -> clearCollectionImages(row) },
                        onRemoveMedia = { row, media -> removeCollectionMedia(row, media) },
                        onRemovePage = { row -> removeCollectionPage(row) },
                        textColor = effectiveTextColor,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                } else if (!useBlockLayout) {
                    TextField(
                        value = bodyState,
                        onValueChange = { onBodyChange(it) },
                        visualTransformation = singleFieldTransformation,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.editor_body_hint),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = textFontFamily,
                                    fontWeight = textFontWeight,
                                ),
                                color = hintColor,
                            )
                        },
                        textStyle = paperStyle(MaterialTheme.typography.bodyLarge.copy(
                            color = effectiveTextColor,
                            fontFamily = textFontFamily,
                            fontWeight = textFontWeight,
                            fontSize = fontSizeSp.sp,
                            textAlign = textAlignment,
                        )),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 640.dp)
                            .padding(if (backgroundKey == "plantBorder") 26.dp else 0.dp)
                            // 2.5.5.7: 圣诞编辑页上下留白带（串灯姜饼人圣诞帽在上、松果礼物在下）不进正文行。
                            .padding(top = if (CangxiaPalettes.current.isChristmasB && (scenePaperColors != null || globalPaperColors != null)) 54.dp else 0.dp, bottom = if (CangxiaPalettes.current.isChristmasB && (scenePaperColors != null || globalPaperColors != null)) 52.dp else 0.dp)
                            .padding(horizontal = paperWriting.sidePaddingDp.dp)
                            .then(paperRuleModifier)
                            // 2.2.9: typing / deleting keeps the cursor's line in view.
                            .followCursor(bodyState, paperStyle(MaterialTheme.typography.bodyLarge.copy(fontFamily = textFontFamily, fontWeight = textFontWeight, fontSize = fontSizeSp.sp, textAlign = textAlignment)), singleFieldTransformation),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { rulesBelowPx = it.height.toFloat() }
                            .padding(if (backgroundKey == "plantBorder") 26.dp else 0.dp)
                            .padding(horizontal = paperWriting.sidePaddingDp.dp)
                            // 2.2.6: on 版面适配纸 the blocks carry no top / bottom padding (they sit on the grid), so the
                            // page keeps its 16 dp top margin here.
                            .padding(top = if (CangxiaPalettes.current.isChristmasB && (scenePaperColors != null || globalPaperColors != null)) 54.dp else if (rulingSpec != null) 16.dp else 0.dp).padding(bottom = if (CangxiaPalettes.current.isChristmasB && (scenePaperColors != null || globalPaperColors != null)) 52.dp else 0.dp),
                    ) {
                        // 2.5.1.2: one text segment field and one inline media block, shared by the
                        // plain stack and the wrap pairings below, same field key / tracker / block as before.
                        @Composable
                        fun SegmentTextField(
                            segmentIndex: Int,
                            segment: com.zilo1002.cangxia.data.InlineMediaSegment,
                            // 2.5.7.5 四周/紧密 split: one chunk of the segment (beside the picture
                            // or full-width below it). The chunk splices into the body at
                            // segment.start + startOffset; keySuffix keeps the two chunk fields'
                            // identity (and edit trackers) apart.
                            textOverride: String? = null,
                            startOffset: Int = 0,
                            keySuffix: String = "",
                        ) {
                                val shownText = textOverride ?: segment.text ?: segment.token.orEmpty()
                                val sourceStart = (segment.start + startOffset).coerceIn(0, bodyState.text.length)
                                val sourceEnd = if (textOverride != null) (sourceStart + shownText.length).coerceIn(sourceStart, bodyState.text.length)
                                    else segment.endExclusive.coerceIn(sourceStart, bodyState.text.length)
                                val globalSelection = bodyState.selection
                                val localStart = (globalSelection.start - sourceStart).coerceIn(0, shownText.length)
                                val localEnd = (globalSelection.end - sourceStart).coerceIn(0, shownText.length)
                                val fieldKey = segmentFieldKeys[segmentIndex] + keySuffix
                                androidx.compose.runtime.key(fieldKey) {
                                    // 2.0.7: the keyboard can send several edits before the next recomposition (vivo
                                    // types （ then ） for a pair). Each edit must splice into where the previous one
                                    // left this block, not into the range captured at the last recomposition, or the
                                    // second edit doubles the first: （）（.
                                    val tracker = remember { SegmentEditTracker() }
                                    tracker.start = sourceStart
                                    tracker.end = sourceEnd
                                    ParaTextField(
                                        // 2.0.6: keep the keyboard's composing range. Dropping it made keyboards that pair
                                        // brackets (（ → （）) restart input and type the pair again: （）（.
                                        value = TextFieldValue(
                                            text = shownText,
                                            selection = TextRange(localStart, localEnd),
                                            composition = localComposition(bodyState.composition, sourceStart, sourceEnd),
                                        ),
                                        // 2.2.6: a block that shares its first / last line with a picture or divider has no
                                        // empty field there, so no grey example is shown on it.
                                        visualTransformation = withFieldHints(
                                            formattedTransformation(segmentLines[segmentIndex] + (segment.text ?: "").take(startOffset).count { it == '\n' }, sourceStart, lineAlign, paraSpec, softPaper),
                                            continuesBefore = sourceStart > 0 && bodyState.text[sourceStart - 1] != '\n',
                                            continuesAfter = sourceEnd < bodyState.text.length && bodyState.text[sourceEnd] != '\n',
                                        ),
                                        firstLine = segmentLines[segmentIndex] + (segment.text ?: "").take(startOffset).count { it == '\n' },
                                        backgrounds = paraSpec.backgrounds,
                                        onValueChange = { localValue ->
                                            val sourceStart = tracker.start
                                            val updated = tracker.splice(bodyState.text, localValue.text)
                                            val selection = TextRange(
                                                (sourceStart + localValue.selection.start).coerceIn(0, updated.length),
                                                (sourceStart + localValue.selection.end).coerceIn(0, updated.length),
                                            )
                                            val composition = localValue.composition?.let { range ->
                                                TextRange(
                                                    (sourceStart + range.start).coerceIn(0, updated.length),
                                                    (sourceStart + range.end).coerceIn(0, updated.length),
                                                )
                                            }
                                            onBodyChange(TextFieldValue(updated, selection, composition))
                                            // A continued bullet adds text inside this block too.
                                            tracker.end += bodyState.text.length - updated.length
                                        },
                                        // 2.2.6: 「写点什么…」 only while line 1 is truly empty — a picture put on line 1 fills it.
                                        placeholder = if (segmentIndex == 0 && startOffset == 0 && shownText.isEmpty() && com.zilo1002.cangxia.data.PlaceholderRules.showsBodyHint(bodyState.text)) {
                                            { Text(stringResource(R.string.editor_body_hint), style = MaterialTheme.typography.bodyLarge.copy(fontFamily = textFontFamily, fontWeight = textFontWeight), color = hintColor) }
                                        } else null,
                                        textStyle = paperStyle(MaterialTheme.typography.bodyLarge.copy(
                                            color = effectiveTextColor,
                                            fontFamily = textFontFamily,
                                            fontWeight = textFontWeight,
                                            fontSize = fontSizeSp.sp,
                                            textAlign = textAlignment,
                                        )),
                                        modifier = Modifier.fillMaxWidth(),
                                        ruling = rulingSpec,
                                        cursorColor = if (paperMinimalFollow || (sceneRuleRgb != null && scenePaletteEarly.isLighthouseLetter)) com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.accent else null,
                                        onToggleChoice = { localAt ->
                                            val at = sourceStart + localAt
                                            com.zilo1002.cangxia.data.ChoiceMarks.toggleAt(bodyState.text, at)?.let { ticked ->
                                                bodyState = bodyState.copy(text = ticked)
                                            }
                                        },
                                    )
                                }
                        }
                        // Continuous wrap run: text before, beside and below each
                        // floating picture/table is ONE field (one cursor/selection/
                        // IME). The run merges the preceding text segment, every
                        // consecutive wrap media + following text segment; float
                        // tokens are held as insertion offsets and spliced back
                        // into the body on edit (WrapMergeTracker), so the stored
                        // body is unchanged. No above/beside/below partition.
                        @Composable
                        fun ContinuousWrapRun(
                            firstSegmentIndex: Int,
                            // (media segment index, item, width fraction, gap dp, onRight)
                            medias: List<WrapRunMedia>,
                            mediaSlot: @Composable BoxScope.(Int, Float) -> Unit,
                        ) {
                            val firstSeg = bodySegments[firstSegmentIndex]
                            val startsWithText = firstSeg.anchorId == null && firstSeg.divider == null
                            val textSegments = ArrayList<com.zilo1002.cangxia.data.InlineMediaSegment>()
                            if (startsWithText) textSegments += firstSeg
                            for (media in medias) { val mediaIndex = media.segmentIndex
                                bodySegments.getOrNull(mediaIndex + 1)?.let { textSegments += it }
                            }
                            val runStart = firstSeg.start.coerceIn(0, bodyState.text.length)
                            val mergedText = textSegments.joinToString("") { it.text.orEmpty() }
                            val tokens = medias.map { bodySegments[it.segmentIndex].token.orEmpty() }
                            val insertions = ArrayList<Int>()
                            var acc = if (startsWithText) (firstSeg.text.orEmpty()).length else 0
                            for (media in medias) { val mediaIndex = media.segmentIndex
                                insertions += acc
                                acc += (bodySegments.getOrNull(mediaIndex + 1)?.text.orEmpty()).length
                            }
                            val runKey = medias.joinToString("-") { it.item.anchorId ?: it.segmentIndex.toString() }
                            val tracker = remember(runKey) { com.zilo1002.cangxia.data.WrapMergeTracker() }
                            tracker.sync(runStart, tokens, insertions, mergedText, bodyState.text)
                            val wrapDensity = LocalDensity.current
                            // Seed from the shared geometry cache so the first
                            // frame after reader -> editor already reserves the
                            // picture band (height 0 painted text under it).
                            val rowW = wrapRowWidths[runKey]
                                ?: com.zilo1002.cangxia.ui.editor.features.WrapMediaGeometryCache.rowWidth(runKey) ?: 0
                            // Marks/highlights are body offsets; shift them into
                            // merged coordinates (tokens removed) for drawing.
                            val mergedPara = remember(paraSpec, runStart, tokens, insertions) {
                                fun shift(rangeStart: Int, rangeEnd: Int): Pair<Int, Int> {
                                    val a = com.zilo1002.cangxia.data.WrapFlowMerge.localOffset(runStart, tokens, insertions, rangeStart)
                                    val b = com.zilo1002.cangxia.data.WrapFlowMerge.localOffset(runStart, tokens, insertions, rangeEnd)
                                    return a to maxOf(a, b)
                                }
                                paraSpec.copy(
                                    highlights = paraSpec.highlights.map { h -> val (a, b) = shift(h.start, h.end); h.copy(start = a, end = b) },
                                    marks = paraSpec.marks.map { m -> val (a, b) = shift(m.start, m.end); m.copy(start = a, end = b) },
                                )
                            }
                            val globalSelection = bodyState.selection
                            WrapTextField(
                                value = TextFieldValue(
                                    text = mergedText,
                                    selection = TextRange(
                                        tracker.localOffset(globalSelection.start).coerceIn(0, mergedText.length),
                                        tracker.localOffset(globalSelection.end).coerceIn(0, mergedText.length),
                                    ),
                                    composition = bodyState.composition?.let { comp ->
                                        val a = tracker.localOffset(comp.start)
                                        val b = tracker.localOffset(comp.end)
                                        if (comp.start < runStart || a > mergedText.length) null
                                        else TextRange(a.coerceIn(0, mergedText.length), b.coerceIn(0, mergedText.length))
                                    },
                                ),
                                onValueChange = { localValue ->
                                    val updated = tracker.splice(bodyState.text, localValue.text, localValue.selection.start)
                                    val selection = TextRange(
                                        tracker.bodyOffset(localValue.selection.start).coerceIn(0, updated.length),
                                        tracker.bodyOffset(localValue.selection.end).coerceIn(0, updated.length),
                                    )
                                    val composition = localValue.composition?.let { range ->
                                        TextRange(
                                            tracker.bodyOffset(range.start).coerceIn(0, updated.length),
                                            tracker.bodyOffset(range.end).coerceIn(0, updated.length),
                                        )
                                    }
                                    onBodyChange(TextFieldValue(updated, selection, composition))
                                },
                                textStyle = paperStyle(MaterialTheme.typography.bodyLarge.copy(
                                    color = effectiveTextColor,
                                    fontFamily = textFontFamily,
                                    fontWeight = textFontWeight,
                                    fontSize = fontSizeSp.sp,
                                    textAlign = textAlignment,
                                )),
                                firstLine = segmentLines[firstSegmentIndex],
                                segmentStart = 0,
                                align = lineAlign,
                                para = mergedPara,
                                exclusions = medias.mapIndexed { i, media -> val item = media.item; val frac = media.fraction; val gapDp = media.gapDp; val onRight = media.onRight
                                    WrapExclusion(
                                        insertionOffset = insertions[i],
                                        // Media slot is at the paper edge, flow text starts 16dp in:
                                        // subtract that inset or beside-text is 16dp narrower than
                                        // the same text in the plain field (paper must not shrink).
                                        widthPx = if (media.kind != com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BESIDE) 0
                                            else if (rowW > 0) ((rowW * frac).toInt() + with(wrapDensity) { (gapDp - 16).dp.toPx() }.toInt()).coerceAtLeast(0) else 0,
                                        heightPx = wrapMediaHeights[item.anchorId ?: "seg${media.segmentIndex}"]
                                            ?: com.zilo1002.cangxia.ui.editor.features.wrapEstimatedMediaHeightPx(
                                                com.zilo1002.cangxia.ui.editor.features.WrapMediaGeometryCache.aspect(item.anchorId ?: "seg${media.segmentIndex}")
                                                    ?: com.zilo1002.cangxia.ui.editor.features.WrapMediaGeometryCache.aspect(item.path),
                                                (rowW * frac).toInt(),
                                            ),
                                        mediaOnRight = onRight,
                                        kind = media.kind,
                                    )
                                },
                                mediaSlot = { index, topPx -> mediaSlot(index, topPx) },
                                cursorColor = CangxiaPalettes.current.accent,
                                selectionColor = CangxiaPalettes.current.accent.copy(alpha = .30f),
                                placeholder = if (runStart == 0 && mergedText.isEmpty() && com.zilo1002.cangxia.data.PlaceholderRules.showsBodyHint(bodyState.text)) {
                                    { Text(stringResource(R.string.editor_body_hint), style = MaterialTheme.typography.bodyLarge.copy(fontFamily = textFontFamily, fontWeight = textFontWeight), color = hintColor) }
                                } else null,
                                onToggleChoice = { localAt ->
                                    com.zilo1002.cangxia.data.ChoiceMarks.toggleAt(bodyState.text, tracker.bodyOffset(localAt))?.let { ticked ->
                                        bodyState = bodyState.copy(text = ticked)
                                    }
                                },
                                // Same inset as ParaTextField, so inserting media never
                                // changes the text width / paper scale (any paper size).
                                horizontalPadDp = 16.dp,
                                verticalPadDp = if (rulingSpec == null) 16.dp else 0.dp,
                            )
                        }
                        @Composable
                        fun SegmentMedia(item: EditorAttachment, fillWidth: Boolean) {
                                val attachmentIndex = attachments.indexOfFirst { it.anchorId == item.anchorId }
                                EditorAttachmentBlock(
                                    item = item,
                                    onDelete = { removeAttachment(attachmentIndex) },
                                    onTransformChange = { scale, rotation, x, y ->
                                        attachments.getOrNull(attachmentIndex)?.let { current ->
                                            attachments[attachmentIndex] = current.copy(
                                                scale = scale, rotation = rotation, offsetX = x, offsetY = y,
                                            )
                                        }
                                    },
                                    onLayoutChange = { layout ->
                                        attachments.getOrNull(attachmentIndex)?.let { current -> attachments[attachmentIndex] = current.copy(layout = layout) }
                                    },
                                    captionColor = effectiveTextColor.copy(alpha = .72f),
                                    selected = selectedMedia == item.mediaKey,
                                    onSelect = { selectedMedia = item.mediaKey },
                                    onDeselect = { selectedMedia = null },
                                    onPositioned = { mediaCoordinates[item.mediaKey] = it },
                                    fillWidth = fillWidth,
                                    onTableChange = { encoded ->
                                        attachments.getOrNull(attachmentIndex)?.let { current ->
                                            attachments[attachmentIndex] = current.copy(extra = encoded)
                                        }
                                    },
                                    onTableLayerChange = { delta -> item.anchorId?.let { moveTableLayer(it, delta) } },
                                    tableTextColor = effectiveTextColor,
                                    tableSelection = item.anchorId?.let { tableSelections[it] },
                                    onTableSelectionChange = { range ->
                                        item.anchorId?.let { activeTableKey = it; tableSelections[it] = range }
                                    },
                                    onTableActivate = { activeTableKey = item.anchorId; focusManager.clearFocus(force = true); keyboard?.hide() },
                                    tableActive = activeTableKey != null && activeTableKey == item.anchorId,
                                    onTableOpenTools = { activeTableKey = item.anchorId; focusManager.clearFocus(force = true); keyboard?.hide(); tableToolsOpen = true },
                                )
                        }
                        // A wrap float (四周/紧密 picture or beside table) at segment
                        // [index], or null. Needs a following text segment to flow.
                        fun wrapRunMediaAt(index: Int): WrapRunMedia? {
                            val seg = bodySegments.getOrNull(index) ?: return null
                            val item = seg.anchorId?.let { attachmentsByAnchor[it] } ?: return null
                            bodySegments.getOrNull(index + 1)
                                ?.takeIf { it.anchorId == null && it.divider == null } ?: return null
                            // EVERY wrap mode joins the one continuous flow
                            // （不论怎么环绕都不分区）: beside narrows, 上下/嵌入
                            // reserve a band, 置底 runs text over the picture.
                            return when {
                                item.kind in setOf("photo", "gif") -> WrapRunMedia(
                                    index, item,
                                    com.zilo1002.cangxia.data.MediaWrapLayout.flowFraction(item.layout),
                                    com.zilo1002.cangxia.data.MediaWrapLayout.besideGapDp(item.layout),
                                    com.zilo1002.cangxia.data.MediaWrapLayout.mediaOnRight(item.layout),
                                    com.zilo1002.cangxia.data.MediaWrapLayout.flowKind(item.layout),
                                    item.layout.align,
                                )
                                item.kind == "table" -> {
                                    val wf = com.zilo1002.cangxia.data.NoteTableData.decode(item.extra)
                                        ?.widthFraction ?: com.zilo1002.cangxia.data.NoteTableData.DEFAULT_WIDTH_FRACTION
                                    WrapRunMedia(
                                        index, item, wf, 12, false,
                                        if (wf >= 0.999f) com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BLOCK
                                        else com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BESIDE,
                                    )
                                }
                                else -> null
                            }
                        }
                        var segmentIndex = 0
                        while (segmentIndex < bodySegments.size) {
                            val segment = bodySegments[segmentIndex]
                            val inlineItem = segment.anchorId?.let { attachmentsByAnchor[it] }
                            val divider = segment.divider
                            val pairedText = bodySegments.getOrNull(segmentIndex + 1)
                                ?.takeIf { it.anchorId == null && it.divider == null }
                            val pairing = if (inlineItem != null && pairedText != null && inlineItem.kind in setOf("photo", "gif")) {
                                com.zilo1002.cangxia.data.MediaWrapLayout.pairing(inlineItem.layout)
                            } else com.zilo1002.cangxia.data.MediaWrapLayout.Pairing.STACKED
                            // Wrap run: preceding text + (float + following text)+ in
                            // ONE field. Starts at a text segment whose next segment
                            // is a wrap float, or directly at a wrap float whose
                            // preceding text was consumed by an earlier block
                            // （置底式）. Consecutive floats sharing a text segment
                            // join the same run — no double merge, no partition.
                            val runMedias = ArrayList<WrapRunMedia>()
                            var runCursor = if (segment.anchorId == null && segment.divider == null) segmentIndex + 1 else segmentIndex
                            while (true) {
                                val media = wrapRunMediaAt(runCursor) ?: break
                                runMedias += media
                                runCursor += 2
                            }
                            if (runMedias.isNotEmpty()) {
                                val runKey = runMedias.joinToString("-") { it.item.anchorId ?: it.segmentIndex.toString() }
                                val wrapDensity = LocalDensity.current
                                androidx.compose.runtime.key(
                                    "wrap-run-" + runMedias.joinToString("-") {
                                        (it.item.anchorId ?: it.segmentIndex).toString() + it.item.layout.wrap.key + if (it.onRight) "r" else "l"
                                    },
                                ) {
                                    Box(Modifier.fillMaxWidth().paperRowsBlock(rulingSpec)
                                        .onSizeChanged {
                                            com.zilo1002.cangxia.ui.editor.features.WrapMediaGeometryCache.recordRowWidth(runKey, it.width)
                                            if (kotlin.math.abs((wrapRowWidths[runKey] ?: 0) - it.width) > 2) wrapRowWidths[runKey] = it.width
                                        }) {
                                        ContinuousWrapRun(
                                            firstSegmentIndex = segmentIndex,
                                            medias = runMedias,
                                            mediaSlot = { index, topPx ->
                                                val media = runMedias[index]
                                                val mediaKey = media.item.anchorId ?: "seg${media.segmentIndex}"
                                                Box(
                                                    Modifier.fillMaxWidth(media.fraction)
                                                        .align(when {
                                                            media.kind == com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BESIDE ->
                                                                if (media.onRight) Alignment.TopEnd else Alignment.TopStart
                                                            media.align == com.zilo1002.cangxia.data.MediaAlign.RIGHT -> Alignment.TopEnd
                                                            media.align == com.zilo1002.cangxia.data.MediaAlign.LEFT -> Alignment.TopStart
                                                            else -> Alignment.TopCenter
                                                        })
                                                        .offset(y = with(wrapDensity) { topPx.toDp() })
                                                        .onSizeChanged {
                                                            com.zilo1002.cangxia.ui.editor.features.WrapMediaGeometryCache.recordMedia(mediaKey, it.width, it.height)
                                                            if (kotlin.math.abs((wrapMediaHeights[mediaKey] ?: 0) - it.height) > 2) wrapMediaHeights[mediaKey] = it.height
                                                        },
                                                ) {
                                                    SegmentMedia(media.item, fillWidth = true)
                                                }
                                            },
                                        )
                                    }
                                }
                                segmentIndex = runCursor
                                continue
                            }
                            if (divider != null) Box(Modifier.fillMaxWidth().paperRowsBlock(rulingSpec)) {
                                EditorDividerBlock(
                                    divider = divider,
                                    selected = selectedDivider == segment.start,
                                    onSelect = { selectedDivider = if (selectedDivider == segment.start) null else segment.start },
                                    onDelete = { removeDivider(segment.start, segment.endExclusive) },
                                )
                            } else if (inlineItem != null && pairing == com.zilo1002.cangxia.data.MediaWrapLayout.Pairing.BEHIND) {
                                Box(Modifier.fillMaxWidth().paperRowsBlock(rulingSpec)) {
                                    SegmentMedia(inlineItem, fillWidth = false)
                                    SegmentTextField(segmentIndex + 1, pairedText!!)
                                }
                                segmentIndex += 2
                                continue
                            } else if (inlineItem != null && inlineItem.kind == "table") {
                                val tableWf = com.zilo1002.cangxia.data.NoteTableData.decode(inlineItem.extra)
                                    ?.widthFraction ?: com.zilo1002.cangxia.data.NoteTableData.DEFAULT_WIDTH_FRACTION
                                Box(Modifier.fillMaxWidth().paperRowsBlock(rulingSpec)) {
                                    Box(Modifier.fillMaxWidth(tableWf)) { SegmentMedia(inlineItem, fillWidth = true) }
                                }
                            } else if (inlineItem != null) Box(Modifier.fillMaxWidth().paperRowsBlock(rulingSpec)) {
                                SegmentMedia(inlineItem, fillWidth = false)
                            } else {
                                SegmentTextField(segmentIndex, segment)
                            }
                            segmentIndex += 1
                        }
                    }
                }
                if (backgroundKey == "plantBorder") PlantBorderDecoration(Modifier.matchParentSize())
                StickerLayerView(
                    stickers = stickers,
                    modifier = Modifier.matchParentSize(),
                    editable = true,
                    selectedId = selectedSticker,
                    onSelect = { selectedSticker = it; selectedMedia = null },
                    onChange = { changed -> stickers = stickers.map { if (it.id == changed.id) changed else it } },
                    onDelete = { id -> stickers = stickers.filterNot { it.id == id }; selectedSticker = null },
                    hitArea = stickerHit,
                    onDoubleTapSticker = { doodleSticker = it },
                )
            }
            if (showBodyError) {
                ThemeText(
                    text = stringResource(R.string.editor_body_required),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CangxiaAccentDark,
                    modifier = Modifier.padding(vertical = 8.dp),
                backgroundForOutline = if (hasPhoto) photoColors?.scrim ?: pageBackground else pageBackground,)
            }
            if (fallbackAttachmentIndexes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                ThemeText(
                    text = tr(R.string.unanchored_attachments),
                    style = MaterialTheme.typography.labelMedium,
                    color = hintColor,
                backgroundForOutline = if (hasPhoto) photoColors?.scrim ?: pageBackground else pageBackground,)
                Spacer(modifier = Modifier.height(8.dp))
                for (index in fallbackAttachmentIndexes) {
                    val item = attachments[index]
                    // Unanchored table keeps its corner-drag width too.
                    val fallbackWf = if (item.kind == "table") {
                        com.zilo1002.cangxia.data.NoteTableData.decode(item.extra)?.widthFraction
                            ?: com.zilo1002.cangxia.data.NoteTableData.DEFAULT_WIDTH_FRACTION
                    } else 1f
                    Box(Modifier.fillMaxWidth(fallbackWf)) {
                    EditorAttachmentBlock(
                        item = item,
                        onDelete = { removeAttachment(index) },
                        onTransformChange = { scale, rotation, x, y ->
                            attachments.getOrNull(index)?.let { current ->
                                attachments[index] = current.copy(scale = scale, rotation = rotation, offsetX = x, offsetY = y)
                            }
                        },
                        onLayoutChange = { layout ->
                            attachments.getOrNull(index)?.let { current -> attachments[index] = current.copy(layout = layout) }
                        },
                        selected = selectedMedia == item.mediaKey,
                        onSelect = { selectedMedia = item.mediaKey },
                        onDeselect = { selectedMedia = null },
                        onPositioned = { mediaCoordinates[item.mediaKey] = it },
                        onTableChange = { encoded ->
                            attachments.getOrNull(index)?.let { current ->
                                attachments[index] = current.copy(extra = encoded)
                            }
                        },
                        onTableLayerChange = { delta -> item.anchorId?.let { moveTableLayer(it, delta) } },
                        tableTextColor = effectiveTextColor,
                        tableSelection = item.anchorId?.let { tableSelections[it] },
                        onTableSelectionChange = { range ->
                            item.anchorId?.let { activeTableKey = it; tableSelections[it] = range }
                        },
                        onTableActivate = { activeTableKey = item.anchorId; focusManager.clearFocus(force = true); keyboard?.hide() },
                        tableActive = activeTableKey != null && activeTableKey == item.anchorId,
                        onTableOpenTools = { activeTableKey = item.anchorId; focusManager.clearFocus(force = true); keyboard?.hide(); tableToolsOpen = true },
                    )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            // Room under the last line, so the cursor handle can be dragged to the very end.
            Spacer(modifier = Modifier.height(120.dp))
            // 2.5.2.8 上班猫奶油粉: 纸面左下角一杯冒着热气的搪瓷小杯（雾蓝），只在该主题、纸面底部出现。
            if (com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == "desk_cream_pink") {
                com.zilo1002.cangxia.ui.theme.DeskMug(Modifier.padding(start = 20.dp))
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
        // 2.2.7 字数: live, small and muted at the bottom left of the page, above the toolbar / keyboard.
        val wordCount by remember { androidx.compose.runtime.derivedStateOf { com.zilo1002.cangxia.data.WordCount.ofBody(bodyState.text) } }
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.BottomStart) {
            ThemeText(
                text = stringResource(R.string.word_count, wordCount),
                style = MaterialTheme.typography.labelSmall,
                color = hintColor,
                modifier = Modifier
                    .padding(start = 12.dp, bottom = 6.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .background(if (hasPhoto) Color.Transparent else pageBackground.copy(alpha = .85f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            backgroundForOutline = if (hasPhoto) photoColors?.scrim ?: pageBackground else pageBackground.copy(alpha = .85f),)
        }
        // Floating 表格工具 bar lives under the selected table itself (TableBlockView
        // overlay); here only its operations sheet + cell edit dialog are hosted.
        val activeTable = attachments.firstOrNull { it.kind == "table" && it.anchorId == activeTableKey }
        if (activeTable != null && panel == null) {
            val activeData = com.zilo1002.cangxia.data.NoteTableData.decode(activeTable.extra)
            val activeRange = activeTable.anchorId?.let { tableSelections[it] }
                ?: com.zilo1002.cangxia.ui.editor.features.TableCellRange(0 to 0, 0 to 0)
            if (tableToolsOpen && activeData != null) {
                val activeIndex = attachments.indexOfFirst { it.anchorId == activeTable.anchorId }
                com.zilo1002.cangxia.ui.theme.ThemedModalBottomSheet(
                    onDismissRequest = { tableToolsOpen = false },
                    sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
                ) {
                    Column(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    ) {
                        ThemeText(
                            tr(R.string.table_tools) + "  ·  " + tr(R.string.table_selected_count, activeRange.count(activeData.rows, activeData.cols)),
                            style = MaterialTheme.typography.titleMedium,
                            backgroundForOutline = MaterialTheme.colorScheme.surface,
                        )
                        Spacer(Modifier.height(10.dp))
                        com.zilo1002.cangxia.ui.editor.features.TableToolsPanel(
                            data = activeData,
                            range = activeRange,
                            onRangeChange = { range ->
                                activeTable.anchorId?.let { tableSelections[it] = range }
                            },
                            onChange = { table ->
                                attachments.getOrNull(activeIndex)?.let { current ->
                                    attachments[activeIndex] = current.copy(extra = table.encode())
                                }
                            },
                            onDelete = {
                                if (activeIndex >= 0) removeAttachment(activeIndex)
                                tableToolsOpen = false
                            },
                            onLayerChange = { delta -> activeTable.anchorId?.let { moveTableLayer(it, delta) } },
                            onEditCell = { tableEditing = true },
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
            if (tableEditing && activeData != null) {
                val activeIndex = attachments.indexOfFirst { it.anchorId == activeTable.anchorId }
                val anchor = activeData.anchorOf(
                    minOf(activeRange.start.first, activeRange.end.first).coerceIn(0, activeData.rows - 1),
                    minOf(activeRange.start.second, activeRange.end.second).coerceIn(0, activeData.cols - 1),
                ) ?: (0 to 0)
                com.zilo1002.cangxia.ui.editor.features.TableCellEditDialog(
                    data = activeData,
                    anchor = anchor,
                    onChange = { table ->
                        attachments.getOrNull(activeIndex)?.let { current ->
                            attachments[activeIndex] = current.copy(extra = table.encode())
                        }
                    },
                    onDismiss = { tableEditing = false },
                )
            }
        }
        }
    }
    // 1.8.9: the emoji / sticker being dragged out of its panel, above everything.
    StickerDragGhost(stickerDrag) { layoutRefs[0] }
    // 2.5.2.8 上班猫奶油粉保存喷发覆盖层（纯装饰、不拦截点击）。
    if (deskSaveBurst) {
        com.zilo1002.cangxia.ui.theme.DeskSaveBurst(Modifier.fillMaxSize()) { deskSaveBurst = false }
    }
    }
    }

    // 2.5.1.1 照片定位询问: one at a time from the queue; the note already keeps its first place.
    pendingPlaceAsks.firstOrNull()?.let { ask ->
        AlertDialog(
            onDismissRequest = { pendingPlaceAsks.removeAt(0) },
            title = { CleanDialogWindow(); ThemeText(tr(R.string.photo_location_insert_title), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = { ThemeText(tr(R.string.photo_location_insert_message) + "\n" + com.zilo1002.cangxia.data.PhotoLocationStore.labelFor(ask.lat, ask.lng, ask.name), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { pendingPlaceAsks.removeAt(0); applyNotePlace(ask) }) { ThemeText(tr(R.string.photo_location_insert_action), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { pendingPlaceAsks.removeAt(0) }) { ThemeText(tr(R.string.photo_location_not_insert_action), backgroundForOutline = MaterialTheme.colorScheme.surface) }
            },
        )
    }

    doodleSticker?.let { sticker ->
        com.zilo1002.cangxia.ui.theme.ThemedModalBottomSheet(
            onDismissRequest = { doodleSticker = null },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            DrawingPad(
                initialMode = "sticker",
                overlayMode = true,
                fixedAspect = if (sticker.h > 0f) sticker.w / sticker.h else null,
                background = {
                    com.zilo1002.cangxia.ui.editor.features.StickerContent(sticker.kind, sticker.value, sticker.flip, Modifier.fillMaxSize())
                },
                onDrawingSaved = { fileName, _ ->
                    sessionFiles += fileName
                    stickers = stickers.map { if (it.id == sticker.id) it.copy(doodle = fileName) else it }
                    doodleSticker = null
                },
                onDismiss = { doodleSticker = null },
            )
        }
    }

    if (showDraftPreview) {
        EditorDraftPreviewDialog(
            title = title,
            body = bodyState.text,
            createdAt = createdAt,
            attachments = attachments,
            pageBackground = pageBackground,
            backgroundKey = backgroundKey,
            envelopeBackgroundPath = envelopeBackgroundPath,
            effectiveTextColor = effectiveTextColor,
            hintColor = hintColor,
            textFontFamily = textFontFamily,
            textFontWeight = textFontWeight,
            fontSizeSp = fontSizeSp,
            textAlignment = textAlignment,
            lineAlign = lineAlign,
            paraStyle = paraSpec,
            onDismiss = { showDraftPreview = false },
            focusX = envelopeCropX,
            focusY = envelopeCropY,
            stickers = stickers,
        )
    }

    if (showCreatedDatePicker) {
        CreatedDatePickerDialog(
            createdAt = createdAt,
            localZone = localZone,
            onDatePicked = { picked ->
                // 2.5.5.8: choosing a date moves straight into the time wheels; nothing is written
                // until the time is confirmed — cancelling there discards the picked date too.
                pendingCreatedAt = picked
                timeInput = com.zilo1002.cangxia.util.clockTimeText(picked, localZone)
                timeInputError = false
                showCreatedTimeDialog = true
            },
            onDismiss = { showCreatedDatePicker = false },
        )
    }
    if (showCreatedTimeDialog) {
        CreatedTimeDialog(
            timeInput = timeInput,
            timeInputError = timeInputError,
            onTimeInputChange = { timeInput = it; timeInputError = false },
            onConfirm = {
                val updated = applyClockTime(timeInput, pendingCreatedAt ?: createdAt, localZone)
                if (updated == null) timeInputError = true else {
                    createdAt = updated
                    timestampEdited = true
                    pendingCreatedAt = null
                    showCreatedTimeDialog = false
                }
            },
            onDismiss = { showCreatedTimeDialog = false; pendingCreatedAt = null },
        )
    }
    if (showWarehousePicker) {
        val targets = mutableListOf(0L to tr(R.string.drawer_all))
        for (w in com.zilo1002.cangxia.data.WarehouseTree.childrenOf(warehouses, 0L)) {
            targets += w.id to w.name
            for (child in com.zilo1002.cangxia.data.WarehouseTree.childrenOf(warehouses, w.id)) {
                targets += child.id to (w.name + " / " + child.name)
            }
        }
        EditorWarehousePickerDialog(
            targets = targets,
            currentId = noteWarehouseId ?: selectedWarehouse,
            onDismiss = { showWarehousePicker = false },
            onPick = { id ->
                showWarehousePicker = false
                switchWarehouse(id)
            },
            onCreateNew = { name ->
                showWarehousePicker = false
                val clean = name.trim()
                if (clean.isNotEmpty()) {
                    scope.launch {
                        // A same-name top-level warehouse already exists: switch into it instead of
                        // creating a duplicate, so the pick stays unambiguous. A genuinely new
                        // warehouse lands in the same list the home left menu reads, so it shows
                        // there at once — and travels in backups with the note's warehouseId.
                        val existing = warehouses.firstOrNull { it.parentId == 0L && it.name == clean }
                        val id = existing?.id ?: viewModel.createWarehouse(clean, 0L)
                        switchWarehouse(id)
                    }
                }
            },
        )
    }

    when (sheet) {
        "voice" -> VoiceRecorderSheet(
            onVoiceSaved = { fileName, durationSec ->
                insertInlineAttachment(
                    EditorAttachment(
                        kind = "voice",
                        path = fileName,
                        extra = durationSec.toString(),
                    ),
                )
                sheet = null
            },
            onDismiss = { sheet = null },
        )
        "drawChooser" -> DrawModeChooserSheet(
            onPick = { mode ->
                drawMode = mode
                sheet = "drawing"
            },
            onDismiss = { sheet = null },
        )
        "drawing" -> com.zilo1002.cangxia.ui.theme.ThemedModalBottomSheet(
            onDismissRequest = { sheet = null },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            DrawingPad(
                initialMode = drawMode,
                onDrawingSaved = { fileName, mode ->
                    sheet = null
                    // 1.9.0: a drawn sticker floats over the letter like any sticker; a drawn picture is inserted
                    // like a picture from the media library (same floating toolbar, layouts and caption).
                    if (mode == "sticker") { sessionFiles += fileName; placeSticker(PlacedSticker.KIND_DRAWN, fileName, null) }
                    else insertInlineAttachment(EditorAttachment(kind = "photo", path = fileName))
                },
                onDismiss = { sheet = null },
            )
        }
        "paper" -> BackgroundPickerSheet(
            selectedKey = backgroundKey,
            selectedPaperSize = foldPaperSize,
            onSelected = { backgroundKey = it },
            onPaperSizeSelected = { foldPaperSize = it },
            onDismiss = { sheet = null },
            ruleColor = paraSpec.ruleColor,
            ruleWidth = paraSpec.ruleWidth,
            onRuleStyleChange = { color, width -> paraStyle = paraSpec.copy(ruleColor = color, ruleWidth = width).encode() },
        )
        "noteBackground" -> NoteBackgroundPickerSheet(
            colorHex = runCatching { android.graphics.Color.parseColor(backgroundKey.removePrefix("custom:")) }.fold(
                onSuccess = { "#%06X".format(it and 0xFFFFFF) }, onFailure = { "#FBFAF6" },
            ),
            imageSelected = backgroundKey == "photo" && envelopeBackgroundPath.isNotBlank(),
            focusX = envelopeCropX,
            focusY = envelopeCropY,
            onFocusChanged = { x, y -> envelopeCropX = x.coerceIn(0f, 1f); envelopeCropY = y.coerceIn(0f, 1f) },
            onColorChanged = { backgroundKey = "custom:$it" },
            onUploadImage = {
                sheet = null
                envelopeImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onRemoveImage = {
                envelopeBackgroundPath = ""
                backgroundKey = "paper"
            },
            onDismiss = { sheet = null },
        )
        "fold" -> com.zilo1002.cangxia.ui.theme.ThemedModalBottomSheet(onDismissRequest = { sheet = null }) {
            FoldPanel(
                selected = fold,
                onSelected = { fold = it },
            )
        }
        "bullet" -> BulletPickerSheet(
            onPicked = { insertBullet(it) },
            onDismiss = { sheet = null },
        )
        "table" -> com.zilo1002.cangxia.ui.theme.ThemedModalBottomSheet(onDismissRequest = { sheet = null }) {
            var tableRows by remember { mutableStateOf(3) }
            var tableCols by remember { mutableStateOf(3) }
            var customRows by remember { mutableStateOf("") }
            var customCols by remember { mutableStateOf("") }
            val customRowsFocus = remember { androidx.compose.ui.focus.FocusRequester() }
            val customColsFocus = remember { androidx.compose.ui.focus.FocusRequester() }
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                ThemeText(tr(R.string.table_insert), style = MaterialTheme.typography.titleMedium, backgroundForOutline = MaterialTheme.colorScheme.surface)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(tr(R.string.table_rows), backgroundForOutline = MaterialTheme.colorScheme.surface)
                    Spacer(Modifier.width(8.dp))
                    // 1..5 (Jin: minimum is 1) as compact chips so the custom
                    // box stays on the same row instead of overflowing off it.
                    for (n in 1..5) {
                        val chipSelected = tableRows == n && customRows.isEmpty()
                        Box(
                            Modifier.width(36.dp).height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (chipSelected) CangxiaAccentDark else Color.Transparent)
                                .border(1.dp, if (chipSelected) CangxiaAccentDark else CangxiaBorder, RoundedCornerShape(8.dp))
                                .clickable { tableRows = n; customRows = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            ThemeText(
                                n.toString(),
                                color = if (chipSelected) Color.White else CangxiaInk,
                                backgroundForOutline = if (chipSelected) CangxiaAccentDark else MaterialTheme.colorScheme.surface,
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    Box(
                        Modifier.width(72.dp).height(40.dp)
                            .border(1.dp, CangxiaBorder, RoundedCornerShape(8.dp))
                            .clickable { customRowsFocus.requestFocus(); keyboard?.show() }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (customRows.isEmpty()) {
                            ThemeText(tr(R.string.table_custom), color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        }
                        androidx.compose.foundation.text.BasicTextField(
                            value = customRows,
                            onValueChange = { v ->
                                customRows = v.filter { it.isDigit() }.take(3)
                                customRows.toIntOrNull()?.let { tableRows = it.coerceIn(1, 100) }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = CangxiaInk),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().focusRequester(customRowsFocus),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(tr(R.string.table_cols), backgroundForOutline = MaterialTheme.colorScheme.surface)
                    Spacer(Modifier.width(8.dp))
                    // 1..5 (Jin: minimum is 1) as compact chips so the custom
                    // box stays on the same row instead of overflowing off it.
                    for (n in 1..5) {
                        val chipSelected = tableCols == n && customCols.isEmpty()
                        Box(
                            Modifier.width(36.dp).height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (chipSelected) CangxiaAccentDark else Color.Transparent)
                                .border(1.dp, if (chipSelected) CangxiaAccentDark else CangxiaBorder, RoundedCornerShape(8.dp))
                                .clickable { tableCols = n; customCols = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            ThemeText(
                                n.toString(),
                                color = if (chipSelected) Color.White else CangxiaInk,
                                backgroundForOutline = if (chipSelected) CangxiaAccentDark else MaterialTheme.colorScheme.surface,
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    Box(
                        Modifier.width(72.dp).height(40.dp)
                            .border(1.dp, CangxiaBorder, RoundedCornerShape(8.dp))
                            .clickable { customColsFocus.requestFocus(); keyboard?.show() }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (customCols.isEmpty()) {
                            ThemeText(tr(R.string.table_custom), color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        }
                        androidx.compose.foundation.text.BasicTextField(
                            value = customCols,
                            onValueChange = { v ->
                                customCols = v.filter { it.isDigit() }.take(2)
                                customCols.toIntOrNull()?.let { tableCols = it.coerceIn(1, 30) }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = CangxiaInk),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().focusRequester(customColsFocus),
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                androidx.compose.material3.Button(
                    onClick = {
                        insertInlineAttachment(
                            EditorAttachment(
                                kind = "table",
                                path = "",
                                extra = com.zilo1002.cangxia.data.NoteTableData.empty(tableRows, tableCols).encode(),
                            ),
                        )
                        sheet = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { ThemeText(tr(R.string.table_insert), backgroundForOutline = MaterialTheme.colorScheme.primary) }
            }
        }
        "divider" -> DividerPickerSheet(
            onPicked = { divider ->
                insertAtCursor(divider.token())
                sheet = null
            },
            onDismiss = { sheet = null },
        )
        "font" -> com.zilo1002.cangxia.ui.editor.features.HalfScreenSheet(onDismissRequest = { sheet = null }, scroll = false) {
            FontPanel(
                currentFamily = fontFamily,
                currentSizeSp = fontSizeSp,
                currentColorHex = fontColorHex,
                selectionOnly = !bodyState.selection.collapsed,
                onFamily = { fontFamily = it },
                onSize = { fontSizeSp = it },
                onColor = { fontColorHex = it },
                // 2.0.0 小工具: the selection, or the whole letter with nothing selected.
                markActive = { type -> bodyState.selection.let { sel -> paraSpec.markActive(type, sel.min, sel.max, bodyState.text.length) } },
                onMark = { type ->
                    val sel = bodyState.selection
                    paraStyle = paraSpec.toggledMark(type, sel.min, sel.max, bodyState.text.length).encode()
                },
                onChoice = { kind ->
                    val sel = bodyState.selection
                    val (text, a, b) = com.zilo1002.cangxia.data.ChoiceMarks.toggledLines(bodyState.text, sel.start, sel.end, kind)
                    bodyState = TextFieldValue(text, TextRange(a, b))
                },
                currentHighlight = bodyState.selection.let { sel -> paraSpec.highlightAt(sel.min, sel.max) },
                onHighlight = { hex ->
                    val sel = bodyState.selection
                    if (sel.collapsed) {
                        Toast.makeText(context, tr(R.string.font_highlight_need_selection), Toast.LENGTH_SHORT).show()
                    } else {
                        paraStyle = paraSpec.withHighlight(hex, sel.min, sel.max).encode()
                    }
                },
            )
        }
        // 2.0.0 段落: nothing selected = the whole letter, a selection = the paragraphs it touches.
        "paragraph" -> com.zilo1002.cangxia.ui.editor.features.HalfScreenSheet(onDismissRequest = { sheet = null }, scroll = false) {
            val sel = bodyState.selection
            com.zilo1002.cangxia.ui.editor.features.ParagraphPanel(
                selectionOnly = !sel.collapsed,
                currentAlign = if (sel.collapsed) lineAlign.base else lineAlign.alignOf(LineAlign.lineOf(bodyState.text, sel.min)),
                onAlign = { align -> textAlign = lineAlign.applied(align, bodyState.text, sel.start, sel.end).encode() },
                currentParagraphColor = if (sel.collapsed) paraSpec.backgrounds.values.distinct().singleOrNull()?.takeIf { paraSpec.backgrounds.size == bodyState.text.count { it == '\n' } + 1 }
                    else paraSpec.backgroundOf(LineAlign.lineOf(bodyState.text, sel.min)),
                onParagraphColor = { hex -> paraStyle = paraSpec.withBackground(hex, bodyState.text, sel.start, sel.end).encode() },
                letterSpacing = paraSpec.letterSpacingAt(bodyState.text, sel.start, sel.end),
                onLetterSpacing = { em -> paraStyle = paraSpec.withLetterSpacing(em, bodyState.text, sel.start, sel.end).encode() },
                lineHeight = paraSpec.lineHeightAt(bodyState.text, sel.start, sel.end),
                onLineHeight = { h -> paraStyle = paraSpec.withLineHeight(h, bodyState.text, sel.start, sel.end).encode() },
                indentActive = paraSpec.indentActive(bodyState.text, sel.start, sel.end),
                onIndent = { paraStyle = paraSpec.toggledIndent(bodyState.text, sel.start, sel.end).encode() },
                hangActive = paraSpec.hangActive(bodyState.text, sel.start, sel.end),
                onHang = { paraStyle = paraSpec.toggledHang(bodyState.text, sel.start, sel.end).encode() },
            )
        }
        "mood" -> MoodPickerSheet(
            onPicked = {
                mood = it
                sheet = null
            },
            onDismiss = { sheet = null },
        )
    }
}

/** Longest body kept in saved instance state; longer text is still safe in the local draft. */
internal const val EDITOR_INSTANCE_TEXT_MAX_CHARS = 100_000

/** 1.6.8: the clipboard's plain text and HTML, when it carries HTML (only read right after a multi-line paste). */
private fun clipboardWithHtml(context: android.content.Context): Pair<String, String>? = runCatching {
    val manager = context.getSystemService(android.content.ClipboardManager::class.java) ?: return@runCatching null
    val description = manager.primaryClipDescription ?: return@runCatching null
    if (!description.hasMimeType(android.content.ClipDescription.MIMETYPE_TEXT_HTML)) return@runCatching null
    val item = manager.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0) ?: return@runCatching null
    val html = item.htmlText ?: return@runCatching null
    val plain = (item.text ?: item.coerceToText(context))?.toString() ?: return@runCatching null
    plain to html
}.getOrNull()

/** 2.0.1 清单 template: the editor route's template value and the text a new checklist opens with. */
const val CHECKLIST_TEMPLATE = "checklist"
val CHECKLIST_START = com.zilo1002.cangxia.data.ChoiceMarks.RADIO_OFF + " "

/** 2.0.6: the body's composing range seen from one block field [start, end), or null when it lies outside it. */
internal fun localComposition(composition: TextRange?, start: Int, end: Int): TextRange? {
    composition ?: return null
    if (composition.start < start || composition.end > end) return null
    return TextRange(composition.start - start, composition.end - start)
}

/**
 * 2.0.7: where one block text field sits in the whole body. [splice] puts the field's new text in and moves [end]
 * at once, so a second edit arriving before recomposition replaces the first instead of adding to it.
 */
internal data class WrapRunMedia(
    val segmentIndex: Int,
    val item: EditorAttachment,
    val fraction: Float,
    val gapDp: Int,
    val onRight: Boolean,
    val kind: com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind =
        com.zilo1002.cangxia.data.MediaWrapLayout.FlowKind.BESIDE,
    val align: com.zilo1002.cangxia.data.MediaAlign = com.zilo1002.cangxia.data.MediaAlign.LEFT,
)

internal class SegmentEditTracker(var start: Int = 0, var end: Int = 0) {
    fun splice(raw: String, local: String): String {
        val a = start.coerceIn(0, raw.length)
        val b = end.coerceIn(a, raw.length)
        end = a + local.length
        return raw.substring(0, a) + local + raw.substring(b)
    }
}

/**
 * 2.5.7.2: the system copy/cut/paste/select-all menu for double-tap and long-press
 * selection in the editor. Compose's own AndroidTextToolbar is internal in this
 * version, so this drives an Android floating ActionMode directly.
 */
internal class EditorTextToolbar(private val view: android.view.View) :
    androidx.compose.ui.platform.TextToolbar {
    private var actionMode: android.view.ActionMode? = null
    private var rect: androidx.compose.ui.geometry.Rect? = null
    private var onCopy: (() -> Unit)? = null
    private var onPaste: (() -> Unit)? = null
    private var onCut: (() -> Unit)? = null
    private var onSelectAll: (() -> Unit)? = null

    override var status: androidx.compose.ui.platform.TextToolbarStatus =
        androidx.compose.ui.platform.TextToolbarStatus.Hidden
        private set

    override fun showMenu(
        rect: androidx.compose.ui.geometry.Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) {
        this.rect = rect
        onCopy = onCopyRequested
        onPaste = onPasteRequested
        onCut = onCutRequested
        onSelectAll = onSelectAllRequested
        if (actionMode == null) {
            status = androidx.compose.ui.platform.TextToolbarStatus.Shown
            actionMode = view.startActionMode(callback, android.view.ActionMode.TYPE_FLOATING)
            if (actionMode == null) status = androidx.compose.ui.platform.TextToolbarStatus.Hidden
        } else {
            actionMode?.invalidate()
        }
    }

    override fun hide() {
        status = androidx.compose.ui.platform.TextToolbarStatus.Hidden
        actionMode?.finish()
        actionMode = null
    }

    private val callback = object : android.view.ActionMode.Callback2() {
        override fun onCreateActionMode(mode: android.view.ActionMode, menu: android.view.Menu): Boolean {
            val order = android.view.Menu.NONE
            if (onCut != null) menu.add(order, android.R.id.cut, 0, android.R.string.cut)
            if (onCopy != null) menu.add(order, android.R.id.copy, 1, android.R.string.copy)
            if (onPaste != null) menu.add(order, android.R.id.paste, 2, android.R.string.paste)
            if (onSelectAll != null) menu.add(order, android.R.id.selectAll, 3, android.R.string.selectAll)
            return true
        }

        override fun onPrepareActionMode(mode: android.view.ActionMode, menu: android.view.Menu): Boolean {
            menu.clear()
            return onCreateActionMode(mode, menu)
        }

        override fun onActionItemClicked(mode: android.view.ActionMode, item: android.view.MenuItem): Boolean {
            when (item.itemId) {
                android.R.id.cut -> onCut?.invoke()
                android.R.id.copy -> onCopy?.invoke()
                android.R.id.paste -> onPaste?.invoke()
                android.R.id.selectAll -> onSelectAll?.invoke()
                else -> return false
            }
            mode.finish()
            return true
        }

        override fun onDestroyActionMode(mode: android.view.ActionMode) {
            if (actionMode === mode) actionMode = null
            status = androidx.compose.ui.platform.TextToolbarStatus.Hidden
        }

        override fun onGetContentRect(mode: android.view.ActionMode, view: android.view.View, outRect: android.graphics.Rect) {
            val r = rect ?: return
            val location = IntArray(2)
            view.getLocationOnScreen(location)
            outRect.set(
                (r.left - location[0]).toInt(),
                (r.top - location[1]).toInt(),
                (r.right - location[0]).toInt(),
                (r.bottom - location[1]).toInt(),
            )
        }
    }
}
