package com.zilo1002.cangxia.ui.templates

import android.content.Context
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.templates.LetterTemplate
import com.zilo1002.cangxia.data.templates.LetterTemplateJson
import com.zilo1002.cangxia.data.templates.UserTemplateStore

/**
 * 2.2.0 模板市集: the built-in templates (21 in 2.2.0, 26 收集册 added in 2.2.4, 27 横排信笺 in 2.2.5, 28 倒数纪念日 in 2.3.0) (numbers kept from the original 25; 14, 16, 21 and 22 were dropped).
 * 01 清单 always lists first. Each one's look and fields come from assets/templates/<id>.json, its name,
 * one-line description and category name from the string resources, and its drawing from [TemplateRenderers].
 */
object TemplateCatalog {
    data class Entry(val id: String, val nameRes: Int, val descRes: Int)

    val entries: List<Entry> = listOf(
        Entry("01", R.string.template_name_01, R.string.template_desc_01),
        Entry("02", R.string.template_name_02, R.string.template_desc_02),
        Entry("03", R.string.template_name_03, R.string.template_desc_03),
        Entry("04", R.string.template_name_04, R.string.template_desc_04),
        Entry("05", R.string.template_name_05, R.string.template_desc_05),
        Entry("06", R.string.template_name_06, R.string.template_desc_06),
        Entry("07", R.string.template_name_07, R.string.template_desc_07),
        Entry("08", R.string.template_name_08, R.string.template_desc_08),
        Entry("09", R.string.template_name_09, R.string.template_desc_09),
        Entry("10", R.string.template_name_10, R.string.template_desc_10),
        Entry("11", R.string.template_name_11, R.string.template_desc_11),
        Entry("12", R.string.template_name_12, R.string.template_desc_12),
        Entry("13", R.string.template_name_13, R.string.template_desc_13),
        Entry("15", R.string.template_name_15, R.string.template_desc_15),
        Entry("17", R.string.template_name_17, R.string.template_desc_17),
        Entry("18", R.string.template_name_18, R.string.template_desc_18),
        Entry("19", R.string.template_name_19, R.string.template_desc_19),
        Entry("20", R.string.template_name_20, R.string.template_desc_20),
        Entry("23", R.string.template_name_23, R.string.template_desc_23),
        Entry("24", R.string.template_name_24, R.string.template_desc_24),
        Entry("25", R.string.template_name_25, R.string.template_desc_25),
        // 2.2.4 收集册: pictures with words on their backs, read as a flip-through album.
        Entry("26", R.string.template_name_26, R.string.template_desc_26),
        // 2.2.5 横排信笺: the horizontal counterpart of 竖排信笺, in a retro layout.
        Entry("27", R.string.template_name_27, R.string.template_desc_27),
        // 2.3.0 倒数纪念日: a live countdown with real reminders (and an optional system-calendar entry).
        Entry("28", R.string.template_name_28, R.string.template_desc_28),
    )

    val ids: List<String> = entries.map { it.id }

    /** Market tabs in order: all, then each category. */
    val categories: List<Pair<String, Int>> = listOf(
        "all" to R.string.template_cat_all,
        "record" to R.string.template_cat_record,
        "collect" to R.string.template_cat_collect,
        "travel" to R.string.template_cat_travel,
        "work" to R.string.template_cat_work,
        "exhibit" to R.string.template_cat_exhibit,
        "letter" to R.string.template_cat_letter,
        "review" to R.string.template_cat_review,
    )

    fun entry(id: String): Entry? = entries.firstOrNull { it.id == id }

    @Volatile private var loaded: Map<String, LetterTemplate>? = null

    /** Every template, read from the assets once (call off the main thread the first time). */
    fun all(context: Context): Map<String, LetterTemplate> = loaded ?: synchronized(this) {
        loaded ?: ids.mapNotNull { id ->
            runCatching { id to LetterTemplateJson.parse(context.assets.open("templates/$id.json").bufferedReader().use { it.readText() }) }.getOrNull()
        }.toMap().also { loaded = it }
    }

    /** 2.4.9.6: the built-in template if the assets were already read once, without reading them on the
     *  calling thread — lets the reader's first frame use the loaded template instead of flipping to it. */
    fun peekLoaded(id: String): LetterTemplate? = loaded?.get(id)

    /** A built-in template, or one the writer made (2.2.2, ids "u…"). */
    fun get(context: Context, id: String): LetterTemplate? = when {
        id.isEmpty() -> null
        UserTemplateStore.isUserId(id) -> UserTemplateStore.get(context, id)?.toLetterTemplate()
        else -> all(context)[id]
    }

    /** Whether [id] names a template that exists (built-in or the writer's own). */
    fun exists(context: Context, id: String): Boolean = id in ids || (UserTemplateStore.isUserId(id) && UserTemplateStore.get(context, id) != null)
}
