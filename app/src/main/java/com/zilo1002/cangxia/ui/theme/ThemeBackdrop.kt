package com.zilo1002.cangxia.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** 1.9.0 主题: the pattern a theme draws behind the home screen (quiet, under the letters). */
enum class ThemePattern { NONE, LINES, GRID, DOTS, CROSS, GINGHAM, WAVES, PETALS, STARS, GALAXY }

/**
 * Paints the theme's background colour and its pattern. The pattern's path is built once per size (drawWithCache),
 * so scrolling and recomposition cost nothing extra.
 */
fun Modifier.themeBackdrop(palette: CangxiaPaletteOption, drawBackground: Boolean = true): Modifier = drawWithCache {
    val unit = density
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
    when (palette.pattern) {
        ThemePattern.NONE -> Unit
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
    }
}

/** The current theme's backdrop. */
fun Modifier.themeBackdrop(): Modifier = themeBackdrop(CangxiaPalettes.current)
