package com.zilo1002.cangxia.ui.adaptive

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.zilo1002.cangxia.ui.theme.CangxiaBorder

/**
 * Single-pane text columns (home list, editor, reader, calendar) stay at most [max] wide and centred, so lines
 * don't stretch across a tablet. On a phone the window is narrower than [max] and this changes nothing.
 */
fun Modifier.readableWidth(max: Dp = PaneRules.READABLE_MAX_WIDTH_DP.dp): Modifier =
    this.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max).fillMaxWidth()

/** Folding features (hinges / folds) of [activity]'s window, updated on fold, unfold and posture changes. */
@Composable
fun rememberFoldingFeatures(activity: Activity): List<FoldingFeature> {
    val features by produceState(initialValue = emptyList<FoldingFeature>(), activity) {
        runCatching {
            WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity).collect { info ->
                value = info.displayFeatures.filterIsInstance<FoldingFeature>()
            }
        }
    }
    return features
}

/** Converts the first folding feature that crosses the container into container dp coordinates. */
internal fun hingeInContainer(
    features: List<FoldingFeature>,
    originPx: Offset,
    density: Float,
    widthDp: Float,
    heightDp: Float,
): HingeInfo? {
    for (feature in features) {
        val b = feature.bounds
        val vertical = feature.orientation == FoldingFeature.Orientation.VERTICAL
        val start = ((if (vertical) b.left - originPx.x else b.top - originPx.y) / density)
        val end = ((if (vertical) b.right - originPx.x else b.bottom - originPx.y) / density)
        val limit = if (vertical) widthDp else heightDp
        if (end <= 0f || start >= limit) continue // the fold is outside this container (e.g. split-screen)
        return HingeInfo(
            orientation = if (vertical) HingeOrientation.VERTICAL else HingeOrientation.HORIZONTAL,
            start = start.coerceIn(0f, limit),
            end = end.coerceIn(0f, limit),
            separating = feature.isSeparating,
            occluding = feature.occlusionType == FoldingFeature.OcclusionType.FULL,
        )
    }
    return null
}

/**
 * Home on any window: the list alone, or list + reader. The list is always composed at the same call site, so
 * its saved state (scroll position, view mode, search, selection) survives switching between one and two panes,
 * fold/unfold and rotation. [onLayout] is told whenever the arrangement changes (including the first layout).
 */
@Composable
fun ListDetailLayout(
    widthClass: WidthClass,
    heightClass: HeightClass,
    foldingFeatures: List<FoldingFeature>,
    preferTwoPane: Boolean,
    onLayout: (PaneLayout) -> Unit,
    list: @Composable (PaneLayout) -> Unit,
    reader: @Composable () -> Unit,
) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current.density
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInWindow() },
    ) {
        val widthDp = maxWidth.value
        val heightDp = maxHeight.value
        val hinge = hingeInContainer(foldingFeatures, origin, density, widthDp, heightDp)
        val layout = decidePaneLayout(widthClass, heightClass, widthDp, heightDp, preferTwoPane, hinge)
        val currentOnLayout by rememberUpdatedState(onLayout)
        LaunchedEffect(layout.arrangement) { currentOnLayout(layout) }

        val listModifier = when (layout.arrangement) {
            PaneArrangement.SIDE_BY_SIDE -> Modifier
                .absoluteOffset(x = layout.first.start.dp)
                .width(layout.first.size.dp)
                .fillMaxHeight()
            PaneArrangement.STACKED -> {
                val below = layout.second ?: layout.first
                Modifier.absoluteOffset(y = below.start.dp).height(below.size.dp).fillMaxWidth()
            }
            PaneArrangement.SINGLE -> if (layout.singleAlongX) {
                Modifier.absoluteOffset(x = layout.first.start.dp).width(layout.first.size.dp).fillMaxHeight()
            } else {
                Modifier.absoluteOffset(y = layout.first.start.dp).height(layout.first.size.dp).fillMaxWidth()
            }
        }
        Box(listModifier) { list(layout) }

        val second = layout.second
        if (layout.arrangement == PaneArrangement.SIDE_BY_SIDE && second != null) {
            Box(
                Modifier
                    .absoluteOffset(x = second.start.dp)
                    .width(second.size.dp)
                    .fillMaxHeight(),
            ) { reader() }
            if (!layout.hingeAligned) {
                Box(
                    Modifier
                        .absoluteOffset(x = second.start.dp)
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(CangxiaBorder),
                )
            }
        } else if (layout.arrangement == PaneArrangement.STACKED) {
            Box(
                Modifier
                    .absoluteOffset(y = layout.first.start.dp)
                    .height(layout.first.size.dp)
                    .fillMaxWidth(),
            ) { reader() }
        }
    }
}

/** Maps Material's window size classes onto the plain enums [decidePaneLayout] takes. */
fun WindowWidthSizeClass.toWidthClass(): WidthClass = when (this) {
    WindowWidthSizeClass.Expanded -> WidthClass.EXPANDED
    WindowWidthSizeClass.Medium -> WidthClass.MEDIUM
    else -> WidthClass.COMPACT
}

fun WindowHeightSizeClass.toHeightClass(): HeightClass = when (this) {
    WindowHeightSizeClass.Expanded -> HeightClass.EXPANDED
    WindowHeightSizeClass.Medium -> HeightClass.MEDIUM
    else -> HeightClass.COMPACT
}
