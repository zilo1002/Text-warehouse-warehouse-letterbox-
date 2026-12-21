package com.zilo1002.cangxia.ui.templates

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.ChoiceMarks
import com.zilo1002.cangxia.data.CloudFonts
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.templates.LetterTemplate
import com.zilo1002.cangxia.data.templates.TemplateDoc
import com.zilo1002.cangxia.data.templates.templateLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pictures for templates: decorations and sample pictures from the assets, and the writer's photos. */
object TemplateArt {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /** A picture under assets/templates/art/<name>.webp (decoded once, at most [maxPx] on its long side). */
    fun art(context: Context, name: String, maxPx: Int = 1400): Bitmap? = load("art:$name") {
        context.assets.open("templates/art/$name.webp").use { BitmapFactory.decodeStream(it) }?.let { scaleDown(it, maxPx) }
    }

    /** A photo from the letter's media folder. 2.4.0: a video file gives its first frame (收集册 video covers).
     *  2.4.1: the decode size is part of the cache key, so a small editor decode never serves a blurry export. */
    fun photo(context: Context, path: String, maxPx: Int = 1400): Bitmap? = load("photo:$path@$maxPx") {
        val f = MediaFiles.file(context, path).takeIf { it.isFile } ?: return@load null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) {
            // Not a still picture: take the video's first frame as its cover.
            val retriever = android.media.MediaMetadataRetriever()
            try {
                retriever.setDataSource(f.path)
                val frame = if (android.os.Build.VERSION.SDK_INT >= 27) {
                    retriever.getScaledFrameAtTime(0, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC, maxPx, maxPx)
                } else {
                    retriever.getFrameAtTime(0, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }
                frame?.let { scaleDown(it, maxPx) }
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        } else {
            var sample = 1
            while (maxOf(opts.outWidth, opts.outHeight) / sample > maxPx * 2) sample *= 2
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })?.let { scaleDown(it, maxPx) }
        }
    }

    private inline fun load(key: String, block: () -> Bitmap?): Bitmap? {
        cache.get(key)?.let { return it }
        return runCatching(block).getOrNull()?.also { cache.put(key, it) }
    }

    private fun scaleDown(b: Bitmap, maxPx: Int): Bitmap {
        val long = maxOf(b.width, b.height)
        if (long <= maxPx) return b
        val k = maxPx.toFloat() / long
        return Bitmap.createScaledBitmap(b, (b.width * k).toInt().coerceAtLeast(1), (b.height * k).toInt().coerceAtLeast(1), true)
    }

    /** Decorations each template draws (decoded with the template). */
    fun decorFor(id: String): List<String> = when (id) {
        "01" -> listOf("basket")
        "10" -> listOf("mag_open")
        "11" -> listOf("gallery")
        "12" -> listOf("plum")
        "18" -> listOf("dream")
        else -> emptyList()
    }
}

/** The letter's photos in reading order: photos placed in the text first, then the others. */
fun templatePhotoPaths(body: String, attachments: List<Attachment>, includeVideo: Boolean = false): List<String> {
    // 2.3.2: 相框 pictures are drawn in the free space, not in the template's own picture places.
    // 2.4.0: 收集册 pages may hold a video; its first frame is the cover, so its path joins the list there.
    val framed = com.zilo1002.cangxia.data.templates.frameAnchors(body)
    val kinds = if (includeVideo) setOf("photo", "video", "gif") else setOf("photo", "gif")
    val photos = attachments.filter { com.zilo1002.cangxia.data.MediaKinds.effectiveKind(it.kind, it.path) in kinds && (framed.isEmpty() || InlineMediaAnchors.anchorIdFromExtra(it.extra) !in framed) }
    val byAnchor = photos.mapNotNull { a -> InlineMediaAnchors.anchorIdFromExtra(a.extra)?.let { it to a } }.toMap()
    val inText = InlineMediaAnchors.parse(body).mapNotNull { seg -> seg.anchorId?.let { byAnchor[it] } }
    return (inText + (photos - inText.toSet())).map { it.path }
}

/** 2.2.4: each photo's media anchor → its file, so image fields and 收集册 pages find their own picture. */
fun templatePhotoAnchors(attachments: List<Attachment>): Map<String, String> =
    // 2.4.0: videos included so 收集册 pages find their cover/playable file by anchor.
    attachments.filter { com.zilo1002.cangxia.data.MediaKinds.effectiveKind(it.kind, it.path) in setOf("photo", "video", "gif") }.mapNotNull { a -> InlineMediaAnchors.anchorIdFromExtra(a.extra)?.let { it to a.path } }.toMap()

/** Where the n-th checklist mark (○ ◉ ☐ ☑ at a line start) sits in [body], for ticking it in the reader. */
fun nthChoiceMarkOffset(body: String, n: Int): Int? {
    var count = 0
    var lineStart = 0
    while (lineStart <= body.length) {
        val end = body.indexOf('\n', lineStart).let { if (it < 0) body.length else it }
        var i = lineStart
        while (i < end && body[i].isWhitespace()) i++
        if (i < end && (ChoiceMarks.isBox(body[i]) || ChoiceMarks.isRadio(body[i]))) {
            if (count == n) return i
            count++
        }
        lineStart = end + 1
    }
    return null
}

/**
 * Draws [input] across the available width (the 340 dp design scaled to fit), as tall as its content.
 * A tap on a checklist item calls [onTapItem] with the item's index among the marked lines.
 */
@Composable
fun TemplateCanvas(input: TplInput, modifier: Modifier = Modifier, onTapItem: ((Int) -> Unit)? = null) {
    val renderer = TemplateRenderers.get(input.template.id) ?: return
    TplFonts.init(LocalContext.current)
    val ready by CloudFonts.ready.collectAsState()
    LaunchedEffect(Unit) { TplFonts.request() }
    val fontsKey = TplFonts.readyKey() + ready.size
    val config = LocalConfiguration.current
    val measured = remember(input, fontsKey, config.locales) {
        val p = TplPainter(null, 1f)
        val h = renderer.draw(p, input)
        h to p.taps.toList()
    }
    val (heightDp, taps) = measured
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val s = widthPx / 340f
        val heightPx = heightDp * s
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(with(density) { heightPx.toDp() })
                .then(
                    if (onTapItem == null || taps.isEmpty()) Modifier else Modifier.pointerInput(taps, s) {
                        detectTapGestures { pos ->
                            val x = pos.x / s; val y = pos.y / s
                            taps.firstOrNull { it.first.contains(x, y) }?.let { onTapItem(it.second) }
                        }
                    },
                ),
        ) {
            drawIntoCanvas { c ->
                val p = TplPainter(c.nativeCanvas, s)
                p.pageH = heightDp
                p.lightInk = input.lightInk
                renderer.draw(p, input)
            }
        }
    }
}

/** Loads a template's pictures off the main thread and builds its input; null until ready. */
@Composable
fun rememberTemplateInput(
    template: LetterTemplate,
    doc: TemplateDoc,
    drawBackground: Boolean,
    sample: Boolean,
    /** Sample pictures (asset names) instead of the letter's photo files. */
    artPhotos: Boolean,
    /** 25 月度回顾: the month's numbers. */
    month: com.zilo1002.cangxia.data.templates.MonthStats? = null,
    /** 2.2.5: the writer's font (null = the template's own). */
    fontOverride: android.graphics.Typeface? = null,
    /** 2.2.5 竖排信笺: which side the columns sit on. */
    verticalSide: String? = null,
    /** 2.2.9: dark text drawn light on the writer's dark background. */
    lightInk: Boolean = false,
    /** 2.3.2 模板颜色: the letter's ParaStyle (its template colours). */
    colors: com.zilo1002.cangxia.data.ParaStyle? = null,
): TplInput? {
    val context = LocalContext.current
    val lang = templateLanguage(LocalConfiguration.current.locales[0])
    val pictures by produceState<Triple<List<Bitmap?>, Map<String, Bitmap?>, List<Bitmap?>>?>(null, template.id, doc.photos, doc.frames, artPhotos) {
        value = withContext(Dispatchers.IO) {
            val photos = doc.photos.map { if (artPhotos) TemplateArt.art(context, it) else TemplateArt.photo(context, it) }
            val decor = TemplateArt.decorFor(template.id).associateWith { TemplateArt.art(context, it) }
            Triple(photos, decor, doc.frames.map { TemplateArt.photo(context, it) })
        }
    }
    val loaded = pictures ?: return null
    return remember(template, doc, drawBackground, sample, loaded, lang, month, fontOverride, verticalSide, lightInk, colors) {
        TplInput(
            template = template, doc = doc, lang = lang,
            photo = { i -> loaded.first.getOrNull(i) },
            art = { name -> loaded.second[name] },
            drawBackground = drawBackground, sample = sample, month = month,
            fontOverride = fontOverride, verticalSide = verticalSide, lightInk = lightInk,
            inkColor = templateColor(colors?.tplInk), accentColor = templateColor(colors?.tplAccent), lineColor = templateColor(colors?.tplLine),
            framePhotos = loaded.third,
        )
    }
}

/** A template drawn with its own example content (market thumbnails and details). */
@Composable
fun TemplateSampleCanvas(template: LetterTemplate, modifier: Modifier = Modifier) {
    val lang = templateLanguage(LocalConfiguration.current.locales[0])
    val sample = template.sample(lang)
    val doc = remember(template, lang) { TemplateDoc.parse(template, sample.title, sample.body, sample.art, sample.date) }
    val input = rememberTemplateInput(template, doc, drawBackground = true, sample = true, artPhotos = true) ?: return
    TemplateCanvas(input, modifier)
}

/** A saved letter drawn with its template in the reader; ticking a checklist item calls [onToggleChoice] with its body offset. */
@Composable
fun TemplateLetter(
    template: LetterTemplate,
    note: Note,
    attachments: List<Attachment>,
    modifier: Modifier = Modifier,
    onToggleChoice: ((Int) -> Unit)? = null,
    /** 25 月度回顾: the month's numbers, read from the letters on this device. */
    month: com.zilo1002.cangxia.data.templates.MonthStats? = null,
    /** 2.2.9: the letter's own background is dark (the reader's text turned light): draw dark text light. */
    lightInk: Boolean = false,
) {
    val photos = remember(note.body, attachments) { templatePhotoPaths(note.body, attachments, includeVideo = template.id == com.zilo1002.cangxia.data.templates.COLLECTION_TEMPLATE) }
    val tags = remember(note.tags) { note.tags.split(',').map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() } }
    val anchors = remember(attachments) { templatePhotoAnchors(attachments) }
    val doc = remember(template, note.title, note.body, photos, note.createdAt, tags, note.mood, anchors) {
        TemplateDoc.parse(template, note.title, note.body, photos, note.createdAt, tags, note.mood, anchors)
    }
    // 2.2.5: the font picked while editing shows here too (read off the main thread; the template's fonts until then).
    val context = LocalContext.current
    val fontKey = template.fontOverride(note.fontFamily)
    val cloudReady by CloudFonts.ready.collectAsState()
    val face by produceState<android.graphics.Typeface?>(null, fontKey, cloudReady.size) {
        value = fontKey?.let { key -> withContext(Dispatchers.IO) { com.zilo1002.cangxia.ui.editor.features.androidTypefaceFor(context, key) } }
    }
    val para = remember(note.paraStyle) { com.zilo1002.cangxia.data.ParaStyle.parse(note.paraStyle) }
    val input = rememberTemplateInput(
        template, doc, drawBackground = note.backgroundKey == template.background, sample = false, artPhotos = false, month = month,
        fontOverride = face, verticalSide = para.verticalSide, lightInk = lightInk && note.backgroundKey != template.background,
        colors = para,
    ) ?: return
    TemplateCanvas(input, modifier, onTapItem = onToggleChoice?.let { toggle -> { i -> nthChoiceMarkOffset(note.body, i)?.let(toggle) } })
}

/** 2.3.2 模板颜色: "RRGGBB" → ARGB, or null for the template's own colour. */
fun templateColor(hex: String?): Int? =
    hex?.let { h -> runCatching { android.graphics.Color.parseColor("#" + h.removePrefix("#")) }.getOrNull() }
