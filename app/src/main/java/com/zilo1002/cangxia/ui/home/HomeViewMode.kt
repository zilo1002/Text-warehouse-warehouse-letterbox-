package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.R

import androidx.compose.runtime.saveable.Saver

/**
 * Home view modes (the ⋮ menu). Stored as plain strings in saved instance state.
 *
 * 1.6.0 split the old 信封叠放 ("stack", which was the random blind draw above 10 letters) into two modes:
 * - [DRAW] 信封抽取: always a random blind draw. An old saved "stack" maps here, since that was its behaviour.
 * - [PILE] 信封叠放: the pile opens a reel the user scrolls to choose any letter.
 */
internal object HomeViewMode {
    const val LIST = "list"
    const val TIMELINE = "timeline"
    const val MINDMAP = "mindmap"
    const val DRAW = "draw"
    const val PILE = "pile"
    const val MEDIA = "media"
    /** 1.6.3: 网格 / 表格 / 动态. With [LIST] these are the remembered layouts ([PersistedLayoutModes]). */
    const val GRID = "grid"
    const val TABLE = "table"
    const val FEED = "feed"
    /** 1.6.4: 瀑布流 (staggered masonry) and 卡片 (one large card per row); remembered like the others. */
    const val WATERFALL = "waterfall"
    const val CARDS = "cards"

    /** Value used by 1.5.x for 信封叠放. */
    const val LEGACY_STACK = "stack"

    val all = listOf(LIST, TIMELINE, MINDMAP, DRAW, PILE, MEDIA, GRID, TABLE, FEED, WATERFALL, CARDS)
}

/** Restores a saved view mode: the 1.5.x "stack" becomes 信封抽取, anything unknown falls back to the list. */
internal fun normalizeHomeViewMode(saved: String?): String = when {
    saved == HomeViewMode.LEGACY_STACK -> HomeViewMode.DRAW
    saved != null && saved in HomeViewMode.all -> saved
    else -> HomeViewMode.LIST
}

/** Which letter-pile page mode a home view mode shows, or null for the non-pile views. */
internal fun letterStackModeFor(viewMode: String): LetterStackMode? = when (normalizeHomeViewMode(viewMode)) {
    HomeViewMode.DRAW -> LetterStackMode.DRAW
    HomeViewMode.PILE -> LetterStackMode.PILE
    else -> null
}

/** Menu label for each pile mode. */
@androidx.annotation.StringRes
internal fun letterStackModeLabel(mode: LetterStackMode): Int = when (mode) {
    LetterStackMode.DRAW -> R.string.view_draw
    LetterStackMode.PILE -> R.string.view_pile
}

/** Saver for the home view mode: restoring an old saved value goes through [normalizeHomeViewMode]. */
internal val HomeViewModeSaver: Saver<String, String> = Saver(
    save = { it },
    restore = { normalizeHomeViewMode(it) },
)
