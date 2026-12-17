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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zilo1002.cangxia.R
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
) {
    fun encode(): String = JSONObject().put("enabled", enabled).put("type", type).put("file", file).put("sound", sound)
        .put("duration", durationSec).put("text", text).toString()

    companion object {
        const val MIN_SEC = 1
        const val MAX_SEC = 10
        const val MAX_TEXT = 40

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

/** The text under the picture, revealed character by character ([progress] 0..1), each one fading and rising in. */
@Composable
fun RevealText(text: String, progress: Float, color: Color) {
    Row {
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

/** The opening animation over everything; [onFinish] when its time is up or on a tap. */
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
    Box(
        Modifier.fillMaxSize().alpha(fade.value).background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
        contentAlignment = Alignment.Center,
    ) {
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
        } else picture?.let { Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        if (cfg.text.isNotBlank()) Box(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp).background(Color(0x55000000), RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 8.dp),
        ) { RevealText(cfg.text, reveal.value, Color.White) }
        Text(
            tr(R.string.splash_skip), color = Color.White, fontSize = 13.sp,
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp)
                .background(Color(0x66000000), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

/** Settings for the opening animation (drawer → 开屏动画). */
@Composable
fun SplashSettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cfg by remember { mutableStateOf(SplashStore.load(context)) }
    var previewing by remember { mutableStateOf(false) }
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
    if (previewing && cfg.file.isNotEmpty()) {
        Dialog(onDismissRequest = { previewing = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            SplashOverlay(cfg) { previewing = false }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr(R.string.splash_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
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
                OutlinedTextField(
                    value = cfg.text, onValueChange = { cfg = cfg.copy(text = it.replace('\n', ' ').take(SplashConfig.MAX_TEXT)) },
                    label = { Text(tr(R.string.splash_text)) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    trailingIcon = { if (cfg.text.isNotEmpty()) TextButton(onClick = { cfg = cfg.copy(text = "") }) { Text(tr(R.string.splash_text_clear)) } },
                )
                if (cfg.file.isNotEmpty()) TextButton(onClick = { previewing = true }) { Text(tr(R.string.splash_preview)) }
            }
        },
        confirmButton = { TextButton(onClick = { SplashStore.save(context, cfg); onDismiss() }) { Text(tr(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr(R.string.cancel)) } },
    )
}
