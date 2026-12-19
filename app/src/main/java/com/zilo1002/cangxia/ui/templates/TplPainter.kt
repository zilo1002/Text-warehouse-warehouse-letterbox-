package com.zilo1002.cangxia.ui.templates

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * 2.2.0 模板市集: draws a template the way the template drawings (scripts/art2.py, art3.py) do, in their units.
 * Every coordinate and size is in dp of the 340 dp wide design; [s] turns dp into pixels. Text positions follow
 * PIL's anchors: x by l / m / r, y by a (top of the ascender), m (middle) or s (baseline).
 *
 * With [canvas] null nothing is drawn: the same code then only measures (how tall the letter is, where
 * the tappable items are).
 */
class TplPainter(val canvas: Canvas?, val s: Float, val width: Float = 340f) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    private val path = Path()
    private val rect = RectF()

    /** The page height found by the measuring pass (backgrounds fill it); 600 dp until measured. */
    var pageH: Float = 600f

    /**
     * 2.2.6 PDF 分页: with a record set, every text line, picture and small shape notes where it sits (in dp), so the
     * PDF can break pages only between them (see TemplatePagination).
     */
    var record: TplLayoutRecord? = null

    /**
     * 2.2.6 PDF 分页: draw only the template's background and frame (paper, textures, page-tall frames and cards) —
     * no text, pictures, seals or small decorations. Continuation pages take their top / bottom edge from it.
     */
    var chromeOnly: Boolean = false

    /** 2.2.6: a shape taller than this (dp) is the page's frame / card, not content (it may run across pages). */
    var keepMax: Float = 360f

    /** 2.4.4 PDF 分页: dp 范围本页条带要画的内容（默认整篇）。收集册据此跳过条带外的卡片，不再每页重画整册。 */
    var visibleTop: Float = Float.NEGATIVE_INFINITY
    var visibleBottom: Float = Float.POSITIVE_INFINITY

    /** 2.4.4: PDF 作业画到一半的停止检查（定期调用），作业被停时立刻中断，不必等整页画完。 */
    var tick: (() -> Unit)? = null
    private var tickCount = 0

    private var backgroundDepth = 0
    private var columnDepth = 0
    private var decorDepth = 0

    /**
     * 2.2.6: runs [block] as decoration (an illustration fading into the page): drawn with the content, left out of
     * the page edges, and never keeping a PDF page from breaking under it.
     */
    inline fun asDecoration(block: () -> Unit) { beginDecoration(); try { block() } finally { endDecoration() } }
    fun beginDecoration() { decorDepth++ }
    fun endDecoration() { decorDepth-- }

    /** 2.2.6: runs [block] as page background (e.g. a notebook's printed lines): drawn on every page, never content. */
    inline fun asBackground(block: () -> Unit) { beginBackground(); try { block() } finally { endBackground() } }
    fun beginBackground() { backgroundDepth++ }
    fun endBackground() { backgroundDepth-- }

    /** Whether a shape over [t]..[b] (dp) is drawn now; small shapes are content (recorded, hidden in chrome). */
    private fun shape(t: Float, b: Float): Boolean {
        if (backgroundDepth > 0) return true
        if (decorDepth > 0) return !chromeOnly
        val big = (b - t) > keepMax
        if (!big) record?.keep(t, b)
        return !chromeOnly || big
    }

    /**
     * 2.2.5: the font the writer picked for the letter. Every text is drawn in it (at the drawing's weight) except
     * the display lettering (Instrument Serif); null = the template's own fonts.
     */
    var fontOverride: android.graphics.Typeface? = null
        set(value) { if (field !== value) weighted.clear(); field = value }
    private val weighted = HashMap<Int, android.graphics.Typeface>()

    private fun overrideFace(font: Font): android.graphics.Typeface? {
        val base = fontOverride ?: return null
        if (font.family == TplFonts.Family.INSTRUMENT) return null
        return weighted.getOrPut(font.weight) {
            if (android.os.Build.VERSION.SDK_INT >= 28) android.graphics.Typeface.create(base, font.weight.coerceIn(1, 1000), false)
            else android.graphics.Typeface.create(base, if (font.weight >= 600) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        }
    }

    /** Tappable places found while drawing, in dp: (box, index of the checklist item). */
    val taps = ArrayList<Pair<RectF, Int>>()

    data class Font(val family: TplFonts.Family, val size: Float, val weight: Int = 400)

    fun serif(size: Float, weight: Int = 400) = Font(TplFonts.Family.SERIF, size, weight)
    fun sans(size: Float, weight: Int = 400) = Font(TplFonts.Family.SANS, size, weight)
    fun instrument(size: Float) = Font(TplFonts.Family.INSTRUMENT, size)
    fun inter(size: Float, weight: Int = 400) = Font(TplFonts.Family.INTER, size, weight)
    fun mono(size: Float, bold: Boolean = false) = Font(TplFonts.Family.MONO, size, if (bold) 700 else 400)

    /** 2.2.9: on a dark background of the writer's own, dark text is drawn in a light ink ([lightened]). */
    var lightInk: Boolean = false

    /** 2.3.2 相框: when set, the vertical bands (dp) of the content's text and pictures, to find free space. */
    var bands: MutableList<FloatArray>? = null

    /** 2.3.2 模板颜色: the writer's text / accent / line colours (null = the template's own). */
    var inkOverride: Int? = null
    var accentOverride: Int? = null
    var lineOverride: Int? = null

    /** A text colour after the writer's choices: neutral dark text → [inkOverride], coloured text → [accentOverride]. */
    private fun textColor(color: Int): Int {
        if (inkOverride == null && accentOverride == null) return if (lightInk) lightened(color) else color
        val kind = colorKind(color)
        accentOverride?.let { if (kind == KIND_ACCENT) return withAlpha(it, Color.alpha(color)) }
        inkOverride?.let { ink ->
            if (kind == KIND_INK) return withAlpha(ink, Color.alpha(color))
            if (kind == KIND_SOFT) return withAlpha(ink, (Color.alpha(color) * .62f).toInt())
        }
        return if (lightInk) lightened(color) else color
    }

    /** A rule / border colour after the writer's line colour (decorations keep their own). */
    private fun strokeColor(color: Int): Int =
        lineOverride?.takeIf { decorDepth == 0 && colorKind(color) != KIND_LIGHT }?.let { withAlpha(it, Color.alpha(color)) } ?: color

    private fun use(font: Font, color: Int): Paint = textPaint.apply {
        typeface = overrideFace(font) ?: TplFonts.get(font.family, font.weight)
        textSize = font.size * s
        this.color = textColor(color)
        letterSpacing = 0f
    }

    fun textWidth(str: String, font: Font): Float = use(font, Color.BLACK).measureText(str) / s

    /** Line box height of [font] (ascent + descent) in dp. */
    fun lineHeight(font: Font): Float { val fm = use(font, Color.BLACK).fontMetrics; return (fm.descent - fm.ascent) / s }

    /** PIL-style text: [anchor] two letters, x (l, m, r) then y (a, m, s, d). Returns the drawn width in dp. */
    fun text(x: Float, y: Float, str: String, font: Font, color: Int, anchor: String = "la", spacing: Float = 0f): Float {
        if (str.isEmpty()) return 0f
        val t = tick
        if (t != null && (++tickCount and 255) == 0) t.invoke()
        val p = use(font, color)
        if (spacing != 0f) p.letterSpacing = spacing / font.size
        val w = p.measureText(str)
        val fm = p.fontMetrics
        val px = x * s - when (anchor[0]) { 'm' -> w / 2; 'r' -> w; else -> 0f }
        val baseline = y * s - when (anchor.getOrElse(1) { 'a' }) {
            'a' -> fm.ascent
            'm' -> (fm.ascent + fm.descent) / 2
            'd' -> fm.descent
            else -> 0f
        }
        if (backgroundDepth == 0) record?.line((baseline + fm.ascent) / s, (baseline + fm.descent) / s, str, columnDepth > 0)
        if (backgroundDepth == 0 && decorDepth == 0 && !str.all { it == TplFrames.SPACER }) bands?.add(floatArrayOf((baseline + fm.ascent) / s, (baseline + fm.descent) / s))
        if (!chromeOnly || backgroundDepth > 0) canvas?.drawText(str, px, baseline, p)
        return w / s
    }

    /** One character per row, top to bottom (竖排), centred on [x]; returns the y after the last character. */
    fun vtext(x: Float, y: Float, str: String, font: Font, color: Int, lh: Float = 1.15f): Float {
        var yy = y
        columnDepth++
        try {
            for (ch in str) { text(x, yy, ch.toString(), font, color, "ma"); yy += font.size * lh }
        } finally { columnDepth-- }
        // 2.2.6: a 竖排 column is one unit — a page may break before or after it, never through it.
        if (str.isNotEmpty() && backgroundDepth == 0) record?.keep(y, yy)
        return yy
    }

    /** PIL's wrap(): breaks between characters, never before closing punctuation; '\n' starts a new line. */
    fun wrap(str: String, font: Font, maxW: Float): List<String> {
        val p = use(font, Color.BLACK)
        // 2.4.4: 同一段文字在测量、记录和每一页绘制时都要换行，逐字测量重复几百遍（大册子导出的大头）。
        // 结果只取决于文字、字体、字号、行宽和缩放，按这些缓存；自定义字体按其 Typeface 身份区分。
        val faceKey = fontOverride?.let { System.identityHashCode(it) } ?: (p.typeface?.hashCode() ?: 0)
        val wrapKey = WrapKey(str, font.family, font.size, font.weight, maxW, s, faceKey)
        synchronized(wrapCache) { wrapCache[wrapKey]?.let { return ArrayList(it) } }
        val lines = ArrayList<String>()
        val cur = StringBuilder()
        for (ch in str) {
            if (ch == '\n') { lines += cur.toString(); cur.clear(); continue }
            if (cur.isNotEmpty() && p.measureText(cur.toString() + ch) / s > maxW && ch !in NO_BREAK_BEFORE) {
                // 2.2.0: Latin words move to the next line whole (CJK still breaks between any two characters).
                val space = cur.lastIndexOf(" ")
                val tail = if (space > 0) cur.substring(space + 1) else ""
                when {
                    ch == ' ' -> { lines += cur.toString(); cur.clear() }
                    isWordChar(ch) && space > 0 && tail.all(::isWordChar) -> {
                        lines += cur.substring(0, space); cur.clear(); cur.append(tail).append(ch)
                    }
                    else -> { lines += cur.toString(); cur.clear(); cur.append(ch) }
                }
            } else cur.append(ch)
        }
        if (cur.isNotEmpty()) lines += cur.toString()
        synchronized(wrapCache) { wrapCache[wrapKey] = ArrayList(lines) }
        return lines
    }

    /** PIL's para(): wrapped text, line pitch size × [lh]; returns the y below the last line. */
    fun para(x: Float, y: Float, str: String, font: Font, color: Int, maxW: Float, lh: Float = 1.6f, anchor: Char = 'l'): Float {
        var yy = y
        for (line in wrap(str, font, maxW)) {
            val lx = when (anchor) { 'm' -> x + maxW / 2; 'r' -> x + maxW; else -> x }
            text(lx, yy, line, font, color, "${anchor}a")
            yy += font.size * lh
        }
        return yy
    }

    fun line(x0: Float, y0: Float, x1: Float, y1: Float, color: Int, w: Float = 1f) {
        // A rule is kept whole (a page never breaks on it): its band is a little taller than the stroke.
        if (!shape(minOf(y0, y1) - w / 2 - 1f, maxOf(y0, y1) + w / 2 + 1f)) return
        val c = canvas ?: return
        paint.reset(); paint.isAntiAlias = true; paint.color = strokeColor(color); paint.strokeWidth = w * s; paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.BUTT
        c.drawLine(x0 * s, y0 * s, x1 * s, y1 * s, paint)
    }

    fun hline(x0: Float, x1: Float, y: Float, color: Int, w: Float = 1f) = line(x0, y, x1, y, color, w)

    fun dashed(x0: Float, x1: Float, y: Float, color: Int, dash: Float = 6f, gap: Float = 4f, w: Float = 1f) {
        var x = x0
        while (x < x1) { line(x, y, minOf(x + dash, x1), y, color, w); x += dash + gap }
    }

    fun rect(l: Float, t: Float, r: Float, b: Float, fill: Int? = null, stroke: Int? = null, strokeW: Float = 1f, radius: Float = 0f) {
        if (!shape(t - strokeW, b + strokeW)) return
        val c = canvas ?: return
        rect.set(l * s, t * s, r * s, b * s)
        paint.reset(); paint.isAntiAlias = true
        if (fill != null) { paint.style = Paint.Style.FILL; paint.color = fill; c.drawRoundRect(rect, radius * s, radius * s, paint) }
        if (stroke != null) {
            paint.style = Paint.Style.STROKE; paint.color = strokeColor(stroke); paint.strokeWidth = strokeW * s
            val inset = strokeW * s / 2
            rect.inset(inset, inset)
            c.drawRoundRect(rect, max(0f, radius * s - inset), max(0f, radius * s - inset), paint)
        }
    }

    fun oval(l: Float, t: Float, r: Float, b: Float, fill: Int? = null, stroke: Int? = null, strokeW: Float = 1f) {
        if (!shape(t - strokeW, b + strokeW)) return
        val c = canvas ?: return
        rect.set(l * s, t * s, r * s, b * s)
        paint.reset(); paint.isAntiAlias = true
        if (fill != null) { paint.style = Paint.Style.FILL; paint.color = fill; c.drawOval(rect, paint) }
        if (stroke != null) {
            paint.style = Paint.Style.STROKE; paint.color = strokeColor(stroke); paint.strokeWidth = strokeW * s
            rect.inset(strokeW * s / 2, strokeW * s / 2); c.drawOval(rect, paint)
        }
    }

    fun circle(cx: Float, cy: Float, r: Float, fill: Int? = null, stroke: Int? = null, strokeW: Float = 1f) =
        oval(cx - r, cy - r, cx + r, cy + r, fill, stroke, strokeW)

    fun polygon(points: List<Pair<Float, Float>>, fill: Int? = null, stroke: Int? = null, strokeW: Float = 1f) {
        if (points.isNotEmpty() && !shape(points.minOf { it.second } - strokeW, points.maxOf { it.second } + strokeW)) return
        val c = canvas ?: return
        path.reset()
        points.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x * s, y * s) else path.lineTo(x * s, y * s) }
        path.close()
        paint.reset(); paint.isAntiAlias = true
        if (fill != null) { paint.style = Paint.Style.FILL; paint.color = fill; c.drawPath(path, paint) }
        if (stroke != null) { paint.style = Paint.Style.STROKE; paint.color = stroke; paint.strokeWidth = strokeW * s; paint.strokeJoin = Paint.Join.MITER; c.drawPath(path, paint) }
    }

    fun polyline(points: List<Pair<Float, Float>>, color: Int, w: Float, round: Boolean = true) {
        if (points.isNotEmpty() && !shape(points.minOf { it.second } - w, points.maxOf { it.second } + w)) return
        val c = canvas ?: return
        path.reset()
        points.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x * s, y * s) else path.lineTo(x * s, y * s) }
        paint.reset(); paint.isAntiAlias = true; paint.style = Paint.Style.STROKE; paint.color = color; paint.strokeWidth = w * s
        if (round) { paint.strokeJoin = Paint.Join.ROUND; paint.strokeCap = Paint.Cap.ROUND }
        c.drawPath(path, paint)
    }

    /** Five-pointed star as in the drawings (outer radius [r], inner 0.45 r). */
    fun star(cx: Float, cy: Float, r: Float, fill: Int?, stroke: Int? = null, strokeW: Float = 1f) {
        val pts = (0 until 10).map { j ->
            val a = -PI / 2 + j * PI / 5; val rr = if (j % 2 == 0) r else r * 0.45f
            (cx + rr * cos(a)).toFloat() to (cy + rr * sin(a)).toFloat()
        }
        polygon(pts, fill, stroke, strokeW)
    }

    /** Runs [block] with the canvas rotated clockwise by [deg] around (cx, cy) in dp (PIL angles turn the other way). */
    inline fun rotated(cx: Float, cy: Float, deg: Float, block: () -> Unit) {
        val c = canvas
        if (c == null || deg == 0f) { block(); return }
        c.save(); c.rotate(deg, cx * s, cy * s); block(); c.restore()
    }

    /** Runs [block] with everything drawn at [alpha] (0–1). */
    inline fun faded(alpha: Float, block: () -> Unit) {
        val c = canvas
        if (c == null || alpha >= 1f) { block(); return }
        c.saveLayerAlpha(null, (alpha * 255).toInt().coerceIn(0, 255)); block(); c.restore()
    }

    /** Draws [bmp] cropped to fill the box (PIL's cover()), with the crop centred at (cx, cy) of the picture. */
    fun cover(bmp: Bitmap?, l: Float, t: Float, w: Float, h: Float, cx: Float = .5f, cy: Float = .5f, radius: Float = 0f, alpha: Int = 255) {
        if (bmp == null || bmp.width == 0 || bmp.height == 0) return
        // 2.2.6: a picture as tall as the page is its background; any other picture is content, kept whole.
        if (backgroundDepth == 0 && (decorDepth > 0 || h < pageH * .9f)) {
            if (decorDepth == 0) { record?.keep(t, t + h); record?.picture(t, t + h); bands?.add(floatArrayOf(t, t + h)) }
            if (chromeOnly) return
        }
        val c = canvas ?: return
        val sc = max(w * s / bmp.width, h * s / bmp.height)
        val dx = (bmp.width * sc - w * s) * cx
        val dy = (bmp.height * sc - h * s) * cy
        val m = Matrix().apply { setScale(sc, sc); postTranslate(l * s - dx, t * s - dy) }
        paint.reset(); paint.isAntiAlias = true; paint.isFilterBitmap = true; paint.alpha = alpha
        paint.shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(m) }
        rect.set(l * s, t * s, (l + w) * s, (t + h) * s)
        c.drawRoundRect(rect, radius * s, radius * s, paint)
        paint.shader = null
    }

    /** [bmp] scaled to [w] wide (PIL's fit_w), top-left at (l, t); returns its height in dp. */
    fun fitWidth(bmp: Bitmap?, l: Float, t: Float, w: Float): Float {
        if (bmp == null || bmp.width == 0) return 0f
        val h = w * bmp.height / bmp.width
        cover(bmp, l, t, w, h)
        return h
    }

    /** Fades the box from [startFrac] of its height to its bottom into [bg] (PIL's fade()). */
    fun fadeToColor(l: Float, t: Float, w: Float, h: Float, startFrac: Float, bg: Int, endFrac: Float = 1f) {
        val c = canvas ?: return
        val y0 = (t + h * startFrac) * s; val y1 = (t + h * endFrac) * s
        paint.reset()
        paint.shader = LinearGradient(0f, y0, 0f, y1, bg and 0x00FFFFFF, bg or (0xFF shl 24), Shader.TileMode.CLAMP)
        c.drawRect(l * s, y0, (l + w) * s, (t + h) * s, paint)
        paint.shader = null
    }

    /** A soft drop shadow under a box (blur ≈ [blur] dp, moved down [off] dp). */
    fun shadow(l: Float, t: Float, r: Float, b: Float, blur: Float = 6f, off: Float = 4f, alpha: Int = 60, radius: Float = 0f) {
        if (!shape(t - blur, b + blur + off)) return
        val c = canvas ?: return
        val steps = 6
        paint.reset(); paint.isAntiAlias = true; paint.style = Paint.Style.FILL
        for (i in steps downTo 1) {
            val grow = blur * i / steps
            paint.color = Color.argb((alpha / (steps * 0.9f)).toInt().coerceIn(1, 255), 0, 0, 0)
            rect.set((l - grow * .5f) * s, (t - grow * .5f + off) * s, (r + grow * .5f) * s, (b + grow * .5f + off) * s)
            c.drawRoundRect(rect, (radius + grow) * s, (radius + grow) * s, paint)
        }
    }

    /** A strip of semi-transparent tape centred at (cx, cy); [deg] is a PIL angle (counter-clockwise). */
    fun tape(cx: Float, cy: Float, w: Float, h: Float, deg: Float, argb: Int) =
        rotated(cx, cy, -deg) { rect(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, fill = argb) }

    /** art3.ring_stamp: double ring (1.6 dp outside, 0.8 dp inside, 4 dp apart) with 1–2 characters, at 85 %. */
    fun ringStamp(cx: Float, cy: Float, r: Float, label: String, color: Int, deg: Float = -8f) = faded(.85f) {
        rotated(cx, cy, -deg) {
            circle(cx, cy, r, stroke = color, strokeW = 1.6f)
            circle(cx, cy, r - 4f, stroke = color, strokeW = .8f)
            text(cx, cy, label, serif(r * .5f, 600), color, "mm")
        }
    }

    /** art2.seal: filled rounded square with 1–2 characters (or four in two columns, right column first). */
    fun seal(cx: Float, cy: Float, size: Float, color: Int, label: String, deg: Float = 0f) = rotated(cx, cy, -deg) {
        val l = cx - size / 2; val t = cy - size / 2
        rect(l, t, l + size, t + size, fill = color, radius = 3f)
        val ink = Color.argb(235, 255, 250, 240)
        if (label.length <= 2) text(cx, cy, label, sans(size * .42f, 700), ink, "mm")
        else {
            val f = sans(size * .36f, 700)
            label.take(4).forEachIndexed { i, ch ->
                val x = l + size * (if (i < 2) .72f else .28f); val y = t + size * (if (i % 2 == 0) .29f else .71f)
                text(x, y, ch.toString(), f, ink, "mm")
            }
        }
    }

    /** tpl.stamp_circle: postmark with two lines of text. */
    fun postmark(cx: Float, cy: Float, r: Float, color: Int, line1: String, line2: String, f1: Font, f2: Font, deg: Float = -12f) =
        rotated(cx, cy, -deg) {
            circle(cx, cy, r, stroke = color, strokeW = 2f)
            circle(cx, cy, r * .78f, stroke = color, strokeW = 1f)
            text(cx, cy - r * .18f, line1, f1, color, "mm")
            text(cx, cy + r * .28f, line2, f2, color, "mm")
        }

    /** Barcode bars from [seed] between x0 and x1 (bar widths 1–3 dp, gaps from [gaps]). */
    fun barcode(x0: Float, x1: Float, top: Float, h: Float, color: Int, seed: Int, gaps: IntArray = intArrayOf(2, 3, 4)) {
        val r = java.util.Random(seed.toLong())
        val widths = intArrayOf(1, 1, 2, 3)
        var x = x0
        while (x < x1) {
            val w = widths[r.nextInt(widths.size)].toFloat()
            rect(x, top, x + w, top + h, fill = color)
            x += w + gaps[r.nextInt(gaps.size)]
        }
    }

    /** art3.warm_paper: paper colour, short fibres and fine grain over [h] dp of height. */
    fun warmPaper(h: Float, bg: Int, fibre: Int, seed: Int) {
        val c = canvas ?: return
        c.drawColor(bg)
        val r = java.util.Random(seed.toLong())
        val count = (260 * (h / 600f)).toInt()
        paint.reset(); paint.isAntiAlias = true; paint.color = fibre; paint.strokeWidth = maxOf(1f, s / 3f); paint.style = Paint.Style.STROKE
        repeat(count) {
            val x = r.nextFloat() * width; val y = r.nextFloat() * h
            val l = 4 + r.nextFloat() * 12
            val a = r.nextFloat() * PI
            c.drawLine(x * s, y * s, (x + l * cos(a)).toFloat() * s, (y + l * sin(a)).toFloat() * s, paint)
        }
        grain(h, 6)
    }

    /** Draws [block] in its own layer, where [punch] cuts transparent holes (ticket notches). */
    inline fun layer(block: () -> Unit) {
        val c = canvas
        if (c == null) { block(); return }
        c.saveLayer(null, null); block(); c.restore()
    }

    fun punch(cx: Float, cy: Float, r: Float) {
        if (!shape(cy - r, cy + r)) return
        val c = canvas ?: return
        paint.reset(); paint.isAntiAlias = true
        paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        c.drawCircle(cx * s, cy * s, r * s, paint)
        paint.xfermode = null
    }

    /** Cuts a 10 dp wide notch from an edge at [edgeY], [depth] dp deep (negative points up): receipt zigzags. */
    fun punchTriangle(x: Float, edgeY: Float, depth: Float) {
        if (!shape(minOf(edgeY, edgeY + depth) - 1f, maxOf(edgeY, edgeY + depth) + 1f)) return
        val c = canvas ?: return
        path.reset()
        path.moveTo(x * s, (edgeY - depth.coerceAtLeast(0f) * 0f - (if (depth > 0) 1f else -1f)) * s)
        path.lineTo((x + 5f) * s, (edgeY + depth) * s)
        path.lineTo((x + 10f) * s, (edgeY - (if (depth > 0) 1f else -1f)) * s)
        path.close()
        paint.reset(); paint.isAntiAlias = true
        paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        c.drawPath(path, paint)
        paint.xfermode = null
    }

    /** Fine monochrome grain like PIL's grain(img, amt): a repeating noise tile, strength [amt]. */
    fun grain(h: Float, amt: Int) {
        val c = canvas ?: return
        val tile = TplNoise.tile()
        paint.reset()
        paint.shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        paint.alpha = (amt * 9).coerceIn(0, 255)
        c.drawRect(0f, 0f, width * s, h * s, paint)
        paint.shader = null
    }

    companion object {
        /** 2.4.4: 换行结果缓存键（见 wrap）。 */
        private data class WrapKey(val str: String, val family: TplFonts.Family, val size: Float, val weight: Int, val maxW: Float, val scale: Float, val face: Int)

        /** 2.4.4: 最近的换行结果，超上限淘汰最旧的。导出在 IO 线程、阅读在主线程，用 synchronized 保护。 */
        private val wrapCache = object : LinkedHashMap<WrapKey, List<String>>(1024, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<WrapKey, List<String>>?): Boolean = size > 2048
        }

        /** A letter or digit of a Latin-style word (kept together when wrapping). */
        fun isWordChar(c: Char): Boolean = (c.isLetterOrDigit() && c.code < 0x2E80) || c == '\'' || c == '\u2019' || c == '-'

        const val NO_BREAK_BEFORE = "，。、；：！？）」』”’,."

        fun hex(h: String, alpha: Int = 255): Int {
            val v = h.removePrefix("#").toLong(16).toInt()
            return Color.argb(alpha, (v shr 16) and 255, (v shr 8) and 255, v and 255)
        }
        fun argb(r: Int, g: Int, b: Int, a: Int = 255) = Color.argb(a, r, g, b)

        const val KIND_INK = 0
        const val KIND_SOFT = 1
        const val KIND_ACCENT = 2
        const val KIND_LIGHT = 3

        /** 2.3.2: dark neutral (ink), mid neutral (hints, captions), coloured (titles, accents) or light (on dark). */
        fun colorKind(color: Int): Int {
            val hsv = FloatArray(3)
            Color.colorToHSV(color, hsv)
            val lum = (0.299f * Color.red(color) + 0.587f * Color.green(color) + 0.114f * Color.blue(color)) / 255f
            return when {
                lum > .78f -> KIND_LIGHT
                hsv[1] >= .32f && hsv[2] >= .28f -> KIND_ACCENT
                lum > .38f -> KIND_SOFT
                else -> KIND_INK
            }
        }

        fun withAlpha(color: Int, alpha: Int): Int = (color and 0xFFFFFF) or (alpha.coerceIn(0, 255) shl 24)

        /** 2.2.9: a dark text colour turned light for a dark background (its hue kept faintly); light colours stay. */
        fun lightened(color: Int): Int {
            val r = Color.red(color); val g = Color.green(color); val b = Color.blue(color)
            if ((0.299 * r + 0.587 * g + 0.114 * b) / 255.0 >= .55) return color
            fun mix(c: Int, to: Int) = (c * .15f + to * .85f).toInt().coerceIn(0, 255)
            return Color.argb(Color.alpha(color), mix(r, 0xFB), mix(g, 0xFA), mix(b, 0xF6))
        }
    }
}

/** One shared grey noise tile (overlay grain). */
internal object TplNoise {
    @Volatile private var bmp: Bitmap? = null
    fun tile(): Bitmap = bmp ?: synchronized(this) {
        bmp ?: run {
            val n = 96
            val r = java.util.Random(7)
            val px = IntArray(n * n) {
                val v = (r.nextGaussian() * 40).toInt()
                if (v >= 0) Color.argb(v.coerceAtMost(255), 255, 255, 255) else Color.argb((-v).coerceAtMost(255), 0, 0, 0)
            }
            Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888).also { bmp = it }
        }
    }
}

/**
 * 2.2.6 PDF 分页: what one measuring pass of a template found — where each text line, picture and small shape sits
 * (dp, top to bottom of the 340 dp wide drawing). TemplatePagination turns it into the places a page may break.
 */
class TplLayoutRecord {
    /** Spans (top, bottom) a page must not cut: pictures, 竖排 columns, rules, seals, boxes. */
    val keeps = ArrayList<FloatArray>()
    /** Text lines in drawing order. */
    val lines = ArrayList<TemplatePagination.TextLine>()

    fun keep(top: Float, bottom: Float) { if (bottom > top) keeps += floatArrayOf(top, bottom) }

    /** 2.2.9: the pictures (top, bottom): small ones two to a page, a large one alone (TemplatePagination.pictureBreak). */
    val pictures = ArrayList<FloatArray>()
    fun picture(top: Float, bottom: Float) { if (bottom > top) pictures += floatArrayOf(top, bottom) }

    fun line(top: Float, bottom: Float, text: String, inColumn: Boolean) {
        if (bottom > top) lines += TemplatePagination.TextLine(top, bottom, text, inColumn)
    }

    /** The lowest content (dp). */
    val contentBottom: Float get() = maxOf(keeps.maxOfOrNull { it[1] } ?: 0f, lines.maxOfOrNull { it.bottom } ?: 0f)
}
