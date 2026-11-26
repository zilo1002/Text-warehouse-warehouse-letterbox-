package com.zilo1002.cangxia.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteSelectionTest {
    @Test
    fun longPressSelectionCanToggleOneRecordAndSelectAll() {
        val first = toggleSelectedNote(emptySet(), 10L)
        assertEquals(setOf(10L), first)
        val both = toggleSelectedNote(first, 20L)
        assertEquals(setOf(10L, 20L), both)
        assertEquals(setOf(20L), toggleSelectedNote(both, 10L))
        assertEquals(setOf(10L, 20L, 30L), selectAllNotes(listOf(10L, 20L, 30L)))
    }
}
