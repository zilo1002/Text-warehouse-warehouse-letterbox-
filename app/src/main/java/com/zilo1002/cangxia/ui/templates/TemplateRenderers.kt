package com.zilo1002.cangxia.ui.templates

import android.graphics.Bitmap
import com.zilo1002.cangxia.data.ChoiceMarks
import com.zilo1002.cangxia.data.templates.LetterTemplate
import com.zilo1002.cangxia.data.templates.TemplateDoc
import com.zilo1002.cangxia.util.tr
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** What one template drawing needs: the letter read through the template, and its pictures. */
class TplInput(
    val template: LetterTemplate,
    val doc: TemplateDoc,
    val lang: String,
    /** The n-th picture place: the writer's photo, or the sample's picture in the market. */
    val photo: (Int) -> Bitmap?,
    /** A decoration from assets/templates/art (basket, plum branch, …). */
    val art: (String) -> Bitmap?,
    /** Draw the template's own paper (false when the writer chose another background for the letter). */
    val drawBackground: Boolean = true,
    /** True in the market: empty fields show their example text. */
    val sample: Boolean = false,
    /** 25 月度回顾: the month's numbers, read from the letters on this device (null in the market and in tests). */
    val month: com.zilo1002.cangxia.data.templates.MonthStats? = null,
    /** 2.2.5: the font the writer picked while editing (every text but display lettering is drawn in it); null = the template's. */
    val fontOverride: android.graphics.Typeface? = null,
    /** 2.2.5 竖排信笺 左对齐 / 右对齐 (ParaStyle.SIDE_LEFT / SIDE_RIGHT; null = right). */
    val verticalSide: String? = null,
    /** 2.2.9: the letter sits on a dark colour / picture of its own: dark text is drawn light. */
    val lightInk: Boolean = false,
    /** 2.3.2 模板颜色: the writer's text / accent / line colours (ARGB) or null for the template's own. */
    val inkColor: Int? = null,
    val accentColor: Int? = null,
    val lineColor: Int? = null,
    /** 2.3.2 相框: the pictures the writer added with 「添加照片」, drawn in the template's free space. */
    val framePhotos: List<Bitmap?> = emptyList(),
) {
    /** 2.3.2: hands the writer's colours to [p]. */
    fun applyColors(p: TplPainter) { p.inkOverride = inkColor; p.accentOverride = accentColor; p.lineOverride = lineColor }

    /** 2.3.2: the same input with another document (相框 adds invisible lines to make room). */
    fun withDoc(next: TemplateDoc) = TplInput(
        template, next, lang, photo, art, drawBackground, sample, month, fontOverride, verticalSide, lightInk,
        inkColor, accentColor, lineColor, framePhotos,
    )

    val name: String get() = template.displayName.ifEmpty { TemplateCatalog.entry(template.id)?.let { tr(it.nameRes) }.orEmpty() }

    fun value(key: String): String = doc.value(key)

    /** The field's grey hint (placeholder) for [key] in this language. */
    fun hint(key: String): String = template.field(key)?.hint(lang).orEmpty()

    fun label(key: String): String = template.field(key)?.label(lang).orEmpty()

    /** Date in the template's short style: 12月19日 / Dec 19 / 12월 19일. */
    fun shortDate(): String = format(tr(com.zilo1002.cangxia.R.string.template_date_short))

    /** 2026.12.12 */
    fun dotDate(): String = format("yyyy.MM.dd")

    fun format(pattern: String): String {
        val locale = when (lang) { "en" -> Locale.ENGLISH; "ja" -> Locale.JAPANESE; "ko" -> Locale.KOREAN; "zh-Hant" -> Locale.TRADITIONAL_CHINESE; else -> Locale.SIMPLIFIED_CHINESE }
        return DateTimeFormatter.ofPattern(pattern, locale).format(Instant.ofEpochMilli(doc.date).atZone(ZoneId.systemDefault()))
    }

    /** Checklist items among the text lines: (text, checked or null when the line has no mark). */
    fun checklist(): List<Pair<String, Boolean?>> = doc.lines.filter { it.isNotBlank() }.map { line ->
        val t = line.trimStart()
        val c = t.firstOrNull()
        when {
            c != null && (ChoiceMarks.isBox(c) || ChoiceMarks.isRadio(c)) ->
                t.drop(1).trimStart() to (c == ChoiceMarks.BOX_ON || c == ChoiceMarks.RADIO_ON)
            else -> t to null
        }
    }
}

/** Draws one template and returns how tall it is in dp (at least the design's 600 dp). */
fun interface TplRenderer {
    fun draw(p: TplPainter, d: TplInput): Float
}

object TemplateRenderers {
    private val renderers: Map<String, TplRenderer> = mapOf(
        "01" to TplRenderer(::drawT01),
        "02" to TplRenderer(::drawT02),
        "03" to TplRenderer(::drawT03),
        "04" to TplRenderer(::drawT04),
        "05" to TplRenderer(::drawT05),
        "06" to TplRenderer(::drawT06),
        "07" to TplRenderer(::drawT07),
        "08" to TplRenderer(::drawT08),
        "09" to TplRenderer(::drawT09),
        "10" to TplRenderer(::drawT10),
        "11" to TplRenderer(::drawT11),
        "12" to TplRenderer(::drawT12),
        "13" to TplRenderer(::drawT13),
        "15" to TplRenderer(::drawT15),
        "17" to TplRenderer(::drawT17),
        "18" to TplRenderer(::drawT18),
        "19" to TplRenderer(::drawT19),
        "20" to TplRenderer(::drawT20),
        "23" to TplRenderer(::drawT23),
        "24" to TplRenderer(::drawT24),
        "25" to TplRenderer(::drawT25),
        "26" to TplRenderer(::drawT26),
        "27" to TplRenderer(::drawT27),
        // 2.3.0 倒数纪念日.
        "28" to TplRenderer(::drawT28),
    )

    private val userRenderer = TplRenderer(::drawUserTemplate)

    /** The drawing of a built-in template, or the labelled card of a writer's own (2.2.2). */
    fun get(id: String): TplRenderer? {
        val inner = renderers[id] ?: (if (com.zilo1002.cangxia.data.templates.UserTemplateStore.isUserId(id)) userRenderer else null) ?: return null
        // 2.2.5: the writer's font reaches every drawing through the painter.
        // 2.3.2: and the writer's colours; 相框 pictures go in the drawing's largest free space.
        return TplRenderer { p, d ->
            p.fontOverride = d.fontOverride
            d.applyColors(p)
            if (d.framePhotos.isEmpty()) inner.draw(p, d) else TplFrames.draw(inner, p, d)
        }
    }
}

/** Colours of the 2.2.0 visual system (SPEC 第三节). */
internal object Tv {
    val PAPER = TplPainter.hex("#F3EDE3")
    val FIBRE = TplPainter.hex("#E4DACB")
    val CARD = TplPainter.hex("#FBF8F2")
    val INK = TplPainter.hex("#2B2622")
    val SUB = TplPainter.hex("#8A7E72")
    val RUST = TplPainter.hex("#B5523B")
    val GREEN = TplPainter.hex("#2F5D4A")
    val LINE = TplPainter.hex("#D9CFC2")
    val FRAME = TplPainter.hex("#FCFAF5")
}
