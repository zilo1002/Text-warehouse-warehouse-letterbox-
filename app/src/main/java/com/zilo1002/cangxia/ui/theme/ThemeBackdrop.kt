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
import androidx.compose.ui.graphics.drawscope.withTransform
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
    CHRISTMAS,
    /** 2.5.5.2 深海灯塔信: stars, a lighthouse with its beam over a small cabin, coast and ripples. */
    LIGHTHOUSE,
    /** 2.5.5.2 落日邮筒: low sun, layered hills, a red postbox, cypress/cabin silhouettes and an olive branch. */
    SUNSET }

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
            // 2.5.5.7: 顶部那排小松树剪影已删——它在真机上读成一条锯齿山线，正是「丑」的来源之一。
            // 2.5.5.5 圣诞最终组合版主页边框：金色细框 + 顶/底松枝垂边 + 顶中央大红蝴蝶结 +
            // 右上双金铃铛 + 左上拐杖糖 + 边角金色雪花（只在边框带，不盖正文）。
            val goldFrame = palette.accent.copy(alpha = .45f)
            val pineLine = Color(0xFF2C5F47).copy(alpha = .85f)
            val berry = Color(0xFFB02334)
            fun sprigBand(baseY: Float, flip: Float): Path {
                val p = Path()
                var x = 6f * unit
                while (x < w - 6f * unit) {
                    val segEnd = minOf(x + 64f * unit, w - 6f * unit)
                    p.moveTo(x, baseY)
                    p.quadraticTo((x + segEnd) / 2, baseY + 18f * unit * flip, segEnd, baseY + 3f * unit * flip)
                    var nx = x + 8f * unit
                    while (nx < segEnd - 4f * unit) {
                        val ny = baseY + 9f * unit * flip * (1f - ((nx - x) / (segEnd - x)).coerceIn(0f, 1f))
                        p.moveTo(nx, ny); p.lineTo(nx - 5f * unit, ny + 6f * unit * flip)
                        p.moveTo(nx, ny); p.lineTo(nx + 5f * unit, ny + 6f * unit * flip)
                        nx += 13f * unit
                    }
                    x = segEnd + 10f * unit
                }
                return p
            }
            val sprigTop = sprigBand(12f * unit, 1f)
            val sprigBottom = sprigBand(h - 12f * unit, -1f)
            val bowCx = w * .5f; val bowCy = 15f * unit; val bowS = 17f * unit
            val bow = Path().apply {
                moveTo(bowCx, bowCy); lineTo(bowCx - bowS, bowCy - bowS * .48f); lineTo(bowCx - bowS * .82f, bowCy + bowS * .28f); close()
                moveTo(bowCx, bowCy); lineTo(bowCx + bowS, bowCy - bowS * .48f); lineTo(bowCx + bowS * .82f, bowCy + bowS * .28f); close()
                moveTo(bowCx - bowS * .16f, bowCy + bowS * .10f); lineTo(bowCx - bowS * .42f, bowCy + bowS * .62f)
                lineTo(bowCx - bowS * .08f, bowCy + bowS * .58f); lineTo(bowCx, bowCy + bowS * .18f); close()
                moveTo(bowCx + bowS * .16f, bowCy + bowS * .10f); lineTo(bowCx + bowS * .42f, bowCy + bowS * .62f)
                lineTo(bowCx + bowS * .08f, bowCy + bowS * .58f); lineTo(bowCx, bowCy + bowS * .18f); close()
            }
            fun bellPath(cx: Float, topY: Float, s: Float): Path = Path().apply {
                moveTo(cx - s * .30f, topY + s * .78f)
                cubicTo(cx - s * .34f, topY + s * .30f, cx - s * .16f, topY + s * .08f, cx, topY + s * .06f)
                cubicTo(cx + s * .16f, topY + s * .08f, cx + s * .34f, topY + s * .30f, cx + s * .30f, topY + s * .78f)
                close()
                addRect(Rect(Offset(cx - s * .44f, topY + s * .72f), Size(s * .88f, s * .16f)))
            }
            val bellL = bellPath(w - 37f * unit, 5f * unit, 22f * unit)
            val bellR = bellPath(w - 14f * unit, 5f * unit, 22f * unit)
            val goldBell = Color(0xFFD9A83C).copy(alpha = .9f)
            // 2.5.5.7 拐杖糖参数：红白分段、挂左框边竖垂（钩心 x=8unit、糖身中心 x=15unit），
            // 离开汉堡图标字形区（x>=20unit），不再与菜单线叠成一团。
            val caneHookCx = 8f * unit
            val caneTop = 36f * unit
            val caneH = 38f * unit
            val caneW = 4.6f * unit
            val caneR = 7f * unit
            val snow = Path()
            for ((sx, sy) in listOf(.06f to .10f, .94f to .88f, .06f to .9f, .94f to .12f)) {
                val cx = w * sx; val cy = h * sy; val r = 9f * unit
                for (a in 0 until 6) {
                    val ang = a * PI.toFloat() / 3f
                    snow.moveTo(cx, cy); snow.lineTo(cx + cos(ang) * r, cy + sin(ang) * r)
                    snow.moveTo(cx + cos(ang) * r * .55f, cy + sin(ang) * r * .55f)
                    snow.lineTo(cx + cos(ang + .7f) * r * .35f, cy + sin(ang + .7f) * r * .35f)
                    snow.moveTo(cx + cos(ang) * r * .55f, cy + sin(ang) * r * .55f)
                    snow.lineTo(cx + cos(ang - .7f) * r * .35f, cy + sin(ang - .7f) * r * .35f)
                }
            }
            val frameInset = 10f * unit
            extras += {
                // 2.5.5.6 夜雪加深：下半深雪夜渐变 + 顶中央蝴蝶结暖晕（低透明，只在边带与底沿）。
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Transparent, Color(0xFF0A1F18).copy(alpha = .35f)),
                        startY = h * .35f, endY = h,
                    ),
                    Offset(0f, 0f), Size(w, h),
                )
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0xFFD9A83C).copy(alpha = .14f), Color.Transparent),
                        center = Offset(bowCx, bowCy), radius = 180f * unit,
                    ),
                    180f * unit, Offset(bowCx, bowCy),
                )
                // 金框三层：外发光宽边 + 主框 + 内细框。
                drawRect(goldFrame.copy(alpha = .18f), Offset(frameInset - 3f * unit, frameInset - 3f * unit), Size(w - (frameInset - 3f * unit) * 2, h - (frameInset - 3f * unit) * 2), style = Stroke(3f * unit))
                drawRect(goldFrame, Offset(frameInset, frameInset), Size(w - frameInset * 2, h - frameInset * 2), style = Stroke(1.4f * unit))
                drawRect(goldFrame.copy(alpha = .3f), Offset(frameInset + 4f * unit, frameInset + 4f * unit), Size(w - (frameInset + 4f * unit) * 2, h - (frameInset + 4f * unit) * 2), style = Stroke(1f * unit))
                // 松枝垂边三调：落影 + 本色 + 上方高光（光自上）。
                withTransform({ translate(0f, 2f * unit) }) {
                    drawPath(sprigTop, Color.Black.copy(alpha = .3f), style = Stroke(2.2f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    drawPath(sprigBottom, Color.Black.copy(alpha = .3f), style = Stroke(2.2f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                drawPath(sprigTop, pineLine, style = Stroke(1.8f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                drawPath(sprigBottom, pineLine, style = Stroke(1.8f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                val pineHi = Color(0xFF5E9A6E).copy(alpha = .45f)
                withTransform({ translate(0f, -1.5f * unit) }) {
                    drawPath(sprigTop, pineHi, style = Stroke(1f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    drawPath(sprigBottom, pineHi, style = Stroke(1f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                // 2.5.5.7 松枝垂边上的红果与暖灯点：沿垂弧落点，只在顶/底边框带里，先于蝴蝶结与铃铛绘制。
                var dotX = 16f * unit
                var dotI = 0
                while (dotX < w - 12f * unit) {
                    val sag = 10f * unit + 7f * unit * kotlin.math.abs(kotlin.math.sin(dotX / (64f * unit) * PI.toFloat()))
                    drawCircle(if (dotI % 2 == 0) berry.copy(alpha = .8f) else goldBell.copy(alpha = .7f), 1.9f * unit, Offset(dotX, 12f * unit + sag))
                    drawCircle(if (dotI % 2 == 0) berry.copy(alpha = .7f) else goldBell.copy(alpha = .6f), 1.9f * unit, Offset(dotX + 20f * unit, h - 12f * unit - sag))
                    dotX += 34f * unit; dotI++
                }
                // 大蝴蝶结：落影 + 酒红渐变 + 褶皱与顶边高光 + 结扣高光。
                withTransform({ translate(2f * unit, 3f * unit) }) { drawPath(bow, Color.Black.copy(alpha = .25f)) }
                val bowBrush = Brush.linearGradient(
                    listOf(
                        berry.copy(red = berry.red + (1f - berry.red) * .25f, green = berry.green + (1f - berry.green) * .25f, blue = berry.blue + (1f - berry.blue) * .25f),
                        berry,
                        berry.copy(red = berry.red * .78f, green = berry.green * .78f, blue = berry.blue * .78f),
                    ),
                    start = Offset(bowCx - bowS, bowCy - bowS * .5f), end = Offset(bowCx + bowS * .8f, bowCy + bowS * .6f),
                )
                drawPath(bow, bowBrush)
                val bowFold = berry.copy(red = berry.red * .55f, green = berry.green * .55f, blue = berry.blue * .55f, alpha = .35f)
                drawLine(bowFold, Offset(bowCx, bowCy), Offset(bowCx - bowS * .8f, bowCy - bowS * .18f), 1.2f * unit)
                drawLine(bowFold, Offset(bowCx, bowCy), Offset(bowCx + bowS * .8f, bowCy - bowS * .18f), 1.2f * unit)
                drawLine(bowFold, Offset(bowCx, bowCy + bowS * .08f), Offset(bowCx - bowS * .3f, bowCy + bowS * .52f), 1.2f * unit)
                drawLine(bowFold, Offset(bowCx, bowCy + bowS * .08f), Offset(bowCx + bowS * .3f, bowCy + bowS * .52f), 1.2f * unit)
                val bowSheen = Color.White.copy(alpha = .3f)
                drawLine(bowSheen, Offset(bowCx - bowS * .85f, bowCy - bowS * .4f), Offset(bowCx - bowS * .12f, bowCy - bowS * .1f), 1.2f * unit)
                drawLine(bowSheen, Offset(bowCx + bowS * .12f, bowCy - bowS * .1f), Offset(bowCx + bowS * .85f, bowCy - bowS * .4f), 1.2f * unit)
                drawCircle(berry.copy(red = berry.red * .72f, green = berry.green * .72f, blue = berry.blue * .72f), 5f * unit, Offset(bowCx, bowCy))
                drawCircle(Color.White.copy(alpha = .3f), 1.6f * unit, Offset(bowCx - 1.5f * unit, bowCy - 1.5f * unit))
                // 2.5.5.7 双铃铛：等大等高、底座对齐，跨右上框角；裙边横线 + 铃舌 + 顶环，两铃间系小红蝴蝶结。
                drawOval(Color.Black.copy(alpha = .2f), Offset(w - 47f * unit, 24f * unit), Size(20f * unit, 4f * unit))
                drawOval(Color.Black.copy(alpha = .2f), Offset(w - 24f * unit, 24f * unit), Size(20f * unit, 4f * unit))
                val bellBrush = Brush.verticalGradient(
                    listOf(Color(0xFFE9C96A).copy(alpha = .95f), goldBell, Color(0xFFB98A22).copy(alpha = .95f)),
                    startY = 5f * unit, endY = 26f * unit,
                )
                drawPath(bellL, bellBrush); drawPath(bellR, bellBrush)
                drawRect(Color(0xFF9A7418).copy(alpha = .55f), Offset(w - 37f * unit - 9.5f * unit, 21f * unit), Size(19f * unit, 3.4f * unit))
                drawRect(Color(0xFF9A7418).copy(alpha = .55f), Offset(w - 14f * unit - 9.5f * unit, 21f * unit), Size(19f * unit, 3.4f * unit))
                drawCircle(Color(0xFF8A6414), 2.8f * unit, Offset(w - 37f * unit, 26.5f * unit))
                drawCircle(Color(0xFF8A6414), 2.8f * unit, Offset(w - 14f * unit, 26.5f * unit))
                drawOval(Color.White.copy(alpha = .45f), Offset(w - 42f * unit, 10f * unit), Size(3.6f * unit, 9f * unit))
                drawOval(Color.White.copy(alpha = .45f), Offset(w - 19f * unit, 10f * unit), Size(3.6f * unit, 9f * unit))
                drawCircle(goldBell, 2.6f * unit, Offset(w - 37f * unit, 5f * unit), style = Stroke(1.8f * unit))
                drawCircle(goldBell, 2.6f * unit, Offset(w - 14f * unit, 5f * unit), style = Stroke(1.8f * unit))
                val bbCx = w - 25.5f * unit; val bbCy = 4.5f * unit; val bbS = 8f * unit
                val bbBrush = Brush.linearGradient(listOf(berry.copy(alpha = .92f), berry.copy(alpha = .78f)), start = Offset(bbCx - bbS, bbCy - bbS * .5f), end = Offset(bbCx + bbS, bbCy + bbS * .3f))
                val bbL = Path().apply { moveTo(bbCx, bbCy); lineTo(bbCx - bbS, bbCy - bbS * .5f); lineTo(bbCx - bbS * .8f, bbCy + bbS * .3f); close() }
                val bbR = Path().apply { moveTo(bbCx, bbCy); lineTo(bbCx + bbS, bbCy - bbS * .5f); lineTo(bbCx + bbS * .8f, bbCy + bbS * .3f); close() }
                drawPath(bbL, bbBrush); drawPath(bbR, bbBrush)
                drawCircle(berry, 2.4f * unit, Offset(bbCx, bbCy))
                // 2.5.5.7 拐杖糖：黑影垫底一遍、红白分段本色一遍，挂左框边垂下（离开汉堡图标）。
                val caneCream = Color(0xFFFFF6E0)
                for ((ox, oy, shadow) in listOf(Triple(1.8f * unit, 1.8f * unit, true), Triple(0f, 0f, false))) {
                    fun caneCol(i: Int): Color = if (shadow) Color.Black.copy(alpha = .18f) else if (i % 2 == 0) berry.copy(alpha = .92f) else caneCream.copy(alpha = .95f)
                    val segH = (caneH - caneR) / 6f
                    for (i in 0 until 6) {
                        drawRect(caneCol(i), Offset(caneHookCx + caneR - caneW / 2 + ox, caneTop + caneR + i * segH + oy), Size(caneW, segH + 1f))
                    }
                    for (i in 0 until 5) {
                        drawArc(color = caneCol(i), startAngle = 180f + i * 36f, sweepAngle = 36f, useCenter = false, topLeft = Offset(caneHookCx - caneR + ox, caneTop + oy), size = Size(caneR * 2, caneR * 2), style = Stroke(caneW, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    }
                }
                // 雪花光晕垫在雪花下。
                for ((sx, sy) in listOf(.06f to .10f, .94f to .88f, .06f to .9f, .94f to .12f)) {
                    drawCircle(goldFrame.copy(alpha = .10f), 16f * unit, Offset(w * sx, h * sy))
                }
                drawPath(snow, goldFrame, style = Stroke(1.4f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
        }
        ThemePattern.LIGHTHOUSE -> {
            // Cream stars over the deep indigo night; the lighthouse scene itself is drawn in extras.
            val count = ((w * h) / (72f * unit).let { it * it }).toInt().coerceIn(10, 240)
            repeat(count) {
                val cx = random.nextFloat() * w
                val cy = random.nextFloat() * h
                if (random.nextFloat() < .25f) star(cx, cy, (2.6f + random.nextFloat() * 3f) * unit)
                else fill.addOval(Rect(Offset(cx, cy), (.7f + random.nextFloat() * 1.2f) * unit))
            }
            fillColor = palette.ink.copy(alpha = .55f)
            val towerX = w * .13f
            val towerTop = h * .06f
            val towerH = minOf(h * .24f, 155f * unit)
            val towerBase = towerTop + towerH
            val topHalf = 13f * unit
            val baseHalf = 22f * unit
            fun halfAt(frac: Float): Float = topHalf + (baseHalf - topHalf) * frac
            val tower = Path().apply {
                moveTo(towerX - topHalf, towerTop); lineTo(towerX + topHalf, towerTop)
                lineTo(towerX + baseHalf, towerBase); lineTo(towerX - baseHalf, towerBase); close()
            }
            fun band(f1: Float, f2: Float): Path {
                val y1 = towerTop + towerH * f1; val y2 = towerTop + towerH * f2
                return Path().apply {
                    moveTo(towerX - halfAt(f1), y1); lineTo(towerX + halfAt(f1), y1)
                    lineTo(towerX + halfAt(f2), y2); lineTo(towerX - halfAt(f2), y2); close()
                }
            }
            val bandLow = band(.34f, .50f)
            val bandHigh = band(.68f, .84f)
            val lampW = 34f * unit; val lampH = 17f * unit
            val lampLeft = towerX - lampW / 2; val lampTop = towerTop - lampH
            val lamp = Rect(Offset(lampLeft, lampTop), Size(lampW, lampH))
            val roof = Path().apply {
                moveTo(lampLeft - 5f * unit, lampTop); lineTo(towerX, lampTop - 13f * unit)
                lineTo(lampLeft + lampW + 5f * unit, lampTop); close()
            }
            val cabinBase = towerBase
            val cabinX = towerX + baseHalf + 26f * unit; val cabinY = cabinBase - 24f * unit
            val cabinW = 54f * unit; val cabinH = 24f * unit
            val cabinRoof = Path().apply {
                moveTo(cabinX - 5f * unit, cabinY); lineTo(cabinX + cabinW / 2, cabinY - 14f * unit)
                lineTo(cabinX + cabinW + 5f * unit, cabinY); close()
            }
            val windows = Path().apply {
                addRect(Rect(Offset(cabinX + 9f * unit, cabinY + 9f * unit), Size(9f * unit, 9f * unit)))
                addRect(Rect(Offset(cabinX + cabinW - 19f * unit, cabinY + 9f * unit), Size(9f * unit, 9f * unit)))
            }
            // 2.5.5.8 设计稿下部：夜海小屋倒影——左岸低丘上一座亮窗小屋，窗光倒映在海面，海平线一道微光。
            val coastY = h * .84f
            val coast = Path().apply {
                moveTo(0f, coastY + 10f * unit)
                cubicTo(w * .10f, coastY - 6f * unit, w * .26f, coastY - 10f * unit, w * .40f, coastY + 4f * unit)
                quadraticTo(w * .46f, coastY + 9f * unit, w * .52f, coastY + 10f * unit)
                lineTo(0f, coastY + 12f * unit); close()
            }
            val sea = Path().apply { addRect(Rect(Offset(0f, coastY + 8f * unit), Size(w, h - coastY - 8f * unit))) }
            val homeX = w * .10f; val homeBase = coastY + 2f * unit; val homeW = 46f * unit; val homeH = 22f * unit
            val home = Path().apply {
                addRect(Rect(Offset(homeX, homeBase - homeH), Size(homeW, homeH)))
                moveTo(homeX - 5f * unit, homeBase - homeH); lineTo(homeX + homeW * .42f, homeBase - homeH - 15f * unit)
                lineTo(homeX + homeW + 5f * unit, homeBase - homeH); close()
            }
            val homeWindows = Path().apply {
                addRect(Rect(Offset(homeX + 8f * unit, homeBase - homeH + 7f * unit), Size(8f * unit, 9f * unit)))
                addRect(Rect(Offset(homeX + 22f * unit, homeBase - homeH + 7f * unit), Size(8f * unit, 9f * unit)))
            }
            val reflections = Path().apply {
                var ry = coastY + 16f * unit; var k = 0
                while (ry < h - 6f * unit && k < 9) {
                    val half = (10f - k).coerceAtLeast(3f) * unit
                    for (wx in listOf(homeX + 12f * unit, homeX + 26f * unit)) { moveTo(wx - half, ry); lineTo(wx + half, ry) }
                    ry += 9f * unit; k++
                }
            }
            val shimmer = Path().apply {
                for (k in 0 until 10) {
                    val sy = coastY + (20f + k * 11f) * unit
                    if (sy > h) break
                    val sx = w * (.45f + ((k * 29) % 50) / 100f)
                    moveTo(sx, sy); lineTo(sx + 22f * unit, sy)
                }
            }
            val ripples = Path().apply {
                val rx = w * .72f; val ry0 = h * .34f
                for (i in 0..2) {
                    val ry = ry0 + i * 20f * unit; val rw = (34f + i * 10f) * unit
                    moveTo(rx - rw, ry)
                    quadraticTo(rx, ry - 8f * unit, rx + rw, ry)
                }
            }
            val beam = Path().apply {
                val lx = towerX; val ly = lampTop + lampH / 2
                moveTo(lx, ly); lineTo(w * .64f, ly + towerH * .55f); lineTo(w * .64f, ly - 12f * unit); close()
            }
            val cream = palette.ink
            val dark = Color(0xFF0A1428)
            val warm = Color(0xFFF3D488)
            val rippleStroke = Stroke(2f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val reflectionStroke = Stroke(2.2f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val beamBrush = Brush.horizontalGradient(
                colors = listOf(warm.copy(alpha = .40f), warm.copy(alpha = 0f)),
                startX = towerX, endX = w * .64f,
            )
            extras += {
                drawPath(beam, beamBrush)
                drawPath(sea, Color(0xFF0B1630).copy(alpha = .92f))
                drawRect(
                    Brush.verticalGradient(listOf(warm.copy(alpha = .18f), Color.Transparent), startY = coastY + 6f * unit, endY = coastY + 30f * unit),
                    Offset(0f, coastY + 6f * unit), Size(w, 24f * unit),
                )
                drawPath(shimmer, Color(0xFFA9BBDD).copy(alpha = .25f), style = reflectionStroke)
                drawPath(coast, dark)
                drawPath(home, dark)
                drawPath(homeWindows, warm)
                drawPath(reflections, warm.copy(alpha = .45f), style = reflectionStroke)
                drawPath(tower, cream)
                drawPath(bandLow, palette.accent)
                drawPath(bandHigh, palette.accent)
                drawRect(dark, lamp.topLeft, lamp.size)
                drawRect(warm, Offset(lampLeft + lampW * .32f, lampTop + lampH * .25f), Size(lampW * .36f, lampH * .5f))
                drawPath(roof, dark)
                drawRect(dark, Offset(cabinX, cabinY), Size(cabinW, cabinH))
                drawPath(cabinRoof, dark)
                drawPath(windows, warm)
                drawPath(ripples, cream.copy(alpha = .45f), style = rippleStroke)
            }
        }
        ThemePattern.SUNSET -> {
            // 2.5.5.8 按设计稿：落日山丘与红邮筒在上部（标题区后面、第一张卡片压在景上），
            // 左上一枝落叶；下部只留一道矮山丘和左下枝叶，焦橙圆钮压在其上。中间是桃奶油纸底。
            val sunR = minOf(w, h) * .07f
            val sunC = Offset(w * .50f, h * .165f)
            fun ridge(topY: Float, amp: Float, phase: Float, depth: Float): Path {
                val path = Path()
                path.moveTo(0f, topY + depth); path.lineTo(0f, topY + sin(phase) * amp)
                var x = 0f; var i = 0
                while (x < w) {
                    val nx = minOf(w, x + w * .18f)
                    path.quadraticTo(x + w * .09f, topY + sin(phase + (i + 1) * 1.7f) * amp, nx, topY + sin(phase + (i + 2) * 1.7f) * amp * .6f)
                    x = nx; i++
                }
                path.lineTo(w, topY + depth); path.close()
                return path
            }
            val skyTop = 0f; val skyBottom = h * .24f
            val farHill = ridge(h * .175f, 9f * unit, .4f, h * .10f)
            val midHill = ridge(h * .200f, 10f * unit, 2.1f, h * .08f)
            val nearHill = ridge(h * .225f, 8f * unit, 4.0f, h * .06f)
            val lowHillA = ridge(h * .905f, 10f * unit, 1.2f, h * .2f)
            val lowHillB = ridge(h * .935f, 8f * unit, 3.3f, h * .2f)
            val postW = 40f * unit; val postX = w * .80f - postW / 2; val postBase = h * .228f; val postH = 76f * unit
            val postTop = postBase - postH; val postShoulder = postTop + postW * .55f
            val postbox = Path().apply {
                moveTo(postX, postBase); lineTo(postX, postShoulder)
                quadraticTo(postX, postTop, postX + postW / 2, postTop)
                quadraticTo(postX + postW, postTop, postX + postW, postShoulder)
                lineTo(postX + postW, postBase); close()
            }
            val capBand = Rect(Offset(postX - 3f * unit, postShoulder - 2f * unit), Size(postW + 6f * unit, 6f * unit))
            val slot = Rect(Offset(postX + postW * .18f, postShoulder + 10f * unit), Size(postW * .64f, 6f * unit))
            val letter = Rect(Offset(postX + postW * .26f, postShoulder + 6f * unit), Size(postW * .48f, 9f * unit))
            val door = Path().apply {
                addRect(Rect(Offset(postX + postW * .18f, postShoulder + 24f * unit), Size(postW * .64f, postBase - postShoulder - 30f * unit)))
            }
            val cypresses = Path().apply {
                fun tree(cx: Float, base: Float, th: Float, tw: Float) {
                    moveTo(cx, base - th)
                    quadraticTo(cx - tw / 2, base - th * .45f, cx - tw * .18f, base)
                    lineTo(cx + tw * .18f, base)
                    quadraticTo(cx + tw / 2, base - th * .45f, cx, base - th); close()
                }
                tree(w * .93f, h * .215f, 46f * unit, 12f * unit)
                tree(w * .30f, h * .200f, 30f * unit, 9f * unit)
                tree(w * .88f, h * .93f, 40f * unit, 11f * unit)
            }
            val branch = Path().apply {
                moveTo(w * .015f, h * .02f)
                quadraticTo(w * .10f, h * .05f, w * .20f, h * .085f)
            }
            val farC = Color(0xFFEDB27A); val midC = Color(0xFFE0935B); val nearC = Color(0xFFC9703F)
            val postC = Color(0xFFC0392B); val postDark = Color(0xFF8E2A1F); val creamC = Color(0xFFFFF3D6)
            val oliveC = Color(0xFF77743A); val leafC = Color(0xFFC98A5A)
            val branchStroke = Stroke(2.2f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val doorStroke = Stroke(1.4f * unit, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val paperBg = palette.background
            extras += {
                // 晚霞：上部暖粉→桃色，向下化进纸底。
                drawRect(
                    Brush.verticalGradient(listOf(Color(0xFFF4B89A).copy(alpha = .55f), Color(0xFFF9CF96).copy(alpha = .35f), Color.Transparent), startY = skyTop, endY = skyBottom),
                    Offset(0f, skyTop), Size(w, skyBottom - skyTop),
                )
                drawCircle(Color(0xFFFFE7B0).copy(alpha = .55f), sunR * 1.6f, sunC)
                drawCircle(Color(0xFFFDD88A), sunR, sunC)
                drawPath(farHill, farC.copy(alpha = .85f))
                drawPath(cypresses, oliveC.copy(alpha = .85f))
                drawPath(midHill, midC.copy(alpha = .92f))
                drawPath(postbox, postC)
                drawRect(postDark, capBand.topLeft, capBand.size)
                drawRect(postDark.copy(alpha = .8f), slot.topLeft, slot.size)
                drawRect(creamC, letter.topLeft, letter.size)
                drawLine(postC.copy(alpha = .7f), Offset(letter.left, letter.top), Offset(letter.center.x, letter.center.y), 1f * unit)
                drawLine(postC.copy(alpha = .7f), Offset(letter.right, letter.top), Offset(letter.center.x, letter.center.y), 1f * unit)
                drawPath(door, postDark.copy(alpha = .55f), style = doorStroke)
                drawRect(Color.White.copy(alpha = .18f), Offset(postX + 4f * unit, postShoulder), Size(4f * unit, postBase - postShoulder - 4f * unit))
                drawPath(nearHill, nearC.copy(alpha = .95f))
                // 上部山丘底缘化进纸底，卡片之间露出的是桃奶油纸而不是一整片橙。
                drawRect(
                    Brush.verticalGradient(listOf(paperBg.copy(alpha = 0f), paperBg), startY = h * .235f, endY = h * .30f),
                    Offset(0f, h * .235f), Size(w, h * .065f + 1f),
                )
                drawPath(lowHillA, farC.copy(alpha = .75f))
                drawPath(lowHillB, midC.copy(alpha = .85f))
                drawPath(branch, leafC, style = branchStroke)
                for (i in 0..6) {
                    val f = i / 6f
                    val lx = w * .015f + (w * .185f) * f
                    val ly = h * .02f + (h * .065f) * f * f + 8f * unit * f
                    val leafW = 22f * unit; val leafH = 8f * unit
                    val side = if (i % 2 == 0) -1f else 1f
                    withTransform({ rotate(side * 38f, Offset(lx, ly)) }) {
                        drawOval(leafC.copy(alpha = .85f), Offset(lx + side * 4f * unit - leafW / 2, ly - leafH / 2), Size(leafW, leafH))
                    }
                }
                // 左下枝叶（落在低丘上）
                for (j in 0..4) {
                    val lx = w * .05f + j * 7f * unit
                    val ly = h * .93f - j * 9f * unit
                    val side = if (j % 2 == 0) -1f else 1f
                    withTransform({ rotate(side * 40f - 20f, Offset(lx, ly)) }) {
                        drawOval(oliveC.copy(alpha = .8f), Offset(lx - 9f * unit, ly - 3.5f * unit), Size(18f * unit, 7f * unit))
                    }
                }
            }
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
