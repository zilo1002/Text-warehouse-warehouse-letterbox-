package com.zilo1002.cangxia.ui.splash

import com.zilo1002.cangxia.ui.theme.OpaqueOverlayDialog
import com.zilo1002.cangxia.ui.theme.ThemeText

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.zIndex
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.editor.features.CustomFontColor
import com.zilo1002.cangxia.data.UserFontStore
import com.zilo1002.cangxia.ui.editor.features.FontChoiceKeys
import com.zilo1002.cangxia.ui.editor.features.FontColors
import com.zilo1002.cangxia.ui.editor.features.FontPicker
import com.zilo1002.cangxia.ui.editor.features.SystemFontChoices
import com.zilo1002.cangxia.ui.editor.features.bundledFont
import com.zilo1002.cangxia.ui.editor.features.displayName
import com.zilo1002.cangxia.ui.editor.features.rememberFontFamily
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.OutlinedThemeIcon
import com.zilo1002.cangxia.ui.theme.themeFieldTextColor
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
    /** 2.4.8.1: whether the custom text strip shows at playback; the preview's Tt font button toggles it. */
    val textVisible: Boolean = true,
    /** 2.4.8.3: splash text size style (small / medium / large); medium is the long-standing default look. */
    val textSize: Int = SplashConfig.TEXT_SIZE_MEDIUM,
    /** 2.4.8.3: splash text font key, the same keys notes use (system / bundled / "user:..."); serif keeps the current look. */
    val fontFamily: String = "serif",
    /** 2.6.5.8 从后台返回时播放: replay (and arm on leave) when she comes back to a running app; cold start ignores it. */
    val playOnReturn: Boolean = true,
) {
    fun encode(): String = JSONObject().put("enabled", enabled).put("type", type).put("file", file).put("sound", sound)
        .put("duration", durationSec).put("text", text).put("scale", scale).put("bgColor", bgColor).put("ratio", splashNormalizeRatio(ratio)).put("offsetX", splashClampOffset(offsetX)).put("offsetY", splashClampOffset(offsetY)).put("textStripDp", splashNormalizeTextStrip(textStripDp)).put("textVisible", textVisible).put("textSize", splashNormalizeTextSize(textSize)).put("fontFamily", splashNormalizeFontFamily(fontFamily)).put("playOnReturn", playOnReturn).toString()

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
        const val TEXT_SIZE_SMALL = 0
        const val TEXT_SIZE_MEDIUM = 1
        const val TEXT_SIZE_LARGE = 2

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
                textVisible = o.optBoolean("textVisible", true),
                textSize = splashNormalizeTextSize(o.optInt("textSize", TEXT_SIZE_MEDIUM)),
                fontFamily = splashNormalizeFontFamily(o.optString("fontFamily", "serif")),
                playOnReturn = o.optBoolean("playOnReturn", true),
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
        coverDir(context).listFiles().orEmpty().filter { it.name != coverCacheName(cfg.file) }.forEach { it.delete() }
    }

    /** Cache file name for a splash video's decoded opening frame. The splash file name is
     *  timestamp-unique at import, so the cover can never belong to a different video. */
    fun coverCacheName(fileName: String): String =
        fileName.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".cover.jpg"

    fun coverDir(context: Context): File = File(context.filesDir, "splash-cover").apply { mkdirs() }

    fun coverFile(context: Context, fileName: String): File = File(coverDir(context), coverCacheName(fileName))

    private const val MEDIA_ASPECT_PREF = "media_aspect"
    private const val MEDIA_ASPECT_KEY_PREF = "media_aspect_key"

    /** 2.4.8.9: the media aspect [SplashOverlay] actually measured at its last playback/preview,
     *  keyed by [splashMediaAspectKey]. Crop/settings read this back so their frame matches the
     *  real playback media area instead of an estimate from a different (Dialog) window. */
    fun loadMeasuredMediaAspect(context: Context, key: String): Float? {
        val prefs = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
        if (prefs.getString(MEDIA_ASPECT_KEY_PREF, null) != key) return null
        val v = prefs.getFloat(MEDIA_ASPECT_PREF, Float.NaN)
        return v.takeIf { it > 0f && it.isFinite() }
    }

    fun saveMeasuredMediaAspect(context: Context, key: String, aspect: Float) {
        if (!(aspect > 0f) || !aspect.isFinite()) return
        context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE).edit()
            .putString(MEDIA_ASPECT_KEY_PREF, key).putFloat(MEDIA_ASPECT_PREF, aspect).apply()
    }

    fun dir(context: Context): File = File(context.filesDir, DIR).apply { mkdirs() }

    /** Read-only path for an already-imported splash file: no mkdirs, so
     *  composing the settings preview does no disk stat on the entry frame
     *  (the import path creates the directory when a file is picked). */
    fun file(context: Context, fileName: String): File = File(File(context.filesDir, DIR), fileName)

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

/**
 * 2.5.2.7: the splash's first frame, decoded ahead of composition.
 * [SplashPreload.start] runs from MainActivity.onCreate (before setContent), so by the time the
 * first Compose frame draws, the picture (or a video's first frame) is already decoded and the
 * window behind it already wears the splash canvas colour — no bare-background flash, no first-frame
 * stall. Keyed by file + type; a changed splash re-decodes on its own thread.
 */
internal fun splashFirstFrame(file: File, type: String): ImageBitmap? =
    if (type == "image") com.zilo1002.cangxia.ui.theme.UserTheme.decode(file)
    else runCatching {
        android.media.MediaMetadataRetriever().let { retriever ->
            try {
                retriever.setDataSource(file.absolutePath)
                // 2.5.5.11 (video path only): OPTION_CLOSEST at time 0 is the video's actual first
                // frame. OPTION_CLOSEST_SYNC could hand back a later keyframe, flashing a wrong
                // opening frame over the live video's real start; it stays only as a fallback
                // for a file that yields nothing at time 0.
                // 2.5.5.12 (video path only): decode the cover at a capped size first - a
                // full-size OPTION_CLOSEST grab of a phone video can take seconds on the
                // device, which is exactly the black opening this cover exists to hide.
                // The cap keeps the frame's aspect, so playback framing is unchanged.
                val codedW = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                val codedH = retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                val (coverW, coverH) = splashCoverScaledDims(codedW, codedH)
                val frame = (if (android.os.Build.VERSION.SDK_INT >= 27 && coverW > 0 && coverH > 0 && (coverW != codedW || coverH != codedH)) {
                        runCatching { retriever.getScaledFrameAtTime(0L, android.media.MediaMetadataRetriever.OPTION_CLOSEST, coverW, coverH) }.getOrNull()
                    } else null)
                    ?: retriever.getFrameAtTime(0L, android.media.MediaMetadataRetriever.OPTION_CLOSEST)
                    ?: retriever.getFrameAtTime(0L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: return@let null
                // Phone videos are stored sideways with a rotation flag: VideoView presents them
                // upright, the bare retriever frame does not. Rotate the cover the same way, or
                // it flashes sideways / wrong-sized before the live video takes over.
                val degrees = splashRotationDegrees(
                    retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                )
                if (degrees == 0) frame.asImageBitmap() else {
                    val matrix = android.graphics.Matrix().apply { postRotate(degrees.toFloat()) }
                    android.graphics.Bitmap.createBitmap(frame, 0, 0, frame.width, frame.height, matrix, true).asImageBitmap()
                }
            } finally { retriever.release() }
        }
    }.getOrNull()

/** 2.5.5.11: a stored video rotation flag normalised to 0/90/180/270; anything else means no rotation. */
fun splashRotationDegrees(raw: String?): Int {
    val v = raw?.trim()?.toIntOrNull() ?: return 0
    val normalized = ((v % 360) + 360) % 360
    return if (normalized == 90 || normalized == 180 || normalized == 270) normalized else 0
}

/** 2.5.5.11: display width/height of a coded frame once [rotation] is applied (90/270 swap the sides). */
fun splashDisplayDims(w: Int, h: Int, rotation: Int): Pair<Int, Int> =
    if ((rotation == 90 || rotation == 270) && w > 0 && h > 0) h to w else w to h

/** 2.5.5.12: long-side cap for the decoded video cover frame ([splashFirstFrame]). */
const val SPLASH_COVER_MAX_SIDE_PX = 1600

/** 2.5.5.12: cover decode size capped at [maxSide] on the long side with the aspect kept,
 *  so a full-size first-frame grab cannot stall the opening for seconds; unknown sizes
 *  (0) pass through and the caller falls back to a native-size grab. */
fun splashCoverScaledDims(w: Int, h: Int, maxSide: Int = SPLASH_COVER_MAX_SIDE_PX): Pair<Int, Int> {
    if (w <= 0 || h <= 0 || maxSide <= 0) return w to h
    val longSide = maxOf(w, h)
    if (longSide <= maxSide) return w to h
    val f = maxSide.toFloat() / longSide.toFloat()
    return (w * f + 0.5f).toInt().coerceAtLeast(1) to (h * f + 0.5f).toInt().coerceAtLeast(1)
}

/** 2.5.5.11: the video splash timer may run once the first frame is actually rendering
 *  (MEDIA_INFO_VIDEO_RENDERING_START), or once the player has failed for good. */
fun splashVideoTimerReady(renderingStarted: Boolean, failed: Boolean): Boolean = renderingStarted || failed

/** 2.5.6.3 (video path only): the live player may only be created once the cover decode has
 *  settled, so the retriever and the player never decode the same file at the same time -
 *  on the device that contention is what starved the first frames for seconds while the
 *  surface sat black underneath. Non-video splashes are never gated. */
fun splashVideoPlayerMayStart(isVideo: Boolean, coverSettled: Boolean): Boolean = !isVideo || coverSettled

/** 2.5.6.4 (video path only): the crop page edits the decoded cover frame for a video exactly
 *  as it edits an uploaded picture - same gesture, same saved scale/ratio/offset fields, and
 *  the same [SplashAdaptiveImage] drawing playback uses for both the cover and the live video.
 *  It may only open once a file is present and its (cover) bitmap is actually available;
 *  until the preload decode settles there is nothing truthful to frame, so the button stays
 *  disabled instead of opening on a blank canvas. */
fun splashCropMayOpen(hasFile: Boolean, hasBitmap: Boolean): Boolean = hasFile && hasBitmap

/** 2.5.6.5 (video path only): the live-video geometry, computed exactly the way
 * [SplashAdaptiveImage] draws the cover (and an uploaded picture): the playback box
 * ([splashPlaybackBoxSize]), the scale-1 fit size inside it as the layout size, the
 * intended drawn size (fit * saved scale) for the pan translation, and the saved
 * zoom as a graphics-layer scale about the centre. The layout size never exceeds
 * the box, so Compose cannot coerce it per-axis the way it coerced a
 * `Modifier.size(drawn)` live view whenever she had pinched past the box (2.4.8.7's
 * picture bug, carried into the video player in 2.5.5.11/2.5.6.4): there the
 * clamped TextureView/VideoView stretched the frame into the box and the crop
 * framing was lost between the cover and the live video. [drawnW]/[drawnH] stay
 * available for the translation maths, which is shared with the picture path. */
internal data class SplashVideoLiveGeometry(
    val boxW: Dp,
    val boxH: Dp,
    val layoutW: Dp,
    val layoutH: Dp,
    val drawnW: Dp,
    val drawnH: Dp,
    val translationX: Dp,
    val translationY: Dp,
    val layerScale: Float,
)

internal fun splashVideoLiveGeometry(
    areaW: Dp,
    areaH: Dp,
    dispW: Int,
    dispH: Int,
    ratio: String,
    scale: Float,
    offsetX: Float,
    offsetY: Float,
    canvasAspect: Float,
): SplashVideoLiveGeometry {
    if (dispW <= 0 || dispH <= 0) {
        return SplashVideoLiveGeometry(areaW, areaH, areaW, areaH, areaW, areaH, 0.dp, 0.dp, 1f)
    }
    val (boxW, boxH) = splashPlaybackBoxSize(areaW, areaH, dispW, dispH, ratio, canvasAspect)
    val (drawnW, drawnH) = splashPlaybackDisplaySize(areaW, areaH, dispW, dispH, ratio, scale, canvasAspect)
    val (layoutW, layoutH) = splashFitSize(boxW, boxH, dispW, dispH)
    return SplashVideoLiveGeometry(
        boxW = boxW,
        boxH = boxH,
        layoutW = layoutW,
        layoutH = layoutH,
        drawnW = drawnW,
        drawnH = drawnH,
        translationX = splashImageOffset(drawnW, boxW, offsetX),
        translationY = splashImageOffset(drawnH, boxH, offsetY),
        layerScale = splashClampedScale(scale),
    )
}

/** The modifier the live video views (fullscreen TextureView, settings small-preview
 * TextureView) are laid out with: scale-1 fit layout inside the playback box plus the
 * saved zoom as a graphics-layer scale about the centre and the saved pan as its
 * translation - the exact mechanism [SplashAdaptiveImage] uses for the cover and
 * for pictures, so the live frame lands where the crop page framed it. */
internal fun Modifier.splashVideoLiveModifier(geometry: SplashVideoLiveGeometry, density: Float): Modifier =
    size(geometry.layoutW, geometry.layoutH).graphicsLayer {
        scaleX = geometry.layerScale
        scaleY = geometry.layerScale
        transformOrigin = TransformOrigin(0.5f, 0.5f)
        translationX = geometry.translationX.value * density
        translationY = geometry.translationY.value * density
    }

/** 2.5.5.11: how long the video splash waits for the first frame before giving up and finishing,
 *  so a video that can never render does not hold the opening screen forever (a tap skips sooner). */
const val SPLASH_VIDEO_PREPARE_TIMEOUT_MS = 10_000L

fun splashVideoWatchdogMs(): Long = SPLASH_VIDEO_PREPARE_TIMEOUT_MS

/** First frame via the persistent cover cache when present; a retriever decode on a miss
 *  writes the cache so the next cold start paints the cover immediately instead of sitting
 *  on the black canvas while MediaMetadataRetriever seeks/decodes. */
internal fun splashFirstFrameCached(context: Context, file: File, type: String): ImageBitmap? {
    if (type != "video") return splashFirstFrame(file, type)
    val cache = SplashStore.coverFile(context, file.name)
    if (cache.isFile) {
        com.zilo1002.cangxia.ui.theme.UserTheme.decode(cache)?.let { return it }
    }
    val decoded = splashFirstFrame(file, type) ?: return null
    runCatching {
        cache.outputStream().use { out ->
            decoded.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
        }
    }
    return decoded
}

internal object SplashPreload {
    private var cachedKey: String? = null
    private var cachedFrame: ImageBitmap? = null
    private var finished: Boolean = false

    private fun key(file: File, type: String): String = file.absolutePath + "|" + type

    fun start(context: Context, cfg: SplashConfig) {
        if (!cfg.enabled || cfg.file.isEmpty()) return
        val file = File(SplashStore.dir(context), cfg.file)
        if (!file.isFile) return
        val k = key(file, cfg.type)
        synchronized(this) {
            if (cachedKey == k) return
            cachedKey = k
            cachedFrame = null
            finished = false
        }
        Thread {
            val decoded = runCatching { splashFirstFrameCached(context, file, cfg.type) }.getOrNull()
            synchronized(this) { if (cachedKey == k) { cachedFrame = decoded; finished = true } }
        }.start()
    }

    /**
     * Cold-start preload that must land before the first Compose frame: an image splash
     * (capped-size decode) or a video whose cover JPEG is already cached decodes
     * synchronously here, so the overlay's first frame is the picture itself — never a
     * bare canvas-colour "background frame" while a background thread catches up
     * (recorded 2026-12-26: one solid rust-red frame, then the picture fading in over
     * it). A video with no cover cache yet still decodes async via [start]; that first
     * start generates the cache.
     */
    fun preloadSync(context: Context, cfg: SplashConfig) {
        if (!cfg.enabled || cfg.file.isEmpty()) return
        val file = File(SplashStore.dir(context), cfg.file)
        if (!file.isFile) return
        val fast = cfg.type != "video" || SplashStore.coverFile(context, file.name).isFile
        if (!fast) {
            start(context, cfg)
            return
        }
        val k = key(file, cfg.type)
        synchronized(this) {
            if (cachedKey == k && finished) return
            cachedKey = k
            cachedFrame = null
            finished = false
        }
        val decoded = runCatching { splashFirstFrameCached(context, file, cfg.type) }.getOrNull()
        synchronized(this) { if (cachedKey == k) { cachedFrame = decoded; finished = true } }
    }

    fun peek(file: File, type: String): ImageBitmap? = synchronized(this) {
        if (cachedKey == key(file, type)) cachedFrame else null
    }

    /** 2.5.5.11: whether the decode for this file has settled (frame ready, or failed to null). */
    fun isFinished(file: File, type: String): Boolean = synchronized(this) {
        cachedKey == key(file, type) && finished
    }

    fun store(file: File, type: String, frame: ImageBitmap?) {
        synchronized(this) {
            val k = key(file, type)
            if (cachedKey == k || cachedKey == null) { cachedKey = k; cachedFrame = frame; finished = true }
        }
    }
}

/**
 * 2.5.6.3 (video path only): a [MediaPlayer] bound to a [TextureView] for the splash's live
 *  video, modelled on the notes/moments players already proven on device. Unlike VideoView's
 *  SurfaceView, a TextureView draws in the normal view hierarchy, so the decoded cover image
 *  composed above it reliably covers the preparing surface until the first frame renders.
 *  [releaseAsync] hands the player to a background thread, so disposal never blocks the UI.
 */
internal class SplashVideoPlayerHolder {
    private var mediaPlayer: MediaPlayer? = null
    private var surface: Surface? = null

    fun attach(
        view: TextureView,
        path: String,
        sound: Boolean,
        onVideoSize: (Int, Int) -> Unit,
        onFirstFrame: () -> Unit,
        onError: () -> Unit,
    ) {
        view.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
                val s = Surface(texture)
                surface = s
                val mp = MediaPlayer()
                mediaPlayer = mp
                try {
                    mp.setSurface(s)
                    mp.setDataSource(path)
                    mp.setOnVideoSizeChangedListener { _, w, h -> if (w > 0 && h > 0) onVideoSize(w, h) }
                    mp.setOnPreparedListener { player ->
                        player.isLooping = true
                        if (!sound) player.setVolume(0f, 0f)
                        if (player.videoWidth > 0 && player.videoHeight > 0) {
                            onVideoSize(player.videoWidth, player.videoHeight)
                        }
                        // No seekTo(0): a freshly prepared player is already at the first frame,
                        // and seeking before start can stall the surface on black for seconds.
                        player.start()
                    }
                    mp.setOnInfoListener { _, what, _ ->
                        if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) onFirstFrame()
                        false
                    }
                    mp.setOnErrorListener { _, _, _ -> onError(); true }
                    mp.prepareAsync()
                } catch (_: Exception) {
                    onError()
                }
            }

            override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit

            override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                releaseAsync()
                return true
            }

            override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
        }
    }

    fun releaseAsync() {
        val mp = mediaPlayer ?: return
        val s = surface
        mediaPlayer = null
        surface = null
        Thread {
            runCatching { mp.reset() }
            runCatching { mp.release() }
            runCatching { s?.release() }
        }.apply { name = "cangxia-splash-video-release" }.start()
    }
}

/** The text in the strip under the picture, revealed character by character ([progress] 0..1), each one fading and rising in. 2.4.3: wraps and centres in that strip instead of one row that could run off the screen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RevealText(text: String, progress: Float, color: Color, textSize: Int = SplashConfig.TEXT_SIZE_MEDIUM, fontFamily: FontFamily = FontFamily.Serif, fontWeight: FontWeight = FontWeight.Medium) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.Center,
        maxItemsInEachRow = Int.MAX_VALUE,
    ) {
        val n = text.length.coerceAtLeast(1)
        text.forEachIndexed { i, ch ->
            val t = (progress * (n + 2) - i).coerceIn(0f, 1f)
            Text(
                // 2.4.8.1: serif face with spaced characters, centred - the font display in her reference video.
                ch.toString(), color = color, fontSize = splashTextSizeSp(textSize).sp, fontWeight = fontWeight, fontFamily = fontFamily,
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

/** 2.4.8.3: a stored splash text size style; anything unknown falls back to medium. */
fun splashNormalizeTextSize(v: Int): Int =
    if (v == SplashConfig.TEXT_SIZE_SMALL || v == SplashConfig.TEXT_SIZE_MEDIUM || v == SplashConfig.TEXT_SIZE_LARGE) v
    else SplashConfig.TEXT_SIZE_MEDIUM

/** 2.4.8.3: font size in sp for a splash text size style; medium keeps the long-standing default look. */
fun splashTextSizeSp(v: Int): Float = when (splashNormalizeTextSize(v)) {
    SplashConfig.TEXT_SIZE_SMALL -> 16f
    SplashConfig.TEXT_SIZE_LARGE -> 26f
    else -> 20f
}

/** 2.4.8.3: a stored splash text font key (the same keys notes use); unknown keys fall back to serif. */
fun splashNormalizeFontFamily(raw: String?): String {
    val key = raw?.trim().orEmpty()
    return if (key in FontChoiceKeys || UserFontStore.isUserFontId(key)) key else "serif"
}

/** 2.4.8.3: display name of the currently chosen splash font (the same names the notes picker shows). */
@Composable
fun splashFontLabel(key: String): String {
    val userFonts by UserFontStore.fonts.collectAsState()
    return bundledFont(key)?.displayName()
        ?: SystemFontChoices.firstOrNull { it.first == key }?.second?.let { tr(it) }
        ?: userFonts.firstOrNull { it.id == key }?.name
        ?: tr(R.string.font_sys_serif)
}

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

/** 2.4.8.6: width/height of the canvas the picture plays on (the screen above the text strip).
 *  2.4.8.9: fallback only, before any measured playback - [SplashOverlay] now measures its real
 *  media area and caches it (see [rememberSplashCanvasAspect]). The navigation inset the old
 *  estimate missed (the side-bar bug) is now passed in as [navInsetPx]: the real strip is the
 *  custom height plus that inset, or the auto height plus it, and with no text there is no strip.
 *  With a custom strip height this fallback is exact; the auto strip still estimates its text
 *  height, and the first playback/preview measurement replaces it either way. Original and 9:16
 *  play on this whole canvas, so the crop page frames them in a box of this aspect - what is framed there is
 *  what plays, scaled up uniformly (2.4.8.5 framed original in the picture's own box, so a pinch played
 *  differently). */
fun splashPlayCanvasAspect(screenWpx: Int, screenHpx: Int, density: Float, cfg: SplashConfig, navInsetPx: Int = 0): Float {
    if (screenWpx <= 0 || screenHpx <= 0 || density <= 0f) return 9f / 16f
    val hasStrip = cfg.text.isNotBlank() && cfg.textVisible
    val stripPx = if (!hasStrip) 0f
        else if (cfg.textStripDp > 0) cfg.textStripDp * density + navInsetPx
        else (splashTextSizeSp(cfg.textSize) * 1.4f + 40f) * density + navInsetPx
    val h = (screenHpx - stripPx).coerceAtLeast(screenHpx * .3f)
    return screenWpx / h
}

/** 2.4.8.6: the crop frame aspect for a ratio - the play canvas for original and 9:16, the preset otherwise. */
fun splashCropFrameAspect(ratio: String, imageW: Int, imageH: Int, canvasAspect: Float): Float {
    val r = splashNormalizeRatio(ratio)
    return if (r == SplashConfig.RATIO_ORIGINAL || r == "9:16") canvasAspect else splashRatioAspect(r, imageW, imageH)
}

/** 2.4.6: the largest box of [aspect] that fits inside [maxW] x [maxH] (the crop frame on screen). */
fun splashCropBoxSize(maxW: Dp, maxH: Dp, aspect: Float): Pair<Dp, Dp> {
    if (maxW <= 0.dp || maxH <= 0.dp || !aspect.isFinite() || aspect <= 0f) return maxW to maxH
    val boxAspect = maxW.value / maxH.value
    return if (aspect >= boxAspect) maxW to (maxW / aspect) else (maxH * aspect) to maxH
}

/** 2.4.6/2.4.8.1: how far a picture drawn at [display] sits from the centre of a [box] of size [box] -
 *  fraction [frac] of half the size difference, so the picture never pans past its own edges: enlarged
 *  past the box it still covers the frame, shrunk inside the box it stays wholly inside the frame. */
fun splashImageOffset(display: Dp, box: Dp, frac: Float): Dp {
    val diff = display - box
    val range = (if (diff > 0.dp) diff else -diff) / 2f
    return range * splashClampOffset(frac)
}

/** 2.4.8: new pan offsets after one pinch event, anchored at the fingers' centroid so the picture
 *  grows around the fingers instead of drifting with the pan. [centroidRel] is the gesture centroid
 *  relative to the frame centre (dp), [pan] how far it moved since the last event (dp); the point of
 *  the picture under the centroid before the event stays under the centroid after it. The result is
 *  a fraction of half the new size difference per axis, clamped to -1..1 (0 only when the picture
 *  exactly fills the frame on that axis and there is nowhere to pan). */
fun splashZoomOffsets(
    oldFracX: Float, oldFracY: Float,
    oldDispW: Dp, oldDispH: Dp, newDispW: Dp, newDispH: Dp,
    boxW: Dp, boxH: Dp,
    centroidRelX: Dp, centroidRelY: Dp, panX: Dp, panY: Dp,
): Pair<Float, Float> {
    fun axis(oldFrac: Float, oldDisp: Dp, newDisp: Dp, box: Dp, centroidRel: Dp, pan: Dp): Float {
        val diff = newDisp - box
        val range = (if (diff > 0.dp) diff else -diff) / 2f
        if (range <= 0.dp) return 0f
        val oldOff = splashImageOffset(oldDisp, box, oldFrac)
        val r = if (oldDisp > 0.dp) newDisp.value / oldDisp.value else 1f
        val newOff = centroidRel - ((centroidRel - pan) - oldOff) * r
        return splashClampOffset(newOff / range)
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

/** 2.4.8.7: a saved zoom scale, kept finite and inside the offered range; anything else is 1x. */
fun splashClampedScale(scale: Float): Float =
    if (scale.isFinite()) scale.coerceIn(SplashConfig.SCALE_MIN, SplashConfig.SCALE_MAX) else 1f

/** 2.4.5: the actual size a splash picture is drawn at - its adaptive fit size ([splashFitSize]) times the
 *  user's own [scale] from the settings slider. Enlarging past the box crops the overflow at the media area's
 *  edges (like a screenshot); shrinking letterboxes it. The aspect ratio is never distorted. */
fun splashDisplaySize(maxW: Dp, maxH: Dp, imageW: Int, imageH: Int, scale: Float): Pair<Dp, Dp> {
    val (w, h) = splashFitSize(maxW, maxH, imageW, imageH)
    val s = splashClampedScale(scale)
    return (w * s) to (h * s)
}


/** 2.4.8.4: the size a picture is drawn at inside a preset-ratio display area - its fit size
 *  ([splashDisplaySize]) times the user's [scale]. The ratio presets (9:16, 4:3, ...) only shape the
 *  display area; they never crop the picture by themselves: at scale 1 the whole picture shows inside
 *  the area (the canvas colour fills any leftover), and only the user's own pinch past 1 pushes picture
 *  past the area - she decides what part of the photo shows. 2.4.7-2.4.8.3 used cover sizing here, which
 *  auto-cropped the picture at scale 1 whenever its aspect differed from the area's. */
fun splashCropDisplaySize(maxW: Dp, maxH: Dp, imageW: Int, imageH: Int, scale: Float): Pair<Dp, Dp> =
    splashDisplaySize(maxW, maxH, imageW, imageH, scale)

/** 2.4.8.5: the box a picture plays/previews in inside a given area. Original and 9:16 play on the
 *  whole canvas itself (9:16 is the splash canvas's own size; for original the uploaded picture shows
 *  in playback as much of the canvas as it occupies in preview, the whole picture need not be complete
 *  once she has pinched - whatever the crop canvas shows plays). Every other preset plays in a maximal
 *  box of its own aspect inside the area, so switching ratio only re-scales the picture into the new
 *  display area (never crops it) and the preview shows exactly what the crop page framed. 2.4.8.8:
 *  callers pass the crop page's canvas aspect, so original/9:16 play in a maximal box of that aspect
 *  (the crop frame's shape) rather than the whole area when the two differ.
 *  2.4.8.8 album style: this box is THE fixed frame for every surface - the crop page frames in
 *  it, the settings preview boxes in it and fullscreen playback plays in it, always with the
 *  shared canvas aspect - and [SplashAdaptiveImage] (which the crop page also renders through)
 *  clips the transformed picture at the frame edges, so what the crop frame shows is what plays. */
fun splashPlaybackBoxSize(maxW: Dp, maxH: Dp, imageW: Int, imageH: Int, ratio: String, canvasAspect: Float = Float.NaN): Pair<Dp, Dp> {
    val r = splashNormalizeRatio(ratio)
    return if (r == SplashConfig.RATIO_ORIGINAL || r == "9:16") {
        // 2.4.8.8: with the crop page's canvas aspect (every real caller passes it), the box is a
        // maximal box of that aspect inside the area - the crop frame's own shape - so fullscreen
        // playback frames identically to the crop page even where the media area's aspect differs
        // from it by the text-strip estimate. Without one, the whole area is the box (pre-2.4.8.8).
        if (canvasAspect.isFinite() && canvasAspect > 0f) splashCropBoxSize(maxW, maxH, canvasAspect) else maxW to maxH
    } else splashCropBoxSize(maxW, maxH, splashRatioAspect(r, imageW, imageH))
}

/** 2.4.8.5: a picture's played size in [splashPlaybackBoxSize] - maximally fit at scale 1 (the whole
 *  picture, auto-scaled to the box) times her saved pinch [scale]; playback never crops beyond her
 *  own saved zoom. */
fun splashPlaybackDisplaySize(maxW: Dp, maxH: Dp, imageW: Int, imageH: Int, ratio: String, scale: Float, canvasAspect: Float = Float.NaN): Pair<Dp, Dp> {
    val (boxW, boxH) = splashPlaybackBoxSize(maxW, maxH, imageW, imageH, ratio, canvasAspect)
    return splashDisplaySize(boxW, boxH, imageW, imageH, scale)
}

/** 2.4.8.9: aspect of a media area measured where it is actually laid out (width/height in dp);
 *  NaN for a degenerate area, which callers treat as no measured aspect. */
fun splashMeasuredMediaAspect(wDp: Float, hDp: Float): Float =
    if (wDp > 0f && hDp > 0f && wDp.isFinite() && hDp.isFinite()) wDp / hDp else Float.NaN

/** 2.4.8.9: identity of a measured playback media area - physical screen plus every config field
 *  that changes the real text-strip height (explicit strip dp, whether a strip shows at all, and
 *  the auto strip's text size). A changed strip therefore misses the cache and re-measures at the
 *  next playback/preview instead of reusing a stale shape. */
fun splashMediaAspectKey(screenWpx: Int, screenHpx: Int, cfg: SplashConfig): String =
    "$screenWpx|$screenHpx|${cfg.textStripDp}|${cfg.text.isNotBlank() && cfg.textVisible}|${cfg.textSize}"

/** 2.4.8.8: the play-canvas aspect for [cfg] at crop/settings call sites.
 *  2.4.8.9: physical display size, not this window's root size - crop and settings live in inset
 *  Dialog windows whose roots exclude the status/navigation bars, so a root-based aspect matched
 *  the Dialog, not the edge-to-edge playback window (her 2.4.8.8 device screenshots: preview
 *  full-width, actual playback with canvas-colour bars at both sides). The measured playback
 *  aspect cached by [SplashOverlay] wins when present; [splashPlayCanvasAspect] (physical size
 *  minus the strip, now including the real navigation inset) is only the before-first-playback
 *  fallback. */
@Composable
private fun rememberSplashCanvasAspect(cfg: SplashConfig): Float {
    val context = LocalContext.current
    val dm = context.resources.displayMetrics
    val key = splashMediaAspectKey(dm.widthPixels, dm.heightPixels, cfg)
    // Memoized per key: this used to re-read SharedPreferences (and the root
    // window insets) on EVERY recomposition of the preview - including each
    // entry frame and every slider tick that recomposed the settings page.
    // The key already carries screen size + strip fields, so rotation and
    // strip changes still recompute.
    return remember(key) {
        SplashStore.loadMeasuredMediaAspect(context, key) ?: run {
            // 2.4.8.9: the host activity's real navigation inset (the decor view of the edge-to-edge
            // activity window), so the fallback strip matches the strip SplashOverlay actually draws.
            val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }
                .firstOrNull { it is Activity } as? Activity
            val navPx = activity?.window?.decorView
                ?.let { ViewCompat.getRootWindowInsets(it)?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom }
                ?: 0
            splashPlayCanvasAspect(dm.widthPixels, dm.heightPixels, dm.density, cfg, navPx)
        }
    }
}

/** 2.4.5: a splash picture at its adaptive, user-scaled size ([splashDisplaySize]), centred; this area clips
 *  anything the enlargement pushes past its edges.
 *  2.4.8.5: playback/preview shows the crop page's framing auto-scaled, never cropped by the system.
 *  The display box is [splashPlaybackBoxSize]: the whole canvas for original and for 9:16 (the splash
 *  canvas's own size - original fills the fullscreen canvas rather than a box inside it, and whatever
 *  slice her pinch framed on the crop canvas is what plays, whole picture or not), and a maximal box
 *  of the chosen aspect for every other preset, so switching ratio re-scales the whole picture into
 *  the new area and the preview matches the crop page exactly. Pan offsets are fractions of the
 *  overflow against that box. (2.4.6-2.4.8.4 framed every ratio, original included, in its crop box.)
 *  2.4.8.7: the picture's layout size stays at its scale-1 fit size inside the box and her saved
 *  zoom is applied with graphicsLayer scale, exactly like the crop page. Sizing the layout by
 *  fit*scale (2.4.5-2.4.8.6) let Compose coerce it to the box whenever she had pinched past it, so
 *  ContentScale.Crop re-covered the clamped rect and the intended-size translation shifted that
 *  clamped layout - preview showed a canvas band on one side and cut the opposite side off,
 *  while the crop page (fixed layout + graphicsLayer) showed her framing correctly.
 *  2.4.8.8: callers pass the crop page's canvas aspect, so original/9:16 use a maximal box of
 *  that aspect (the crop frame's shape) instead of the whole area when they differ - fullscreen
 *  playback then frames identically, not by a text-strip estimate.
 *  2.4.8.8 album style: the crop page draws through this same composable at its frame size, so
 *  crop, small preview and fullscreen playback are one rendering path (fixed frame, picture
 *  transformed inside, clipped at the frame) and cannot frame differently at any zoom.
 *  Internal (not private) so
 *  SplashPreviewRenderTest can render it directly. */
@Composable
internal fun SplashAdaptiveImage(
    bitmap: ImageBitmap,
    scale: Float = 1f,
    bgColor: String = SplashConfig.DEFAULT_BG,
    modifier: Modifier = Modifier,
    ratio: String = SplashConfig.RATIO_ORIGINAL,
    offsetX: Float = 0f,
    offsetY: Float = 0f,
    canvasAspect: Float = Float.NaN,
) {
    BoxWithConstraints(modifier.clip(RectangleShape).background(splashCanvasColor(bgColor)), contentAlignment = Alignment.Center) {
        // 2.4.8.5: box from splashPlaybackBoxSize (whole canvas for original/9:16, the preset's own
        // maximal box otherwise); fit-maximal at scale 1, only her saved pinch past 1 crops, and pan
        // offsets are fractions of the overflow against that box - exactly the crop page's framing,
        // auto-scaled to this area.
        val (boxW, boxH) = splashPlaybackBoxSize(maxWidth, maxHeight, bitmap.width, bitmap.height, ratio, canvasAspect)
        val (w, h) = splashPlaybackDisplaySize(maxWidth, maxHeight, bitmap.width, bitmap.height, ratio, scale, canvasAspect)
        // 2.4.8.7: layout at the scale-1 fit size (always inside the box, so Compose never coerces
        // it) and the saved zoom as graphicsLayer scale about the centre - the crop page's own
        // mechanism. (w, h) stays the intended drawn size the translations are computed from;
        // fit * clampedScale == (w, h), so the drawn rect matches the crop page exactly, and at
        // scale <= 1 it is the same rect the old layout-size drawing produced.
        val (fitW, fitH) = splashFitSize(boxW, boxH, bitmap.width, bitmap.height)
        val clampedScale = splashClampedScale(scale)
        val ox = splashImageOffset(w, boxW, offsetX)
        val oy = splashImageOffset(h, boxH, offsetY)
        val density = LocalDensity.current
        Box(Modifier.size(boxW, boxH).clip(RectangleShape), contentAlignment = Alignment.Center) {
            Image(
                bitmap, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.size(fitW, fitH).graphicsLayer {
                    scaleX = clampedScale
                    scaleY = clampedScale
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    translationX = with(density) { ox.toPx() }
                    translationY = with(density) { oy.toPx() }
                },
            )
        }
    }
}

/** The opening animation over everything; [onFinish] when its time is up or on a tap. 2.4.3: the picture/video area and the text strip below it are separate regions - the text no longer floats over (and hides part of) the picture; with no text there is no strip and the picture fills the screen as before. */
@Composable
// 2.6.5.8: [paused] draws the splash's opening frame only (cover / first picture on its canvas),
// with no clock, no text reveal and no video player, so it can be armed when she leaves the app and
// be the last frame (and the Recents snapshot); turning it false starts it from the beginning.
fun SplashOverlay(cfg: SplashConfig, paused: Boolean = false, onFinish: () -> Unit) {
    val context = LocalContext.current
    val file = remember(cfg.file) { SplashStore.file(context, cfg.file) }
    val reveal = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    var done by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val (textFace, textWeight) = rememberFontFamily(cfg.fontFamily)
    val displayMetrics = context.resources.displayMetrics
    val density = LocalDensity.current
    val mediaKey = splashMediaAspectKey(displayMetrics.widthPixels, displayMetrics.heightPixels, cfg)
    fun finish() {
        if (done || paused) return
        done = true
        scope.launch { fade.animateTo(0f, tween(260)); onFinish() }
    }
    var videoReady by remember(file) { mutableStateOf(false) }
    var videoFailed by remember(file) { mutableStateOf(false) }
    // 2.5.6.3 (video path only): whether the cover decode has settled. The live player below is
    // gated on this so the retriever and the player never decode the same file at once.
    var coverSettled by remember(file) {
        mutableStateOf(cfg.type == "video" && SplashPreload.isFinished(file, cfg.type))
    }
    val splashVideoPlayer = remember(file) { SplashVideoPlayerHolder() }
    DisposableEffect(splashVideoPlayer) { onDispose { splashVideoPlayer.releaseAsync() } }
    var videoSize by remember(file) { mutableStateOf(0 to 0) }
    // 2.5.2.7: the preloaded first frame (started in onCreate) is the initial value, so the very
    // first composition already draws the picture; the IO decode below only runs on a cache miss
    // (e.g. the settings preview) and then feeds the preload cache.
    val picture by produceState<ImageBitmap?>(SplashPreload.peek(file, cfg.type), file, cfg.type) {
        if (cfg.type == "video") {
            // 2.5.5.11 (video path only): await the single preload decode instead of starting a
            // second, competing retriever decode here. Cold start already began it in onCreate;
            // the settings preview begins it now. While it settles there is no cover yet, and the
            // timer below has not started, so nothing is lost to the wait.
            SplashPreload.start(context, cfg)
            value = SplashPreload.peek(file, cfg.type)
            var waitedMs = 0L
            while (value == null && !SplashPreload.isFinished(file, cfg.type) && waitedMs < SPLASH_VIDEO_PREPARE_TIMEOUT_MS) {
                delay(30); waitedMs += 30
                value = SplashPreload.peek(file, cfg.type)
            }
            if (value == null) value = SplashPreload.peek(file, cfg.type)
            // 2.5.6.3 (video path only): a decode that settled empty (failed outright, or was
            // poisoned by an earlier competing decode) gets exactly one serial retry here - the
            // live player is gated on coverSettled below, so nothing else decodes meanwhile.
            // This branch previously left picture null forever in that case: black surface only.
            if (value == null && SplashPreload.isFinished(file, cfg.type)) {
                value = withContext(Dispatchers.IO) {
                    splashFirstFrameCached(context, file, cfg.type).also { SplashPreload.store(file, cfg.type, it) }
                }
            }
            coverSettled = true
        } else {
            value = SplashPreload.peek(file, cfg.type) ?: withContext(Dispatchers.IO) {
                splashFirstFrame(file, cfg.type).also { SplashPreload.store(file, cfg.type, it) }
            }
        }
    }
    // The cover appears at full opacity the moment it exists: fading it in over the
    // canvas colour tinted the picture with that colour for several frames (the
    // recorded rust-red wash). Only the cover-to-live-video hand-over fades out.
    val coverAlphaAnim = remember { Animatable(if (picture != null) 1f else 0f) }
    LaunchedEffect(picture != null, videoReady) {
        when {
            videoReady -> coverAlphaAnim.animateTo(0f, tween(durationMillis = 160))
            picture != null -> coverAlphaAnim.snapTo(1f)
        }
    }
    val coverAlpha = coverAlphaAnim.value
    // 2.5.5.11 (video path only): the splash clock - and the text reveal with it - starts when the
    // video's first frame actually renders, not at composition. Prepare latency no longer eats the
    // showing time; the seconds before readiness pass under the cover frame. The image path keeps
    // its long-standing clock (ready from the first composition) untouched.
    val videoTimerReady = !paused && (cfg.type != "video" || splashVideoTimerReady(videoReady, videoFailed))
    LaunchedEffect(videoTimerReady) {
        if (!videoTimerReady) return@LaunchedEffect
        if (cfg.text.isNotBlank()) launch { delay(300); reveal.animateTo(1f, tween(durationMillis = (cfg.text.length * 90).coerceIn(600, 2400), easing = LinearEasing)) }
        delay(cfg.durationSec * 1000L)
        finish()
    }
    // 2.5.5.11 (video path only): a video that never reaches its first frame must not hold the
    // splash forever; after the prepare timeout the splash finishes (a tap still skips sooner).
    LaunchedEffect(cfg.type, coverSettled, paused) {
        if (cfg.type != "video" || !coverSettled || paused) return@LaunchedEffect
        delay(splashVideoWatchdogMs())
        // Read the player states themselves, not the composition-time snapshot above.
        if (!splashVideoTimerReady(videoReady, videoFailed)) finish()
    }
    Column(
        Modifier.fillMaxSize().alpha(fade.value).background(splashCanvasColor(cfg.bgColor))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            // 2.4.8.9: measure this media area itself - the root-minus-estimated-strip aspect
            // ([rememberSplashCanvasAspect]'s fallback) missed the navigation inset in the real
            // text strip, so actual playback (edge-to-edge activity window) framed narrower than
            // the screen and showed canvas-colour bars at both sides, while the inset Dialog
            // preview framed full-width. The measured aspect makes the original/9:16 box exactly
            // this area in both windows, and caching it lets crop/settings frame to the same shape.
            val mediaAspect = splashMeasuredMediaAspect(maxWidth.value, maxHeight.value)
            LaunchedEffect(mediaAspect) {
                SplashStore.saveMeasuredMediaAspect(context, mediaKey, mediaAspect)
            }
            if (cfg.type == "video") {
                val areaW = maxWidth
                val areaH = maxHeight
                Box(Modifier.fillMaxSize().background(splashCanvasColor(cfg.bgColor))) {
                    // 2.5.5.11 (video path only): the live video sits in the same playback box at
                    // the same displayed size as its cover (SplashAdaptiveImage below), using the
                    // display dimensions the cover was decoded at (rotation already applied) and
                    // the prepared coded size until then. Same box, same size, clipped at the box:
                    // the hand-over from cover to live video no longer jumps or reframes, and the
                    // saved crop / scale / offsets now apply to the video itself, not only its cover.
                    val videoDims = picture?.let { it.width to it.height }
                        ?: videoSize.takeIf { it.first > 0 && it.second > 0 }
                    // 2.5.6.5 (video path only): the live view is laid out exactly like the
                    // cover picture above ([SplashAdaptiveImage]): scale-1 fit layout inside
                    // the playback box, saved zoom as graphics-layer scale, saved pan as its
                    // translation, clipped at the box. The old size(drawn)+offset layout was
                    // coerced to the box per-axis whenever she had pinched past it, so the
                    // live frame stretched into the box and lost her crop framing at the
                    // cover-to-live hand-over - the same bug 2.4.8.7 fixed for pictures.
                    val liveGeometry = videoDims?.let {
                        splashVideoLiveGeometry(areaW, areaH, it.first, it.second, cfg.ratio, cfg.scale, cfg.offsetX, cfg.offsetY, mediaAspect)
                    }
                    Box(
                        Modifier.align(Alignment.Center).size(liveGeometry?.boxW ?: areaW, liveGeometry?.boxH ?: areaH)
                            .clip(RectangleShape).background(splashCanvasColor(cfg.bgColor)),
                        contentAlignment = Alignment.Center,
                    ) {
                        // 2.5.6.3 (video path only): the player is only created after the cover
                        // decode has settled ([splashVideoPlayerMayStart]), so the retriever and
                        // the player never decode the same file at once; and it draws into a
                        // TextureView, whose place in the view hierarchy lets the cover image
                        // composed above reliably hide the preparing surface. Until the gate
                        // opens, the decoded cover (or the canvas colour) shows - never a surface
                        // starved black by a competing decoder, as on 2.5.6.2 and earlier.
                        if (!paused && splashVideoPlayerMayStart(isVideo = true, coverSettled = coverSettled)) {
                            key(file.absolutePath) {
                                AndroidView(
                                    factory = { ctx ->
                                        TextureView(ctx).apply {
                                            splashVideoPlayer.attach(
                                                view = this,
                                                path = file.absolutePath,
                                                sound = cfg.sound,
                                                onVideoSize = { w, h -> videoSize = w to h },
                                                onFirstFrame = { videoReady = true },
                                                onError = { videoFailed = true },
                                            )
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.Center).then(
                                        if (liveGeometry != null) Modifier.splashVideoLiveModifier(liveGeometry, density.density)
                                        else Modifier.size(areaW, areaH)
                                    ),
                                    onRelease = { splashVideoPlayer.releaseAsync() },
                                )
                            }
                        }
                    }
                    // Until the first frame renders (or the player fails, leaving the cover up as a still), the decoded opening frame covers the preparing surface.
                    picture?.let { SplashAdaptiveImage(it, cfg.scale, cfg.bgColor, Modifier.fillMaxSize().alpha(coverAlpha), ratio = cfg.ratio, offsetX = cfg.offsetX, offsetY = cfg.offsetY, canvasAspect = mediaAspect) }
                }
            } else picture?.let { SplashAdaptiveImage(it, cfg.scale, cfg.bgColor, Modifier.fillMaxSize().alpha(coverAlpha), ratio = cfg.ratio, offsetX = cfg.offsetX, offsetY = cfg.offsetY, canvasAspect = mediaAspect) }
            ThemeText(
                tr(R.string.splash_skip), color = Color.White, fontSize = 13.sp,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp)
                    .background(Color(0x66000000), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
            backgroundForOutline = Color.Black,)
        }
        if (cfg.text.isNotBlank() && cfg.textVisible) Box(
            // 2.4.8.6: white reaches under the navigation bar, the text stays centred in the visible strip at any height.
            Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding()
                .let { if (cfg.textStripDp > 0) it.height(cfg.textStripDp.dp) else it }
                .padding(horizontal = 20.dp, vertical = if (cfg.textStripDp > 0) 0.dp else 20.dp),
            contentAlignment = Alignment.Center,
        ) { RevealText(cfg.text, reveal.value, Color(0xFF334155), cfg.textSize, fontFamily = textFace, fontWeight = if (textWeight == FontWeight.Bold) FontWeight.Bold else FontWeight.Medium) }
    }
}

/** One of the small floating buttons on the right of the preview (2.4.3): duration, pick a picture, pick a video. */
@Composable
private fun SplashFloatButton(enabled: Boolean = true, active: Boolean = false, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(48.dp).background(if (active) Color(0xFF5B6FA6) else Color(0xE6FFFFFF), RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** The preview's floating buttons (duration / picture / video / Tt font toggle), as in her reference video. */
@Composable
private fun SplashPreviewFloatButtons(
    durationSec: Int,
    busy: Boolean,
    textVisible: Boolean,
    onDuration: () -> Unit,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    onToggleText: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.padding(end = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SplashFloatButton(onClick = onDuration) {
            ThemeText("${durationSec}s", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Medium, backgroundForOutline = Color.White)
        }
        SplashFloatButton(enabled = !busy, onClick = onPickImage) {
            Icon(Icons.Default.PhotoLibrary, contentDescription = tr(R.string.splash_pick), tint = Color.Black)
        }
        SplashFloatButton(enabled = !busy, onClick = onPickVideo) {
            Icon(Icons.Default.PlayArrow, contentDescription = tr(R.string.splash_pick), tint = Color.Black)
        }
        // 2.4.8.1: the Tt font button from the reference video - toggles the custom text strip;
        // lit slate-blue while the text shows, plain while it is hidden.
        SplashFloatButton(active = textVisible, onClick = onToggleText) {
            ThemeText(
                "Tt", color = if (textVisible) Color.White else Color.Black,
                fontSize = 17.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.Serif,
            backgroundForOutline = if (textVisible) Color(0xFF5B6FA6) else Color.White,)
        }
    }
}

/**
 * 2.4.6: the crop page (点「裁剪调整」进来) - one screen, no scrolling: pinch to zoom and drag to pan the
 *  picture inside its frame, pick a ratio underneath (原图 / 3:2 / 9:16 / ...), then 保存 applies the frame
 *  back to the settings draft (the settings page's own ✓ still persists everything). Back discards here.
 *  What is framed here is what playback shows on the full canvas ([SplashAdaptiveImage] with the same scale/offsets).
 */
@Composable
private fun SplashCropScreen(bitmap: ImageBitmap, initial: SplashConfig, onCancel: () -> Unit, onSave: (SplashConfig) -> Unit) {
    var scale by remember { mutableStateOf(splashClampedScale(initial.scale)) }
    var ratio by remember { mutableStateOf(splashNormalizeRatio(initial.ratio)) }
    var offsetX by remember { mutableStateOf(splashClampOffset(initial.offsetX)) }
    var offsetY by remember { mutableStateOf(splashClampOffset(initial.offsetY)) }
    val density = LocalDensity.current
    val canvasAspect = rememberSplashCanvasAspect(initial)
    fun save() = onSave(initial.copy(scale = scale, ratio = ratio, offsetX = offsetX, offsetY = offsetY))
    androidx.activity.compose.BackHandler { onCancel() }
    Box(Modifier.fillMaxSize().zIndex(40f).background(CangxiaBackground.copy(alpha = 1f))) {
        Column(Modifier.fillMaxSize().background(CangxiaBackground)) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onCancel) {
                    OutlinedThemeIcon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk, background = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor)
                }
                ThemeText(tr(R.string.splash_crop), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.weight(1f), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor)
                IconButton(onClick = { save() }) {
                    OutlinedThemeIcon(Icons.Default.Check, contentDescription = tr(R.string.save), tint = CangxiaInk, background = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor)
                }
            }
            // 2.4.8.1: no canvas-coloured rectangle around the frame any more - the workspace is the
            // page background, so a wide/short picture has no tall black bars above and below it.
            // The chosen canvas colour only shows inside the frame when the picture is shrunk there.
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                val preset = ratio != SplashConfig.RATIO_ORIGINAL
                // 2.4.8.8: the crop frame is the playback box itself ([splashPlaybackBoxSize] with the
                // shared canvas aspect) - the same frame the settings preview and fullscreen playback
                // use, so the framed slice is identical on all three surfaces (album style: one fixed
                // frame, the picture transforms inside it).
                val (boxW, boxH) = splashPlaybackBoxSize(maxWidth, maxHeight, bitmap.width, bitmap.height, ratio, canvasAspect)
                // 2.4.8.1: the picture's layout size never changes while gesturing - its scale-1 size
                // (baseW/baseH) stays fixed and the pinch is applied with graphicsLayer, like the media
                // viewers in this app. Resizing the layout mid-gesture (2.4.7/2.4.8) made the pinch
                // feel dead/jumpy on the device, however correct the offset maths looked on paper.
                val (baseW, baseH) = splashPlaybackDisplaySize(boxW, boxH, bitmap.width, bitmap.height, ratio, 1f, canvasAspect)
                // The picture's drawn size and offsets are computed inside [SplashAdaptiveImage]
                // from the same helpers - one drawing path for crop, preview and playback.
                // 2.4.8.1: custom two-finger handling - the same awaitEachGesture +
                // calculateZoom/calculatePan/calculateCentroid pattern as the collection pager -
                // instead of detectTransformGestures, whose touch-slop pan/zoom lock can swallow
                // the pinch for a whole gesture on this page. No slop, no lock: every movement
                // event zooms/pans at once, anchored at the fingers' centroid, and the gesture
                // area is the whole workspace (fingers may land outside the frame).
                Box(
                    Modifier.fillMaxSize()
                        .pointerInput(ratio, boxW, boxH, baseW, baseH, bitmap.width, bitmap.height) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    if (event.changes.any { it.pressed }) {
                                        val zoom = event.calculateZoom()
                                        val pan = event.calculatePan()
                                        val centroid = event.calculateCentroid()
                                        val oldScale = scale
                                        val newScale = (oldScale * zoom).coerceIn(SplashConfig.SCALE_MIN, SplashConfig.SCALE_MAX)
                                        val (nx, ny) = splashZoomOffsets(
                                            offsetX, offsetY,
                                            baseW * oldScale, baseH * oldScale,
                                            baseW * newScale, baseH * newScale,
                                            boxW, boxH,
                                            ((centroid.x - size.width / 2f) / density.density).dp,
                                            ((centroid.y - size.height / 2f) / density.density).dp,
                                            (pan.x / density.density).dp,
                                            (pan.y / density.density).dp,
                                        )
                                        scale = newScale
                                        offsetX = nx
                                        offsetY = ny
                                    }
                                    event.changes.forEach { if (it.position != it.previousPosition) it.consume() }
                                } while (event.changes.any { it.pressed })
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // 2.4.8.8: the picture is framed by the very composable playback uses
                    // ([SplashAdaptiveImage]), sized to the frame box - album style: fixed frame,
                    // picture pinched/panned inside it, clipped at the frame edges. What is framed
                    // here is therefore what the settings preview and fullscreen playback show at
                    // any saved scale/offset. 2.4.8: preset ratios show the white frame line;
                    // original shows none.
                    Box(
                        Modifier.size(boxW, boxH)
                            .then(
                                if (preset) Modifier.border(1.dp, Color.White.copy(alpha = .55f), RectangleShape)
                                else Modifier,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        SplashAdaptiveImage(
                            bitmap, scale, initial.bgColor, Modifier.fillMaxSize(),
                            ratio = ratio, offsetX = offsetX, offsetY = offsetY, canvasAspect = canvasAspect,
                        )
                    }
                }
            }
            ThemeText(
                tr(R.string.splash_crop_hint), fontSize = 12.sp, color = Color.Gray,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            backgroundForOutline = CangxiaBackground,)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (r in SplashCropRatios) {
                    val selected = r == ratio
                    OutlinedButton(onClick = { ratio = r; scale = 1f; offsetX = 0f; offsetY = 0f }) {
                        ThemeText(
                            if (r == SplashConfig.RATIO_ORIGINAL) tr(R.string.splash_ratio_original) else r,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Unspecified,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        backgroundForOutline = CangxiaBackground,)
                    }
                }
            }
            Button(onClick = { save() }, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                ThemeText(tr(R.string.save), backgroundForOutline = MaterialTheme.colorScheme.primary)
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
    val density = LocalDensity.current
    // 2.5.6.5 (video path only): the settings small preview plays through the same
    // TextureView holder as fullscreen playback, so both live surfaces take the
    // one geometry ([splashVideoLiveModifier]) instead of VideoView's own
    // aspect-correcting measure - what the crop page frames is what both show.
    val splashSmallPreviewPlayer = remember { SplashVideoPlayerHolder() }
    DisposableEffect(splashSmallPreviewPlayer) { onDispose { splashSmallPreviewPlayer.releaseAsync() } }
    val scope = rememberCoroutineScope()
    var cfg by remember { mutableStateOf(SplashStore.load(context)) }
    var previewing by remember { mutableStateOf(false) }
    var cropOpen by remember { mutableStateOf(false) }
    var durationOpen by remember { mutableStateOf(false) }
    var fontPickerOpen by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    remember { UserFontStore.init(context) }
    val (textFace, textWeight) = rememberFontFamily(cfg.fontFamily)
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
            else {
                val newCfg = cfg.copy(file = name, type = if (video) "video" else "image", enabled = true)
                cfg = newCfg
                // 2.5.5.12 (video path only): decode the opening frame right away, while she
                // is still in settings, so the fullscreen preview opens on the cover frame
                // instead of waiting for a decode that only starts when the preview opens.
                if (video) SplashPreload.start(context, newCfg)
            }
        }
    }
    val previewFile = remember(cfg.file) { if (cfg.file.isEmpty()) null else SplashStore.file(context, cfg.file) }
    // 2.5.5.12 (video path only): a video chosen in an earlier session gets its opening
    // frame decoded as soon as settings opens, for the same reason as at pick time above.
    // SplashPreload.start is keyed by file+type and idempotent.
    LaunchedEffect(cfg.file, cfg.type) {
        if (cfg.type == "video" && cfg.file.isNotEmpty()) SplashPreload.start(context, cfg.copy(enabled = true))
    }
    // 2.5.5.8 进入开屏动画设置页弹一下: start from the preloaded first frame when the splash file's
    // frame is already decoded (the cold-start preload), so the preview box does not pop from the
    // empty canvas to the picture a beat after the page appears.
    // Black-flash fix: decode the cached cover synchronously before the
    // first preview frame (same preloadSync cold start uses), so entry
    // never paints a black canvas while an async decode catches up.
    remember(cfg.file, cfg.type) { if (cfg.file.isNotEmpty()) SplashPreload.preloadSync(context, cfg.copy(enabled = true)) }
    val previewPicture by produceState<ImageBitmap?>(
        previewFile?.let { SplashPreload.peek(it, cfg.type) },
        cfg.file, cfg.type,
    ) {
        val f = previewFile
        value = if (cfg.type == "image" && f != null) {
            SplashPreload.peek(f, cfg.type) ?: withContext(Dispatchers.IO) {
                com.zilo1002.cangxia.ui.theme.UserTheme.decode(f).also { SplashPreload.store(f, cfg.type, it) }
            }
        } else if (cfg.type == "video" && f != null) {
            // 2.5.6.4 (video path only): the crop page frames the video's decoded opening
            // frame, so settings needs that bitmap for a video too. Consume the single
            // preload decode already started above (at pick time / settings entry) by
            // polling its result - never a second retriever decode here, which would
            // contend with the small preview player for the same file, the exact failure
            // 2.5.6.3 removed from fullscreen playback. If the decode failed outright the
            // poll ends at isFinished with no frame and the crop button stays disabled;
            // fullscreen playback still does its one serial retry there.
            SplashPreload.start(context, cfg.copy(enabled = true))
            var frame = SplashPreload.peek(f, cfg.type)
            var waitedMs = 0L
            while (frame == null && !SplashPreload.isFinished(f, cfg.type) && waitedMs < SPLASH_VIDEO_PREPARE_TIMEOUT_MS) {
                delay(30); waitedMs += 30
                frame = SplashPreload.peek(f, cfg.type)
            }
            frame ?: SplashPreload.peek(f, cfg.type)
        } else null
    }
    if (previewing && cfg.file.isNotEmpty()) {
        // 2.4.8.9: edge-to-edge like actual playback in MainActivity (decorFitsSystemWindows
        // false there, transparent status bar), so the preview media area SplashOverlay measures
        // is the same size as the real one instead of an inset Dialog rectangle below the bars.
        androidx.activity.compose.BackHandler { previewing = false }
        Box(Modifier.fillMaxSize().zIndex(40f)) { SplashOverlay(cfg) { previewing = false } }
    }
    if (fontPickerOpen) {
        androidx.activity.compose.BackHandler { fontPickerOpen = false }
        Box(Modifier.fillMaxSize().zIndex(40f).background(MaterialTheme.colorScheme.surface.copy(alpha = 1f))) {
            Box(Modifier.fillMaxSize()) {
                FontPicker(
                    currentFamily = cfg.fontFamily,
                    onFamily = { cfg = cfg.copy(fontFamily = it); fontPickerOpen = false },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
    // 2.5.6.4 (video path only): a video opens the same crop page on its cover frame;
    // SplashCropScreen saves into the same scale/ratio/offsetX/offsetY fields playback
    // already applies to both the cover and the live video. No image-only gate.
    if (cropOpen && splashCropMayOpen(cfg.file.isNotEmpty(), previewPicture != null)) previewPicture?.let { bmp ->
        SplashCropScreen(bmp, cfg, onCancel = { cropOpen = false }) { updated -> cfg = updated; cropOpen = false }
    }
    if (durationOpen) {
        OpaqueOverlayDialog(
            zIndex = 40f,
            onDismissRequest = { durationOpen = false },
            title = { ThemeText(tr(R.string.splash_duration, cfg.durationSec), backgroundForOutline = MaterialTheme.colorScheme.surface) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    for (sec in SplashConfig.MIN_SEC..SplashConfig.MAX_SEC) {
                        TextButton(
                            onClick = { cfg = cfg.copy(durationSec = sec); durationOpen = false },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ThemeText(
                                tr(R.string.splash_duration, sec),
                                color = if (sec == cfg.durationSec) MaterialTheme.colorScheme.primary else Color.Unspecified,
                                fontWeight = if (sec == cfg.durationSec) FontWeight.Bold else FontWeight.Normal,
                            backgroundForOutline = MaterialTheme.colorScheme.surface,)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { durationOpen = false }) { ThemeText(tr(R.string.cancel), backgroundForOutline = MaterialTheme.colorScheme.surface) } },
        )
    }
    // Direct same-window page like 使用手册: no Dialog window, no home frame.
    androidx.activity.compose.BackHandler { onDismiss() }
    Box(Modifier.fillMaxSize().zIndex(20f).background(CangxiaBackground.copy(alpha = 1f))) {
        Column(Modifier.fillMaxSize().background(CangxiaBackground)) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    OutlinedThemeIcon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk, background = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor)
                }
                ThemeText(tr(R.string.splash_title), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, modifier = Modifier.weight(1f), backgroundForOutline = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor)
                IconButton(onClick = { SplashStore.save(context, cfg); onDismiss() }) {
                    OutlinedThemeIcon(Icons.Default.Check, contentDescription = tr(R.string.save), tint = CangxiaInk, background = CangxiaBackground, chosenOutline = CangxiaPalettes.current.outlineColor)
                }
            }
            // Frame-skip fix (entry), staged: stage 0 is the entry frame -
            // header plus the preview shell (the fixed 300dp stage in canvas
            // colour and the empty text strip at its final height), so the
            // Dialog window's first paint is light. Stage 1 (next frame)
            // fills the preview picture/video box, float buttons and strip
            // text - the 1600px bitmap's first GPU upload and RevealText's
            // per-character FlowRow land there, not on entry. Stage 2 adds
            // the control sections (LazyColumn, visible ones only). Stage 3
            // creates the small-preview TextureView/MediaPlayer: it used to
            // share stage 2's frame with all the controls, and its box shows
            // only canvas colour until the first video frame anyway, so the
            // extra frame is invisible. No stage moves anything: the stage
            // height is fixed and the strip reserves its height at stage 0.
            // The preview picture decode itself stays async (produceState on
            // Dispatchers.IO behind the SplashPreload cache).
            // 2.6.5.2 full first frame: the page now opens at stage 2 - preview, strip
            // AND the control sections (打开应用时播放 / 更换 / 已选图片 / 时长 ...) in the
            // first visible frame. Starting at stage 1 composed the controls a frame
            // later, so entry showed only the top (preview + name) and the rest popped
            // in. Only the small-preview video player still waits one frame (stage 3);
            // its box is already laid out at full size, so nothing moves.
            var entryStage by remember { mutableIntStateOf(2) }
            LaunchedEffect(Unit) {
                withFrameNanos { }; entryStage = 3
            }
            LazyColumn(
                Modifier.fillMaxSize().padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
            item(key = "splash-preview") {
                // 2.4.8.1: the preview hugs the crop frame instead of a fixed 300dp black box - with
                // a picture the preview area is exactly its frame box (at most 300dp tall), so no
                // canvas shows above/below or at the sides of the picture at scale 1. Empty/video
                // keep the old 300dp area.
                // 2.5.1.8: 舞台恒为 300dp 高 — 图片解码前(空盒)与解码后(图片框)占同一块地,
                // 内容不再上下跳一帧 (此前两分支高度不同, 进页会闪/跳一下)。
                BoxWithConstraints(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
                    if (entryStage == 0) {
                        // Entry-frame shell: the 300dp stage in canvas colour only.
                        Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(18.dp)).background(splashCanvasColor(cfg.bgColor), RoundedCornerShape(18.dp)))
                    } else {
                    // 2.5.6.4: captured here, in the BoxWithConstraints scope itself, for the
                    // nested small-preview video box below (whose own scope has no maxWidth).
                    val previewAreaW = maxWidth
                    val previewAreaH = maxHeight
                    val bmp = if (cfg.type == "image") previewPicture else null
                    if (bmp != null) {
                        val pCanvas = rememberSplashCanvasAspect(cfg)
                        // 2.4.8.8: the small preview's frame is the playback box too (same single
                        // frame function as the crop page and fullscreen), capped at 300dp tall.
                        val (pBoxW, pBoxH) = splashPlaybackBoxSize(maxWidth, 300.dp, bmp.width, bmp.height, cfg.ratio, pCanvas)
                        Box(
                            Modifier.size(pBoxW, pBoxH)
                                .clickable(enabled = cfg.file.isNotEmpty()) { previewing = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            SplashAdaptiveImage(bmp, cfg.scale, cfg.bgColor, Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)), ratio = cfg.ratio, offsetX = cfg.offsetX, offsetY = cfg.offsetY, canvasAspect = pCanvas)
                            SplashPreviewFloatButtons(
                                durationSec = cfg.durationSec, busy = busy, textVisible = cfg.textVisible,
                                onDuration = { durationOpen = true },
                                onPickImage = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                onPickVideo = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                                onToggleText = {
                                    val nowVisible = !cfg.textVisible
                                    cfg = cfg.copy(textVisible = nowVisible)
                                    Toast.makeText(context, tr(if (nowVisible) R.string.splash_text_show else R.string.splash_text_hide), Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.align(Alignment.CenterEnd),
                            )
                        }
                    } else {
                        Box(
                            Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(18.dp)).background(if (previewPicture == null && cfg.file.isNotEmpty()) CangxiaBackground else splashCanvasColor(cfg.bgColor), RoundedCornerShape(18.dp))
                                .clickable(enabled = cfg.file.isNotEmpty()) { previewing = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (cfg.file.isEmpty()) {
                                ThemeText(
                                    tr(R.string.splash_hint), color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                backgroundForOutline = splashCanvasColor(cfg.bgColor),)
                            } else if (cfg.type == "video") {
                                key(cfg.file) {
                                    // 2.5.5.12 (video path only): while the fullscreen preview is
                                    // up, this small player leaves composition instead of decoding
                                    // the same file behind the dialog - two live decoders starve
                                    // the preview's player into seconds of black. It replays from
                                    // the start when the preview closes.
                                    if (!previewing) {
                                        // 2.5.6.4 (video path only): once the cover frame is decoded,
                                        // the small preview plays inside the same playback box at the
                                        // same displayed size and offsets as fullscreen playback and
                                        // the crop page (splashPlaybackBoxSize /
                                        // splashPlaybackDisplaySize on the cover's dimensions,
                                        // rotation already applied by the decode), clipped at the
                                        // box - so the framing adjusted on the crop page is what
                                        // this preview shows, not a bare fillMaxSize stretch.
                                        // Before the cover lands the canvas stays empty (the image
                                        // path's pre-decode state) instead of a full-area stretch,
                                        // and no second decoder contends with the cover decode.
                                        val cover = previewPicture
                                        if (cover != null) {
                                            val vCanvas = rememberSplashCanvasAspect(cfg)
                                            // 2.5.6.5 (video path only): same live geometry as
                                            // fullscreen playback and the cover - fit layout plus
                                            // graphics-layer zoom/pan inside the playback box,
                                            // never a size(drawn) layout the box would coerce
                                            // per-axis once she pinches past it.
                                            val vGeometry = splashVideoLiveGeometry(previewAreaW, previewAreaH, cover.width, cover.height, cfg.ratio, cfg.scale, cfg.offsetX, cfg.offsetY, vCanvas)
                                            var smallFirstFrame by remember(cfg.file) { mutableStateOf(false) }
                                            Box(
                                                Modifier.size(vGeometry.boxW, vGeometry.boxH).clip(RoundedCornerShape(18.dp)).background(splashCanvasColor(cfg.bgColor), RoundedCornerShape(18.dp)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (entryStage >= 3) AndroidView(
                                                    factory = { ctx ->
                                                        TextureView(ctx).apply {
                                                            splashSmallPreviewPlayer.attach(
                                                                view = this,
                                                                path = previewFile?.absolutePath.orEmpty(),
                                                                sound = false,
                                                                onVideoSize = { _, _ -> },
                                                                onFirstFrame = { smallFirstFrame = true },
                                                                onError = {},
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier.splashVideoLiveModifier(vGeometry, density.density),
                                                    onRelease = { splashSmallPreviewPlayer.releaseAsync() },
                                                )
                                                // Black-flash fix: the cover stays above the
                                                // TextureView until its first frame renders -
                                                // the bare surface is black while preparing.
                                                if (!smallFirstFrame) SplashAdaptiveImage(cover, cfg.scale, cfg.bgColor, Modifier.fillMaxSize(), ratio = cfg.ratio, offsetX = cfg.offsetX, offsetY = cfg.offsetY, canvasAspect = vCanvas)
                                            }
                                        }
                                    }
                                }
                            }
                            SplashPreviewFloatButtons(
                                durationSec = cfg.durationSec, busy = busy, textVisible = cfg.textVisible,
                                onDuration = { durationOpen = true },
                                onPickImage = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                onPickVideo = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                                onToggleText = {
                                    val nowVisible = !cfg.textVisible
                                    cfg = cfg.copy(textVisible = nowVisible)
                                    Toast.makeText(context, tr(if (nowVisible) R.string.splash_text_show else R.string.splash_text_hide), Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.align(Alignment.CenterEnd),
                            )
                        }
                    }
                    }
                }
                Spacer(Modifier.height(10.dp))
                // The text's own strip, exactly as playback shows it under the picture (2.4.3).
                Box(
                    Modifier.fillMaxWidth().let {
                        when {
                            cfg.textStripDp > 0 -> it.height(cfg.textStripDp.dp)
                            // Stage-0 shell reserves the strip's final height
                            // (one text line + its 18dp vertical padding) so
                            // filling the text at stage 1 shifts nothing.
                            entryStage == 0 -> it.height(((if (cfg.text.isBlank()) 15f else splashTextSizeSp(cfg.textSize)) * 1.3f + 36f).dp)
                            else -> it
                        }
                    }
                        .background(Color.White, RoundedCornerShape(14.dp)).padding(horizontal = 20.dp, vertical = if (cfg.textStripDp > 0) 0.dp else 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (entryStage == 0) {
                        // Shell only; the strip text fills in at stage 1.
                    } else if (cfg.text.isBlank()) {
                        ThemeText(tr(R.string.splash_text), color = Color.Gray, fontSize = 15.sp, textAlign = TextAlign.Center, backgroundForOutline = Color.White)
                    } else {
                        // 2.4.8.1: exactly the playback rendering (RevealText at rest) - serif, spaced,
                        // slate; dimmed while the Tt button has the custom text hidden.
                        RevealText(cfg.text, 1f, Color(0xFF334155).copy(alpha = if (cfg.textVisible) 1f else .35f), cfg.textSize, fontFamily = textFace, fontWeight = if (textWeight == FontWeight.Bold) FontWeight.Bold else FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            if (entryStage >= 2) {
            item(key = "splash-controls-text") {
                // 2.6.5.5: 下方文字 + 文字大小 / 字体 / 文字区高度 sit directly under the preview strip, before 打开应用时播放.
                // 2.5.1.8: 输入值走主题墨色; 在浅页面底上看不见时才换自选描边色 (等价细描边), 不写死深色。
                val splashFieldInk = themeFieldTextColor(CangxiaInk, CangxiaBackground, CangxiaPalettes.current.outlineColor)
                OutlinedTextField(
                    value = cfg.text, onValueChange = { cfg = cfg.copy(text = it.replace('\n', ' ').take(SplashConfig.MAX_TEXT)) },
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = splashFieldInk, unfocusedTextColor = splashFieldInk, cursorColor = splashFieldInk),
                    label = { ThemeText(tr(R.string.splash_text), backgroundForOutline = CangxiaBackground) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    trailingIcon = { if (cfg.text.isNotEmpty()) TextButton(onClick = { cfg = cfg.copy(text = "") }) { ThemeText(tr(R.string.splash_text_clear), backgroundForOutline = CangxiaBackground) } },
                )
                if (cfg.text.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThemeText(tr(R.string.splash_text_size), modifier = Modifier.weight(1f), backgroundForOutline = CangxiaBackground)
                        for ((sizeStyle, sizeLabel) in listOf(
                            SplashConfig.TEXT_SIZE_SMALL to tr(R.string.splash_text_size_small),
                            SplashConfig.TEXT_SIZE_MEDIUM to tr(R.string.splash_text_size_medium),
                            SplashConfig.TEXT_SIZE_LARGE to tr(R.string.splash_text_size_large),
                        )) {
                            TextButton(onClick = { cfg = cfg.copy(textSize = sizeStyle) }) {
                                ThemeText(
                                    sizeLabel,
                                    fontWeight = if (splashNormalizeTextSize(cfg.textSize) == sizeStyle) FontWeight.Bold else FontWeight.Normal,
                                backgroundForOutline = CangxiaBackground,)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThemeText(tr(R.string.splash_font), modifier = Modifier.weight(1f), backgroundForOutline = CangxiaBackground)
                        TextButton(onClick = { fontPickerOpen = true }) { ThemeText(splashFontLabel(cfg.fontFamily), backgroundForOutline = CangxiaBackground) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThemeText(
                            tr(
                                R.string.splash_text_height,
                                if (cfg.textStripDp > 0) "${cfg.textStripDp}dp" else tr(R.string.splash_text_height_auto),
                            ),
                            modifier = Modifier.weight(1f),
                        backgroundForOutline = CangxiaBackground,)
                        if (cfg.textStripDp > 0) TextButton(onClick = { cfg = cfg.copy(textStripDp = 0) }) {
                            ThemeText(tr(R.string.splash_text_height_auto), backgroundForOutline = CangxiaBackground)
                        }
                    }
                    Slider(
                        value = (if (cfg.textStripDp > 0) cfg.textStripDp else 72).toFloat(),
                        valueRange = SplashConfig.TEXT_STRIP_MIN.toFloat()..SplashConfig.TEXT_STRIP_MAX.toFloat(),
                        onValueChange = { cfg = cfg.copy(textStripDp = it.toInt().coerceIn(SplashConfig.TEXT_STRIP_MIN, SplashConfig.TEXT_STRIP_MAX)) },
                    )
                    ThemeText(tr(R.string.splash_text_height_hint), fontSize = 12.sp, color = Color.Gray, backgroundForOutline = CangxiaBackground)
                }
                Spacer(Modifier.height(12.dp))
            }
            item(key = "splash-controls-enable") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(tr(R.string.splash_enable), modifier = Modifier.weight(1f), backgroundForOutline = CangxiaBackground)
                    Switch(checked = cfg.enabled, onCheckedChange = { cfg = cfg.copy(enabled = it) }, enabled = cfg.file.isNotEmpty())
                }
                // 2.6.5.8: 从后台返回时播放, right under 打开应用时播放.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(tr(R.string.splash_play_on_return), modifier = Modifier.weight(1f), backgroundForOutline = CangxiaBackground)
                    Switch(checked = cfg.playOnReturn, onCheckedChange = { cfg = cfg.copy(playOnReturn = it) }, enabled = cfg.enabled && cfg.file.isNotEmpty())
                }
                ThemeText(tr(R.string.splash_hint), fontSize = 12.sp, color = Color.Gray, backgroundForOutline = CangxiaBackground)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }, enabled = !busy) {
                    ThemeText(tr(if (busy) R.string.loading else if (cfg.file.isEmpty()) R.string.splash_pick else R.string.splash_replace), backgroundForOutline = CangxiaBackground)
                }
                if (cfg.file.isNotEmpty()) ThemeText(tr(if (cfg.type == "video") R.string.splash_is_video else R.string.splash_is_image), fontSize = 12.sp, backgroundForOutline = CangxiaBackground)
                if (cfg.type == "video" && cfg.file.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(tr(R.string.splash_sound), modifier = Modifier.weight(1f), backgroundForOutline = CangxiaBackground)
                    Switch(checked = cfg.sound, onCheckedChange = { cfg = cfg.copy(sound = it) })
                }
                Spacer(Modifier.height(8.dp))
            }
            item(key = "splash-controls-duration") {
                ThemeText(tr(R.string.splash_duration, cfg.durationSec), backgroundForOutline = CangxiaBackground)
                Slider(
                    value = cfg.durationSec.toFloat(), valueRange = SplashConfig.MIN_SEC.toFloat()..SplashConfig.MAX_SEC.toFloat(),
                    steps = SplashConfig.MAX_SEC - SplashConfig.MIN_SEC - 1,
                    onValueChange = { cfg = cfg.copy(durationSec = it.toInt().coerceIn(SplashConfig.MIN_SEC, SplashConfig.MAX_SEC)) },
                )
            }
            item(key = "splash-controls-scale-bg") {
                // 2.5.6.4 (video path only): the scale readout, the crop button and the canvas
                // colour are the very fields fullscreen playback applies to a video (cover and
                // live frame alike), so a video shows this block too once a file is picked -
                // the image path keeps its long-standing always-visible block unchanged.
                if (cfg.type == "image" || cfg.file.isNotEmpty()) {
                    ThemeText(tr(R.string.splash_scale, (cfg.scale * 100).toInt()), backgroundForOutline = CangxiaBackground)
                    OutlinedButton(onClick = { cropOpen = true }, enabled = splashCropMayOpen(cfg.file.isNotEmpty(), previewPicture != null)) {
                        ThemeText(tr(R.string.splash_crop), backgroundForOutline = CangxiaBackground)
                    }
                    ThemeText(tr(R.string.splash_crop_hint), fontSize = 12.sp, color = Color.Gray, backgroundForOutline = CangxiaBackground)
                    Spacer(Modifier.height(12.dp))
                    ThemeText(tr(R.string.splash_bg), backgroundForOutline = CangxiaBackground)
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
                    CustomFontColor(currentColorHex = cfg.bgColor, onColor = { cfg = cfg.copy(bgColor = it) }, ground = CangxiaBackground)
                    ThemeText(tr(R.string.splash_bg_hint), fontSize = 12.sp, color = Color.Gray, backgroundForOutline = CangxiaBackground)
                }
            }
            item(key = "splash-controls-preview") {
                if (cfg.file.isNotEmpty()) TextButton(onClick = { previewing = true }) { ThemeText(tr(R.string.splash_preview), backgroundForOutline = CangxiaBackground) }
            }
            }
            }
        }
    }
}
