package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

/** 2.5.1.2: festival / solar-term names beside the timeline date header. */
class FestivalCalendarTest {
    private fun on(year: Int, month: Int, day: Int): Festival? =
        FestivalCalendar.festivalOn(LocalDate.of(year, month, day))

    @Test
    fun solarTermsFollowTheirMonthDayIntervals() {
        assertEquals(Festival.GUYU, on(2026, 4, 20))
        assertEquals(Festival.QINGMING, on(2026, 4, 19))
        assertEquals(Festival.XIAOHAN, on(2026, 1, 5))
        assertEquals(Festival.DONGZHI, on(2026, 1, 3))
        assertEquals(Festival.DONGZHI, on(2026, 12, 21))
        assertEquals(Festival.DAXUE, on(2026, 12, 20))
        assertEquals(Festival.LICHUN, on(2026, 2, 4))
        assertEquals(Festival.XIAZHI, on(2026, 6, 21))
    }

    @Test
    fun lunarFestivalsUseTheVerified1900To2099Table() {
        assertEquals(Festival.CHUNJIE, on(2024, 2, 10))
        assertEquals(Festival.YUANXIAO, on(2024, 2, 24))
        assertEquals(Festival.DUANWU, on(2024, 6, 10))
        assertEquals(Festival.QIXI, on(2024, 8, 10))
        assertEquals(Festival.ZHONGQIU, on(2024, 9, 17))
        assertEquals(Festival.CHONGYANG, on(2024, 10, 11))
        assertEquals(Festival.CHUNJIE, on(2025, 1, 29))
        assertEquals(Festival.CHUNJIE, on(2023, 1, 22))
    }

    @Test
    fun fixedGregorianFestivalsBeatTheSolarTerm() {
        assertEquals(Festival.YUANDAN, on(2026, 1, 1))
        assertEquals(Festival.GUOQINGJIE, on(2026, 10, 1))
        assertEquals(Festival.SHENGDANJIE, on(2026, 12, 25))
        assertEquals(Festival.LAODONGJIE, on(2026, 5, 1))
    }

    @Test
    fun lunarBeatsSolarTermAndTableEdgesFallBackToSolarTerms() {
        // 2024-02-10 is also inside 立春's interval (from Feb 4); the lunar name wins.
        assertEquals(Festival.CHUNJIE, on(2024, 2, 10))
        // Outside 1900-2099 no lunar name is guessed: the solar term still names the day.
        assertNotEquals(Festival.CHUNJIE, on(1899, 2, 10))
        assertEquals(Festival.LICHUN, on(1899, 2, 10))
        assertNotNull(on(2100, 2, 10))
    }

    @Test
    fun everyDayOfTheYearHasExactlyOneName() {
        var day = LocalDate.of(2026, 1, 1)
        repeat(365) {
            assertNotNull("$day", FestivalCalendar.festivalOn(day))
            day = day.plusDays(1)
        }
    }
}
