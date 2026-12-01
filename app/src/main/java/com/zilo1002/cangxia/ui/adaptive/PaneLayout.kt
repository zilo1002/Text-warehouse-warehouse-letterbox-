package com.zilo1002.cangxia.ui.adaptive

/**
 * Large-screen layout rules (1.6.2), kept free of Android/Compose types so they are unit-testable.
 *
 * Inputs: the window's width/height size class (Material breakpoints 600 / 840 dp wide, 480 / 900 dp tall),
 * its size in dp, the user's 「双栏阅读」 choice and an optional hinge/fold reported by androidx.window.
 * Output: whether home shows one pane or list + reader, and where each pane goes.
 */
enum class WidthClass { COMPACT, MEDIUM, EXPANDED }
enum class HeightClass { COMPACT, MEDIUM, EXPANDED }

enum class HingeOrientation { VERTICAL, HORIZONTAL }

/**
 * A fold or hinge in the home container's own coordinates, in dp.
 * [start]/[end] run along x for a [HingeOrientation.VERTICAL] hinge and along y for a horizontal one
 * (a zero-width fold has start == end). [separating] is androidx.window's FoldingFeature.isSeparating
 * (half-opened foldables, dual screens); [occluding] means the hinge hides content (occlusionType FULL).
 */
data class HingeInfo(
    val orientation: HingeOrientation,
    val start: Float,
    val end: Float,
    val separating: Boolean,
    val occluding: Boolean,
)

enum class PaneArrangement {
    /** One pane: today's home. */
    SINGLE,
    /** List on the left, reader on the right. */
    SIDE_BY_SIDE,
    /** Tabletop: reader above the horizontal fold, list below it. */
    STACKED,
}

/** A range along one axis, in dp. */
data class Span(val start: Float, val end: Float) {
    val size: Float get() = end - start
}

/**
 * - [SIDE_BY_SIDE]: [first] is the list's x-range, [second] the reader's x-range.
 * - [STACKED]: [first] is the reader's y-range, [second] the list's y-range.
 * - [SINGLE]: [first] is where the single pane goes, along x when [singleAlongX] else along y; it is the whole
 *   window unless an occluding hinge splits it, in which case content stays on the larger side. [second] is null.
 */
data class PaneLayout(
    val arrangement: PaneArrangement,
    /** Whether the 「双栏阅读」 toggle is offered at all (the window is wide enough, or a fold makes two panes natural). */
    val toggleVisible: Boolean,
    val first: Span,
    val second: Span?,
    val hingeAligned: Boolean = false,
    val singleAlongX: Boolean = true,
) {
    val twoPane: Boolean get() = arrangement != PaneArrangement.SINGLE
}

object PaneRules {
    /** Narrowest pane we ever create next to a hinge. */
    const val MIN_PANE_DP = 240f
    /** Medium-width windows split only from this width on (or along a separating vertical fold). */
    const val MEDIUM_SPLIT_MIN_WIDTH_DP = 700f
    const val LIST_PANE_MIN_DP = 320f
    const val LIST_PANE_MAX_DP = 420f
    const val LIST_PANE_FRACTION = 0.4f
    /** Single-pane text columns (list, editor, reader) never get wider than this. */
    const val READABLE_MAX_WIDTH_DP = 720f
    /** Each half of a tabletop (horizontal fold) split must be at least this tall. */
    const val MIN_STACKED_PANE_DP = 200f
}

fun widthClassFor(widthDp: Float): WidthClass = when {
    widthDp < 600f -> WidthClass.COMPACT
    widthDp < 840f -> WidthClass.MEDIUM
    else -> WidthClass.EXPANDED
}

fun heightClassFor(heightDp: Float): HeightClass = when {
    heightDp < 480f -> HeightClass.COMPACT
    heightDp < 900f -> HeightClass.MEDIUM
    else -> HeightClass.EXPANDED
}

/** List pane width for a plain (hinge-less) side-by-side split. */
fun listPaneWidthDp(widthDp: Float): Float =
    (widthDp * PaneRules.LIST_PANE_FRACTION).coerceIn(PaneRules.LIST_PANE_MIN_DP, PaneRules.LIST_PANE_MAX_DP)

/**
 * Decides the home layout. [preferTwoPane] is the persisted 「双栏阅读」 choice (default on).
 * Phones in landscape (compact height) stay single-pane; the toggle only shows where two panes fit.
 */
fun decidePaneLayout(
    widthClass: WidthClass,
    heightClass: HeightClass,
    widthDp: Float,
    heightDp: Float,
    preferTwoPane: Boolean,
    hinge: HingeInfo? = null,
): PaneLayout {
    val full = Span(0f, widthDp)
    val splitsSpace = hinge != null && (hinge.separating || hinge.occluding)
    val verticalHinge = hinge?.takeIf {
        splitsSpace && it.orientation == HingeOrientation.VERTICAL &&
            it.start >= PaneRules.MIN_PANE_DP && widthDp - it.end >= PaneRules.MIN_PANE_DP
    }
    val horizontalHinge = hinge?.takeIf {
        splitsSpace && it.orientation == HingeOrientation.HORIZONTAL &&
            it.start >= PaneRules.MIN_STACKED_PANE_DP && heightDp - it.end >= PaneRules.MIN_STACKED_PANE_DP
    }
    val canSideBySide = heightClass != HeightClass.COMPACT && when (widthClass) {
        WidthClass.EXPANDED -> true
        WidthClass.MEDIUM -> widthDp >= PaneRules.MEDIUM_SPLIT_MIN_WIDTH_DP || verticalHinge != null
        WidthClass.COMPACT -> false
    }
    // Tabletop: a horizontal fold on a window at least medium-wide (not a flip phone's narrow screen).
    val canStack = horizontalHinge != null && widthClass != WidthClass.COMPACT
    val toggleVisible = canSideBySide || canStack

    if (preferTwoPane && canStack && horizontalHinge != null) {
        return PaneLayout(
            arrangement = PaneArrangement.STACKED,
            toggleVisible = toggleVisible,
            first = Span(0f, horizontalHinge.start),
            second = Span(horizontalHinge.end, heightDp),
            hingeAligned = true,
        )
    }
    if (preferTwoPane && canSideBySide) {
        return if (verticalHinge != null) {
            PaneLayout(
                arrangement = PaneArrangement.SIDE_BY_SIDE,
                toggleVisible = toggleVisible,
                first = Span(0f, verticalHinge.start),
                second = Span(verticalHinge.end, widthDp),
                hingeAligned = true,
            )
        } else {
            val list = listPaneWidthDp(widthDp)
            PaneLayout(
                arrangement = PaneArrangement.SIDE_BY_SIDE,
                toggleVisible = toggleVisible,
                first = Span(0f, list),
                second = Span(list, widthDp),
            )
        }
    }
    // Single pane. Never put it under an occluding hinge (dual-screen devices): keep to the larger side.
    if (hinge != null && hinge.occluding) {
        if (hinge.orientation == HingeOrientation.VERTICAL) {
            val span = if (hinge.start >= widthDp - hinge.end) Span(0f, hinge.start) else Span(hinge.end, widthDp)
            return PaneLayout(PaneArrangement.SINGLE, toggleVisible, span, null, hingeAligned = true)
        } else {
            val span = if (hinge.start >= heightDp - hinge.end) Span(0f, hinge.start) else Span(hinge.end, heightDp)
            return PaneLayout(PaneArrangement.SINGLE, toggleVisible, span, null, hingeAligned = true, singleAlongX = false)
        }
    }
    return PaneLayout(PaneArrangement.SINGLE, toggleVisible, full, null)
}
