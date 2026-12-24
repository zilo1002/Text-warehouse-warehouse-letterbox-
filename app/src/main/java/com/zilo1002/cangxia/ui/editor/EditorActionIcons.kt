package com.zilo1002.cangxia.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Videocam
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.ui.theme.DeskRose
import com.zilo1002.cangxia.ui.theme.NeoEmphasis
import com.zilo1002.cangxia.ui.theme.NeoKeyYellow
import com.zilo1002.cangxia.ui.theme.NeoOutline
import com.zilo1002.cangxia.ui.theme.PlushEarPink
import com.zilo1002.cangxia.ui.theme.PlushMilky
import com.zilo1002.cangxia.ui.theme.isDeskCreamPink
import com.zilo1002.cangxia.ui.theme.isNeoBrutalism
import com.zilo1002.cangxia.ui.theme.isPlushStarBlue
import com.zilo1002.cangxia.ui.theme.isChristmasB
import com.zilo1002.cangxia.ui.theme.isLighthouseLetter
import com.zilo1002.cangxia.ui.theme.isSunsetPostbox
import com.zilo1002.cangxia.ui.theme.LighthouseMint
import com.zilo1002.cangxia.ui.theme.SunsetOlive
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaPaletteOption
import com.zilo1002.cangxia.ui.theme.ICON_OUTLINE_STEP_DP
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import androidx.compose.ui.graphics.luminance

/**
 * 2.4.9.6: the daytime C+E composite (A1910242) landed in code at last, as drawn glyphs.
 * Order matches that sheet: undo, redo, voice, draw, image, template, background, paper,
 * fold (H's three-part page, not a star), bullet, emoji, divider, tag, font, paragraph, sticker.
 * E supplied draw/image/template/paper/emoji/divider/tag/sticker; the rest keep C's rounded forms.
 * Each glyph is drawn in the toolbar ink with one accent detail (pencil tip, sun, stamp dot…),
 * so the cat themes' yellow-green eye colour shows in the bar instead of plain black.
 */
internal enum class EditorToolGlyph {
    UNDO, REDO, VOICE, DRAW, IMAGE, TEMPLATE, BACKGROUND, PAPER, FOLD, BULLET, EMOJI, DIVIDER, TAG, FONT, PARAGRAPH, STICKER,
}

/** The accent detail colour for the bottom toolbar: the photo tint over a picture, the cat yellow-green
 *  in the two cat themes, otherwise the palette's accentDark. */
internal fun editorToolbarDetailTint(palette: CangxiaPaletteOption, overPhotoTint: Color?): Color = when {
    overPhotoTint != null -> overPhotoTint
    palette.key == "cat_day" || palette.key == "cat_night" -> palette.accent
    // 2.5.5.4: 全局主题编辑页每图标强调色对图——B薄荷（效果图Aa调色盘）、D橄榄（效果图底栏描边）。
    palette.isLighthouseLetter -> LighthouseMint
    palette.isSunsetPostbox -> SunsetOlive
    // 2.5.5.5 圣诞最终组合版：编辑底栏细描边跟着效果图的金线走（深绿托盘上金色可见，弃 accentDark 深金棕）。
    palette.isChristmasB -> palette.accent
    else -> palette.accentDark
}

/** The editor toolbar's outline is controlled by the same custom-theme master switch as the rest of the UI. */
internal fun editorToolbarOutlineColor(enabled: Boolean, background: Color?, chosen: Color?): Color? {
    if (!enabled || background == null) return null
    return chosen?.copy(alpha = 1f) ?: if (background.luminance() > .5f) Color.Black else Color.White
}

/** Top-bar icons stay Material (the C+E sheet only redrew the bottom strip). */
internal object EditorActionIcons {
    val mood = Icons.Default.SentimentSatisfiedAlt
    val preview = Icons.Default.Preview
    fun eyeProtection(enabled: Boolean) = if (enabled) Icons.Default.DarkMode else Icons.Default.LightMode
    val video = Icons.Default.Videocam

    fun all(eyeProtectionEnabled: Boolean) = listOf(
        mood, preview, eyeProtection(eyeProtectionEnabled), video,
    )
}

/** One toolbar tool: a drawn glyph over a small label, every tool in the same size cell (1.8.8). */
@Composable
internal fun EditorToolButton(
    glyph: EditorToolGlyph,
    label: String,
    onClick: () -> Unit,
    tint: Color = CangxiaInk,
    detailTint: Color = CangxiaAccentDark,
    enabled: Boolean = true,
    /** 2.4.9.8: the ground the glyph and label sit on (toolbar scrim / paper); null = no outline or flip. */
    background: Color? = null,
    /** 2.5.2.8: selected-tool state for the tagged tools (标签) under the four global themes. */
    active: Boolean = false,
) {
    val palette = CangxiaPalettes.current
    // 2.5.5.5 圣诞最终组合版：未选中工具在深松绿托盘上用奶油字（效果图金线细图标的底色面），
    // 不能沿用默认深棕 CangxiaInk（压在深绿上看不见）；选中垫奶油金浅底时改回 ink，见 glyphInk/标签。
    val effectiveTint = if (palette.isChristmasB && !active) palette.effectiveBackdropInk else tint
    // 1.8.9: a tool that can't be used right now (上一步 / 下一步 with nothing to undo or redo) is greyed out.
    val shown = if (enabled) effectiveTint else effectiveTint.copy(alpha = effectiveTint.alpha * .32f)
    val shownDetail = if (enabled) detailTint else detailTint.copy(alpha = detailTint.alpha * .32f)
    // 2.5.1.4: 工具栏字属于编辑页外表面，主题字体不按底色翻色，原样显示；字形仍保留细描边
    // (EditorToolGlyphIcon)，描边逻辑不受这次收窄影响。
    val labelColor = shown
    val outline = editorToolbarOutlineColor(palette.outlineEnabled, background, palette.outlineColor)
    // 2.5.2.8 四套全局主题：键帽/毛绒球/硬阴影键的按压与选中态。其它主题整段不进分支。
    val gated = palette.isDeskCreamPink || palette.isPlushStarBlue || palette.isNeoBrutalism || palette.isChristmasB || palette.isLighthouseLetter || palette.isSunsetPostbox
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val isPressed = pressed && enabled
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 56.dp)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, interactionSource = interactionSource, indication = if (gated) null else androidx.compose.foundation.LocalIndication.current, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        // 键面 Box：只在三套门控主题里成形；其它主题 glyph+label 原样（indication=null 只去掉按压水纹，布局不变）。
        val keycapModifier: Modifier = when {
            !gated || !enabled && palette.isNeoBrutalism -> Modifier
            palette.isDeskCreamPink -> Modifier
                .drawBehind {
                    // 厚底边：静止 3dp、按下 1dp（键帽往下陷）。
                    val dy = if (isPressed) 1.dp.toPx() else 3.dp.toPx()
                    drawRoundRect(
                        color = if (active) DeskRose.copy(alpha = .55f) else Color(0xFFE3CFC0),
                        topLeft = Offset(0f, dy),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                    )
                }
                .graphicsLayer { translationY = if (isPressed) 2.dp.toPx() else 0f }
                .clip(RoundedCornerShape(12.dp))
                .background(if (active) DeskRose else Color(0xFFFFFDF7))
                .border(1.dp, if (active) DeskRose else Color(0xFFE8AEB4), RoundedCornerShape(12.dp))
            palette.isPlushStarBlue -> Modifier
                .graphicsLayer {
                    val s = if (isPressed) .92f else 1f
                    scaleX = s; scaleY = s
                    translationY = if (active && !isPressed) (-4).dp.toPx() else 0f
                }
                .clip(RoundedCornerShape(16.dp))
                .background(if (active) Color.White else PlushMilky)
                .border(if (active) 3.dp else 1.dp, if (active) PlushEarPink else PlushEarPink.copy(alpha = .6f), RoundedCornerShape(16.dp))
            palette.isNeoBrutalism -> Modifier
                .drawBehind {
                    val off = if (isPressed) 1.dp.toPx() else if (active) 8.dp.toPx() else 5.dp.toPx()
                    drawRoundRect(
                        color = NeoOutline,
                        topLeft = Offset(off, off),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }
                .graphicsLayer {
                    if (isPressed) { translationX = 3.dp.toPx(); translationY = 3.dp.toPx() }
                    else if (active) { translationX = (-3).dp.toPx(); translationY = (-3).dp.toPx() }
                }
                .clip(RoundedCornerShape(2.dp))
                .background(if (active) NeoKeyYellow else Color.White)
                .border(2.5.dp, NeoOutline, RoundedCornerShape(2.dp))
                .alpha(if (enabled) 1f else .4f)
            palette.isLighthouseLetter -> Modifier
                // 2.5.5.8 按设计稿底栏是托盘上的细线图标，不再垫板岩蓝键帽；选中仍垫珊瑚面配深字。
                .graphicsLayer { translationY = if (isPressed) 2.dp.toPx() else 0f }
                .clip(RoundedCornerShape(14.dp))
                .background(if (active) palette.accent else Color.Transparent)
            palette.isSunsetPostbox -> Modifier
                // 2.5.5.8 按设计稿奶油底栏上是酒红棕细线图标，不再垫键帽；选中垫焦橙面白图标。
                .graphicsLayer { translationY = if (isPressed) 2.dp.toPx() else 0f }
                .clip(RoundedCornerShape(14.dp))
                .background(if (active) palette.accent else Color.Transparent)
            palette.isChristmasB -> Modifier
                // 2.5.2.8 圣诞夜雪松金: 效果图是深松绿托盘上的金色细图标——常态无底，选中垫奶油金浅底，
                // 按下沉 2dp + 金描边（不做键帽块，避免盖住托盘的金线图标）。
                .graphicsLayer { translationY = if (isPressed) 2.dp.toPx() else 0f }
                .clip(RoundedCornerShape(14.dp))
                .background(if (active) palette.accentSoft else Color.Transparent)
                .border(if (active || isPressed) 1.dp else 0.dp, palette.accent, RoundedCornerShape(14.dp))
            else -> Modifier
        }
        Box(modifier = keycapModifier.padding(horizontal = if (gated) 6.dp else 0.dp, vertical = if (gated) 4.dp else 0.dp), contentAlignment = Alignment.Center) {
            val glyphInk = when {
                palette.isDeskCreamPink && active -> Color(0xFFFFFDF7)
                palette.isLighthouseLetter && active -> palette.card.onAccent ?: shown
                palette.isSunsetPostbox && active -> palette.card.onAccent ?: shown
                palette.isChristmasB && active -> palette.ink
                palette.isPlushStarBlue && active && !isPressed -> shown
                else -> shown
            }
            val glyphDetail = when {
                palette.isDeskCreamPink && active -> Color(0xFFFFFDF7)
                palette.isLighthouseLetter && active -> palette.card.onAccent ?: shownDetail
                palette.isSunsetPostbox && active -> palette.card.onAccent ?: shownDetail
                palette.isChristmasB && active -> palette.accentDark
                else -> shownDetail
            }
            EditorToolGlyphIcon(glyph, glyphInk, glyphDetail, Modifier.size(24.dp), outline = outline)
        }
        Spacer(modifier = Modifier.height(2.dp))
        // 2.5.1.6: the label is outside-note theme text on the toolbar ground the caller already
        // passes for the glyph (toolbar paper/scrim) — outline only when unreadable there (this is
        // the faint 媒体库 label). Colour stays the literal tint; disabled alpha is judged as shown.
        ThemeText(
            text = label,
            fontSize = 11.sp,
            color = when {
                palette.isDeskCreamPink && active -> DeskRose
                palette.isChristmasB && active -> palette.ink
                else -> labelColor
            },
            maxLines = 1,
            backgroundForOutline = background,
        )
    }
}

@Composable
private fun EditorToolGlyphIcon(glyph: EditorToolGlyph, ink: Color, detail: Color, modifier: Modifier, outline: Color? = null) {
    Canvas(modifier) {
        val s = minOf(size.width, size.height)
        fun p(x: Float, y: Float) = Offset(size.width * x, size.height * y)
        val lw = s * .085f
        val stroke = Stroke(lw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // 2.4.9.8: one pass of the glyph in [gInk]/[gDetail], shifted by ([dx], [dy]) px. The outline
        // pass below replays it eight times in the outline colour; the helpers read the local ink/detail.
        fun drawGlyph(gInk: Color, gDetail: Color, dx: Float, dy: Float) {
            withTransform({ translate(dx, dy) }) {
                val ink = gInk
                val detail = gDetail
        fun line(x1: Float, y1: Float, x2: Float, y2: Float, c: Color = ink, wdt: Float = lw) =
            drawLine(c, p(x1, y1), p(x2, y2), wdt, cap = StrokeCap.Round)
        fun dot(x: Float, y: Float, r: Float, c: Color) = drawCircle(c, s * r, p(x, y))
        fun ring(x: Float, y: Float, r: Float, c: Color = ink) =
            drawCircle(c, s * r, p(x, y), style = stroke)
        fun box(x: Float, y: Float, w: Float, h: Float, r: Float, c: Color = ink) =
            drawRoundRect(c, p(x, y), Size(size.width * w, size.height * h), CornerRadius(s * r, s * r), style = stroke)
        fun arc(x: Float, y: Float, w: Float, h: Float, start: Float, sweep: Float, c: Color = ink) =
            drawArc(c, start, sweep, false, p(x, y), Size(size.width * w, size.height * h), style = stroke)
        fun poly(points: List<Pair<Float, Float>>, c: Color = ink, close: Boolean = false, filled: Boolean = false) {
            val path = Path()
            points.forEachIndexed { i, (x, y) ->
                if (i == 0) path.moveTo(p(x, y).x, p(x, y).y) else path.lineTo(p(x, y).x, p(x, y).y)
            }
            if (close) path.close()
            drawPath(path, c, style = if (filled) androidx.compose.ui.graphics.drawscope.Fill else stroke)
        }
        when (glyph) {
            EditorToolGlyph.UNDO -> {
                arc(.24f, .24f, .52f, .52f, -30f, 220f)
                poly(listOf(.40f to .20f, .22f to .34f, .40f to .48f))
            }
            EditorToolGlyph.REDO -> {
                arc(.24f, .24f, .52f, .52f, -170f, 220f)
                poly(listOf(.60f to .20f, .78f to .34f, .60f to .48f))
            }
            EditorToolGlyph.VOICE -> {
                box(.38f, .10f, .24f, .42f, .12f)
                arc(.27f, .32f, .46f, .46f, 0f, 180f)
                line(.50f, .72f, .50f, .86f)
                line(.35f, .87f, .65f, .87f)
                dot(.50f, .31f, .045f, detail)
            }
            EditorToolGlyph.DRAW -> {
                line(.30f, .72f, .62f, .28f, ink, lw * 1.5f)
                poly(listOf(.58f to .24f, .74f to .16f, .80f to .34f, .68f to .42f), close = true, filled = true)
                line(.55f, .33f, .68f, .44f, detail, lw * 1.2f)
                dot(.75f, .24f, .040f, detail)
                line(.20f, .80f, .42f, .80f)
            }
            EditorToolGlyph.IMAGE -> {
                box(.13f, .18f, .74f, .64f, .08f)
                dot(.67f, .37f, .070f, detail)
                poly(listOf(.20f to .74f, .42f to .52f, .56f to .64f, .70f to .50f, .82f to .74f))
                line(.26f, .30f, .26f, .42f, detail)
                line(.20f, .36f, .32f, .36f, detail)
            }
            EditorToolGlyph.TEMPLATE -> {
                box(.15f, .15f, .30f, .30f, .06f)
                box(.55f, .15f, .30f, .30f, .06f)
                box(.15f, .55f, .30f, .30f, .06f)
                box(.55f, .55f, .30f, .30f, .06f, detail)
                drawRoundRect(detail, p(.64f, .64f), Size(size.width * .12f, size.height * .12f), CornerRadius(s * .03f, s * .03f))
            }
            EditorToolGlyph.BACKGROUND -> {
                ring(.50f, .50f, .35f)
                dot(.39f, .38f, .055f, detail)
                dot(.59f, .32f, .055f, ink)
                dot(.65f, .57f, .055f, detail)
                dot(.42f, .65f, .055f, ink)
                dot(.52f, .48f, .045f, ink)
            }
            EditorToolGlyph.PAPER -> {
                box(.26f, .11f, .48f, .74f, .07f)
                poly(listOf(.56f to .11f, .56f to .30f, .74f to .30f))
                line(.36f, .46f, .65f, .46f)
                line(.36f, .58f, .60f, .58f)
                dot(.65f, .71f, .052f, detail)
            }
            EditorToolGlyph.FOLD -> {
                box(.17f, .13f, .66f, .74f, .06f)
                line(.39f, .13f, .39f, .87f)
                line(.61f, .13f, .61f, .87f)
                line(.17f, .26f, .39f, .26f, detail)
                line(.61f, .26f, .83f, .26f, detail)
            }
            EditorToolGlyph.BULLET -> {
                dot(.27f, .28f, .055f, ink); line(.44f, .28f, .85f, .28f)
                dot(.27f, .50f, .055f, detail); line(.44f, .50f, .85f, .50f)
                dot(.27f, .72f, .055f, ink); line(.44f, .72f, .85f, .72f)
            }
            EditorToolGlyph.EMOJI -> {
                ring(.50f, .50f, .36f)
                dot(.38f, .42f, .042f, ink)
                dot(.62f, .42f, .042f, ink)
                arc(.34f, .46f, .32f, .32f, 15f, 150f)
                dot(.70f, .62f, .045f, detail)
            }
            EditorToolGlyph.DIVIDER -> {
                line(.30f, .28f, .70f, .28f, ink.copy(alpha = .55f))
                line(.30f, .72f, .70f, .72f, ink.copy(alpha = .55f))
                line(.13f, .50f, .37f, .50f)
                line(.63f, .50f, .87f, .50f)
                poly(listOf(.50f to .32f, .64f to .50f, .50f to .68f, .36f to .50f), c = detail, close = true, filled = true)
            }
            EditorToolGlyph.TAG -> {
                poly(listOf(.20f to .18f, .48f to .18f, .84f to .54f, .54f to .84f, .20f to .54f), close = true)
                dot(.38f, .38f, .060f, detail)
                line(.48f, .64f, .68f, .68f, detail)
            }
            EditorToolGlyph.FONT -> {
                line(.22f, .24f, .78f, .24f, ink, lw * 1.25f)
                line(.50f, .24f, .50f, .82f, ink, lw * 1.25f)
                line(.33f, .82f, .67f, .82f)
                dot(.78f, .24f, .052f, detail)
            }
            EditorToolGlyph.PARAGRAPH -> {
                line(.40f, .16f, .40f, .84f)
                line(.40f, .28f, .63f, .28f)
                arc(.40f, .28f, .46f, .34f, -90f, 180f)
                line(.63f, .28f, .63f, .62f)
                line(.40f, .52f, .63f, .52f)
                line(.72f, .16f, .72f, .62f, detail)
                dot(.72f, .24f, .040f, detail)
            }
            EditorToolGlyph.STICKER -> {
                poly(listOf(.46f to .14f, .54f to .38f, .78f to .46f, .54f to .54f, .46f to .78f, .38f to .54f, .14f to .46f, .38f to .38f), close = true, filled = true)
                poly(listOf(.74f to .18f, .78f to .30f, .90f to .34f, .78f to .38f, .74f to .50f, .70f to .38f, .58f to .34f, .70f to .30f), c = detail, close = true, filled = true)
                dot(.24f, .74f, .048f, detail)
            }
            }
            }
        }
        // The outline switch is intentionally authoritative for the entire bottom toolbar:
        // ON draws a thin underlay in the saved theme outline colour (or contrast fallback),
        // OFF draws only the original glyph. It never changes the glyph's own colors or hit area.
        if (outline == null) {
            drawGlyph(ink, detail, 0f, 0f)
        } else {
            val stepPx = ICON_OUTLINE_STEP_DP.dp.toPx()
            val diagPx = stepPx * .7071f
            for ((dx, dy) in listOf(
                stepPx to 0f, -stepPx to 0f, 0f to stepPx, 0f to -stepPx,
                diagPx to diagPx, diagPx to -diagPx, -diagPx to diagPx, -diagPx to -diagPx,
            )) {
                drawGlyph(outline, outline, dx, dy)
            }
            drawGlyph(ink, detail, 0f, 0f)
        }
    }
}


/** 2.5.5.8 三套场景主题编辑底栏「设计稿那几样」的专用细线字形（与 16 个 C+E 工具字形分开）。 */
internal enum class SceneToolGlyph { AA, IMAGE, SMILE, PALETTE, LIST, BELL, STAR, BAUBLE, HOLLY, GIFT }

/** 2.5.5.8 场景底栏前排工具：等宽格里一个细线字形（夜雪松金下面再带一行小字）。 */
@Composable
internal fun SceneLeadToolButton(glyph: SceneToolGlyph, label: String, ink: Color, detail: Color, showLabel: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .semantics { contentDescription = label }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = if (showLabel) 4.dp else 8.dp),
    ) {
        Canvas(Modifier.size(if (showLabel) 24.dp else 26.dp)) {
            val s = minOf(size.width, size.height)
            fun p(x: Float, y: Float) = Offset(size.width * x, size.height * y)
            val lw = s * .075f
            val stroke = Stroke(lw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun line(x1: Float, y1: Float, x2: Float, y2: Float, c: Color = ink) = drawLine(c, p(x1, y1), p(x2, y2), lw, cap = StrokeCap.Round)
            when (glyph) {
                SceneToolGlyph.AA -> {
                    // 大 A + 小 a
                    line(.08f, .82f, .32f, .18f); line(.32f, .18f, .56f, .82f); line(.17f, .58f, .47f, .58f)
                    drawCircle(ink, s * .13f, p(.76f, .66f), style = stroke)
                    line(.89f, .50f, .89f, .82f)
                }
                SceneToolGlyph.IMAGE -> {
                    drawRoundRect(ink, p(.12f, .18f), Size(size.width * .76f, size.height * .64f), CornerRadius(s * .08f, s * .08f), style = stroke)
                    drawCircle(ink, s * .07f, p(.66f, .36f), style = stroke)
                    val m = Path().apply { moveTo(p(.18f, .76f).x, p(.18f, .76f).y); lineTo(p(.40f, .50f).x, p(.40f, .50f).y); lineTo(p(.56f, .66f).x, p(.56f, .66f).y); lineTo(p(.68f, .54f).x, p(.68f, .54f).y); lineTo(p(.84f, .76f).x, p(.84f, .76f).y) }
                    drawPath(m, ink, style = stroke)
                }
                SceneToolGlyph.SMILE -> {
                    drawCircle(ink, s * .38f, p(.5f, .5f), style = stroke)
                    drawCircle(ink, s * .045f, p(.37f, .42f)); drawCircle(ink, s * .045f, p(.63f, .42f))
                    drawArc(ink, 20f, 140f, false, p(.32f, .40f), Size(size.width * .36f, size.height * .30f), style = stroke)
                }
                SceneToolGlyph.PALETTE -> {
                    val pal = Path().apply {
                        moveTo(p(.50f, .12f).x, p(.50f, .12f).y)
                        cubicTo(p(.86f, .12f).x, p(.86f, .12f).y, p(.94f, .46f).x, p(.94f, .46f).y, p(.80f, .60f).x, p(.80f, .60f).y)
                        cubicTo(p(.70f, .70f).x, p(.70f, .70f).y, p(.56f, .62f).x, p(.56f, .62f).y, p(.56f, .76f).x, p(.56f, .76f).y)
                        cubicTo(p(.56f, .90f).x, p(.56f, .90f).y, p(.40f, .90f).x, p(.40f, .90f).y, p(.30f, .84f).x, p(.30f, .84f).y)
                        cubicTo(p(.08f, .72f).x, p(.08f, .72f).y, p(.06f, .12f).x, p(.06f, .12f).y, p(.50f, .12f).x, p(.50f, .12f).y)
                        close()
                    }
                    drawPath(pal, ink)
                    val hole = Color.Black.copy(alpha = .35f)
                    drawCircle(hole, s * .065f, p(.32f, .38f)); drawCircle(hole, s * .065f, p(.52f, .28f))
                    drawCircle(hole, s * .065f, p(.72f, .38f)); drawCircle(hole, s * .065f, p(.30f, .60f))
                }
                SceneToolGlyph.LIST -> {
                    drawCircle(ink, s * .05f, p(.20f, .28f)); line(.36f, .28f, .86f, .28f)
                    drawCircle(ink, s * .05f, p(.20f, .50f)); line(.36f, .50f, .86f, .50f)
                    drawCircle(ink, s * .05f, p(.20f, .72f)); line(.36f, .72f, .86f, .72f)
                }
                SceneToolGlyph.BELL -> {
                    val b = Path().apply {
                        moveTo(p(.22f, .72f).x, p(.22f, .72f).y)
                        cubicTo(p(.30f, .62f).x, p(.30f, .62f).y, p(.26f, .24f).x, p(.26f, .24f).y, p(.50f, .22f).x, p(.50f, .22f).y)
                        cubicTo(p(.74f, .24f).x, p(.74f, .24f).y, p(.70f, .62f).x, p(.70f, .62f).y, p(.78f, .72f).x, p(.78f, .72f).y)
                        close()
                    }
                    drawPath(b, detail, style = stroke)
                    drawCircle(detail, s * .06f, p(.50f, .82f), style = stroke)
                    line(.50f, .12f, .50f, .22f, detail)
                }
                SceneToolGlyph.STAR -> {
                    val st = Path().apply {
                        for (i in 0 until 10) {
                            val ang = -Math.PI / 2 + i * Math.PI / 5
                            val rad = if (i % 2 == 0) s * .40f else s * .17f
                            val x = size.width / 2 + Math.cos(ang).toFloat() * rad; val y = size.height * .54f + Math.sin(ang).toFloat() * rad
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    drawPath(st, detail, style = stroke)
                }
                SceneToolGlyph.BAUBLE -> {
                    drawCircle(detail, s * .30f, p(.5f, .60f), style = stroke)
                    drawRect(detail, p(.42f, .22f), Size(size.width * .16f, size.height * .09f), style = stroke)
                    drawCircle(detail, s * .05f, p(.5f, .14f), style = stroke)
                    drawArc(detail, 200f, 140f, false, p(.24f, .48f), Size(size.width * .52f, size.height * .22f), style = stroke)
                }
                SceneToolGlyph.HOLLY -> {
                    for ((cx, rot) in listOf(.34f to -35f, .66f to 35f)) {
                        withTransform({ rotate(rot, p(cx, .48f)) }) {
                            drawOval(detail, p(cx - .12f, .26f), Size(size.width * .24f, size.height * .44f), style = stroke)
                            line(cx, .30f, cx, .66f, detail)
                        }
                    }
                    drawCircle(detail, s * .07f, p(.44f, .78f)); drawCircle(detail, s * .07f, p(.58f, .80f)); drawCircle(detail, s * .07f, p(.51f, .68f))
                }
                SceneToolGlyph.GIFT -> {
                    drawRect(detail, p(.16f, .44f), Size(size.width * .68f, size.height * .42f), style = stroke)
                    drawRect(detail, p(.10f, .30f), Size(size.width * .80f, size.height * .14f), style = stroke)
                    line(.50f, .30f, .50f, .86f, detail)
                    drawArc(detail, 180f, 200f, false, p(.30f, .14f), Size(size.width * .22f, size.height * .18f), style = stroke)
                    drawArc(detail, 160f, 200f, false, p(.48f, .14f), Size(size.width * .22f, size.height * .18f), style = stroke)
                }
            }
        }
        if (showLabel) {
            Spacer(Modifier.height(2.dp))
            ThemeText(text = label, fontSize = 11.sp, color = ink, maxLines = 1)
        }
    }
}
