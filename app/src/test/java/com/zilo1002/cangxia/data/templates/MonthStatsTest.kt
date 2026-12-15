package com.zilo1002.cangxia.data.templates

import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 2.2.0 月度回顾: the monthly numbers and the daily mood dots come from the letters themselves. */
class MonthStatsTest {
    private val zone: ZoneId = ZoneOffset.UTC
    private fun at(day: Int, hour: Int, minute: Int = 0, month: Int = 11) =
        LocalDateTime.of(2026, month, day, hour, minute).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun wordsCountEachCjkCharacterAndEachLatinWord() {
        assertEquals(6, letterWordCount("你好 world, it's fine 123"))
        assertEquals(0, letterWordCount(""))
        assertEquals(3, letterWordCount("○ 猫粮\n◉ a"))
    }

    @Test
    fun theMostFrequentMoodWinsAndATieGoesToTheLatest() {
        assertEquals("calm", MonthStats.mostFrequent(listOf("happy", "calm", "calm")))
        assertEquals("sad", MonthStats.mostFrequent(listOf("happy", "sad")))
        assertNull(MonthStats.mostFrequent(emptyList()))
    }

    @Test
    fun aMonthIsCountedFromItsOwnLettersOnly() {
        val letters = listOf(
            MonthLetter(at(1, 9), "早安", "今天天气很好", "happy", 2),
            MonthLetter(at(1, 21), "", "又是平静的一天", "calm", 0),
            MonthLetter(at(1, 22), "", "继续平静", "calm", 1),
            MonthLetter(at(3, 2, 17), "给十年后的自己", "这是一封很长很长很长的信", "sad", 3),
            MonthLetter(at(30, 23, 50), "", "no mood here", "", 0),
            MonthLetter(at(2, 10, month = 12), "下个月", "不算", "happy", 5),
        )
        val st = MonthStats.of(YearMonth.of(2026, 11), letters, zone)
        assertEquals(5, st.letters)
        assertEquals(6 + 7 + 4 + 12 + 3, st.words)
        assertEquals(6, st.pictures)
        assertEquals(30, st.dayMoods.size)
        assertEquals("calm", st.dayMoods[0])
        assertNull(st.dayMoods[1])
        assertEquals("sad", st.dayMoods[2])
        assertNull("a day whose letter has no mood has no dot colour", st.dayMoods[29])
        assertEquals("calm", st.topMood)
        assertEquals("给十年后的自己", st.longestTitle)
        assertEquals(12, st.longestWords)
        assertEquals("02:17 counts as later than 23:50", 2 * 60 + 17, st.latestMinute)
    }

    @Test
    fun anEmptyMonthHasNoNumbers() {
        val st = MonthStats.of(YearMonth.of(2026, 2), emptyList(), zone)
        assertEquals(0, st.letters); assertEquals(0, st.words); assertEquals(28, st.dayMoods.size)
        assertEquals("", st.topMood); assertNull(st.latestMinute); assertEquals(0, st.longestWords)
    }

    @Test
    fun theReviewedMonthComesFromTheFieldOrTheLetterDate() {
        val written = at(5, 12, month = 12)
        assertEquals(YearMonth.of(2026, 12), MonthStats.resolveMonth("", written, zone))
        assertEquals(YearMonth.of(2026, 11), MonthStats.resolveMonth("2026-11", written, zone))
        assertEquals(YearMonth.of(2025, 3), MonthStats.resolveMonth("2025年3月", written, zone))
        assertEquals(YearMonth.of(2026, 11), MonthStats.resolveMonth("11月", written, zone))
        assertEquals(YearMonth.of(2026, 11), MonthStats.resolveMonth("November", written, zone))
        assertEquals(YearMonth.of(2026, 12), MonthStats.resolveMonth("not a month", written, zone))
    }

    @Test
    fun moodsFallIntoColourFamilies() {
        assertEquals(MoodTone.CALM, MoodTone.of("calm"))
        assertEquals(MoodTone.WARM, MoodTone.of("happy"))
        assertEquals(MoodTone.BLUE, MoodTone.of("sad"))
        assertEquals(MoodTone.STORM, MoodTone.of("angry"))
        assertEquals(MoodTone.NONE, MoodTone.of(""))
        assertEquals(MoodTone.NONE, MoodTone.of(null))
    }
}
