package com.zilo1002.cangxia.ui.templates

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.ui.theme.CangxiaPaper

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.templates.CollectionBook
import com.zilo1002.cangxia.data.templates.CollectionEntry
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Paper = Color(0xFFF3EDE3)
private val Card = Color(0xFFFBF8F2)
private val Ink = Color(0xFF2B2622)
private val Sub = Color(0xFF8A7E72)
private val Rust = Color(0xFFB5523B)
private val Rule = Color(0xFFD9CFC2)
private val Dash = Color(0xFFB9AC97)

/**
 * 2.2.4: one picture picker for templates (收集册 pages and 图片框 fields). Opens the system photo picker; the chosen
 * picture is copied into the app's media folder like any inserted photo and [onPicked] gets its file name.
 * Call [TemplateImagePicker.launch] with a tag saying where the picture goes; the tag comes back with the file.
 */
class TemplateImagePicker internal constructor(
    private val start: (String) -> Unit,
    private val startMany: (String, Int) -> Unit = { t, _ -> start(t) },
    private val startMedia: (String) -> Unit = { t -> start(t) },
    private val startManyMedia: (String, Int) -> Unit = { t, m -> startMany(t, m) },
) {
    fun launch(tag: String) = start(tag)

    /** 2.2.7: up to [max] pictures at once (收集册 pages); [onPicked] gets each in order. */
    fun launchMany(tag: String, max: Int) = if (max <= 1) start(tag) else startMany(tag, max)

    /** 2.4.0 收集册单页视频: pictures and videos (a page's first frame is a video's cover). */
    fun launchMedia(tag: String) = startMedia(tag)

    /** 2.4.0: up to [max] pictures/videos at once; the media callback reports each file's kind. */
    fun launchManyMedia(tag: String, max: Int) = if (max <= 1) startMedia(tag) else startManyMedia(tag, max)
}

@Composable
fun rememberTemplateImagePicker(
    onPicked: (tag: String, fileName: String) -> Unit,
    /** 2.4.0: picks made through the media launchers, with the file's kind (video or not). */
    onPickedMedia: (tag: String, fileName: String, isVideo: Boolean) -> Unit = { t, f, _ -> onPicked(t, f) },
): TemplateImagePicker {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingTag by rememberSaveable { mutableStateOf("") }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        val tag = pendingTag
        if (uri != null && tag.isNotEmpty()) scope.launch {
            val name = withContext(Dispatchers.IO) { MediaFiles.copyUri(context, uri) }
            if (name != null) onPicked(tag, name)
            else Toast.makeText(context, tr(R.string.image_unreadable), Toast.LENGTH_SHORT).show()
        }
    }
    var pendingMax by rememberSaveable { mutableStateOf(com.zilo1002.cangxia.data.templates.CollectionBook.MAX_PHOTOS) }
    val many = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(com.zilo1002.cangxia.data.templates.CollectionBook.MAX_PHOTOS)) { uris: List<Uri> ->
        val tag = pendingTag
        if (uris.isNotEmpty() && tag.isNotEmpty()) scope.launch {
            if (uris.size > pendingMax) Toast.makeText(context, tr(R.string.collection_max_images, com.zilo1002.cangxia.data.templates.CollectionBook.MAX_PHOTOS), Toast.LENGTH_SHORT).show()
            var failed = false
            for (uri in uris.take(pendingMax)) {
                val name = withContext(Dispatchers.IO) { MediaFiles.copyUri(context, uri) }
                if (name != null) onPicked(tag, name) else failed = true
            }
            if (failed) Toast.makeText(context, tr(R.string.image_unreadable), Toast.LENGTH_SHORT).show()
        }
    }
    fun copyMedia(uris: List<Uri>) {
        val tag = pendingTag
        if (uris.isEmpty() || tag.isEmpty()) return
        scope.launch {
            var failed = false
            for (uri in uris.take(pendingMax)) {
                val isVideo = context.contentResolver.getType(uri).orEmpty().startsWith("video")
                val name = withContext(Dispatchers.IO) { MediaFiles.copyUri(context, uri) }
                if (name != null) onPickedMedia(tag, name, isVideo) else failed = true
            }
            if (failed) Toast.makeText(context, tr(R.string.image_unreadable), Toast.LENGTH_SHORT).show()
        }
    }
    val mediaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        pendingMax = 1
        if (uri != null) copyMedia(listOf(uri))
    }
    val manyMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(com.zilo1002.cangxia.data.templates.CollectionBook.MAX_PHOTOS)) { uris: List<Uri> ->
        copyMedia(uris)
    }
    return remember(launcher, many, mediaLauncher, manyMedia) {
        TemplateImagePicker({ tag ->
            pendingTag = tag
            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }, { tag, max ->
            pendingTag = tag
            pendingMax = max
            many.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }, { tag ->
            pendingTag = tag
            pendingMax = 1
            mediaLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
        }, { tag, max ->
            pendingTag = tag
            pendingMax = max
            manyMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
        })
    }
}

/** A photo from the app's media folder, decoded off the main thread (null while loading or when it is gone). */
@Composable
internal fun rememberMediaBitmap(path: String?, maxPx: Int = 1000): Bitmap? {
    val context = LocalContext.current
    val bmp by produceState<Bitmap?>(null, path, maxPx) {
        value = if (path.isNullOrEmpty()) null else withContext(Dispatchers.IO) { TemplateArt.photo(context, path, maxPx) }
    }
    return bmp
}

/** A dashed, rounded frame (empty picture places, 新建 tiles). */
internal fun Modifier.dashedFrame(color: Color = Dash, radiusDp: Float = 8f): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusDp.dp.toPx()),
        style = Stroke(width = 1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
    )
}

/** 2.4.1: long-pressing one picture/video of a 收集册 page asks here first; the page's words stay either way. */
@Composable
internal fun CollectionDeleteMediaDialog(isVideo: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { CleanDialogWindow(); ThemeText(tr(if (isVideo) R.string.collection_delete_media_title_video else R.string.collection_delete_media_title_photo), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        text = { ThemeText(tr(R.string.collection_delete_media_message), backgroundForOutline = MaterialTheme.colorScheme.surface) },
        confirmButton = {
            TextButton(onClick = onConfirm) { ThemeText(tr(R.string.delete), color = Rust, backgroundForOutline = MaterialTheme.colorScheme.surface) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { ThemeText(tr(R.string.back), color = Ink, backgroundForOutline = MaterialTheme.colorScheme.surface) }
        },
    )
}

/**
 * 2.2.4 收集册 while writing: one row per page — the picture on the left (tap to choose or change it), its words on
 * the right — with move up / down and remove, then 「＋ 添加一页」 (no limit).
 */
@Composable
fun CollectionBookEditor(
    entries: List<CollectionEntry>,
    photoOf: (String) -> String?,
    onChange: (List<CollectionEntry>) -> Unit,
    onPickImage: (Int) -> Unit,
    onRemovePage: (Int) -> Unit,
    textColor: Color,
    modifier: Modifier = Modifier,
    /** 2.2.7: removes every picture of a page. */
    onClearImages: (Int) -> Unit = {},
    /** 2.4.1: long-press one picture/video asks first, then removes just it (page index, picture index). */
    onRemoveMedia: (Int, Int) -> Unit = { _, _ -> },
) {
    val rows = entries.ifEmpty { listOf(CollectionEntry()) }
    // 2.4.1: the (page, picture) a long-press is asking about, pending the confirm dialog.
    var pendingDelete by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    Column(modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        ThemeText(tr(R.string.collection_editor_note), style = MaterialTheme.typography.bodySmall, color = Sub, modifier = Modifier.padding(bottom = 8.dp), backgroundForOutline = CangxiaPaper)
        rows.forEachIndexed { i, entry ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(10.dp)).background(Card.copy(alpha = .86f))
                    .border(1.dp, Rule, RoundedCornerShape(10.dp)).padding(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(Modifier.width(112.dp)) {
                    ThemeText(tr(R.string.collection_page_n, i + 1), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Rust, modifier = Modifier.padding(bottom = 4.dp), backgroundForOutline = Card)
                    val paths = entry.anchors.map(photoOf)
                    if (paths.size <= 1) PictureSlot(path = paths.firstOrNull(), label = tr(R.string.collection_pick_media), isVideo = entry.anchors.firstOrNull()?.let { entry.isVideo(it) } == true, onClick = { onPickImage(i) },
                        onLongClick = if (paths.isNotEmpty()) ({ pendingDelete = i to 0 }) else null,
                        modifier = Modifier.width(112.dp).aspectRatio(1f))
                    else PhotoGrid(paths, Modifier.width(112.dp).aspectRatio(1f).clip(RoundedCornerShape(6.dp)), maxPx = 300, isVideo = { k -> entry.anchors.getOrNull(k)?.let { entry.isVideo(it) } == true }, onLongTap = { k -> pendingDelete = i to k }) { onPickImage(i) }
                    // 2.2.7: tap adds pictures (up to 9); this clears them.
                    if (paths.isNotEmpty()) ThemeText(
                        tr(R.string.collection_clear_images), fontSize = 11.sp, color = Sub,
                        modifier = Modifier.clickable { onClearImages(i) }.padding(top = 4.dp),
                    backgroundForOutline = Card,)
                }
                Spacer(Modifier.width(10.dp))
                OutlinedTextField(
                    value = entry.text,
                    onValueChange = { v -> onChange(rows.toMutableList().also { it[i] = entry.copy(text = v) }) },
                    placeholder = { ThemeText(tr(R.string.collection_description_hint), backgroundForOutline = Card) },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = textColor),
                    minLines = 5,
                    modifier = Modifier.weight(1f).padding(top = 18.dp),
                )
                Column(Modifier.padding(start = 2.dp, top = 14.dp)) {
                    IconButton(onClick = { onChange(rows.toMutableList().also { it.add(i - 1, it.removeAt(i)) }) }, enabled = i > 0, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.KeyboardArrowUp, contentDescription = tr(R.string.template_move_up), tint = if (i > 0) Ink else Rule)
                    }
                    IconButton(onClick = { onChange(rows.toMutableList().also { it.add(i + 1, it.removeAt(i)) }) }, enabled = i < rows.size - 1, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = tr(R.string.template_move_down), tint = if (i < rows.size - 1) Ink else Rule)
                    }
                    IconButton(onClick = { onRemovePage(i) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = tr(R.string.collection_remove_page), tint = Sub)
                    }
                }
            }
        }
        TextButton(onClick = { onChange(rows + CollectionEntry()) }, modifier = Modifier.padding(top = 4.dp)) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
            ThemeText(tr(R.string.collection_add_page), color = Ink, modifier = Modifier.padding(start = 6.dp), backgroundForOutline = CangxiaPaper)
        }
    }
    pendingDelete?.let { (page, media) ->
        val entry = rows.getOrNull(page)
        val anchor = entry?.anchors?.getOrNull(media)
        if (entry != null && anchor != null) {
            CollectionDeleteMediaDialog(
                isVideo = entry.isVideo(anchor),
                onDismiss = { pendingDelete = null },
                onConfirm = {
                    pendingDelete = null
                    onRemoveMedia(page, media)
                },
            )
        }
    }
}

/**
 * 2.2.7: a page's pictures as a grid filling the picture place (1, 2 side by side, 3 in a row, 2×2, up to 3×3; see
 * [CollectionBook.gridOf]); the place keeps its size. [onTap] gets the tapped picture's index.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun PhotoGrid(paths: List<String?>, modifier: Modifier = Modifier, maxPx: Int = 700, isVideo: (Int) -> Boolean = { false }, onLongTap: ((Int) -> Unit)? = null, onTap: (Int) -> Unit) {
    val (cols, rows) = CollectionBook.gridOf(paths.size)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (r in 0 until rows) Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (c in 0 until cols) {
                val k = r * cols + c
                val tap = if (k < paths.size) {
                    if (onLongTap != null) Modifier.combinedClickable(onClick = { onTap(k) }, onLongClick = { onLongTap(k) })
                    else Modifier.clickable { onTap(k) }
                } else Modifier
                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFFEFE7DA)).then(tap)) {
                    if (k < paths.size) {
                        val bmp = rememberMediaBitmap(paths[k], maxPx)
                        if (bmp != null) Image(bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        if (bmp != null && isVideo(k)) VideoBadge(Modifier.align(Alignment.Center))
                    }
                }
            }
        }
    }
}

/** A picture place: the chosen picture, or a dashed frame with a picture icon and [label]. */
@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun PictureSlot(path: String?, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, isVideo: Boolean = false, onLongClick: (() -> Unit)? = null) {
    val bmp = rememberMediaBitmap(path, 600)
    Box(
        modifier.clip(RoundedCornerShape(6.dp)).then(
            if (onLongClick != null) Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
            else Modifier.clickable(onClick = onClick),
        )
            .then(if (bmp == null) Modifier.background(Color(0xFFEFE7DA)).dashedFrame(radiusDp = 6f) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(bmp.asImageBitmap(), contentDescription = label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (isVideo) VideoBadge(Modifier.align(Alignment.Center))
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = Dash, modifier = Modifier.size(28.dp))
                ThemeText(label, fontSize = 11.sp, color = Sub, modifier = Modifier.padding(top = 4.dp), backgroundForOutline = Color(0xFFEFE7DA))
            }
        }
    }
}

/** 2.4.0: the play mark on a video tile (its first frame shows behind it). */
@Composable
internal fun VideoBadge(modifier: Modifier = Modifier) {
    Box(
        modifier.size(30.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color(0xAAFBF8F2)),
        contentAlignment = Alignment.Center,
    ) {
        Text("▶", fontSize = 13.sp, color = Rust)
    }
}

/**
 * 2.2.4 收集册 in the reader: an album. Swipe sideways for the next page; tap the page to turn it over — the front is
 * the picture, the back its words. 「3 / 8」 under it says where you are.
 */
@Composable
fun CollectionAlbum(
    body: String, photoOf: (String) -> String?, title: String, modifier: Modifier = Modifier,
    /** 2.2.5: the font the writer picked for the letter (null = the album's serif). */
    fontFamily: FontFamily? = null,
    /** 2.4.1: long-press one picture/video asks first, then hands its anchor here to delete (null = no long-press). */
    onDeleteMedia: ((String) -> Unit)? = null,
) {
    val face = fontFamily ?: FontFamily.Serif
    val pages = remember(body) { CollectionBook.shown(CollectionBook.parse(body)) }
    Column(modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (title.isNotBlank()) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontFamily = face, color = Ink, modifier = Modifier.padding(bottom = 10.dp))
        }
        if (pages.isEmpty()) {
            Text(tr(R.string.collection_empty), color = Sub, modifier = Modifier.padding(vertical = 40.dp))
            return@Column
        }
        val pager = rememberPagerState(pageCount = { pages.size })
        // 2.2.7: a tapped picture opens full screen, swipeable among its page's pictures.
        var viewing by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
        viewing?.let { (files, start) ->
            if (files.isNotEmpty()) com.zilo1002.cangxia.ui.editor.features.FullscreenPhotoPager(files, start.coerceIn(0, files.size - 1)) { viewing = null }
        }
        // 2.4.0: a tapped video page plays full screen instead of opening the photo pager.
        var viewingVideo by remember { mutableStateOf<String?>(null) }
        viewingVideo?.let { file -> com.zilo1002.cangxia.ui.editor.features.FullscreenVideoPlayer(file) { viewingVideo = null } }
        // 2.4.1: the picture/video a long-press is asking about (anchor, isVideo), pending the confirm dialog.
        var pendingDelete by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
        pendingDelete?.let { (anchor, isVideo) ->
            CollectionDeleteMediaDialog(
                isVideo = isVideo,
                onDismiss = { pendingDelete = null },
                onConfirm = {
                    pendingDelete = null
                    onDeleteMedia?.invoke(anchor)
                },
            )
        }
        val flipped = remember(body) { mutableStateMapOf<Int, Boolean>() }
        HorizontalPager(
            state = pager,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 28.dp),
            pageSpacing = 14.dp,
            modifier = Modifier.fillMaxWidth(),
        ) { index ->
            AlbumLeaf(
                entry = pages[index],
                paths = pages[index].anchors.map(photoOf),
                onOpenPhoto = { k ->
                    val anchor = pages[index].anchors.getOrNull(k)
                    val file = anchor?.let(photoOf)
                    if (anchor != null && file != null && pages[index].isVideo(anchor)) viewingVideo = file
                    else viewing = pages[index].anchors.mapNotNull(photoOf) to k
                },
                onLongPressPhoto = if (onDeleteMedia != null) { k ->
                    pages[index].anchors.getOrNull(k)?.let { anchor -> pendingDelete = anchor to pages[index].isVideo(anchor) }
                } else null,
                number = index + 1,
                showBack = flipped[index] == true,
                onFlip = { flipped[index] = flipped[index] != true },
                face = face,
            )
        }
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("${pager.currentPage + 1} / ${pages.size}", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Ink)
        }
        Text(tr(R.string.collection_album_hint), fontSize = 11.sp, color = Sub, modifier = Modifier.padding(top = 4.dp))
    }
}

/** One leaf: turns over around its vertical middle; past 90° its back (the words) shows. */
@Composable
private fun AlbumLeaf(entry: CollectionEntry, paths: List<String?>, onOpenPhoto: (Int) -> Unit, number: Int, showBack: Boolean, onFlip: () -> Unit, face: FontFamily = FontFamily.Serif, onLongPressPhoto: ((Int) -> Unit)? = null) {
    val angle by animateFloatAsState(if (showBack) 180f else 0f, animationSpec = tween(520), label = "leaf")
    val density = LocalDensity.current
    val flipLabel = tr(if (showBack) R.string.collection_show_front else R.string.collection_show_back)
    Box(
        Modifier.fillMaxWidth().aspectRatio(3f / 4f)
            .graphicsLayer { rotationY = angle; cameraDistance = 14f * density.density }
            .shadow(6.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Card)
            .clickable(onClick = onFlip)
            .semantics { contentDescription = flipLabel },
    ) {
        if (angle <= 90f) {
            // Front: the picture, framed like a print, with the page number.
            Box(Modifier.fillMaxSize().padding(14.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(4.dp)).background(Color(0xFFEFE7DA)), contentAlignment = Alignment.Center) {
                    if (paths.isNotEmpty()) PhotoGrid(paths, Modifier.fillMaxSize(), maxPx = if (paths.size == 1) 1400 else 700, isVideo = { k -> entry.anchors.getOrNull(k)?.let { entry.isVideo(it) } == true }, onLongTap = onLongPressPhoto, onTap = onOpenPhoto)
                    else Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = Dash, modifier = Modifier.size(40.dp))
                }
                Text("%02d".format(number), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Rust, modifier = Modifier.align(Alignment.BottomStart))
                Text(tr(R.string.collection_tap_to_flip), fontSize = 11.sp, color = Sub, modifier = Modifier.align(Alignment.BottomEnd))
            }
        } else {
            // Back: the words, on lined paper; drawn mirrored back so they read the right way round.
            Column(
                Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }.background(Paper).padding(20.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text("%02d".format(number), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Rust)
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(1.dp).background(Rule))
                val words = InlineMediaAnchors.withoutTokens(entry.text).trim()
                Text(
                    words.ifEmpty { tr(R.string.collection_no_words) },
                    fontFamily = face, fontSize = 16.sp, lineHeight = 26.sp,
                    color = if (words.isEmpty()) Sub else Ink,
                )
            }
        }
    }
}

/**
 * 2.2.4 图片框 while writing: one picture place per image box of the template — (field key, label, chosen picture
 * file or null). A tap chooses or changes the picture; it then shows on the field's line in the letter too.
 */
@Composable
fun TemplateImageFieldsBar(fields: List<Triple<String, String, String?>>, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        ThemeText(tr(R.string.template_image_fields_title), style = MaterialTheme.typography.labelMedium, color = Sub, modifier = Modifier.padding(bottom = 6.dp), backgroundForOutline = CangxiaPaper)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            fields.forEach { (key, label, path) ->
                Column(Modifier.width(104.dp)) {
                    PictureSlot(
                        path = path,
                        label = tr(if (path == null) R.string.collection_pick_image else R.string.template_image_change),
                        onClick = { onPick(key) },
                        modifier = Modifier.width(104.dp).aspectRatio(3f / 2f),
                    )
                    ThemeText(label, fontSize = 12.sp, color = Ink, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp), backgroundForOutline = CangxiaPaper)
                }
            }
        }
    }
}
