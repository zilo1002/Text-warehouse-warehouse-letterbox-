package com.zilo1002.cangxia.data

import kotlin.math.roundToInt

/*
 * 1.6.7: what the floating picture / video toolbar does (适应、放大、缩小、旋转、左、右).
 *
 * Size and position reuse the 1.6.6 layout (data/MediaLayout.kt), so the reader and the PDF already show them:
 *   放大 / 缩小 step through 33 → 50 → 75 → 100 % → 铺满 (column width) → 全屏宽 (edge to edge), and back;
 *   左 / 右 move one step: 右 → 中 → 左 (a full-width picture first shrinks to 75 % on that side);
 *   适应 = 铺满 the text column, upright.
 * Rotation is the second value of the attachment's existing `|xfm=<scale>,<rot>,<x>,<y>` suffix, 15° per tap,
 * kept in 0 ≤ r < 360. Old letters stored 0 there for photos and videos, so they stay upright.
 */
object MediaTools {
    const val ROTATE_STEP = 15f
    private val WIDTHS = MediaLayout.WIDTHS

    /** One more 15° clockwise turn, snapped to the 15° grid, in [0, 360). */
    fun rotate(degrees: Float): Float = normalize(degrees + ROTATE_STEP)

    fun normalize(degrees: Float): Float {
        if (degrees.isNaN() || degrees.isInfinite()) return 0f
        val steps = (degrees / ROTATE_STEP).roundToInt()
        val snapped = ((steps % 24) + 24) % 24
        return snapped * ROTATE_STEP
    }

    fun fit(layout: MediaLayout): MediaLayout = layout.copy(align = MediaAlign.FILL, widthPercent = 100)

    fun canZoomIn(layout: MediaLayout): Boolean = layout.align != MediaAlign.BLEED

    fun canZoomOut(layout: MediaLayout): Boolean =
        !(layout.align.usesWidth && MediaLayout.snapWidth(layout.widthPercent) == WIDTHS.first())

    fun zoomIn(layout: MediaLayout): MediaLayout = when (layout.align) {
        MediaAlign.BLEED -> layout
        MediaAlign.FILL -> layout.copy(align = MediaAlign.BLEED, widthPercent = 100)
        else -> {
            val i = WIDTHS.indexOf(MediaLayout.snapWidth(layout.widthPercent))
            if (i < WIDTHS.lastIndex) layout.copy(widthPercent = WIDTHS[i + 1])
            else layout.copy(align = MediaAlign.FILL, widthPercent = 100)
        }
    }

    fun zoomOut(layout: MediaLayout): MediaLayout = when (layout.align) {
        MediaAlign.BLEED -> layout.copy(align = MediaAlign.FILL, widthPercent = 100)
        MediaAlign.FILL -> layout.copy(align = MediaAlign.CENTER, widthPercent = 75)
        else -> {
            val i = WIDTHS.indexOf(MediaLayout.snapWidth(layout.widthPercent))
            if (i > 0) layout.copy(widthPercent = WIDTHS[i - 1]) else layout
        }
    }

    fun moveLeft(layout: MediaLayout): MediaLayout = when (layout.align) {
        MediaAlign.RIGHT -> layout.copy(align = MediaAlign.CENTER)
        MediaAlign.CENTER, MediaAlign.LEFT -> layout.copy(align = MediaAlign.LEFT)
        MediaAlign.FILL, MediaAlign.BLEED -> layout.copy(align = MediaAlign.LEFT, widthPercent = 75)
    }

    fun moveRight(layout: MediaLayout): MediaLayout = when (layout.align) {
        MediaAlign.LEFT -> layout.copy(align = MediaAlign.CENTER)
        MediaAlign.CENTER, MediaAlign.RIGHT -> layout.copy(align = MediaAlign.RIGHT)
        MediaAlign.FILL, MediaAlign.BLEED -> layout.copy(align = MediaAlign.RIGHT, widthPercent = 75)
    }

    /**
     * 2.5.1.1 pinch / drag zoom: [cumulativeFactor] measured from the gesture start (1 = no change)
     * is turned into whole ladder steps ( each step needs a further 1.18x ) through the same
     * [zoomIn] / [zoomOut] ladder the toolbar buttons use, so finger zoom and button zoom always
     * land on the same persisted widths. Pure, unit-tested.
     */
    fun zoomSteps(layout: MediaLayout, cumulativeFactor: Float): MediaLayout {
        if (cumulativeFactor.isNaN() || cumulativeFactor.isInfinite()) return layout
        var steps = 0
        var f = cumulativeFactor
        while (f >= 1.18f && steps < 5) { steps++; f /= 1.18f }
        while (f <= 1f / 1.18f && steps > -5) { steps--; f *= 1.18f }
        var out = layout
        if (steps > 0) repeat(steps) { out = zoomIn(out) } else repeat(-steps) { out = zoomOut(out) }
        return out
    }

/** 2.5.1.2: one-finger drag sizing factor from the drag distance (px, down-right bigger,
     *  up-left smaller) measured from where the finger landed; clamped, garbage reads as no
     *  change. The editor gesture and its tests share this one definition. */
    fun dragFactor(dx: Float, dy: Float): Float {
        val s = dx + dy
        if (s.isNaN() || s.isInfinite()) return 1f
        return (1f + s / 280f).coerceIn(0.35f, 2.8f)
    }

    /** 2.5.1.2: one pinch event's zoom folded into the gesture's cumulative factor (each
     *  event's spread ratio clamped to [0.5, 2] before multiplying, as before). */
    fun pinchCumulative(current: Float, zoom: Float): Float {
        if (current.isNaN() || current.isInfinite() || zoom.isNaN() || zoom.isInfinite()) return current
        return current * zoom.coerceIn(0.5f, 2f)
    }

    fun canMoveLeft(layout: MediaLayout): Boolean = layout.align != MediaAlign.LEFT
    fun canMoveRight(layout: MediaLayout): Boolean = layout.align != MediaAlign.RIGHT

    /** Rotation stored in an attachment extra (`|xfm=s,r,x,y`), normalised; 0 when absent or unreadable. */
    fun rotationFromExtra(extra: String): Float {
        val values = extra.substringAfter("|xfm=", "").substringBefore("|").split(",")
        if (values.size != 4) return 0f
        return values[1].toFloatOrNull()?.let(::normalize) ?: 0f
    }
}
