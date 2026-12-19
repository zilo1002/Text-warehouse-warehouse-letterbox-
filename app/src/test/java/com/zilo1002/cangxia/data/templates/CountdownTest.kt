package com.zilo1002.cangxia.data.templates

import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.ui.templates.TemplateCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDateTime

/** 2.3.0 倒数纪念日: reading the fields in any language, the next moment, the reminder time and the time left. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CountdownTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val t by lazy { TemplateCatalog.get(context, COUNTDOWN_TEMPLATE)!! }
    private fun at(s: String) = LocalDateTime.parse(s)

    @Test fun readsValuesInEveryLanguage() {
        assertEquals(at("2027-05-20T13:14"), Countdown.parseTarget("2027-05-20 13:14"))
        assertEquals(at("2027-05-20T09:05"), Countdown.parseTarget("2027.5.20 9:05"))
        assertEquals(at("2027-05-20T13:14"), Countdown.parseTarget("2027\u5e745\u670820\u65e5 13\uff1a14"))
        assertEquals(at("2027-05-20T00:00"), Countdown.parseTarget("2027/05/20"))
        assertNull(Countdown.parseTarget("2027-02-30 10:00"))
        assertNull(Countdown.parseTarget("soon"))
        for (v in listOf("\u6bcf\u5e74", "\u6bce\u5e74", "\ub9e4\ub144", "Every year")) assertEquals(v, Countdown.Repeat.YEARLY, Countdown.parseRepeat(v))
        for (v in listOf("\u6bcf\u6708", "\u6bce\u6708", "\ub9e4\uc6d4", "Every month")) assertEquals(v, Countdown.Repeat.MONTHLY, Countdown.parseRepeat(v))
        for (v in listOf("\u4e0d\u91cd\u590d", "\u7e70\u308a\u8fd4\u3055\u306a\u3044", "\ubc18\ubcf5 \uc548 \ud568", "Does not repeat", "")) assertEquals(v, Countdown.Repeat.NONE, Countdown.parseRepeat(v))
        assertEquals(0L, Countdown.parseRemind("\u51c6\u65f6"))
        assertEquals(5L, Countdown.parseRemind("\u63d0\u524d5\u5206\u949f"))
        assertEquals(5L, Countdown.parseRemind("5\ubd84 \uc804"))
        assertEquals(60L, Countdown.parseRemind("\u63d0\u524d1\u5c0f\u65f6"))
        assertEquals(60L, Countdown.parseRemind("1\u6642\u9593\u524d"))
        assertEquals(60L, Countdown.parseRemind("1 hour before"))
        assertEquals(1440L, Countdown.parseRemind("\u63d0\u524d1\u5929"))
        assertEquals(1440L, Countdown.parseRemind("1\u65e5\u524d"))
        assertEquals(1440L, Countdown.parseRemind("1\uc77c \uc804"))
        assertTrue(Countdown.parseCalendar("\u662f"))
        assertTrue(Countdown.parseCalendar("Yes"))
        assertFalse(Countdown.parseCalendar("\u5426"))
        assertFalse(Countdown.parseCalendar("\u3044\u3044\u3048"))
        assertFalse(Countdown.parseCalendar("\uc544\ub2c8\uc694"))
        assertFalse(Countdown.parseCalendar(""))
    }

    @Test fun sampleAndFieldWriting() {
        val spec = Countdown.spec(t, t.sample("zh").body)
        assertEquals(at("2027-05-20T13:14"), spec.target)
        assertEquals(Countdown.Repeat.YEARLY, spec.repeat)
        assertEquals(1440L, spec.remindMinutes)
        assertFalse(spec.calendar)
        val skeleton = t.skeleton("zh")
        val withTime = Countdown.withField(t, skeleton, "target", "2028-01-01 08:00", "zh")
        assertEquals(at("2028-01-01T08:00"), Countdown.spec(t, withTime).target)
        // A line written in English is rewritten in place; the note text is kept.
        val en = "Date & time: 2027-01-01 10:00\nRemind: On time\nHello"
        val changed = Countdown.withField(t, en, "target", "2027-02-02 11:11", "zh")
        assertEquals("Date & time: 2027-02-02 11:11\nRemind: On time\nHello", changed)
        // A missing field is added after the last field line, not after the text.
        val added = Countdown.withField(t, en, "repeat", "\u6bcf\u5e74", "zh")
        assertEquals(listOf("Date & time: 2027-01-01 10:00", "Remind: On time", "\u91cd\u590d\uff1a\u6bcf\u5e74", "Hello"), added.lines())
    }

    @Test fun monthlyDatesDropTheYear() {
        val t = at("2027-05-20T13:14")
        // 2.4.0: a monthly date is shown without its year; other repeats keep the full stored form.
        assertEquals("05-20 13:14", Countdown.formatTarget(t, Countdown.Repeat.MONTHLY))
        assertEquals("2027-05-20 13:14", Countdown.formatTarget(t, Countdown.Repeat.YEARLY))
        assertEquals("2027-05-20 13:14", Countdown.formatTarget(t))
        assertEquals("2027-05-20 13:14", Countdown.formatTarget(t, Countdown.Repeat.NONE))
        // Yearless values read back (leap placeholder year 2024, so 29 February stays valid).
        assertEquals(at("2024-05-20T13:14"), Countdown.parseTarget("05-20 13:14"))
        assertEquals(at("2024-02-29T00:00"), Countdown.parseTarget("02-29"))
        assertEquals(at("2024-05-20T13:14"), Countdown.parseTarget("5\u670820\u65e5 13\uff1a14"))
        assertNull(Countdown.parseTarget("02-30 10:00"))
        assertNull(Countdown.parseTarget("13-01 10:00"))
        // A yearless monthly target still rolls to the next month's moment.
        val spec = Countdown.Spec(Countdown.parseTarget("05-20 13:14"), Countdown.Repeat.MONTHLY)
        assertEquals(at("2026-12-20T13:14"), Countdown.nextOccurrence(spec, at("2026-12-17T20:00")))
    }

    @Test fun nextMomentReminderAndTimeLeft() {
        val now = at("2026-12-17T20:00")
        val once = Countdown.Spec(at("2026-12-18T21:30"), remindMinutes = 60)
        assertEquals(at("2026-12-18T20:30"), Countdown.reminderAt(once, now))
        assertEquals(Countdown.Left(false, 1, 1, 30), Countdown.left(once, now))
        // Reminder time already passed for a one-off: none; for a yearly one, next year's.
        val soon = Countdown.Spec(at("2026-12-17T20:30"), remindMinutes = 1440)
        assertNull(Countdown.reminderAt(soon, now))
        val yearly = soon.copy(repeat = Countdown.Repeat.YEARLY)
        assertEquals(at("2027-12-16T20:30"), Countdown.reminderAt(yearly, now))
        // Passed one-off: days since.
        val past = Countdown.Spec(at("2026-12-01T08:00"))
        assertEquals(Countdown.Left(true, 16, 0, 0), Countdown.left(past, now))
        assertNull(Countdown.reminderAt(past, now))
        // Yearly from long ago, and 29 February.
        assertEquals(at("2027-05-20T13:14"), Countdown.nextOccurrence(Countdown.Spec(at("2001-05-20T13:14"), Countdown.Repeat.YEARLY), now))
        assertEquals(at("2027-02-28T09:00"), Countdown.nextOccurrence(Countdown.Spec(at("2024-02-29T09:00"), Countdown.Repeat.YEARLY), now))
        // Monthly keeps the day (31st → end of shorter months).
        assertEquals(at("2026-12-31T09:00"), Countdown.nextOccurrence(Countdown.Spec(at("2026-01-31T09:00"), Countdown.Repeat.MONTHLY), now))
        assertEquals(at("2026-12-17T20:00"), Countdown.nextOccurrence(Countdown.Spec(at("2026-12-17T20:00")), now))
        assertTrue(Countdown.left(Countdown.Spec(at("2026-12-17T20:00")), now)!!.isNow)
    }
}
