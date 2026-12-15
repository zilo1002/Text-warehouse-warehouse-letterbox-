package com.zilo1002.cangxia.data.templates

import com.zilo1002.cangxia.data.InlineMediaAnchors
import org.json.JSONObject

/**
 * 2.2.0 模板市集: one built-in letter template, read from assets/templates/<id>.json.
 *
 * A template only changes how a letter looks. Everything the writer types stays in the letter's body:
 * a field is one line "<label>：<value>" (any of the template's languages, full- or half-width colon),
 * checklist items keep their ○ / ◉ marks, every other line is free text. Switching templates never edits
 * the body; the next template simply reads the same lines again.
 */
data class LetterTemplate(
    val id: String,
    val version: Int,
    val minAppVersion: String,
    /** record / collect / travel / work / exhibit / letter / review. */
    val category: String,
    /** Background key the letter starts with ("warmFiber", "custom:#RRGGBB", …); the writer can change it. */
    val background: String,
    val fontFamily: String,
    val textColor: String,
    /** The template's fields in reading order. */
    val fields: List<TemplateField>,
    /** Body a new letter starts with ("" = the field skeleton). */
    val startBody: String,
    /** Example content for the market thumbnails and details, per language ("zh", "en"). */
    val samples: Map<String, TemplateSample>,
    /** 2.2.2: the name of a writer's own template (built-in names come from the string resources). */
    val displayName: String = "",
) {
    fun field(key: String): TemplateField? = fields.firstOrNull { it.key == key }

    fun sample(lang: String): TemplateSample =
        samples[lang] ?: samples[if (lang.startsWith("zh")) "zh" else "en"] ?: samples["zh"] ?: samples.values.first()

    /** The lines a new letter opens with: every field label (in [lang]) with an empty value. */
    fun skeleton(lang: String): String = startBody.ifEmpty {
        fields.filter { it.inSkeleton }.joinToString("\n") { it.label(lang) + colonFor(lang) }
    }
}

data class TemplateField(
    val key: String,
    /** Label per language: zh, zh-Hant, en, ja, ko. */
    val labels: Map<String, String>,
    /** Grey hint shown while the value is empty (per language, display only, never saved). */
    val hints: Map<String, String> = emptyMap(),
    /** Whether a new letter lists this field (false for fields written as plain text, e.g. 正文). */
    val inSkeleton: Boolean = true,
) {
    fun label(lang: String): String = pick(labels, lang)
    fun hint(lang: String): String = pick(hints, lang)
}

/** Example letter used to draw a template in the market. */
data class TemplateSample(
    val title: String,
    val body: String,
    /** Picture names under assets/templates/art/, in image-slot order. */
    val art: List<String> = emptyList(),
    /** Date shown on the sample (epoch ms). */
    val date: Long = 0L,
)

internal fun pick(map: Map<String, String>, lang: String): String =
    map[lang] ?: map[if (lang == "zh-Hant") "zh" else lang] ?: map["en"] ?: map["zh"] ?: map.values.firstOrNull().orEmpty()

internal fun colonFor(lang: String): String = if (lang.startsWith("zh") || lang == "ja") "：" else ": "

/** The UI language as the templates name it: zh, zh-Hant, en, ja, ko. */
fun templateLanguage(locale: java.util.Locale): String = when (locale.language) {
    "zh" -> if (locale.script == "Hant" || locale.country in setOf("TW", "HK", "MO")) "zh-Hant" else "zh"
    "ja", "ko" -> locale.language
    else -> "en"
}

/**
 * A letter's body read through one template: field values by key and the remaining text lines.
 * Media tokens are removed from the text (pictures fill the template's picture places instead).
 */
data class TemplateDoc(
    val title: String,
    val fields: Map<String, String>,
    /** Body lines that are not fields, in order (blank lines kept; trailing blank lines dropped). */
    val lines: List<String>,
    /** Photo files (attachment paths or art asset names) in body order, for the picture places. */
    val photos: List<String>,
    val date: Long,
    val tags: List<String> = emptyList(),
    val mood: String = "",
) {
    fun value(key: String): String = fields[key].orEmpty()
    val text: String get() = lines.joinToString("\n").trim('\n')

    companion object {
        /** "<label>：<value>" (full- or half-width colon). */
        internal val fieldLine = Regex("^\\s*([^：:\\n]{1,24}?)\\s*[：:]\\s?(.*)$")

        fun parse(template: LetterTemplate, title: String, body: String, photos: List<String>, date: Long, tags: List<String> = emptyList(), mood: String = ""): TemplateDoc {
            val byLabel = HashMap<String, String>()
            for (f in template.fields) for (l in f.labels.values) byLabel[l.trim().lowercase()] = f.key
            val fields = LinkedHashMap<String, String>()
            val lines = ArrayList<String>()
            for (raw in InlineMediaAnchors.withoutTokens(body).split('\n')) {
                val m = fieldLine.find(raw)
                val key = m?.let { byLabel[it.groupValues[1].trim().lowercase()] }
                if (key != null && key !in fields) fields[key] = m.groupValues[2].trim()
                else lines += raw.trimEnd()
            }
            while (lines.isNotEmpty() && lines.first().isBlank()) lines.removeAt(0)
            while (lines.isNotEmpty() && lines.last().isBlank()) lines.removeAt(lines.size - 1)
            return TemplateDoc(title.trim(), fields, lines, photos, date, tags, mood)
        }
    }
}

object LetterTemplateJson {
    fun parse(json: String): LetterTemplate {
        val o = JSONObject(json)
        val look = o.optJSONObject("look") ?: JSONObject()
        val fieldsArr = o.optJSONArray("fields")
        val fields = (0 until (fieldsArr?.length() ?: 0)).map { i ->
            val f = fieldsArr!!.getJSONObject(i)
            TemplateField(
                key = f.getString("key"),
                labels = f.getJSONObject("label").toStringMap(),
                hints = f.optJSONObject("hint")?.toStringMap().orEmpty(),
                inSkeleton = f.optBoolean("skeleton", true),
            )
        }
        val samplesObj = o.optJSONObject("sample") ?: JSONObject()
        val samples = samplesObj.keys().asSequence().associateWith { lang ->
            val s = samplesObj.getJSONObject(lang)
            val art = s.optJSONArray("art")
            TemplateSample(
                title = s.optString("title"),
                body = s.optString("body"),
                art = (0 until (art?.length() ?: 0)).map { art!!.getString(it) },
                date = s.optLong("date", 0L),
            )
        }
        return LetterTemplate(
            id = o.getString("id"),
            version = o.optInt("version", 1),
            minAppVersion = o.optString("minAppVersion", "2.2.0"),
            category = o.getString("category"),
            background = look.optString("background", "warmFiber"),
            fontFamily = look.optString("fontFamily", "notoSerifSc"),
            textColor = look.optString("textColor", "#2B2622"),
            fields = fields,
            startBody = o.optString("startBody", ""),
            samples = samples,
        )
    }

    private fun JSONObject.toStringMap(): Map<String, String> = keys().asSequence().associateWith { optString(it) }
}

/**
 * 2.2.0 editor: where each grey example goes in [text] — just after a field line that has a label and a colon but no
 * value yet — as (offset at the end of that line, example in [lang]). Fields without an example are skipped.
 */
fun emptyFieldHints(template: LetterTemplate, lang: String, text: String): List<Pair<Int, String>> {
    val byLabel = HashMap<String, TemplateField>()
    for (f in template.fields) for (l in f.labels.values) byLabel[l.trim().lowercase()] = f
    val out = ArrayList<Pair<Int, String>>()
    val seen = HashSet<String>()
    var start = 0
    while (start <= text.length) {
        val end = text.indexOf('\n', start).let { if (it < 0) text.length else it }
        val m = TemplateDoc.fieldLine.find(text.substring(start, end))
        val field = m?.let { byLabel[it.groupValues[1].trim().lowercase()] }
        if (m != null && field != null && seen.add(field.key) && m.groupValues[2].isBlank()) {
            val hint = field.hint(lang)
            if (hint.isNotEmpty()) out += end to hint
        }
        start = end + 1
    }
    return out
}

