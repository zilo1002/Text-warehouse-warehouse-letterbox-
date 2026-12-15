package com.zilo1002.cangxia.data.templates

import com.zilo1002.cangxia.data.InlineMediaAnchors
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

/** The 月度回顾 template's id. */
const val MONTH_REVIEW_TEMPLATE = "25"

/**
 * 2.2.0 月度回顾: one letter as the monthly review counts it. Everything is read from the letters on this device;
 * nothing is stored or sent anywhere.
 */
data class MonthLetter(
    val createdAt: Long,
    val title: String,
    val body: String,
    /** The letter's mood key (Note.mood, e.g. "calm"); "" = no mood picked. */
    val mood: String,
    /** Photos in the letter (photo attachments). */
    val photos: Int,
)

/** What template 25 shows for one month. */
data class MonthStats(
    val month: YearMonth,
    val letters: Int,
    val words: Int,
    val pictures: Int,
    /** One entry per day of the month: that day's mood key, or null when the day has no letter with a mood. */
    val dayMoods: List<String?>,
    /** The mood picked most often this month ("" = none); ties go to the mood seen latest. */
    val topMood: String,
    /** Title of the longest letter ("" when it has none, or the month has no letters). */
    val longestTitle: String,
    val longestWords: Int,
    /** Time of day of the latest-written letter (minutes after midnight; 00:00–05:59 count as later than 23:59), or null. */
    val latestMinute: Int?,
) {
    companion object {
        /** Letters [letters] counted for [month] in [zone] (letters outside the month are ignored). */
        fun of(month: YearMonth, letters: List<MonthLetter>, zone: ZoneId = ZoneId.systemDefault()): MonthStats {
            val inMonth = letters.filter { YearMonth.from(Instant.ofEpochMilli(it.createdAt).atZone(zone)) == month }
                .sortedBy { it.createdAt }
            val words = inMonth.map { letterWordCount(it.body) }
            val dayMoods = MutableList<String?>(month.lengthOfMonth()) { null }
            for (day in 1..month.lengthOfMonth()) {
                val moods = inMonth.filter { Instant.ofEpochMilli(it.createdAt).atZone(zone).dayOfMonth == day && it.mood.isNotEmpty() }.map { it.mood }
                dayMoods[day - 1] = mostFrequent(moods)
            }
            val longestIndex = words.indices.maxByOrNull { words[it] }
            val latest = inMonth.maxByOrNull { lateness(minuteOfDay(it.createdAt, zone)) }
            return MonthStats(
                month = month,
                letters = inMonth.size,
                words = words.sum(),
                pictures = inMonth.sumOf { it.photos },
                dayMoods = dayMoods,
                topMood = mostFrequent(inMonth.map { it.mood }.filter { it.isNotEmpty() }).orEmpty(),
                longestTitle = longestIndex?.let { inMonth[it].title.trim() }.orEmpty(),
                longestWords = longestIndex?.let { words[it] } ?: 0,
                latestMinute = latest?.let { minuteOfDay(it.createdAt, zone) },
            )
        }

        /** Most frequent value; a tie goes to the one that appears last (the most recent). Null for an empty list. */
        fun mostFrequent(values: List<String>): String? {
            if (values.isEmpty()) return null
            val counts = values.groupingBy { it }.eachCount()
            val best = counts.values.max()
            return values.last { counts[it] == best }
        }

        fun minuteOfDay(ms: Long, zone: ZoneId): Int = Instant.ofEpochMilli(ms).atZone(zone).let { it.hour * 60 + it.minute }

        /** How late in the night a time of day is: 06:00 is the earliest, 05:59 the latest. */
        fun lateness(minute: Int): Int = (minute - 6 * 60 + 24 * 60) % (24 * 60)

        /**
         * The month a review letter looks back on: "2026-11", "2026.11", "2026年11月", "11", "11月" or "Nov" style text in
         * its 月份 field, else the month the letter was written in.
         */
        fun resolveMonth(field: String, createdAt: Long, zone: ZoneId = ZoneId.systemDefault()): YearMonth {
            val own = YearMonth.from(Instant.ofEpochMilli(createdAt).atZone(zone))
            val t = field.trim()
            if (t.isEmpty()) return own
            Regex("(\\d{4})\\D{1,3}(\\d{1,2})").find(t)?.let { m ->
                val y = m.groupValues[1].toInt(); val mo = m.groupValues[2].toInt()
                if (mo in 1..12) return YearMonth.of(y, mo)
            }
            Regex("^(\\d{1,2})\\D*$").find(t)?.let { m ->
                val mo = m.groupValues[1].toInt()
                if (mo in 1..12) return YearMonth.of(own.year, mo)
            }
            val names = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
            val i = names.indexOfFirst { t.lowercase().startsWith(it) }
            if (i >= 0) return YearMonth.of(own.year, i + 1)
            return own
        }
    }
}

/**
 * Words in a letter: every CJK character (汉字, かな, 한글) counts as one, every run of other letters or digits
 * as one word. Media tokens and checklist marks are not counted.
 */
fun letterWordCount(body: String): Int {
    val text = InlineMediaAnchors.withoutTokens(body)
    var count = 0
    var inWord = false
    var i = 0
    while (i < text.length) {
        val cp = text.codePointAt(i)
        val script = runCatching { Character.UnicodeScript.of(cp) }.getOrNull()
        val cjk = script == Character.UnicodeScript.HAN || script == Character.UnicodeScript.HIRAGANA ||
            script == Character.UnicodeScript.KATAKANA || script == Character.UnicodeScript.HANGUL
        when {
            cjk -> { count++; inWord = false }
            Character.isLetterOrDigit(cp) -> { if (!inWord) count++; inWord = true }
            cp == '\''.code || cp == '\u2019'.code || cp == '-'.code -> Unit
            else -> inWord = false
        }
        i += Character.charCount(cp)
    }
    return count
}

/**
 * The colour family a mood dot is drawn in (月度回顾 每天的心情). Unknown and empty keys are [NONE].
 */
enum class MoodTone { WARM, BRIGHT, CALM, BLUE, TIRED, STORM, NONE;
    companion object {
        private val map: Map<String, MoodTone> = buildMap {
            listOf("happy", "loved", "kiss", "lol", "hug", "yummy", "drool", "silly", "shy").forEach { put(it, WARM) }
            listOf("excited", "party", "proud", "determined", "smirk", "shocked").forEach { put(it, BRIGHT) }
            listOf("calm", "thinking", "meh", "zip", "speechless", "puzzled", "dunno", "invisible", "unsure").forEach { put(it, CALM) }
            listOf("sad", "crying", "heartbroken", "scared", "hurt", "unlucky", "sweat", "grimace", "foggy").forEach { put(it, BLUE) }
            listOf("tired", "sleepy", "sick", "sniffle", "mask", "dizzy", "dying").forEach { put(it, TIRED) }
            listOf("angry", "furious", "devil", "side_eye", "eye_roll").forEach { put(it, STORM) }
        }
        fun of(key: String?): MoodTone = if (key.isNullOrEmpty()) NONE else map[key] ?: CALM
    }
}
