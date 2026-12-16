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
enum class PaperRule { NONE, LINES, GRID, TIANZIGE }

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

        fun of(backgroundKey: String): PaperWriting = when (backgroundKey) {
            "lined" -> PaperWriting(lineHeightEm = 1.75f, rule = PaperRule.LINES)
            "narrowLined" -> PaperWriting(lineHeightEm = 1.4f, rule = PaperRule.LINES)
            "gridPaper" -> PaperWriting(lineHeightEm = 1.5f, rule = PaperRule.GRID)
            "tianzige" -> PaperWriting(lineHeightEm = 1.5f, letterSpacingEm = .5f, rule = PaperRule.TIANZIGE)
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
            writerLetterSpacing ?: of(backgroundKey).letterSpacingEm ?: 0f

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
