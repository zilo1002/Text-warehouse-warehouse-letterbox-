package com.zilo1002.cangxia.ui.home

import android.content.SharedPreferences
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Note
import java.text.Collator
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale
import com.zilo1002.cangxia.util.DateStyle
import com.zilo1002.cangxia.util.formatAs

/**
 * 2.4.1 grouping: how the home list is sectioned, chosen from the grouping entry just below the
 * sort entry in the home menu. Year/month/day group by creation date in the local zone (newest
 * period first); tag groups by each letter's first tag (A-Z, letters without a tag last).
 * Grouping only sections the list: the order inside a section stays whatever sort chose, and
 * pinned letters still stay on top (the screen shows those itself, without a header).
 */
enum class HomeGroup(val key: String, val labelRes: Int) {
    NONE("none", R.string.group_none),
    YEAR("year", R.string.timeline_by_year),
    MONTH("month", R.string.timeline_by_month),
    DAY("day", R.string.timeline_by_day),
    TAG("tag", R.string.group_by_tag),
    ;

    companion object {
        val DEFAULT = NONE

        fun fromKey(key: String?): HomeGroup = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** The chosen grouping, kept across launches. */
class HomeGroupPreference(private val prefs: SharedPreferences) {
    fun get(): HomeGroup = HomeGroup.fromKey(prefs.getString(KEY, null))
    fun set(group: HomeGroup) { prefs.edit().putString(KEY, group.key).apply() }

    companion object {
        const val KEY = "home_group"
    }
}

/**
 * [notes] sectioned by [group] as [TimelineGroup]s the home list can head like the timeline view.
 * Date sections sort newest period first; tag sections A-Z with the untagged last under
 * [untaggedLabel]. Notes keep their incoming order inside a section -- sort still decides it.
 */
internal fun homeGroups(
    notes: List<Note>,
    group: HomeGroup,
    untaggedLabel: String,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): List<TimelineGroup> {
    if (group == HomeGroup.NONE || notes.isEmpty()) return emptyList()
    if (group == HomeGroup.TAG) {
        val c = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }
        val firstTag = notes.associate { n -> n.id to tagsOf(n).minWithOrNull { a, b -> c.compare(a, b) } }
        val byTag = Comparator<String> { a, b -> c.compare(a, b) }
        val tagged = notes.mapNotNull { n -> firstTag[n.id]?.let { it to n } }.groupBy({ it.first }, { it.second })
        val sections = tagged.entries.sortedWith(compareBy(byTag) { it.key }).map { (tag, items) ->
            TimelineGroup(key = "tag:$tag", label = "#$tag", notes = items)
        }
        val untagged = notes.filter { firstTag[it.id] == null }
        return if (untagged.isEmpty()) sections else sections + TimelineGroup(key = "untagged", label = untaggedLabel, notes = untagged)
    }
    val grouped = notes.groupBy { note ->
        Instant.ofEpochMilli(note.createdAt).atZone(zone).toLocalDate().let { date ->
            when (group) {
                HomeGroup.YEAR -> date.year.toString().padStart(4, '0')
                HomeGroup.MONTH -> YearMonth.from(date).toString()
                else -> date.toString()
            }
        }
    }
    return grouped.entries.sortedByDescending { it.key }.map { (key, items) ->
        val firstDate = Instant.ofEpochMilli(items.maxOf { it.createdAt }).atZone(zone).toLocalDate()
        val label = when (group) {
            HomeGroup.YEAR -> firstDate.formatAs(DateStyle.YEAR, locale)
            HomeGroup.MONTH -> firstDate.formatAs(DateStyle.YEAR_MONTH, locale)
            else -> firstDate.formatAs(DateStyle.DATE, locale)
        }
        TimelineGroup(key, label, items)
    }
}
