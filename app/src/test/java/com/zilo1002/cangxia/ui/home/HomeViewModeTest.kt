package com.zilo1002.cangxia.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeViewModeTest {
    @Test
    fun legacyStackModeOpensAsTheRandomDrawMode() {
        // 1.5.x "stack" (信封叠放) was the random blind draw: it maps to 信封抽取.
        assertEquals(HomeViewMode.DRAW, normalizeHomeViewMode("stack"))
        assertEquals(LetterStackMode.DRAW, letterStackModeFor("stack"))
        assertEquals("draw", HomeViewModeSaver.restore("stack").let { normalizeHomeViewMode(it) })
    }

    @Test
    fun currentModesAreKeptAndUnknownOnesFallBackToTheList() {
        HomeViewMode.all.forEach { assertEquals(it, normalizeHomeViewMode(it)) }
        assertEquals(HomeViewMode.LIST, normalizeHomeViewMode(null))
        assertEquals(HomeViewMode.LIST, normalizeHomeViewMode(""))
        assertEquals(HomeViewMode.LIST, normalizeHomeViewMode("Stack"))
        assertEquals(listOf("list", "timeline", "mindmap", "draw", "pile", "media", "grid", "table", "feed", "waterfall", "cards"), HomeViewMode.all)
    }

    @Test
    fun bothPileModesShowTheLetterPileWithTheirOwnPageModeAndLabel() {
        assertEquals(LetterStackMode.DRAW, letterStackModeFor(HomeViewMode.DRAW))
        assertEquals(LetterStackMode.PILE, letterStackModeFor(HomeViewMode.PILE))
        listOf("list", "timeline", "mindmap", "media").forEach { assertNull(letterStackModeFor(it)) }
        assertEquals("draw", LetterStackMode.DRAW.js)
        assertEquals("pile", LetterStackMode.PILE.js)
        assertEquals(com.zilo1002.cangxia.R.string.view_draw, letterStackModeLabel(LetterStackMode.DRAW))
        assertEquals(com.zilo1002.cangxia.R.string.view_pile, letterStackModeLabel(LetterStackMode.PILE))
    }
}
