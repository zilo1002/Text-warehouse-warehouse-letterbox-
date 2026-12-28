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
     *  SQUARE （四周式） pairs clamped to [.25,.75]; TIGHT （紧密式） pairs wider, clamped to [.2,.85],
     *  so the two modes differ in both gap and how much room the picture may take. */
    fun besideFraction(layout: MediaLayout): Float? = when (layout.wrap) {
        MediaWrap.SQUARE -> layout.widthFraction.coerceIn(0.25f, 0.75f)
        MediaWrap.TIGHT -> layout.widthFraction.coerceIn(0.2f, 0.85f)
        else -> null
    }

    /** Gap in dp between the media column and the text beside it: SQUARE breathes (12dp),
     *  TIGHT hugs the picture (2dp). Editor and reader both use this one value. */
    fun besideGapDp(layout: MediaLayout): Int = when (layout.wrap) {
        MediaWrap.SQUARE -> 12
        MediaWrap.TIGHT -> 2
        else -> 8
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
    val widthFraction: Float get() = if (align.usesWidth) snapWidth(widthPercent) / 100f else 1f

    /** Suffix to append to an attachment extra ("" for the default layout). */
    fun encode(): String {
        val lay = MediaLayout(align, snapWidth(widthPercent), rounded, frame)
        val parts = StringBuilder()
        if (lay != DEFAULT || wrap != MediaWrap.INLINE) parts.append("|lay=").append(align.key).append(',').append(snapWidth(widthPercent)).append(',')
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
                    widthPercent = p.getOrNull(1)?.toIntOrNull()?.let(::snapWidth) ?: 100,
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
