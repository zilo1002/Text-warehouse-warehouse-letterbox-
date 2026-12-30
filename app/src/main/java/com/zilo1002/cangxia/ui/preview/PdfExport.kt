package com.zilo1002.cangxia.ui.preview

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText

import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.util.tr

/** 1.9.0 导出 PDF: text alignment in the PDF. */
enum class PdfAlign(val label: Int) {
    LEFT(R.string.pdf_align_left),
    RIGHT(R.string.pdf_align_right),
    CENTER(R.string.pdf_align_center),
    /** 两端对齐: every line but a paragraph's last fills the column. */
    JUSTIFY(R.string.pdf_align_justify),
    /** 分散对齐: every line, the last one too, is spread across the column. */
    DISTRIBUTE(R.string.pdf_align_distribute),
}

/** Paper sizes in PDF points (1/72 inch). */
enum class PdfPaper(val label: Int, val widthPt: Int, val heightPt: Int) {
    A4(R.string.pdf_paper_a4, 595, 842),
    A5(R.string.pdf_paper_a5, 420, 595),
    LETTER(R.string.pdf_paper_letter, 612, 792),
    // 2.2.6: the letter's own paper sizes, and 原版输出 (as wide as the editor, one page as long as the letter).
    A3(R.string.pdf_paper_a3, 842, 1191),
    LEGAL(R.string.pdf_paper_legal, 612, 1008),
    ORIGINAL(R.string.paper_size_original, 0, 0);

    companion object {
        /** 2.2.6: the PDF paper for the size chosen in the letter's paper picker (Note.foldPaperSize). */
        fun fromFoldSize(key: String?): PdfPaper = when (key) {
            "a3" -> A3
            "a5" -> A5
            "letter" -> LETTER
            "legal" -> LEGAL
            // 2.2.7: 原版输出 (now the default paper for new letters) is not offered for PDF;
            // letters on that size export on the default A4 unless another paper is picked.
            else -> A4
        }

        /** 2.2.7: the papers the PDF options offer (原版输出 removed). */
        val choices: List<PdfPaper> get() = entries.filter { it != ORIGINAL }
    }
}

data class PdfOptions(
    val columns: Int = 1,
    val align: PdfAlign = PdfAlign.LEFT,
    val paper: PdfPaper = PdfPaper.A4,
    /** Body text size: 0.85 small, 1 medium, 1.2 large. */
    val textScale: Float = 1f,
    val showDate: Boolean = true,
)

/**
 * Options-sheet thumbnail height for [paper]: the A4 page is [baseDp] tall and other papers scale by their
 * physical width, so switching A5 / A4 / A3 visibly changes the thumbnail (the PDF drawing itself scales
 * proportionally, which made the switch look like nothing happened). ORIGINAL has no points and gets [baseDp].
 */
internal fun pdfPaperThumbHeightDp(paper: PdfPaper, baseDp: Float = 140f): Float {
    if (paper.widthPt <= 0) return baseDp
    return (baseDp * paper.widthPt / PdfPaper.A4.widthPt).coerceIn(75f, 175f)
}

/** Draws one wrapped line in a column of [width] starting at [left], aligned as [align]. */
internal fun drawAlignedPdfLine(canvas: Canvas, line: String, left: Float, width: Float, baseline: Float, paint: Paint, align: PdfAlign, lastOfParagraph: Boolean) {
    val textWidth = paint.measureText(line)
    val spread = align == PdfAlign.DISTRIBUTE || (align == PdfAlign.JUSTIFY && !lastOfParagraph)
    val chars = line.codePoints().toArray().map { String(Character.toChars(it)) }
    if (spread && chars.size > 1 && textWidth < width) {
        val widths = chars.map { paint.measureText(it) }
        val gap = (width - widths.sum()) / (chars.size - 1)
        var x = left
        chars.forEachIndexed { i, c ->
            canvas.drawText(c, x, baseline, paint)
            x += widths[i] + gap
        }
        return
    }
    val x = when (align) {
        PdfAlign.RIGHT -> left + width - textWidth
        PdfAlign.CENTER -> left + (width - textWidth) / 2f
        PdfAlign.DISTRIBUTE -> left + (width - textWidth) / 2f
        else -> left
    }
    canvas.drawText(line, x, baseline, paint)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceRow(title: String, options: List<T>, selected: T, label: (T) -> String, onPick: (T) -> Unit) {
    ThemeText(title, fontSize = 14.sp, color = CangxiaMuted, backgroundForOutline = CangxiaPaper)
    Spacer(Modifier.height(6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (option in options) {
            val on = option == selected
            ThemeText(
                label(option),
                fontSize = 14.sp,
                color = if (on) CangxiaPaper else CangxiaInk,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (on) CangxiaAccentDark else Color.Transparent)
                    .border(1.dp, if (on) CangxiaAccentDark else CangxiaBorder, RoundedCornerShape(16.dp))
                    .clickable { onPick(option) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            backgroundForOutline = if (on) CangxiaAccentDark else CangxiaPaper,)
        }
    }
    Spacer(Modifier.height(14.dp))
}

/** 导出 PDF options: 分栏, 对齐方式, 纸张, 字号, 日期; 保存为 PDF at the bottom right. */
@Composable
fun PdfOptionsDialog(
    initial: PdfOptions,
    onDismiss: () -> Unit,
    onSave: (PdfOptions) -> Unit,
    /** 2.0.1: the first page for these options, drawn as it will be saved (off the main thread). */
    preview: (suspend (PdfOptions) -> PdfResult<PdfThumb?>)? = null,
    /** 2.0.1: tapping the first page opens every page full size. */
    onOpenPreview: (PdfOptions) -> Unit = {},
    /** 2.2.6: a template letter is drawn as its template (columns, alignment, size and date do not apply). */
    templateLetter: Boolean = false,
    /** While the export PDF is being written — show progress, ignore further taps. */
    preparing: Boolean = false,
) {
    var options by remember { mutableStateOf(initial.let { if (it.paper == PdfPaper.ORIGINAL) it.copy(paper = PdfPaper.A4) else it }) }
    // 2.3.2: the page shown stays until the next one is ready (a stopped or stale job no longer blanks it); a failure
    // says why under the box instead of leaving 「…」.
    var thumb by remember { mutableStateOf<PdfThumb?>(null) }
    var thumbError by remember { mutableStateOf<String?>(null) }
    var thumbBusy by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(options, preview) {
        if (preview == null) return@LaunchedEffect
        thumbBusy = true
        kotlinx.coroutines.delay(250)
        when (val r = preview(options)) {
            is PdfResult.Done -> { r.value?.let { thumb = it }; thumbError = if (r.value == null) tr(R.string.pdf_create_failed) else null }
            is PdfResult.Failed -> thumbError = if (r.error is PdfTimeoutException) tr(R.string.pdf_timeout) else tr(R.string.pdf_save_failed, PdfPipeline.shortReason(r.error))
            PdfResult.Superseded -> {}
        }
        thumbBusy = false
    }
    Dialog(onDismissRequest = onDismiss) { CleanDialogWindow();
        Column(
            Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(CangxiaPaper)
                .padding(20.dp),
        ) {
            ThemeText(tr(R.string.pdf_options_title), fontSize = 18.sp, color = CangxiaInk, backgroundForOutline = CangxiaPaper)
            Spacer(Modifier.height(14.dp))
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                if (preview != null) {
                    androidx.compose.foundation.layout.Box(
                        Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFE9E6DE)),
                        contentAlignment = Alignment.Center,
                    ) {
                        val shown = thumb
                        if (shown != null) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth().clickable(enabled = !preparing) { onOpenPreview(options) }.padding(8.dp),
                            ) {
                                androidx.compose.foundation.Image(
                                    bitmap = remember(shown) { shown.bitmap.asImageBitmap() },
                                    contentDescription = tr(R.string.pdf_preview_title),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                    modifier = Modifier
                                        .height(pdfPaperThumbHeightDp(options.paper).dp)
                                        .aspectRatio(shown.bitmap.width.toFloat() / shown.bitmap.height.coerceAtLeast(1)),
                                )
                                Spacer(Modifier.height(4.dp))
                                ThemeText(if (shown.pages > 0) tr(R.string.pdf_thumb_pages, shown.pages) else tr(R.string.pdf_thumb_tap_all), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = Color(0xFFE9E6DE))
                                // The paper's own size in points, so a paper switch reads at a glance even for
                                // proportional drawings (plain and template alike).
                                if (options.paper.widthPt > 0) {
                                    ThemeText("${tr(options.paper.label)} · ${options.paper.widthPt}×${options.paper.heightPt} pt", fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = Color(0xFFE9E6DE))
                                }
                            }
                        } else if (thumbError == null) {
                            androidx.compose.material3.CircularProgressIndicator(Modifier.height(22.dp).width(22.dp), strokeWidth = 2.dp, color = CangxiaMuted)
                        }
                        if (shown != null && thumbBusy) {
                            androidx.compose.material3.CircularProgressIndicator(
                                Modifier.align(Alignment.TopEnd).padding(8.dp).height(16.dp).width(16.dp), strokeWidth = 2.dp, color = CangxiaMuted,
                            )
                        }
                    }
                    thumbError?.let { ThemeText(it, fontSize = 12.sp, color = CangxiaMuted, modifier = Modifier.padding(top = 4.dp), backgroundForOutline = CangxiaPaper) }
                    Spacer(Modifier.height(12.dp))
                }
                if (!templateLetter) ChoiceRow(tr(R.string.pdf_columns), listOf(1, 2, 3, 4), options.columns, { tr(columnLabel(it)) }) { options = options.copy(columns = it) }
                if (!templateLetter) ChoiceRow(tr(R.string.pdf_align), PdfAlign.entries, options.align, { tr(it.label) }) { options = options.copy(align = it) }
                ChoiceRow(tr(R.string.pdf_paper), PdfPaper.choices, options.paper, { tr(it.label) }) { options = options.copy(paper = it) }
                // 2.2.6: how a template letter is paged (one page / one long page / pages broken between paragraphs).
                if (templateLetter) ThemeText(tr(R.string.pdf_template_paging_hint), fontSize = 12.sp, color = CangxiaMuted, modifier = Modifier.padding(bottom = 10.dp), backgroundForOutline = CangxiaPaper)
                if (!templateLetter) ChoiceRow(tr(R.string.pdf_text_size), listOf(.85f, 1f, 1.2f), options.textScale, {
                    tr(if (it < 1f) R.string.pdf_size_small else if (it > 1f) R.string.pdf_size_large else R.string.pdf_size_medium)
                }) { options = options.copy(textScale = it) }
                if (!templateLetter) Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(tr(R.string.pdf_show_date), fontSize = 14.sp, color = CangxiaInk, modifier = Modifier.weight(1f), backgroundForOutline = CangxiaPaper)
                    Switch(checked = options.showDate, onCheckedChange = { options = options.copy(showDate = it) })
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { ThemeText(tr(R.string.m2_cancel), color = CangxiaAccentDark, backgroundForOutline = CangxiaPaper) }
                Spacer(Modifier.padding(4.dp))
                // The sheet is already 导出 PDF, so the bottom-right action exports straight away; the full-page
                // preview stays behind tapping the thumbnail above.
                Button(
                    onClick = { if (!preparing) onSave(options) },
                    enabled = !preparing,
                    colors = ButtonDefaults.buttonColors(containerColor = CangxiaAccent, contentColor = CangxiaInk),
                ) {
                    if (preparing) {
                        androidx.compose.material3.CircularProgressIndicator(Modifier.padding(end = 8.dp).height(16.dp).width(16.dp), strokeWidth = 2.dp, color = CangxiaInk)
                        ThemeText(tr(R.string.pdf_preparing), backgroundForOutline = CangxiaAccent)
                    } else ThemeText(tr(R.string.pdf_export), backgroundForOutline = CangxiaAccent)
                }
            }
        }
    }
}

private fun columnLabel(n: Int): Int = when (n) {
    2 -> R.string.pdf_columns_2
    3 -> R.string.pdf_columns_3
    4 -> R.string.pdf_columns_4
    else -> R.string.pdf_columns_1
}
