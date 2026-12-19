package com.zilo1002.cangxia.ui.home

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.Note
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 2.4.1 grouping: year/month/day/tag sections for the home list, and what is remembered. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeGroupTest {
    private fun note(id: Long, created: String, tags: String = "") =
        Note(id = id, title = "t$id", body = "b", createdAt = Instant.parse(created).toEpochMilli(), updatedAt = 0, tags = tags, pinnedAt = 0)

    private val utc = ZoneId.of("UTC")

    // Deliberately not newest-first: grouping must keep the incoming (sort) order inside a section.
    private val notes = listOf(
        note(2, "2025-01-15T12:00:00Z"),
        note(1, "2025-06-15T12:00:00Z"),
        note(4, "2026-02-01T12:00:00Z"),
        note(3, "2024-12-31T12:00:00Z"),
    )

    @Test
    fun datesGroupNewestPeriodFirstAndKeepTheIncomingOrder() {
        val byYear = homeGroups(notes, HomeGroup.YEAR, "Untagged", utc, Locale.ENGLISH)
        assertEquals(listOf("2026", "2025", "2024"), byYear.map { it.key })
        assertEquals(listOf(2L, 1L), byYear[1].notes.map { it.id })
        assertTrue(byYear.all { it.label.isNotBlank() })

        val byMonth = homeGroups(notes, HomeGroup.MONTH, "Untagged", utc, Locale.ENGLISH)
        assertEquals(listOf("2026-02", "2025-06", "2025-01", "2024-12"), byMonth.map { it.key })

        val byDay = homeGroups(notes, HomeGroup.DAY, "Untagged", utc, Locale.ENGLISH)
        assertEquals(listOf("2026-02-01", "2025-06-15", "2025-01-15", "2024-12-31"), byDay.map { it.key })
    }

    @Test
    fun tagsGroupByFirstTagAlphabeticallyWithUntaggedLast() {
        val tagged = listOf(
            note(1, "2025-01-01T12:00:00Z", tags = "fruit,red"),
            note(2, "2025-01-02T12:00:00Z", tags = "fruit"),
            note(3, "2025-01-03T12:00:00Z", tags = "book"),
            note(4, "2025-01-04T12:00:00Z"),
        )
        val groups = homeGroups(tagged, HomeGroup.TAG, "Untagged", utc, Locale.ENGLISH)
        assertEquals(listOf("#book", "#fruit", "Untagged"), groups.map { it.label })
        assertEquals(listOf(3L), groups[0].notes.map { it.id })
        assertEquals(listOf(1L, 2L), groups[1].notes.map { it.id })
        assertEquals(listOf(4L), groups[2].notes.map { it.id })
        assertEquals("tag:book", groups[0].key)
    }

    @Test
    fun noneGroupsNothingAndTheChoiceIsRemembered() {
        assertTrue(homeGroups(notes, HomeGroup.NONE, "Untagged", utc, Locale.ENGLISH).isEmpty())
        assertTrue(homeGroups(emptyList(), HomeGroup.YEAR, "Untagged", utc, Locale.ENGLISH).isEmpty())
        val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("group-test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val pref = HomeGroupPreference(prefs)
        assertEquals(HomeGroup.NONE, pref.get())
        pref.set(HomeGroup.YEAR)
        assertEquals(HomeGroup.YEAR, HomeGroupPreference(prefs).get())
        assertEquals(HomeGroup.NONE, HomeGroup.fromKey("nonsense"))
        assertEquals(HomeGroup.NONE, HomeGroup.fromKey(null))
    }
}
