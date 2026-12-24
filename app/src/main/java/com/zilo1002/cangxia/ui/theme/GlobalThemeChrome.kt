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
private fun DrawScope.drawChristmasPaperTexture(w: Float, h: Float) {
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
        listOf(Color(0xFFB53A4D), Color(0xFF8E2434), Color(0xFF7A1E2D)),
        startY = cy - s * .08f, endY = cy + s * .48f,
    )
    val lidBrush = Brush.verticalGradient(
        listOf(Color(0xFFC0455A), Color(0xFFA52B3E)),
        startY = cy - s * .22f, endY = cy - s * .04f,
    )
    val ribbonBrush = Brush.horizontalGradient(
        listOf(gold.lightened(.25f), gold, gold.shaded(.8f)),
        startX = cx - s * .42f, endX = cx + s * .42f,
    )
    drawRect(boxBrush, Offset(cx - s * .36f, cy - s * .08f), Size(s * .72f, s * .56f))
    drawRect(lidBrush, Offset(cx - s * .42f, cy - s * .22f), Size(s * .84f, s * .18f))
    drawRect(ribbonBrush, Offset(cx - s * .05f, cy - s * .22f), Size(s * .10f, s * .70f))
    drawRect(ribbonBrush, Offset(cx - s * .42f, cy + s * .10f), Size(s * .84f, s * .08f))
    drawRect(Color.White.copy(alpha = .16f), Offset(cx - s * .36f, cy - s * .08f), Size(s * .18f, s * .56f))
    drawRect(Color.White.copy(alpha = .2f), Offset(cx - s * .42f, cy - s * .22f), Size(s * .84f, s * .04f))
    drawBowShape(cx, cy - s * .30f, s * .22f, gold)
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
    if (!palette.isLighthouseLetter && !palette.isSunsetPostbox && !palette.isChristmasB) return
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
        } else if (palette.isLighthouseLetter) {
            val cream = palette.ink; val coral = palette.accent
            val stars = listOf(.08f to .05f, .22f to .09f, .45f to .04f, .68f to .08f, .88f to .05f, .55f to .12f, .15f to .16f, .80f to .15f)
            for ((sx, sy) in stars) drawFourPointStar(w * sx, h * sy, 5.dp.toPx(), cream.copy(alpha = .8f))
            // 底部海岸波纹两道
            for (row in 0..1) {
                val baseY = h - (18f + row * 14f).dp.toPx()
                val path = Path().apply {
                    moveTo(0f, baseY)
                    var x = 0f; var up = true
                    while (x < w) { x += w * .06f; val y = baseY + if (up) -4.dp.toPx() else 4.dp.toPx(); lineTo(minOf(x, w), y); up = !up }
                    lineTo(w, h); lineTo(0f, h); close()
                }
                drawPath(path, palette.paper.copy(alpha = .55f + row * .18f), style = Fill)
            }
            drawMiniLighthouse(w * .10f, h - 24.dp.toPx(), 64.dp.toPx(), cream, coral)
        } else {
            // 落日
            drawCircle(Color(0xFFF3B04E), 26.dp.toPx(), pp(.82f, .10f))
            drawCircle(Color(0xFFF7C489).copy(alpha = .55f), 40.dp.toPx(), pp(.82f, .10f))
            // 三层山丘（底部）
            val hills = listOf(
                Triple(.30f, 54.dp.toPx(), Color(0xFFF3C98E)),
                Triple(.55f, 72.dp.toPx(), Color(0xFFE8A567)),
                Triple(.78f, 90.dp.toPx(), Color(0xFFD98A4E)),
            )
            for ((cxF, hh, col) in hills) {
                val path = Path().apply {
                    moveTo(0f, h)
                    cubicTo(w * .18f, h - hh * 1.35f, w * .34f, h - hh * .45f, w * cxF, h - hh)
                    cubicTo(w * .70f, h - hh * 1.55f, w * .86f, h - hh * .5f, w, h - hh * .8f)
                    lineTo(w, h); close()
                }
                drawPath(path, col.copy(alpha = .85f), style = Fill)
            }
            // 左下橄榄枝：弧茎 + 两侧叶
            val stem = Path().apply {
                moveTo(w * .05f, h - 26.dp.toPx())
                quadraticTo(w * .10f, h - 58.dp.toPx(), w * .16f, h - 66.dp.toPx())
            }
            drawPath(stem, SunsetOlive, style = Stroke(2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
            for (i in 0..3) {
                val t = i / 3f
                val bx = w * (.06f + .09f * t); val by = h - (34f + 28f * t).dp.toPx()
                drawOval(SunsetOlive.copy(alpha = .9f), Offset(bx - 13.dp.toPx(), by - 4.dp.toPx()), Size(20.dp.toPx(), 8.dp.toPx()))
                drawOval(SunsetOlive.copy(alpha = .9f), Offset(bx + 2.dp.toPx(), by - 10.dp.toPx()), Size(20.dp.toPx(), 8.dp.toPx()))
            }
        }
    }
}

/** 2.5.5.4 深海灯塔信阅读页底部海岸条（效果图阅读页下缘夜海+灯塔）。约90dp。 */
@Composable
fun LighthouseReadingCoast(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(90.dp)) {
        val w = size.width; val h = size.height
        drawRect(Color(0xFF0E1A37), Offset(0f, 0f), Size(w, h))
        val sea = Path().apply {
            moveTo(0f, h * .55f)
            cubicTo(w * .25f, h * .30f, w * .45f, h * .70f, w * .65f, h * .48f)
            cubicTo(w * .82f, h * .32f, w * .92f, h * .58f, w, h * .52f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(sea, Color(0xFF1B2C52), style = Fill)
        for (sx in listOf(.12f, .30f, .55f, .78f, .92f)) drawFourPointStar(w * sx, h * .18f, 4.dp.toPx(), Color(0xFFF5E9CB).copy(alpha = .85f))
        drawMiniLighthouse(w * .18f, h * .78f, 56.dp.toPx(), Color(0xFFF5E9CB), Color(0xFFE77E72))
        // 光束
        val beam = Path().apply {
            moveTo(w * .18f, h * .20f); lineTo(w * .52f, h * .34f); lineTo(w * .52f, h * .52f); close()
        }
        drawPath(beam, Color(0xFFFFE9A8).copy(alpha = .35f), style = Fill)
        // 右侧小屋暖窗
        drawRect(Color(0xFFF5E9CB), Offset(w * .82f, h * .58f), Size(30.dp.toPx(), 20.dp.toPx()))
        drawRect(Color(0xFFFFC978), Offset(w * .82f + 9.dp.toPx(), h * .58f + 7.dp.toPx()), Size(12.dp.toPx(), 10.dp.toPx()))
    }
}

/** 2.5.5.4 落日邮筒阅读页顶部落日横幅（效果图阅读页上缘太阳+山丘+云）。约110dp。 */
@Composable
fun SunsetReadingBanner(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(110.dp)) {
        val w = size.width; val h = size.height
        drawRect(Color(0xFFF9D9A0), Offset(0f, 0f), Size(w, h))
        drawCircle(Color(0xFFF6B84E), 30.dp.toPx(), Offset(w * .30f, h * .52f))
        drawCircle(Color(0xFFF9E3B0).copy(alpha = .7f), 46.dp.toPx(), Offset(w * .30f, h * .52f))
        // 云
        drawOval(Color.White.copy(alpha = .75f), Offset(w * .62f, h * .18f), Size(70.dp.toPx(), 16.dp.toPx()))
        drawOval(Color.White.copy(alpha = .6f), Offset(w * .10f, h * .24f), Size(54.dp.toPx(), 13.dp.toPx()))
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

/** 2.5.5.5 圣诞阅读页邮票：圣诞树邮票 + 右侧邮戳圆环与波浪线（效果图阅读页纸面右上）。 */
@Composable
fun ChristmasStamp(modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 70.dp, height = 56.dp)) {
        val w = size.width; val h = size.height
        val gold = Color(0xFFD9A83C)
        val green = Color(0xFF1E4D3B)
        val cream = Color(0xFFFFF6E0)
        // 2.5.5.6 邮票面：偏移落影 + 奶油渐变 + 齿孔点（比 2.5.5.5 的平整奶油面多一层纸感）。
        val stampBrush = Brush.linearGradient(
            listOf(Color(0xFFFFF6E0), Color(0xFFF3E2B8)),
            start = Offset(2.dp.toPx(), 2.dp.toPx()), end = Offset(w * .62f, h),
        )
        drawRoundRect(Color.Black.copy(alpha = .18f), Offset(5.dp.toPx(), 6.dp.toPx()), Size(w * .62f, h - 4.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
        drawRoundRect(stampBrush, Offset(2.dp.toPx(), 2.dp.toPx()), Size(w * .62f, h - 4.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
        drawRoundRect(gold.copy(alpha = .65f), Offset(2.dp.toPx(), 2.dp.toPx()), Size(w * .62f, h - 4.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()), style = Stroke(1.2.dp.toPx()))
        val perf = Color(0xFFD9CBA6).copy(alpha = .9f)
        for (i in 1..6) {
            val px = 2.dp.toPx() + (w * .62f - 4.dp.toPx()) * i / 7f
            drawCircle(perf, 1.2.dp.toPx(), Offset(px, 4.5.dp.toPx()))
            drawCircle(perf, 1.2.dp.toPx(), Offset(px, h - 4.5.dp.toPx()))
        }
        for (i in 1..4) {
            val py = 2.dp.toPx() + (h - 4.dp.toPx()) * i / 5f
            drawCircle(perf, 1.2.dp.toPx(), Offset(4.5.dp.toPx(), py))
            drawCircle(perf, 1.2.dp.toPx(), Offset(2.dp.toPx() + w * .62f - 2.5.dp.toPx(), py))
        }
        // 圣诞树（三层三角 + 树干 + 金星）
        val tx = w * .33f
        val tiers = listOf(Triple(.30f, .34f, .30f), Triple(.36f, .50f, .48f), Triple(.42f, .66f, .66f))
        for ((twF, topF, botF) in tiers) {
            val t = Path().apply {
                moveTo(tx, h * topF); lineTo(tx - w * twF * .5f, h * botF); lineTo(tx + w * twF * .5f, h * botF); close()
            }
            // 2.5.5.6 树层：偏移深绿影 + 本色 + 左斜面高光线。
            val treeShX = 1.5.dp.toPx(); val treeShY = 2.dp.toPx()
            withTransform({ translate(treeShX, treeShY) }) {
                drawPath(t, Color(0xFF0E3325).copy(alpha = .35f), style = Fill)
            }
            drawPath(t, green, style = Fill)
            drawLine(Color(0xFF35785B).copy(alpha = .55f), Offset(tx, h * topF), Offset(tx - w * twF * .5f, h * botF), 1.dp.toPx())
        }
        drawRect(Color(0xFF7A4A21), Offset(tx - 2.dp.toPx(), h * .66f), Size(4.dp.toPx(), h * .14f))
        drawStar5Shape(tx, h * .26f, 4.5.dp.toPx(), gold)
        drawCircle(ChristmasBerry, 2.dp.toPx(), Offset(tx - w * .08f, h * .52f))
        drawCircle(gold, 2.dp.toPx(), Offset(tx + w * .07f, h * .58f))
        drawCircle(Color.White.copy(alpha = .7f), 1.dp.toPx(), Offset(tx - w * .08f - .7.dp.toPx(), h * .52f - .7.dp.toPx()))
        drawCircle(Color.White.copy(alpha = .7f), 1.dp.toPx(), Offset(tx + w * .07f - .7.dp.toPx(), h * .58f - .7.dp.toPx()))
        // 邮戳：双圆环 + 波浪线
        val post = Color(0xFF8F7D58).copy(alpha = .85f)
        drawCircle(post.copy(alpha = .15f), w * .15f, Offset(w * .72f + 2.dp.toPx(), h * .42f + 2.dp.toPx()), style = Stroke(1.4.dp.toPx()))
        drawCircle(post.copy(alpha = .15f), w * .205f, Offset(w * .72f + 2.dp.toPx(), h * .42f + 2.dp.toPx()), style = Stroke(1.1.dp.toPx()))
        drawCircle(post, w * .15f, Offset(w * .72f, h * .42f), style = Stroke(1.4.dp.toPx()))
        drawCircle(post, w * .205f, Offset(w * .72f, h * .42f), style = Stroke(1.1.dp.toPx()))
        val wave = Path().apply {
            moveTo(w * .82f, h * .62f)
            var x = w * .82f; var up = true
            while (x < w * .99f) { x += w * .045f; lineTo(minOf(x, w), h * .62f + if (up) -3.dp.toPx() else 3.dp.toPx()); up = !up }
        }
        drawPath(wave, post, style = Stroke(1.3.dp.toPx()))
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
