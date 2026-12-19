package com.zilo1002.cangxia.ui.splash

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.editor.features.CustomFontColor
import com.zilo1002.cangxia.ui.editor.features.FontColors
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * 2.2.9 开屏动画 (off by default): a picture or a video (≤ [MAX_VIDEO_BYTES], with or without sound) shown when the
 * app starts, for [durationSec] seconds, with optional text under it that appears character by character. A tap
 * skips it. Kept on this device (preferences "splash_config" + files/splash/).
 */
data class SplashConfig(
    val enabled: Boolean = false,
    /** "image" or "video". */
    val type: String = "image",
    /** File name in files/splash ("" = none). */
    val file: String = "",
    val sound: Boolean = false,
    val durationSec: Int = 3,
    val text: String = "",
    /** 2.4.5: user-chosen size over the adaptive fit size (1 = whole picture fits; >1 enlarges and crops). */
    val scale: Float = 1f,
    /** 2.4.5: canvas colour shown around the picture when it is shrunk below the fit size (#RRGGBB). */
    val bgColor: String = "#000000",
) {
    fun encode(): String = JSONObject().put("enabled", enabled).put("type", type).put("file", file).put("sound", sound)
        .put("duration", durationSec).put("text", text).put("scale", scale).put("bgColor", bgColor).toString()

    companion object {
        const val MIN_SEC = 1
        const val MAX_SEC = 10
        const val MAX_TEXT = 40
        const val SCALE_MIN = 0.5f
        const val SCALE_MAX = 3f
        const val DEFAULT_BG = "#000000"

        fun parse(raw: String?): SplashConfig = runCatching {
            if (raw.isNullOrBlank()) return SplashConfig()
            val o = JSONObject(raw)
            SplashConfig(
                enabled = o.optBoolean("enabled", false),
                type = if (o.optString("type") == "video") "video" else "image",
                file = o.optString("file", ""),
                sound = o.optBoolean("sound", false),
                durationSec = o.optInt("duration", 3).coerceIn(MIN_SEC, MAX_SEC),
                text = o.optString("text", "").take(MAX_TEXT),
                scale = o.optDouble("scale", 1.0).toFloat().coerceIn(SCALE_MIN, SCALE_MAX),
                bgColor = splashNormalizeBgColor(o.optString("bgColor", DEFAULT_BG)),
            )
        }.getOrDefault(SplashConfig())
    }
}

object SplashStore {
    /** Videos larger than this (80 MB) are refused. */
    const val MAX_VIDEO_BYTES = 80L * 1024 * 1024
    private const val PREF = "splash_config"
    private const val DIR = "splash"

    fun load(context: Context): SplashConfig =
        SplashConfig.parse(context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE).getString(PREF, null))

    fun save(context: Context, cfg: SplashConfig) {
        context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE).edit().putString(PREF, cfg.encode()).apply()
        dir(context).listFiles().orEmpty().filter { it.name != cfg.file }.forEach { it.delete() }
    }

    fun dir(context: Context): File = File(context.filesDir, DIR).apply { mkdirs() }

    /** Whether the opening animation shows at this start: on, and its picture / video is there. */
    fun shouldShow(context: Context): Boolean {
        val cfg = load(context)
        return cfg.enabled && cfg.file.isNotEmpty() && File(dir(context), cfg.file).isFile
    }

    /** Whether a file of [bytes] (null = unknown) may be used as a [video]. */
    fun accepts(bytes: Long?, video: Boolean): Boolean = !video || (bytes != null && bytes <= MAX_VIDEO_BYTES)

    fun sizeOf(context: Context, uri: Uri): Long? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
        }
    }.getOrNull()

    /** Copies the picked file in; null when it could not be read (or a video turned out larger than allowed). */
    fun import(context: Context, uri: Uri, video: Boolean): String? = runCatching {
        val name = (if (video) "splash_" else "splash_img_") + System.currentTimeMillis() + if (video) ".mp4" else ".img"
        val target = File(dir(context), name)
        context.contentResolver.openInputStream(uri)?.use { input -> target.outputStream().use { input.copyTo(it) } } ?: return null
        if (video && target.length() > MAX_VIDEO_BYTES) { target.delete(); return null }
        name
    }.getOrNull()
}

/** The text in the strip under the picture, revealed character by character ([progress] 0..1), each one fading and rising in. 2.4.3: wraps and centres in that strip instead of one row that could run off the screen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RevealText(text: String, progress: Float, color: Color) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.Center,
        maxItemsInEachRow = Int.MAX_VALUE,
    ) {
        val n = text.length.coerceAtLeast(1)
        text.forEachIndexed { i, ch ->
            val t = (progress * (n + 2) - i).coerceIn(0f, 1f)
            Text(
                ch.toString(), color = color, fontSize = 20.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.alpha(t).graphicsLayer { translationY = (1f - t) * 18f },
            )
        }
    }
}

/** 2.4.5: a stored canvas colour as "#RRGGBB"; anything unusable falls back to black (the old letterbox). */
fun splashNormalizeBgColor(raw: String?): String {
    val six = raw?.trim()?.removePrefix("#").orEmpty()
    return if (six.length == 6 && six.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) "#" + six.uppercase()
    else SplashConfig.DEFAULT_BG
}

/** 2.4.5: the canvas colour a splash config paints around a shrunk picture. */
fun splashCanvasColor(hex: String): Color =
    Color(0xFF000000L or splashNormalizeBgColor(hex).removePrefix("#").toLong(16))

/** 2.4.5: preset canvas colours offered in the splash settings (pure black first, then the font colours). */
val SplashBgSwatches: List<Pair<String, Color>> = listOf("#000000" to Color.Black) + FontColors

/** 2.4.5: the size a splash picture takes inside a box of [maxW] x [maxH] - scaled to fit while keeping the
 *  picture's own aspect ratio, so the whole picture shows (a wide picture fills the width, a tall one fills
 *  the height, the rest letterboxes on the black background) instead of [ContentScale.Crop] cutting its edges
 *  off. Degenerate sizes fall back to the full box. */
fun splashFitSize(maxW: Dp, maxH: Dp, imageW: Int, imageH: Int): Pair<Dp, Dp> {
    if (imageW <= 0 || imageH <= 0 || maxW <= 0.dp || maxH <= 0.dp) return maxW to maxH
    val imageAspect = imageW.toFloat() / imageH.toFloat()
    val boxAspect = maxW.value / maxH.value
    return if (imageAspect >= boxAspect) maxW to (maxW / imageAspect) else (maxH * imageAspect) to maxH
}

/** 2.4.5: the actual size a splash picture is drawn at - its adaptive fit size ([splashFitSize]) times the
 *  user's own [scale] from the settings slider. Enlarging past the box crops the overflow at the media area's
 *  edges (like a screenshot); shrinking letterboxes it. The aspect ratio is never distorted. */
fun splashDisplaySize(maxW: Dp, maxH: Dp, imageW: Int, imageH: Int, scale: Float): Pair<Dp, Dp> {
    val (w, h) = splashFitSize(maxW, maxH, imageW, imageH)
    val s = if (scale.isFinite()) scale.coerceIn(SplashConfig.SCALE_MIN, SplashConfig.SCALE_MAX) else 1f
    return (w * s) to (h * s)
}

/** 2.4.5: a splash picture at its adaptive, user-scaled size ([splashDisplaySize]), centred; this area clips
 *  anything the enlargement pushes past its edges. */
@Composable
private fun SplashAdaptiveImage(bitmap: ImageBitmap, scale: Float = 1f, bgColor: String = SplashConfig.DEFAULT_BG, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.clip(RectangleShape).background(splashCanvasColor(bgColor)), contentAlignment = Alignment.Center) {
        val (w, h) = splashDisplaySize(maxWidth, maxHeight, bitmap.width, bitmap.height, scale)
        Box(Modifier.fillMaxSize().wrapContentSize(Alignment.Center, unbounded = true), contentAlignment = Alignment.Center) {
            Image(bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(w, h))
        }
    }
}

/** The opening animation over everything; [onFinish] when its time is up or on a tap. 2.4.3: the picture/video area and the text strip below it are separate regions - the text no longer floats over (and hides part of) the picture; with no text there is no strip and the picture fills the screen as before. */
@Composable
fun SplashOverlay(cfg: SplashConfig, onFinish: () -> Unit) {
    val context = LocalContext.current
    val file = remember(cfg.file) { File(SplashStore.dir(context), cfg.file) }
    val reveal = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    var done by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun finish() {
        if (done) return
        done = true
        scope.launch { fade.animateTo(0f, tween(260)); onFinish() }
    }
    LaunchedEffect(Unit) {
        if (cfg.text.isNotBlank()) launch { delay(300); reveal.animateTo(1f, tween(durationMillis = (cfg.text.length * 90).coerceIn(600, 2400), easing = LinearEasing)) }
        delay(cfg.durationSec * 1000L)
        finish()
    }
    val picture by produceState<ImageBitmap?>(null, file, cfg.type) {
        value = if (cfg.type == "image") withContext(Dispatchers.IO) { com.zilo1002.cangxia.ui.theme.UserTheme.decode(file) } else null
    }
    Column(
        Modifier.fillMaxSize().alpha(fade.value).background(splashCanvasColor(cfg.bgColor))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
    ) {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            if (cfg.type == "video") {
                AndroidView(
                    factory = { ctx ->
                        android.widget.VideoView(ctx).apply {
                            setVideoPath(file.absolutePath)
                            setOnPreparedListener { mp -> mp.isLooping = true; if (!cfg.sound) mp.setVolume(0f, 0f); start() }
                            setOnErrorListener { _, _, _ -> true }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    onRelease = { it.stopPlayback() },
                )
            } else picture?.let { SplashAdaptiveImage(it, cfg.scale, cfg.bgColor, Modifier.fillMaxSize()) }
            Text(
                tr(R.string.splash_skip), color = Color.White, fontSize = 13.sp,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp)
                    .background(Color(0x66000000), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        if (cfg.text.isNotBlank()) Box(
            Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 20.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center,
        ) { RevealText(cfg.text, reveal.value, Color(0xFF334155)) }
    }
}

/** One of the small floating buttons on the right of the preview (2.4.3): duration, pick a picture, pick a video. */
@Composable
private fun SplashFloatButton(enabled: Boolean = true, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(48.dp).background(Color(0xE6FFFFFF), RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/**
 * Settings for the opening animation (drawer → 开屏动画), on its own full-screen page (2.4.3, replacing the
 * 2.2.9 dialog): back at the top left, save (✓) at the top right, a large preview with floating buttons for
 * duration / picture / video on its right, and under the preview a separate strip showing the text exactly as
 * playback shows it. The controls themselves stay below. Back discards, ✓ saves - same contract as the dialog.
 */
@Composable
fun SplashSettingsScreen(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cfg by remember { mutableStateOf(SplashStore.load(context)) }
    var previewing by remember { mutableStateOf(false) }
    var durationOpen by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val video = context.contentResolver.getType(uri).orEmpty().startsWith("video")
        val size = SplashStore.sizeOf(context, uri)
        if (!SplashStore.accepts(size, video) && size != null) {
            Toast.makeText(context, tr(R.string.splash_video_too_large), Toast.LENGTH_LONG).show()
            return@rememberLauncherForActivityResult
        }
        busy = true
        scope.launch {
            val name = withContext(Dispatchers.IO) { SplashStore.import(context, uri, video) }
            busy = false
            if (name == null) Toast.makeText(context, tr(if (video) R.string.splash_video_too_large else R.string.splash_pick_failed), Toast.LENGTH_LONG).show()
            else cfg = cfg.copy(file = name, type = if (video) "video" else "image", enabled = true)
        }
    }
    val previewFile = remember(cfg.file) { if (cfg.file.isEmpty()) null else File(SplashStore.dir(context), cfg.file) }
    val previewPicture by produceState<ImageBitmap?>(null, cfg.file, cfg.type) {
        val f = previewFile
        value = if (cfg.type == "image" && f != null) withContext(Dispatchers.IO) { com.zilo1002.cangxia.ui.theme.UserTheme.decode(f) } else null
    }
    if (previewing && cfg.file.isNotEmpty()) {
        Dialog(onDismissRequest = { previewing = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            SplashOverlay(cfg) { previewing = false }
        }
    }
    if (durationOpen) {
        AlertDialog(
            onDismissRequest = { durationOpen = false },
            title = { Text(tr(R.string.splash_duration, cfg.durationSec)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    for (sec in SplashConfig.MIN_SEC..SplashConfig.MAX_SEC) {
                        TextButton(
                            onClick = { cfg = cfg.copy(durationSec = sec); durationOpen = false },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                tr(R.string.splash_duration, sec),
                                color = if (sec == cfg.durationSec) MaterialTheme.colorScheme.primary else Color.Unspecified,
                                fontWeight = if (sec == cfg.durationSec) FontWeight.Bold else FontWeight.Normal,
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { durationOpen = false }) { Text(tr(R.string.cancel)) } },
        )
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(CangxiaBackground)) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk)
                }
                Text(tr(R.string.splash_title), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.weight(1f))
                IconButton(onClick = { SplashStore.save(context, cfg); onDismiss() }) {
                    Icon(Icons.Default.Check, contentDescription = tr(R.string.save), tint = CangxiaInk)
                }
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            ) {
                Box(
                    Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(18.dp)).background(splashCanvasColor(cfg.bgColor), RoundedCornerShape(18.dp))
                        .clickable(enabled = cfg.file.isNotEmpty()) { previewing = true },
                    contentAlignment = Alignment.Center,
                ) {
                    if (cfg.file.isEmpty()) {
                        Text(
                            tr(R.string.splash_hint), color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                    } else if (cfg.type == "video") {
                        key(cfg.file) {
                            AndroidView(
                                factory = { ctx ->
                                    android.widget.VideoView(ctx).apply {
                                        setVideoPath(previewFile?.absolutePath.orEmpty())
                                        setOnPreparedListener { mp -> mp.isLooping = true; mp.setVolume(0f, 0f); start() }
                                        setOnErrorListener { _, _, _ -> true }
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                                onRelease = { it.stopPlayback() },
                            )
                        }
                    } else previewPicture?.let { SplashAdaptiveImage(it, cfg.scale, cfg.bgColor, Modifier.fillMaxSize()) }
                    Column(
                        Modifier.align(Alignment.CenterEnd).padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SplashFloatButton(onClick = { durationOpen = true }) {
                            Text("${cfg.durationSec}s", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                        SplashFloatButton(enabled = !busy, onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = tr(R.string.splash_pick), tint = Color.Black)
                        }
                        SplashFloatButton(enabled = !busy, onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }) {
                            Icon(Icons.Default.PlayArrow, contentDescription = tr(R.string.splash_pick), tint = Color.Black)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                // The text's own strip, exactly as playback shows it under the picture (2.4.3).
                Box(
                    Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(14.dp)).padding(horizontal = 20.dp, vertical = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (cfg.text.isBlank()) {
                        Text(tr(R.string.splash_text), color = Color.Gray, fontSize = 15.sp, textAlign = TextAlign.Center)
                    } else {
                        Text(cfg.text, color = Color(0xFF334155), fontSize = 20.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(R.string.splash_enable), modifier = Modifier.weight(1f))
                    Switch(checked = cfg.enabled, onCheckedChange = { cfg = cfg.copy(enabled = it) }, enabled = cfg.file.isNotEmpty())
                }
                Text(tr(R.string.splash_hint), fontSize = 12.sp, color = Color.Gray)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }, enabled = !busy) {
                    Text(tr(if (busy) R.string.loading else if (cfg.file.isEmpty()) R.string.splash_pick else R.string.splash_replace))
                }
                if (cfg.file.isNotEmpty()) Text(tr(if (cfg.type == "video") R.string.splash_is_video else R.string.splash_is_image), fontSize = 12.sp)
                if (cfg.type == "video" && cfg.file.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr(R.string.splash_sound), modifier = Modifier.weight(1f))
                    Switch(checked = cfg.sound, onCheckedChange = { cfg = cfg.copy(sound = it) })
                }
                Spacer(Modifier.height(8.dp))
                Text(tr(R.string.splash_duration, cfg.durationSec))
                Slider(
                    value = cfg.durationSec.toFloat(), valueRange = SplashConfig.MIN_SEC.toFloat()..SplashConfig.MAX_SEC.toFloat(),
                    steps = SplashConfig.MAX_SEC - SplashConfig.MIN_SEC - 1,
                    onValueChange = { cfg = cfg.copy(durationSec = it.toInt().coerceIn(SplashConfig.MIN_SEC, SplashConfig.MAX_SEC)) },
                )
                if (cfg.type == "image") {
                    Text(tr(R.string.splash_scale, (cfg.scale * 100).toInt()))
                    Slider(
                        value = cfg.scale,
                        valueRange = SplashConfig.SCALE_MIN..SplashConfig.SCALE_MAX,
                        onValueChange = { cfg = cfg.copy(scale = it.coerceIn(SplashConfig.SCALE_MIN, SplashConfig.SCALE_MAX)) },
                    )
                    Text(tr(R.string.splash_scale_hint), fontSize = 12.sp, color = Color.Gray)
                    Spacer(Modifier.height(12.dp))
                    Text(tr(R.string.splash_bg))
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for ((hex, color) in SplashBgSwatches) {
                            val selected = cfg.bgColor.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(color)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color(0xFFCCCCCC),
                                        shape = CircleShape,
                                    )
                                    .clickable { cfg = cfg.copy(bgColor = hex) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) Icon(
                                    Icons.Default.Check, contentDescription = hex,
                                    tint = if (color.luminance() > 0.5f) Color.Black else Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    CustomFontColor(currentColorHex = cfg.bgColor, onColor = { cfg = cfg.copy(bgColor = it) })
                    Text(tr(R.string.splash_bg_hint), fontSize = 12.sp, color = Color.Gray)
                }
                OutlinedTextField(
                    value = cfg.text, onValueChange = { cfg = cfg.copy(text = it.replace('\n', ' ').take(SplashConfig.MAX_TEXT)) },
                    label = { Text(tr(R.string.splash_text)) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    trailingIcon = { if (cfg.text.isNotEmpty()) TextButton(onClick = { cfg = cfg.copy(text = "") }) { Text(tr(R.string.splash_text_clear)) } },
                )
                if (cfg.file.isNotEmpty()) TextButton(onClick = { previewing = true }) { Text(tr(R.string.splash_preview)) }
            }
        }
    }
}
