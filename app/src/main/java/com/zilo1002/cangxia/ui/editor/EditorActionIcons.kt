package com.zilo1002.cangxia.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaPaletteOption
import com.zilo1002.cangxia.ui.theme.ICON_OUTLINE_STEP_DP
import com.zilo1002.cangxia.ui.theme.iconOutlineColor
import com.zilo1002.cangxia.ui.theme.opaqueOver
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
    else -> palette.accentDark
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
) {
    // 1.8.9: a tool that can't be used right now (上一步 / 下一步 with nothing to undo or redo) is greyed out.
    val shown = if (enabled) tint else tint.copy(alpha = tint.alpha * .32f)
    val shownDetail = if (enabled) detailTint else detailTint.copy(alpha = detailTint.alpha * .32f)
    // 2.5.1.4: 工具栏字属于编辑页外表面，主题字体不按底色翻色，原样显示；字形仍保留细描边
    // (EditorToolGlyphIcon)，描边逻辑不受这次收窄影响。
    val labelColor = shown
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(min = 56.dp)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        EditorToolGlyphIcon(glyph, shown, shownDetail, Modifier.size(24.dp), background = background, greyOutline = !enabled)
        Spacer(modifier = Modifier.height(2.dp))
        // 2.5.1.6: the label is outside-note theme text on the toolbar ground the caller already
        // passes for the glyph (toolbar paper/scrim) — outline only when unreadable there (this is
        // the faint 媒体库 label). Colour stays the literal tint; disabled alpha is judged as shown.
        ThemeText(
            text = label,
            fontSize = 11.sp,
            color = labelColor,
            maxLines = 1,
            backgroundForOutline = background,
        )
    }
}

@Composable
private fun EditorToolGlyphIcon(glyph: EditorToolGlyph, ink: Color, detail: Color, modifier: Modifier, background: Color? = null, greyOutline: Boolean = false) {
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
        // 2.4.9.8 图标细描边: 本色或细节色在实际底色上看不清时，先在八个方向各垫一遍细线副本
        // （浅底黑线、深底白线，色由 iconOutlineColor 按底色定），再画原字形——原色、形状、粗细不变；
        // 对比足够时副本色与原色相同被盖住，画面与以前完全一致。禁用态不描边（background 传 null）。
        if (background == null) {
            drawGlyph(ink, detail, 0f, 0f)
        } else {
            // 2.5.1.7: judge the colour as actually drawn (alpha blended over the ground), so a
            // greyed-out tool (上一步/下一步 with alpha .32) on white is seen as faint and gets its
            // outline instead of being judged by its opaque source colour. Disabled tools always
            // get the grey outline pass the user asked for, so their presence reads on white.
            val effInk = opaqueOver(ink, background)
            val effDetail = opaqueOver(detail, background)
            val grey = if (background.luminance() > .5f) Color(0xFF8F8F8F) else Color(0xFFBDBDBD)
            val inkOutline = if (greyOutline) grey else iconOutlineColor(effInk, background)
            val detailOutline = if (greyOutline) grey else iconOutlineColor(effDetail, background)
            if (inkOutline != null || detailOutline != null) {
                val stepPx = ICON_OUTLINE_STEP_DP.dp.toPx()
                val diagPx = stepPx * .7071f
                for ((dx, dy) in listOf(
                    stepPx to 0f, -stepPx to 0f, 0f to stepPx, 0f to -stepPx,
                    diagPx to diagPx, diagPx to -diagPx, -diagPx to diagPx, -diagPx to -diagPx,
                )) {
                    drawGlyph(inkOutline ?: ink, detailOutline ?: detail, dx, dy)
                }
            }
            drawGlyph(ink, detail, 0f, 0f)
        }
    }
}
