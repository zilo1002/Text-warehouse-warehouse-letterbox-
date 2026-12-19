package com.zilo1002.cangxia.data.templates

import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** 2.3.0 倒数纪念日: template 28. */
const val COUNTDOWN_TEMPLATE = "28"

/**
 * 2.3.0 倒数纪念日: what a countdown letter says, read from its field lines like every template
 * ("目标时间：2027-05-20 13:14", "重复：每年", "提醒：提前1天", "同步日历：是"). Values are read in any of the five
 * languages (words are matched by \u escapes, never stored as codes), so a letter written in one language still
 * counts down, reminds and syncs in another. Pure: unit-tested in CountdownTest.
 */
object Countdown {
    enum class Repeat { NONE, YEARLY, MONTHLY }

    data class Spec(
        val target: LocalDateTime?,
        val repeat: Repeat = Repeat.NONE,
        /** Minutes before the moment the reminder goes off (0 = on time). */
        val remindMinutes: Long = 0,
        val calendar: Boolean = false,
    )

    /** The reminder choices the editor offers: on time, 5 minutes, 1 hour, 1 day before. */
    val REMIND_CHOICES = listOf(0L, 5L, 60L, 1440L)

    private val stored = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT)

    private val storedmonth = DateTimeFormatter.ofPattern("MM-dd HH:mm", Locale.ROOT)

    /** Display only: a monthly date carries no year (05-20 13:14); storage keeps the full year (see formatMore/withField callers). */
    fun formatTarget(t: LocalDateTime, repeat: Repeat = Repeat.NONE): String =
        if (repeat == Repeat.MONTHLY) t.format(storedmonth) else t.format(stored)

    private val targetRegex = Regex("(\\d{4})\\s*[-./\\u5e74]\\s*(\\d{1,2})\\s*[-./\\u6708]\\s*(\\d{1,2})(?:\\D*?(\\d{1,2})\\s*[:\\uff1a]\\s*(\\d{2}))?")

    private val yearlessRegex = Regex("""^\s*(\d{1,2})\s*[-./\u6708]\s*(\d{1,2})\s*\u65e5?(?:\s*\D*?(\d{1,2})\s*[:\uff1a]\s*(\d{2}))?\s*$""")

    /** "2027-05-20 13:14", "2027.5.20 9:00", "2027/05/20", "2027年5月20日 13:14" (no time = 00:00); also yearless "05-20 13:14" (leap placeholder 2024, for monthly). */
    fun parseTarget(value: String): LocalDateTime? {
        val m = targetRegex.find(value)
        if (m != null) {
            val (y, mo, d) = m.destructured.let { Triple(it.component1().toInt(), it.component2().toInt(), it.component3().toInt()) }
            val h = m.groupValues[4].toIntOrNull() ?: 0
            val mi = m.groupValues[5].toIntOrNull() ?: 0
            return runCatching { LocalDateTime.of(y, mo, d, h, mi) }.getOrNull()
        }
        val ym = yearlessRegex.matchEntire(value) ?: return null
        val mo = ym.groupValues[1].toInt()
        val d = ym.groupValues[2].toInt()
        val h = ym.groupValues[3].toIntOrNull() ?: 0
        val mi = ym.groupValues[4].toIntOrNull() ?: 0
        return runCatching { LocalDateTime.of(2024, mo, d, h, mi) }.getOrNull()
    }

    /** 每年 / 毎年 / 매년 / every year → YEARLY; 每月 / 毎月 / 매월 / every month → MONTHLY; else NONE. */
    fun parseRepeat(value: String): Repeat {
        val v = value.lowercase(Locale.ROOT)
        return when {
            v.contains('\u5e74') || v.contains('\ub144') || v.contains("year") -> Repeat.YEARLY
            v.contains('\u6708') || v.contains('\uc6d4') || v.contains("month") -> Repeat.MONTHLY
            else -> Repeat.NONE
        }
    }

    /** 准时 → 0; 提前5分钟 / 5 min before → 5; 1 小时 / 時間 / 시간 / hour → 60; 1 天 / 日 / 일 / day → 1440. */
    fun parseRemind(value: String): Long {
        val v = value.lowercase(Locale.ROOT)
        val n = Regex("\\d+").find(v)?.value?.toLongOrNull() ?: return 0
        return when {
            v.contains('\u5206') || v.contains('\ubd84') || v.contains("min") -> n
            v.contains("\u5c0f\u65f6") || v.contains("\u5c0f\u6642") || v.contains("\u6642\u9593") || v.contains("\uc2dc\uac04") || v.contains("hour") -> n * 60
            v.contains('\u5929') || v.contains('\u65e5') || v.contains('\uc77c') || v.contains("day") -> n * 1440
            else -> n
        }.coerceIn(0, 366L * 1440)
    }

    private val offWords = listOf("\u5426", "\u4e0d", "\u5173", "\u95dc", "\u3044\u3044\u3048", "\uc544\ub2c8", "no", "off", "false", "0")

    /** 是 / Yes / はい / 예 → on; blank or 否 / No / いいえ / 아니요 → off. */
    fun parseCalendar(value: String): Boolean {
        val v = value.trim().lowercase(Locale.ROOT)
        return v.isNotEmpty() && offWords.none { v.startsWith(it) }
    }

    fun spec(template: LetterTemplate, body: String): Spec {
        val doc = TemplateDoc.parse(template, "", body, emptyList(), 0L)
        return Spec(
            target = parseTarget(doc.value("target")),
            repeat = parseRepeat(doc.value("repeat")),
            remindMinutes = parseRemind(doc.value("remind")),
            calendar = parseCalendar(doc.value("calendar")),
        )
    }

    /** The coming moment: the target itself, or for 每年 / 每月 the first repeat at or after [now] (29 Feb → 28 Feb). */
    fun nextOccurrence(spec: Spec, now: LocalDateTime): LocalDateTime? {
        val t = spec.target ?: return null
        if (spec.repeat == Repeat.NONE || !t.isBefore(now)) return t
        return when (spec.repeat) {
            Repeat.YEARLY -> {
                var k = maxOf(0L, ChronoUnit.YEARS.between(t, now))
                while (t.plusYears(k).isBefore(now)) k++
                t.plusYears(k)
            }
            else -> {
                var k = maxOf(0L, ChronoUnit.MONTHS.between(t, now))
                while (t.plusMonths(k).isBefore(now)) k++
                t.plusMonths(k)
            }
        }
    }

    /**
     * When the reminder for the next moment goes off: that moment minus the reminder time, if still ahead of [now].
     * A repeating countdown whose reminder for this time already passed reminds for the following one; a one-off one
     * then has none.
     */
    fun reminderAt(spec: Spec, now: LocalDateTime): LocalDateTime? {
        var from = now
        repeat(3) {
            val o = nextOccurrence(spec, from) ?: return null
            val fire = o.minusMinutes(spec.remindMinutes)
            if (fire.isAfter(now)) return fire
            if (spec.repeat == Repeat.NONE) return null
            from = o.plusMinutes(1)
        }
        return null
    }

    /** What the countdown shows at [now]: time left (days / hours / minutes), or days since a one-off moment passed. */
    data class Left(val past: Boolean, val days: Long, val hours: Long, val minutes: Long) {
        val isNow: Boolean get() = !past && days == 0L && hours == 0L && minutes == 0L
    }

    fun left(spec: Spec, now: LocalDateTime): Left? {
        val o = nextOccurrence(spec, now) ?: return null
        if (!o.isBefore(now)) {
            val total = Duration.between(now, o).toMinutes()
            return Left(false, total / 1440, (total % 1440) / 60, total % 60)
        }
        return Left(true, ChronoUnit.DAYS.between(o.toLocalDate(), now.toLocalDate()), 0, 0)
    }

    /**
     * [body] with field [key]'s value set to [value]: its line (in any language) is rewritten, or, when the letter has
     * none, a line labelled in [lang] is added after the last field line (at the top when there is none).
     */
    fun withField(template: LetterTemplate, body: String, key: String, value: String, lang: String): String {
        val field = template.field(key) ?: return body
        val labels = field.labels.values.mapTo(HashSet()) { it.trim().lowercase() }
        val allLabels = template.fields.flatMap { f -> f.labels.values.map { it.trim().lowercase() } }.toSet()
        val lines = if (body.isEmpty()) mutableListOf() else body.split('\n').toMutableList()
        var lastField = -1
        for ((i, line) in lines.withIndex()) {
            val label = TemplateDoc.fieldLine.find(line)?.groupValues?.get(1)?.trim()?.lowercase() ?: continue
            if (label in labels) {
                lines[i] = line.substring(0, line.indexOfFirst { it == '\uff1a' || it == ':' } + 1).let { head ->
                    if (head.endsWith(':')) "$head $value" else head + value
                }
                return lines.joinToString("\n")
            }
            if (label in allLabels) lastField = i
        }
        lines.add(lastField + 1, field.label(lang) + colonFor(lang) + value)
        return lines.joinToString("\n")
    }

    // ———— 2.3.1: several dates in one 倒数纪念日 letter ————

    /** The multi-line field holding the extra dates ("纪念日：生日｜2027-05-20 13:14｜每年｜提前1天｜否"). */
    const val MORE_KEY = "more"

    /** 2.3.2: the first date's own name (「名称：生日」); empty = the letter's title. */
    const val NAME_KEY = "name"

    /** At most this many dates per letter (the main one and 31 more): each has its own alarm id. */
    const val MAX_ENTRIES = 32

    private val moreSeparator = Regex("\\s*[|\uff5c]\\s*")

    /** One date of a countdown letter: [index] 0 is the letter's own (its title and fields), 1… the extra ones. */
    data class Entry(val index: Int, val name: String, val spec: Spec)

    /** An extra date's line value → (name, spec). Parts: name｜moment｜repeat｜reminder｜calendar (later parts optional). */
    fun parseMore(value: String): Pair<String, Spec> {
        val parts = value.split(moreSeparator)
        // A line holding only a moment (no name) still counts.
        val first = parts.getOrElse(0) { "" }
        val shift = if (parts.size == 1 && parseTarget(first) != null) -1 else 0
        fun part(i: Int) = parts.getOrElse(i + shift) { "" }.trim()
        val name = if (shift < 0) "" else first.trim()
        return name to Spec(
            target = parseTarget(part(1)),
            repeat = parseRepeat(part(2)),
            remindMinutes = parseRemind(part(3)),
            calendar = parseCalendar(part(4)),
        )
    }

    /** The line value for an extra date; [repeatWord] / [remindWord] / [calendarWord] are the localized words. */
    fun formatMore(name: String, target: LocalDateTime?, repeatWord: String, remindWord: String, calendarWord: String): String =
        listOf(name.replace(moreSeparator, " ").replace('\n', ' ').trim(), target?.let { formatTarget(it) }.orEmpty(), repeatWord, remindWord, calendarWord)
            .joinToString("\uff5c")

    /**
     * Every date of a letter: its own (named by its 「名称」 line, else [title]) then each extra line, at most
     * [MAX_ENTRIES]. 2.3.2: the editor shows them all as equal rows; the first row is the letter's own fields.
     */
    fun entries(template: LetterTemplate, title: String, body: String): List<Entry> {
        val doc = TemplateDoc.parse(template, "", body, emptyList(), 0L)
        val main = Entry(0, doc.value(NAME_KEY).ifBlank { title }.trim(), Spec(
            target = parseTarget(doc.value("target")),
            repeat = parseRepeat(doc.value("repeat")),
            remindMinutes = parseRemind(doc.value("remind")),
            calendar = parseCalendar(doc.value("calendar")),
        ))
        val more = doc.values(MORE_KEY).take(MAX_ENTRIES - 1).mapIndexed { i, v -> parseMore(v).let { (n, sp) -> Entry(i + 1, n, sp) } }
        return listOf(main) + more
    }

    /**
     * The date a card shows: the soonest one still ahead; when every date has passed, the latest one passed. Null when
     * no date is set.
     */
    fun nearest(entries: List<Entry>, now: LocalDateTime): Entry? {
        val timed = entries.mapNotNull { e -> nextOccurrence(e.spec, now)?.let { e to it } }
        return timed.filter { !it.second.isBefore(now) }.minByOrNull { it.second }?.first
            ?: timed.maxByOrNull { it.second }?.first
    }

    /**
     * The alarm id of date [index] of letter [noteId]: different for every (letter, date) pair while ids stay under
     * 67 million letters, so one letter's alarms never replace another's.
     */
    fun requestCode(noteId: Long, index: Int): Int = ((noteId % 67_108_863L) * MAX_ENTRIES + index.coerceIn(0, MAX_ENTRIES - 1)).toInt()

    /** [body] with its extra-date lines replaced by [values] (labelled in [lang]), placed after the other field lines. */
    fun withMore(template: LetterTemplate, body: String, values: List<String>, lang: String): String {
        val field = template.field(MORE_KEY) ?: return body
        val labels = field.labels.values.mapTo(HashSet()) { it.trim().lowercase() }
        val allLabels = template.fields.flatMap { f -> f.labels.values.map { it.trim().lowercase() } }.toSet()
        val lines = (if (body.isEmpty()) mutableListOf() else body.split('\n').toMutableList())
        lines.removeAll { line -> TemplateDoc.fieldLine.find(line)?.groupValues?.get(1)?.trim()?.lowercase()?.let { it in labels } == true }
        var lastField = -1
        for ((i, line) in lines.withIndex()) {
            val label = TemplateDoc.fieldLine.find(line)?.groupValues?.get(1)?.trim()?.lowercase() ?: continue
            if (label in allLabels) lastField = i
        }
        lines.addAll(lastField + 1, values.take(MAX_ENTRIES - 1).map { field.label(lang) + colonFor(lang) + it })
        return lines.joinToString("\n")
    }
}
