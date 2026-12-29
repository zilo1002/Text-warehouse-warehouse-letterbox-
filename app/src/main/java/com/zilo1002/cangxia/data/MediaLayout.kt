package com.zilo1002.cangxia.data

import java.net.URLDecoder
import java.net.URLEncoder

/*
 * 1.6.6: per-picture / per-video layout inside a letter (对齐、大小、圆角、相框、图片说明).
 *
 * Stored in the attachment's existing `extra` text as optional suffixes, after the older ones:
 *     <semantic>|anchor=<id>|xfm=<scale>,<rot>,<x>,<y>|lay=<align>,<width>,<round>,<frame>|cap=<url-encoded caption>
 * Both new suffixes are left out when they hold the default, so a letter that never touches the options is stored
 * byte for byte as before, and every old letter reads as the default = exactly the 1.6.5 look (full column width,
 * 12dp rounded corners, no frame, no caption). No database migration is needed; backups carry `extra` unchanged.
 */

enum class MediaAlign(val key: String) {
    LEFT("l"), CENTER("c"), RIGHT("r"),
    /** Full width of the text column (the old look). */
    FILL("f"),
    /** Edge to edge: the whole screen / reading pane width. */
    BLEED("b");

    val usesWidth: Boolean get() = this == LEFT || this == CENTER || this == RIGHT

    companion object { fun of(key: String) = values().firstOrNull { it.key == key } }
}

/**
 * 2.5.1.1: how a picture / GIF sits against the following text (环绕方式), stored as an optional
 * `|wrp=<key>` suffix in the attachment extra (left out for the default, so untouched letters are
 * stored exactly as before and every old letter reads as INLINE = the old block look).
 * Videos keep their existing block behaviour and never carry this field.
 */
enum class MediaWrap(val key: String) {
    /** 嵌入式: a block in the flow (the old look). */
    INLINE("i"),
    /** 置底式: behind the following text. */
    BEHIND("b"),
    /** 四周式: following text flows beside it. */
    SQUARE("s"),
    /** 紧密式: following text sits tight beside it. */
    TIGHT("t"),
    /** 上下式: its own full-width row, text strictly above and below. */
    TOP_BOTTOM("u");

    companion object { fun of(key: String) = values().firstOrNull { it.key == key } }
}

/** 2.5.1.2: how the text segment after a picture/GIF pairs with it (Word 环绕 semantics, reduced to the
 * segment model): BESIDE text sits in the column next to the media, BEHIND text is drawn over the
 * media's rows, STACKED keeps the old block order (media row, then text below). Pure, unit-tested;
 * the editor (editable) and the reader (display) both consume this one decision. */
object MediaWrapLayout {
    enum class Pairing { BESIDE, BEHIND, STACKED }

    /** Width fraction the media column takes when the following text sits beside it, or null when it stacks.
     *  INLINE （嵌入式） is always a block in the flow — it never pairs, however small the picture is.
     *  SQUARE （四周式） caps the picture at 55% and TIGHT （紧密式） at 65% of the column,
     *  whatever the alignment/size says （铺满/全屏宽 included): the text column keeps a
     *  readable minimum (≥45% / ≥35% before its own padding) and can never squeeze into
     *  a one-character vertical strip. A picture already smaller keeps its size. */
    fun besideFraction(layout: MediaLayout): Float? = when (layout.wrap) {
        MediaWrap.SQUARE -> layout.widthFraction.coerceIn(0.35f, 0.55f)
        MediaWrap.TIGHT -> layout.widthFraction.coerceIn(0.35f, 0.65f)
        else -> null
    }

    /** Gap in dp between the media column and the text beside it: SQUARE breathes (12dp),
     *  TIGHT is flush against the picture (0dp — 紧密式 means tight). Editor and reader
     *  both use this one value. */
    fun besideGapDp(layout: MediaLayout): Int = when (layout.wrap) {
        MediaWrap.SQUARE -> 12
        MediaWrap.TIGHT -> 0
        else -> 8
    }

    /**
     * Where the text segment after a SQUARE/TIGHT picture (or a table) splits:
     * [0, offset) sits beside it, [offset, length) continues full-width below it — with
     * the previous segment above, that is text on all sides （四周）, not just beside
     * （两周）. [besideCap] bounds the beside chunk to roughly what fits beside the
     * media/table: the beside column is only ~35-45% wide, so a fixed large chunk
     * ran far below the picture/table leaving a blank gap under it (Jin: 还是有空）.
     * Callers pass besideCapFor(measured media height); fallbacks are 36 / 28. The split prefers a
     * paragraph boundary, then a sentence/clause break near the cap, then a hard cut.
     * Returns text.length when the whole segment fits beside with nothing below.
     * The two chunks partition the segment exactly, so editor fields can splice each
     * chunk back into the body at its own offset.
     */
    /**
     * Beside-chunk cap that fills the full height of a media/table of
     * [mediaHeightPx]: lines that fit in the media height × chars per line in
     * the beside column. The old floor-lines × full-width-glyph estimate
     * underfilled by lines (Jin: 图片下面为啥没有字 — beside text ended well
     * above the picture bottom, blank at lower right): handwriting/CJK mixed
     * glyphs average ~0.92×fontSize, a part line at the picture bottom still
     * holds text, and the split itself pulls back to a punctuation break, so
     * round lines up and add one line of headroom. Quantized to whole lines
     * so the split point does not oscillate while typing (media height is
     * independent of the beside text).
     */
    fun besideCapFor(mediaHeightPx: Int, lineHeightPx: Float, columnWidthPx: Int, fontSizePx: Float): Int {
        if (mediaHeightPx <= 0 || lineHeightPx <= 0f || columnWidthPx <= 0 || fontSizePx <= 0f) return 36
        val lines = kotlin.math.ceil(mediaHeightPx / lineHeightPx).toInt().coerceAtLeast(1) + 1
        val charsPerLine = (columnWidthPx / (fontSizePx * 0.92f)).toInt().coerceAtLeast(3)
        return (lines * charsPerLine).coerceIn(12, 180)
    }

    /**
     * Measurement / frozen-split key for one beside pairing. Wrap mode, align and
     * width are part of the key: switching 环绕方式 or a resize step gets a fresh
     * recorded media height and a fresh (unfrozen) split, so beside text is
     * re-cut against the newly measured picture instead of running past a
     * shortened picture on the old height/split (blank under the picture).
     * Caption/frame/rounding do not affect the beside measurement.
     */
    fun besideMeasureKey(anchor: String, layout: MediaLayout): String =
        "$anchor|${layout.wrap.key}|${layout.align.key}|${layout.widthPercent.coerceIn(25, 100)}"

    fun wrapSplitOffset(text: String, besideCap: Int = 36): Int {
        val start = text.indexOfFirst { it != '\n' }
        if (start < 0) return text.length
        val body = text.substring(start)
        if (body.length <= besideCap) return text.length
        // Whole short paragraphs first: accumulate until the beside block is filled
        // enough, without letting one more paragraph overshoot the cap by much.
        var end = 0
        var acc = 0
        while (end < body.length) {
            val nl = body.indexOf('\n', end)
            val paraEnd = if (nl < 0) body.length else nl
            val paraLen = paraEnd - end
            if (paraLen > besideCap) break // long paragraph: split inside it below
            if (acc > 0 && acc + paraLen > besideCap) break
            acc += paraLen
            end = if (nl < 0) body.length else nl + 1
            if (acc >= besideCap * 7 / 8 || nl < 0) break
        }
        if (end in 1 until body.length && acc > 0) return start + end
        // One long paragraph: split after the last sentence break near the cap,
        // else the last clause break / space, else hard at the cap.
        val lo = maxOf(1, besideCap - besideCap / 6)
        val hi = minOf(body.length - 1, besideCap)
        var split = -1
        for (i in lo..hi) {
            if (body[i] in "。！？；.!?;") split = i + 1
        }
        if (split < 0) {
            for (i in lo..hi) {
                if (body[i] in "，、：,:") split = i + 1
            }
        }
        if (split < 0) {
            for (i in lo..hi) {
                if (body[i] == ' ' || body[i] == '　') split = i + 1
            }
        }
        if (split < 0) split = besideCap
        // Never split a surrogate pair, and never leave the below chunk empty.
        if (split in 1 until body.length && body[split].isLowSurrogate()) split++
        return start + split.coerceIn(1, body.length - 1)
    }

    /**
     * Frozen beside split while editing the paired segment: typing/deleting in
     * the beside chunk moves the split by exactly the edit delta (below chunk
     * unchanged, cursor stays in the beside field); edits in the below chunk
     * leave the split alone. Recomputing wrapSplitOffset per keystroke moved
     * the boundary to the last punctuation near the cap, shoving typed text
     * into the below field and making page/keyboard jump (Jin: 键盘狂跳).
     */
    fun adjustFrozenSplit(frozenSplit: Int, oldLength: Int, newLength: Int, cursorRelative: Int): Int {
        val delta = newLength - oldLength
        val adjusted = if (delta != 0 && cursorRelative in 1..(frozenSplit + delta) &&
            cursorRelative - delta <= frozenSplit) frozenSplit + delta else frozenSplit
        return adjusted.coerceIn(0, newLength)
    }

    fun pairing(layout: MediaLayout): Pairing = when {
        layout.wrap == MediaWrap.BEHIND -> Pairing.BEHIND
        besideFraction(layout) != null -> Pairing.BESIDE
        else -> Pairing.STACKED
    }

    /** A right-aligned picture keeps the text on its left, like Word's right-side wrap. */
    fun mediaOnRight(layout: MediaLayout): Boolean = layout.align == MediaAlign.RIGHT
}

enum class MediaFrame(val key: String) {
    NONE("n"),
    /** Thin 1dp line around the picture. */
    THIN("t"),
    /** White instant-photo border, wider at the bottom (the caption sits there). */
    POLAROID("p"),
    /** Soft drop shadow. */
    SHADOW("s");

    companion object { fun of(key: String) = values().firstOrNull { it.key == key } }
}

data class MediaLayout(
    val align: MediaAlign = MediaAlign.FILL,
    /** 33 / 50 / 75 / 100 % of the text column; only used by LEFT / CENTER / RIGHT. */
    val widthPercent: Int = 100,
    val rounded: Boolean = true,
    val frame: MediaFrame = MediaFrame.NONE,
    val caption: String = "",
    /** 2.5.1.1 环绕方式 (pictures and GIFs). */
    val wrap: MediaWrap = MediaWrap.INLINE,
) {
    val isDefault: Boolean get() = this == DEFAULT

    /** Width as a fraction of the text column (FILL / BLEED are always full). */
    val widthFraction: Float get() = if (align.usesWidth) widthPercent.coerceIn(25, 100) / 100f else 1f

    /** Suffix to append to an attachment extra ("" for the default layout). */
    fun encode(): String {
        val lay = MediaLayout(align, widthPercent.coerceIn(25, 100), rounded, frame)
        val parts = StringBuilder()
        if (lay != DEFAULT || wrap != MediaWrap.INLINE) parts.append("|lay=").append(align.key).append(',').append(widthPercent.coerceIn(25, 100)).append(',')
            .append(if (rounded) 1 else 0).append(',').append(frame.key)
        if (wrap != MediaWrap.INLINE) parts.append("|wrp=").append(wrap.key)
        val text = caption.trim().take(MAX_CAPTION)
        if (text.isNotEmpty()) parts.append("|cap=").append(URLEncoder.encode(text, "UTF-8"))
        return parts.toString()
    }

    companion object {
        val DEFAULT = MediaLayout()
        val WIDTHS = listOf(33, 50, 75, 100)
        const val MAX_CAPTION = 200

        fun snapWidth(percent: Int): Int = WIDTHS.minByOrNull { kotlin.math.abs(it - percent) } ?: 100

        private fun field(extra: String, name: String): String? {
            val start = extra.indexOf("|$name=")
            if (start < 0) return null
            val from = start + name.length + 2
            val end = extra.indexOf('|', from).let { if (it < 0) extra.length else it }
            return extra.substring(from, end)
        }

        /** Layout stored in an attachment extra; anything missing or unreadable falls back to the default. */
        fun parse(extra: String): MediaLayout {
            var layout = DEFAULT
            field(extra, "lay")?.split(',')?.let { p ->
                layout = MediaLayout(
                    align = p.getOrNull(0)?.let(MediaAlign::of) ?: MediaAlign.FILL,
                    widthPercent = p.getOrNull(1)?.toIntOrNull()?.coerceIn(25, 100) ?: 100,
                    rounded = p.getOrNull(2) != "0",
                    frame = p.getOrNull(3)?.let(MediaFrame::of) ?: MediaFrame.NONE,
                )
            }
            val caption = field(extra, "cap")?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault("") }.orEmpty()
            val wrap = field(extra, "wrp")?.let(MediaWrap::of) ?: MediaWrap.INLINE
            return layout.copy(caption = caption.take(MAX_CAPTION), wrap = wrap)
        }

        /** [extra] without any layout / caption suffix. */
        fun strip(extra: String): String =
            extra.split('|').filterIndexed { i, part -> i == 0 || !(part.startsWith("lay=") || part.startsWith("wrp=") || part.startsWith("cap=")) }.joinToString("|")

        /** [extra] with [layout] replacing whatever layout it had. */
        fun withLayout(extra: String, layout: MediaLayout): String = strip(extra) + layout.encode()
    }
}
