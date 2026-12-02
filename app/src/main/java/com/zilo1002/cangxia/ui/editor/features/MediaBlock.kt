package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.foundation.gestures.detectTapGestures
import com.zilo1002.cangxia.util.tr

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.VideoView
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
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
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
    labelColor: androidx.compose.ui.graphics.Color = CangxiaMuted,
) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5),
    ) { uris -> if (uris.isNotEmpty()) onPicked(uris) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = { launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
            modifier = Modifier.size(48.dp).semantics { contentDescription = tr(R.string.media_library) },
        ) {
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Collections, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
                Icon(Icons.Default.Videocam, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
            }
        }
        Text(tr(R.string.media_library), style = MaterialTheme.typography.labelSmall, color = labelColor)
    }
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
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var missing by remember { mutableStateOf(false) }

    LaunchedEffect(fileName) {
        bitmap = withContext(Dispatchers.IO) {
            val file = File(context.filesDir, "media/$fileName")
            if (!file.exists()) {
                missing = true
                return@withContext null
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) {
                sample *= 2
            }
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample },
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = fileName,
                contentScale = if (fullScreen) ContentScale.Fit else ContentScale.FillWidth,
                modifier = if (fullScreen) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
            )
        } else {
            Box(
                modifier = if (fullScreen) Modifier.fillMaxSize().background(CangxiaPaper) else Modifier.fillMaxWidth().height(180.dp).background(CangxiaPaper),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (missing) tr(R.string.image_missing) else tr(R.string.loading),
                    fontSize = 14.sp,
                    color = CangxiaMuted,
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
                tint = CangxiaInk,
            )
        }
    }
}

/**
 * Plays a video file from filesDir/media inline with a [VideoView].
 * Tapping the overlay button toggles play / pause.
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
    var videoView by remember { mutableStateOf<VideoView?>(null) }
    var isPlaying by remember { mutableStateOf(false) }

    val currentVideoView by rememberUpdatedState(videoView)
    DisposableEffect(Unit) {
        onDispose {
            try {
                currentVideoView?.stopPlayback()
            } catch (ignored: Exception) {
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape),
    ) {
        if (!file.exists()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(CangxiaPaper),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = tr(R.string.video_missing), fontSize = 14.sp, color = CangxiaMuted)
            }
        } else {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoPath(file.absolutePath)
                        setOnPreparedListener { it.isLooping = false }
                        setOnCompletionListener { isPlaying = false }
                        setOnErrorListener { _, _, _ -> true }
                        videoView = this
                    }
                },
                modifier = (if (fullScreen) Modifier.fillMaxSize() else if (fixedHeight) Modifier.fillMaxWidth().height(240.dp) else Modifier.fillMaxWidth().aspectRatio(16f / 9f)).background(CangxiaBorder),
            )
            if (onSurfaceTap != null) {
                // Sits between the VideoView and the play button, so the platform view never swallows the tap.
                Box(Modifier.matchParentSize().pointerInput(onSurfaceTap) {
                    detectTapGestures(onTap = { onSurfaceTap() })
                })
            }
            IconButton(
                onClick = {
                    val view = videoView ?: return@IconButton
                    if (view.isPlaying) {
                        view.pause()
                        isPlaying = false
                    } else {
                        view.start()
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
                    tint = CangxiaInk,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        if (onDelete != null) IconButton(
            onClick = {
                try {
                    videoView?.stopPlayback()
                } catch (ignored: Exception) {
                }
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
                tint = CangxiaInk,
            )
        }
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
                        androidx.compose.material3.TextButton(onClick = { scale = 1f; rotation = 0f; offset = Offset.Zero; publish() }) { Text(tr(R.string.fit)) }
                        androidx.compose.material3.TextButton(onClick = { scale = (scale * 1.2f).coerceAtMost(3f); publish() }) { Text(tr(R.string.zoom_in)) }
                        androidx.compose.material3.TextButton(onClick = { scale = (scale / 1.2f).coerceAtLeast(0.5f); publish() }) { Text(tr(R.string.zoom_out)) }
                        androidx.compose.material3.TextButton(onClick = { showFullScreen = true }) { Text(tr(R.string.fullscreen)) }
                        if (onLayoutClick != null) androidx.compose.material3.TextButton(onClick = onLayoutClick) { Text(tr(R.string.media_layout_button)) }
                    }
                    if (nudgeControls) {
                        androidx.compose.material3.TextButton(onClick = { offset = Offset((offset.x - 20f).coerceAtLeast(-80f), 0f); publish() }) { Text(tr(R.string.move_left)) }
                        androidx.compose.material3.TextButton(onClick = { offset = Offset((offset.x + 20f).coerceAtMost(80f), 0f); publish() }) { Text(tr(R.string.move_right)) }
                    }
                }
            }
        }
        IconButton(onClick = onDelete, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(32.dp).background(CangxiaPaper, CircleShape)) {
            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.m2_media_delete), tint = CangxiaInk, modifier = Modifier.size(18.dp))
        }
    }
    if (showFullScreen) {
        Dialog(onDismissRequest = { showFullScreen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black), contentAlignment = Alignment.Center) {
                (fullScreenContent ?: content).invoke()
                IconButton(onClick = { showFullScreen = false }, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).background(CangxiaPaper, CircleShape)) {
                    Icon(Icons.Default.Close, contentDescription = tr(R.string.close_fullscreen), tint = CangxiaInk)
                }
            }
        }
    }
}
