package com.zilo1002.cangxia.data

/** 2.4.0 阅读翻页: pure page maths for the paged reader modes, unit-tested in ReadingPagingTest. */
object ReadingPaging {
    /** Pages needed for [totalHeightPx] at [pageHeightPx] per page (at least one). */
    fun pageCount(totalHeightPx: Int, pageHeightPx: Int): Int {
        if (pageHeightPx <= 0) return 1
        if (totalHeightPx <= 0) return 1
        return (totalHeightPx + pageHeightPx - 1) / pageHeightPx
    }

    /** The page holding scroll offset [offsetPx] (clamped to [count] pages). */
    fun pageOf(offsetPx: Int, pageHeightPx: Int, count: Int): Int {
        if (pageHeightPx <= 0 || count <= 1) return 0
        return (offsetPx.coerceAtLeast(0) / pageHeightPx).coerceIn(0, count - 1)
    }

    /**
     * 2.4.9.1: where a carried scroll offset lands in paged reading - the page holding it and the
     * px inside that page. The slice is shifted by the in-page px so the passage at the top of the
     * viewport stays at the top across a mode switch, instead of always restarting at a page top.
     */
    fun anchorSlice(offsetPx: Int, pageHeightPx: Int, count: Int): Pair<Int, Int> {
        val page = pageOf(offsetPx, pageHeightPx, count)
        if (pageHeightPx <= 0) return page to 0
        val inPage = (offsetPx.coerceAtLeast(0) - page * pageHeightPx).coerceIn(0, pageHeightPx - 1)
        return page to inPage
    }

    /** Scroll offset of the top of [page]. */
    fun offsetForPage(page: Int, pageHeightPx: Int): Int = page.coerceAtLeast(0) * pageHeightPx.coerceAtLeast(0)

    /** The page after [page] in [direction] (+1/-1), clamped to [count] pages. */
    fun step(page: Int, direction: Int, count: Int): Int =
        if (count <= 1) 0 else (page + direction).coerceIn(0, count - 1)
}

/**
 * 2.4.0 paging by volume keys: the reader registers a handler while it shows volume-key paging; MainActivity
 * routes VOLUME_UP (+1) / VOLUME_DOWN (-1) to it and consumes the key when handled. Cleared on dispose.
 */
object VolumePageKeys {
    @Volatile var handler: ((Int) -> Boolean)? = null
}
