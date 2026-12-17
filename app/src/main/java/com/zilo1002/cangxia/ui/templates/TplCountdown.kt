package com.zilo1002.cangxia.ui.templates

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.templates.COUNTDOWN_TEMPLATE
import com.zilo1002.cangxia.data.templates.Countdown
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

private const val W = 340f

/**
 * 2.3.0 倒数纪念日: the minute clock the live countdowns read. Snapshot state, so a countdown drawn on a template
 * canvas (read while drawing) or written on a home card redraws on its own when the minute turns.
 */
object TplClock {
    var now by mutableLongStateOf(System.currentTimeMillis())

    fun nowLocal(): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), ZoneId.systemDefault())

    /** Ticks [now] at every minute while the app's UI is showing (one coroutine for the whole app). */
    @Composable
    fun Ticker() {
        LaunchedEffect(Unit) {
            while (true) {
                now = System.currentTimeMillis()
                delay(60_000L - now % 60_000L + 50L)
            }
        }
    }
}

/** 还有 3 天 2 小时 5 分 / 还有 40 分钟 / 就是现在 / 已过 12 天 / 就在今天. */
fun countdownText(left: Countdown.Left?): String = when {
    left == null -> tr(R.string.countdown_unset)
    left.past -> if (left.days == 0L) tr(R.string.countdown_today) else tr(R.string.countdown_passed, left.days.toInt())
    left.isNow -> tr(R.string.countdown_now)
    left.days > 0 -> tr(R.string.countdown_left_dhm, left.days.toInt(), left.hours.toInt(), left.minutes.toInt())
    left.hours > 0 -> tr(R.string.countdown_left_hm, left.hours.toInt(), left.minutes.toInt())
    else -> tr(R.string.countdown_left_m, left.minutes.toInt())
}

/** The localized words the editor writes for a repeat / reminder choice (read back by [Countdown]). */
fun countdownRepeatLabel(r: Countdown.Repeat): String = tr(when (r) {
    Countdown.Repeat.NONE -> R.string.countdown_repeat_none
    Countdown.Repeat.YEARLY -> R.string.countdown_repeat_yearly
    Countdown.Repeat.MONTHLY -> R.string.countdown_repeat_monthly
})

fun countdownRemindLabel(minutes: Long): String = when (minutes) {
    0L -> tr(R.string.countdown_remind_on_time)
    5L -> tr(R.string.countdown_remind_5m)
    60L -> tr(R.string.countdown_remind_1h)
    1440L -> tr(R.string.countdown_remind_1d)
    else -> tr(R.string.countdown_remind_minutes, minutes.toInt())
}

/** 2.3.0: the live countdown line a home card shows above a countdown letter's text (null for every other letter). */
@Composable
fun rememberCountdownLine(note: Note): String? {
    if (note.templateId != COUNTDOWN_TEMPLATE) return null
    val context = LocalContext.current
    val template = remember { TemplateCatalog.get(context, COUNTDOWN_TEMPLATE) } ?: return null
    val spec = remember(note.body) { Countdown.spec(template, note.body) }
    val minute = TplClock.now / 60_000L
    return remember(spec, minute) { "\u23F3 " + countdownText(Countdown.left(spec, TplClock.nowLocal())) }
}

/**
 * 28 倒数纪念日 (2.3.0): the event's name, a big day count with the time left (or days since), the moment with its
 * repeat and reminder, then the writer's note on ruled lines. Its height never depends on the time, only the words.
 */
internal fun drawT28(p: TplPainter, d: TplInput): Float {
    val paper = TplPainter.hex("#F5EEE3"); val fibre = TplPainter.hex("#E6DACA")
    val ink = TplPainter.hex("#2E2723"); val sub = TplPainter.hex("#8A7A6B")
    val rose = TplPainter.hex("#B5563F"); val roseSoft = TplPainter.argb(181, 86, 63, 90)
    val line = TplPainter.hex("#E2D5C3")
    val m = 26f
    val spec = Countdown.Spec(
        target = Countdown.parseTarget(d.value("target").ifEmpty { if (d.sample) d.hint("target") else "" }),
        repeat = Countdown.parseRepeat(d.value("repeat")),
        remindMinutes = Countdown.parseRemind(d.value("remind")),
    )
    val bodyFont = p.serif(12.5f)
    val bodyLines = d.doc.lines.flatMap { p.wrap(it, bodyFont, W - 2 * m - 12f).ifEmpty { listOf("") } }
    val firstRule = 392f
    val pitch = 26f
    val rows = maxOf(bodyLines.size, 6)
    val footerY = firstRule + rows * pitch + 30f
    val h = maxOf(600f, footerY + 30f)

    if (d.drawBackground) p.warmPaper(p.pageH, paper, fibre, 28)
    p.text(m, 30f, "COUNTDOWN", p.mono(9f, bold = true), rose, spacing = 2f)
    p.text(W - m, 30f, d.dotDate(), p.mono(9f), sub, "ra")
    val title = d.doc.title.ifEmpty { if (d.sample) d.hint("title") else "" }.ifEmpty { d.name }
    val tl = p.wrap(title, p.serif(22f, 700), W - 2 * m).take(2)
    tl.forEachIndexed { k, s -> p.text(W / 2, 58f + k * 28f, s, p.serif(22f, 700), ink, "ma") }

    // The dial: a ring with the day count inside.
    val cx = W / 2; val cy = 210f; val r = 78f
    p.circle(cx, cy, r + 8f, stroke = roseSoft, strokeW = 1f)
    p.circle(cx, cy, r, fill = TplPainter.hex("#FBF7F0"), stroke = rose, strokeW = 2f)
    val now = TplClock.nowLocal()
    val left = Countdown.left(spec, now)
    val big = when {
        left == null -> "--"
        else -> left.days.toString()
    }
    p.text(cx, cy - 34f, tr(if (left?.past == true) R.string.countdown_label_since else R.string.countdown_label_left), p.serif(10.5f), sub, "ma")
    p.text(cx, cy + 4f, big, p.serif(if (big.length > 4) 34f else 44f, 700), rose, "mm")
    p.text(cx, cy + 34f, tr(R.string.countdown_unit_days), p.serif(11f), sub, "ma")
    p.text(W / 2, cy + r + 20f, countdownText(left), p.serif(12.5f, 500), ink, "ma")

    // The moment, its repeat and its reminder.
    val meta = listOfNotNull(
        spec.target?.let { Countdown.formatTarget(it) },
        countdownRepeatLabel(spec.repeat),
        if (spec.target != null) countdownRemindLabel(spec.remindMinutes) else null,
    ).joinToString("  \u00B7  ")
    p.hline(m, W - m, 336f, line, .8f)
    p.text(W / 2, 346f, meta, p.mono(9.5f), sub, "ma")
    p.hline(m, W - m, 368f, line, .8f)

    for (k in 0 until rows) p.hline(m, W - m, firstRule + k * pitch + 6f, line, .7f)
    bodyLines.forEachIndexed { k, s -> p.text(m + 6f, firstRule + k * pitch, s, bodyFont, ink, "ls") }
    p.text(W / 2, footerY, d.shortDate(), p.serif(10f), sub, "ma")
    return h
}
