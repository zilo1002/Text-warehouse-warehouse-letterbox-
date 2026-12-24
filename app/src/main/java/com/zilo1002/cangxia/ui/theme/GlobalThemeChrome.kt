package com.zilo1002.cangxia.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 2.5.2.8 四套可下载全局主题的专用 chrome 层。
 * 全部按 palette key 门控，其它主题不进任何分支。设计色板里只用于装饰/描边/危险色的值
 * 以常量保留（PlushStarBlueDesign / NeoEmphasis 等），不替换 palette 的 accent/accentDark 字段——
 * 后者要守 CangxiaPalettesTest 的 4.5 对比度断言（正文/强调可读性优先，装饰走专用色）。
 */

val CangxiaPaletteOption.isChristmasB: Boolean get() = key == "christmas_b"
val CangxiaPaletteOption.isDeskCreamPink: Boolean get() = key == "desk_cream_pink"
val CangxiaPaletteOption.isPlushStarBlue: Boolean get() = key == "plush_star_blue"
val CangxiaPaletteOption.isNeoBrutalism: Boolean get() = key == "neo_brutalism"
/** 2.5.5.3 落日邮筒: 可下载全局主题（2.5.5.2 曾按内置系列做，本人纠正后改口径），卡片顶部带胶带条（见 [sceneCardTape]）。 */
val CangxiaPaletteOption.isSunsetPostbox: Boolean get() = key == "sunset_postbox"
/** 2.5.5.3 深海灯塔信: 可下载全局主题（2.5.5.2 曾按内置系列做，本人纠正后改口径），卡片左侧条纹走 card.stripe，本标记供纸面/背景门控共用。 */
val CangxiaPaletteOption.isLighthouseLetter: Boolean get() = key == "lighthouse_letter"

/** True for the four 2.5.2.8 downloadable global themes that carry a dedicated chrome layer. */
val CangxiaPaletteOption.hasGlobalThemeChrome: Boolean
    get() = isChristmasB || isDeskCreamPink || isPlushStarBlue || isNeoBrutalism

/** 上班猫奶油粉 · 设计色（档案卡边、粘性便签、选中玫瑰）。 */
val DeskHandPink = Color(0xFFE8AEB4)
val DeskRose = Color(0xFFD87884)
val DeskRoseDeep = Color(0xFFA63C4E)
val DeskStickyYellow = Color(0xFFF8ECC3)
val DeskMistBlue = Color(0xFF93AEBE)

/** 毛绒星际蓝 · 设计色（星蓝填充、深海蓝强调、耳粉）。 */
val PlushStarBlueDesign = Color(0xFF3D7DD8)
val PlushDeepSea = Color(0xFF1E3A78)
val PlushEarPink = Color(0xFFF59BB8)
val PlushMilky = Color(0xFFE3F1FD)

/** 新粗野主义 · 设计色（强调红、键面黄、描边黑）。 */
val NeoEmphasis = Color(0xFFE04F2E)
val NeoKeyYellow = Color(0xFFFFD23F)
val NeoOutline = Color(0xFF141414)

/** 2.5.5.4 深海灯塔信设计色：编辑页薄荷次强调（效果图底栏调色盘与 Save 旁图标）。 */
val LighthouseMint = Color(0xFFA9DFC0)
/** 2.5.5.4 深海灯塔信 Save 胶囊底：珊瑚加深到白字对比达标（原珊瑚 #E77E72 上白字约2.9，按既定>=4.5不冒充，取深珊瑚）。 */
val LighthouseSaveBg = Color(0xFFB83A2E)
/** 2.5.5.4 落日邮筒设计色：编辑页橄榄枝绿（效果图底栏图标描边）。 */
val SunsetOlive = Color(0xFF77743A)
/** 2.5.5.5 夜雪松金设计色：浆果红与亮松绿（效果图蝴蝶结/松枝/猩红挂饰）。 */
val ChristmasBerry = Color(0xFFB02334)
val ChristmasPineLight = Color(0xFF2C5F47)
/** 2.5.5.6 圣诞质感富化：装饰色加深/提亮（只用于 Canvas 装饰层，不碰 palette 可读性字段）。 */
private fun Color.shaded(f: Float) = copy(red = red * f, green = green * f, blue = blue * f)
private fun Color.lightened(f: Float) = copy(red = red + (1f - red) * f, green = green + (1f - green) * f, blue = blue + (1f - blue) * f)

/** 场景全局主题（B/D，圣诞在下一批并入）的抽屉选中/未选配色，纯函数供抽屉与单测共用。 */
data class SceneDrawerColors(
    val selectedContainer: Color,
    val unselectedContainer: Color,
    val selectedText: Color,
    val unselectedText: Color,
    val selectedIcon: Color,
    val unselectedIcon: Color,
)

fun sceneDrawerColors(palette: CangxiaPaletteOption): SceneDrawerColors? = when {
    palette.isLighthouseLetter -> SceneDrawerColors(
        selectedContainer = palette.paper,
        unselectedContainer = Color.Transparent,
        selectedText = palette.ink,
        unselectedText = palette.ink,
        selectedIcon = palette.ink,
        unselectedIcon = palette.muted,
    )
    palette.isSunsetPostbox -> SceneDrawerColors(
        selectedContainer = palette.accent,
        unselectedContainer = Color.Transparent,
        selectedText = palette.card.onAccent ?: Color.White,
        unselectedText = palette.ink,
        selectedIcon = palette.card.onAccent ?: Color.White,
        unselectedIcon = palette.ink,
    )
    // 2.5.5.5 圣诞最终组合版：深松绿菜单面（menuSurface）上未选奶油字，选中金胶囊配深字——
    // 此前面落奶油 paper + 深棕 ink，左菜单看起来没换主题。
    palette.isChristmasB -> SceneDrawerColors(
        selectedContainer = palette.accent,
        unselectedContainer = Color.Transparent,
        selectedText = palette.card.onAccent ?: Color(0xFF2E2110),
        unselectedText = palette.effectiveBackdropInk,
        selectedIcon = palette.card.onAccent ?: Color(0xFF2E2110),
        unselectedIcon = palette.effectiveBackdropInk,
    )
    else -> null
}


/** 2.5.5.6 圣诞纸面质感：暖黄光晕 + 底部暖洗 + 边缘暗角 + 确定性纸纹颗粒（低透明，不压正文对比）。 */
internal fun DrawScope.drawChristmasPaperTexture(w: Float, h: Float) {
    drawRect(
        Brush.radialGradient(
            listOf(Color(0xFFD9A83C).copy(alpha = .10f), Color.Transparent),
            center = Offset(w * .5f, 0f), radius = w * .7f,
        ),
        Offset(0f, 0f), Size(w, h),
    )
    drawRect(
        Brush.verticalGradient(
            listOf(Color.Transparent, Color(0xFF8F6B3D).copy(alpha = .06f)),
            startY = h * .5f, endY = h,
        ),
        Offset(0f, 0f), Size(w, h),
    )
    drawRect(
        Brush.horizontalGradient(
            listOf(
                Color(0xFF8F6B3D).copy(alpha = .05f), Color.Transparent,
                Color.Transparent, Color(0xFF8F6B3D).copy(alpha = .05f),
            ),
            startX = 0f, endX = w,
        ),
        Offset(0f, 0f), Size(w, h),
    )
    for (i in 0 until 140) {
        val fx = ((i * 53) % 97) / 97f
        val fy = ((i * 97 + 31) % 89) / 89f
        drawCircle(
            if (i % 2 == 0) Color(0xFF8F6B3D).copy(alpha = .05f) else Color(0xFFD9A83C).copy(alpha = .06f),
            1.dp.toPx(), Offset(w * fx, h * fy),
        )
    }
}

/** 2.5.5.6 圣诞阅读页暖晕：垫在邮票区后层（阅读页是滚动列，整页纸纹只集中在邮票一带）。 */
@Composable
fun ChristmasReadingGlow(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawChristmasPaperTexture(size.width, size.height)
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFD9A83C).copy(alpha = .12f), Color.Transparent),
                center = Offset(size.width * .82f, size.height * .4f), radius = size.width * .55f,
            ),
            size.width * .55f, Offset(size.width * .82f, size.height * .4f),
        )
    }
}

/** 2.5.5.5 松枝一束：横茎 + 两侧斜针（原创 Canvas，供圣诞主页边框/编辑顶饰复用）。 */
private fun DrawScope.drawPineSprig(cx: Float, cy: Float, len: Float, color: Color) {
    val x0 = cx - len / 2; val x1 = cx + len / 2
    val cap = androidx.compose.ui.graphics.StrokeCap.Round
    fun stemPath(dy: Float) = Path().apply {
        moveTo(x0, cy + dy); quadraticTo(cx, cy - len * .10f + dy, x1, cy + len * .06f + dy)
    }
    // 2.5.5.6 松枝三调：落影茎 + 本色茎 + 高光茎，针叶同样三层（效果图的松枝厚度感）。
    drawPath(stemPath(len * .045f), Color.Black.copy(alpha = .28f), style = Stroke(2.4.dp.toPx(), cap = cap))
    drawPath(stemPath(0f), color, style = Stroke(2.dp.toPx(), cap = cap))
    drawPath(stemPath(-len * .03f), color.lightened(.3f).copy(alpha = .6f), style = Stroke(.9.dp.toPx(), cap = cap))
    for (i in 0..6) {
        val t = i / 6f
        val bx = x0 + (x1 - x0) * t
        val by = cy - len * .10f * sin(t * PI.toFloat()) + len * .03f
        val nl = len * .20f * (0.55f + 0.45f * sin(t * PI.toFloat()))
        val shx = 1.5.dp.toPx(); val shy = 2.dp.toPx(); val ho = .7.dp.toPx()
        drawLine(color.shaded(.45f).copy(alpha = .45f), Offset(bx + shx, by + shy), Offset(bx - nl * .38f + shx, by + nl + shy), 1.6.dp.toPx())
        drawLine(color.shaded(.45f).copy(alpha = .45f), Offset(bx + shx, by + shy), Offset(bx + nl * .38f + shx, by + nl + shy), 1.6.dp.toPx())
        drawLine(color, Offset(bx, by), Offset(bx - nl * .38f, by + nl), 1.4.dp.toPx())
        drawLine(color, Offset(bx, by), Offset(bx + nl * .38f, by + nl), 1.4.dp.toPx())
        drawLine(color.lightened(.4f).copy(alpha = .5f), Offset(bx - ho, by - ho), Offset(bx - nl * .38f - ho, by + nl - ho), .8.dp.toPx())
        drawLine(color.lightened(.4f).copy(alpha = .5f), Offset(bx - ho, by - ho), Offset(bx + nl * .38f - ho, by + nl - ho), .8.dp.toPx())
    }
}

/** 2.5.5.5 大蝴蝶结：双环 + 结 + 垂带（圣诞主页顶中央 / 编辑礼物上）。 */
private fun DrawScope.drawBowShape(cx: Float, cy: Float, s: Float, color: Color) {
    val left = Path().apply {
        moveTo(cx, cy); lineTo(cx - s, cy - s * .48f); lineTo(cx - s * .82f, cy + s * .28f); close()
    }
    val right = Path().apply {
        moveTo(cx, cy); lineTo(cx + s, cy - s * .48f); lineTo(cx + s * .82f, cy + s * .28f); close()
    }
    val tailL = Path().apply {
        moveTo(cx - s * .16f, cy + s * .10f); lineTo(cx - s * .42f, cy + s * .62f)
        lineTo(cx - s * .08f, cy + s * .58f); lineTo(cx, cy + s * .18f); close()
    }
    val tailR = Path().apply {
        moveTo(cx + s * .16f, cy + s * .10f); lineTo(cx + s * .42f, cy + s * .62f)
        lineTo(cx + s * .08f, cy + s * .58f); lineTo(cx, cy + s * .18f); close()
    }
    // 2.5.5.6 蝴蝶结：整体落影 + 斜向渐变丝带 + 褶皱线 + 上缘高光。
    withTransform({ translate(s * .06f, s * .10f) }) {
        drawPath(left, Color.Black.copy(alpha = .22f), style = Fill); drawPath(right, Color.Black.copy(alpha = .22f), style = Fill)
        drawPath(tailL, Color.Black.copy(alpha = .22f), style = Fill); drawPath(tailR, Color.Black.copy(alpha = .22f), style = Fill)
    }
    val brush = Brush.linearGradient(
        listOf(color.lightened(.28f), color, color.shaded(.78f)),
        start = Offset(cx - s, cy - s * .5f), end = Offset(cx + s * .8f, cy + s * .62f),
    )
    drawPath(left, brush, style = Fill); drawPath(right, brush, style = Fill)
    drawPath(tailL, brush, style = Fill); drawPath(tailR, brush, style = Fill)
    val fold = color.shaded(.55f).copy(alpha = .35f)
    drawLine(fold, Offset(cx, cy), Offset(cx - s * .78f, cy - s * .18f), s * .045f)
    drawLine(fold, Offset(cx, cy), Offset(cx + s * .78f, cy - s * .18f), s * .045f)
    drawLine(fold, Offset(cx, cy + s * .08f), Offset(cx - s * .3f, cy + s * .52f), s * .04f)
    drawLine(fold, Offset(cx, cy + s * .08f), Offset(cx + s * .3f, cy + s * .52f), s * .04f)
    val sheen = Color.White.copy(alpha = .32f)
    drawLine(sheen, Offset(cx - s * .88f, cy - s * .4f), Offset(cx - s * .12f, cy - s * .1f), s * .05f)
    drawLine(sheen, Offset(cx + s * .12f, cy - s * .1f), Offset(cx + s * .88f, cy - s * .4f), s * .05f)
    drawLine(sheen, Offset(cx - s * .34f, cy + s * .2f), Offset(cx - s * .16f, cy + s * .52f), s * .04f)
    drawCircle(color.shaded(.72f), s * .16f, Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = .3f), s * .05f, Offset(cx - s * .05f, cy - s * .06f))
}

/** 2.5.5.5 金铃铛：圆顶 + 裙边 + 铃舌，顶部小环。 */
/** 2.5.5.7 金铃铛重画：窄顶环 + 收腰铃身 + 外张裙边 + 铃口下铃舌，竖侧高光，替代旧版圆顶盔形。 */
private fun DrawScope.drawBellShape(cx: Float, topY: Float, s: Float, color: Color) {
    drawOval(Color.Black.copy(alpha = .2f), Offset(cx - s * .46f, topY + s * .9f), Size(s * .92f, s * .14f))
    val body = Path().apply {
        moveTo(cx - s * .20f, topY + s * .16f)
        cubicTo(cx - s * .30f, topY + s * .42f, cx - s * .38f, topY + s * .58f, cx - s * .40f, topY + s * .78f)
        lineTo(cx + s * .40f, topY + s * .78f)
        cubicTo(cx + s * .38f, topY + s * .58f, cx + s * .30f, topY + s * .42f, cx + s * .20f, topY + s * .16f)
        cubicTo(cx + s * .10f, topY + s * .05f, cx - s * .10f, topY + s * .05f, cx - s * .20f, topY + s * .16f)
        close()
    }
    val brush = Brush.verticalGradient(listOf(color.lightened(.32f), color, color.shaded(.76f)), startY = topY, endY = topY + s * .9f)
    drawPath(body, brush, style = Fill)
    drawPath(body, color.shaded(.6f).copy(alpha = .35f), style = Stroke(1.4.dp.toPx()))
    val skirt = Path().apply {
        moveTo(cx - s * .40f, topY + s * .74f)
        lineTo(cx + s * .40f, topY + s * .74f)
        lineTo(cx + s * .50f, topY + s * .92f)
        cubicTo(cx + s * .20f, topY + s * .98f, cx - s * .20f, topY + s * .98f, cx - s * .50f, topY + s * .92f)
        close()
    }
    val skirtBrush = Brush.verticalGradient(listOf(color.lightened(.12f), color.shaded(.82f)), startY = topY + s * .74f, endY = topY + s * .98f)
    drawPath(skirt, skirtBrush, style = Fill)
    drawCircle(color.shaded(.68f), s * .13f, Offset(cx, topY + s * 1.0f))
    drawCircle(Color.White.copy(alpha = .35f), s * .045f, Offset(cx - s * .04f, topY + s * .96f))
    drawOval(Color.White.copy(alpha = .5f), Offset(cx - s * .27f, topY + s * .2f), Size(s * .15f, s * .42f))
    drawOval(color.shaded(.6f).copy(alpha = .3f), Offset(cx + s * .18f, topY + s * .3f), Size(s * .13f, s * .4f))
    drawCircle(color.lightened(.1f), s * .11f, Offset(cx, topY + s * .02f), style = Stroke(1.8.dp.toPx()))
}

/** 2.5.5.5 拐杖糖：红白分段弯钩（直段分段矩形 + 弧段分段描边）。 */
private fun DrawScope.drawCandyCaneShape(cx: Float, topY: Float, h: Float, wdt: Float) {
    val red = ChristmasBerry; val cream = Color(0xFFFFF6E0)
    val r = h * .20f
    val stemTop = topY + r
    val stemBottom = topY + h
    val seg = 6
    // 2.5.5.6 拐杖糖：偏移落影整段 + 本色红白段 + 左缘白色反光条与钩顶高光弧。
    for (i in 0 until seg) {
        val y0 = stemTop + (stemBottom - stemTop) * i / seg
        val y1 = stemTop + (stemBottom - stemTop) * (i + 1) / seg
        drawRect(Color.Black.copy(alpha = .18f), Offset(cx + r - wdt / 2 + 2.dp.toPx(), y0 + 2.5.dp.toPx()), Size(wdt, y1 - y0 + 1f))
    }
    for (i in 0 until 6) {
        drawArc(
            color = Color.Black.copy(alpha = .18f), startAngle = 180f + i * 30f, sweepAngle = 30f, useCenter = false,
            topLeft = Offset(cx - r + 2.dp.toPx(), topY + 2.5.dp.toPx()), size = Size(r * 2, r * 2), style = Stroke(wdt),
        )
    }
    for (i in 0 until seg) {
        val y0 = stemTop + (stemBottom - stemTop) * i / seg
        val y1 = stemTop + (stemBottom - stemTop) * (i + 1) / seg
        drawRect(if (i % 2 == 0) red else cream, Offset(cx + r - wdt / 2, y0), Size(wdt, y1 - y0 + 1f))
    }
    val hookStroke = Stroke(wdt)
    for (i in 0 until 6) {
        drawArc(
            color = if (i % 2 == 0) red else cream,
            startAngle = 180f + i * 30f, sweepAngle = 30f, useCenter = false,
            topLeft = Offset(cx - r, topY), size = Size(r * 2, r * 2), style = hookStroke,
        )
    }
    drawRect(Color.White.copy(alpha = .35f), Offset(cx + r - wdt * .28f, stemTop), Size(wdt * .18f, stemBottom - stemTop))
    drawArc(
        color = Color.White.copy(alpha = .3f), startAngle = 200f, sweepAngle = 80f, useCenter = false,
        topLeft = Offset(cx - r - wdt * .12f, topY - wdt * .12f), size = Size(r * 2 + wdt * .24f, r * 2 + wdt * .24f),
        style = Stroke(wdt * .3f),
    )
}

/** 2.5.5.5 圣诞球挂饰：小钩 + 红球 + 高光。 */
private fun DrawScope.drawBaubleShape(cx: Float, cy: Float, r: Float, color: Color) {
    // 2.5.5.6 圣诞球：底部柔影 + 左上光源的径向渐变 + 双高光点。
    drawOval(Color.Black.copy(alpha = .18f), Offset(cx - r * .8f, cy + r * .72f), Size(r * 1.6f, r * .42f))
    drawLine(color.copy(alpha = .8f), Offset(cx, cy - r * 1.7f), Offset(cx, cy - r * .85f), 1.4.dp.toPx())
    drawLine(Color.White.copy(alpha = .25f), Offset(cx - 1.dp.toPx(), cy - r * 1.7f), Offset(cx - 1.dp.toPx(), cy - r * .85f), .8.dp.toPx())
    val brush = Brush.radialGradient(
        listOf(color.lightened(.35f), color, color.shaded(.7f)),
        center = Offset(cx - r * .35f, cy - r * .35f), radius = r * 1.8f,
    )
    drawCircle(brush, r, Offset(cx, cy))
    drawRect(color.shaded(.75f), Offset(cx - r * .28f, cy - r - r * .18f), Size(r * .56f, r * .24f))
    drawCircle(Color.White.copy(alpha = .75f), r * .18f, Offset(cx - r * .35f, cy - r * .3f))
    drawCircle(Color.White.copy(alpha = .55f), r * .07f, Offset(cx - r * .52f, cy - r * .48f))
}

/** 2.5.5.5 垂挂圣诞帽：耷拉尖 + 白边 + 白球。 */
/** 2.5.5.7 圣诞帽重画：帽尖向右垂落卷起、绒球落在尖端，褶皱顺垂落弧走，白毛边带缝线，替代旧版平板红块。 */
private fun DrawScope.drawSantaHatShape(cx: Float, topY: Float, s: Float) {
    val cap = Path().apply {
        moveTo(cx - s * .50f, topY + s * .70f)
        cubicTo(cx - s * .42f, topY + s * .30f, cx - s * .18f, topY + s * .02f, cx + s * .08f, topY + s * .04f)
        cubicTo(cx + s * .34f, topY + s * .06f, cx + s * .50f, topY + s * .20f, cx + s * .54f, topY + s * .38f)
        cubicTo(cx + s * .57f, topY + s * .52f, cx + s * .50f, topY + s * .62f, cx + s * .40f, topY + s * .66f)
        cubicTo(cx + s * .20f, topY + s * .74f, cx - s * .20f, topY + s * .74f, cx - s * .50f, topY + s * .70f)
        close()
    }
    withTransform({ translate(s * .05f, s * .08f) }) {
        drawPath(cap, Color.Black.copy(alpha = .22f), style = Fill)
        drawRoundRect(Color.Black.copy(alpha = .16f), Offset(cx - s * .56f, topY + s * .66f + 2.dp.toPx()), Size(s * 1.12f, s * .26f), CornerRadius(s * .13f, s * .13f))
    }
    val capBrush = Brush.horizontalGradient(listOf(ChristmasBerry.lightened(.22f), ChristmasBerry, ChristmasBerry.shaded(.8f)), startX = cx - s * .5f, endX = cx + s * .5f)
    drawPath(cap, capBrush, style = Fill)
    val foldDark = ChristmasBerry.shaded(.6f).copy(alpha = .28f)
    val fold1 = Path().apply { moveTo(cx - s * .24f, topY + s * .16f); cubicTo(cx - s * .10f, topY + s * .34f, cx + s * .02f, topY + s * .48f, cx + s * .18f, topY + s * .60f) }
    drawPath(fold1, foldDark, style = Stroke(s * .045f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    val fold2 = Path().apply { moveTo(cx + s * .10f, topY + s * .10f); cubicTo(cx + s * .28f, topY + s * .24f, cx + s * .38f, topY + s * .38f, cx + s * .42f, topY + s * .52f) }
    drawPath(fold2, foldDark, style = Stroke(s * .045f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
    drawOval(Color.White.copy(alpha = .18f), Offset(cx - s * .30f, topY + s * .10f), Size(s * .30f, s * .22f))
    drawRoundRect(Color(0xFFFFF6E0), Offset(cx - s * .56f, topY + s * .64f), Size(s * 1.12f, s * .26f), CornerRadius(s * .13f, s * .13f))
    drawRoundRect(Color(0xFFE8D8B8).copy(alpha = .5f), Offset(cx - s * .56f, topY + s * .64f), Size(s * 1.12f, s * .26f), CornerRadius(s * .13f, s * .13f), style = Stroke(1.dp.toPx()))
    for (i in 0..5) {
        val sx = cx - s * .44f + i * s * .176f
        drawLine(Color(0xFFD9C49A).copy(alpha = .8f), Offset(sx, topY + s * .70f), Offset(sx + s * .03f, topY + s * .84f), 1.2.dp.toPx())
    }
    val pom = Offset(cx + s * .48f, topY + s * .62f)
    drawCircle(Color.Black.copy(alpha = .16f), s * .17f, Offset(pom.x + 1.5.dp.toPx(), pom.y + 2.dp.toPx()))
    drawCircle(Color(0xFFFFF6E0), s * .17f, pom)
    drawCircle(Color.White.copy(alpha = .6f), s * .06f, Offset(pom.x - s * .06f, pom.y - s * .06f))
    drawCircle(Color(0xFFEFE3C8).copy(alpha = .7f), s * .17f, pom, style = Stroke(1.dp.toPx()))
}

/** 2.5.5.5 姜饼人（不戴帽、系红领结）：头/身/四肢 + 领结 + 糖霜钮。 */
/** 2.5.5.7 姜饼人重画：圆头圆肢（手脚肩胯都补圆）、糖霜波浪在四肢末端、笑脸红晕、圆角红领结带渐变，替代旧版方块手脚。 */
private fun DrawScope.drawGingerbreadShape(cx: Float, cy: Float, s: Float) {
    val dough = Color(0xFF9A5B2E)
    val doughLight = Color(0xFFB06A35)
    val round = androidx.compose.ui.graphics.StrokeCap.Round
    fun limbs(col: Color, wdt: Float) {
        drawLine(col, Offset(cx - s * .10f, cy + s * .10f), Offset(cx - s * .40f, cy + s * .30f), wdt, round)
        drawLine(col, Offset(cx + s * .10f, cy + s * .10f), Offset(cx + s * .40f, cy + s * .30f), wdt, round)
        drawLine(col, Offset(cx - s * .07f, cy + s * .34f), Offset(cx - s * .20f, cy + s * .60f), wdt, round)
        drawLine(col, Offset(cx + s * .07f, cy + s * .34f), Offset(cx + s * .20f, cy + s * .60f), wdt, round)
        drawCircle(col, wdt / 2, Offset(cx - s * .40f, cy + s * .30f))
        drawCircle(col, wdt / 2, Offset(cx + s * .40f, cy + s * .30f))
        drawCircle(col, wdt / 2, Offset(cx - s * .20f, cy + s * .60f))
        drawCircle(col, wdt / 2, Offset(cx + s * .20f, cy + s * .60f))
    }
    withTransform({ translate(s * .05f, s * .07f) }) {
        limbs(Color.Black.copy(alpha = .16f), s * .185f)
        drawOval(Color.Black.copy(alpha = .16f), Offset(cx - s * .215f, cy - s * .195f), Size(s * .43f, s * .61f))
        drawCircle(Color.Black.copy(alpha = .16f), s * .205f, Offset(cx, cy - s * .36f))
    }
    limbs(dough, s * .15f)
    drawCircle(dough, s * .085f, Offset(cx - s * .11f, cy + s * .11f))
    drawCircle(dough, s * .085f, Offset(cx + s * .11f, cy + s * .11f))
    drawCircle(dough, s * .08f, Offset(cx - s * .08f, cy + s * .35f))
    drawCircle(dough, s * .08f, Offset(cx + s * .08f, cy + s * .35f))
    drawOval(dough, Offset(cx - s * .20f, cy - s * .18f), Size(s * .40f, s * .58f))
    drawCircle(dough, s * .19f, Offset(cx, cy - s * .36f))
    val hi = Color(0xFFC07F45).copy(alpha = .55f)
    drawArc(hi, 110f, 130f, false, Offset(cx - s * .16f, cy - s * .52f), Size(s * .32f, s * .32f), style = Stroke(s * .03f, cap = round))
    drawOval(doughLight.copy(alpha = .5f), Offset(cx - s * .17f, cy - s * .10f), Size(s * .13f, s * .34f))
    val icing = Color(0xFFFFF6E0)
    drawArc(icing, -60f, 120f, false, Offset(cx - s * .47f, cy + s * .22f), Size(s * .14f, s * .16f), style = Stroke(s * .032f, cap = round))
    drawArc(icing, 120f, 120f, false, Offset(cx + s * .33f, cy + s * .22f), Size(s * .14f, s * .16f), style = Stroke(s * .032f, cap = round))
    drawArc(icing, -30f, 120f, false, Offset(cx - s * .27f, cy + s * .52f), Size(s * .14f, s * .16f), style = Stroke(s * .032f, cap = round))
    drawArc(icing, 150f, 120f, false, Offset(cx + s * .13f, cy + s * .52f), Size(s * .14f, s * .16f), style = Stroke(s * .032f, cap = round))
    val dark = Color(0xFF4A2C14)
    drawCircle(dark, s * .030f, Offset(cx - s * .072f, cy - s * .39f))
    drawCircle(dark, s * .030f, Offset(cx + s * .072f, cy - s * .39f))
    drawArc(dark, 20f, 140f, false, Offset(cx - s * .075f, cy - s * .36f), Size(s * .15f, s * .11f), style = Stroke(s * .026f, cap = round))
    drawCircle(Color(0xFFE58A7A).copy(alpha = .55f), s * .038f, Offset(cx - s * .12f, cy - s * .315f))
    drawCircle(Color(0xFFE58A7A).copy(alpha = .55f), s * .038f, Offset(cx + s * .12f, cy - s * .315f))
    val bowBrush = Brush.linearGradient(listOf(ChristmasBerry.lightened(.25f), ChristmasBerry, ChristmasBerry.shaded(.8f)), start = Offset(cx - s * .24f, cy - s * .28f), end = Offset(cx + s * .24f, cy - s * .02f))
    val bowL = Path().apply { moveTo(cx - s * .03f, cy - s * .16f); quadraticTo(cx - s * .16f, cy - s * .30f, cx - s * .24f, cy - s * .27f); quadraticTo(cx - s * .26f, cy - s * .16f, cx - s * .24f, cy - s * .05f); quadraticTo(cx - s * .16f, cy - s * .02f, cx - s * .03f, cy - s * .16f); close() }
    val bowR = Path().apply { moveTo(cx + s * .03f, cy - s * .16f); quadraticTo(cx + s * .16f, cy - s * .30f, cx + s * .24f, cy - s * .27f); quadraticTo(cx + s * .26f, cy - s * .16f, cx + s * .24f, cy - s * .05f); quadraticTo(cx + s * .16f, cy - s * .02f, cx + s * .03f, cy - s * .16f); close() }
    withTransform({ translate(s * .03f, s * .04f) }) {
        drawPath(bowL, Color.Black.copy(alpha = .15f), style = Fill)
        drawPath(bowR, Color.Black.copy(alpha = .15f), style = Fill)
    }
    drawPath(bowL, bowBrush, style = Fill); drawPath(bowR, bowBrush, style = Fill)
    drawLine(Color.White.copy(alpha = .35f), Offset(cx - s * .19f, cy - s * .23f), Offset(cx - s * .08f, cy - s * .17f), s * .03f, round)
    drawCircle(ChristmasBerry.shaded(.85f), s * .055f, Offset(cx, cy - s * .16f))
    drawCircle(Color.White.copy(alpha = .4f), s * .02f, Offset(cx - s * .02f, cy - s * .18f))
    drawCircle(Color.Black.copy(alpha = .12f), s * .037f, Offset(cx + 1.dp.toPx(), cy + s * .045f))
    drawCircle(icing, s * .037f, Offset(cx, cy + s * .02f))
    drawCircle(Color.Black.copy(alpha = .12f), s * .037f, Offset(cx + 1.dp.toPx(), cy + s * .205f))
    drawCircle(icing, s * .037f, Offset(cx, cy + s * .18f))
}

/** 2.5.5.5 松果：层叠弧鳞。 */
private fun DrawScope.drawPineconeShape(cx: Float, cy: Float, s: Float) {
    val shades = listOf(Color(0xFF7A4A21), Color(0xFF8F5A2B), Color(0xFF6B3E1B), Color(0xFF96622F))
    // 2.5.5.6 松果：偏移落影鳞弧 + 本色鳞弧 + 左上高光鳞弧，三层鳞片更立体。
    for (row in 0..3) {
        val rw = s * (.34f - row * .05f)
        val ry = cy - s * .30f + row * s * .20f
        drawArc(Color.Black.copy(alpha = .22f), 15f, 150f, false, Offset(cx - rw / 2 + 2.dp.toPx(), ry + 2.5.dp.toPx()), Size(rw, s * .34f), style = Stroke(2.4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
    for (row in 0..3) {
        val rw = s * (.34f - row * .05f)
        val ry = cy - s * .30f + row * s * .20f
        drawArc(shades[row], 15f, 150f, false, Offset(cx - rw / 2, ry), Size(rw, s * .34f), style = Stroke(2.2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
    for (row in 0..3) {
        val rw = s * (.34f - row * .05f)
        val ry = cy - s * .30f + row * s * .20f
        drawArc(Color(0xFFB9834F).copy(alpha = .35f), 30f, 90f, false, Offset(cx - rw / 2 - 1.5.dp.toPx(), ry - 1.5.dp.toPx()), Size(rw, s * .34f), style = Stroke(1.2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
    drawLine(shades[0], Offset(cx, cy - s * .34f), Offset(cx + s * .12f, cy - s * .52f), 2.dp.toPx())
}

/** 2.5.5.5 五角金星。 */
private fun DrawScope.drawStar5Shape(cx: Float, cy: Float, r: Float, color: Color) {
    fun starPath(sx: Float, sy: Float, sr: Float) = Path().apply {
        for (i in 0 until 10) {
            val ang = -PI / 2 + i * PI / 5
            val rad = if (i % 2 == 0) sr else sr * .48f
            val x = sx + cos(ang).toFloat() * rad
            val y = sy + sin(ang).toFloat() * rad
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    // 2.5.5.6 金星：偏移落影 + 对角金渐变 + 左上内层高光小星。
    withTransform({ translate(r * .12f, r * .18f) }) {
        drawPath(starPath(cx, cy, r), Color.Black.copy(alpha = .25f), style = Fill)
    }
    val brush = Brush.linearGradient(
        listOf(color.lightened(.3f), color, color.shaded(.8f)),
        start = Offset(cx - r, cy - r), end = Offset(cx + r, cy + r),
    )
    drawPath(starPath(cx, cy, r), brush, style = Fill)
    drawPath(starPath(cx - r * .08f, cy - r * .12f, r * .55f), Color.White.copy(alpha = .18f), style = Fill)
}

/** 2.5.5.5 红丝带礼物：深红盒身 + 金十字带 + 小蝴蝶结。 */
private fun DrawScope.drawGiftShape(cx: Float, cy: Float, s: Float, gold: Color) {
    // 2.5.5.6 礼物：盒体/盖偏移落影 + 纵向红渐变 + 金带横向渐变 + 左缘反光条，蝴蝶结走富化版。
    withTransform({ translate(s * .05f, s * .07f) }) {
        drawRect(Color.Black.copy(alpha = .2f), Offset(cx - s * .36f, cy - s * .08f), Size(s * .72f, s * .56f))
        drawRect(Color.Black.copy(alpha = .2f), Offset(cx - s * .42f, cy - s * .22f), Size(s * .84f, s * .18f))
    }
    val boxBrush = Brush.verticalGradient(
        // 2.5.5.8 设计稿右下礼物是牛皮奶油盒配红丝带（不是红盒金带）。
        listOf(Color(0xFFF0DDB4), Color(0xFFDDBF86), Color(0xFFC9A46A)),
        startY = cy - s * .08f, endY = cy + s * .48f,
    )
    val lidBrush = Brush.verticalGradient(
        listOf(Color(0xFFF5E6C4), Color(0xFFE3C892)),
        startY = cy - s * .22f, endY = cy - s * .04f,
    )
    val ribbonBrush = Brush.horizontalGradient(
        listOf(ChristmasBerry.lightened(.25f), ChristmasBerry, ChristmasBerry.shaded(.8f)),
        startX = cx - s * .42f, endX = cx + s * .42f,
    )
    drawRect(boxBrush, Offset(cx - s * .36f, cy - s * .08f), Size(s * .72f, s * .56f))
    drawRect(lidBrush, Offset(cx - s * .42f, cy - s * .22f), Size(s * .84f, s * .18f))
    drawRect(ribbonBrush, Offset(cx - s * .05f, cy - s * .22f), Size(s * .10f, s * .70f))
    drawRect(ribbonBrush, Offset(cx - s * .42f, cy + s * .10f), Size(s * .84f, s * .08f))
    drawRect(Color.White.copy(alpha = .16f), Offset(cx - s * .36f, cy - s * .08f), Size(s * .18f, s * .56f))
    drawRect(Color.White.copy(alpha = .2f), Offset(cx - s * .42f, cy - s * .22f), Size(s * .84f, s * .04f))
    drawBowShape(cx, cy - s * .30f, s * .22f, ChristmasBerry)
}

private fun DrawScope.drawMiniLighthouse(cx: Float, baseY: Float, h: Float, cream: Color, coral: Color) {
    val wTop = h * .22f
    val wBot = h * .34f
    val topY = baseY - h
    val tower = Path().apply {
        moveTo(cx - wTop / 2, topY); lineTo(cx + wTop / 2, topY)
        lineTo(cx + wBot / 2, baseY); lineTo(cx - wBot / 2, baseY); close()
    }
    drawPath(tower, cream, style = Fill)
    val band1 = topY + h * .30f
    val band2 = topY + h * .58f
    drawRect(coral, Offset(cx - wTop * .62f, band1), Size(wTop * 1.24f, h * .16f))
    drawRect(coral, Offset(cx - wBot * .60f, band2), Size(wBot * 1.20f, h * .16f))
    drawCircle(Color(0xFFFFE9A8), h * .14f, Offset(cx, topY - h * .08f))
    drawRect(Color(0xFF22345E), Offset(cx - wTop * .72f, topY - h * .20f), Size(wTop * 1.44f, h * .10f))
}

/**
 * 2.5.5.4 B/D 编辑页场景装饰层（原创 Canvas，不拦截点击）：只落在纸面边距/底部，不盖正文。
 * B：上缘星点 + 左下小灯塔与海岸波纹；D：右上低悬落日 + 底部三层山丘 + 左下橄榄枝。
 * 2.5.5.5 圣诞最终组合版编辑页：顶部松枝串灯带、纸面左上无帽红领结姜饼人、右上垂挂圣诞帽、
 * 左下松果金星红浆果、右下红丝带礼物（落在纸面四边，正文照常画在其上）。
 * 非 B/D/圣诞返回空盒，调用方 matchParentSize 时不占位。
 */
@Composable
fun SceneEditorDecoration(palette: CangxiaPaletteOption, modifier: Modifier = Modifier) {
    // 2.5.5.8 深海灯塔信编辑页按设计稿是素净深底横线纸，不再画星点/海岸/小灯塔。
    if (!palette.isSunsetPostbox && !palette.isChristmasB) return
    Canvas(modifier) {
        val w = size.width; val h = size.height
        fun pp(x: Float, y: Float) = Offset(w * x, h * y)
        if (palette.isChristmasB) {
            val gold = palette.accent
            drawChristmasPaperTexture(w, h)
            // 2.5.5.7 编辑页一体层序（自下而上）：纸纹暖晕 → 顶部松枝串灯带（浅悬在纸顶、最大垂深约
            // 22dp）→ 串灯金线垂下的圣诞帽 → 压住串灯左端的姜饼人 → 底部两角前景（松果金星红果 / 礼物）。
            // 装饰带与 EditorScreen 的上 54dp / 下 52dp 内边距对齐：首行从 54dp 后开始、末行在
            // 底部 52dp 之前结束，装饰不进正文行（旧版串灯压住占位文已修）。
            val swagTopY = 6.dp.toPx(); val swagMidY = 8.dp.toPx(); val swagSagY = 26.dp.toPx()
            val swag = Path().apply {
                moveTo(0f, swagTopY)
                quadraticTo(w * .25f, swagSagY, w * .5f, swagMidY)
                quadraticTo(w * .75f, swagSagY, w, swagTopY)
            }
            val swagShadowDy = 2.dp.toPx(); val swagStrokeW = 2.4.dp.toPx()
            withTransform({ translate(0f, swagShadowDy) }) {
                drawPath(swag, Color.Black.copy(alpha = .16f), style = Stroke(swagStrokeW, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            }
            drawPath(swag, ChristmasPineLight, style = Stroke(swagStrokeW, cap = androidx.compose.ui.graphics.StrokeCap.Round))
            for (fx in listOf(.08f, .30f, .52f, .74f, .92f)) {
                drawPineSprig(w * fx, 10.dp.toPx(), 44.dp.toPx(), ChristmasPineLight)
            }
            val bulbCols = listOf(gold, ChristmasBerry, Color(0xFFFFE9A8))
            val bulbPts = listOf(
                .05f to 13.dp.toPx(), .13f to 19.dp.toPx(), .21f to 22.dp.toPx(), .29f to 19.dp.toPx(),
                .37f to 13.dp.toPx(), .45f to 10.dp.toPx(), .55f to 11.dp.toPx(), .63f to 15.dp.toPx(),
                .71f to 20.dp.toPx(), .79f to 22.dp.toPx(), .87f to 18.dp.toPx(), .95f to 12.dp.toPx(),
            )
            bulbPts.forEachIndexed { idx, (fx, fy) ->
                val bc = bulbCols[idx % 3]
                drawCircle(bc.copy(alpha = .14f), 6.dp.toPx(), Offset(w * fx, fy))
                drawCircle(bc.copy(alpha = .25f), 4.dp.toPx(), Offset(w * fx, fy))
                drawCircle(bc, 2.6.dp.toPx(), Offset(w * fx, fy))
                drawCircle(Color.White.copy(alpha = .85f), 1.dp.toPx(), Offset(w * fx - 1.dp.toPx(), fy - 1.dp.toPx()))
            }
            // 圣诞帽：金线从串灯右段弧垂下（起点在弧线上）再接帽尖，线与帽是一条。
            val hatStrY0 = 12.dp.toPx(); val hatStrYC = 20.dp.toPx(); val hatStrY1 = 26.dp.toPx()
            val hatString = Path().apply {
                moveTo(w * .90f, hatStrY0)
                quadraticTo(w * .93f, hatStrYC, w * .905f, hatStrY1)
            }
            drawPath(hatString, gold.copy(alpha = .35f), style = Stroke(1.6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            drawPath(hatString, gold, style = Stroke(1.1.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            drawSantaHatShape(w * .905f, 22.dp.toPx(), 34.dp.toPx())
            // 姜饼人：压在串灯左端之上（图层在串灯之上），高 36dp 落在顶部留白带内。
            drawGingerbreadShape(28.dp.toPx(), 22.dp.toPx(), 36.dp.toPx())
            // 左下前景：松果 + 金星 + 红浆果，只在底部留白带。
            drawPineconeShape(w * .08f, h - 28.dp.toPx(), 32.dp.toPx())
            drawStar5Shape(w * .165f, h - 20.dp.toPx(), 9.dp.toPx(), gold)
            drawCircle(ChristmasBerry, 4.dp.toPx(), Offset(w * .045f, h - 16.dp.toPx()))
            drawCircle(ChristmasBerry, 3.2.dp.toPx(), Offset(w * .065f, h - 10.dp.toPx()))
            drawCircle(ChristmasBerry, 2.8.dp.toPx(), Offset(w * .12f, h - 13.dp.toPx()))
            // 右下前景：红丝带礼物压住纸面右下角。
            drawGiftShape(w * .905f, h - 26.dp.toPx(), 46.dp.toPx(), gold)
        } else if (palette.isSunsetPostbox) {
            // 2.5.5.8 按设计稿：编辑纸面只在左下有一枝枝叶配淡粉丘影，不画落日、不铺满三层山丘（不遮正文）。
            val hill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h - 70.dp.toPx())
                cubicTo(w * .18f, h - 96.dp.toPx(), w * .38f, h - 52.dp.toPx(), w * .62f, h - 40.dp.toPx())
                cubicTo(w * .80f, h - 30.dp.toPx(), w * .92f, h - 22.dp.toPx(), w, h - 18.dp.toPx())
                lineTo(w, h); close()
            }
            drawPath(hill, Brush.verticalGradient(listOf(Color(0xFFF2B9A4).copy(alpha = 0f), Color(0xFFF2B9A4).copy(alpha = .42f)), startY = h - 96.dp.toPx(), endY = h))
            val hill2 = Path().apply {
                moveTo(0f, h); lineTo(0f, h - 34.dp.toPx())
                cubicTo(w * .22f, h - 48.dp.toPx(), w * .40f, h - 20.dp.toPx(), w * .58f, h - 16.dp.toPx())
                lineTo(w * .58f, h); close()
            }
            drawPath(hill2, Color(0xFFE9A58C).copy(alpha = .30f))
            drawLeafSprig(w * .07f, h - 14.dp.toPx(), 92.dp.toPx(), Color(0xFFC98A5A), -8f)
            drawLeafSprig(w * .15f, h - 10.dp.toPx(), 60.dp.toPx(), Color(0xFFB77A4C).copy(alpha = .85f), 14f)
        }
    }
}

/** 2.5.5.8 枝叶一枝：竖弧茎 + 交替尖叶（落日邮筒编辑页左下、卡片小插图、阅读页收尾共用）。 */
private fun DrawScope.drawLeafSprig(baseX: Float, baseY: Float, len: Float, color: Color, tiltDeg: Float = 0f) {
    withTransform({ rotate(tiltDeg, Offset(baseX, baseY)) }) {
        val tipY = baseY - len
        val stem = Path().apply { moveTo(baseX, baseY); quadraticTo(baseX + len * .10f, baseY - len * .5f, baseX + len * .02f, tipY) }
        drawPath(stem, color, style = Stroke(len * .025f + 1f, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        for (i in 0 until 6) {
            val t = .18f + i * .14f
            val y = baseY - len * t
            val x = baseX + len * .10f * 4f * t * (1f - t) * .9f
            val side = if (i % 2 == 0) -1f else 1f
            val leafL = len * (.30f - i * .025f)
            val leaf = Path().apply {
                moveTo(x, y)
                quadraticTo(x + side * leafL * .55f, y - leafL * .05f, x + side * leafL, y - leafL * .45f)
                quadraticTo(x + side * leafL * .35f, y - leafL * .45f, x, y)
                close()
            }
            drawPath(leaf, color, style = Fill)
        }
        val tip = Path().apply {
            moveTo(baseX + len * .02f, tipY)
            quadraticTo(baseX - len * .06f, tipY + len * .10f, baseX + len * .02f, tipY + len * .18f)
            quadraticTo(baseX + len * .09f, tipY + len * .10f, baseX + len * .02f, tipY)
            close()
        }
        drawPath(tip, color, style = Fill)
    }
}

/**
 * 2.5.5.8 深海灯塔信阅读页底部灯塔海景（设计稿阅读页下缘）：上缘透明接纸面深蓝，海平线微光，
 * 右侧礁岬上一座亮灯的小灯塔（光晕 + 向左光束 + 海面倒影光斑），左侧零星星点。约 120dp，放在正文之后。
 */
@Composable
fun LighthouseReadingCoast(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(120.dp)) {
        val w = size.width; val h = size.height
        val horizon = h * .58f
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF16264A).copy(alpha = .85f)), startY = 0f, endY = horizon),
            Offset(0f, 0f), Size(w, horizon),
        )
        drawRect(Color(0xFF0B1630), Offset(0f, horizon), Size(w, h - horizon))
        drawRect(
            Brush.verticalGradient(listOf(Color(0xFFF3D488).copy(alpha = .22f), Color.Transparent), startY = horizon - 2.dp.toPx(), endY = horizon + 16.dp.toPx()),
            Offset(0f, horizon - 2.dp.toPx()), Size(w, 18.dp.toPx()),
        )
        for ((sx, sy) in listOf(.08f to .14f, .22f to .30f, .40f to .10f, .55f to .26f)) {
            drawFourPointStar(w * sx, h * sy, 3.dp.toPx(), Color(0xFFF5E9CB).copy(alpha = .7f))
        }
        // 礁岬
        val rock = Path().apply {
            moveTo(w * .62f, horizon + 4.dp.toPx())
            cubicTo(w * .72f, horizon - 14.dp.toPx(), w * .80f, horizon - 26.dp.toPx(), w * .88f, horizon - 24.dp.toPx())
            cubicTo(w * .94f, horizon - 22.dp.toPx(), w * .98f, horizon - 10.dp.toPx(), w, horizon - 8.dp.toPx())
            lineTo(w, horizon + 10.dp.toPx()); lineTo(w * .62f, horizon + 10.dp.toPx()); close()
        }
        drawPath(rock, Color(0xFF070F22))
        val lx = w * .86f
        val baseY = horizon - 22.dp.toPx()
        val lampY = baseY - 46.dp.toPx()
        // 光束（向左）与光晕
        val beam = Path().apply { moveTo(lx, lampY); lineTo(w * .40f, lampY - 18.dp.toPx()); lineTo(w * .40f, lampY + 12.dp.toPx()); close() }
        drawPath(beam, Brush.horizontalGradient(listOf(Color(0xFFFFE9A8).copy(alpha = 0f), Color(0xFFFFE9A8).copy(alpha = .30f)), startX = w * .40f, endX = lx))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE9A8).copy(alpha = .55f), Color.Transparent), center = Offset(lx, lampY), radius = 26.dp.toPx()), 26.dp.toPx(), Offset(lx, lampY))
        drawMiniLighthouse(lx, baseY, 46.dp.toPx(), Color(0xFFF5E9CB), Color(0xFFE77E72))
        // 海面倒影光斑 + 波光
        var ry = horizon + 14.dp.toPx(); var i = 0
        while (ry < h - 4.dp.toPx()) {
            val half = (14f - i * 2f).coerceAtLeast(4f).dp.toPx()
            drawLine(Color(0xFFF3D488).copy(alpha = .55f - i * .07f), Offset(lx - half, ry), Offset(lx + half, ry), 2.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
            ry += 8.dp.toPx(); i++
        }
        for (k in 0..5) {
            val yy = horizon + (12f + k * 7f).dp.toPx()
            val xx = w * (.08f + (k * 37 % 50) / 100f)
            drawLine(Color(0xFFA9BBDD).copy(alpha = .28f), Offset(xx, yy), Offset(xx + 26.dp.toPx(), yy), 1.2.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

/** 2.5.5.8 深海灯塔信阅读页标题下的小灯塔发光分隔线（设计稿：细线中央一座亮灯小灯塔）。 */
@Composable
fun LighthouseTitleDivider(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(30.dp)) {
        val w = size.width; val h = size.height
        val cy = h * .78f
        val line = Color(0xFFA9BBDD).copy(alpha = .45f)
        drawLine(line, Offset(0f, cy), Offset(w * .5f - 22.dp.toPx(), cy), 1.dp.toPx())
        drawLine(line, Offset(w * .5f + 22.dp.toPx(), cy), Offset(w, cy), 1.dp.toPx())
        val lampY = cy - 15.dp.toPx()
        drawLine(Color(0xFFFFE9A8).copy(alpha = .35f), Offset(w * .5f - 36.dp.toPx(), lampY + 3.dp.toPx()), Offset(w * .5f, lampY), 1.4.dp.toPx())
        drawLine(Color(0xFFFFE9A8).copy(alpha = .35f), Offset(w * .5f + 36.dp.toPx(), lampY + 3.dp.toPx()), Offset(w * .5f, lampY), 1.4.dp.toPx())
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE9A8).copy(alpha = .6f), Color.Transparent), center = Offset(w * .5f, lampY), radius = 14.dp.toPx()), 14.dp.toPx(), Offset(w * .5f, lampY))
        drawMiniLighthouse(w * .5f, cy, 18.dp.toPx(), Color(0xFFF5E9CB), Color(0xFFE77E72))
    }
}

/** 2.5.5.4 落日邮筒阅读页顶部落日横幅（效果图阅读页上缘太阳+山丘+云）。约110dp。 */
@Composable
fun SunsetReadingBanner(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(110.dp)) {
        val w = size.width; val h = size.height
        drawRect(Color(0xFFF9D9A0), Offset(0f, 0f), Size(w, h))
        // 2.5.5.8 设计稿横幅：落日居中、粉色晚霞，小屋与柏树在右。
        drawRect(Brush.verticalGradient(listOf(Color(0xFFF6C9A8), Color(0xFFF9D9A0)), startY = 0f, endY = h * .6f), Offset(0f, 0f), Size(w, h * .6f))
        drawCircle(Color(0xFFF9E3B0).copy(alpha = .7f), 46.dp.toPx(), Offset(w * .50f, h * .60f))
        drawCircle(Color(0xFFFBD679), 30.dp.toPx(), Offset(w * .50f, h * .60f))
        // 云
        drawOval(Color(0xFFEFA9A0).copy(alpha = .75f), Offset(w * .64f, h * .16f), Size(76.dp.toPx(), 16.dp.toPx()))
        drawOval(Color(0xFFEFA9A0).copy(alpha = .6f), Offset(w * .08f, h * .22f), Size(60.dp.toPx(), 13.dp.toPx()))
        drawOval(Color(0xFFF4BFB2).copy(alpha = .6f), Offset(w * .30f, h * .10f), Size(44.dp.toPx(), 10.dp.toPx()))
        val hills = listOf(Color(0xFFF3C98E), Color(0xFFE8A567), Color(0xFFC97A3D))
        for ((i, col) in hills.withIndex()) {
            val baseY = h - (26f + i * 18f).dp.toPx()
            val path = Path().apply {
                moveTo(0f, h); lineTo(0f, baseY)
                cubicTo(w * .25f, baseY - 30.dp.toPx(), w * .45f, baseY + 8.dp.toPx(), w * .62f, baseY - 14.dp.toPx())
                cubicTo(w * .80f, baseY - 34.dp.toPx(), w * .92f, baseY, w, baseY - 8.dp.toPx())
                lineTo(w, h); close()
            }
            drawPath(path, col, style = Fill)
        }
        // 右侧小屋与柏树
        drawRect(Color(0xFFFDF3DC), Offset(w * .84f, h * .66f), Size(34.dp.toPx(), 22.dp.toPx()))
        drawRect(Color(0xFF8F3A17), Offset(w * .84f - 3.dp.toPx(), h * .66f - 8.dp.toPx()), Size(40.dp.toPx(), 8.dp.toPx()))
        val cyTop = h * .70f
        val tree = Path().apply {
            moveTo(w * .76f, cyTop - 34.dp.toPx()); lineTo(w * .76f + 8.dp.toPx(), cyTop); lineTo(w * .76f - 8.dp.toPx(), cyTop); close()
        }
        drawPath(tree, Color(0xFF5C6428), style = Fill)
    }
}


/** 2.5.5.5 圣诞主页底栏四图标（效果图：拐杖糖 / 双铃铛红蝴蝶结 / 圣诞球 / 圣诞帽），原创 Canvas。 */
@Composable
fun ChristmasNavIcon(kind: String, modifier: Modifier = Modifier) {
    Canvas(modifier.size(26.dp)) {
        val w = size.width; val h = size.height
        val gold = Color(0xFFD9A83C)
        when (kind) {
            "cane" -> drawCandyCaneShape(w * .40f, h * .08f, h * .86f, w * .17f)
            "bells" -> {
                drawBellShape(w * .33f, h * .34f, w * .38f, gold)
                drawBellShape(w * .67f, h * .34f, w * .38f, gold)
                drawBowShape(w * .5f, h * .26f, w * .22f, ChristmasBerry)
            }
            "hat" -> drawSantaHatShape(w * .5f, h * .18f, w * .74f)
            else -> drawBaubleShape(w * .5f, h * .60f, w * .28f, ChristmasBerry)
        }
    }
}

/**
 * 2.5.5.8 圣诞阅读页邮票（设计稿纸面右上）：左边三道波浪邮戳线 + 压在邮票角上的圆形邮戳，
 * 右边一枚微斜的圣诞树邮票叠在纸角（齿孔边、奶油底、金框、金星树）。
 */
@Composable
fun ChristmasStamp(modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 112.dp, height = 70.dp)) {
        val w = size.width; val h = size.height
        val gold = Color(0xFFD9A83C)
        val post = Color(0xFF8F7D58).copy(alpha = .8f)
        // 波浪邮戳线（在邮票左侧）
        for (row in 0..2) {
            val y0 = h * (.30f + row * .16f)
            val wave = Path().apply {
                moveTo(w * .02f, y0)
                var x = w * .02f; var up = true
                while (x < w * .50f) { val nx = minOf(x + w * .05f, w * .50f); quadraticTo((x + nx) / 2, y0 + if (up) -3.dp.toPx() else 3.dp.toPx(), nx, y0); x = nx; up = !up }
            }
            drawPath(wave, post, style = Stroke(1.3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
        // 邮票（微斜，叠在纸角）
        val sx = w * .54f; val sy = 4.dp.toPx(); val sw = w * .42f; val sh = h - 10.dp.toPx()
        withTransform({ rotate(5f, Offset(sx + sw / 2, sy + sh / 2)) }) {
            drawRect(Color.Black.copy(alpha = .18f), Offset(sx + 3.dp.toPx(), sy + 4.dp.toPx()), Size(sw, sh))
            drawRect(Color(0xFFFFF6E0), Offset(sx, sy), Size(sw, sh))
            val perf = Color(0xFFEFE3C8)
            val pr = 2.2.dp.toPx()
            var px = sx; while (px <= sx + sw) { drawCircle(perf, pr, Offset(px, sy)); drawCircle(perf, pr, Offset(px, sy + sh)); px += 6.dp.toPx() }
            var py = sy; while (py <= sy + sh) { drawCircle(perf, pr, Offset(sx, py)); drawCircle(perf, pr, Offset(sx + sw, py)); py += 6.dp.toPx() }
            val inset = 5.dp.toPx()
            drawRect(Brush.verticalGradient(listOf(Color(0xFF24503F), Color(0xFF14342A)), startY = sy + inset, endY = sy + sh - inset), Offset(sx + inset, sy + inset), Size(sw - inset * 2, sh - inset * 2))
            drawRect(gold.copy(alpha = .8f), Offset(sx + inset, sy + inset), Size(sw - inset * 2, sh - inset * 2), style = Stroke(1.dp.toPx()))
            val tx = sx + sw / 2
            val tiers = listOf(Triple(.34f, .30f, .48f), Triple(.46f, .40f, .64f), Triple(.58f, .52f, .80f))
            for ((twF, topF, botF) in tiers) {
                val t = Path().apply {
                    moveTo(tx, sy + sh * topF); lineTo(tx - sw * twF * .5f, sy + sh * botF); lineTo(tx + sw * twF * .5f, sy + sh * botF); close()
                }
                drawPath(t, Color(0xFF3E8A62))
                drawLine(Color(0xFF6DB38A).copy(alpha = .5f), Offset(tx, sy + sh * topF), Offset(tx - sw * twF * .5f, sy + sh * botF), 1.dp.toPx())
            }
            drawRect(Color(0xFF7A4A21), Offset(tx - 2.dp.toPx(), sy + sh * .80f), Size(4.dp.toPx(), sh * .08f))
            drawStar5Shape(tx, sy + sh * .25f, 4.dp.toPx(), gold)
            drawCircle(ChristmasBerry, 1.8.dp.toPx(), Offset(tx - sw * .10f, sy + sh * .60f))
            drawCircle(gold, 1.8.dp.toPx(), Offset(tx + sw * .09f, sy + sh * .70f))
            drawCircle(ChristmasBerry, 1.6.dp.toPx(), Offset(tx + sw * .05f, sy + sh * .47f))
        }
        // 圆形邮戳压在邮票左缘
        val pc = Offset(w * .54f, h * .50f)
        drawCircle(post, h * .30f, pc, style = Stroke(1.4.dp.toPx()))
        drawCircle(post.copy(alpha = .6f), h * .22f, pc, style = Stroke(1.dp.toPx()))
    }
}

/**
 * 2.5.5.8 圣诞纸下框边（设计稿主页/阅读页纸面下缘）：一排松枝红果，中央一只大红蝴蝶结压住纸边。
 * 主页用作底栏上沿，阅读页放在正文之后。
 */
@Composable
fun ChristmasPaperEdge(modifier: Modifier = Modifier, heightDp: Int = 40) {
    Canvas(modifier.fillMaxWidth().height(heightDp.dp)) {
        val w = size.width; val h = size.height
        val sprigY = h * .55f
        var x = 18.dp.toPx(); var i = 0
        while (x < w) {
            drawPineSprig(x, sprigY, 46.dp.toPx(), if (i % 2 == 0) ChristmasPineLight else ChristmasPineLight.shaded(.82f))
            x += 38.dp.toPx(); i++
        }
        var bx = 30.dp.toPx(); var j = 0
        while (bx < w - 10.dp.toPx()) {
            if (kotlin.math.abs(bx - w / 2) > 40.dp.toPx()) {
                drawCircle(ChristmasBerry, 3.2.dp.toPx(), Offset(bx, sprigY + 2.dp.toPx()))
                drawCircle(ChristmasBerry.shaded(.85f), 2.6.dp.toPx(), Offset(bx + 5.dp.toPx(), sprigY + 6.dp.toPx()))
                drawCircle(Color.White.copy(alpha = .45f), 1.dp.toPx(), Offset(bx - 1.dp.toPx(), sprigY + 1.dp.toPx()))
            }
            bx += if (j % 2 == 0) 46.dp.toPx() else 64.dp.toPx(); j++
        }
        drawBowShape(w / 2, h * .42f, minOf(h * .62f, 28.dp.toPx()), ChristmasBerry)
    }
}

/** 2.5.5.8 圣诞阅读页顶部深绿框带（设计稿：松枝红果垂边、正中大红蝴蝶结、右侧双金铃铛）。画在顶栏背后。 */
fun Modifier.christmasReaderBand(): Modifier = drawBehind {
    run {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0F2A21), Color(0xFF14342A))), Offset(0f, 0f), Size(w, h))
        val gold = Color(0xFFD9A83C)
        for (k in 0 until 18) {
            val fx = ((k * 53) % 97) / 97f; val fy = ((k * 31 + 7) % 89) / 89f
            drawFourPointStar(w * fx, h * fy, (2f + (k % 3)).dp.toPx(), gold.copy(alpha = .35f))
        }
        var x = 14.dp.toPx()
        while (x < w) { drawPineSprig(x, 6.dp.toPx(), 40.dp.toPx(), ChristmasPineLight); x += 34.dp.toPx() }
        for (fx in listOf(.18f, .30f, .70f)) {
            drawCircle(ChristmasBerry, 3.dp.toPx(), Offset(w * fx, 14.dp.toPx()))
            drawCircle(ChristmasBerry.shaded(.85f), 2.5.dp.toPx(), Offset(w * fx + 5.dp.toPx(), 17.dp.toPx()))
        }
        drawLine(gold.copy(alpha = .7f), Offset(12.dp.toPx(), h - 1.dp.toPx()), Offset(w - 12.dp.toPx(), h - 1.dp.toPx()), 1.dp.toPx())
        drawStar5Shape(w / 2, h - 1.dp.toPx(), 4.dp.toPx(), gold)
        drawBowShape(w / 2, 14.dp.toPx(), 24.dp.toPx(), ChristmasBerry)
        val bellTop = h - 44.dp.toPx()
        if (h > 124.dp.toPx()) {
        drawBellShape(w - 46.dp.toPx(), bellTop, 20.dp.toPx(), gold)
        drawBellShape(w - 27.dp.toPx(), bellTop, 20.dp.toPx(), gold)
        drawBowShape(w - 36.5f.dp.toPx(), bellTop + 1.dp.toPx(), 8.dp.toPx(), ChristmasBerry)
        }
    }
}

private fun DrawScope.drawHeartPath(cx: Float, cy: Float, s: Float, color: Color) {
    val p = Path().apply {
        moveTo(cx, cy + s * 0.38f)
        cubicTo(cx - s * 0.62f, cy - s * 0.04f, cx - s * 0.34f, cy - s * 0.52f, cx, cy - s * 0.16f)
        cubicTo(cx + s * 0.34f, cy - s * 0.52f, cx + s * 0.62f, cy - s * 0.04f, cx, cy + s * 0.38f)
        close()
    }
    drawPath(p, color, style = Fill)
}

private fun DrawScope.drawFourPointStar(cx: Float, cy: Float, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(cx, cy - r)
        quadraticTo(cx, cy, cx + r, cy)
        quadraticTo(cx, cy, cx, cy + r)
        quadraticTo(cx, cy, cx - r, cy)
        quadraticTo(cx, cy, cx - r, cy)
        close()
    }
    drawPath(p, color, style = Fill)
}

/**
 * 新粗野主义硬阴影：偏移的实心圆角矩形画在卡片形状之后、内容底色之前（drawBehind 先行），
 * 所以露出的部分是卡片右下方的生硬黑影，没有模糊。选中时阴影放大到 8dp（设计稿「选中键面…阴影放大」）。
 * 其它主题返回原 Modifier。
 */
fun Modifier.globalThemeCardShadow(palette: CangxiaPaletteOption, selected: Boolean = false): Modifier {
    if (!palette.isNeoBrutalism) return this
    return drawBehind {
        val off = (if (selected) 8.dp else 5.dp).toPx()
        val r = (palette.card.cornerDp.dp).toPx()
        drawRoundRect(
            color = NeoOutline,
            topLeft = Offset(off, off),
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(r, r),
        )
    }
}

/**
 * 毛绒星际蓝提示条/横幅的内侧白色虚线缝边（设计稿弹窗下「已标为重要 4 · 撤销」药丸上的虚线圈）：
 * 画在内容之上、距边 5dp（提示条内边距大于此值，不压字），只在毛绒主题生效，其它主题原样返回。
 */
fun Modifier.plushStitchEdge(palette: CangxiaPaletteOption, cornerDp: Float): Modifier {
    if (!palette.isPlushStarBlue) return this
    return drawWithContent {
        drawContent()
        val inset = 5.dp.toPx()
        val r = (cornerDp.dp.toPx() - inset).coerceAtLeast(0f)
        drawRoundRect(
            color = Color.White.copy(alpha = .85f),
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2, size.height - inset * 2),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = 1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f)),
        )
    }
}

/**
 * 2.5.5.2 落日邮筒卡片胶带条：在卡片顶边中央压一条微倾的半透明沙色胶带，画在内容之上、
 * 只落在卡片内边距区，不遮正文。其它主题原样返回。
 */
fun Modifier.sceneCardTape(palette: CangxiaPaletteOption): Modifier {
    if (!palette.isSunsetPostbox) return this
    return drawWithContent {
        drawContent()
        val tapeW = minOf(size.width * .42f, 76.dp.toPx())
        val tapeH = 15.dp.toPx()
        val x = (size.width - tapeW) / 2
        val y = 1.dp.toPx()
        withTransform({ rotate(-3f, Offset(x + tapeW / 2, y + tapeH / 2)) }) {
            drawRoundRect(
                color = Color(0xFFEFD3A1).copy(alpha = .78f),
                topLeft = Offset(x, y),
                size = Size(tapeW, tapeH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
            drawRoundRect(
                color = Color(0xFFC99A63).copy(alpha = .45f),
                topLeft = Offset(x, y),
                size = Size(tapeW, tapeH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
    }
}

/**
 * 卡片面上的专用装饰层，画在底色/描边之后、内容之前（调用方把这段 modifier 放在
 * background/border 之后）：毛绒内侧白色虚线缝线；奶油粉手绘粉边 + 角落小花/星贴纸（重要度>0 点亮玫红小爱心）
 * + 置顶奶油黄微斜便签条；圣诞信封翻盖线 + 金色四角星封印；粗野主义把边框补成 2.5dp 实黑。
 */
fun Modifier.globalThemeCardOverlay(
    palette: CangxiaPaletteOption,
    importance: Int = 0,
    pinned: Boolean = false,
): Modifier {
    if (!palette.hasGlobalThemeChrome) return this
    return drawBehind {
        val corner = palette.card.cornerDp.dp.toPx()
        when {
            palette.isPlushStarBlue -> {
                // 内侧白色虚线缝线：距边 7dp、圆角跟卡面。
                val inset = 7.dp.toPx()
                drawRoundRect(
                    color = Color.White.copy(alpha = .85f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = CornerRadius((corner - inset).coerceAtLeast(0f), (corner - inset).coerceAtLeast(0f)),
                    style = Stroke(width = 1.4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f)),
                )
            }
            palette.isDeskCreamPink -> {
                // 手绘粉边：略不规则的双线感只用一条柔粉粗描边表达，不改卡面 fill。
                drawRoundRect(
                    color = DeskHandPink.copy(alpha = .9f),
                    topLeft = Offset(1.2.dp.toPx(), 1.2.dp.toPx()),
                    size = Size(size.width - 2.4.dp.toPx(), size.height - 2.4.dp.toPx()),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 2.dp.toPx()),
                )
                // 右下角小贴纸：重要度>0 时是玫红爱心，否则是柔粉小星。
                val cx = size.width - 20.dp.toPx()
                val cy = size.height - 20.dp.toPx()
                if (importance > 0) {
                    drawHeartPath(cx, cy, 11.dp.toPx(), DeskRose)
                } else {
                    drawFourPointStar(cx, cy, 6.dp.toPx(), DeskHandPink)
                }
                if (pinned) {
                    // 置顶：顶部一条奶油黄微斜便签，先画小块再随内容区上沿，不遮正文行（卡片内边距在内容里）。
                    val bw = 46.dp.toPx()
                    val bh = 13.dp.toPx()
                    val x = 16.dp.toPx()
                    val y = 7.dp.toPx()
                    withTransform({ rotate(-2.5f, Offset(x + bw / 2, y + bh / 2)) }) {
                        drawRect(DeskStickyYellow, Offset(x, y), Size(bw, bh))
                        drawRect(DeskHandPink.copy(alpha = .55f), Offset(x, y), Size(bw, 2.2.dp.toPx()))
                    }
                }
            }
            palette.isChristmasB -> {
                // 2.5.5.7: 金线只走卡面内边框与四角小线，绝不斜穿创建时间/标题区（旧信封翻盖线已删）。
                // 层序：内双框（下层）→ 四角加深 L 线（压在框角上）→ 顶框正中小星 → 底边左迷你松枝红果、右下小蝴蝶结。
                val gold = palette.accent
                val inset = 6.dp.toPx()
                val rIn = (corner - inset).coerceAtLeast(0f)
                drawRoundRect(gold.copy(alpha = .38f), Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), CornerRadius(rIn, rIn), style = Stroke(1.2.dp.toPx()))
                val inset2 = inset + 3.dp.toPx()
                val rIn2 = (corner - inset2).coerceAtLeast(0f)
                drawRoundRect(gold.copy(alpha = .18f), Offset(inset2, inset2), Size(size.width - inset2 * 2, size.height - inset2 * 2), CornerRadius(rIn2, rIn2), style = Stroke(1.dp.toPx()))
                val cl = 16.dp.toPx(); val cw = 2.4.dp.toPx()
                val cGold = gold.copy(alpha = .7f)
                drawLine(cGold, Offset(inset, inset + cl), Offset(inset, inset), cw); drawLine(cGold, Offset(inset, inset), Offset(inset + cl, inset), cw)
                drawLine(cGold, Offset(size.width - inset - cl, inset), Offset(size.width - inset, inset), cw); drawLine(cGold, Offset(size.width - inset, inset), Offset(size.width - inset, inset + cl), cw)
                drawLine(cGold, Offset(inset, size.height - inset - cl), Offset(inset, size.height - inset), cw); drawLine(cGold, Offset(inset, size.height - inset), Offset(inset + cl, size.height - inset), cw)
                drawLine(cGold, Offset(size.width - inset - cl, size.height - inset), Offset(size.width - inset, size.height - inset), cw); drawLine(cGold, Offset(size.width - inset, size.height - inset - cl), Offset(size.width - inset, size.height - inset), cw)
                drawFourPointStar(size.width / 2, inset, 5.dp.toPx(), gold)
                val by = size.height - 8.dp.toPx()
                drawLine(ChristmasPineLight, Offset(12.dp.toPx(), by), Offset(42.dp.toPx(), by), 1.8.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
                for (i in 0..3) {
                    val nx = (16f + i * 8f).dp.toPx()
                    drawLine(ChristmasPineLight, Offset(nx, by), Offset(nx - 3.dp.toPx(), by - 5.dp.toPx()), 1.3.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
                }
                drawCircle(ChristmasBerry, 2.4.dp.toPx(), Offset(20.dp.toPx(), by - 4.dp.toPx()))
                drawCircle(ChristmasBerry, 2.dp.toPx(), Offset(34.dp.toPx(), by - 5.dp.toPx()))
                drawBowShape(size.width - 20.dp.toPx(), size.height - 9.dp.toPx(), 7.dp.toPx(), ChristmasBerry)
            }
            palette.isNeoBrutalism -> {
                // 边框补成设计稿的 2.5dp 实黑（调用方原有 1dp/选中边保留，这里再描一层到位）。
                drawRoundRect(
                    color = NeoOutline,
                    topLeft = Offset(1.25.dp.toPx(), 1.25.dp.toPx()),
                    size = Size(size.width - 2.5.dp.toPx(), size.height - 2.5.dp.toPx()),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 2.5.dp.toPx()),
                )
            }
        }
    }
}

/**
 * 毛绒星际蓝多选卡左上小耳：蓝外耳 + 粉内耳。由调用方把这段 modifier 放在 clip/底色之前（drawBehind 先行），
 * 所以耳的内半截被卡面盖住、外半截从卡角左上探出，对应设计稿多选卡角上那只小耳；只在毛绒且选中时出现。
 */
fun Modifier.plushSelectedEar(palette: CangxiaPaletteOption, selected: Boolean): Modifier {
    if (!palette.isPlushStarBlue || !selected) return this
    return drawBehind {
        val cx = 10.dp.toPx()
        val cy = 7.dp.toPx()
        withTransform({ rotate(-24f, Offset(cx, cy)) }) {
            drawOval(PlushStarBlueDesign, Offset(cx - 11.dp.toPx(), cy - 13.dp.toPx()), Size(22.dp.toPx(), 26.dp.toPx()))
            drawOval(PlushEarPink, Offset(cx - 5.5.dp.toPx(), cy - 8.dp.toPx()), Size(11.dp.toPx(), 16.dp.toPx()))
        }
    }
}

/**
 * 毛绒星际蓝 FAB：原创小蓝怪贴纸（不是任何现成角色）——白描边贴纸轮廓、长垂耳带粉内耳、
 * 大眼睛高光、腮红、ω 嘴、小爪抱着奶白「+」卡。FAB 底面透明时由它自己成形。
 */
@Composable
fun PlushMonsterFabIcon(modifier: Modifier = Modifier) {
    Canvas(modifier.size(56.dp)) {
        val w = size.width
        val h = size.height
        fun p(x: Float, y: Float) = Offset(w * x, h * y)
        val bodyBlue = PlushStarBlueDesign
        val deep = PlushDeepSea
        // 白色贴纸外轮廓：比耳朵+身体范围略大的一圈白，先画白再画蓝即成贴纸边。
        fun silhouette(scale: Float, color: Color) {
            val cx = w * .5f
            val topY = h * (.20f - .04f * scale)
            // 左耳（长垂）
            drawPath(Path().apply {
                moveTo(cx - w * .26f * scale, topY + h * .16f)
                cubicTo(cx - w * .40f * scale, topY + h * .34f, cx - w * .36f * scale, topY + h * .52f, cx - w * .24f * scale, topY + h * .58f * scale)
                cubicTo(cx - w * .18f * scale, topY + h * .40f, cx - w * .20f * scale, topY + h * .24f, cx - w * .14f * scale, topY + h * .14f)
                close()
            }, color, style = Fill)
            // 右耳
            drawPath(Path().apply {
                moveTo(cx + w * .26f * scale, topY + h * .16f)
                cubicTo(cx + w * .40f * scale, topY + h * .34f, cx + w * .36f * scale, topY + h * .52f, cx + w * .24f * scale, topY + h * .58f * scale)
                cubicTo(cx + w * .18f * scale, topY + h * .40f, cx + w * .20f * scale, topY + h * .24f, cx + w * .14f * scale, topY + h * .14f)
                close()
            }, color, style = Fill)
            // 身体（圆润一团）
            drawOval(color, topLeft = p(.5f - .30f * scale, 1f - .62f * scale - .06f), size = Size(w * .60f * scale, h * .60f * scale))
        }
        silhouette(1.14f, Color.White)
        silhouette(1f, bodyBlue)
        // 粉色内耳
        fun innerEar(left: Boolean) {
            val cx = w * (if (left) .34f else .66f)
            val ear = Path().apply {
                moveTo(cx, h * .30f)
                cubicTo(cx - w * .07f, h * .38f, cx - w * .05f, h * .50f, cx + w * .01f, h * .54f)
                cubicTo(cx + w * .05f, h * .44f, cx + w * .05f, h * .34f, cx, h * .30f)
                close()
            }
            drawPath(ear, PlushEarPink, style = Fill)
        }
        innerEar(true); innerEar(false)
        // 大眼睛 + 高光
        for (ex in listOf(.40f, .60f)) {
            drawCircle(Color.White, w * .055f, p(ex, .46f))
            drawCircle(deep, w * .038f, p(ex, .47f))
            drawCircle(Color.White, w * .014f, p(ex - .012f, .445f))
        }
        // 腮红
        drawOval(PlushEarPink.copy(alpha = .85f), topLeft = p(.30f, .55f), size = Size(w * .11f, h * .055f))
        drawOval(PlushEarPink.copy(alpha = .85f), topLeft = p(.59f, .55f), size = Size(w * .11f, h * .055f))
        // ω 嘴
        val mouthY = h * .585f
        drawArc(deep, 20f, 140f, false, topLeft = p(.455f, .565f), size = Size(w * .045f, h * .05f), style = Stroke(1.6.dp.toPx()))
        drawArc(deep, 20f, 140f, false, topLeft = p(.50f, .565f), size = Size(w * .045f, h * .05f), style = Stroke(1.6.dp.toPx()))
        drawLine(deep, p(.50f, .575f), Offset(w * .5f, mouthY), 1.6.dp.toPx())
        // 抱着的奶白「+」卡（下半身前）
        val card = Rect(p(.415f, .68f), Size(w * .17f, h * .20f))
        drawRoundRect(PlushMilky, card.topLeft, card.size, CornerRadius(6.dp.toPx(), 6.dp.toPx()))
        val lw = 2.4.dp.toPx()
        drawLine(deep, Offset(w * .5f, h * .735f), Offset(w * .5f, h * .825f), lw)
        drawLine(deep, Offset(w * .455f, h * .78f), Offset(w * .545f, h * .78f), lw)
        // 小爪（卡两侧各一只）
        drawCircle(bodyBlue, w * .035f, p(.40f, .76f))
        drawCircle(bodyBlue, w * .035f, p(.60f, .76f))
    }
}

/** 圣诞阅读页角落的蔓越莓红小蝴蝶结。 */
@Composable
fun ChristmasBow(modifier: Modifier = Modifier) {
    val cranberry = Color(0xFFB3402E)
    Canvas(modifier.size(34.dp)) {
        val cx = size.width / 2
        val cy = size.height / 2
        val s = size.width
        fun loop(mirror: Boolean) {
            val dir = if (mirror) -1f else 1f
            val p = Path().apply {
                moveTo(cx, cy)
                cubicTo(cx + dir * s * .06f, cy - s * .30f, cx + dir * s * .38f, cy - s * .34f, cx + dir * s * .40f, cy - s * .08f)
                cubicTo(cx + dir * s * .41f, cy + s * .16f, cx + dir * s * .10f, cy + s * .20f, cx, cy)
                close()
            }
            drawPath(p, cranberry, style = Fill)
        }
        loop(false); loop(true)
        // 垂带
        drawLine(cranberry, Offset(cx - s * .05f, cy + s * .10f), Offset(cx - s * .14f, cy + s * .38f), s * .09f)
        drawLine(cranberry, Offset(cx + s * .05f, cy + s * .10f), Offset(cx + s * .14f, cy + s * .38f), s * .09f)
        drawCircle(Color(0xFF8F2F22), s * .085f, Offset(cx, cy))
    }
}

/** 上班猫奶油粉编辑纸左下角的雾蓝小马克杯（带热气）。 */
@Composable
fun DeskMug(modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 44.dp, height = 52.dp)) {
        val w = size.width
        val h = size.height
        // 热气（两道波形）
        val steam = Stroke(width = 1.8.dp.toPx())
        for (sx in listOf(.36f, .58f)) {
            val p = Path().apply {
                moveTo(w * sx, h * .06f)
                cubicTo(w * (sx - .06f), h * .16f, w * (sx + .06f), h * .22f, w * sx, h * .32f)
            }
            drawPath(p, DeskMistBlue, style = steam)
        }
        // 杯身
        drawRoundRect(DeskMistBlue, Offset(w * .16f, h * .36f), Size(w * .56f, h * .44f), CornerRadius(4f, 4f), style = Fill)
        // 杯口奶白
        drawRoundRect(Color(0xFFFFFDF7), Offset(w * .20f, h * .39f), Size(w * .48f, h * .10f), CornerRadius(3f, 3f), style = Fill)
        // 把手
        drawArc(DeskMistBlue, -70f, 140f, false, topLeft = Offset(w * .64f, h * .46f), size = Size(w * .28f, h * .24f), style = Stroke(2.4.dp.toPx()))
        // 小碟
        drawOval(DeskMistBlue.copy(alpha = .7f), topLeft = Offset(w * .08f, h * .82f), size = Size(w * .76f, h * .08f))
    }
}

/** 上班猫奶油粉的玫红小爱心（选中切换/菜单当前项用；纯装饰，尺寸由调用方给）。 */
@Composable
fun DeskHeart(modifier: Modifier = Modifier, color: Color = DeskRose) {
    Canvas(modifier.size(14.dp)) {
        drawHeartPath(size.width / 2, size.height / 2, size.width * .9f, color)
    }
}

private fun DrawScope.drawPawPrint(cx: Float, cy: Float, s: Float, color: Color) {
    // 主肉垫 + 上方四趾（保存喷发里的小爪印，设计稿「小爪印」）。
    drawOval(color, topLeft = Offset(cx - s * .38f, cy - s * .08f), size = Size(s * .76f, s * .58f))
    val toes = listOf(-.30f to -.34f, -.11f to -.46f, .11f to -.46f, .30f to -.34f)
    for ((dx, dy) in toes) {
        drawOval(color, topLeft = Offset(cx + dx * s - s * .11f, cy + dy * s - s * .14f), size = Size(s * .22f, s * .28f))
    }
}

/**
 * 上班猫奶油粉保存喷发（设计稿 ①新建键注「保存时迸出小爱心、小星星和小爪印」）：
 * 从纸面上方中央向外迸出玫红爱心、手绘粉四角星与雾蓝小爪印，650ms 淡出后回调。
 * 纯装饰覆盖层，不拦截点击（Canvas 本身不吃手势），由编辑页在保存瞬间触发一次。
 */
@Composable
fun DeskSaveBurst(modifier: Modifier = Modifier, onFinished: () -> Unit = {}) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(650))
        onFinished()
    }
    Canvas(modifier) {
        val t = progress.value
        if (t <= 0f) return@Canvas
        val ease = 1f - (1f - t) * (1f - t)
        val cx = size.width / 2
        val cy = size.height * .32f
        val maxR = minOf(size.width, size.height) * .42f
        val alpha = (1f - t).coerceIn(0f, 1f)
        for (i in 0 until 15) {
            val angle = i * 2.399963f // golden angle spread
            val frac = ((i * 37) % 10) / 9f
            val r = maxR * (0.25f + 0.75f * frac) * ease
            val px = cx + kotlin.math.cos(angle) * r
            val py = cy + kotlin.math.sin(angle) * r * .72f
            val s = (9f + (i % 4) * 2.2f).dp.toPx() * (0.7f + 0.5f * ease)
            when (i % 3) {
                0 -> drawHeartPath(px, py, s, DeskRose.copy(alpha = alpha))
                1 -> drawFourPointStar(px, py, s * .62f, DeskHandPink.copy(alpha = alpha))
                else -> drawPawPrint(px, py, s, DeskMistBlue.copy(alpha = alpha))
            }
        }
    }
}

/** Box 占位尺寸保持和原 FAB 一致时用（毛绒怪）。 */
@Composable
fun PlushFabPlaceholderBox(modifier: Modifier = Modifier) {
    Box(modifier.size(56.dp))
}

/** 2.5.5.8 夜雪松金酒红字（设计稿编辑/阅读正文与卡片标题），奶油纸上对比约 10:1。 */
val ChristmasWineInk = Color(0xFF7A1E2D)

/** 2.5.5.8 落日邮筒卡片三色轮换（设计稿奶油 / 粉 / 浅黄三张卡叠在景上），按笔记 id 稳定取色。 */
fun sunsetCardSurface(seed: Long): Color = when (((seed % 3) + 3) % 3) {
    0L -> Color(0xFFFDF0D6)
    1L -> Color(0xFFF7D5C8)
    else -> Color(0xFFFBE8B8)
}

/** 2.5.5.8 场景主题卡片的正文内边距补偿：给 [sceneCardArt] 的左右小图让位（只加横向，不加高）。 */
fun sceneCardArtStartDp(palette: CangxiaPaletteOption): Int = if (palette.isChristmasB) 70 else 0
fun sceneCardArtEndDp(palette: CangxiaPaletteOption): Int = when {
    palette.isSunsetPostbox -> 60
    palette.isChristmasB -> 26
    else -> 0
}

/**
 * 2.5.5.8 三套场景主题卡片专用层（画在卡面底色之后、内容之前，跟卡片圆角裁切）：
 * 深海灯塔信——左缘奶油/珊瑚斜条纹；落日邮筒——右侧一枚小插图（枝叶 / 远山轮换）；
 * 夜雪松金——左侧圣诞小图缩略（树 / 小屋 / 雪人 / 灯笼 / 礼物轮换）+ 右侧酒红箭头。
 * 小图都按卡片高度居中、尺寸固定，卡片不因此变高。其它主题原样返回。
 */
fun Modifier.sceneCardArt(palette: CangxiaPaletteOption, seed: Long): Modifier = when {
    palette.isLighthouseLetter -> drawBehind {
        val stripeW = 6.dp.toPx()
        clipRect(0f, 0f, stripeW, size.height) {
            drawRect(Color(0xFFF5E9CB), Offset(0f, 0f), Size(stripeW, size.height))
            val step = 10.dp.toPx(); val band = 5.dp.toPx()
            var y = -stripeW * 2
            while (y < size.height + stripeW) {
                val p = Path().apply {
                    moveTo(0f, y + stripeW); lineTo(stripeW, y); lineTo(stripeW, y + band); lineTo(0f, y + stripeW + band); close()
                }
                drawPath(p, Color(0xFFE77E72))
                y += step
            }
        }
    }
    palette.isSunsetPostbox -> drawBehind {
        val cx = size.width - 34.dp.toPx(); val cy = size.height * .5f
        when (((seed % 3) + 3) % 3) {
            1L -> {
                // 远山 + 小太阳
                drawCircle(Color(0xFFF3B04E).copy(alpha = .85f), 5.dp.toPx(), Offset(cx + 9.dp.toPx(), cy - 9.dp.toPx()))
                val m = Path().apply {
                    moveTo(cx - 24.dp.toPx(), cy + 12.dp.toPx())
                    lineTo(cx - 8.dp.toPx(), cy - 8.dp.toPx()); lineTo(cx, cy + 2.dp.toPx())
                    lineTo(cx + 8.dp.toPx(), cy - 4.dp.toPx()); lineTo(cx + 24.dp.toPx(), cy + 12.dp.toPx()); close()
                }
                drawPath(m, Color(0xFFB9705A).copy(alpha = .85f))
                val m2 = Path().apply {
                    moveTo(cx - 18.dp.toPx(), cy + 12.dp.toPx()); lineTo(cx - 6.dp.toPx(), cy + 2.dp.toPx())
                    lineTo(cx + 6.dp.toPx(), cy + 12.dp.toPx()); close()
                }
                drawPath(m2, Color(0xFF8F4E3E).copy(alpha = .7f))
            }
            else -> drawLeafSprig(cx, cy + 18.dp.toPx(), 40.dp.toPx(), if (seed % 2 == 0L) SunsetOlive else Color(0xFF8C8A45), 10f)
        }
    }
    palette.isChristmasB -> drawBehind {
        val t = 46.dp.toPx(); val left = 14.dp.toPx(); val top = (size.height - t) / 2
        drawChristmasThumb(left, top, t, seed)
        val ax = size.width - 18.dp.toPx(); val ay = size.height / 2
        val arrow = Path().apply { moveTo(ax - 4.dp.toPx(), ay - 7.dp.toPx()); lineTo(ax + 3.dp.toPx(), ay); lineTo(ax - 4.dp.toPx(), ay + 7.dp.toPx()) }
        drawPath(arrow, ChristmasWineInk.copy(alpha = .75f), style = Stroke(1.8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
    else -> this
}

/** 2.5.5.8 圣诞卡片左侧小图：深绿夜底金框里一幅小圣诞画（树/小屋/雪人/灯笼/礼物按 seed 轮换）。 */
private fun DrawScope.drawChristmasThumb(x: Float, y: Float, s: Float, seed: Long) {
    val gold = Color(0xFFD9A83C)
    val r = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    drawRoundRect(Color.Black.copy(alpha = .18f), Offset(x + 1.5.dp.toPx(), y + 2.dp.toPx()), Size(s, s), r)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF1C3D33), Color(0xFF0F2A21)), startY = y, endY = y + s), Offset(x, y), Size(s, s), r)
    drawRect(Color(0xFFF6EEDD).copy(alpha = .9f), Offset(x, y + s * .80f), Size(s, s * .20f - 1.dp.toPx()))
    for (k in 0 until 6) drawCircle(Color.White.copy(alpha = .7f), .9.dp.toPx(), Offset(x + s * (((k * 37) % 90) / 100f + .05f), y + s * (((k * 23) % 60) / 100f + .06f)))
    val cx = x + s / 2
    when ((((seed % 5) + 5) % 5).toInt()) {
        0 -> {
            for ((i, f) in listOf(.30f, .42f, .54f).withIndex()) {
                val half = s * (.14f + i * .07f)
                val tier = Path().apply { moveTo(cx, y + s * (f - .14f)); lineTo(cx - half, y + s * (f + .14f)); lineTo(cx + half, y + s * (f + .14f)); close() }
                drawPath(tier, Color(0xFF3E8A62))
            }
            drawRect(Color(0xFF7A4A21), Offset(cx - 2.dp.toPx(), y + s * .68f), Size(4.dp.toPx(), s * .12f))
            drawStar5Shape(cx, y + s * .14f, 4.dp.toPx(), gold)
            drawCircle(ChristmasBerry, 1.6.dp.toPx(), Offset(cx - s * .08f, y + s * .48f))
            drawCircle(gold, 1.6.dp.toPx(), Offset(cx + s * .10f, y + s * .60f))
        }
        1 -> {
            drawRect(Color(0xFFE9D3A6), Offset(cx - s * .26f, y + s * .48f), Size(s * .52f, s * .32f))
            val roof = Path().apply { moveTo(cx - s * .34f, y + s * .50f); lineTo(cx, y + s * .24f); lineTo(cx + s * .34f, y + s * .50f); close() }
            drawPath(roof, ChristmasBerry.shaded(.8f))
            drawLine(Color.White, Offset(cx - s * .34f, y + s * .50f), Offset(cx, y + s * .24f), 2.dp.toPx())
            drawLine(Color.White, Offset(cx, y + s * .24f), Offset(cx + s * .34f, y + s * .50f), 2.dp.toPx())
            drawRect(Color(0xFFFFC978), Offset(cx - s * .16f, y + s * .56f), Size(s * .10f, s * .10f))
            drawRect(Color(0xFFFFC978), Offset(cx + s * .06f, y + s * .56f), Size(s * .10f, s * .10f))
        }
        2 -> {
            drawCircle(Color.White, s * .17f, Offset(cx, y + s * .64f))
            drawCircle(Color.White, s * .12f, Offset(cx, y + s * .38f))
            drawRect(ChristmasBerry, Offset(cx - s * .13f, y + s * .47f), Size(s * .26f, s * .05f))
            drawRect(Color(0xFF2E2110), Offset(cx - s * .10f, y + s * .20f), Size(s * .20f, s * .07f))
            drawCircle(Color(0xFF2E2110), 1.dp.toPx(), Offset(cx - s * .04f, y + s * .36f))
            drawCircle(Color(0xFF2E2110), 1.dp.toPx(), Offset(cx + s * .04f, y + s * .36f))
            drawCircle(Color(0xFFE58A3A), 1.2.dp.toPx(), Offset(cx, y + s * .40f))
        }
        3 -> {
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD27A).copy(alpha = .7f), Color.Transparent), center = Offset(cx, y + s * .52f), radius = s * .36f), s * .36f, Offset(cx, y + s * .52f))
            drawRoundRect(Color(0xFFFFC978), Offset(cx - s * .15f, y + s * .34f), Size(s * .30f, s * .36f), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
            drawRoundRect(gold.shaded(.7f), Offset(cx - s * .15f, y + s * .34f), Size(s * .30f, s * .36f), CornerRadius(2.dp.toPx(), 2.dp.toPx()), style = Stroke(1.6.dp.toPx()))
            drawLine(gold.shaded(.7f), Offset(cx, y + s * .34f), Offset(cx, y + s * .70f), 1.2.dp.toPx())
            drawLine(gold.shaded(.7f), Offset(cx - s * .15f, y + s * .52f), Offset(cx + s * .15f, y + s * .52f), 1.2.dp.toPx())
            val cap = Path().apply { moveTo(cx - s * .20f, y + s * .34f); lineTo(cx, y + s * .22f); lineTo(cx + s * .20f, y + s * .34f); close() }
            drawPath(cap, gold.shaded(.7f))
            drawCircle(gold, s * .04f, Offset(cx, y + s * .18f), style = Stroke(1.dp.toPx()))
        }
        else -> drawGiftShape(cx, y + s * .58f, s * .62f, gold)
    }
    drawRoundRect(gold.copy(alpha = .85f), Offset(x, y), Size(s, s), r, style = Stroke(1.2.dp.toPx()))
}

/** 2.5.5.8 深海灯塔信卡片星标：常态薄荷描边空心，重要（>0）时珊瑚实心（设计稿卡片右下星）。 */
@Composable
fun LighthouseCardStar(filled: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier.size(18.dp)) {
        val cx = size.width / 2; val cy = size.height / 2 + .5.dp.toPx(); val r = size.width * .46f
        val p = Path().apply {
            for (i in 0 until 10) {
                val ang = -PI / 2 + i * PI / 5
                val rad = if (i % 2 == 0) r else r * .46f
                val x = cx + cos(ang).toFloat() * rad; val y = cy + sin(ang).toFloat() * rad
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        if (filled) drawPath(p, Color(0xFFE77E72))
        else drawPath(p, LighthouseMint, style = Stroke(1.5.dp.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** 2.5.5.8 深海灯塔信 FAB 白羽毛笔（设计稿珊瑚圆钮里的白羽笔）。 */
@Composable
fun LighthouseQuillIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier.size(28.dp)) {
        val w = size.width; val h = size.height
        val vane = Path().apply {
            moveTo(w * .80f, h * .10f)
            cubicTo(w * .52f, h * .14f, w * .30f, h * .36f, w * .26f, h * .66f)
            lineTo(w * .34f, h * .62f)
            cubicTo(w * .52f, h * .56f, w * .74f, h * .40f, w * .80f, h * .10f)
            close()
        }
        drawPath(vane, color)
        // 羽枝缺口（珊瑚底色透出来的斜切）
        val notch = Color(0xFFE77E72)
        drawLine(notch, Offset(w * .44f, h * .34f), Offset(w * .54f, h * .30f), 1.4.dp.toPx())
        drawLine(notch, Offset(w * .36f, h * .48f), Offset(w * .46f, h * .45f), 1.4.dp.toPx())
        drawLine(notch, Offset(w * .78f, h * .14f), Offset(w * .30f, h * .64f), 1.dp.toPx())
        drawLine(color, Offset(w * .30f, h * .64f), Offset(w * .18f, h * .86f), 1.8.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

/** 2.5.5.8 落日邮筒阅读页收尾：细线中间一枝橄榄枝（设计稿阅读页底部）。 */
@Composable
fun SunsetReadingFooter(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(40.dp)) {
        val w = size.width; val cy = size.height * .55f
        val line = Color(0xFFC99A63).copy(alpha = .6f)
        drawLine(line, Offset(w * .06f, cy), Offset(w * .5f - 26.dp.toPx(), cy), 1.dp.toPx())
        drawLine(line, Offset(w * .5f + 26.dp.toPx(), cy), Offset(w * .94f, cy), 1.dp.toPx())
        drawLeafSprig(w * .5f - 16.dp.toPx(), cy + 6.dp.toPx(), 34.dp.toPx(), SunsetOlive, 62f)
    }
}
