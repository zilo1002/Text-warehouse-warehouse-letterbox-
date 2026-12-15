package com.zilo1002.cangxia.ui.home

import android.content.SharedPreferences
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.Note
import java.text.Collator
import java.util.Locale

/**
 * 2.2.4 排序: how home lists the letters, chosen from 排序, the last item of the home ⋮ menu.
 * 常规: 标签 / 名称(A-Z) / 名称(Z-A); 时间: 最后修改时间 and 创建时间, each newest or oldest first.
 * Looking at a letter never changes its place: only a real edit moves 最后修改时间 (see NoteRepository.saveNoteFull).
 * Pinned letters (置顶) stay on top whatever the order. The mind map keeps its own branches and order.
 */
enum class HomeSort(val key: String, val labelRes: Int, val time: Boolean) {
    TAG("tag", R.string.sort_tag, false),
    NAME_ASC("name_asc", R.string.sort_name_asc, false),
    NAME_DESC("name_desc", R.string.sort_name_desc, false),
    MODIFIED_DESC("modified_desc", R.string.sort_modified_desc, true),
    MODIFIED_ASC("modified_asc", R.string.sort_modified_asc, true),
    CREATED_DESC("created_desc", R.string.sort_created_desc, true),
    CREATED_ASC("created_asc", R.string.sort_created_asc, true),
    ;

    companion object {
        /** The order every version before 2.2.4 used: newest first by 创建时间. */
        val DEFAULT = CREATED_DESC

        fun fromKey(key: String?): HomeSort = entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

internal object HomeSorting {
    private fun collator(locale: Locale): Collator = Collator.getInstance(locale).apply { strength = Collator.SECONDARY }

    /** What 名称 sorts by: the title, or the first line of the body for a letter without one. */
    fun nameOf(note: Note): String = note.title.trim().ifEmpty {
        searchableBody(note.body).lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
    }

    /**
     * [notes] in [sort] order (pinned letters are lifted afterwards by [pinnedFirst]). Ties fall back to newest
     * created first, then id, so the order never jumps between two equal letters.
     */
    fun sort(notes: List<Note>, sort: HomeSort, locale: Locale = Locale.getDefault()): List<Note> {
        val newest = compareByDescending<Note> { it.createdAt }.thenByDescending { it.id }
        return when (sort) {
            HomeSort.CREATED_DESC -> notes.sortedWith(newest)
            HomeSort.CREATED_ASC -> notes.sortedWith(compareBy<Note> { it.createdAt }.thenBy { it.id })
            HomeSort.MODIFIED_DESC -> notes.sortedWith(compareByDescending<Note> { it.updatedAt }.then(newest))
            HomeSort.MODIFIED_ASC -> notes.sortedWith(compareBy<Note> { it.updatedAt }.thenBy { it.createdAt }.thenBy { it.id })
            HomeSort.NAME_ASC, HomeSort.NAME_DESC -> {
                val c = collator(locale)
                val names = notes.associate { it.id to nameOf(it) }
                val (named, unnamed) = notes.partition { names[it.id].orEmpty().isNotEmpty() }
                val byName = Comparator<Note> { a, b -> c.compare(names[a.id].orEmpty(), names[b.id].orEmpty()) }
                // Letters with nothing to name them by go last both ways.
                named.sortedWith((if (sort == HomeSort.NAME_ASC) byName else byName.reversed()).then(newest)) + unnamed.sortedWith(newest)
            }
            HomeSort.TAG -> {
                val c = collator(locale)
                val firstTag = notes.associate { n -> n.id to tagsOf(n).minWithOrNull { a, b -> c.compare(a, b) } }
                val (tagged, untagged) = notes.partition { firstTag[it.id] != null }
                val byTag = Comparator<Note> { a, b -> c.compare(firstTag[a.id]!!, firstTag[b.id]!!) }
                // Grouped by tag (A-Z), newest first inside a tag; letters without a tag come last.
                tagged.sortedWith(byTag.then(newest)) + untagged.sortedWith(newest)
            }
        }
    }
}

/** The chosen 排序, kept across launches. */
class HomeSortPreference(private val prefs: SharedPreferences) {
    fun get(): HomeSort = HomeSort.fromKey(prefs.getString(KEY, null))
    fun set(sort: HomeSort) { prefs.edit().putString(KEY, sort.key).apply() }

    companion object {
        const val KEY = "home_sort"
    }
}
