package com.zilo1002.cangxia.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** 1.9.0 主题: the pattern a theme draws behind the home screen (quiet, under the letters). */
enum class ThemePattern { NONE, LINES, GRID, DOTS, CROSS, GINGHAM, WAVES, PETALS, STARS, GALAXY,
    /** 2.0.5 */ AIRMAIL, FIBER, NEWSPRINT, SCANLINES, GLASS_BLOBS, RIPPLE }

/**
 * Paints the theme's background colour and its pattern. The pattern's path is built once per size (drawWithCache),
 * so scrolling and recomposition cost nothing extra.
 */
fun Modifier.themeBackdrop(palette: CangxiaPaletteOption, drawBackground: Boolean = true): Modifier = drawWithCache {
    // Theme-list thumbnails are tiny: shrink the pattern so it still reads as the theme.
    val unit = density * (if (size.width < 160f * density) .45f else 1f)
    val w = size.width
    val h = size.height
    val line = Path()
    val fill = Path()
    var fillColor = palette.accent.copy(alpha = if (palette.isDark) .18f else .16f)
    var lineColor = palette.accent.copy(alpha = if (palette.isDark) .16f else .14f)
    var lineWidth = 1f * unit
    val random = Random(palette.key.hashCode())
    fun star(cx: Float, cy: Float, r: Float) {
        // Four-pointed twinkle.
        fill.moveTo(cx, cy - r)
        fill.quadraticTo(cx, cy, cx + r, cy)
        fill.quadraticTo(cx, cy, cx, cy + r)
        fill.quadraticTo(cx, cy, cx - r, cy)
        fill.quadraticTo(cx, cy, cx, cy - r)
        fill.close()
    }
    // 2.0.5: patterns with several colours or gradients add their own pre-built draw steps.
    val extras = mutableListOf<DrawScope.() -> Unit>()
    when (palette.pattern) {
        ThemePattern.NONE -> Unit
        ThemePattern.AIRMAIL -> {
            val red = Path()
            val blue = Path()
            val seg = 14f * unit
            val tb = 10f * unit
            val lr = 8f * unit
            fun band(horizontal: Boolean, start: Float, thick: Float, length: Float) {
                var t = -seg
                var i = 0
                while (t < length + seg) {
                    val path = if (i % 2 == 0) red else blue
                    if (horizontal) {
                        path.moveTo(t, start + thick); path.lineTo(t + seg * .7f, start + thick)
                        path.lineTo(t + seg * .7f + thick, start); path.lineTo(t + thick, start); path.close()
                    } else {
                        path.moveTo(start, t + thick); path.lineTo(start, t + thick + seg * .7f)
                        path.lineTo(start + thick, t + seg * .7f); path.lineTo(start + thick, t); path.close()
                    }
                    t += seg; i++
                }
            }
            band(true, 0f, tb, w); band(true, h - tb, tb, w)
            band(false, 0f, lr, h); band(false, w - lr, lr, h)
            val redC = palette.accent.copy(alpha = .55f)
            val blueC = palette.accentDark.copy(alpha = .55f)
            val stamp = Path()
            repeat(((w * h) / (220f * unit).let { it * it }).toInt().coerceIn(2, 6)) {
                val c = Offset(lr + 30f * unit + random.nextFloat() * (w - 2 * lr - 60f * unit).coerceAtLeast(1f),
                    tb + 30f * unit + random.nextFloat() * (h - 2 * tb - 60f * unit).coerceAtLeast(1f))
                val r = (18f + random.nextFloat() * 10f) * unit
                stamp.addOval(Rect(c, r)); stamp.addOval(Rect(c, r * .78f))
            }
            val stampStroke = Stroke(1.2f * unit)
            val stampC = palette.accentDark.copy(alpha = .13f)
            extras += {
                drawPath(red, redC); drawPath(blue, blueC)
                drawPath(stamp, stampC, style = stampStroke)
            }
        }
        ThemePattern.FIBER -> {
            val count = ((w * h) / (16f * unit).let { it * it }).toInt().coerceIn(30, 1600)
            repeat(count) {
                val x = random.nextFloat() * w
                val y = random.nextFloat() * h
                val len = (4f + random.nextFloat() * 14f) * unit
                val a = random.nextFloat() * 2 * PI.toFloat()
                line.moveTo(x, y); line.lineTo(x + cos(a) * len, y + sin(a) * len)
            }
            lineColor = palette.muted.copy(alpha = .10f)
            lineWidth = .6f * unit
        }
        ThemePattern.NEWSPRINT -> {
            var y = 10f * unit
            while (y < h) { line.moveTo(0f, y); line.lineTo(w, y); y += 10f * unit }
            lineColor = palette.ink.copy(alpha = .045f)
            val step = 14f * unit
            var dy = step / 2
            var row = 0
            while (dy < h) {
                var x = if (row % 2 == 0) step / 2 else step
                while (x < w) { fill.addOval(Rect(Offset(x, dy), .9f * unit)); x += step }
                dy += step; row++
            }
            fillColor = palette.ink.copy(alpha = .08f)
        }
        ThemePattern.SCANLINES -> {
            var y = 4f * unit
            while (y < h) { line.moveTo(0f, y); line.lineTo(w, y); y += 4f * unit }
            lineColor = palette.accent.copy(alpha = .045f)
        }
        ThemePattern.GLASS_BLOBS -> {
            // Soft radial gradients are already "blurred"; built once here, drawn as plain circles.
            val blobs = glassBlobs(w, h)
            extras += { blobs.forEach { (brush, c, r) -> drawCircle(brush, r, c) } }
        }
        ThemePattern.RIPPLE -> {
            val corner = Offset(w, h)
            val warm = Brush.radialGradient(listOf(Color(0xFFF6C58F).copy(alpha = .55f), Color.Transparent), corner, maxOf(w, h) * .6f)
            val green = Brush.radialGradient(listOf(Color(0xFFCFE0D4).copy(alpha = .7f), Color.Transparent), Offset.Zero, maxOf(w, h) * .5f)
            val step = maxOf(w, h) * 1.1f / 13f
            val ringStroke = Stroke(1f * unit)
            val rings = (1..13).map { i -> step * i to palette.accent.copy(alpha = .20f * (1f - (i - 1) / 13f)) }
            extras += {
                drawCircle(green, maxOf(w, h) * .5f, Offset.Zero)
                drawCircle(warm, maxOf(w, h) * .6f, corner)
                rings.forEach { (r, c) -> drawCircle(c, r, corner, style = ringStroke) }
            }
        }
        ThemePattern.LINES -> {
            val step = 30f * unit
            var y = step
            while (y < h) { line.moveTo(0f, y); line.lineTo(w, y); y += step }
        }
        ThemePattern.GRID -> {
            val step = 26f * unit
            var x = step
            while (x < w) { line.moveTo(x, 0f); line.lineTo(x, h); x += step }
            var y = step
            while (y < h) { line.moveTo(0f, y); line.lineTo(w, y); y += step }
            lineColor = lineColor.copy(alpha = lineColor.alpha * .8f)
        }
        ThemePattern.DOTS -> {
            val step = 20f * unit
            var y = step / 2
            var row = 0
            while (y < h) {
                var x = if (row % 2 == 0) step / 2 else step
                while (x < w) { fill.addOval(Rect(Offset(x, y), 1.6f * unit)); x += step }
                y += step; row++
            }
        }
        ThemePattern.CROSS -> {
            val step = 28f * unit
            val arm = 3.5f * unit
            var y = step / 2
            while (y < h) {
                var x = step / 2
                while (x < w) {
                    line.moveTo(x - arm, y); line.lineTo(x + arm, y)
                    line.moveTo(x, y - arm); line.lineTo(x, y + arm)
                    x += step
                }
                y += step
            }
            lineWidth = 1.2f * unit
        }
        ThemePattern.GINGHAM -> {
            val step = 28f * unit
            val band = 12f * unit
            var x = 0f
            while (x < w) { fill.addRect(Rect(x, 0f, x + band, h)); x += step }
            var y = 0f
            while (y < h) { fill.addRect(Rect(0f, y, w, y + band)); y += step }
            fillColor = palette.accent.copy(alpha = .10f)
        }
        ThemePattern.WAVES -> {
            val step = 34f * unit
            val amp = 4f * unit
            val length = 46f * unit
            var y = step / 2
            while (y < h) {
                line.moveTo(0f, y)
                var x = 0f
                while (x < w) {
                    line.quadraticTo(x + length / 4, y - amp, x + length / 2, y)
                    line.quadraticTo(x + length * 3 / 4, y + amp, x + length, y)
                    x += length
                }
                y += step
            }
        }
        ThemePattern.PETALS -> {
            val count = ((w * h) / (70f * unit * 70f * unit)).toInt().coerceIn(8, 220)
            repeat(count) {
                val cx = random.nextFloat() * w
                val cy = random.nextFloat() * h
                val r = (4f + random.nextFloat() * 4f) * unit
                val angle = random.nextFloat() * 2 * PI.toFloat()
                // A petal: two arcs meeting at both ends.
                val dx = cos(angle) * r
                val dy = sin(angle) * r
                fill.moveTo(cx - dx, cy - dy)
                fill.quadraticTo(cx - dy * .9f, cy + dx * .9f, cx + dx, cy + dy)
                fill.quadraticTo(cx + dy * .9f, cy - dx * .9f, cx - dx, cy - dy)
                fill.close()
            }
            fillColor = palette.accent.copy(alpha = .22f)
        }
        ThemePattern.STARS, ThemePattern.GALAXY -> {
            val dense = palette.pattern == ThemePattern.GALAXY
            val count = ((w * h) / ((if (dense) 46f else 64f) * unit).let { it * it }).toInt().coerceIn(10, 320)
            repeat(count) {
                val cx = random.nextFloat() * w
                val cy = random.nextFloat() * h
                val roll = random.nextFloat()
                if (roll < .22f) star(cx, cy, (3f + random.nextFloat() * 3f) * unit)
                else fill.addOval(Rect(Offset(cx, cy), (.7f + random.nextFloat() * 1.1f) * unit))
            }
            fillColor = (if (dense) palette.accent else palette.ink).copy(alpha = if (dense) .42f else .30f)
        }
    }
    val background = palette.background
    val stroke = Stroke(width = lineWidth)
    onDrawBehind {
        if (drawBackground) drawRect(background)
        if (!line.isEmpty) drawPath(line, lineColor, style = stroke)
        if (!fill.isEmpty) drawPath(fill, fillColor, style = Fill)
        extras.forEach { it() }
    }
}

/** The current theme's backdrop. */
fun Modifier.themeBackdrop(): Modifier = themeBackdrop(CangxiaPalettes.current)

/** 2.0.5 毛玻璃: the five colour clouds (pink, blue, violet, orange, mint), as gradient, centre and radius. */
internal fun glassBlobs(w: Float, h: Float): List<Triple<Brush, Offset, Float>> {
    val r = maxOf(w, h) * .45f
    return listOf(
        Color(0xFFFF9EC4) to Offset(w * .1f, h * .08f),
        Color(0xFF8EC5FF) to Offset(w * .92f, h * .12f),
        Color(0xFFB39DFF) to Offset(w * .05f, h * .5f),
        Color(0xFFFFD38E) to Offset(w * .9f, h * .9f),
        Color(0xFF9EF0D9) to Offset(w * .5f, h * .55f),
    ).map { (c, o) -> Triple(Brush.radialGradient(listOf(c.copy(alpha = .75f), c.copy(alpha = 0f)), o, r), o, r) }
}
