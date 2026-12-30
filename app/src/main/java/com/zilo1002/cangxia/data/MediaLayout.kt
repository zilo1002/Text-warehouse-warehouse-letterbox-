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
        // Explicit sizes resize freely 25-75% / 25-80% (Word: 有环绕也可以放大缩小);
        // an untouched FILL/BLEED picture keeps the old 55% / 65% beside cap.
        MediaWrap.SQUARE -> if (layout.align.usesWidth) layout.widthFraction.coerceIn(0.25f, 0.75f) else 0.55f
        MediaWrap.TIGHT -> if (layout.align.usesWidth) layout.widthFraction.coerceIn(0.25f, 0.80f) else 0.65f
        else -> null
    }

    /** How a float sits in the ONE continuous flow, whatever the wrap mode:
     *  BESIDE narrows lines, BLOCK reserves its own band between the text
     *  above and below （上下式/嵌入式/满宽表格）, BEHIND lets text flow over
     *  it （置底式）. No mode partitions the input. */
    enum class FlowKind { BESIDE, BLOCK, BEHIND }

    fun flowKind(layout: MediaLayout): FlowKind = when (layout.wrap) {
        MediaWrap.SQUARE, MediaWrap.TIGHT -> FlowKind.BESIDE
        MediaWrap.BEHIND -> FlowKind.BEHIND
        MediaWrap.INLINE, MediaWrap.TOP_BOTTOM -> FlowKind.BLOCK
    }

    /** Width fraction of the text column the float occupies in the flow. */
    fun flowFraction(layout: MediaLayout): Float =
        besideFraction(layout) ?: layout.widthFraction.coerceIn(0.25f, 1f)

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

    /**
     * Continuous-flow line geometry: a line whose top is above the floating
     * media/table bottom is narrowed by the exclusion width; below it the
     * line returns to full content width. One text flow, no split offset.
     */
    fun flowLineWidth(contentWidthPx: Int, exclusionWidthPx: Int, lineTopPx: Float, exclusionHeightPx: Int): Int =
        flowLineWidth(contentWidthPx, exclusionWidthPx, lineTopPx, 0f, exclusionHeightPx.toFloat())

    /**
     * Same, for a float that starts part-way down the flow (its insertion
     * point is mid-text): lines above [exclusionTopPx] stay full width,
     * lines in [top, bottom) narrow, lines at/below the bottom are full
     * again — text before, beside and below the picture is one flow.
     */
    fun flowLineWidth(
        contentWidthPx: Int,
        exclusionWidthPx: Int,
        lineTopPx: Float,
        exclusionTopPx: Float,
        exclusionBottomPx: Float,
    ): Int =
        if (exclusionWidthPx > 0 && lineTopPx >= exclusionTopPx && lineTopPx < exclusionBottomPx)
            (contentWidthPx - exclusionWidthPx).coerceAtLeast(48)
        else contentWidthPx

    /** A right-aligned picture keeps the text on its left, like Word's right-side wrap. */
    fun mediaOnRight(layout: MediaLayout): Boolean = layout.align == MediaAlign.RIGHT
}

/**
 * One continuous text flow around floating wrap media/tables: the text
 * before the float, beside it and below it is ONE field text; each float's
 * body token is removed from that text and remembered as an insertion
 * offset in it. Edits splice back into the body with every token put back
 * at its (possibly moved) insertion point, so the stored body format is
 * unchanged and the token travels with edits before it.
 *
 * Insertion-point rules (diff of old vs new merged text):
 *  - edit entirely before the point: the point moves by the edit delta
 *    (typing at the point itself counts as before it — the new text joins
 *    the text above the picture, as it did in the old preceding field);
 *  - edit starting at/after the point: the point stays (forward-delete at
 *    the point eats the first beside character, token unmoved);
 *  - edit spanning the point (selection across the picture replaced/cut):
 *    the point lands after the replacement text; the token survives.
 */
object WrapFlowMerge {
    /** Insertion offsets after [oldText] became [newText]; monotonic, in range.
     *  [cursor] (selection start in the NEW text) anchors the edit: with
     *  repeated text a plain prefix/suffix diff attributes a beside-delete
     *  to a far-away identical passage and the token/backfill jumps
     *  (Jin: 删字补位方式不太对). Typing/deleting is cursor-local, so use
     *  the cursor whenever the length changed. */
    fun adjustInsertions(oldText: String, newText: String, insertions: List<Int>, cursor: Int? = null): List<Int> {
        if (insertions.isEmpty()) return insertions
        val delta = newText.length - oldText.length
        if (cursor != null && delta != 0 && cursor in 0..newText.length) {
            var floor = 0
            return insertions.map { raw ->
                val ins = raw.coerceIn(0, oldText.length)
                val moved = if (delta > 0) {
                    // Inserted text ends at the cursor; inserting at the
                    // point itself joins the text above the picture.
                    if (cursor - delta <= ins) ins + delta else ins
                } else {
                    // Deleted old range [cursor, cursor-delta).
                    when {
                        cursor - delta <= ins -> ins + delta
                        cursor >= ins -> ins
                        else -> cursor // deletion spans the point: token at its start
                    }
                }
                val clamped = moved.coerceIn(floor, newText.length)
                floor = clamped
                clamped
            }
        }
        var prefix = 0
        val maxPrefix = minOf(oldText.length, newText.length)
        while (prefix < maxPrefix && oldText[prefix] == newText[prefix]) prefix++
        var suffix = 0
        while (suffix < minOf(oldText.length, newText.length) - prefix &&
            oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
        ) suffix++
        val oldEditEnd = oldText.length - suffix
        val newEditLen = newText.length - suffix - prefix
        var floor = 0
        return insertions.map { raw ->
            val ins = raw.coerceIn(0, oldText.length)
            val moved = when {
                oldEditEnd <= ins -> ins + delta
                prefix >= ins -> ins
                else -> prefix + newEditLen
            }
            val clamped = moved.coerceIn(floor, newText.length)
            floor = clamped
            clamped
        }
    }

    /** Merged text with each token re-inserted at its insertion offset. */
    fun interleave(mergedText: String, tokens: List<String>, insertions: List<Int>): String {
        if (tokens.isEmpty()) return mergedText
        val out = StringBuilder(mergedText.length + tokens.sumOf { it.length })
        var pos = 0
        tokens.forEachIndexed { i, token ->
            val at = (insertions.getOrNull(i) ?: mergedText.length).coerceIn(pos, mergedText.length)
            out.append(mergedText, pos, at).append(token)
            pos = at
        }
        out.append(mergedText, pos, mergedText.length)
        return out.toString()
    }

    /** Body offset of a merged-text offset inside a run starting at [runStart]. */
    fun bodyOffset(runStart: Int, tokens: List<String>, insertions: List<Int>, local: Int): Int {
        var offset = runStart + local
        tokens.forEachIndexed { i, token ->
            if ((insertions.getOrNull(i) ?: Int.MAX_VALUE) < local) offset += token.length
        }
        return offset
    }

    /** Merged-text offset of a body offset inside a run starting at [runStart]
     *  (an offset inside a token maps to that float's insertion point). */
    fun localOffset(runStart: Int, tokens: List<String>, insertions: List<Int>, body: Int): Int {
        var local = body - runStart
        var tokenStart = runStart
        tokens.forEachIndexed { i, token ->
            val ins = insertions.getOrNull(i) ?: return@forEachIndexed
            tokenStart += ins - (insertions.getOrNull(i - 1) ?: 0)
            when {
                body >= tokenStart + token.length -> local -= token.length
                body > tokenStart -> return ins
            }
            tokenStart += token.length
        }
        return local.coerceAtLeast(0)
    }
}

/**
 * Edit tracker for one merged wrap run, like SegmentEditTracker but for a
 * run whose body range contains float tokens the field text does not.
 * [sync] adopts the composed state whenever the body changed outside this
 * field (undo, toolbar insert, bullet continuation); [splice] folds one
 * field edit back into the body, token positions adjusted by the diff.
 */
class WrapMergeTracker {
    var runStart: Int = 0
        private set
    var tokens: List<String> = emptyList()
        private set
    var insertions: List<Int> = emptyList()
        private set
    var mergedText: String = ""
        private set
    private var lastBody: String? = null

    fun sync(runStart: Int, tokens: List<String>, insertions: List<Int>, mergedText: String, body: String) {
        if (lastBody == body) return
        this.runStart = runStart
        this.tokens = tokens
        this.insertions = insertions
        this.mergedText = mergedText
        lastBody = body
    }

    /** Body after replacing the run's merged text with [newMerged]. */
    fun splice(capturedBody: String, newMerged: String, cursor: Int? = null): String {
        val base = lastBody ?: capturedBody
        val newInsertions = WrapFlowMerge.adjustInsertions(mergedText, newMerged, insertions, cursor)
        val runEnd = (runStart + mergedText.length + tokens.sumOf { it.length }).coerceIn(runStart, base.length)
        val updated = base.substring(0, runStart.coerceIn(0, base.length)) +
            WrapFlowMerge.interleave(newMerged, tokens, newInsertions) +
            base.substring(runEnd)
        insertions = newInsertions
        mergedText = newMerged
        lastBody = updated
        return updated
    }

    fun bodyOffset(local: Int): Int = WrapFlowMerge.bodyOffset(runStart, tokens, insertions, local)
    fun localOffset(body: Int): Int = WrapFlowMerge.localOffset(runStart, tokens, insertions, body)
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
