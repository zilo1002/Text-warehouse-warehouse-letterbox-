package com.zilo1002.cangxia.ui.theme

import android.os.Build
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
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
    /** 2.0.5 */ AIRMAIL, FIBER, NEWSPRINT, SCANLINES, GLASS_BLOBS, RIPPLE,
    /** 2.4.9.6 小猫主题: rough scribbles, sparse paw prints and (on a full screen) a cat peeking over the bottom edge. */
    CATS,
    /** 2.5.2.8 圣诞「夜雪松金」: gold twinkles over the pine backdrop plus small pine silhouettes along the top. */
    CHRISTMAS }

/**
 * Paints the theme's background colour and its pattern. The pattern's path is built once per size (drawWithCache),
 * so scrolling and recomposition cost nothing extra.
 */
fun Modifier.themeBackdrop(palette: CangxiaPaletteOption, drawBackground: Boolean = true, catLedgeInsetDp: Float = 72f, catAlpha: Float = 1f, drawGlassWash: Boolean = true): Modifier = drawWithCache {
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
        ThemePattern.CATS -> {
            // Stronger, wobbly hand-drawn fibres than FIBER so the sketch surface actually reads.
            val count = ((w * h) / (18f * unit).let { it * it }).toInt().coerceIn(40, 1400)
            repeat(count) {
                var x = random.nextFloat() * w
                var y = random.nextFloat() * h
                val a = random.nextFloat() * 2 * PI.toFloat()
                line.moveTo(x, y)
                repeat(3) {
                    val len = (3f + random.nextFloat() * 5f) * unit
                    x += cos(a) * len + (random.nextFloat() - .5f) * 2.4f * unit
                    y += sin(a) * len + (random.nextFloat() - .5f) * 2.4f * unit
                    line.lineTo(x, y)
                }
            }
            lineColor = palette.ink.copy(alpha = if (palette.isDark) .20f else .15f)
            lineWidth = 1.05f * unit
            // Sparse paw prints: one main pad with three toes each.
            val pawStep = 150f * unit
            var py = pawStep * .7f
            var prow = 0
            while (py < h) {
                var px = if (prow % 2 == 0) pawStep * .45f else pawStep * .95f
                while (px < w) {
                    val s = (9f + random.nextFloat() * 3f) * unit
                    fill.addOval(Rect(Offset(px - s * .55f, py - s * .1f), Size(s * 1.1f, s * .85f)))
                    fill.addOval(Rect(Offset(px - s * .85f, py - s * .95f), Size(s * .42f, s * .55f)))
                    fill.addOval(Rect(Offset(px - s * .21f, py - s * 1.15f), Size(s * .42f, s * .58f)))
                    fill.addOval(Rect(Offset(px + s * .43f, py - s * .95f), Size(s * .42f, s * .55f)))
                    px += pawStep
                }
                py += pawStep; prow++
            }
            fillColor = (if (palette.isDark) palette.accent else palette.accentDark).copy(alpha = if (palette.isDark) .30f else .20f)
            // Full screens only (not thumbnails): the design sheets' big filled cat peeking over a wobbly
            // ledge line at the bottom — black scribbled fur, white muzzle, paws draped on the line,
            // yellow-green eyes, pink inner ears and nose. The top of the screen stays mostly empty.
            if (w > 300f * density && h > 300f * density) {
                val ledgeY = h - catLedgeInsetDp * unit
                val cx = w * .54f
                val headW = minOf(w * .62f, 350f * unit)
                val headH = headW * .74f
                val top = ledgeY - headH * .80f
                val left = cx - headW / 2
                val right = cx + headW / 2
                val head = Path()
                head.moveTo(left + headW * .07f, ledgeY)
                head.quadraticTo(left - headW * .01f, top + headH * .55f, left + headW * .13f, top + headH * .14f)
                head.lineTo(left + headW * .20f, top)
                head.quadraticTo(left + headW * .27f, top + headH * .16f, left + headW * .36f, top + headH * .17f)
                head.quadraticTo(cx, top + headH * .07f, right - headW * .36f, top + headH * .17f)
                head.quadraticTo(right - headW * .27f, top + headH * .16f, right - headW * .20f, top)
                head.lineTo(right - headW * .13f, top + headH * .14f)
                head.quadraticTo(right + headW * .01f, top + headH * .55f, right - headW * .07f, ledgeY)
                head.close()
                val furStrokes = Path()
                repeat(26) {
                    val sx = left + headW * (.08f + random.nextFloat() * .84f)
                    val sy = top + headH * (.10f + random.nextFloat() * .55f)
                    val a = random.nextFloat() * PI.toFloat()
                    val len = headW * (.05f + random.nextFloat() * .07f)
                    furStrokes.moveTo(sx, sy)
                    furStrokes.lineTo(sx + cos(a) * len, sy + sin(a) * len)
                }
                val ledge = Path()
                ledge.moveTo(0f, ledgeY + (random.nextFloat() - .5f) * 3f * unit)
                var lx = 0f
                while (lx < w) {
                    val nx = minOf(w, lx + 26f * unit)
                    ledge.lineTo(nx, ledgeY + (random.nextFloat() - .5f) * 4f * unit)
                    lx = nx
                }
                val whiskers = Path()
                val muzzleY = top + headH * .66f
                listOf(-1, 0, 1).forEach { i ->
                    val wy = muzzleY + i * headH * .05f
                    whiskers.moveTo(cx - headW * .18f, wy); whiskers.lineTo(cx - headW * .44f, wy - headH * .10f - i * headH * .05f)
                    whiskers.moveTo(cx + headW * .18f, wy); whiskers.lineTo(cx + headW * .44f, wy - headH * .10f - i * headH * .05f)
                }
                val innerEar = Path()
                innerEar.moveTo(left + headW * .185f, top + headH * .07f); innerEar.lineTo(left + headW * .235f, top + headH * .20f); innerEar.lineTo(left + headW * .15f, top + headH * .22f); innerEar.close()
                innerEar.moveTo(right - headW * .185f, top + headH * .07f); innerEar.lineTo(right - headW * .235f, top + headH * .20f); innerEar.lineTo(right - headW * .15f, top + headH * .22f); innerEar.close()
                val nose = Path()
                nose.moveTo(cx - headW * .04f, top + headH * .58f); nose.lineTo(cx + headW * .04f, top + headH * .58f); nose.lineTo(cx, top + headH * .66f); nose.close()
                val mouth = Path()
                val my = top + headH * .70f
                mouth.moveTo(cx - headW * .055f, my)
                mouth.quadraticTo(cx - headW * .027f, my + headH * .05f, cx, my)
                mouth.quadraticTo(cx + headW * .027f, my + headH * .05f, cx + headW * .055f, my)
                val pawW = headW * .30f
                val pawH = headH * .20f
                val leftPaw = Path(); leftPaw.addOval(Rect(Offset(cx - headW * .52f - pawW / 2, ledgeY - pawH * .35f), Size(pawW, pawH)))
                val rightPaw = Path(); rightPaw.addOval(Rect(Offset(cx + headW * .52f - pawW / 2, ledgeY - pawH * .35f), Size(pawW, pawH)))
                val toes = Path()
                listOf(cx - headW * .52f, cx + headW * .52f).forEach { pc ->
                    listOf(-1, 0, 1).forEach { i ->
                        val tx = pc + i * pawW * .22f
                        toes.moveTo(tx, ledgeY + pawH * .18f); toes.lineTo(tx + i * pawW * .04f, ledgeY + pawH * .52f)
                    }
                }
                val furC = (if (palette.isDark) Color(0xFF17171A) else Color(0xFF21211F)).copy(alpha = .96f * catAlpha)
                val furLineC = (if (palette.isDark) palette.ink else Color(0xFFFFFFFF)).copy(alpha = if (palette.isDark) .28f else .16f)
                val outlineC = palette.ink.copy(alpha = .85f * catAlpha)
                val muzzleC = (if (palette.isDark) palette.ink else Color(0xFFFFFCF4)).copy(alpha = .97f * catAlpha)
                val eyeC = palette.accent.copy(alpha = .97f * catAlpha)
                val pupilC = Color(0xFF141412).copy(alpha = .95f * catAlpha)
                val pinkC = Color(0xFFE58AA5).copy(alpha = .92f * catAlpha)
                val whiskerC = palette.ink.copy(alpha = if (palette.isDark) .55f else .45f)
                val headStroke = Stroke(2.4f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                val thinStroke = Stroke(1.3f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                extras += {
                    drawPath(head, furC)
                    drawPath(furStrokes, furLineC, style = thinStroke)
                    drawPath(head, outlineC, style = headStroke)
                    drawOval(muzzleC, Offset(cx - headW * .26f, top + headH * .50f), Size(headW * .52f, headH * .36f))
                    drawPath(innerEar, pinkC)
                    val erx = headW * .105f
                    val ery = headH * .17f
                    val ey = top + headH * .44f
                    listOf(cx - headW * .205f, cx + headW * .205f).forEach { ex ->
                        drawOval(eyeC, Offset(ex - erx, ey - ery), Size(erx * 2, ery * 2))
                        drawOval(pupilC, Offset(ex - erx * .34f, ey - ery * .68f), Size(erx * .68f, ery * 1.36f))
                        drawOval(Color.White.copy(alpha = .9f * catAlpha), Offset(ex - erx * .55f, ey - ery * .78f), Size(erx * .34f, ery * .3f))
                    }
                    drawPath(nose, pinkC)
                    drawPath(mouth, outlineC.copy(alpha = .65f), style = thinStroke)
                    drawPath(whiskers, whiskerC, style = thinStroke)
                    drawPath(ledge, outlineC.copy(alpha = .6f), style = Stroke(2.2f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    drawPath(leftPaw, muzzleC)
                    drawPath(leftPaw, outlineC, style = headStroke)
                    drawPath(rightPaw, muzzleC)
                    drawPath(rightPaw, outlineC, style = headStroke)
                    drawPath(toes, outlineC.copy(alpha = .7f), style = thinStroke)
                }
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
        ThemePattern.CHRISTMAS -> {
            // Gold four-point twinkles and specks scattered over the deep pine ground.
            val count = ((w * h) / (58f * unit).let { it * it }).toInt().coerceIn(12, 260)
            repeat(count) {
                val cx = random.nextFloat() * w
                val cy = random.nextFloat() * h
                if (random.nextFloat() < .28f) star(cx, cy, (3f + random.nextFloat() * 3.5f) * unit)
                else fill.addOval(Rect(Offset(cx, cy), (.7f + random.nextFloat() * 1.3f) * unit))
            }
            fillColor = palette.accent.copy(alpha = .55f)
            // Small pine silhouettes tucked along the top edge, drawn in the paper tone so
            // they read as a quiet border motif behind the top bar, never over content.
            val trees = Path()
            val baseY = minOf(h * .16f, 92f * unit)
            var tx = 18f * unit
            while (tx < w) {
                val treeH = (28f + random.nextFloat() * 18f) * unit
                val treeW = treeH * .72f
                val topY = baseY - treeH
                trees.moveTo(tx, topY)
                trees.lineTo(tx - treeW * .32f, topY + treeH * .42f)
                trees.lineTo(tx + treeW * .32f, topY + treeH * .42f)
                trees.close()
                trees.moveTo(tx, topY + treeH * .30f)
                trees.lineTo(tx - treeW / 2, baseY - 4f * unit)
                trees.lineTo(tx + treeW / 2, baseY - 4f * unit)
                trees.close()
                trees.addRect(Rect(Offset(tx - 2f * unit, baseY - 4f * unit), Size(4f * unit, 7f * unit)))
                tx += 64f * unit * (0.85f + random.nextFloat() * .4f)
            }
            val treeColor = palette.paper.copy(alpha = .16f)
            extras += { drawPath(trees, treeColor) }
        }
    }
    val background = palette.background
    val stroke = Stroke(width = lineWidth)
    onDrawBehind {
        if (drawBackground) drawRect(background)
        // 2.5.1.5 毛玻璃洗底 / 2.5.1.6 置底: the paper-toned wash is the bottom frosted layer.
        // Callers that also draw the user picture after this backdrop pass drawGlassWash=false
        // here and apply [themeGlassWash] after the picture instead, so the wash stays inside the
        // background stack (over background+picture, under all content) on every Android version.
        if (palette.glassEnabled && drawGlassWash) drawRect(palette.paper.copy(alpha = glassWashAlpha(palette.glassIntensity)))
        if (!line.isEmpty) drawPath(line, lineColor, style = stroke)
        if (!fill.isEmpty) drawPath(fill, fillColor, style = Fill)
        extras.forEach { it() }
    }
}

/** The current theme's backdrop. */
fun Modifier.themeBackdrop(): Modifier = themeBackdrop(CangxiaPalettes.current)

/**
 * 2.5.1.6 毛玻璃置底: the frosted wash as its own bottom-layer step — draw it AFTER the
 * background colour/pattern and the user picture, still behind every piece of content. On
 * API < 31 this wash alone is the frosted fallback (a translucent veil over the backdrop,
 * honestly not a real blur); on API 31+ it softens the [themeGlassBlur] layer beneath it.
 */
fun Modifier.themeGlassWash(palette: CangxiaPaletteOption): Modifier =
    if (palette.glassEnabled) drawBehind {
        drawRect(palette.paper.copy(alpha = glassWashAlpha(palette.glassIntensity)))
    } else this

/**
 * 2.5.1.5 毛玻璃: real backdrop blur for a custom theme with the switch on. API 31+ only;
 * below that this is a no-op and [themeGlassWash] carries the frosted look. 2.5.1.6 correction:
 * blur wraps the element it is applied to AND its descendants, so this may only be applied to
 * a background-only layer (a content-free backdrop box) — applying it to a container that also
 * holds the screen content blurs the content too, which is the "glass on top" bug. One static
 * backdrop layer, so home scrolling does not re-blur per card.
 */
fun Modifier.themeGlassBlur(palette: CangxiaPaletteOption): Modifier =
    if (palette.glassEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        blur(glassBlurRadiusDp(true, palette.glassIntensity).dp)
    } else this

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
