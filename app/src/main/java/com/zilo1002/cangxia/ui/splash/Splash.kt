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
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material3.Button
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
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
    /** 2.4.6: crop frame ratio from the crop page ("original", "3:2", "9:16", ...; see [SplashCropRatios]). */
    val ratio: String = "original",
    /** 2.4.6: where the picture sits inside the crop frame, as a fraction of the overflow (-1..1; 0 = centred). */
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    /** 2.4.6: height of the white text strip under the picture in dp; 0 = auto (wrap the text). */
    val textStripDp: Int = 0,
) {
    fun encode(): String = JSONObject().put("enabled", enabled).put("type", type).put("file", file).put("sound", sound)
        .put("duration", durationSec).put("text", text).put("scale", scale).put("bgColor", bgColor).put("ratio", splashNormalizeRatio(ratio)).put("offsetX", splashClampOffset(offsetX)).put("offsetY", splashClampOffset(offsetY)).put("textStripDp", splashNormalizeTextStrip(textStripDp)).toString()

    companion object {
        const val MIN_SEC = 1
        const val MAX_SEC = 10
        const val MAX_TEXT = 40
        const val SCALE_MIN = 0.5f
        const val SCALE_MAX = 3f
        const val DEFAULT_BG = "#000000"
        const val RATIO_ORIGINAL = "original"
        const val TEXT_STRIP_MIN = 56
        const val TEXT_STRIP_MAX = 260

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
                ratio = splashNormalizeRatio(o.optString("ratio", RATIO_ORIGINAL)),
                offsetX = splashClampOffset(o.optDouble("offsetX", 0.0).toFloat()),
                offsetY = splashClampOffset(o.optDouble("offsetY", 0.0).toFloat()),
                textStripDp = splashNormalizeTextStrip(o.optInt("textStripDp", 0)),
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

/** 2.4.6: crop frame ratios offered on the crop page, in display order ("original" = the picture's own ratio). */
val SplashCropRatios = listOf("original", "3:2", "2:3", "9:16", "16:9", "1:1", "4:3", "3:4")

/** 2.4.6: a stored crop ratio; anything unknown falls back to the picture's own ratio. */
fun splashNormalizeRatio(raw: String?): String =
    raw?.trim()?.takeIf { it in SplashCropRatios } ?: SplashConfig.RATIO_ORIGINAL

/** 2.4.6: a picture offset inside its crop frame, kept within the overflow either way (-1..1). */
fun splashClampOffset(v: Float): Float = if (v.isFinite()) v.coerceIn(-1f, 1f) else 0f

/** 2.4.6: the text strip height; 0 stays auto, anything else is kept inside the offered range. */
fun splashNormalizeTextStrip(dp: Int): Int =
    if (dp <= 0) 0 else dp.coerceIn(SplashConfig.TEXT_STRIP_MIN, SplashConfig.TEXT_STRIP_MAX)

/** 2.4.6: width/height aspect of a crop ratio frame; "original" uses the picture's own aspect (1:1 if unknown). */
fun splashRatioAspect(ratio: String, imageW: Int, imageH: Int): Float = when (splashNormalizeRatio(ratio)) {
    "3:2" -> 3f / 2f
    "2:3" -> 2f / 3f
    "16:9" -> 16f / 9f
    "9:16" -> 9f / 16f
    "4:3" -> 4f / 3f
    "3:4" -> 3f / 4f
    "1:1" -> 1f
    else -> if (imageW > 0 && imageH > 0) imageW.toFloat() / imageH.toFloat() else 1f
}

/** 2.4.6: the largest box of [aspect] that fits inside [maxW] x [maxH] (the crop frame on screen). */
fun splashCropBoxSize(maxW: Dp, maxH: Dp, aspect: Float): Pair<Dp, Dp> {
    if (maxW <= 0.dp || maxH <= 0.dp || !aspect.isFinite() || aspect <= 0f) return maxW to maxH
    val boxAspect = maxW.value / maxH.value
    return if (aspect >= boxAspect) maxW to (maxW / aspect) else (maxH * aspect) to maxH
}

/** 2.4.6: how far a picture drawn at [display] sits from the centre of a [box] of size [box] - fraction
 *  [frac] of the half-overflow the enlargement creates, so the picture never pans past its own edges. */
fun splashImageOffset(display: Dp, box: Dp, frac: Float): Dp {
    val overflow = if (display > box) display - box else 0.dp
    return (overflow / 2f) * splashClampOffset(frac)
}

/** 2.4.8: new pan offsets after one pinch event, anchored at the fingers' centroid so the picture
 *  grows around the fingers instead of drifting with the pan. [centroidRel] is the gesture centroid
 *  relative to the frame centre (dp), [pan] how far it moved since the last event (dp); the point of
 *  the picture under the centroid before the event stays under the centroid after it. The result is
 *  a fraction of the new half-overflow per axis, clamped to -1..1 (0 when the picture fits the
 *  frame on that axis and there is nowhere to pan). */
fun splashZoomOffsets(
    oldFracX: Float, oldFracY: Float,
    oldDispW: Dp, oldDispH: Dp, newDispW: Dp, newDispH: Dp,
    boxW: Dp, boxH: Dp,
    centroidRelX: Dp, centroidRelY: Dp, panX: Dp, panY: Dp,
): Pair<Float, Float> {
    fun axis(oldFrac: Float, oldDisp: Dp, newDisp: Dp, box: Dp, centroidRel: Dp, pan: Dp): Float {
        val newOverflow = if (newDisp > box) newDisp - box else 0.dp
        if (newOverflow <= 0.dp) return 0f
        val oldOff = splashImageOffset(oldDisp, box, oldFrac)
        val r = if (oldDisp > 0.dp) newDisp.value / oldDisp.value else 1f
        val newOff = centroidRel - ((centroidRel - pan) - oldOff) * r
        return splashClampOffset((newOff / (newOverflow / 2f)))
    }
    return axis(oldFracX, oldDispW, newDispW, boxW, centroidRelX, panX) to
        axis(oldFracY, oldDispH, newDispH, boxH, centroidRelY, panY)
}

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

/** 2.4.7: cover size inside a box - the picture fills the whole box (overflow cropped) instead of
 *  [splashFitSize] letterboxing it. This is the gallery-editor behaviour the crop page now follows:
 *  the frame has the picture's (or the chosen ratio's) aspect first, the picture fills it, and only
 *  then does pinch/drag move the picture inside the fixed frame. Degenerate sizes fall back to the box. */
fun splashCoverSize(maxW: Dp, maxH: Dp, imageW: Int, imageH: Int): Pair<Dp, Dp> {
    if (imageW <= 0 || imageH <= 0 || maxW <= 0.dp || maxH <= 0.dp) return maxW to maxH
    val imageAspect = imageW.toFloat() / imageH.toFloat()
    val boxAspect = maxW.value / maxH.value
    return if (imageAspect >= boxAspect) (maxH * imageAspect) to maxH else maxW to (maxW / imageAspect)
}

/** 2.4.7: the size a picture is drawn at inside a preset-ratio crop box - its cover size
 *  ([splashCoverSize]) times the user's [scale]. At scale 1 the picture fills the frame exactly
 *  (re-entering the crop page shows the saved framing, not a letterboxed thumbnail); pinching out
 *  past 1 crops inside the frame like a gallery editor, pinching below 1 shows the whole picture
 *  inside the frame on the canvas colour. For "original" the box already has the picture's aspect,
 *  so cover and fit coincide and [splashDisplaySize] is used instead. */
fun splashCropDisplaySize(maxW: Dp, maxH: Dp, imageW: Int, imageH: Int, scale: Float): Pair<Dp, Dp> {
    val (w, h) = splashCoverSize(maxW, maxH, imageW, imageH)
    val s = if (scale.isFinite()) scale.coerceIn(SplashConfig.SCALE_MIN, SplashConfig.SCALE_MAX) else 1f
    return (w * s) to (h * s)
}

/** 2.4.5: a splash picture at its adaptive, user-scaled size ([splashDisplaySize]), centred; this area clips
 *  anything the enlargement pushes past its edges. 2.4.6: a preset [ratio] frames the picture in a crop box of
 *  that aspect (the canvas colour shows around the box) and [offsetX]/[offsetY] pan the picture inside it -
 *  exactly what the crop page below adjusts; "original" frames the picture in its own-aspect box. */
@Composable
private fun SplashAdaptiveImage(
    bitmap: ImageBitmap,
    scale: Float = 1f,
    bgColor: String = SplashConfig.DEFAULT_BG,
    modifier: Modifier = Modifier,
    ratio: String = SplashConfig.RATIO_ORIGINAL,
    offsetX: Float = 0f,
    offsetY: Float = 0f,
) {
    BoxWithConstraints(modifier.clip(RectangleShape).background(splashCanvasColor(bgColor)), contentAlignment = Alignment.Center) {
        val preset = splashNormalizeRatio(ratio) != SplashConfig.RATIO_ORIGINAL
        // 2.4.7: original also gets its own-aspect box (the picture fills it exactly at scale 1);
        // presets fill their box by cover. See splashCropDisplaySize.
        val (boxW, boxH) = splashCropBoxSize(maxWidth, maxHeight, splashRatioAspect(ratio, bitmap.width, bitmap.height))
        val (w, h) = if (preset) splashCropDisplaySize(boxW, boxH, bitmap.width, bitmap.height, scale)
            else splashDisplaySize(boxW, boxH, bitmap.width, bitmap.height, scale)
        val ox = splashImageOffset(w, boxW, offsetX)
        val oy = splashImageOffset(h, boxH, offsetY)
        val density = LocalDensity.current
        Box(Modifier.size(boxW, boxH).clip(RectangleShape), contentAlignment = Alignment.Center) {
            Image(
                bitmap, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(w, h).graphicsLayer {
                    translationX = with(density) { ox.toPx() }
                    translationY = with(density) { oy.toPx() }
                },
            )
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
            } else picture?.let { SplashAdaptiveImage(it, cfg.scale, cfg.bgColor, Modifier.fillMaxSize(), ratio = cfg.ratio, offsetX = cfg.offsetX, offsetY = cfg.offsetY) }
            Text(
                tr(R.string.splash_skip), color = Color.White, fontSize = 13.sp,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp)
                    .background(Color(0x66000000), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        if (cfg.text.isNotBlank()) Box(
            Modifier.fillMaxWidth().let { if (cfg.textStripDp > 0) it.height(cfg.textStripDp.dp) else it }
                .background(Color.White).padding(horizontal = 20.dp, vertical = if (cfg.textStripDp > 0) 0.dp else 20.dp),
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
 * 2.4.6: the crop page (点「裁剪调整」进来) - one screen, no scrolling: pinch to zoom and drag to pan the
 *  picture inside its frame, pick a ratio underneath (原图 / 3:2 / 9:16 / ...), then 保存 applies the frame
 *  back to the settings draft (the settings page's own ✓ still persists everything). Back discards here.
 *  What is framed here is exactly what playback shows ([SplashAdaptiveImage] with the same values).
 */
@Composable
private fun SplashCropScreen(bitmap: ImageBitmap, initial: SplashConfig, onCancel: () -> Unit, onSave: (SplashConfig) -> Unit) {
    var scale by remember { mutableStateOf(initial.scale) }
    var ratio by remember { mutableStateOf(splashNormalizeRatio(initial.ratio)) }
    var offsetX by remember { mutableStateOf(splashClampOffset(initial.offsetX)) }
    var offsetY by remember { mutableStateOf(splashClampOffset(initial.offsetY)) }
    val density = LocalDensity.current
    fun save() = onSave(initial.copy(scale = scale, ratio = ratio, offsetX = offsetX, offsetY = offsetY))
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(CangxiaBackground)) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk)
                }
                Text(tr(R.string.splash_crop), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.weight(1f))
                IconButton(onClick = { save() }) {
                    Icon(Icons.Default.Check, contentDescription = tr(R.string.save), tint = CangxiaInk)
                }
            }
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp)).background(splashCanvasColor(initial.bgColor), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val preset = ratio != SplashConfig.RATIO_ORIGINAL
                val (boxW, boxH) = splashCropBoxSize(maxWidth, maxHeight, splashRatioAspect(ratio, bitmap.width, bitmap.height))
                val (w, h) = if (preset) splashCropDisplaySize(boxW, boxH, bitmap.width, bitmap.height, scale)
                    else splashDisplaySize(boxW, boxH, bitmap.width, bitmap.height, scale)
                val ox = splashImageOffset(w, boxW, offsetX)
                val oy = splashImageOffset(h, boxH, offsetY)
                // 2.4.8: the gesture area is the whole canvas, not just the frame strip - fingers
                // landing on the canvas colour around the frame (above/below a wide picture, left/
                // right of a tall one) still pinch and drag, and zooming anchors at the fingers'
                // centroid instead of drifting with the pan.
                Box(
                    Modifier.fillMaxSize()
                        .pointerInput(ratio, boxW, boxH, maxWidth, maxHeight, bitmap.width, bitmap.height) {
                            detectTransformGestures { centroid, pan, zoom, _ ->
                                val oldScale = scale
                                val newScale = (oldScale * zoom).coerceIn(SplashConfig.SCALE_MIN, SplashConfig.SCALE_MAX)
                                val (oldDw, oldDh) = if (preset) splashCropDisplaySize(boxW, boxH, bitmap.width, bitmap.height, oldScale)
                                    else splashDisplaySize(boxW, boxH, bitmap.width, bitmap.height, oldScale)
                                scale = newScale
                                val (newDw, newDh) = if (preset) splashCropDisplaySize(boxW, boxH, bitmap.width, bitmap.height, newScale)
                                    else splashDisplaySize(boxW, boxH, bitmap.width, bitmap.height, newScale)
                                val centerX = with(density) { maxWidth.toPx() } / 2f
                                val centerY = with(density) { maxHeight.toPx() } / 2f
                                val (nx, ny) = splashZoomOffsets(
                                    offsetX, offsetY, oldDw, oldDh, newDw, newDh, boxW, boxH,
                                    ((centroid.x - centerX) / density.density).dp,
                                    ((centroid.y - centerY) / density.density).dp,
                                    (pan.x / density.density).dp,
                                    (pan.y / density.density).dp,
                                )
                                offsetX = nx
                                offsetY = ny
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // 2.4.8: preset ratios show the white frame line; original shows none -
                    // the picture itself fills the area, nothing boxes it in visually.
                    Box(
                        Modifier.size(boxW, boxH).clip(RectangleShape)
                            .then(
                                if (preset) Modifier.border(1.dp, Color.White.copy(alpha = .55f), RectangleShape)
                                else Modifier,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap, contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.size(w, h).graphicsLayer {
                                translationX = with(density) { ox.toPx() }
                                translationY = with(density) { oy.toPx() }
                            },
                        )
                    }
                }
            }
            Text(
                tr(R.string.splash_crop_hint), fontSize = 12.sp, color = Color.Gray,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (r in SplashCropRatios) {
                    val selected = r == ratio
                    OutlinedButton(onClick = { ratio = r; scale = 1f; offsetX = 0f; offsetY = 0f }) {
                        Text(
                            if (r == SplashConfig.RATIO_ORIGINAL) tr(R.string.splash_ratio_original) else r,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Unspecified,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }
            Button(onClick = { save() }, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(tr(R.string.save))
            }
        }
    }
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
    var cropOpen by remember { mutableStateOf(false) }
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
    if (cropOpen && cfg.type == "image") previewPicture?.let { bmp ->
        SplashCropScreen(bmp, cfg, onCancel = { cropOpen = false }) { updated -> cfg = updated; cropOpen = false }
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
                    } else previewPicture?.let { SplashAdaptiveImage(it, cfg.scale, cfg.bgColor, Modifier.fillMaxSize(), ratio = cfg.ratio, offsetX = cfg.offsetX, offsetY = cfg.offsetY) }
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
                    Modifier.fillMaxWidth().let { if (cfg.textStripDp > 0) it.height(cfg.textStripDp.dp) else it }
                        .background(Color.White, RoundedCornerShape(14.dp)).padding(horizontal = 20.dp, vertical = if (cfg.textStripDp > 0) 0.dp else 18.dp),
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
                    OutlinedButton(onClick = { cropOpen = true }, enabled = cfg.file.isNotEmpty() && previewPicture != null) {
                        Text(tr(R.string.splash_crop))
                    }
                    Text(tr(R.string.splash_crop_hint), fontSize = 12.sp, color = Color.Gray)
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
                if (cfg.text.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tr(
                                R.string.splash_text_height,
                                if (cfg.textStripDp > 0) "${cfg.textStripDp}dp" else tr(R.string.splash_text_height_auto),
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        if (cfg.textStripDp > 0) TextButton(onClick = { cfg = cfg.copy(textStripDp = 0) }) {
                            Text(tr(R.string.splash_text_height_auto))
                        }
                    }
                    Slider(
                        value = (if (cfg.textStripDp > 0) cfg.textStripDp else 72).toFloat(),
                        valueRange = SplashConfig.TEXT_STRIP_MIN.toFloat()..SplashConfig.TEXT_STRIP_MAX.toFloat(),
                        onValueChange = { cfg = cfg.copy(textStripDp = it.toInt().coerceIn(SplashConfig.TEXT_STRIP_MIN, SplashConfig.TEXT_STRIP_MAX)) },
                    )
                    Text(tr(R.string.splash_text_height_hint), fontSize = 12.sp, color = Color.Gray)
                }
                if (cfg.file.isNotEmpty()) TextButton(onClick = { previewing = true }) { Text(tr(R.string.splash_preview)) }
            }
        }
    }
}
