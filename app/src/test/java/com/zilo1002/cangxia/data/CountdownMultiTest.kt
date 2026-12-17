package com.zilo1002.cangxia.data

import android.app.AlarmManager
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.templates.COUNTDOWN_TEMPLATE
import com.zilo1002.cangxia.data.templates.Countdown
import com.zilo1002.cangxia.data.templates.TemplateDoc
import com.zilo1002.cangxia.ui.templates.TemplateCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.time.LocalDateTime

/** 2.3.1 倒数纪念日: several dates per letter, several letters — every date its own alarm, none cancelling another. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CountdownMultiTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val t by lazy { TemplateCatalog.get(context, COUNTDOWN_TEMPLATE)!! }
    private fun at(s: String) = LocalDateTime.parse(s)
    private val now = at("2026-12-17T20:00")

    private fun body(vararg more: String) = (listOf("\u76ee\u6807\u65f6\u95f4\uff1a2027-05-20 13:14", "\u91cd\u590d\uff1a\u6bcf\u5e74", "\u63d0\u9192\uff1a\u63d0\u524d1\u5929") +
        more.map { "\u7eaa\u5ff5\u65e5\uff1a$it" } + listOf("\u5199\u7ed9\u81ea\u5df1\u7684\u8bdd")).joinToString("\n")

    @Test fun extraDatesAreReadAndNeverShownAsText() {
        val b = body("\u751f\u65e5\uff5c2027-01-02 09:00\uff5c\u6bcf\u5e74\uff5c\u51c6\u65f6\uff5c\u5426", "Trip | 2027-03-04 18:30 | Does not repeat | 1 hour before | Yes")
        val entries = Countdown.entries(t, "\u5468\u5e74", b)
        assertEquals(3, entries.size)
        assertEquals(listOf(0, 1, 2), entries.map { it.index })
        assertEquals("\u751f\u65e5", entries[1].name)
        assertEquals(at("2027-01-02T09:00"), entries[1].spec.target)
        assertEquals(Countdown.Repeat.YEARLY, entries[1].spec.repeat)
        assertEquals(0L, entries[1].spec.remindMinutes)
        assertEquals("Trip", entries[2].name)
        assertEquals(60L, entries[2].spec.remindMinutes)
        assertTrue(entries[2].spec.calendar)
        val doc = TemplateDoc.parse(t, "", b, emptyList(), 0L)
        assertEquals(listOf("\u5199\u7ed9\u81ea\u5df1\u7684\u8bdd"), doc.lines)
        // The old single-date letter still works exactly as before.
        assertEquals(Countdown.spec(t, b).target, entries[0].spec.target)
        assertEquals(1, Countdown.entries(t, "x", body()).size)
    }

    @Test fun writingExtraDatesRoundTrips() {
        val line = Countdown.formatMore("A\uff5cB", at("2027-07-07T07:07"), "\u6bcf\u6708", "\u63d0\u524d5\u5206\u949f", "\u662f")
        val b = Countdown.withMore(t, body(), listOf(line, Countdown.formatMore("", at("2028-01-01T00:00"), "\u4e0d\u91cd\u590d", "\u51c6\u65f6", "\u5426")), "zh")
        val e = Countdown.entries(t, "", b)
        assertEquals(3, e.size)
        assertEquals("A B", e[1].name)
        assertEquals(Countdown.Repeat.MONTHLY, e[1].spec.repeat)
        assertEquals(5L, e[1].spec.remindMinutes)
        assertTrue(e[1].spec.calendar)
        assertEquals(at("2028-01-01T00:00"), e[2].spec.target)
        // The extra lines sit after the fields, before the writer's text; removing them leaves the letter as it was.
        assertEquals("\u5199\u7ed9\u81ea\u5df1\u7684\u8bdd", b.lines().last())
        assertEquals(body(), Countdown.withMore(t, b, emptyList(), "zh"))
    }

    @Test fun theCardShowsTheNearestComingDate() {
        val e = Countdown.entries(t, "main", body("soon\uff5c2026-12-20 10:00\uff5c\u4e0d\u91cd\u590d\uff5c\u51c6\u65f6", "past\uff5c2026-01-01 10:00\uff5c\u4e0d\u91cd\u590d\uff5c\u51c6\u65f6"))
        assertEquals("soon", Countdown.nearest(e, now)?.name)
        val allPast = Countdown.entries(t, "", "\u7eaa\u5ff5\u65e5\uff1aa\uff5c2026-01-01 10:00\n\u7eaa\u5ff5\u65e5\uff1ab\uff5c2026-06-01 10:00")
        assertEquals("b", Countdown.nearest(allPast.filter { it.spec.target != null }, now)?.name)
    }

    @Test fun everyLetterAndDateHasItsOwnAlarmId() {
        val codes = HashSet<Int>()
        for (id in listOf(1L, 2L, 31L, 32L, 33L, 1000L, 67_108_862L)) for (i in 0 until Countdown.MAX_ENTRIES) assertTrue("$id/$i", codes.add(Countdown.requestCode(id, i)))
    }

    @Test fun planGivesOneAlarmPerDateAndStaleOnlyDropsWhatIsGone() {
        val a = Countdown.entries(t, "a", body("x\uff5c2027-01-02 09:00\uff5c\u4e0d\u91cd\u590d\uff5c\u51c6\u65f6", "y\uff5c2027-02-02 09:00\uff5c\u4e0d\u91cd\u590d\uff5c\u51c6\u65f6"))
        val b = Countdown.entries(t, "b", body())
        val plan = CountdownReminders.plan(listOf(7L to a, 8L to b), now)
        assertEquals(4, plan.size)
        assertEquals(4, plan.map { it.requestCode }.toSet().size)
        val keys = plan.map { it.key }.toSet()
        // Removing one date of letter 7 cancels only that date; letter 8 and 7's other dates stay.
        val after = CountdownReminders.plan(listOf(7L to a.take(2), 8L to b), now).map { it.key }.toSet()
        assertEquals(setOf("7:2"), CountdownReminders.stale(keys, after))
        // 2.3.0 bare ids are cancelled once.
        assertEquals(setOf("9"), CountdownReminders.stale(setOf("9", "8:0"), after))
    }

    @Test fun schedulingSeveralLettersSetsAllTheirAlarms() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val am = context.getSystemService(AlarmManager::class.java)
        val shadow = shadowOf(am)
        val n1 = Note(id = 41, title = "one", body = body("x\uff5c2027-01-02 09:00\uff5c\u6bcf\u5e74\uff5c\u51c6\u65f6"), templateId = COUNTDOWN_TEMPLATE)
        val n2 = Note(id = 42, title = "two", body = body(), templateId = COUNTDOWN_TEMPLATE)
        CountdownReminders.applySchedule(context, t, listOf(n1, n2), now)
        assertEquals(3, shadow.scheduledAlarms.size)
        // Saving letter 2 again (rescheduling) keeps letter 1's alarms.
        CountdownReminders.applySchedule(context, t, listOf(n1, n2.copy(body = body("z\uff5c2027-04-04 09:00"))), now)
        assertEquals(4, shadow.scheduledAlarms.size)
        // Deleting letter 1 leaves letter 2's two alarms.
        CountdownReminders.applySchedule(context, t, listOf(n2.copy(body = body("z\uff5c2027-04-04 09:00"))), now)
        assertEquals(2, shadow.scheduledAlarms.size)
        assertFalse(shadow.scheduledAlarms.isEmpty())
    }
}
