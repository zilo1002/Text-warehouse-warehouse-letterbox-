package com.zilo1002.cangxia.data

/**
 * 2.2.5 纸张书写习惯: how the text sits on a paper. Switching paper never edits the letter; the editor, the reader,
 * the share card and the PDF read the same rules, so the text lines up with the paper everywhere:
 * - 横线纸 / 窄横线纸: the line height is the ruling's pitch (窄横线 is tighter), one text line per rule;
 * - 田字格纸 / 方格纸: square cells as tall as a line; on 田字格 each character also gets a whole cell (letter
 *   spacing pads a CJK glyph out to the cell), so the words sit in the boxes;
 * - 宣纸 / 和纸: airy lines and wider side margins (the way brush letters are laid out);
 * - 新闻纸: tight newspaper leading.
 * A 行间距 / 字间距 the writer set in the paragraph panel still wins over the paper's.
 */
enum class PaperRule { NONE, LINES, GRID, TIANZIGE, /** 2.2.6 点阵纸: dots at the corners of line-tall cells. */ DOTS }

/**
 * 2.2.6 版面适配纸: the writer's colour and thickness for the paper's lines / grid, kept per letter in its ParaStyle
 * (rc= / rw=). [color] is ARGB or null for the paper's own ink; [widthScale] multiplies the paper's own stroke.
 */
data class RuleStyle(val color: Int? = null, val widthScale: Float = 1f) {
    companion object {
        val DEFAULT = RuleStyle()

        /** Alpha the writer's colour is drawn at, so the lines stay paper-like under the ink. */
        const val ALPHA = 0xB4

        fun of(para: ParaStyle): RuleStyle = of(para.ruleColor, para.ruleWidth)

        fun of(colorHex: String?, width: Float?): RuleStyle {
            val hex = colorHex?.let { ParaStyle.normalizeHex(it) }
            val color = hex?.let { (ALPHA shl 24) or it.toInt(16) }
            return RuleStyle(color, (width ?: 1f).coerceIn(ParaStyle.RULE_WIDTH_RANGE))
        }

        /** Colours offered in the picker (RRGGBB; null first = the paper's own). */
        val CHOICES: List<String?> = listOf(null, "9AA0A6", "5B8DB8", "C4574E", "5E8C6A", "9A6B43", "2B2622")
    }
}

data class PaperWriting(
    /** Line height as a multiple of the text size, or null for the app's usual one. */
    val lineHeightEm: Float? = null,
    /** Extra letter spacing in em, or null for none. */
    val letterSpacingEm: Float? = null,
    /** What is printed on the paper and follows the text lines. */
    val rule: PaperRule = PaperRule.NONE,
    /** Extra margin on each side of the text, in dp. */
    val sidePaddingDp: Float = 0f,
) {
    val ruled: Boolean get() = rule != PaperRule.NONE

    companion object {
        val PLAIN = PaperWriting()

        /** The app's usual line height (the editor's bodyLarge: 24 sp at 16 sp). */
        const val DEFAULT_LINE_HEIGHT_EM = 1.5f

        /** Text size the whole-page ruling is drawn for where no text sets it (templates, previews). */
        const val DEFAULT_TEXT_SP = 18f

        /** 2.2.9: papers that were removed (方格纸, 田字格纸); letters that used them are written on 横线 instead. */
        val RETIRED_PAPERS = setOf("gridPaper", "tianzige")

        /** The paper a stored key means now: a retired paper becomes 横线 ("lined"); every other key is itself. */
        fun resolveKey(key: String): String = if (key in RETIRED_PAPERS) "lined" else key

        fun of(backgroundKey: String): PaperWriting = when (resolveKey(backgroundKey)) {
            "lined" -> PaperWriting(lineHeightEm = 1.75f, rule = PaperRule.LINES)
            "narrowLined" -> PaperWriting(lineHeightEm = 1.4f, rule = PaperRule.LINES)
            // 2.2.6: 牛皮纸's printed lines and 点阵纸's dots follow the text too (版面适配纸).
            "kraft" -> PaperWriting(lineHeightEm = 1.8f, rule = PaperRule.LINES)
            "dottedPaper" -> PaperWriting(lineHeightEm = 1.5f, rule = PaperRule.DOTS)
            "xuan", "washi" -> PaperWriting(lineHeightEm = 1.9f, letterSpacingEm = .06f, sidePaddingDp = 12f)
            "newsprint" -> PaperWriting(lineHeightEm = 1.4f)
            else -> PLAIN
        }

        /**
         * The line height the text is laid out with, × text size: the writer's own 行间距 for the whole letter when
         * set, else the paper's, else the usual one.
         */
        fun lineHeightEm(backgroundKey: String, writerLineHeight: Float?): Float =
            writerLineHeight ?: of(backgroundKey).lineHeightEm ?: DEFAULT_LINE_HEIGHT_EM

        /** The letter spacing in em: the writer's own 字间距 when set, else the paper's (0 = none). */
        fun letterSpacingEm(backgroundKey: String, writerLetterSpacing: Float?): Float =
            letterSpacingEm(backgroundKey, writerLetterSpacing, null)

        /**
         * 2.2.6: the letter spacing with the writer's 行间距 known. On 方格 / 田字格 a cell is one line tall, so a CJK
         * glyph (1 em) plus the spacing must be exactly one line: spacing = line height − 1 em, whatever 行间距 is.
         */
        fun letterSpacingEm(backgroundKey: String, writerLetterSpacing: Float?, writerLineHeight: Float?): Float {
            if (writerLetterSpacing != null) return writerLetterSpacing
            val w = of(backgroundKey)
            if (w.rule == PaperRule.GRID || w.rule == PaperRule.TIANZIGE) return cellLetterSpacingEm(lineHeightEm(backgroundKey, writerLineHeight))
            return w.letterSpacingEm ?: 0f
        }

        /** 2.2.6: spacing (em) that makes a 1 em CJK glyph take one square cell [lineEm] wide. */
        fun cellLetterSpacingEm(lineEm: Float): Float = (lineEm - 1f).coerceIn(0f, 2f)

        /**
         * 2.2.6: where a 横线 sits inside a text row [lineH] tall holding text [textPx] (text is centred in its row, as
         * the editor, the reader and the exports all lay it out): just under the glyphs' em box, so the characters
         * stand on the line. Never below the row.
         */
        fun lineRuleY(lineH: Float, textPx: Float): Float =
            (lineH / 2f + LINE_UNDER_EM * textPx).coerceIn(lineH / 2f, lineH * .97f)

        /** Distance from the row centre to the 横线, in em (the em box reaches ~0.56 em below the centre). */
        const val LINE_UNDER_EM = .6f

        /**
         * 2.2.6: a block (picture, divider, text) on 版面适配纸 takes whole rows, so the next line lands on the grid:
         * [height] rounded up to a multiple of [lineH] (a hair of rounding slack kept).
         */
        fun snapToRows(height: Float, lineH: Float): Float {
            if (lineH <= 1f || height <= 0f) return height.coerceAtLeast(0f)
            val rows = kotlin.math.ceil((height - .5f) / lineH).toInt().coerceAtLeast(1)
            return rows * lineH
        }

        /**
         * 2.2.6: the x of each cell column for 方格 / 田字格 / 点阵: cells [cell] wide start exactly at the text's left
         * edge [textLeft] (the glyph of each character is centred in its cell), from [left] to [right].
         */
        fun cellColumns(left: Float, right: Float, textLeft: Float, cell: Float): List<Float> {
            if (cell <= 1f || right <= left) return emptyList()
            var x = textLeft
            while (x - cell >= left - .01f) x -= cell
            val out = ArrayList<Float>()
            while (x <= right + .01f && out.size < 2000) { out += x; x += cell }
            return out
        }

        /** Where the rules go for lines [lineHeight] apart starting at [top]: the y of each rule within [height]. */
        fun ruleOffsets(top: Float, height: Float, lineHeight: Float): List<Float> {
            if (lineHeight <= 0f || height <= 0f) return emptyList()
            val out = ArrayList<Float>()
            var y = top + lineHeight
            while (y <= top + height + .5f && out.size < 4000) { out += y; y += lineHeight }
            return out
        }

        /** 田字格 / 方格: how many whole cells of side [cell] fit across [width] (at least one). */
        fun cellsAcross(width: Float, cell: Float): Int = if (cell <= 0f) 1 else maxOf(1, (width / cell + .01f).toInt())
    }
}
