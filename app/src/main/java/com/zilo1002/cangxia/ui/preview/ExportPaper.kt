package com.zilo1002.cangxia.ui.preview

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.PaperWriting
import com.zilo1002.cangxia.ui.editor.features.androidTypefaceFor
import com.zilo1002.cangxia.ui.editor.features.backgroundColors

/**
 * 2.2.5: what the share card and the PDF of a plain letter take from the letter's paper and font, so they look
 * like the reader: the paper (colour, texture, rules), ink that reads on it, the font the letter was written in,
 * and the paper's writing rules (line height, spacing).
 */
internal object ExportPaper {
    /** The paper the export draws: an uploaded picture prints as plain paper. */
    fun paperKey(note: Note): String = if (note.backgroundKey == "photo") "paper" else note.backgroundKey

    fun isDark(key: String): Boolean = runCatching { backgroundColors(key).first.luminance() < .4f }.getOrDefault(false)

    /**
     * Body ink: the letter's own colour while it reads on the paper; 2.2.9: otherwise (a dark paper and dark ink, or
     * the reverse) light or dark ink by contrast, like the editor and the reader.
     */
    fun ink(note: Note): Int {
        val key = paperKey(note)
        val paper = runCatching { backgroundColors(key).first }.getOrDefault(androidx.compose.ui.graphics.Color(0xFFFBFAF6))
        val chosen = runCatching { androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(if (note.fontColorHex.startsWith("#")) note.fontColorHex else "#" + note.fontColorHex)) }.getOrNull()
        if (chosen == null) return com.zilo1002.cangxia.ui.theme.readableInk(androidx.compose.ui.graphics.Color(0xFF1F1E1D), paper).toArgb()
        // The default ink on a dark paper takes the paper's own text colour (gold on 黑金, green on 代码).
        if (isDark(key) && note.fontColorHex.equals("#1F1E1D", ignoreCase = true)) return backgroundColors(key).second.toArgb()
        return com.zilo1002.cangxia.ui.theme.readableInk(chosen, paper).toArgb() or 0xFF000000.toInt()
    }

    /** Secondary text (dates, labels): the ink at about 60 %. */
    fun subInk(note: Note): Int {
        val c = ink(note)
        return android.graphics.Color.argb(160, android.graphics.Color.red(c), android.graphics.Color.green(c), android.graphics.Color.blue(c))
    }

    /** The letter's font for a canvas, or null for the default. Reads font files: call off the main thread. */
    fun typeface(context: Context, note: Note): Typeface? = runCatching { androidTypefaceFor(context, note.fontFamily) }.getOrNull()

    fun bold(face: Typeface?): Typeface = Typeface.create(face ?: Typeface.DEFAULT, Typeface.BOLD)

    /** The PDF prints a paper page unless the letter is on plain white paper. */
    fun printsPaper(note: Note): Boolean = paperKey(note) != "paper"

    fun writing(note: Note): PaperWriting = PaperWriting.of(paperKey(note))

    fun lineHeightEm(note: Note, para: com.zilo1002.cangxia.data.ParaStyle): Float = PaperWriting.lineHeightEm(paperKey(note), para.lineHeightAll)

    fun letterSpacingEm(note: Note, para: com.zilo1002.cangxia.data.ParaStyle): Float =
        if (para.letterSpacingAll != null) 0f else PaperWriting.letterSpacingEm(paperKey(note), null, para.lineHeightAll)

    /** 2.2.6 版面适配纸: the letter's own line colour / thickness. */
    fun ruleStyle(note: Note): com.zilo1002.cangxia.data.RuleStyle =
        com.zilo1002.cangxia.data.RuleStyle.of(com.zilo1002.cangxia.data.ParaStyle.parse(note.paraStyle))
}
