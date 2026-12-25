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
    val palette = CangxiaPalettes.current
    val outline = resolveThemeOutlineColor(
        fill = ink, grounds = grounds,
        chosenOutline = chosenOutline ?: palette.outlineColor,
        enabled = palette.outlineEnabled,
        always = palette.key == UserTheme.KEY,
        autoCandidates = listOf(palette.accent, palette.accentDark),
    )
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
 * The one outline decision shared by [ThemeText], [ThemeOutlinedTextField] and the legal
 * page's clickable body. [always] (a custom theme with its outline switch on, or the theme
 * editor previewing that switch) outlines every interface glyph in the chosen colour —
 * regardless of contrast: the writer's rule is that everything except editor note content
 * is outlined. With no colour picked, the automatic outline must be VISIBLE against both
 * the glyph fill and its ground: dark text on a light ground outlined in near-black (the
 * old by-ground automatic) is drawn but cannot be seen, which reads as "no outline".
 * So the automatic pick is whichever candidate (theme accents first) contrasts most with
 * both. Built-in themes keep readability-only outlines. Disabled always means none.
 */
internal fun resolveThemeOutlineColor(
    fill: Color,
    grounds: List<Color>,
    chosenOutline: Color?,
    enabled: Boolean,
    always: Boolean,
    autoCandidates: List<Color> = emptyList(),
): Color? {
    if (!enabled || grounds.isEmpty()) return null
    if (!always) return themeTextOutlineColorMulti(fill, grounds, chosenOutline)
    chosenOutline?.let { return it.copy(alpha = 1f) }
    val opaqueFill = fill.copy(alpha = 1f)
    val opaqueGrounds = grounds.map { it.copy(alpha = 1f) }
    fun visibility(candidate: Color): Double = minOf(
        contrastRatio(candidate, opaqueFill),
        opaqueGrounds.minOf { contrastRatio(candidate, it) },
    )
    // Theme accents are preferred while they are actually visible against both fill and
    // ground; the fixed fallbacks only take over when every accent would blend in.
    val accents = autoCandidates.map { it.copy(alpha = 1f) }.distinct()
    accents.maxByOrNull(::visibility)?.takeIf { visibility(it) >= 1.8 }?.let { return it }
    val candidates = (accents + listOf(
        Color(0xFFB7791F), Color(0xFF356B57), Color(0xFFA63D40),
        Color(0xFF1F1E1D), Color(0xFFFBFAF6),
    )).distinct()
    return candidates.maxByOrNull(::visibility)
}

/**
 * Interface text — everything OUTSIDE editor note content (menus, dialogs, settings,
 * toolbars, date/time controls, home chrome). Note title/body/preview content must not use
 * this for its glyphs: the editor has its own font/colour settings, so theme font, theme
 * text colour and theme outline all stop at the note's edge. On a custom theme with the
 * outline switch on, every glyph here is outlined; off means none. Callers that show note
 * content snippets pass outlineEnabledOverride = false.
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
    // Several actual grounds can sit under one line of text (picture extremes over a
    // backdrop, a card fill over each of them). No ground supplied falls back to the
    // Material surface, which is where dialog/sheet labels without an explicit ground sit.
    val grounds = (listOfNotNull(backgroundForOutline) + backgroundsForOutline)
        .ifEmpty { listOf(MaterialTheme.colorScheme.surface) }
    val palette = CangxiaPalettes.current
    val outline = resolveThemeOutlineColor(
        fill = fillColor, grounds = grounds,
        chosenOutline = chosenOutline ?: palette.outlineColor,
        enabled = outlineEnabledOverride ?: palette.outlineEnabled,
        // Custom theme (the only place the outline switch lives) or its editor preview:
        // switch on = all interface text outlined, not only unreadable text.
        always = forceOutline || outlineEnabledOverride != null || palette.key == UserTheme.KEY,
        autoCandidates = listOf(palette.accent, palette.accentDark),
    )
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
