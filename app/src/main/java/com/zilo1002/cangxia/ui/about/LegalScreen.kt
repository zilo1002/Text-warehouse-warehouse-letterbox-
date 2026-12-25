package com.zilo1002.cangxia.ui.about
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.isSpecified
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.resolveThemeOutlineColor
import com.zilo1002.cangxia.ui.theme.themeTextOutlineWidthDp

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.ui.adaptive.readableWidth
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted

/** 隐私政策 / 服务条款, read from the bundled Markdown in assets/legal/ (offline). */
@Composable
fun LegalScreen(doc: LegalDoc, onBack: () -> Unit) {
    val context = LocalContext.current
    // 2.5.2.7: reading and parsing the bundled legal text used to happen synchronously inside
    // remember during the first composition (a visible stall on entry); it now loads on IO.
    val blocks by produceState<List<LegalBlock>>(emptyList(), doc, context.resources.configuration) {
        value = withContext(Dispatchers.IO) {
            runCatching { context.assets.open(tr(doc.assetRes)).bufferedReader(Charsets.UTF_8).use { it.readText() } }
                .map(::parseLegalMarkdown)
                .getOrElse { listOf(LegalBlock.Paragraph(tr(R.string.legal_unreadable, tr(doc.titleRes)))) }
        }
    }
    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(color = CangxiaInk, fontSize = 16.sp, lineHeight = 27.sp)
    Scaffold(
        containerColor = CangxiaBackground,
        topBar = {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = tr(R.string.back), tint = CangxiaInk)
                }
                ThemeText(tr(doc.titleRes), style = MaterialTheme.typography.titleLarge, color = CangxiaInk, backgroundForOutline = CangxiaBackground)
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .readableWidth()
                .padding(horizontal = 20.dp),
        ) {
            blocks.forEachIndexed { index, block ->
                when (block) {
                    is LegalBlock.Heading -> {
                        if (index > 0) Spacer(Modifier.height(if (block.level <= 2) 22.dp else 14.dp))
                        ThemeText(
                            block.text,
                            style = when (block.level) {
                                1 -> MaterialTheme.typography.headlineSmall
                                2 -> MaterialTheme.typography.titleLarge
                                else -> MaterialTheme.typography.titleMedium
                            },
                            fontWeight = FontWeight.SemiBold,
                            color = if (block.level == 1) CangxiaInk else CangxiaAccentDark,
                        backgroundForOutline = CangxiaBackground,)
                        if (block.level == 1) {
                            Spacer(Modifier.height(8.dp))
                            HorizontalDivider()
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    is LegalBlock.Paragraph -> {
                        LegalText(block.text, bodyStyle, onEmail = { emailDeveloper(context) })
                        Spacer(Modifier.height(10.dp))
                    }
                    is LegalBlock.Item -> Row(Modifier.padding(start = (block.depth * 20).dp, bottom = 6.dp)) {
                        ThemeText(block.marker, style = bodyStyle, color = CangxiaMuted, modifier = Modifier.width(if (block.marker == "•") 16.dp else 26.dp), backgroundForOutline = CangxiaBackground)
                        Column(Modifier.weight(1f)) { LegalText(block.text, bodyStyle, onEmail = { emailDeveloper(context) }) }
                    }
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}

/** Body text with **bold** spans; the developer e-mail address is tappable (opens the mail app). */
@Composable
private fun LegalText(text: String, style: TextStyle, onEmail: () -> Unit) {
    val annotated: AnnotatedString = remember(text, CangxiaAccentDark) {
        buildAnnotatedString {
            for ((segment, bold) in splitBold(text)) {
                var rest = segment
                while (true) {
                    val at = rest.indexOf(DEVELOPER_EMAIL)
                    val before = if (at < 0) rest else rest.substring(0, at)
                    if (bold) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(before) } else append(before)
                    if (at < 0) break
                    pushStringAnnotation("email", DEVELOPER_EMAIL)
                    withStyle(SpanStyle(color = CangxiaAccentDark, textDecoration = TextDecoration.Underline)) { append(DEVELOPER_EMAIL) }
                    pop()
                    rest = rest.substring(at + DEVELOPER_EMAIL.length)
                }
            }
        }
    }
    // 2.5.1.6: legal body stays a tappable ClickableText; when its ink cannot be read on the
    // page background a fine stroked underlay in the outline colour sits beneath the same glyphs
    // (fill unchanged, click handling untouched), exactly as ThemeText does for plain labels.
    val palette = CangxiaPalettes.current
    val outline = resolveThemeOutlineColor(
        fill = style.color, grounds = listOf(CangxiaBackground),
        chosenOutline = palette.outlineColor,
        enabled = palette.outlineEnabled,
        always = palette.key == com.zilo1002.cangxia.ui.theme.UserTheme.KEY,
        autoCandidates = listOf(palette.accent, palette.accentDark),
    )
    @Suppress("DEPRECATION")
    if (outline == null) {
        ClickableText(text = annotated, style = style, onClick = { offset ->
            if (annotated.getStringAnnotations("email", offset, offset).isNotEmpty()) onEmail()
        })
    } else {
        val fontSp = if (style.fontSize.isSpecified) style.fontSize.value else 16f
        val strokeWidthPx = with(LocalDensity.current) { themeTextOutlineWidthDp(fontSp).dp.toPx() }
        Box {
            Text(
                text = annotated,
                modifier = Modifier.clearAndSetSemantics { },
                color = outline,
                style = style.copy(drawStyle = Stroke(width = strokeWidthPx, join = StrokeJoin.Round)),
            )
            ClickableText(text = annotated, style = style, onClick = { offset ->
                if (annotated.getStringAnnotations("email", offset, offset).isNotEmpty()) onEmail()
            })
        }
    }
}
