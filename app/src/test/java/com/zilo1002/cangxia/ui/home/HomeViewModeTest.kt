package com.zilo1002.cangxia.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
        assertEquals(listOf("list", "timeline", "mindmap", "draw", "pile", "media", "grid", "table", "feed", "waterfall", "cards", "moments"), HomeViewMode.all)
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

    @Test
    fun paperMinimalCapsuleNavigationMapsToExistingViews() {
        // 2.4.9.7 方案 A: 首页/网格/信封都是现有视图；只有网格和信封是独立目的地，其余算首页。
        assertEquals("home", paperMinimalNavDestination(HomeViewMode.LIST))
        assertEquals("home", paperMinimalNavDestination(HomeViewMode.TIMELINE))
        assertEquals("grid", paperMinimalNavDestination(HomeViewMode.GRID))
        assertEquals("envelope", paperMinimalNavDestination(HomeViewMode.DRAW))
        assertEquals("envelope", paperMinimalNavDestination(HomeViewMode.PILE))
        assertEquals(HomeViewMode.LIST, paperMinimalNavMode("home"))
        assertEquals(HomeViewMode.GRID, paperMinimalNavMode("grid"))
        assertEquals(HomeViewMode.PILE, paperMinimalNavMode("envelope"))
        // 「我的」没有独立页面，由调用处打开现有抽屉，所以这里故意没有目的地。
        assertNull(paperMinimalNavMode("mine"))
        assertNull(paperMinimalNavMode("unknown"))
    }

    @Test
    fun letterStackThemeJsonKeepsLegacyOutputUnlessPaperMinimal() {
        val legacy = letterStackThemeJson("#112233", "#FBF8F1", "#2E2723", "#7A7266", false)
        assertEquals("{\"background\":\"#112233\",\"paper\":\"#FBF8F1\",\"ink\":\"#2E2723\",\"muted\":\"#7A7266\",\"dark\":false}", legacy)
        val pm = letterStackThemeJson("#F3EEE4", "#FBF8F1", "#2E2723", "#7A7266", false, paperMinimal = true, waxSeal = "#9C4A2E")
        assertTrue(pm.startsWith("{\"background\":\"#F3EEE4\""))
        assertTrue(pm.contains("\"paperMinimal\":true"))
        assertTrue(pm.contains("\"waxSeal\":\"#9C4A2E\""))
    }
}
