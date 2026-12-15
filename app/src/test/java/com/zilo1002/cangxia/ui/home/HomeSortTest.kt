package com.zilo1002.cangxia.ui.home

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.Note
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 2.2.4 排序: every order of the 排序 popup, with the tag filter, pinned letters and what is remembered. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeSortTest {
    private fun note(id: Long, title: String, created: Long, updated: Long, tags: String = "", body: String = "b", pinned: Long = 0) =
        Note(id = id, title = title, body = body, createdAt = created, updatedAt = updated, tags = tags, pinnedAt = pinned)

    private val notes = listOf(
        note(1, "banana", created = 10, updated = 50, tags = "fruit"),
        note(2, "Apple", created = 30, updated = 30, tags = "fruit,red"),
        note(3, "cherry", created = 20, updated = 60),
        note(4, "", created = 40, updated = 40, tags = "book", body = ""),
    )

    private fun ids(sort: HomeSort) = HomeSorting.sort(notes, sort, Locale.ENGLISH).map { it.id }

    @Test
    fun timeOrders() {
        assertEquals(listOf(4L, 2L, 3L, 1L), ids(HomeSort.CREATED_DESC))
        assertEquals(listOf(1L, 3L, 2L, 4L), ids(HomeSort.CREATED_ASC))
        assertEquals(listOf(3L, 1L, 4L, 2L), ids(HomeSort.MODIFIED_DESC))
        assertEquals(listOf(2L, 4L, 1L, 3L), ids(HomeSort.MODIFIED_ASC))
    }

    @Test
    fun nameOrdersIgnoreCaseAndPutNamelessLettersLast() {
        assertEquals(listOf(2L, 1L, 3L, 4L), ids(HomeSort.NAME_ASC))
        assertEquals(listOf(3L, 1L, 2L, 4L), ids(HomeSort.NAME_DESC))
        // A letter without a title is named by its first line.
        val untitled = note(5, "", created = 1, updated = 1, body = "\n  aardvark notes\nmore")
        assertEquals(5L, HomeSorting.sort(notes + untitled, HomeSort.NAME_ASC, Locale.ENGLISH).first().id)
    }

    @Test
    fun chineseNamesSortByPinyin() {
        val zh = listOf(note(1, "中秋", 1, 1), note(2, "阿里山", 2, 2), note(3, "猫", 3, 3), note(4, "北京", 4, 4))
        assertEquals(listOf(2L, 4L, 3L, 1L), HomeSorting.sort(zh, HomeSort.NAME_ASC, Locale.SIMPLIFIED_CHINESE).map { it.id })
    }

    @Test
    fun tagOrderGroupsByTagAndPutsUntaggedLast() {
        // book (4), then fruit (2 newer than 1), then the untagged one.
        assertEquals(listOf(4L, 2L, 1L, 3L), ids(HomeSort.TAG))
    }

    @Test
    fun sortWorksWithTheTagFilterAndKeepsPinnedFirst() {
        val pinned = notes.map { if (it.id == 1L) it.copy(pinnedAt = 99) else it }
        assertEquals(listOf(1L, 2L), filterHomeNotes(pinned, "", "fruit", HomeSort.NAME_ASC, Locale.ENGLISH).map { it.id })
        assertEquals(listOf(1L, 3L, 4L, 2L), filterHomeNotes(pinned, "", null, HomeSort.MODIFIED_DESC, Locale.ENGLISH).map { it.id })
    }

    @Test
    fun viewingDoesNotMoveALetterOnlyAnEditDoes() {
        // Opening a letter reads it and changes nothing, so the same list sorts the same way.
        val before = ids(HomeSort.MODIFIED_DESC)
        assertEquals(before, HomeSorting.sort(notes.map { it.copy() }, HomeSort.MODIFIED_DESC, Locale.ENGLISH).map { it.id })
        // An edit (a newer 最后修改时间) brings it to the top of that order, and leaves 创建时间 alone.
        val edited = notes.map { if (it.id == 2L) it.copy(updatedAt = 100) else it }
        assertEquals(2L, HomeSorting.sort(edited, HomeSort.MODIFIED_DESC, Locale.ENGLISH).first().id)
        assertEquals(ids(HomeSort.CREATED_DESC), HomeSorting.sort(edited, HomeSort.CREATED_DESC, Locale.ENGLISH).map { it.id })
    }

    @Test
    fun theChoiceIsRemembered() {
        val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("sort-test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val pref = HomeSortPreference(prefs)
        assertEquals(HomeSort.CREATED_DESC, pref.get())
        pref.set(HomeSort.NAME_DESC)
        assertEquals(HomeSort.NAME_DESC, HomeSortPreference(prefs).get())
        assertEquals(HomeSort.DEFAULT, HomeSort.fromKey("nonsense"))
        assertEquals(7, HomeSort.entries.size)
        assertEquals(3, HomeSort.entries.count { !it.time })
    }
}
