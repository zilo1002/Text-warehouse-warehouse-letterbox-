package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText

import androidx.compose.foundation.gestures.detectTapGestures
import com.zilo1002.cangxia.util.tr

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import android.widget.ImageView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaNoteInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Button that opens the system Photo Picker (images + videos, up to 5).
 * Needs no storage permission. The caller copies the picked content URIs
 * into filesDir/media and keeps the file names.
 */
@Composable
fun MediaPickerButton(
    onPicked: (uris: List<Uri>) -> Unit,
    tint: androidx.compose.ui.graphics.Color = CangxiaInk,
    detailTint: androidx.compose.ui.graphics.Color = CangxiaAccentDark,
    labelColor: androidx.compose.ui.graphics.Color = CangxiaMuted,
    /** 2.4.9.8: 工具栏底色，传给字形描边/标签翻色判定（null = 不处理，与旧行为一致）。 */
    background: androidx.compose.ui.graphics.Color? = null,
) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
    ) { uris -> if (uris.isNotEmpty()) onPicked(uris) }
    // 1.8.8: same cell, icon size and label as the other toolbar tools, with a single icon.
    com.zilo1002.cangxia.ui.editor.EditorToolButton(
        glyph = com.zilo1002.cangxia.ui.editor.EditorToolGlyph.IMAGE,
        label = tr(R.string.media_library),
        onClick = { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
        tint = tint,
        detailTint = detailTint,
        background = background,
    )
}

/**
 * Displays an image file from filesDir/media, downsampled so the longest
 * side is at most 1024px (avoids OOM on large photos).
 */
@Composable
fun PhotoBlock(
    fileName: String,
    /** 1.6.6: null = no delete button here (inside MovableBlock, which has the one delete button; reader). */
    onDelete: (() -> Unit)?,
    fullScreen: Boolean = false,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(12.dp),
) {
    val context = LocalContext.current
    // Decoded bitmaps survive remounts (resize / wrap-mode key changes): no 加载中 flash.
    var bitmap by remember(fileName) { mutableStateOf(PhotoBitmapCache.get(fileName)) }
    // Bounds ratio is known before the full decode, so even the loading placeholder
    // takes the loaded picture's height instead of a fixed 180.dp that the wrap
    // measurement would otherwise record as the media height.
    var photoRatio by remember(fileName) {
        mutableStateOf(PhotoBitmapCache.get(fileName)?.let {
            if (it.width > 0 && it.height > 0) it.width.toFloat() / it.height.toFloat() else null
        })
    }
    var missing by remember(fileName) { mutableStateOf(false) }

    LaunchedEffect(fileName) {
        if (bitmap != null) return@LaunchedEffect
        bitmap = withContext(Dispatchers.IO) {
            val file = File(context.filesDir, "media/$fileName")
            if (!file.exists()) {
                missing = true
                return@withContext null
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                photoRatio = bounds.outWidth.toFloat() / bounds.outHeight.toFloat()
            }
            var sample = 1
            while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) {
                sample *= 2
            }
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )?.asImageBitmap()?.also { PhotoBitmapCache.put(fileName, it) }
        }
    }

    // Anchor the box to the bitmap's own aspect (like GifBlock): the displayed
    // height is width/ratio whatever constraints the row/cell imposes, so the
    // picture is never cropped to a short strip by a stale cell height and the
    // height measured for the beside cap is the height actually shown.
    val ratio = bitmap?.let {
        if (it.width > 0 && it.height > 0) it.width.toFloat() / it.height.toFloat() else null
    } ?: photoRatio
    val anchored = !fullScreen && ratio != null && ratio > 0f && ratio.isFinite()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (anchored) Modifier.aspectRatio(ratio!!) else Modifier)
            .clip(shape),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!,
                contentDescription = fileName,
                contentScale = if (fullScreen) ContentScale.Fit else ContentScale.FillWidth,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = if (fullScreen) Modifier.fillMaxSize().background(CangxiaPaper) else Modifier.fillMaxWidth().then(if (anchored) Modifier.aspectRatio(ratio!!) else Modifier.height(180.dp)).background(CangxiaPaper),
                contentAlignment = Alignment.Center,
            ) {
                ThemeText(
                    text = if (missing) tr(R.string.image_missing) else tr(R.string.loading),
                    fontSize = 14.sp,
                    color = CangxiaMuted,
                    backgroundForOutline = CangxiaPaper,
                )
            }
        }
        if (onDelete != null) IconButton(
            onClick = onDelete,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(36.dp)
                .background(CangxiaPaper, CircleShape),
        ) {
            Icon(
                Icons.Default.Delete,
                contentDescription = stringResource(R.string.m2_media_delete),
                tint = CangxiaNoteInk,
            )
        }
    }
}

/** Small process-wide cache of decoded inline photos (keyed by media file name). */
internal object PhotoBitmapCache {
    private val map = object : LinkedHashMap<String, androidx.compose.ui.graphics.ImageBitmap>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, androidx.compose.ui.graphics.ImageBitmap>) = size > 12
    }
    @Synchronized fun get(name: String) = map[name]
    @Synchronized fun put(name: String, bitmap: androidx.compose.ui.graphics.ImageBitmap) { map[name] = bitmap }
}

/**
 * Plays a video file from filesDir/media inline.
 *
 * 1.7.2: no player exists until the play button is tapped; until then the first frame
 * (read off the main thread) stands in. The player draws into a [TextureView] and is
 * released on a background thread, so leaving a note with a video never blocks the UI
 * (VideoView released its MediaPlayer on the main thread, which froze the screen on exit).
 */
@Composable
fun VideoBlock(
    fileName: String,
    /** 1.6.6: null = no delete button here (MovableBlock / reader). */
    onDelete: (() -> Unit)?,
    fullScreen: Boolean = false,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(12.dp),
    /** true: the old fixed 240dp height; false: 16:9 of its (possibly narrower) width. */
    fixedHeight: Boolean = true,
    /** 1.6.7: a tap on the picture area (not the play button) selects the video for the floating toolbar. */
    onSurfaceTap: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val file = remember(fileName) { File(context.filesDir, "media/$fileName") }
    val exists = remember(fileName) { file.exists() }
    var started by remember(fileName) { mutableStateOf(false) }
    var isPlaying by remember(fileName) { mutableStateOf(false) }
    val player = remember(fileName) { VideoPlayerHolder() }
    var poster by remember(fileName) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(fileName) {
        if (exists) poster = withContext(Dispatchers.IO) { loadVideoPoster(file) }
    }
    DisposableEffect(player) {
        onDispose { player.releaseAsync() }
    }
    val sizeModifier = if (fullScreen) Modifier.fillMaxSize() else if (fixedHeight) Modifier.fillMaxWidth().height(240.dp) else Modifier.fillMaxWidth().aspectRatio(16f / 9f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        if (!exists) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(CangxiaPaper),
                contentAlignment = Alignment.Center,
            ) {
                ThemeText(text = tr(R.string.video_missing), fontSize = 14.sp, color = CangxiaMuted, backgroundForOutline = CangxiaPaper)
            }
        } else {
            Box(sizeModifier.background(if (fullScreen) androidx.compose.ui.graphics.Color.Black else CangxiaBorder)) {
                if (started) {
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).also { view ->
                                player.attach(view, file.absolutePath, onCompletion = { isPlaying = false })
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (!isPlaying && !player.hasFirstFrame) {
                    poster?.let {
                        Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                    }
                }
            }
            if (onSurfaceTap != null) {
                Box(Modifier.matchParentSize().pointerInput(onSurfaceTap) {
                    detectTapGestures(onTap = { onSurfaceTap() })
                })
            }
            IconButton(
                onClick = {
                    if (!started) {
                        started = true
                        player.playWhenReady = true
                        isPlaying = true
                    } else if (player.isPlaying()) {
                        player.pause()
                        isPlaying = false
                    } else {
                        player.play()
                        isPlaying = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(56.dp)
                    .background(CangxiaPaper, CircleShape),
            ) {
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) {
                        stringResource(R.string.m2_media_pause)
                    } else {
                        stringResource(R.string.m2_media_play)
                    },
                    tint = CangxiaNoteInk,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        if (onDelete != null) IconButton(
            onClick = {
                player.releaseAsync()
                onDelete()
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(36.dp)
                .background(CangxiaPaper, CircleShape),
        ) {
            Icon(
                Icons.Default.Delete,
                contentDescription = stringResource(R.string.m2_media_delete),
                tint = CangxiaNoteInk,
            )
        }
    }
}

/**
 * 2.5.1.1: an animated GIF inside a letter, playing on its own frames in a loop (no extra
 * library: the platform [android.graphics.drawable.AnimatedImageDrawable] via ImageDecoder,
 * API 28+). It starts when it is composed and stops when it leaves the screen or the app is
 * paused, so a letter full of GIFs does not keep animating off-screen. The frame is never
 * cropped: the box keeps the GIF's own aspect ratio. Anything that cannot animate (pre-28
 * devices, a file that turns out not to be an animated GIF) falls back to the still
 * [PhotoBlock] first frame.
 */
@Composable
fun GifBlock(
    fileName: String,
    /** null = no delete button here (inside EditableMedia / reader). */
    onDelete: (() -> Unit)?,
    fullScreen: Boolean = false,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(12.dp),
) {
    val context = LocalContext.current
    var drawable by remember(fileName) { mutableStateOf<android.graphics.drawable.AnimatedImageDrawable?>(null) }
    var missing by remember(fileName) { mutableStateOf(false) }
    var tried by remember(fileName) { mutableStateOf(false) }
    LaunchedEffect(fileName) {
        val file = File(context.filesDir, "media/$fileName")
        missing = !file.isFile
        drawable = if (!missing && android.os.Build.VERSION.SDK_INT >= 28) {
            withContext(Dispatchers.IO) { loadGifDrawable(file) }
        } else null
        tried = true
    }
    val anim = drawable
    if (anim == null) {
        // Loading, missing, or cannot animate here: the still first frame stands in.
        PhotoBlock(fileName = fileName, onDelete = onDelete, fullScreen = fullScreen, shape = shape)
        return
    }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(anim, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> anim.stop()
                Lifecycle.Event.ON_RESUME -> anim.start()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        anim.start()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            anim.stop()
        }
    }
    val ratio = if (anim.intrinsicWidth > 0 && anim.intrinsicHeight > 0) {
        anim.intrinsicWidth.toFloat() / anim.intrinsicHeight.toFloat()
    } else 1f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (fullScreen) Modifier.fillMaxSize() else Modifier.aspectRatio(ratio)),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { ctx -> ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER; setImageDrawable(anim) } },
            modifier = if (fullScreen) Modifier.fillMaxSize() else Modifier.fillMaxSize(),
        )
        if (onDelete != null) IconButton(
            onClick = onDelete,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(36.dp)
                .background(CangxiaPaper, CircleShape),
        ) {
            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.m2_media_delete), tint = CangxiaNoteInk)
        }
    }
    @Suppress("UNUSED_EXPRESSION") tried
    @Suppress("UNUSED_EXPRESSION") missing
}

/** Decodes an animated GIF drawable (frames play at the file's own pace). Call off the main thread. */
internal fun loadGifDrawable(file: File): android.graphics.drawable.AnimatedImageDrawable? {
    if (android.os.Build.VERSION.SDK_INT < 28 || !file.isFile) return null
    return try {
        val source = android.graphics.ImageDecoder.createSource(file)
        val decoded = android.graphics.ImageDecoder.decodeDrawable(source)
        (decoded as? android.graphics.drawable.AnimatedImageDrawable)?.apply {
            repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
        }
    } catch (_: Exception) {
        null
    }
}

/** First frame of a video, scaled down; null when it cannot be read. Call off the main thread. */
internal fun loadVideoPoster(file: File): androidx.compose.ui.graphics.ImageBitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(file.absolutePath)
        val frame = if (android.os.Build.VERSION.SDK_INT >= 27) {
            retriever.getScaledFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 960, 960)
        } else {
            retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }
        frame?.asImageBitmap()
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

/**
 * A MediaPlayer bound to a TextureView, letterboxed to the video's aspect ratio.
 * [releaseAsync] hands the player to a background thread, so disposal never blocks the UI.
 */
internal class VideoPlayerHolder {
    private var mediaPlayer: MediaPlayer? = null
    private var surface: Surface? = null
    private var prepared = false
    private var videoWidth = 0
    private var videoHeight = 0
    var playWhenReady = false
    var hasFirstFrame by mutableStateOf(false)
        private set

    fun attach(view: TextureView, path: String, onCompletion: () -> Unit) {
        view.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> fit(v as TextureView) }
        view.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                val s = Surface(texture)
                surface = s
                val mp = MediaPlayer()
                mediaPlayer = mp
                try {
                    mp.setSurface(s)
                    mp.setDataSource(path)
                    mp.setOnVideoSizeChangedListener { _, w, h ->
                        videoWidth = w; videoHeight = h; fit(view)
                    }
                    mp.setOnPreparedListener {
                        prepared = true
                        if (playWhenReady) it.start()
                    }
                    mp.setOnInfoListener { _, what, _ ->
                        if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) hasFirstFrame = true
                        false
                    }
                    mp.setOnCompletionListener { onCompletion() }
                    mp.setOnErrorListener { _, _, _ -> onCompletion(); true }
                    mp.prepareAsync()
                } catch (_: Exception) {
                    onCompletion()
                }
            }

            override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = fit(view)
            override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                releaseAsync()
                onCompletion()
                return true
            }
            override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
        }
    }

    private fun fit(view: TextureView) {
        val w = view.width.toFloat()
        val h = view.height.toFloat()
        if (w <= 0f || h <= 0f || videoWidth <= 0 || videoHeight <= 0) return
        val scale = minOf(w / videoWidth, h / videoHeight)
        val matrix = Matrix()
        matrix.setScale(videoWidth * scale / w, videoHeight * scale / h, w / 2f, h / 2f)
        view.setTransform(matrix)
    }

    fun isPlaying(): Boolean = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)

    fun play() {
        playWhenReady = true
        if (prepared) runCatching { mediaPlayer?.start() }
    }

    fun pause() {
        playWhenReady = false
        if (prepared) runCatching { mediaPlayer?.pause() }
    }

    fun releaseAsync() {
        val mp = mediaPlayer ?: return
        val s = surface
        mediaPlayer = null
        surface = null
        prepared = false
        playWhenReady = false
        Thread {
            runCatching { mp.reset() }
            runCatching { mp.release() }
            runCatching { s?.release() }
        }.apply { name = "cangxia-video-release" }.start()
    }
}

/**
 * Wrapper that makes any block movable: one-finger drag moves it,
 * pinch scales it (0.5x–3x) and two-finger rotate turns it.
 * Every change reports through [onTransformChange] so the caller can
 * persist scale / rotation / offset. A delete button sits at the top end,
 * outside the transformed content so it never rotates away.
 */
@Composable
fun MovableBlock(
    content: @Composable () -> Unit,
    fullScreenContent: (@Composable () -> Unit)? = null,
    /** 2.2.9: the file shown full screen, for 下载 / 分享 there (null = none). */
    fullScreenFile: String? = null,
    onDelete: () -> Unit,
    onTransformChange: (scale: Float, rotation: Float, offsetX: Float, offsetY: Float) -> Unit,
    initialScale: Float = 1f,
    initialRotation: Float = 0f,
    initialOffsetX: Float = 0f,
    initialOffsetY: Float = 0f,
    allowPan: Boolean = true,
    allowRotation: Boolean = true,
    mediaControls: Boolean = false,
    nudgeControls: Boolean = false,
    /** 1.6.6: opens the picture / video layout options (对齐、大小、圆角、相框、说明). */
    onLayoutClick: (() -> Unit)? = null,
) {
    var scale by remember { mutableFloatStateOf(initialScale.coerceIn(0.5f, 3f)) }
    var rotation by remember { mutableFloatStateOf(if (allowRotation) initialRotation else 0f) }
    var offset by remember { mutableStateOf(Offset(
        if (allowPan) initialOffsetX else if (nudgeControls) initialOffsetX.coerceIn(-80f, 80f) else 0f,
        if (allowPan) initialOffsetY else 0f,
    )) }
    var showFullScreen by remember { mutableStateOf(false) }
    fun publish() = onTransformChange(scale, rotation, offset.x, offset.y)
    Box {
        Column {
            Box(
                modifier = Modifier
                    .graphicsLayer(scaleX = scale, scaleY = scale, rotationZ = rotation,
                        translationX = if (allowPan || nudgeControls) offset.x else 0f,
                        translationY = if (allowPan) offset.y else 0f)
                    .pointerInput(allowPan, allowRotation) {
                        detectTransformGestures { _, pan, zoom, rotate ->
                            scale = (scale * zoom).coerceIn(0.5f, 3f)
                            if (allowRotation) rotation += rotate
                            if (allowPan) offset += pan
                            publish()
                        }
                    },
            ) { content() }
            if (mediaControls || nudgeControls) {
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (mediaControls) {
                        androidx.compose.material3.TextButton(onClick = { scale = 1f; rotation = 0f; offset = Offset.Zero; publish() }) { ThemeText(tr(R.string.fit), backgroundForOutline = CangxiaPaper) }
                        androidx.compose.material3.TextButton(onClick = { scale = (scale * 1.2f).coerceAtMost(3f); publish() }) { ThemeText(tr(R.string.zoom_in), backgroundForOutline = CangxiaPaper) }
                        androidx.compose.material3.TextButton(onClick = { scale = (scale / 1.2f).coerceAtLeast(0.5f); publish() }) { ThemeText(tr(R.string.zoom_out), backgroundForOutline = CangxiaPaper) }
                        androidx.compose.material3.TextButton(onClick = { showFullScreen = true }) { ThemeText(tr(R.string.fullscreen), backgroundForOutline = CangxiaPaper) }
                        if (onLayoutClick != null) androidx.compose.material3.TextButton(onClick = onLayoutClick) { ThemeText(tr(R.string.media_layout_button), backgroundForOutline = CangxiaPaper) }
                    }
                    if (nudgeControls) {
                        androidx.compose.material3.TextButton(onClick = { offset = Offset((offset.x - 20f).coerceAtLeast(-80f), 0f); publish() }) { ThemeText(tr(R.string.move_left), backgroundForOutline = CangxiaPaper) }
                        androidx.compose.material3.TextButton(onClick = { offset = Offset((offset.x + 20f).coerceAtMost(80f), 0f); publish() }) { ThemeText(tr(R.string.move_right), backgroundForOutline = CangxiaPaper) }
                    }
                }
            }
        }
        IconButton(onClick = onDelete, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(32.dp).background(CangxiaPaper, CircleShape)) {
            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.m2_media_delete), tint = CangxiaNoteInk, modifier = Modifier.size(18.dp))
        }
    }
    if (showFullScreen) {
        Dialog(onDismissRequest = { showFullScreen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black), contentAlignment = Alignment.Center) {
                (fullScreenContent ?: content).invoke()
                fullScreenFile?.let { MediaSaveShareBar(it, Modifier.align(Alignment.BottomCenter)) }
                IconButton(onClick = { showFullScreen = false }, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).background(CangxiaPaper, CircleShape)) {
                    Icon(Icons.Default.Close, contentDescription = tr(R.string.close_fullscreen), tint = CangxiaNoteInk)
                }
            }
        }
    }
}
