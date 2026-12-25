package com.zilo1002.cangxia.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * Theme-colored outlined input. The value always keeps [ink]; on failing grounds only, an
 * underlay stroke is drawn behind the same glyphs. It uses Material's outlined decoration so
 * focus, labels, placeholders, semantics and input behavior remain native.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    ink: Color,
    background: Color,
    modifier: Modifier = Modifier,
    chosenOutline: Color? = null,
    backgroundsForOutline: List<Color> = emptyList(),
    enabled: Boolean = true,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val style = MaterialTheme.typography.bodyLarge.copy(color = ink)
    val grounds = listOf(background) + backgroundsForOutline
    val outline = if (CangxiaPalettes.current.outlineEnabled) themeTextOutlineColorMulti(ink, grounds, chosenOutline ?: CangxiaPalettes.current.outlineColor) else null
    val strokeWidthPx = with(LocalDensity.current) { themeTextOutlineWidthDp(style.fontSize.value).dp.toPx() }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = ink,
        unfocusedTextColor = ink,
        cursorColor = ink,
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        textStyle = style,
        cursorBrush = SolidColor(ink),
        interactionSource = interactionSource,
        singleLine = singleLine,
        maxLines = maxLines,
        decorationBox = { innerTextField ->
            OutlinedTextFieldDefaults.DecorationBox(
                value = value,
                innerTextField = {
                    Box {
                        if (outline != null && value.isNotEmpty()) {
                            Text(
                                text = value,
                                modifier = Modifier.clearAndSetSemantics { },
                                style = style.copy(color = outline, drawStyle = Stroke(width = strokeWidthPx, join = StrokeJoin.Round)),
                            )
                        }
                        innerTextField()
                    }
                },
                enabled = enabled,
                singleLine = singleLine,
                visualTransformation = VisualTransformation.None,
                interactionSource = interactionSource,
                isError = false,
                label = label,
                placeholder = placeholder,
                colors = colors,
                container = {
                    OutlinedTextFieldDefaults.ContainerBox(
                        enabled = enabled,
                        isError = false,
                        interactionSource = interactionSource,
                        colors = colors,
                        shape = OutlinedTextFieldDefaults.shape,
                    )
                },
            )
        },
    )
}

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
    // 2.5.6.7: the custom-theme editor previews an unsaved config — its outline switch must
    // show live (on = outline visible, off = none) instead of following the saved theme.
    outlineEnabledOverride: Boolean? = null,
    forceOutline: Boolean = false,
) {
    ThemeTextCore(
        text = AnnotatedString(text),
        modifier = modifier, color = color, fontSize = fontSize, fontWeight = fontWeight,
        fontFamily = fontFamily, fontStyle = fontStyle, letterSpacing = letterSpacing,
        textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight,
        overflow = overflow, softWrap = softWrap, maxLines = maxLines, minLines = minLines,
        style = style, backgroundForOutline = backgroundForOutline, backgroundsForOutline = backgroundsForOutline, chosenOutline = chosenOutline, outlineEnabledOverride = outlineEnabledOverride, forceOutline = forceOutline,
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
    // 2.5.6.7: the custom-theme editor previews an unsaved config — its outline switch must
    // show live (on = outline visible, off = none) instead of following the saved theme.
    outlineEnabledOverride: Boolean? = null,
    forceOutline: Boolean = false,
) {
    ThemeTextCore(
        text = text,
        modifier = modifier, color = color, fontSize = fontSize, fontWeight = fontWeight,
        fontFamily = fontFamily, fontStyle = fontStyle, letterSpacing = letterSpacing,
        textDecoration = textDecoration, textAlign = textAlign, lineHeight = lineHeight,
        overflow = overflow, softWrap = softWrap, maxLines = maxLines, minLines = minLines,
        style = style, backgroundForOutline = backgroundForOutline, backgroundsForOutline = backgroundsForOutline, chosenOutline = chosenOutline, outlineEnabledOverride = outlineEnabledOverride, forceOutline = forceOutline,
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
    outlineEnabledOverride: Boolean?,
    forceOutline: Boolean,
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
    val outlineEnabled = outlineEnabledOverride ?: CangxiaPalettes.current.outlineEnabled
    val outline = if (!outlineEnabled || grounds.isEmpty()) null else {
        themeTextOutlineColorMulti(fillColor, grounds, chosenOutline ?: CangxiaPalettes.current.outlineColor)
            // 2.5.6.7 forceOutline (editor preview only): the switch being on must be visible
            // even when the ink already reads fine — automatic dark/light by the first ground.
            ?: if (forceOutline) (chosenOutline ?: CangxiaPalettes.current.outlineColor)?.copy(alpha = 1f)
                ?: if (contrastRatio(Color(0xFF1F1E1D), grounds.first().copy(alpha = 1f)) >= contrastRatio(Color(0xFFFBFAF6), grounds.first().copy(alpha = 1f))) Color(0xFF1F1E1D) else Color(0xFFFBFAF6)
            else null
    }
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
