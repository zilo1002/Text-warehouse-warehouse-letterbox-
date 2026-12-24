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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
    else -> null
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
 * 非 B/D 返回空盒，调用方 matchParentSize 时不占位。
 */
@Composable
fun SceneEditorDecoration(palette: CangxiaPaletteOption, modifier: Modifier = Modifier) {
    if (!palette.isLighthouseLetter && !palette.isSunsetPostbox) return
    Canvas(modifier) {
        val w = size.width; val h = size.height
        fun pp(x: Float, y: Float) = Offset(w * x, h * y)
        if (palette.isLighthouseLetter) {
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
                // 信封翻盖：从上左右两角斜线收向中央偏上一点，金色四角星封在交点上。
                val apexY = 34.dp.toPx().coerceAtMost(size.height * .45f)
                val apex = Offset(size.width / 2, apexY)
                val lw = 1.4.dp.toPx()
                drawLine(palette.accent.copy(alpha = .55f), Offset(2.dp.toPx(), 2.dp.toPx()), apex, lw)
                drawLine(palette.accent.copy(alpha = .55f), Offset(size.width - 2.dp.toPx(), 2.dp.toPx()), apex, lw)
                drawFourPointStar(apex.x, apex.y, 7.dp.toPx(), palette.accent)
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
