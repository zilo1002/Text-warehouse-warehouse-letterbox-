package com.zilo1002.cangxia.ui.home

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 2.2.3 标签分类: when the tag row and the 表格 标签 column show, what they filter, and what is remembered. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeTagBarTest {
    private fun note(id: Long, tags: String) = Note(id = id, title = "t$id", body = "b", createdAt = id, updatedAt = id, tags = tags)

    private val notes = listOf(note(1, "旅行,家"), note(2, ""), note(3, "#读书, 旅行"), note(4, "家"))

    @Test
    fun tagsAreEveryTagOnceInTheTagManagerOrder() {
        assertEquals(listOf("家", "旅行", "读书").sorted(), HomeTagBar.allTags(notes))
        assertEquals(emptyList<String>(), HomeTagBar.allTags(listOf(note(1, ""), note(2, " , "))))
    }

    @Test
    fun rowShowsOnlyInTheFiveViewsAndOnlyWithTags() {
        val tags = HomeTagBar.allTags(notes)
        listOf(HomeViewMode.LIST, HomeViewMode.GRID, HomeViewMode.WATERFALL, HomeViewMode.CARDS, HomeViewMode.FEED)
            .forEach { assertTrue(it, HomeTagBar.shows(it, tags)) }
        listOf(HomeViewMode.TABLE, HomeViewMode.TIMELINE, HomeViewMode.MINDMAP, HomeViewMode.DRAW, HomeViewMode.PILE, HomeViewMode.MEDIA)
            .forEach { assertFalse(it, HomeTagBar.shows(it, tags)) }
        // No tags at all: no row anywhere, no 标签 column in 表格.
        assertFalse(HomeTagBar.shows(HomeViewMode.LIST, emptyList()))
        assertFalse(HomeTagBar.tableShowsTags(emptyList()))
        assertTrue(HomeTagBar.tableShowsTags(tags))
    }

    @Test
    fun choosingATagFiltersAndAllShowsEverything() {
        assertEquals(listOf(1L, 2L, 3L, 4L), filterHomeNotes(notes, "", null, oldestFirst = true).map { it.id })
        assertEquals(listOf(1L, 3L), filterHomeNotes(notes, "", "旅行", oldestFirst = true).map { it.id })
        assertEquals(listOf(3L), filterHomeNotes(notes, "", "读书", oldestFirst = true).map { it.id })
        assertEquals(listOf(1L, 4L), filterHomeNotes(notes, "", "家", oldestFirst = true).map { it.id })
    }

    @Test
    fun closingTheRowGoesBackToAllAndStaleTagsAreDropped() {
        // Open → closed: the filter goes back to 全部. Closed → open: nothing chosen yet.
        assertEquals(false to null, HomeTagBar.afterToggle(open = true, selected = "旅行"))
        assertEquals(true to null, HomeTagBar.afterToggle(open = false, selected = null))
        val tags = HomeTagBar.allTags(notes)
        assertEquals("旅行", HomeTagBar.validSelection("旅行", tags))
        assertNull(HomeTagBar.validSelection("已删除", tags))
        assertNull(HomeTagBar.validSelection(null, tags))
    }

    @Test
    fun tableCellListsTagsOrStaysBlank() {
        assertEquals("旅行 · 家", HomeTagBar.tableCell(notes[0]))
        assertEquals("", HomeTagBar.tableCell(notes[1]))
        assertEquals("读书 · 旅行", HomeTagBar.tableCell(notes[2]))
    }

    @Test
    fun openStateAndChosenTagAreRemembered() {
        val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val pref = HomeTagBarPreference(prefs)
        assertTrue(pref.isOpen())
        assertNull(pref.selected())
        pref.setOpen(false); pref.setSelected("旅行")
        val again = HomeTagBarPreference(prefs)
        assertFalse(again.isOpen())
        assertEquals("旅行", again.selected())
        again.setSelected(null)
        assertNull(HomeTagBarPreference(prefs).selected())
    }
}
