package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import androidx.compose.ui.graphics.toArgb
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/** 1.6.3 网格 / 表格 / 动态: table sorting, 字数, 「（已编辑）」, feed dates and the 署名 fallback. */
class LetterLayoutsTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private fun at(y: Int, m: Int, d: Int, h: Int = 12) = LocalDateTime.of(y, m, d, h, 0).atZone(zone).toInstant().toEpochMilli()

    private val notes = listOf(
        Note(id = 1, title = "月下独酌", body = "花间一壶酒", mood = "sad", createdAt = 300, updatedAt = 300),
        Note(id = 2, title = "Autumn", body = "one two three four five", mood = "", createdAt = 100, updatedAt = 100),
        Note(id = 3, title = "", body = "无题", mood = "happy", createdAt = 200, updatedAt = 200),
        Note(id = 4, title = "apple", body = "", mood = "calm", createdAt = 400, updatedAt = 400),
    )

    private fun ids(list: List<Note>) = list.map { it.id }

    @Test
    fun dateSortsBothWays() {
        assertEquals(listOf(2L, 3L, 1L, 4L), ids(sortLetterRows(notes, LetterTableColumn.DATE, ascending = true)))
        assertEquals(listOf(4L, 1L, 3L, 2L), ids(sortLetterRows(notes, LetterTableColumn.DATE, ascending = false)))
    }

    @Test
    fun titleSortIsCaseInsensitiveAndKeepsUntitledLast() {
        val asc = ids(sortLetterRows(notes, LetterTableColumn.TITLE, ascending = true, locale = Locale.ENGLISH))
        assertEquals(listOf(4L, 2L), asc.take(2)) // apple before Autumn regardless of case
        assertEquals(3L, asc.last())
        val desc = ids(sortLetterRows(notes, LetterTableColumn.TITLE, ascending = false, locale = Locale.ENGLISH))
        assertEquals(3L, desc.last())
        assertEquals(asc.dropLast(1).reversed(), desc.dropLast(1))
    }

    @Test
    fun moodSortsInPickerOrderAndNoMoodLast() {
        assertEquals(listOf(3L, 4L, 1L, 2L), ids(sortLetterRows(notes, LetterTableColumn.MOOD, ascending = true)))
        assertEquals(listOf(1L, 4L, 3L, 2L), ids(sortLetterRows(notes, LetterTableColumn.MOOD, ascending = false)))
    }

    @Test
    fun lengthSortsWithNewestFirstTieBreak() {
        val lengths = mapOf(1L to 5, 2L to 5, 3L to 2, 4L to 9)
        assertEquals(listOf(3L, 1L, 2L, 4L), ids(sortLetterRows(notes, LetterTableColumn.LENGTH, true, lengthOf = { lengths.getValue(it.id) })))
        assertEquals(listOf(4L, 1L, 2L, 3L), ids(sortLetterRows(notes, LetterTableColumn.LENGTH, false, lengthOf = { lengths.getValue(it.id) })))
    }

    @Test
    fun headerTapFlipsTheSameColumnAndStartsNewColumnsSensibly() {
        assertEquals(LetterTableColumn.DATE to false, nextTableSort(null, false, LetterTableColumn.DATE))
        assertEquals(LetterTableColumn.DATE to true, nextTableSort(LetterTableColumn.DATE, false, LetterTableColumn.DATE))
        assertEquals(LetterTableColumn.TITLE to true, nextTableSort(LetterTableColumn.DATE, true, LetterTableColumn.TITLE))
        assertEquals(LetterTableColumn.LENGTH to false, nextTableSort(LetterTableColumn.TITLE, true, LetterTableColumn.LENGTH))
    }

    @Test
    fun letterLengthCountsCjkCharactersAndLatinWords() {
        assertEquals(5, letterLength("花间一壶酒。"))
        assertEquals(3, letterLength("Don't stop now!"))
        assertEquals(4, letterLength("我爱 Kotlin 2026"))
        assertEquals(5, letterLength("こんにちは"))
        assertEquals(2, letterLength("안녕"))
        assertEquals(0, letterLength("  \n…😊 "))
        assertEquals(4, noteLength(Note(title = "月下独酌", body = "花间 一壶")))
    }

    @Test
    fun editedOnlyWhenChangedClearlyAfterWriting() {
        assertFalse(isMeaningfullyEdited(Note(createdAt = 1_000, updatedAt = 1_000)))
        assertFalse(isMeaningfullyEdited(Note(createdAt = 1_000, updatedAt = 1_000 + 30_000))) // autosave while writing
        assertFalse(isMeaningfullyEdited(Note(createdAt = 1_000, updatedAt = 1_000 + EDITED_THRESHOLD_MS - 1)))
        assertTrue(isMeaningfullyEdited(Note(createdAt = 1_000, updatedAt = 1_000 + EDITED_THRESHOLD_MS)))
        assertTrue(isMeaningfullyEdited(Note(createdAt = 1_000, updatedAt = 1_000 + 86_400_000)))
        assertFalse(isMeaningfullyEdited(Note(createdAt = 5_000_000, updatedAt = 1_000))) // clock went backwards
    }

    @Test
    fun feedDateShowsMonthDayThisYearAndFullDateOtherwise() {
        val now = at(2026, 12, 2)
        assertEquals("8月23日", feedDateLabel(at(2026, 8, 23), now, Locale.SIMPLIFIED_CHINESE, zone))
        assertEquals("Aug 23", feedDateLabel(at(2026, 8, 23), now, Locale.ENGLISH, zone))
        assertEquals("8월 23일", feedDateLabel(at(2026, 8, 23), now, Locale.KOREAN, zone))
        assertEquals("2025年8月23日", feedDateLabel(at(2025, 8, 23), now, Locale.SIMPLIFIED_CHINESE, zone))
        assertEquals("Aug 23, 2025", feedDateLabel(at(2025, 8, 23), now, Locale.ENGLISH, zone))
    }

    @Test
    fun authorFallsBackToTheLocalisedDefaultAndAvatarTakesTheFirstCharacter() {
        assertEquals("我", displayAuthor("", "我"))
        assertEquals("我", displayAuthor("   ", "我"))
        assertEquals("慕瑾", displayAuthor(" 慕瑾 ", "我"))
        assertEquals("慕", avatarInitial("慕瑾"))
        assertEquals("M", avatarInitial("me"))
        assertEquals("😊", avatarInitial("😊abc"))
        assertEquals("𠀀", avatarInitial("𠀀字")) // a supplementary-plane Han character stays whole
        assertEquals("", avatarInitial("  "))
    }

    @Test
    fun previewKeepsLineBreaksButDropsBlankLines() {
        assertEquals("长安回望绣成堆，\n山顶千门次第开。", previewBody("长安回望绣成堆，\n\n\n山顶千门次第开。  \n"))
        // 1.7.2: a media-only letter has no preview text (no 〔媒体:…〕 placeholder on its card).
        assertEquals("", previewBody(com.zilo1002.cangxia.data.InlineMediaAnchors.token("photo", "cec8b4bcc818")))
        assertEquals("看", previewBody("看" + com.zilo1002.cangxia.data.InlineMediaAnchors.token("video", "08e67dcdf080")))
    }

    @Test
    fun momentsGridSupportsFourAndNineAndShowsExactOverflow() {
        assertEquals(MomentsGridPlan(2, 4, 0), momentsGridPlan(4, 4))
        assertEquals(MomentsGridPlan(2, 4, 1), momentsGridPlan(5, 4))
        assertEquals(MomentsGridPlan(3, 9, 0), momentsGridPlan(9, 9))
        assertEquals(MomentsGridPlan(3, 9, 1), momentsGridPlan(10, 9))
        assertEquals(MomentsGridPlan(3, 0, 0), momentsGridPlan(0, 9))
        assertEquals(9, normalizeMomentsGridSlots(7))
        // Videos stay visible in their own player row and never count as photos or inflate +N.
        assertEquals(MomentsGridPlan(2, 3, 0), momentsImageGridPlan(listOf("photo", "video", "gif", "drawing", "video"), 4))
        assertEquals(MomentsGridPlan(3, 9, 1), momentsImageGridPlan((1..10).flatMap { listOf("photo", "video") }, 9))
    }

    @Test
    fun momentsImageViewerIndexKeepsImageOrderAndLeavesVideosToPlayer() {
        val kinds = listOf("photo", "video", "gif", "drawing", "photo")
        assertEquals(0, momentsImageIndex(kinds, 0))
        assertEquals(null, momentsImageIndex(kinds, 1))
        assertEquals(1, momentsImageIndex(kinds, 2))
        assertEquals(2, momentsImageIndex(kinds, 3))
        assertEquals(3, momentsImageIndex(kinds, 4))
    }

    @Test
    fun appLockSettingLabelStaysGreenAcrossThemesNotTheRemovalWarningColor() {
        val expectedGreen = 0xFF4A6833.toInt()
        val palettes = listOf(
            com.zilo1002.cangxia.ui.theme.CangxiaPalettes.options.first { it.key == "matcha" },
            com.zilo1002.cangxia.ui.theme.CangxiaPalettes.options.first(),
            com.zilo1002.cangxia.ui.theme.CangxiaPalettes.options.first { it.key == "cat_day" },
        )
        palettes.forEach { assertEquals(expectedGreen, appLockSettingsTitleColor(it).toArgb()) }
    }

    @Test
    fun onlyListTypeLayoutsAreRemembered() {
        assertEquals(listOf("list", "grid", "table", "feed", "waterfall", "cards"), PersistedLayoutModes)
        assertFalse(HomeViewMode.DRAW in PersistedLayoutModes)
        assertFalse(HomeViewMode.PILE in PersistedLayoutModes)
        assertFalse(HomeViewMode.MEDIA in PersistedLayoutModes)
    }

    @Test
    fun ninePhotoTilesAlwaysFitThreePerRow() {
        val w = 260f
        val tile = momentsTileSizeDp(w, 3, 6f, 96f)
        assertTrue(tile * 3 + 6f * 2 <= w + 0.01f)
        assertEquals(96f, momentsTileSizeDp(400f, 3, 6f, 96f), 0.001f)
    }
}
