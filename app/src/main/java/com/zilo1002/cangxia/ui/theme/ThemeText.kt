package com.zilo1002.cangxia.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * 2.5.1.5: text for surfaces OUTSIDE notes (home title, timeline/group headers, theme preview
 * and dialog sample card — NOT home-card title/preview content, which mirrors each note's
 * reading settings per the corrected 2.5.1.5 direction), wearing the theme ink exactly as chosen. When that ink cannot be read on its actual
 * ground ([backgroundForOutline], judged at the shared contrast threshold), a fine outline in
 * [chosenOutline] — or the automatic dark-on-light / light-on-dark colour when none was picked —
 * is drawn under the same glyphs: the stroke layer first, the 本色 fill over it, so the letters
 * keep their colour and weight and only gain a thin edge. With enough contrast there is no
 * outline at all, exactly as before. The saved theme colour is never rewritten here, and note
 * content does not use this — inside notes the 2.5.1.4 dark/light flip still applies.
 */
@Composable
fun ThemeText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    fontStyle: androidx.compose.ui.text.font.FontStyle? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: androidx.compose.ui.text.style.TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    style: TextStyle = TextStyle.Default,
    backgroundForOutline: Color? = null,
    backgroundsForOutline: List<Color> = emptyList(),
    chosenOutline: Color? = null,
) {
    ThemeTextCore(
        text = AnnotatedString(text),
        modifier = modifier, color = color, fontSize = fontSize, fontWeight = fontWeight,
        fontFamily = fontFamily, fontStyle = fontStyle, letterSpacing = letterSpacing,
        textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight,
        overflow = overflow, softWrap = softWrap, maxLines = maxLines, minLines = minLines,
        style = style, backgroundForOutline = backgroundForOutline, backgroundsForOutline = backgroundsForOutline, chosenOutline = chosenOutline,
    )
}

@Composable
fun ThemeText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    fontStyle: androidx.compose.ui.text.font.FontStyle? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: androidx.compose.ui.text.style.TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    style: TextStyle = TextStyle.Default,
    backgroundForOutline: Color? = null,
    backgroundsForOutline: List<Color> = emptyList(),
    chosenOutline: Color? = null,
) {
    ThemeTextCore(
        text = text,
        modifier = modifier, color = color, fontSize = fontSize, fontWeight = fontWeight,
        fontFamily = fontFamily, fontStyle = fontStyle, letterSpacing = letterSpacing,
        textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight,
        overflow = overflow, softWrap = softWrap, maxLines = maxLines, minLines = minLines,
        style = style, backgroundForOutline = backgroundForOutline, backgroundsForOutline = backgroundsForOutline, chosenOutline = chosenOutline,
    )
}

@Composable
private fun ThemeTextCore(
    text: AnnotatedString,
    modifier: Modifier,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight?,
    fontFamily: FontFamily?,
    fontStyle: androidx.compose.ui.text.font.FontStyle?,
    letterSpacing: TextUnit,
    textDecoration: androidx.compose.ui.text.style.TextDecoration?,
    textAlign: TextAlign?,
    lineHeight: TextUnit,
    overflow: TextOverflow,
    softWrap: Boolean,
    maxLines: Int,
    minLines: Int,
    style: TextStyle,
    backgroundForOutline: Color?,
    backgroundsForOutline: List<Color>,
    chosenOutline: Color?,
) {
    // The fill colour this text would wear on its own: explicit colour, else the style's, else
    // the ambient LocalContentColor (2.5.1.6 — many Material texts rely on that ambient colour,
    // e.g. dialog titles and menu labels; leaving it Unspecified made them unjudgeable, which is
    // exactly how the theme panel title and the view-switch menu stayed white with no outline).
    // The colour actually passed to Text below is unchanged, so appearance never shifts.
    val fillColor = when {
        color != Color.Unspecified -> color
        style.color != Color.Unspecified -> style.color
        else -> LocalContentColor.current
    }
    // 2.5.1.6: several actual grounds can sit under one line of text (picture extremes over a
    // backdrop, a card fill over each of them) — an outline is drawn when ANY ground fails.
    val grounds = listOfNotNull(backgroundForOutline) + backgroundsForOutline
    val outline = if (grounds.isNotEmpty()) {
        themeTextOutlineColorMulti(fillColor, grounds, chosenOutline ?: CangxiaPalettes.current.outlineColor)
    } else null
    if (outline == null) {
        Text(
            text = text, modifier = modifier, color = color, fontSize = fontSize,
            fontWeight = fontWeight, fontFamily = fontFamily, fontStyle = fontStyle,
            letterSpacing = letterSpacing, textDecoration = textDecoration, textAlign = textAlign,
            lineHeight = lineHeight, overflow = overflow, softWrap = softWrap,
            maxLines = maxLines, minLines = minLines, style = style,
        )
        return
    }
    val fontSp = when {
        fontSize.isSpecified -> fontSize.value
        style.fontSize.isSpecified -> style.fontSize.value
        else -> 14f
    }
    val strokeWidthPx = with(LocalDensity.current) { themeTextOutlineWidthDp(fontSp).dp.toPx() }
    val strokeStyle = style.copy(drawStyle = Stroke(width = strokeWidthPx, join = StrokeJoin.Round))
    Box(modifier) {
        // Underlay: the same glyph shapes stroked in the outline colour (hidden from readers —
        // the visible fill below carries the meaning).
        Text(
            text = text,
            modifier = Modifier.clearAndSetSemantics { },
            color = outline, fontSize = fontSize, fontWeight = fontWeight, fontFamily = fontFamily,
            fontStyle = fontStyle, letterSpacing = letterSpacing, textDecoration = textDecoration,
            textAlign = textAlign, lineHeight = lineHeight, overflow = overflow, softWrap = softWrap,
            maxLines = maxLines, minLines = minLines, style = strokeStyle,
        )
        Text(
            text = text, color = color, fontSize = fontSize, fontWeight = fontWeight,
            fontFamily = fontFamily, fontStyle = fontStyle, letterSpacing = letterSpacing,
            textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight,
            overflow = overflow, softWrap = softWrap, maxLines = maxLines, minLines = minLines,
            style = style,
        )
    }
}
