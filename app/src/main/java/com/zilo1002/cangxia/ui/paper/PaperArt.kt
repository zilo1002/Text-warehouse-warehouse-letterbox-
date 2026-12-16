package com.zilo1002.cangxia.ui.paper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.graphics.toArgb
import com.zilo1002.cangxia.data.PaperRule
import com.zilo1002.cangxia.data.PaperWriting
import com.zilo1002.cangxia.data.RuleStyle
import com.zilo1002.cangxia.ui.editor.features.backgroundColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * 2.2.5: every paper's look drawn with android.graphics, so the editor, the reader, the picker swatches, the share
 * card and the PDF all draw exactly the same paper. Textures are procedural (seeded by the paper's key, so a page
 * always looks the same and nothing is shipped as an image); the amount of fibre / grain follows the area and is
 * capped, so a long letter stays cheap. Sizes are in pixels with [dp] pixels per dp.
 */
object PaperArt {
    /** Papers with a printed pattern that does not follow the text (dots, sprigs, blueprint grid, …). */
    // 2.2.6: 牛皮纸's lines and 点阵纸's dots are rules now (they follow the text, see PaperWriting), not a fixed print.
    private val PATTERNS = setOf("watercolor", "marble", "blueprint", "starry", "floralPaper")

    /** 2.2.5 paper materials, drawn as textures. */
    val MATERIALS = setOf("newsprint", "coldPress", "washi", "matte", "xuan", "parchment")

    /** Whether [key] draws anything over its plain colour. */
    fun hasArt(key: String): Boolean = key in PATTERNS || key in MATERIALS || PaperWriting.of(key).ruled

    /** The paper's plain colour (custom colours included). */
    fun baseColor(key: String): Int = runCatching { backgroundColors(key).first.toArgb() }.getOrDefault(Color.rgb(251, 250, 246))

    /**
     * The whole paper over (0, 0, [w], [h]): its colour when [fill], its texture and pattern, and — when [ruling] —
     * its rules for text of [textPx] starting at ([rulingLeft], [rulingTop]). Pass ruling = false where the text
     * draws its own rules line by line ([drawRuling]).
     */
    fun drawPage(
        c: Canvas, key: String, w: Float, h: Float, dp: Float,
        fill: Boolean = false, ruling: Boolean = true,
        textPx: Float = PaperWriting.DEFAULT_TEXT_SP * dp, rulingTop: Float = 16f * dp, rulingLeft: Float = 16f * dp,
        style: RuleStyle = RuleStyle.DEFAULT,
    ) {
        if (w <= 0f || h <= 0f) return
        if (fill) c.drawColor(baseColor(key))
        texture(c, key, w, h, dp)
        pattern(c, key, w, h, dp)
        if (ruling) {
            val writing = PaperWriting.of(key)
            if (writing.ruled) {
                val lh = textPx * (writing.lineHeightEm ?: PaperWriting.DEFAULT_LINE_HEIGHT_EM)
                drawRuling(c, key, 0f, rulingTop, w, h - rulingTop, lh, textPx, dp, rulingLeft, style)
            }
        }
    }

    /** Ink of the rules on [key]. */
    fun ruleColor(key: String): Int = when (key) {
        "tianzige" -> Color.argb(150, 196, 92, 78)
        "gridPaper" -> Color.argb(70, 101, 118, 109)
        "kraft" -> Color.argb(70, 0x80, 0x5B, 0x37)
        "dottedPaper" -> Color.argb(90, 0x65, 0x76, 0x6D)
        else -> Color.argb(120, 128, 160, 190)
    }

    /** 2.2.6: the rule ink with the writer's colour (if any). */
    fun ruleColor(key: String, style: RuleStyle): Int = style.color ?: ruleColor(key)

    /**
     * The rules of [key] for text lines [lineH] tall starting at [top], across [left]..[left]+[width], down [height]
     * pixels. Lines sit just under each text line; 方格 / 田字格 cells are [lineH] square starting at [textLeft] (the
     * text's left edge, so each character lands in a cell).
     */
    fun drawRuling(
        c: Canvas, key: String, left: Float, top: Float, width: Float, height: Float, lineH: Float, textPx: Float, dp: Float,
        textLeft: Float = left, style: RuleStyle = RuleStyle.DEFAULT,
    ) {
        val rule = PaperWriting.of(key).rule
        if (rule == PaperRule.NONE || lineH <= 1f || height <= 0f) return
        val ws = style.widthScale
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; color = ruleColor(key, style) }
        val rows = ((height / lineH) + .001f).toInt().coerceIn(0, 4000)
        if (rows == 0) return
        val bottom = top + rows * lineH
        when (rule) {
            PaperRule.LINES -> {
                // 2.2.6: the line sits right under the glyphs of its row (text is centred in its row), see lineRuleY.
                p.strokeWidth = (if (key == "kraft") .6f else .8f) * dp * ws
                val off = PaperWriting.lineRuleY(lineH, textPx)
                for (k in 0 until rows) { val y = top + k * lineH + off; c.drawLine(left + 4f * dp, y, left + width - 4f * dp, y, p) }
            }
            PaperRule.GRID -> {
                p.strokeWidth = .7f * dp * ws
                for (k in 0..rows) c.drawLine(left, top + k * lineH, left + width, top + k * lineH, p)
                for (x in PaperWriting.cellColumns(left, left + width, textLeft, lineH)) c.drawLine(x, top, x, bottom, p)
            }
            PaperRule.TIANZIGE -> {
                val n = PaperWriting.cellsAcross(left + width - textLeft - 2f * dp, lineH)
                val x0 = textLeft; val x1 = textLeft + n * lineH
                p.strokeWidth = .9f * dp * ws
                for (k in 0..rows) c.drawLine(x0, top + k * lineH, x1, top + k * lineH, p)
                for (j in 0..n) c.drawLine(x0 + j * lineH, top, x0 + j * lineH, bottom, p)
                val dash = Paint(p).apply {
                    strokeWidth = .6f * dp * ws
                    alpha = (p.alpha * .6f).toInt().coerceIn(30, 255)
                    pathEffect = DashPathEffect(floatArrayOf(2.5f * dp, 2.5f * dp), 0f)
                }
                for (k in 0 until rows) { val y = top + (k + .5f) * lineH; c.drawLine(x0, y, x1, y, dash) }
                for (j in 0 until n) { val x = x0 + (j + .5f) * lineH; c.drawLine(x, top, x, bottom, dash) }
            }
            PaperRule.DOTS -> {
                p.style = Paint.Style.FILL
                val r = 1.1f * dp * ws
                val cols = PaperWriting.cellColumns(left, left + width, textLeft, lineH)
                for (k in 0..rows) { val y = top + k * lineH; for (x in cols) c.drawCircle(x, y, r, p) }
            }
            PaperRule.NONE -> Unit
        }
    }

    /** One text line's rule (share card / PDF draw the text line by line): the line [top]..[top]+[lineH]. */
    fun drawRuleRow(
        c: Canvas, key: String, left: Float, top: Float, width: Float, lineH: Float, textPx: Float, dp: Float,
        textLeft: Float = left, style: RuleStyle = RuleStyle.DEFAULT,
    ) = drawRuling(c, key, left, top, width, lineH, lineH, textPx, dp, textLeft, style)

    // ---------------------------------------------------------------- textures

    private fun count(w: Float, h: Float, dp: Float, perDp: Float, cap: Int, floor: Int = 6): Int {
        val area = (w / dp) * (h / dp)
        return (area / (perDp * perDp)).toInt().coerceIn(floor, cap)
    }

    private fun texture(c: Canvas, key: String, w: Float, h: Float, dp: Float) {
        if (key !in MATERIALS) return
        val r = java.util.Random(key.hashCode().toLong() * 31 + 7)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        when (key) {
            // 新闻纸: grey speckle, short grey fibres and a few dark flecks.
            "newsprint" -> {
                p.style = Paint.Style.FILL
                repeat(count(w, h, dp, 6f, 6000)) {
                    p.color = Color.argb(10 + r.nextInt(22), 70, 66, 60)
                    c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, (.35f + r.nextFloat() * .5f) * dp, p)
                }
                p.style = Paint.Style.STROKE; p.strokeWidth = .5f * dp
                repeat(count(w, h, dp, 26f, 1200)) {
                    p.color = Color.argb(22, 90, 84, 76)
                    val x = r.nextFloat() * w; val y = r.nextFloat() * h; val l = (3f + r.nextFloat() * 6f) * dp; val a = r.nextFloat() * PI
                    c.drawLine(x, y, x + (l * cos(a)).toFloat(), y + (l * sin(a)).toFloat(), p)
                }
                p.style = Paint.Style.FILL
                repeat(count(w, h, dp, 70f, 160, 1)) {
                    p.color = Color.argb(40 + r.nextInt(30), 50, 46, 42)
                    c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, (.6f + r.nextFloat() * .7f) * dp, p)
                }
            }
            // 水彩纸 (cold press): the paper's tooth, soft light and shade spots.
            "coldPress" -> {
                p.style = Paint.Style.FILL
                repeat(count(w, h, dp, 12f, 5000)) {
                    val light = r.nextBoolean()
                    p.color = if (light) Color.argb(46, 255, 255, 255) else Color.argb(12, 120, 104, 84)
                    c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, (2.5f + r.nextFloat() * 6.5f) * dp, p)
                }
                repeat(count(w, h, dp, 5f, 6000)) {
                    p.color = Color.argb(8 + r.nextInt(10), 110, 96, 80)
                    c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, .5f * dp, p)
                }
            }
            // 和纸: long curling fibres laid every way, a few bark flecks.
            "washi" -> {
                p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
                val path = Path()
                repeat(count(w, h, dp, 34f, 1600)) {
                    p.color = Color.argb(60 + r.nextInt(60), 196, 182, 156)
                    p.strokeWidth = (.4f + r.nextFloat() * .6f) * dp
                    val x = r.nextFloat() * w; val y = r.nextFloat() * h
                    val l = (18f + r.nextFloat() * 46f) * dp; val a = r.nextFloat() * 2 * PI
                    val ex = x + (l * cos(a)).toFloat(); val ey = y + (l * sin(a)).toFloat()
                    val bend = (r.nextFloat() - .5f) * l * .6f
                    path.reset(); path.moveTo(x, y)
                    path.quadTo((x + ex) / 2 - (bend * sin(a)).toFloat(), (y + ey) / 2 + (bend * cos(a)).toFloat(), ex, ey)
                    c.drawPath(path, p)
                }
                p.style = Paint.Style.FILL
                repeat(count(w, h, dp, 60f, 300, 1)) {
                    p.color = Color.argb(60, 160, 140, 110)
                    c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, (.6f + r.nextFloat()) * dp, p)
                }
            }
            // 亚粉纸 (matte coated): very fine even grain and a soft sheen.
            "matte" -> {
                p.style = Paint.Style.FILL
                repeat(count(w, h, dp, 5f, 6000)) {
                    p.color = Color.argb(10 + r.nextInt(12), 80, 80, 76)
                    c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, .4f * dp, p)
                }
                p.shader = LinearGradient(0f, 0f, w, min(h, w * 1.4f), Color.argb(70, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.MIRROR)
                c.drawRect(0f, 0f, w, h, p)
                p.shader = null
            }
            // 宣纸: cloudy pulp and short fibres.
            "xuan" -> {
                p.style = Paint.Style.FILL
                repeat(count(w, h, dp, 80f, 400, 2)) {
                    p.color = Color.argb(22, 214, 196, 160)
                    c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, (20f + r.nextFloat() * 44f) * dp, p)
                }
                repeat(count(w, h, dp, 60f, 500, 2)) {
                    p.color = Color.argb(30, 255, 252, 244)
                    c.drawCircle(r.nextFloat() * w, r.nextFloat() * h, (10f + r.nextFloat() * 26f) * dp, p)
                }
                p.style = Paint.Style.STROKE; p.strokeWidth = .45f * dp
                repeat(count(w, h, dp, 22f, 2500)) {
                    p.color = Color.argb(50 + r.nextInt(40), 200, 182, 146)
                    val x = r.nextFloat() * w; val y = r.nextFloat() * h; val l = (4f + r.nextFloat() * 10f) * dp; val a = r.nextFloat() * PI
                    c.drawLine(x, y, x + (l * cos(a)).toFloat(), y + (l * sin(a)).toFloat(), p)
                }
            }
            // 羊皮纸: mottled hide and darker edges.
            "parchment" -> {
                p.style = Paint.Style.FILL
                repeat(count(w, h, dp, 70f, 400, 2)) {
                    val x = r.nextFloat() * w; val y = r.nextFloat() * h; val rad = (18f + r.nextFloat() * 50f) * dp
                    p.shader = RadialGradient(x, y, rad, Color.argb(34, 150, 108, 52), Color.argb(0, 150, 108, 52), Shader.TileMode.CLAMP)
                    c.drawCircle(x, y, rad, p)
                }
                p.shader = null
                val edge = min(28f * dp, min(w, h) / 4f)
                val dark = Color.argb(60, 130, 90, 40); val clear = Color.argb(0, 130, 90, 40)
                p.shader = LinearGradient(0f, 0f, edge, 0f, dark, clear, Shader.TileMode.CLAMP); c.drawRect(0f, 0f, edge, h, p)
                p.shader = LinearGradient(w, 0f, w - edge, 0f, dark, clear, Shader.TileMode.CLAMP); c.drawRect(w - edge, 0f, w, h, p)
                p.shader = LinearGradient(0f, 0f, 0f, edge, dark, clear, Shader.TileMode.CLAMP); c.drawRect(0f, 0f, w, edge, p)
                p.shader = LinearGradient(0f, h, 0f, h - edge, dark, clear, Shader.TileMode.CLAMP); c.drawRect(0f, h - edge, w, h, p)
                p.shader = null
            }
        }
    }

    // ---------------------------------------------------------------- printed patterns (as before 2.2.5)

    private fun pattern(c: Canvas, key: String, w: Float, h: Float, dp: Float) {
        if (key !in PATTERNS) return
        val tone = when (key) {
            "blueprint", "starry" -> Color.argb(41, 255, 255, 255)
            "kraft" -> Color.argb(41, 0x80, 0x5B, 0x37)
            else -> Color.argb(33, 0x65, 0x76, 0x6D)
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tone }
        val step = 22f * dp
        when (key) {
            "blueprint" -> {
                p.style = Paint.Style.STROKE; p.strokeWidth = .7f * dp
                var x = 0f
                while (x < w) { c.drawLine(x, 0f, x, h, p); x += step }
                var y = 0f
                while (y < h) { c.drawLine(0f, y, w, y, p); y += step }
            }
            "kraft" -> {
                p.style = Paint.Style.STROKE; p.strokeWidth = .5f * dp
                var y = 0f
                while (y < h) { c.drawLine(0f, y, w, y, p); y += step * 1.5f }
            }
            else -> {
                val radius = when (key) { "starry" -> 1.5f * dp; "floralPaper" -> 2f * dp; else -> 1f * dp }
                val stem = Paint(p).apply { style = Paint.Style.STROKE; strokeWidth = 1f * dp }
                p.style = Paint.Style.FILL
                var y = step / 2
                var rows = 0
                while (y < h && rows < 3000) {
                    var x = step / 2
                    while (x < w) {
                        c.drawCircle(x, y, radius, p)
                        if (key == "floralPaper") c.drawLine(x, y, x + 4f * dp, y - 4f * dp, stem)
                        x += step
                    }
                    y += step; rows++
                }
            }
        }
    }

    /** A paper swatch for the picker: the whole look at preview scale (rules for a smaller text so a few show). */
    fun drawSwatch(c: Canvas, key: String, w: Float, h: Float, dp: Float, style: RuleStyle = RuleStyle.DEFAULT) {
        c.drawColor(baseColor(key))
        texture(c, key, w, h, dp)
        pattern(c, key, w, h, dp)
        val writing = PaperWriting.of(key)
        if (writing.ruled) {
            val text = 11f * dp
            val lh = text * (writing.lineHeightEm ?: PaperWriting.DEFAULT_LINE_HEIGHT_EM)
            drawRuling(c, key, 0f, 6f * dp, w, max(0f, h - 6f * dp), lh, text, dp, 6f * dp, style)
        }
    }
}
