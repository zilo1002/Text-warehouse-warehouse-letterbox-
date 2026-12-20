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
     * 2.4.9.2: the paged page a carried scroll offset lands on - the page holding it, clamped so
     * the page top never sits past the end of the content (an oversized/stale offset lands on the
     * last page, whose top always shows the tail, never a blank page). Landing is page-top
     * aligned: the slice grid stays exact from page to page, so the first flip after a switch
     * never jumps, and no passage before the carried one is covered.
     */
    fun landPage(offsetPx: Int, pageHeightPx: Int, totalHeightPx: Int): Int {
        if (pageHeightPx <= 0 || totalHeightPx <= 0) return 0
        val top = offsetPx.coerceIn(0, (totalHeightPx - 1).coerceAtLeast(0))
        return pageOf(top, pageHeightPx, pageCount(totalHeightPx, pageHeightPx))
    }

    /** [page] clamped to the pages that exist for [totalHeightPx] at [pageHeightPx] per page. */
    fun clampPage(page: Int, totalHeightPx: Int, pageHeightPx: Int): Int {
        val count = pageCount(totalHeightPx, pageHeightPx)
        return page.coerceIn(0, (count - 1).coerceAtLeast(0))
    }

    /** Scroll offset of the top of [page]. */
    fun offsetForPage(page: Int, pageHeightPx: Int): Int = page.coerceAtLeast(0) * pageHeightPx.coerceAtLeast(0)

    /** The page after [page] in [direction] (+1/-1), clamped to [count] pages. */
    fun step(page: Int, direction: Int, count: Int): Int =
        if (count <= 1) 0 else (page + direction).coerceIn(0, count - 1)
}

/**
 * 2.4.0 paging by volume keys: the reader registers a handler while it shows volume-key paging; MainActivity
 * routes VOLUME_DOWN (+1, next) / VOLUME_UP (-1, previous) to it (2.4.9.3: 按下键往后、上键往前)
 * and consumes the key when handled. Cleared on dispose.
 */
object VolumePageKeys {
    @Volatile var handler: ((Int) -> Boolean)? = null
}
