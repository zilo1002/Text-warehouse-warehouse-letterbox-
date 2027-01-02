package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow

import android.content.Intent
import android.graphics.BitmapFactory
import android.os.SystemClock
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.viewinterop.AndroidView
import android.view.TextureView
import android.graphics.SurfaceTexture
import android.graphics.Matrix
import android.view.Surface
import android.media.MediaPlayer
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Attachment
import android.widget.Toast
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.MediaKinds
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.NoteComment
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import com.zilo1002.cangxia.ui.editor.features.FullscreenPhotoPager
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import com.zilo1002.cangxia.ui.editor.features.rememberFontFamily
import com.zilo1002.cangxia.ui.photo.cardPhoto
import com.zilo1002.cangxia.ui.photo.rememberCardPhoto
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.themeMenuSurfaceColor
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.ThemeOutlinedTextField
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.homeCardColors
import com.zilo1002.cangxia.ui.theme.opaqueOver
import com.zilo1002.cangxia.ui.theme.readableInk
import com.zilo1002.cangxia.ui.theme.readingCardFontKey
import com.zilo1002.cangxia.util.formatDateTime
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.launch

/**
 * 2.5.2.7: decode the moments cover off the main thread. HomeScreen runs this as a preload while it
 * stays composed across view switches, so entering 朋友圈视图 shows the finished background at once;
 * the header keeps the same loader as a fallback for a switch that beats the preload.
 */
internal fun loadMomentsCoverBitmap(
    context: android.content.Context,
    coverPath: String?,
    coverKind: String,
    coverFramePath: String?,
): androidx.compose.ui.graphics.ImageBitmap? = when {
    coverPath.isNullOrBlank() -> null
    coverKind == "video" -> {
        val cached = coverFramePath?.let { MomentsCoverFrame.read(context, it) }
        (cached ?: MomentsCoverFrame.extractBitmap(context, coverPath))?.asImageBitmap()
    }
    else -> {
        val file = MediaFiles.file(context, coverPath)
        if (!file.isFile) null else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
        }
    }
}

/** Atomic synchronous gate: protects the interval before the coroutine reaches its first suspension. */
internal class CommentSendGuard {
    private val busy = java.util.concurrent.atomic.AtomicBoolean(false)
    fun begin(): Boolean = busy.compareAndSet(false, true)
    fun finish() { busy.set(false) }
}

/**
 * 2.5.1.7 朋友圈视图：每篇笔记是一条动态，正文材质跟主题卡片三档走
 * ([com.zilo1002.cangxia.ui.theme.themeCardSurfaceColor]，透明/不透明由主题决定)，毛玻璃仍在首页底层。
 * 碎碎念可在朋友圈视图新增，评论文字/媒体与时间也复用到单篇阅读页正文之后显示；
 * 评论带时间，可只发文字、文字带图片/表情包(GIF)/视频、或只发媒体，
 * 媒体在写入时已复制进应用自有存储。带锁且未解锁的笔记不显示评论区。
 *
 * 2.5.1.8 卡片颜色/字体同步修复：每张动态卡与首页列表卡走同一条解析
 * ([homeCardColors] + [readingCardFontKey])——卡面按该篇自己的门控取主题卡色或自有纸色/
 * 照片，标题正文用该篇镜像阅读模式的有效色与阅读字体（不跟主题字色、无描边），作者/头像/日期
 * 等界面元素与首页同类元素同走 meta ink 并只在主题面路径上按实际底色判定描边。此前这里给所有
 * 笔记套同一张主题面、且标题正文直接用主题墨色，自定义了白字主题时白字压近白卡面看不见，
 * 同卡日期却走主题 muted 才显得一深一白。
 */
internal enum class MomentsCoverDisplayMode { EMPTY, PHOTO, VIDEO_STILL, VIDEO_PLAYING }
internal enum class MomentsCoverBackdropMode { EMPTY, STATIC_COVER, LIVE_VIDEO_FRAME }
internal const val MOMENTS_LIVE_BACKDROP_SAMPLE_INTERVAL_MS = 300L

internal fun momentsCoverBackdropMode(kind: String, hasMedia: Boolean, expanded: Boolean, dynamicBackgroundEnabled: Boolean = false): MomentsCoverBackdropMode = when {
    !hasMedia -> MomentsCoverBackdropMode.EMPTY
    kind == "video" && (expanded || dynamicBackgroundEnabled) -> MomentsCoverBackdropMode.LIVE_VIDEO_FRAME
    else -> MomentsCoverBackdropMode.STATIC_COVER
}

internal fun momentsCoverDisplayMode(kind: String, hasMedia: Boolean, expanded: Boolean, dynamicBackgroundEnabled: Boolean = false): MomentsCoverDisplayMode = when {
    !hasMedia -> MomentsCoverDisplayMode.EMPTY
    kind == "video" && (expanded || dynamicBackgroundEnabled) -> MomentsCoverDisplayMode.VIDEO_PLAYING
    kind == "video" -> MomentsCoverDisplayMode.VIDEO_STILL
    else -> MomentsCoverDisplayMode.PHOTO
}

internal fun momentsCoverAudioToggle(enabled: Boolean, expanded: Boolean, hasAudioTrack: Boolean): Boolean =
    if (expanded && hasAudioTrack) !enabled else false

/** Apply one pinch/pan around its centroid and clamp translation so the cover never exposes empty edges. */
internal fun momentsCoverTransformAfterGesture(
    current: MomentsCoverVideoTransform,
    boxWidthPx: Float,
    boxHeightPx: Float,
    centroidXpx: Float,
    centroidYpx: Float,
    panXpx: Float,
    panYpx: Float,
    zoom: Float,
): MomentsCoverVideoTransform {
    if (!boxWidthPx.isFinite() || !boxHeightPx.isFinite() || boxWidthPx <= 0f || boxHeightPx <= 0f) return current.normalized()
    val old = current.normalized()
    val safeZoom = if (zoom.isFinite() && zoom > 0f) zoom else 1f
    val nextScale = (old.scale * safeZoom).coerceIn(1f, 5f)
    val ratio = nextScale / old.scale
    fun axis(oldFraction: Float, box: Float, centroid: Float, pan: Float): Float {
        val centerRelative = centroid - box / 2f
        val oldOffset = oldFraction * box
        val newOffset = centerRelative - ((centerRelative - pan) - oldOffset) * ratio
        val limit = box * (nextScale - 1f) / 2f
        return (newOffset.coerceIn(-limit, limit) / box)
    }
    return MomentsCoverVideoTransform(
        scale = nextScale,
        offsetXFraction = axis(old.offsetXFraction, boxWidthPx, centroidXpx, panXpx),
        offsetYFraction = axis(old.offsetYFraction, boxHeightPx, centroidYpx, panYpx),
    ).normalized()
}

/** Header geometry keeps the profile identity centered on the cover/content seam without falling below it. */
internal data class MomentsProfileHeaderGeometry(
    val mediaHeightDp: Int,
    val totalHeightDp: Int,
    val avatarSizeDp: Int,
    val identityBottomPaddingDp: Int,
    val identityOffsetDp: Int,
)

internal fun momentsProfileHeaderGeometry(expanded: Boolean): MomentsProfileHeaderGeometry =
    if (expanded) MomentsProfileHeaderGeometry(mediaHeightDp = 310, totalHeightDp = 380, avatarSizeDp = 58, identityBottomPaddingDp = 41, identityOffsetDp = -8)
    // Compact content begins exactly at the cover edge. Keep the whole avatar within the cover
    // so the next item (the 4/9 grid selector) remains fully visible without adding a blank strip.
    else MomentsProfileHeaderGeometry(mediaHeightDp = 230, totalHeightDp = 248, avatarSizeDp = 58, identityBottomPaddingDp = 1, identityOffsetDp = -8)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MomentsView(
    notes: List<Note>,
    attachmentsByNote: Map<Long, List<Attachment>>,
    commentsByNote: Map<Long, List<NoteComment>>,
    lockedIds: Set<Long>,
    author: String,
    avatarFileName: String? = null,
    coverPath: String? = null,
    coverKind: String = "photo",
    coverFramePath: String? = null,
    /** 2.5.2.7: cover decoded ahead by HomeScreen; null until the preload lands. */
    preloadedCoverBitmap: androidx.compose.ui.graphics.ImageBitmap? = null,
    dynamicBackgroundEnabled: Boolean = false,
    onDynamicBackgroundChange: (Boolean) -> Unit = {},
    coverVideoTransform: MomentsCoverVideoTransform = MomentsCoverVideoTransform(),
    onCoverVideoTransformChange: (MomentsCoverVideoTransform) -> Unit = {},
    onChangeCover: () -> Unit = {},
    onBack: () -> Unit = {},
    selectedIds: Set<Long>,
    onClick: (Note) -> Unit,
    onLongClick: (Note) -> Unit,
    /** 2.5.2.7: right-swipe a moments card to set its importance. */
    onSetImportance: (Long, Int) -> Unit = { _, _ -> },
    onAddComment: suspend (Long, String, Uri?) -> Boolean,
    onDeleteComment: (Long) -> Unit,
    gridSlots: Int = MomentsGridPreference.DEFAULT_SLOTS,
    onGridSlotsChange: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val now = remember(notes) { System.currentTimeMillis() }
    val initial = remember(author) { avatarInitial(author) }
    var detailNoteId by remember { mutableStateOf<Long?>(null) }
    var coverExpanded by remember { mutableStateOf(false) }
    var coverAudioEnabled by remember(coverPath) { mutableStateOf(false) }
    var coverAudioTrackAvailable by remember(coverPath) { mutableStateOf<Boolean?>(null) }
    var coverDragPx by remember { mutableIntStateOf(0) }
    fun closeCover() { coverExpanded = false; coverAudioEnabled = false; coverDragPx = 0 }
    fun toggleCover() {
        if (coverExpanded) closeCover() else { coverExpanded = true; coverAudioEnabled = false }
    }
    val listState = rememberLazyListState()
    val coverPullConnection = remember(listState) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && listState.firstVisibleItemIndex == 0) {
                    coverDragPx += available.y.toInt()
                    if (coverDragPx > 28) { coverExpanded = true; coverAudioEnabled = false; coverDragPx = 0 }
                } else if (available.y < 0f) {
                    coverDragPx = 0
                    if (listState.firstVisibleItemIndex == 0) closeCover()
                }
                return Offset.Zero // never consume; the list keeps its normal scroll/refresh gesture.
            }
        }
    }
    // The cover itself is full available-window width. Keep the social cards and controls readable-width below it.
    LazyColumn(state = listState, modifier = modifier.fillMaxSize().nestedScroll(coverPullConnection)) {
        item(key = "moments-profile-cover") {
            MomentsProfileHeader(
                author, avatarFileName, coverPath, coverKind, coverFramePath, onChangeCover, onBack,
                preloadedCoverBitmap = preloadedCoverBitmap,
                expanded = coverExpanded, audioEnabled = coverAudioEnabled,
                dynamicBackgroundEnabled = dynamicBackgroundEnabled,
                onDynamicBackgroundChange = onDynamicBackgroundChange,
                coverVideoTransform = coverVideoTransform,
                onCoverVideoTransformChange = onCoverVideoTransformChange,
                hasAudioTrack = coverAudioTrackAvailable,
                onToggleExpand = ::toggleCover,
                onToggleAudio = { coverAudioEnabled = momentsCoverAudioToggle(coverAudioEnabled, coverExpanded || dynamicBackgroundEnabled, coverAudioTrackAvailable == true) },
                onAudioTrackAvailabilityChange = { available ->
                    coverAudioTrackAvailable = available
                    if (!available) coverAudioEnabled = false
                },
            )
        }
        item(key = "moments-grid-selector") {
            Box(Modifier.fillMaxWidth().readableWidth()) {
                MomentsGridSelector(selectedSlots = gridSlots, onSelect = onGridSlotsChange)
            }
        }
        if (notes.isEmpty()) {
            item(key = "moments-empty") {
                Box(Modifier.fillMaxWidth().readableWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    ThemeText(tr(R.string.moments_empty), color = CangxiaMuted)
                }
            }
        }
        items(notes, key = { it.id }) { note ->
            Column(Modifier.fillMaxWidth().readableWidth()) {
                MomentsItem(
                    note = note,
                    attachments = attachmentsByNote[note.id].orEmpty(),
                    author = author,
                    avatarFileName = avatarFileName,
                    initial = initial,
                    now = now,
                    isSelected = note.id in selectedIds,
                    comments = commentsByNote[note.id].orEmpty(),
                    locked = note.id in lockedIds,
                    onClick = { detailNoteId = note.id },
                    onLongClick = { onLongClick(note) },
                    onSetImportance = onSetImportance,
                    onAddComment = onAddComment,
                    onDeleteComment = onDeleteComment,
                    gridSlots = gridSlots,
                )
                HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = CangxiaBorder, thickness = .6.dp)
            }
        }
        item(key = "moments-bottom") { Spacer(Modifier.height(88.dp)) }
    }
    val detailNote = notes.firstOrNull { it.id == detailNoteId }
    if (detailNote != null) {
        Dialog(onDismissRequest = { detailNoteId = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) { CleanDialogWindow();
            Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(tr(R.string.view_moments), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                    IconButton(onClick = { detailNoteId = null }) { Icon(Icons.Default.Close, contentDescription = tr(R.string.close)) }
                }
                LazyColumn(Modifier.fillMaxSize().readableWidth()) {
                    item(key = "moment-detail-${detailNote.id}") {
                        MomentsItem(
                            note = detailNote,
                            attachments = attachmentsByNote[detailNote.id].orEmpty(),
                            author = author,
                            avatarFileName = avatarFileName,
                            initial = initial,
                            now = now,
                            isSelected = detailNote.id in selectedIds,
                            comments = commentsByNote[detailNote.id].orEmpty(),
                            locked = detailNote.id in lockedIds,
                            expanded = true,
                            onClick = {},
                            onLongClick = { onLongClick(detailNote) },
                            onSetImportance = onSetImportance,
                            onAddComment = onAddComment,
                            onDeleteComment = onDeleteComment,
                            gridSlots = gridSlots,
                        )
                    }
                    item(key = "moment-detail-bottom") { Spacer(Modifier.height(32.dp)) }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MomentsItem(
    note: Note,
    attachments: List<Attachment>,
    author: String,
    avatarFileName: String?,
    initial: String,
    now: Long,
    isSelected: Boolean,
    comments: List<NoteComment>,
    locked: Boolean,
    expanded: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSetImportance: (Long, Int) -> Unit = { _, _ -> },
    onAddComment: suspend (Long, String, Uri?) -> Boolean,
    onDeleteComment: (Long) -> Unit,
    gridSlots: Int,
) {
    val context = LocalContext.current
    val sendScope = androidx.compose.runtime.rememberCoroutineScope()
    var draft by remember(note.id) { mutableStateOf("") }
    var pickedUri by remember(note.id) { mutableStateOf<Uri?>(null) }
    var sending by remember(note.id) { mutableStateOf(false) }
    val sendGuard = remember(note.id) { CommentSendGuard() }
    var importanceDialog by remember(note.id) { mutableStateOf(false) }
    val mediaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pickedUri = uri
    }
    // 2.5.1.8: 与首页卡共用同一解析。照片篇由 rememberCardPhoto 给出照片 palette 字色，
    // 普通篇按该篇纸色/主题卡面门控取面，内容色镜像阅读模式（见 homeCardColors）。
    val palette = CangxiaPalettes.current
    val (noteSurface, paperText) = backgroundColors(note.backgroundKey)
    val photo = rememberCardPhoto(note.backgroundKey, note.envelopeBackgroundPath, note.envelopeCropX, note.envelopeCropY)
    val colors = homeCardColors(palette, note.backgroundKey, noteSurface, paperText, note.fontColorHex, photo?.palette?.text)
    val surface = colors.surface
    val (readingFamily, readingWeight) = rememberFontFamily(readingCardFontKey(note.fontFamily))
    // 界面元素（作者/头像字/日期/评论行）只在主题面路径上按实际可见底色判定描边，与首页卡同类元素一致；
    // 照片/自有纸色篇不加描边，底色本身即该篇阅读面。评论输入字保留界面主题墨色，
    // 只在实际面上低对比时叠细描边，不把描边色替换为字形填充。
    val metaGrounds = if (colors.themedSurface && photo == null) {
        UserTheme.currentBackdropOutlineGrounds().map { opaqueOver(surface, it) }
    } else {
        emptyList()
    }
    val effectiveGround = metaGrounds.firstOrNull() ?: surface.copy(alpha = 1f)
    val fieldInk = colors.metaInk
    val metaMuted = if (photo != null) colors.metaInk.copy(alpha = .75f) else readableInk(palette.muted, effectiveGround)
    Column(
        Modifier
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(surface)
            .cardPhoto(photo)
            .background(if (isSelected) CangxiaAccent.copy(alpha = .14f) else Color.Transparent)
            .border(1.dp, CangxiaBorder, RoundedCornerShape(16.dp))
            .importanceSwipe(enabled = !isSelected) { importanceDialog = true }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Button)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProfileAvatar(author = author, fileName = avatarFileName, size = 40.dp)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                ThemeText(author, color = colors.metaInk, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor, modifier = Modifier.fillMaxWidth())
                ThemeText(feedDateLabel(note.createdAt, now), color = colors.metaInk.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall, maxLines = 1, backgroundsForOutline = metaGrounds, chosenOutline = palette.outlineColor)
            }
            MoodCardIcon(note.mood, fontSize = 18.sp)
        }
        if (note.title.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            // 笔记内容：镜像阅读字体与有效色，不跟主题、不用描边（与首页卡完全同一口径）。
            Text(note.title, color = colors.contentInk, fontFamily = readingFamily, fontWeight = if (readingWeight == FontWeight.Normal) FontWeight.SemiBold else readingWeight, fontSize = 17.sp, lineHeight = 24.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        val preview = previewBody(note.body, maxChars = if (expanded) Int.MAX_VALUE else 400)
        if (preview.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(preview, color = colors.contentInk, fontFamily = readingFamily, fontWeight = readingWeight, fontSize = 15.sp, lineHeight = 22.sp,
                maxLines = if (expanded) Int.MAX_VALUE else 6, overflow = if (expanded) TextOverflow.Clip else TextOverflow.Ellipsis)
        }
        if (attachments.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            MomentMediaGrid(attachments, gridSlots)
        }
        // 2.5.2.7: importance dots after the media, before the comments divider; shown even on a
        // locked card (its title/date still show), and nothing at all when unset.
        if (note.importance.coerceIn(0, 5) > 0) {
            Spacer(Modifier.height(8.dp))
            ImportanceDots(note.importance)
        }
        if (!locked) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = CangxiaBorder.copy(alpha = .6f), thickness = .6.dp)
            comments.forEach { comment ->
                MomentCommentRow(comment, fieldInk, metaMuted, metaGrounds, palette.outlineColor, onDelete = { onDeleteComment(comment.id) })
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ThemeOutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    ink = fieldInk,
                    background = effectiveGround,
                    backgroundsForOutline = metaGrounds,
                    chosenOutline = palette.outlineColor,
                    enabled = !sending,
                    placeholder = { ThemeText(tr(R.string.comment_hint), color = fieldInk.copy(alpha = .6f), backgroundForOutline = effectiveGround, chosenOutline = palette.outlineColor) },
                    modifier = Modifier.weight(1f),
                    singleLine = false,
                    maxLines = 2,
                )
                IconButton(enabled = !sending, onClick = { mediaLauncher.launch(arrayOf("image/*", "video/*")) }) {
                    Icon(Icons.Default.Image, contentDescription = tr(R.string.comment_add_media), tint = metaMuted)
                }
                val canSend = (draft.isNotBlank() || pickedUri != null) && !sending
                IconButton(
                    onClick = {
                        // Set the guard synchronously before launching, so repeated taps in the same
                        // frame cannot enqueue duplicate writes. Failure preserves the draft/media.
                        if (!sendGuard.begin()) return@IconButton
                        sending = true
                        val sendText = draft.trim()
                        val sendUri = pickedUri
                        sendScope.launch {
                            try {
                                if (onAddComment(note.id, sendText, sendUri)) {
                                    draft = ""
                                    pickedUri = null
                                } else {
                                    Toast.makeText(context, tr(R.string.comment_media_failed), Toast.LENGTH_LONG).show()
                                }
                            } catch (_: Exception) {
                                Toast.makeText(context, tr(R.string.comment_media_failed), Toast.LENGTH_LONG).show()
                            } finally {
                                sending = false
                                sendGuard.finish()
                            }
                        }
                    },
                    enabled = canSend,
                ) {
                    Icon(Icons.Default.Send, contentDescription = tr(R.string.comment_send), tint = if (canSend) CangxiaAccent else metaMuted)
                }
            }
            if (sending) {
                ThemeText(tr(R.string.comment_sending), color = metaMuted, fontSize = 12.sp)
            }
            if (pickedUri != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UriMediaPreview(uri = pickedUri!!, onClick = { openUriMedia(context, pickedUri!!) })
                    Spacer(Modifier.size(10.dp))
                    TextButton(onClick = { pickedUri = null }) { ThemeText(tr(R.string.remove), color = metaMuted, fontSize = 12.sp) }
                }
            }
        }
    }
    if (importanceDialog) {
        ImportanceDialog(noteId = note.id, initialImportance = note.importance, onDismiss = { importanceDialog = false }, onSave = onSetImportance)
    }
}

@Composable
private fun MomentsProfileHeader(
    author: String,
    avatarFileName: String?,
    coverPath: String?,
    coverKind: String,
    coverFramePath: String?,
    onChangeCover: () -> Unit,
    onBack: () -> Unit,
    expanded: Boolean,
    audioEnabled: Boolean,
    dynamicBackgroundEnabled: Boolean,
    onDynamicBackgroundChange: (Boolean) -> Unit,
    coverVideoTransform: MomentsCoverVideoTransform,
    onCoverVideoTransformChange: (MomentsCoverVideoTransform) -> Unit,
    /** 2.5.2.7: cover bitmap decoded ahead by HomeScreen; used as the first frame and to skip re-decode. */
    preloadedCoverBitmap: androidx.compose.ui.graphics.ImageBitmap? = null,
    hasAudioTrack: Boolean?,
    onToggleExpand: () -> Unit,
    onToggleAudio: () -> Unit,
    onAudioTrackAvailabilityChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var coverSettingsExpanded by remember { mutableStateOf(false) }
    val coverBitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(preloadedCoverBitmap, coverPath, coverKind, coverFramePath, preloadedCoverBitmap) {
        // 2.5.2.7: a finished HomeScreen preload is the first frame; only decode here when it has not landed.
        value = preloadedCoverBitmap ?: withContext(Dispatchers.IO) {
            runCatching { loadMomentsCoverBitmap(context, coverPath, coverKind, coverFramePath) }.getOrNull()
        }
    }
    // The expanded-state blur is fed only by sampled frames from the actively playing TextureView;
    // it intentionally has no static-keyframe fallback, so the background never falsely appears live.
    var liveVideoBackdrop by remember(coverPath, expanded) {
        mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null)
    }
    val displayMode = momentsCoverDisplayMode(coverKind, !coverPath.isNullOrBlank(), expanded, dynamicBackgroundEnabled)
    val isCoverVideoPlaying = displayMode == MomentsCoverDisplayMode.VIDEO_PLAYING
    val backdropMode = momentsCoverBackdropMode(coverKind, !coverPath.isNullOrBlank(), expanded, dynamicBackgroundEnabled)
    val geometry = momentsProfileHeaderGeometry(expanded)
    val mediaHeight = geometry.mediaHeightDp.dp
    val totalHeight = geometry.totalHeightDp.dp
    Box(Modifier.fillMaxWidth().height(totalHeight).background(MaterialTheme.colorScheme.surface).zIndex(1f)) {
        Box(Modifier.fillMaxWidth().height(mediaHeight).clipToBounds().clickable(onClick = onToggleExpand)) {
        when (backdropMode) {
            MomentsCoverBackdropMode.LIVE_VIDEO_FRAME -> {
                // Live blur is sampled from the same foreground player at a low rate; never substitute
                // the saved representative keyframe in this playing state.
                liveVideoBackdrop?.let { frame ->
                    Image(frame, contentDescription = null, modifier = Modifier.fillMaxWidth().height(mediaHeight)
                        .graphicsLayer { scaleX = 1.45f; scaleY = 1.45f }, contentScale = ContentScale.Crop)
                } ?: Box(Modifier.fillMaxWidth().height(mediaHeight).background(CangxiaPalettes.current.background))
                LoopingCoverVideo(
                    coverPath!!,
                    Modifier.fillMaxSize(),
                    blurred = false, audioEnabled = audioEnabled,
                    videoTransform = coverVideoTransform,
                    onVideoTransformChange = onCoverVideoTransformChange,
                    onAudioTrackAvailabilityChange = onAudioTrackAvailabilityChange,
                    onLiveBackdropFrame = { framePath, frame ->
                        // A sampled frame can finish after the selected cover changes; reject it
                        // rather than letting the prior video flash over the newly selected one.
                        if (framePath == coverPath) liveVideoBackdrop = frame
                    },
                )
            }
            MomentsCoverBackdropMode.STATIC_COVER -> {
                if (coverBitmap != null) Image(coverBitmap!!, contentDescription = null, modifier = Modifier.fillMaxWidth().height(mediaHeight), contentScale = ContentScale.Crop)
                else Box(Modifier.fillMaxWidth().height(mediaHeight).background(CangxiaPalettes.current.background))
            }
            MomentsCoverBackdropMode.EMPTY -> Box(Modifier.fillMaxWidth().height(mediaHeight).background(CangxiaPalettes.current.background))
        }
        }
        Box(Modifier.fillMaxWidth().height(mediaHeight).background(Color.Black.copy(alpha = .12f)))
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.TopStart).padding(6.dp)) {
            Icon(Icons.Default.ArrowBack, contentDescription = tr(R.string.back), tint = Color.White)
        }
        Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
            IconButton(onClick = { coverSettingsExpanded = true }) {
                Icon(Icons.Default.Settings, contentDescription = tr(R.string.moments_settings), tint = Color.White)
            }
            DropdownMenu(
                expanded = coverSettingsExpanded,
                onDismissRequest = { coverSettingsExpanded = false },
                containerColor = themeMenuSurfaceColor(CangxiaPalettes.current),
            ) {
                DropdownMenuItem(
                    text = { ThemeText(tr(R.string.moments_change_cover), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current)) },
                    leadingIcon = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                    onClick = { coverSettingsExpanded = false; onChangeCover() },
                )
                DropdownMenuItem(
                    text = { ThemeText(tr(if (audioEnabled) R.string.moments_mute_audio else R.string.moments_play_audio), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current)) },
                    leadingIcon = { Icon(if (audioEnabled) Icons.Default.VolumeOff else Icons.Default.VolumeUp, contentDescription = null) },
                    enabled = hasAudioTrack == true && isCoverVideoPlaying,
                    onClick = { onToggleAudio() },
                )
                DropdownMenuItem(
                    text = { ThemeText(tr(R.string.moments_dynamic_background), backgroundForOutline = themeMenuSurfaceColor(CangxiaPalettes.current)) },
                    trailingIcon = {
                        Switch(
                            checked = dynamicBackgroundEnabled,
                            onCheckedChange = onDynamicBackgroundChange,
                            modifier = Modifier.semantics { contentDescription = tr(R.string.moments_dynamic_background) },
                        )
                    },
                    onClick = { onDynamicBackgroundChange(!dynamicBackgroundEnabled) },
                )
            }
        }
        Row(
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = geometry.identityBottomPaddingDp.dp)
                .offset(y = geometry.identityOffsetDp.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThemeText(
                author, color = Color.White, style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold, maxLines = 3, softWrap = true, overflow = TextOverflow.Clip,
                modifier = Modifier.widthIn(max = 180.dp),
                backgroundForOutline = Color.Black.copy(alpha = .4f), chosenOutline = Color.Black,
            )
            Spacer(Modifier.width(8.dp))
            ProfileAvatar(author, avatarFileName, size = geometry.avatarSizeDp.dp)
        }
        // Cover options live in the gear menu so the camera action and sound control are not duplicated.
    }
}

/** Two looping TextureViews use the same app-owned video: blurred enlarged backdrop + centered fit foreground. */
@Composable
private fun LoopingCoverVideo(
    path: String, modifier: Modifier, blurred: Boolean, audioEnabled: Boolean,
    videoTransform: MomentsCoverVideoTransform,
    onVideoTransformChange: (MomentsCoverVideoTransform) -> Unit,
    onAudioTrackAvailabilityChange: (Boolean) -> Unit,
    onLiveBackdropFrame: (String, androidx.compose.ui.graphics.ImageBitmap) -> Unit,
) {
    val player = remember(path, blurred) { MediaPlayer() }
    val frameSink by rememberUpdatedState(onLiveBackdropFrame)
    val transformSink by rememberUpdatedState(onVideoTransformChange)
    val currentVideoTransform by rememberUpdatedState(videoTransform)
    val samplingScope = rememberCoroutineScope()
    val surfaceRef = remember(player) { arrayOfNulls<Surface>(1) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.LaunchedEffect(player, audioEnabled) {
        runCatching { player.setVolume(if (audioEnabled) 1f else 0f, if (audioEnabled) 1f else 0f) }
    }
    androidx.compose.runtime.DisposableEffect(player, lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            runCatching {
                when (event) {
                    androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> if (player.isPlaying) player.pause()
                    androidx.lifecycle.Lifecycle.Event.ON_RESUME -> player.start()
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { player.stop() }; runCatching { player.release() }
            runCatching { surfaceRef[0]?.release() }
            surfaceRef[0] = null
        }
    }
    // A new source path needs a fresh TextureView: AndroidView.update only reapplies layout/volume,
    // while the surface and MediaPlayer data source are attached in factory/onSurfaceTextureAvailable.
    key(path, blurred) {
        AndroidView(
        modifier = modifier
            .pointerInput(path) {
                detectTransformGestures { centroid, pan, zoom, _ ->
                    transformSink(
                        momentsCoverTransformAfterGesture(
                            current = currentVideoTransform,
                            boxWidthPx = size.width.toFloat(),
                            boxHeightPx = size.height.toFloat(),
                            centroidXpx = centroid.x,
                            centroidYpx = centroid.y,
                            panXpx = pan.x,
                            panYpx = pan.y,
                            zoom = zoom,
                        ),
                    )
                }
            }
            .graphicsLayer {
                val transform = videoTransform.normalized()
                scaleX = transform.scale
                scaleY = transform.scale
                translationX = transform.offsetXFraction * size.width
                translationY = transform.offsetYFraction * size.height
                transformOrigin = TransformOrigin.Center
            },
        factory = { ctx ->
            TextureView(ctx).apply {
                if (blurred && Build.VERSION.SDK_INT >= 31) {
                    setRenderEffect(android.graphics.RenderEffect.createBlurEffect(22f, 22f, android.graphics.Shader.TileMode.CLAMP))
                }
                val attach: (SurfaceTexture) -> Unit = { texture ->
                    runCatching {
                        player.reset()
                        player.isLooping = true
                        surfaceRef[0]?.release()
                        surfaceRef[0] = Surface(texture)
                        player.setSurface(surfaceRef[0])
                        player.setDataSource(MediaFiles.file(ctx, path).absolutePath)
                        player.setOnVideoSizeChangedListener { mp, _, _ -> scaleTypeCover(mp) }
                        player.setOnPreparedListener { mp ->
                            scaleTypeCover(mp)
                            val hasAudio = runCatching { mp.trackInfo.any { it.trackType == MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO } }.getOrDefault(false)
                            onAudioTrackAvailabilityChange(hasAudio)
                            mp.setVolume(if (audioEnabled && hasAudio) 1f else 0f, if (audioEnabled && hasAudio) 1f else 0f)
                            if (lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) mp.start()
                        }
                        player.prepareAsync()
                    }
                }
                val playbackTextureView = this
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    private var lastSampleAtMs = 0L
                    private val sampleInFlight = java.util.concurrent.atomic.AtomicBoolean(false)

                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) = attach(surface)
                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit
                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        runCatching { player.setSurface(null) }
                        runCatching { surfaceRef[0]?.release() }
                        surfaceRef[0] = null
                        return true
                    }
                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
                        val now = SystemClock.elapsedRealtime()
                        if (!player.isPlaying || now - lastSampleAtMs < MOMENTS_LIVE_BACKDROP_SAMPLE_INTERVAL_MS ||
                            !sampleInFlight.compareAndSet(false, true)) return
                        lastSampleAtMs = now
                        val viewWidth = playbackTextureView.width
                        val viewHeight = playbackTextureView.height
                        val longestEdge = maxOf(viewWidth, viewHeight).coerceAtLeast(1)
                        val scale = minOf(1f, 320f / longestEdge)
                        val sampled = runCatching {
                            playbackTextureView.getBitmap((viewWidth * scale).toInt().coerceAtLeast(1), (viewHeight * scale).toInt().coerceAtLeast(1))
                        }.getOrNull()
                        if (sampled == null) {
                            sampleInFlight.set(false)
                            return
                        }
                        samplingScope.launch(Dispatchers.Default) {
                            try {
                                val blurredFrame = runCatching { MomentsCoverFrame.blurredCopy(sampled) }.getOrNull()
                                if (blurredFrame != null) {
                                    val image = blurredFrame.asImageBitmap()
                                    withContext(Dispatchers.Main.immediate) { frameSink(path, image) }
                                }
                            } finally {
                                sampled.recycle()
                                sampleInFlight.set(false)
                            }
                        }
                    }
                }
                if (isAvailable) surfaceTexture?.let(attach)
            }
        },
        update = { view ->
            view.scaleTypeCover(player)
            runCatching { player.setVolume(if (audioEnabled) 1f else 0f, if (audioEnabled) 1f else 0f) }
        },
        )
    }
}

private fun TextureView.scaleTypeCover(player: MediaPlayer) {
    // Always center-crop into the measured cover bounds; Compose gestures then zoom/pan within that clipped frame.
    runCatching {
        val vw = width.toFloat(); val vh = height.toFloat()
        val mw = player.videoWidth.toFloat(); val mh = player.videoHeight.toFloat()
        if (vw <= 0f || vh <= 0f || mw <= 0f || mh <= 0f) return
        val scale = maxOf(vw / mw, vh / mh)
        val matrix = Matrix().apply { setScale(mw * scale / vw, mh * scale / vh, vw / 2f, vh / 2f) }
        setTransform(matrix)
    }
}

@Composable
internal fun MomentCommentRow(comment: NoteComment, ink: Color, muted: Color, backgroundsForOutline: List<Color>, chosenOutline: Color?, onDelete: () -> Unit, showDelete: Boolean = true) {
    val context = LocalContext.current
    var showPhoto by remember(comment.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        if (comment.text.isNotBlank()) {
            ThemeText(comment.text, color = ink, fontSize = 14.sp, lineHeight = 20.sp, backgroundsForOutline = backgroundsForOutline, chosenOutline = chosenOutline)
        }
        if (comment.mediaPath.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            val media = Attachment(noteId = 0L, kind = comment.mediaKind.ifBlank { "photo" }, path = comment.mediaPath)
            MomentMediaTile(
                media,
                modifier = Modifier.fillMaxWidth().heightIn(max = 190.dp),
                onClick = {
                    if (media.kind == "video") openStoredMedia(context, media) else showPhoto = true
                },
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ThemeText(formatDateTime(comment.createdAt), color = muted, fontSize = 11.sp, modifier = Modifier.weight(1f), backgroundsForOutline = backgroundsForOutline, chosenOutline = chosenOutline)
            if (showDelete) {
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = tr(R.string.comment_delete), tint = muted, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
    if (showPhoto) FullscreenPhotoPager(listOf(comment.mediaPath), 0) { showPhoto = false }
}

@Composable
private fun MomentsGridSelector(selectedSlots: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
    ) {
        ThemeText(tr(R.string.moments_grid_view), color = CangxiaMuted, fontSize = 12.sp)
        Spacer(Modifier.size(8.dp))
        listOf(4, 9).forEach { slots ->
            val selected = selectedSlots == slots
            Box(
                Modifier
                    .padding(start = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) CangxiaAccent.copy(alpha = .18f) else Color.Transparent)
                    .border(1.dp, if (selected) CangxiaAccent else CangxiaBorder, RoundedCornerShape(8.dp))
                    .clickable { onSelect(slots) }
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                ThemeText(tr(if (slots == 4) R.string.moments_grid_4 else R.string.moments_grid_9), color = if (selected) CangxiaAccent else CangxiaMuted, fontSize = 12.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MomentMediaGrid(attachments: List<Attachment>, gridSlots: Int) {
    val images = attachments.filter { isMomentsImageKind(it.kind) }
    val videos = attachments.filter { it.kind == "video" }
    if (images.isEmpty() && videos.isEmpty()) return
    // The 4/9 choice is specifically the photo grid. Videos remain visible and keep their
    // existing player flow, but do not consume photo slots or inflate the photo +N count.
    val mediaKinds = remember(attachments) { attachments.map { it.kind } }
    val plan = momentsImageGridPlan(mediaKinds, gridSlots)
    val imagePaths = images.map { it.path }
    val context = LocalContext.current
    var viewerStartIndex by remember(attachments) { mutableIntStateOf(-1) }
    // 2.6.6.8: tiles shrink to fit so the 9-cell grid is always 3 per row (3×3), never wrapping to 2.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val tile = momentsTileSizeDp(maxWidth.value, plan.columns, 6f, 96f).dp
    Column {
    if (images.isNotEmpty()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            maxItemsInEachRow = plan.columns,
        ) {
            images.take(plan.visibleCount).forEachIndexed { index, item ->
                val overflow = if (index == plan.visibleCount - 1) plan.overflowCount else 0
                MomentMediaTile(
                    attachment = item,
                    modifier = Modifier.size(tile),
                    overflowCount = overflow,
                    onClick = { viewerStartIndex = index },
                )
            }
        }
    }
    if (videos.isNotEmpty()) {
        if (images.isNotEmpty()) Spacer(Modifier.height(6.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            maxItemsInEachRow = plan.columns,
        ) {
            videos.forEach { video ->
                MomentMediaTile(
                    attachment = video,
                    modifier = Modifier.size(tile),
                    onClick = { openStoredMedia(context, video) },
                )
            }
        }
    }
    }
    }
    if (viewerStartIndex >= 0 && imagePaths.isNotEmpty()) {
        FullscreenPhotoPager(imagePaths, viewerStartIndex) { viewerStartIndex = -1 }
    }
}

@Composable
private fun MomentMediaTile(
    attachment: Attachment,
    modifier: Modifier = Modifier,
    overflowCount: Int = 0,
    onClick: () -> Unit,
) {
    val thumb = rememberAttachmentThumbnail(attachment)
    Box(
        modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFFE7E5E0)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (thumb != null) Image(thumb, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else ThemeText(if (attachment.kind == "video") "▶" else tr(R.string.comment_add_media), color = CangxiaMuted)
        if (attachment.kind == "video") Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
        if (overflowCount > 0) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .52f)), contentAlignment = Alignment.Center) {
                ThemeText("+$overflowCount", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, backgroundForOutline = Color.Black)
            }
        }
    }
}

@Composable
private fun UriMediaPreview(uri: Uri, onClick: () -> Unit) {
    val context = LocalContext.current
    val thumb by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val type = context.contentResolver.getType(uri).orEmpty()
                if (type.startsWith("video/")) {
                    val retriever = android.media.MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        retriever.getFrameAtTime(0, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.asImageBitmap()
                    } finally { retriever.release() }
                } else {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                        var sample = 1
                        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 512) sample *= 2
                        BitmapFactory.decodeStream(input, null, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
                    }
                }
            }.getOrNull()
        }
    }
    Box(Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).background(CangxiaBorder).clickable { onClick() }, contentAlignment = Alignment.Center) {
        thumb?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            ?: ThemeText(tr(R.string.comment_add_media), color = CangxiaMuted, fontSize = 10.sp)
    }
}

private fun openStoredMedia(context: android.content.Context, attachment: Attachment) {
    runCatching {
        val file = MediaFiles.file(context, attachment.path)
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val mime = when (attachment.kind) {
            "video" -> "video/*"
            "gif" -> "image/gif"
            else -> "image/*"
        }
        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
}

private fun openUriMedia(context: android.content.Context, uri: Uri) {
    runCatching {
        val mime = context.contentResolver.getType(uri) ?: "image/*"
        context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
}
