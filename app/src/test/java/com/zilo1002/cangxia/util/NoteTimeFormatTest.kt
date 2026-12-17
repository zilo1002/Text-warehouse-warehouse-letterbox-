package com.zilo1002.cangxia.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/** 2.3.0 时间显示: the date shapes and the 12-hour clock chosen in 主题. */
class NoteTimeFormatTest {
    private val ms = LocalDateTime.of(2000, 10, 10, 11, 20).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private val pm = LocalDateTime.of(2000, 10, 10, 23, 5).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test fun shapes() {
        val zh = Locale.SIMPLIFIED_CHINESE
        val f = NoteTimeFormat
        assertEquals("2000\u5e7410\u670810\u65e5 11:20", f.dateTime(ms, zh, NoteDateStyle.AUTO, false))
        assertEquals("2000.10.10 11:20", f.dateTime(ms, zh, NoteDateStyle.DOT, false))
        assertEquals("2000\u5e7410\u670810\u65e5 11:20", f.dateTime(ms, zh, NoteDateStyle.CJK, false))
        assertEquals("2000/10/10 11:20", f.dateTime(ms, zh, NoteDateStyle.SLASH, false))
        assertEquals("2000.10.10 \u4e0a\u5348 11:20", f.dateTime(ms, zh, NoteDateStyle.DOT, true))
        assertEquals("2000/10/10 \u4e0b\u5348 11:05", f.dateTime(pm, zh, NoteDateStyle.SLASH, true))
        assertEquals("2000.10.10 11:05 PM", f.dateTime(pm, Locale.ENGLISH, NoteDateStyle.DOT, true))
        assertEquals("2000.10.10", f.date(ms, zh, NoteDateStyle.DOT))
        assertEquals("Oct 10, 2000", f.date(ms, Locale.ENGLISH, NoteDateStyle.AUTO))
    }

    @Test fun defaultsKeepTheOldShapes() {
        assertEquals(NoteDateStyle.AUTO, NoteDateStyle.of(null))
        assertEquals(NoteDateStyle.SLASH, NoteDateStyle.of("slash"))
        assertEquals("Oct 10, 2000 11:20", NoteTimeFormat.dateTime(ms, Locale.ENGLISH, NoteDateStyle.AUTO, false))
    }
}
