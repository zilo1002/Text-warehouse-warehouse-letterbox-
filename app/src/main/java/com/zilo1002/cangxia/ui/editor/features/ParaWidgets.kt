package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText

import com.zilo1002.cangxia.ui.editor.followCursor

import com.zilo1002.cangxia.ui.paper.drawTextRuling
import com.zilo1002.cangxia.ui.paper.snapToPaperRows
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.DividerToken
import com.zilo1002.cangxia.data.LineAlign
import com.zilo1002.cangxia.data.ParaStyle
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaNoteInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.util.tr

/** 1.8.6 字体高亮: bright marker colours (RRGGBB). */
val HighlightColors: List<String> = listOf(
    "FFF176", "FFD54F", "FFCC80", "FFAB91", "F48FB1",
    "CE93D8", "90CAF9", "80DEEA", "A5D6A7", "C5E1A5",
)

/** 1.8.6 段落背景: soft block colours (RRGGBB). */
val ParagraphColors: List<String> = listOf(
    "FFF8E1", "FFF3E0", "FDECEA", "FCE4EC", "F3E5F5",
    "E8EAF6", "E3F2FD", "E0F7FA", "E8F5E9", "EFEBE9",
)

/** 1.8.6 分割线 colours (RRGGBB). */
val DividerColors: List<String> = listOf(
    "1F1E1D", "6B675E", "9C4A2E", "D97757", "5F7A61", "3E6B8A", "A8576B", "D4A017",
)

private val ParagraphBleed = 6.dp
private val ParagraphRadius = 8.dp

private fun DrawScope.paintParagraphs(
    painter: ParagraphBackgroundPainter,
    layout: TextLayoutResult?,
    rawText: String,
    firstLine: Int,
    backgrounds: Map<Int, String>,
    soft: Boolean,
    mapping: androidx.compose.ui.text.input.OffsetMapping = androidx.compose.ui.text.input.OffsetMapping.Identity,
) {
    if (layout == null || backgrounds.isEmpty()) return
    painter.draw(this, layout, rawText, firstLine, backgrounds, ParagraphBleed.toPx(), ParagraphRadius.toPx(), soft, mapping)
}

/**
 * Read-only text with 1.8.6 formatting: alignment, indent and highlights are in the drawn text; 段落背景 blocks
 * are painted behind it. [rawText] is the stored segment text, [firstLine] / [segmentStart] its place in the body.
 */
@Composable
fun ParaText(
    rawText: String,
    firstLine: Int,
    segmentStart: Int,
    align: LineAlign,
    para: ParaStyle,
    style: TextStyle,
    modifier: Modifier = Modifier,
    /** 1.9.4 阅读页搜索: matches in [rawText] coordinates, and which of them is the current one (-1: none here). */
    matches: List<IntRange> = emptyList(),
    currentMatch: Int = -1,
    /** Called with the current match's top, in root coordinates, so the reader can scroll to it. */
    onCurrentMatchTop: ((Float) -> Unit)? = null,
    /** 2.0.0: a tap on a ☐ / ○ ticks it; called with the mark's offset in the whole body. */
    onToggleChoice: ((Int) -> Unit)? = null,
    /** 2.2.6 版面适配纸: the paper's rules under each laid-out line; the block takes whole rows. */
    ruling: com.zilo1002.cangxia.ui.paper.PaperRulingSpec? = null,
    /** 2.4.9.7 方案 A: 纸笺极简时光标用焦糖色；null = 主题主色（原样）。 */
    cursorColor: Color? = null,
) {
    val soft = isSoftPaper(style.color)
    val formatted = remember(rawText, firstLine, segmentStart, align, para, soft) { formattedTransformed(rawText, firstLine, segmentStart, align, para, soft) }
    val drawn = remember(formatted, matches, currentMatch) {
        if (matches.isEmpty()) formatted.text else {
            val map = formatted.offsetMapping
            val len = formatted.text.length
            androidx.compose.ui.text.AnnotatedString.Builder(formatted.text).apply {
                matches.forEachIndexed { i, r ->
                    val a = map.originalToTransformed(r.first).coerceIn(0, len)
                    val b = map.originalToTransformed(r.last + 1).coerceIn(a, len)
                    addStyle(
                        androidx.compose.ui.text.SpanStyle(
                            background = if (i == currentMatch) SearchCurrentColor else SearchMatchColor,
                            color = if (i == currentMatch) CangxiaInk else androidx.compose.ui.graphics.Color.Unspecified,
                        ),
                        a, b,
                    )
                }
            }.toAnnotatedString()
        }
    }
    val backgrounds = para.backgrounds
    val hasChoices = remember(rawText) { com.zilo1002.cangxia.data.ChoiceMarks.containsChoice(rawText) }
    val painter = remember { ParagraphBackgroundPainter() }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var coords by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
    if (currentMatch in matches.indices && onCurrentMatchTop != null) {
        val l = layout
        val c = coords
        androidx.compose.runtime.LaunchedEffect(currentMatch, matches, l != null, c != null) {
            if (l != null && c != null && c.isAttached) {
                val at = formatted.offsetMapping.originalToTransformed(matches[currentMatch].first).coerceIn(0, l.layoutInput.text.length)
                val top = l.getLineTop(l.getLineForOffset(at))
                onCurrentMatchTop(c.localToRoot(androidx.compose.ui.geometry.Offset(0f, top)).y)
            }
        }
    }
    Text(
        drawn,
        style = style,
        onTextLayout = { layout = it },
        modifier = modifier
            .then(if (ruling == null) Modifier else Modifier.drawBehind { drawTextRuling(ruling, layout) }.snapToPaperRows(ruling.lineHPx))
            .fillMaxWidth()
            .then(if (onCurrentMatchTop != null) Modifier.onGloballyPositioned { coords = it } else Modifier)
            .then(if (backgrounds.isEmpty()) Modifier else Modifier.drawBehind { paintParagraphs(painter, layout, rawText, firstLine, backgrounds, soft, formatted.offsetMapping) })
            .then(if (!hasChoices) Modifier else Modifier.drawWithContent { drawContent(); paintChoiceMarks(layout, style.color) })
            .then(if (!hasChoices || onToggleChoice == null) Modifier else Modifier.pointerInput(formatted, onToggleChoice) {
                detectTapGestures { pos ->
                    val l = layout ?: return@detectTapGestures
                    val at = choiceMarkAt(l, pos, CHOICE_TOUCH_TARGET.toPx()) ?: return@detectTapGestures
                    onToggleChoice(segmentStart + formatted.offsetMapping.transformedToOriginal(at))
                }
            }),
    )
}

/**
 * 2.0.0: drawn offset of the ☐ / ○ under [pos], or null. 2.0.3 (灵敏度): the touch area is at least [minTouch] px
 * square around the painted box (a finger-sized target), reaches left to the text's edge and right over the space
 * after the mark, and the nearest mark wins when two areas meet.
 */
fun choiceMarkAt(layout: TextLayoutResult, pos: Offset, minTouch: Float = 0f): Int? {
    val text = layout.layoutInput.text.text
    var best: Int? = null
    var bestDistance = Float.MAX_VALUE
    for (i in choiceMarkOffsets(text)) {
        val b = runCatching { layout.getBoundingBox(i) }.getOrNull() ?: continue
        val cx = (b.left + b.right) / 2f
        val cy = (b.top + b.bottom) / 2f
        // Left: to the text's edge and a little past it (the field's padding); right: over the space after the mark,
        // never onto the first character; up / down: finger height, at most three quarters of a line either way.
        val left = minOf(b.left - b.height * .35f, cx - minTouch / 2f, 0f) - minTouch / 4f
        val right = b.right + b.width * .55f
        val halfH = maxOf(b.height * .6f, minOf(minTouch / 2f, b.height * .75f))
        if (pos.x < left || pos.x > right || pos.y < cy - halfH || pos.y > cy + halfH) continue
        val d = kotlin.math.abs(pos.y - cy) * 2f + kotlin.math.abs(pos.x - cx)
        if (d < bestDistance) { bestDistance = d; best = i }
    }
    return best
}

/** 2.0.3: the finger-sized touch target for ☐ / ○ (Material's minimum). */
val CHOICE_TOUCH_TARGET = 44.dp

/** Offsets (in drawn text) of choice marks that start a line, the 首行缩进 spaces before them allowed. */
fun choiceMarkOffsets(text: String): List<Int> {
    val out = ArrayList<Int>()
    var i = 0
    while (i < text.length) {
        var j = i
        while (j < text.length && text[j] == '\u3000') j++
        if (j < text.length && com.zilo1002.cangxia.data.ChoiceMarks.isChoice(text[j])) out += j
        // 2.0.4: the drawn copy turns line breaks between differently styled lines into a zero-width space (see
        // LineAlignText.kt), so a mark after one starts a line too; missing that left later lines' marks untappable.
        var nl = i
        while (nl < text.length && text[nl] != '\n' && text[nl] != '\u200B') nl++
        if (nl >= text.length) break
        i = nl + 1
    }
    return out
}

/** 2.0.0: paints a real checkbox (rounded square, ✓ when ticked) or radio (circle, dot when chosen) over each mark. */
fun androidx.compose.ui.graphics.drawscope.DrawScope.paintChoiceMarks(layout: TextLayoutResult?, textColor: androidx.compose.ui.graphics.Color) {
    val l = layout ?: return
    val text = l.layoutInput.text.text
    val ink = if (textColor == androidx.compose.ui.graphics.Color.Unspecified) CangxiaNoteInk else textColor
    for (i in choiceMarkOffsets(text)) {
        // 2.0.3: never let a mark that is being edited away take the app down while drawing.
        if (i !in text.indices) continue
        val b = runCatching { l.getBoundingBox(i) }.getOrNull() ?: continue
        val side = minOf(b.height * .62f, maxOf(b.width, b.height * .5f) * .95f)
        val c = Offset((b.left + b.right) / 2f, (b.top + b.bottom) / 2f)
        val stroke = (side * .1f).coerceAtLeast(1.5f)
        val on = text[i] == com.zilo1002.cangxia.data.ChoiceMarks.BOX_ON || text[i] == com.zilo1002.cangxia.data.ChoiceMarks.RADIO_ON
        val topLeft = Offset(c.x - side / 2f, c.y - side / 2f)
        val size = androidx.compose.ui.geometry.Size(side, side)
        if (com.zilo1002.cangxia.data.ChoiceMarks.isBox(text[i])) {
            val r = androidx.compose.ui.geometry.CornerRadius(side * .2f)
            if (on) {
                drawRoundRect(CangxiaAccentDark, topLeft, size, r)
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(c.x - side * .27f, c.y + side * .02f)
                    lineTo(c.x - side * .07f, c.y + side * .22f)
                    lineTo(c.x + side * .29f, c.y - side * .2f)
                }
                drawPath(path, androidx.compose.ui.graphics.Color.White, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke * 1.3f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            } else {
                drawRoundRect(ink.copy(alpha = .75f), topLeft + Offset(stroke / 2, stroke / 2), androidx.compose.ui.geometry.Size(side - stroke, side - stroke), r, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            }
        } else {
            drawCircle(if (on) CangxiaAccentDark else ink.copy(alpha = .75f), side / 2f - stroke / 2, c, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
            if (on) drawCircle(CangxiaAccentDark, side * .24f, c)
        }
    }
}

/** 1.9.4 阅读页搜索 colours: every match softly, the current one strongly. */
val SearchMatchColor = androidx.compose.ui.graphics.Color(0x66FFD54F)
val SearchCurrentColor = androidx.compose.ui.graphics.Color(0xFFFFB74D)

/**
 * Editor body field used between blocks (media, dividers) and whenever 段落背景 is set: looks like the borderless
 * Material text field it replaces (16 dp padding, 56 dp minimum height) and paints paragraph backgrounds behind the
 * text from its layout. The layout is only read while drawing, so typing does not recompose anything extra.
 */
@Composable
fun ParaTextField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    textStyle: TextStyle,
    visualTransformation: VisualTransformation,
    firstLine: Int,
    backgrounds: Map<Int, String>,
    placeholder: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    onToggleChoice: ((Int) -> Unit)? = null,
    /**
     * 2.2.6 版面适配纸: the paper's rules drawn under each laid-out line (any 行间距 or wrap lines up), no top / bottom
     * padding (the text sits on the page's grid) and the field rounded up to whole rows.
     */
    ruling: com.zilo1002.cangxia.ui.paper.PaperRulingSpec? = null,
    /** 2.4.9.7 方案 A: 纸笺极简时光标用焦糖色；null = 主题主色（原样）。 */
    cursorColor: Color? = null,
) {
    val painter = remember { ParagraphBackgroundPainter() }
    val toggle = androidx.compose.runtime.rememberUpdatedState(onToggleChoice)
    val layoutHolder = remember { mutableStateOf<TextLayoutResult?>(null) }
    val cursor = cursorColor ?: MaterialTheme.colorScheme.primary
    val soft = isSoftPaper(textStyle.color)
    val hasChoices = com.zilo1002.cangxia.data.ChoiceMarks.containsChoice(value.text)
    // 1.9.0: 首行缩进 adds drawn characters, so paragraph blocks map stored offsets to drawn ones.
    val mapping = remember(value.text, visualTransformation, backgrounds.isEmpty()) {
        if (backgrounds.isEmpty()) androidx.compose.ui.text.input.OffsetMapping.Identity
        else visualTransformation.filter(androidx.compose.ui.text.AnnotatedString(value.text)).offsetMapping
    }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = (if (ruling == null) modifier else modifier
            .drawBehind { drawTextRuling(ruling, layoutHolder.value) }
            .snapToPaperRows(ruling.lineHPx))
            .defaultMinSize(minHeight = 56.dp)
            // 2.2.9: typing / deleting keeps the cursor's line in view.
            .followCursor(value, textStyle, visualTransformation, 16.dp, if (ruling == null) 16.dp else 0.dp) { layoutHolder.value },
        textStyle = textStyle,
        visualTransformation = visualTransformation,
        onTextLayout = { layoutHolder.value = it },
        cursorBrush = SolidColor(cursor),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    // 2.0.3 (灵敏度): a tap on a ☐ / ○ ticks it where the finger lands, on the first touch, without
                    // moving the cursor or opening the keyboard; it is taken before the text field sees it.
                    .then(if (!hasChoices || onToggleChoice == null) Modifier else Modifier.pointerInput(value.text, visualTransformation) {
                        val inset = 16.dp.toPx()
                        val touch = CHOICE_TOUCH_TARGET.toPx()
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                            val l = layoutHolder.value ?: return@awaitEachGesture
                            val at = choiceMarkAt(l, down.position - Offset(inset, if (ruling == null) inset else 0f), touch) ?: return@awaitEachGesture
                            down.consume()
                            val up = waitForUpOrCancellation(androidx.compose.ui.input.pointer.PointerEventPass.Initial) ?: return@awaitEachGesture
                            up.consume()
                            val original = visualTransformation.filter(androidx.compose.ui.text.AnnotatedString(value.text)).offsetMapping.transformedToOriginal(at)
                            toggle.value?.invoke(original)
                        }
                    })
                    .padding(horizontal = 16.dp, vertical = if (ruling == null) 16.dp else 0.dp)
                    .drawBehind { paintParagraphs(painter, layoutHolder.value, value.text, firstLine, backgrounds, soft, mapping) }
                    .drawWithContent { drawContent(); if (hasChoices) paintChoiceMarks(layoutHolder.value, textStyle.color) },
            ) {
                if (value.text.isEmpty() && placeholder != null) placeholder()
                inner()
            }
        },
    )
}

/** Draws a 分割线 across the full width. */
@Composable
fun DividerLine(divider: DividerToken, modifier: Modifier = Modifier) {
    val color = colorOfHex(divider.colorHex, CangxiaNoteInk)
    Canvas(modifier.fillMaxWidth().height(24.dp)) {
        val y = size.height / 2
        val stroke = 1.5.dp.toPx()
        when (divider.style) {
            "dashed" -> drawLine(color, Offset(0f, y), Offset(size.width, y), stroke,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 6.dp.toPx())))
            "dotted" -> drawLine(color, Offset(0f, y), Offset(size.width, y), 3.dp.toPx(), cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.01f, 7.dp.toPx())))
            "double" -> {
                val gap = 2.5.dp.toPx()
                drawLine(color, Offset(0f, y - gap), Offset(size.width, y - gap), 1.2.dp.toPx())
                drawLine(color, Offset(0f, y + gap), Offset(size.width, y + gap), 1.2.dp.toPx())
            }
            else -> drawLine(color, Offset(0f, y), Offset(size.width, y), stroke)
        }
    }
}

/** Editor block for a 分割线: tap it to show a delete button (like a selected picture's toolbar). */
@Composable
fun EditorDividerBlock(
    divider: DividerToken,
    selected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .then(if (selected) Modifier.border(1.dp, CangxiaAccentDark.copy(alpha = .6f), RoundedCornerShape(8.dp)) else Modifier)
            .clickable(onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DividerLine(divider, Modifier.weight(1f))
        if (selected) {
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Close, contentDescription = tr(R.string.divider_delete), tint = CangxiaAccentDark)
            }
        }
    }
}

/** Name of a divider style for the picker. */
fun dividerStyleLabel(style: String): String = when (style) {
    "dashed" -> tr(R.string.divider_style_dashed)
    "dotted" -> tr(R.string.divider_style_dotted)
    "double" -> tr(R.string.divider_style_double)
    else -> tr(R.string.divider_style_solid)
}

/** 分割线 picker: choose a colour, then tap a style to insert it at the cursor. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DividerPickerSheet(onPicked: (DividerToken) -> Unit, onDismiss: () -> Unit) {
    var colorHex by remember { mutableStateOf(DividerColors.first()) }
    HalfScreenSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().background(CangxiaPaper).padding(horizontal = 16.dp, vertical = 8.dp)) {
            ThemeText(tr(R.string.divider_title), fontSize = 18.sp, fontFamily = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleFamily, color = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleInk, backgroundForOutline = MaterialTheme.colorScheme.surface)
            ThemeText(tr(R.string.divider_tap_to_insert), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            Spacer(Modifier.height(12.dp))
            ThemeText(tr(R.string.divider_color), fontSize = 14.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            Spacer(Modifier.height(8.dp))
            SwatchRow(colors = DividerColors, selected = colorHex, onPick = { colorHex = it })
            Spacer(Modifier.height(12.dp))
            for (style in DividerToken.STYLES) {
                val token = DividerToken(style, colorHex)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, CangxiaBorder, RoundedCornerShape(10.dp))
                        .clickable { onPicked(token) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ThemeText(dividerStyleLabel(style), fontSize = 14.sp, color = CangxiaInk, modifier = Modifier.width(64.dp), backgroundForOutline = MaterialTheme.colorScheme.surface)
                    DividerLine(token, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * A row of round colour swatches (RRGGBB) that wraps to a second row when needed. [selected] gets a check;
 * with [onClear] a 清除 chip comes first.
 */
@Composable
fun SwatchRow(
    colors: List<String>,
    selected: String?,
    onPick: (String) -> Unit,
    onClear: (() -> Unit)? = null,
    perRow: Int = 6,
) {
    val cells: List<String?> = (if (onClear != null) listOf<String?>(null) else emptyList()) + colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in cells.chunked(perRow)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (cell in row) {
                    val hex = cell
                    if (hex == null) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .border(1.dp, CangxiaBorder, CircleShape)
                                .clickable { onClear?.invoke() },
                            contentAlignment = Alignment.Center,
                        ) {
                            ThemeText(tr(R.string.style_clear), fontSize = 10.sp, color = CangxiaInk, maxLines = 1, backgroundForOutline = MaterialTheme.colorScheme.surface)
                        }
                    } else {
                    val color = colorOfHex(hex, Color.White)
                    val isSelected = selected.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(if (isSelected) 2.dp else 1.dp, if (isSelected) CangxiaAccentDark else CangxiaBorder, CircleShape)
                            .clickable { onPick(hex) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = hex,
                                tint = if (color.luminance() > 0.5f) Color(0xFF1F1E1D) else Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}
