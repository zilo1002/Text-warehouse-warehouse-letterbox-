package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.MaterialTheme

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.MediaAlign
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.MediaFrame
import com.zilo1002.cangxia.data.MediaLayout
import com.zilo1002.cangxia.data.MediaWrap
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/*
 * 1.6.6: how an inserted picture / video sits in the letter (editor, reader). See data/MediaLayout.kt for the format.
 */

/** Bounds (in window px) that a 铺满全屏 (BLEED) picture stretches to: the screen, or the reader pane in 双栏阅读. */
@Stable
class MediaBleedBounds {
    var left by mutableFloatStateOf(0f)
    var width by mutableFloatStateOf(0f)
}

val LocalMediaBleed = compositionLocalOf<MediaBleedBounds?> { null }

/** Marks the area a BLEED picture may fill (put it on the screen / pane container, before its padding). */
fun Modifier.mediaBleedHost(bounds: MediaBleedBounds): Modifier = onGloballyPositioned {
    bounds.left = it.positionInWindow().x
    bounds.width = it.size.width.toFloat()
}

@Composable
fun ProvideMediaBleed(bounds: MediaBleedBounds, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalMediaBleed provides bounds, content = content)

/** Corner shape of a picture: 12dp rounded (the old look) or square. */
fun mediaShape(layout: MediaLayout): Shape = when {
    layout.frame == MediaFrame.POLAROID -> RoundedCornerShape(if (layout.rounded) 3.dp else 0.dp)
    layout.rounded -> RoundedCornerShape(12.dp)
    else -> RectangleShape
}

/**
 * Lays out one inserted picture / video by [layout]: width and alignment inside the text column (or edge to edge),
 * corners, frame and the caption under it. [content] draws the picture itself clipped to [mediaShape].
 */
@Composable
fun LaidOutMedia(
    spec: MediaLayout,
    captionColor: Color = CangxiaMuted,
    onTap: (() -> Unit)? = null,
    /** 1.6.7: turn (degrees, clockwise) of the picture with its frame; the caption stays level. */
    rotation: Float = 0f,
    /** 1.6.7: drawn over the picture, inside its clip (magnifier, selection outline, toolbar anchor). */
    overlay: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
    /** 2.5.1.2: fill the layout cell given by the caller (a wrap pairing column) instead of
     *  shrinking again by [MediaLayout.widthFraction] on top of it. The saved layout itself
     *  is untouched — toolbar and sheet still see the real spec. */
    fillWidth: Boolean = false,
    content: @Composable () -> Unit,
) {
    val bleed = LocalMediaBleed.current
    var myLeft by remember { mutableFloatStateOf(0f) }
    val bleeding = !fillWidth && spec.align == MediaAlign.BLEED && bleed != null && bleed.width > 0f
    val outer = if (!bleeding) Modifier.fillMaxWidth() else Modifier
        .fillMaxWidth()
        .onGloballyPositioned { myLeft = it.positionInWindow().x }
        .layout { measurable, constraints ->
            // Measure at the host's full width, then shift left so it lines up with the host's left edge.
            val full = bleed!!.width.roundToInt().coerceAtLeast(constraints.minWidth)
            val placeable = measurable.measure(Constraints.fixedWidth(full).copy(minHeight = 0, maxHeight = constraints.maxHeight))
            layout(constraints.maxWidth, placeable.height) { placeable.place((bleed.left - myLeft).roundToInt(), 0) }
        }
    val shape = mediaShape(if (bleeding) spec.copy(rounded = false) else spec)
    val horizontal = when (spec.align) {
        MediaAlign.LEFT -> Alignment.Start
        MediaAlign.RIGHT -> Alignment.End
        else -> Alignment.CenterHorizontally
    }
    Column(outer, horizontalAlignment = horizontal) {
        val framed = when (spec.frame) {
            MediaFrame.NONE -> Modifier
            MediaFrame.THIN -> Modifier.border(1.dp, CangxiaInk.copy(alpha = .28f), shape).padding(3.dp)
            MediaFrame.POLAROID -> Modifier.shadow(3.dp, RoundedCornerShape(4.dp)).background(Color(0xFFFFFEFA), RoundedCornerShape(4.dp))
                .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)
            MediaFrame.SHADOW -> Modifier.padding(4.dp).shadow(10.dp, shape)
        }
        val tap = if (onTap != null) Modifier.pointerInput(onTap) { detectTapGestures(onTap = { onTap() }) } else Modifier
        val turned = if (rotation != 0f) Modifier.graphicsLayer { rotationZ = rotation } else Modifier
        Column(Modifier.fillMaxWidth(if (fillWidth) 1f else spec.widthFraction).then(turned).then(framed)) {
            Box(Modifier.fillMaxWidth().clip(shape).then(tap)) {
                content()
                overlay?.invoke(this)
            }
            if (spec.frame == MediaFrame.POLAROID) {
                // The instant-photo frame keeps its wide bottom edge; the caption is written there.
                Text(
                    spec.caption, color = Color(0xFF4A463F), fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp).then(if (spec.caption.isBlank()) Modifier.height(14.dp) else Modifier),
                )
            }
        }
        if (spec.frame != MediaFrame.POLAROID && spec.caption.isNotBlank()) {
            Text(
                spec.caption, color = captionColor, fontSize = 13.sp,
                textAlign = when (spec.align) { MediaAlign.LEFT -> TextAlign.Start; MediaAlign.RIGHT -> TextAlign.End; else -> TextAlign.Center },
                modifier = Modifier.fillMaxWidth(if (fillWidth || spec.align == MediaAlign.BLEED) 1f else spec.widthFraction).padding(top = 6.dp, start = 4.dp, end = 4.dp),
            )
        }
    }
}

/** Bottom sheet with the layout options of one picture / video. Every change applies immediately. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MediaLayoutSheet(
    layout: MediaLayout,
    isVideo: Boolean,
    /** 2.5.1.1: GIF sheets get the GIF title; pictures and GIFs (never videos) offer 环绕方式. */
    isGif: Boolean = false,
    showWrap: Boolean = false,
    onChange: (MediaLayout) -> Unit,
    onDismiss: () -> Unit,
    /** 1.6.7: only 圆角 / 相框 / 说明 (alignment and size live on the floating toolbar). */
    moreOnly: Boolean = false,
) {
    var current by remember { mutableStateOf(layout) }
    var caption by remember { mutableStateOf(layout.caption) }
    fun update(next: MediaLayout) { current = next; onChange(next) }
    com.zilo1002.cangxia.ui.theme.ThemedModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            ThemeText(tr(if (moreOnly) R.string.media_tool_more else if (isVideo) R.string.media_layout_title_video else if (isGif) R.string.media_layout_title_gif else R.string.media_layout_title), fontSize = 18.sp, fontFamily = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleFamily, color = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleInk, backgroundForOutline = MaterialTheme.colorScheme.surface)
            Spacer(Modifier.height(14.dp))
            if (!moreOnly) {
            ThemeText(tr(R.string.media_layout_align), fontSize = 13.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    MediaAlign.LEFT to R.string.media_align_left, MediaAlign.CENTER to R.string.media_align_center,
                    MediaAlign.RIGHT to R.string.media_align_right, MediaAlign.FILL to R.string.media_align_fill,
                    MediaAlign.BLEED to R.string.media_align_bleed,
                ).forEach { (align, label) ->
                    FilterChip(selected = current.align == align, onClick = {
                        // Picking 左/中/右 from a full-width layout starts at a visible size (75%).
                        val width = if (align.usesWidth && !current.align.usesWidth && current.widthPercent == 100) 75 else current.widthPercent
                        update(current.copy(align = align, widthPercent = width))
                    }, label = { ThemeText(tr(label), backgroundForOutline = MaterialTheme.colorScheme.surface) })
                }
            }
            Spacer(Modifier.height(10.dp))
            ThemeText(tr(R.string.media_layout_size), fontSize = 13.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MediaLayout.WIDTHS.forEach { w ->
                    FilterChip(
                        selected = current.align.usesWidth && current.widthPercent == w,
                        enabled = current.align.usesWidth,
                        onClick = { update(current.copy(widthPercent = w)) },
                        label = { ThemeText("$w%", backgroundForOutline = MaterialTheme.colorScheme.surface) },
                    )
                }
            }
            if (!current.align.usesWidth) ThemeText(tr(R.string.media_layout_size_hint), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            Spacer(Modifier.height(10.dp))
            }
            if (showWrap) {
            ThemeText(tr(R.string.media_layout_wrap), fontSize = 13.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    MediaWrap.INLINE to R.string.media_wrap_inline, MediaWrap.BEHIND to R.string.media_wrap_behind,
                    MediaWrap.SQUARE to R.string.media_wrap_square, MediaWrap.TIGHT to R.string.media_wrap_tight,
                    MediaWrap.TOP_BOTTOM to R.string.media_wrap_top_bottom,
                ).forEach { (wrap, label) ->
                    FilterChip(selected = current.wrap == wrap, onClick = { update(current.copy(wrap = wrap)) }, label = { ThemeText(tr(label), backgroundForOutline = MaterialTheme.colorScheme.surface) })
                }
            }
            ThemeText(tr(R.string.media_wrap_hint), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            Spacer(Modifier.height(10.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ThemeText(tr(R.string.media_layout_rounded), fontSize = 15.sp, color = CangxiaInk, modifier = Modifier.weight(1f), backgroundForOutline = MaterialTheme.colorScheme.surface)
                Switch(checked = current.rounded, onCheckedChange = { update(current.copy(rounded = it)) })
            }
            Spacer(Modifier.height(6.dp))
            ThemeText(tr(R.string.media_layout_frame), fontSize = 13.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    MediaFrame.NONE to R.string.media_frame_none, MediaFrame.THIN to R.string.media_frame_thin,
                    MediaFrame.POLAROID to R.string.media_frame_polaroid, MediaFrame.SHADOW to R.string.media_frame_shadow,
                ).forEach { (frame, label) ->
                    FilterChip(selected = current.frame == frame, onClick = { update(current.copy(frame = frame)) }, label = { ThemeText(tr(label), backgroundForOutline = MaterialTheme.colorScheme.surface) })
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(MediaLayout.MAX_CAPTION); update(current.copy(caption = caption)) },
                label = { ThemeText(tr(R.string.media_layout_caption), backgroundForOutline = MaterialTheme.colorScheme.surface) },
                singleLine = false, maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.TextButton(onClick = {
                caption = ""
                update(if (moreOnly) current.copy(rounded = true, frame = MediaFrame.NONE, caption = "") else MediaLayout.DEFAULT)
            }) { ThemeText(tr(R.string.media_layout_reset), backgroundForOutline = MaterialTheme.colorScheme.surface) }
        }
    }
}

/** Full-screen picture viewer: pinch to zoom (1–5×), drag to pan, double tap to reset, ✕ or back to close. */
@Composable
fun FullscreenPhotoViewer(fileName: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var missing by remember { mutableStateOf(false) }
    LaunchedEffect(fileName) {
        bitmap = withContext(Dispatchers.IO) {
            val file = MediaFiles.file(context, fileName)
            if (!file.isFile) { missing = true; return@withContext null }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) { CleanDialogWindow();
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            val image = bitmap
            if (image != null) {
                Image(
                    bitmap = image.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale = (scale * zoom).coerceIn(1f, 5f)
                                offset = if (scale == 1f) Offset.Zero else offset + pan
                            }
                        }
                        .pointerInput(Unit) { detectTapGestures(onDoubleTap = { scale = if (scale > 1f) 1f else 2.5f; offset = Offset.Zero }) }
                        .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                )
            } else {
                ThemeText(tr(if (missing) R.string.image_missing else R.string.loading), color = Color.White, backgroundForOutline = Color.Black)
            }
            // 2.2.9: 下载 (the original file into the gallery) and 分享.
            if (!missing) MediaSaveShareBar(fileName, Modifier.align(Alignment.BottomCenter))
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).background(CangxiaPaper, CircleShape)) {
                Icon(Icons.Default.Close, contentDescription = tr(R.string.close_fullscreen), tint = CangxiaInk)
            }
        }
    }
}

/**
 * 2.2.7: the full-screen viewer for several pictures (a 收集册 page): swipe sideways between them, pinch to zoom
 * (1–5×; while zoomed, one finger pans instead of swiping), double tap to reset, ✕ or back to close.
 */
@Composable
fun FullscreenPhotoPager(fileNames: List<String>, startIndex: Int, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val pager = androidx.compose.foundation.pager.rememberPagerState(initialPage = startIndex, pageCount = { fileNames.size })
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) { CleanDialogWindow();
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.pager.HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 0) { page ->
                val name = fileNames[page]
                var bitmap by remember(name) { mutableStateOf<Bitmap?>(null) }
                var missing by remember(name) { mutableStateOf(false) }
                LaunchedEffect(name) {
                    bitmap = withContext(Dispatchers.IO) {
                        val file = MediaFiles.file(context, name)
                        if (!file.isFile) { missing = true; return@withContext null }
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(file.absolutePath, bounds)
                        var sample = 1
                        while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
                        BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
                    }
                }
                var scale by remember(name) { mutableFloatStateOf(1f) }
                var offset by remember(name) { mutableStateOf(Offset.Zero) }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val image = bitmap
                    if (image != null) Image(
                        bitmap = image.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                            .pointerInput(name) {
                                // Zoom with two fingers, pan only while zoomed; a one-finger swipe at 1× goes to the pager.
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        if (event.changes.size > 1 || scale > 1f) {
                                            val zoom = event.calculateZoom()
                                            val pan = event.calculatePan()
                                            scale = (scale * zoom).coerceIn(1f, 5f)
                                            offset = if (scale == 1f) Offset.Zero else offset + pan
                                            event.changes.forEach { if (it.position != it.previousPosition) it.consume() }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                            .pointerInput(name) { detectTapGestures(onDoubleTap = { scale = if (scale > 1f) 1f else 2.5f; offset = Offset.Zero }) }
                            .graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                    ) else ThemeText(tr(if (missing) R.string.image_missing else R.string.loading), color = Color.White, backgroundForOutline = Color.Black)
                }
            }
            if (fileNames.size > 1) ThemeText(
                "${pager.currentPage + 1} / ${fileNames.size}", color = Color.White,
                modifier = Modifier.align(Alignment.TopStart).padding(24.dp),
            backgroundForOutline = Color.Black,)
            fileNames.getOrNull(pager.currentPage)?.let { MediaSaveShareBar(it, Modifier.align(Alignment.BottomCenter)) }
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).background(CangxiaPaper, CircleShape)) {
                Icon(Icons.Default.Close, contentDescription = tr(R.string.close_fullscreen), tint = CangxiaInk)
            }
        }
    }
}

/** Full-screen video player (same inline player, letterboxed on black). */
@Composable
fun FullscreenVideoPlayer(fileName: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) { CleanDialogWindow();
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            VideoBlock(fileName = fileName, onDelete = null, fullScreen = true)
            MediaSaveShareBar(fileName, Modifier.align(Alignment.TopStart).padding(top = 8.dp))
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).background(CangxiaPaper, CircleShape)) {
                Icon(Icons.Default.Close, contentDescription = tr(R.string.close_fullscreen), tint = CangxiaInk)
            }
        }
    }
}

/** 2.5.1.1: full-screen GIF viewer (the GIF keeps playing, black around it).
 *  2.5.1.2: pinch to zoom (1–5×), drag to pan while zoomed, double tap toggles 1×/2.5×,
 *  like the photo viewer; the download/share bar and ✕ stay on top. */
@Composable
fun FullscreenGifViewer(fileName: String, onDismiss: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) { CleanDialogWindow();
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            Box(
                Modifier.fillMaxSize()
                    .pointerInput(fileName) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 5f)
                            offset = if (scale == 1f) Offset.Zero else offset + pan
                        }
                    }
                    .pointerInput(fileName) {
                        detectTapGestures(onDoubleTap = { scale = if (scale > 1f) 1f else 2.5f; offset = Offset.Zero })
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.graphicsLayer(scaleX = scale, scaleY = scale, translationX = offset.x, translationY = offset.y),
                    contentAlignment = Alignment.Center,
                ) {
                    GifBlock(fileName = fileName, onDelete = null, fullScreen = true)
                }
            }
            MediaSaveShareBar(fileName, Modifier.align(Alignment.TopStart).padding(top = 8.dp))
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).background(CangxiaPaper, CircleShape)) {
                Icon(Icons.Default.Close, contentDescription = tr(R.string.close_fullscreen), tint = CangxiaInk)
            }
        }
    }
}

/** Read-only picture / video / GIF in the reader, laid out by its saved layout; tap opens it full screen. */
@Composable
fun ReaderMedia(kind: String, fileName: String, layout: MediaLayout, captionColor: Color, rotation: Float = 0f) {
    var full by remember { mutableStateOf(false) }
    // 2.5.1.1: a GIF stored by an older version as a photo (file ends .gif) still animates here.
    val effectiveKind = com.zilo1002.cangxia.data.MediaKinds.effectiveKind(kind, fileName)
    if (effectiveKind == "video") {
        LaidOutMedia(layout, captionColor, rotation = rotation) {
            Box {
                VideoBlock(fileName = fileName, onDelete = null, shape = mediaShape(layout), fixedHeight = layout.isDefault || layout.widthFraction == 1f)
                IconButton(
                    onClick = { full = true },
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).background(Color(0x66000000), CircleShape),
                ) { Text("⛶", color = Color.White, fontSize = 16.sp) }
            }
        }
        if (full) FullscreenVideoPlayer(fileName) { full = false }
    } else if (effectiveKind == "gif") {
        LaidOutMedia(layout, captionColor, onTap = { full = true }, rotation = rotation) {
            GifBlock(fileName = fileName, onDelete = null, shape = mediaShape(layout))
        }
        if (full) FullscreenGifViewer(fileName) { full = false }
    } else {
        LaidOutMedia(layout, captionColor, onTap = { full = true }, rotation = rotation) {
            PhotoBlock(fileName = fileName, onDelete = null, shape = mediaShape(layout))
        }
        if (full) FullscreenPhotoViewer(fileName) { full = false }
    }
}
