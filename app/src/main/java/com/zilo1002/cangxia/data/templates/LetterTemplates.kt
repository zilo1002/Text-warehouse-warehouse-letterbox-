package com.zilo1002.cangxia.data.templates

import com.zilo1002.cangxia.data.InlineMediaAnchors
import org.json.JSONObject

/** 2.2.5: 竖排信笺 (title and 左对齐 / 右对齐) and its horizontal counterpart 横排信笺. */
const val VERTICAL_LETTER_TEMPLATE = "12"
const val HORIZONTAL_LETTER_TEMPLATE = "27"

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

    /**
     * 2.2.5: the font a letter written with this template is drawn in, when the writer picked one while editing:
     * the letter's font key, or null when it is the template's own (or the default), so the template keeps its fonts.
     */
    fun fontOverride(letterFont: String): String? = letterFont.takeIf { it.isNotBlank() && it != "default" && it != fontFamily }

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
    /** 2.2.4 图片框: the field holds a picture (its line is "<label>：" followed by the picture's media token). */
    val image: Boolean = false,
    /** 2.3.1: the field may appear on many lines (倒数纪念日's extra dates); every line is read, none is body text. */
    val multi: Boolean = false,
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
    /** 2.2.4: the body as stored, media tokens and all (收集册 reads its pages from it). */
    val raw: String = "",
    /** 2.2.4: where each picture's media anchor sits in [photos]. */
    val anchorPhotos: Map<String, Int> = emptyMap(),
    /** 2.2.4 图片框: the picture of each image field, as an index into [photos]. */
    val fieldPhotos: Map<String, Int> = emptyMap(),
    /** 2.3.1: every value of each multi-line field, in body order. */
    val multi: Map<String, List<String>> = emptyMap(),
    /** 2.3.2 相框: the files of the pictures added with 「添加照片」 (「相框：」 lines), in body order. */
    val frames: List<String> = emptyList(),
) {
    fun value(key: String): String = fields[key].orEmpty()
    fun values(key: String): List<String> = multi[key].orEmpty()
    val text: String get() = lines.joinToString("\n").trim('\n')

    companion object {
        /** "<label>：<value>" (full- or half-width colon). */
        internal val fieldLine = Regex("^\\s*([^：:\\n]{1,24}?)\\s*[：:]\\s?(.*)$")

        /**
         * [anchors] maps a picture's media anchor to its file (see templatePhotoPaths); with it, image fields (2.2.4
         * 图片框) find their picture and [anchorPhotos] says which of [photos] each anchor is.
         */
        fun parse(
            template: LetterTemplate, title: String, body: String, photos: List<String>, date: Long,
            tags: List<String> = emptyList(), mood: String = "", anchors: Map<String, String> = emptyMap(),
        ): TemplateDoc {
            val byLabel = HashMap<String, String>()
            for (f in template.fields) for (l in f.labels.values) byLabel[l.trim().lowercase()] = f.key
            val imageKeys = template.fields.filter { it.image }.mapTo(HashSet()) { it.key }
            val multiKeys = template.fields.filter { it.multi }.mapTo(HashSet()) { it.key }
            val multi = LinkedHashMap<String, MutableList<String>>()
            val anchorPhotos = anchors.mapNotNull { (anchor, path) -> photos.indexOf(path).takeIf { it >= 0 }?.let { anchor to it } }.toMap()
            val fields = LinkedHashMap<String, String>()
            val fieldPhotos = HashMap<String, Int>()
            val lines = ArrayList<String>()
            val frames = ArrayList<String>()
            // Line by line, so an image field's line still knows the picture token it carries.
            for (rawLine in body.split('\n')) for (raw in InlineMediaAnchors.withoutTokens(rawLine).split('\n')) {
                val m = fieldLine.find(raw)
                // 2.3.2 相框: a 「相框：<picture>」 line is a picture for the template's free space, never text.
                if (m != null && isFrameLabel(m.groupValues[1]) && m.groupValues[2].isBlank() && byLabel[m.groupValues[1].trim().lowercase()] == null) {
                    InlineMediaAnchors.parse(rawLine).firstNotNullOfOrNull { seg -> seg.anchorId?.let { anchors[it] } }?.let { frames += it }
                    continue
                }
                val key = m?.let { byLabel[it.groupValues[1].trim().lowercase()] }
                if (key != null && key in multiKeys) {
                    m.groupValues[2].trim().takeIf { it.isNotEmpty() }?.let { multi.getOrPut(key) { ArrayList() } += it }
                }
                else if (key != null && key !in fields) {
                    fields[key] = m.groupValues[2].trim()
                    if (key in imageKeys) {
                        InlineMediaAnchors.parse(rawLine).firstNotNullOfOrNull { seg -> seg.anchorId?.let { anchorPhotos[it] } }
                            ?.let { fieldPhotos[key] = it }
                    }
                }
                else lines += raw.trimEnd()
            }
            while (lines.isNotEmpty() && lines.first().isBlank()) lines.removeAt(0)
            while (lines.isNotEmpty() && lines.last().isBlank()) lines.removeAt(lines.size - 1)
            return TemplateDoc(title.trim(), fields, lines, photos, date, tags, mood, body, anchorPhotos, fieldPhotos, multi, frames)
        }
    }
}

/** 2.3.2 相框: the label of a 「添加照片」 line in each language. */
fun frameLabel(lang: String): String = when (lang) {
    "zh", "zh-Hant" -> "\u76F8\u6846"
    "ja" -> "\u30D5\u30A9\u30C8\u30D5\u30EC\u30FC\u30E0"
    "ko" -> "\uC561\uC790"
    else -> "Photo frame"
}

private val frameLabels = listOf("zh", "ja", "ko", "en").mapTo(HashSet()) { frameLabel(it).lowercase() }

fun isFrameLabel(label: String): Boolean = label.trim().lowercase() in frameLabels

/** 2.3.2 相框: the media anchors on 「相框：」 lines (those pictures are not the template's own picture places). */
fun frameAnchors(body: String): Set<String> = body.split('\n').flatMapTo(HashSet()) { raw ->
    val label = TemplateDoc.fieldLine.find(InlineMediaAnchors.withoutTokens(raw))?.groupValues?.get(1)
    if (label != null && isFrameLabel(label)) InlineMediaAnchors.parse(raw).mapNotNull { it.anchorId } else emptyList()
}

/** 2.3.2 相框: [body] with a 「相框：<picture>」 line for [anchor] added at the end. */
fun withFrameLine(body: String, anchor: String, lang: String): String {
    val line = frameLabel(lang) + colonFor(lang).trimEnd() + InlineMediaAnchors.token("photo", anchor)
    return if (body.isEmpty()) line else body.trimEnd('\n') + "\n" + line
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
                multi = f.optBoolean("multi", false),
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
fun emptyFieldHints(
    template: LetterTemplate, lang: String, text: String,
    /** 2.2.6: the first line of [text] continues a line that already holds a picture / divider before it. */
    continuesBefore: Boolean = false,
    /** 2.2.6: the last line of [text] goes on into a picture / divider (the editor's block before a media token). */
    continuesAfter: Boolean = false,
): List<Pair<Int, String>> {
    val byLabel = HashMap<String, TemplateField>()
    for (f in template.fields) for (l in f.labels.values) byLabel[l.trim().lowercase()] = f
    val out = ArrayList<Pair<Int, String>>()
    val seen = HashSet<String>()
    var start = 0
    while (start <= text.length) {
        val end = text.indexOf('\n', start).let { if (it < 0) text.length else it }
        val line = text.substring(start, end)
        // 2.2.6: a line holding a picture / other media is not empty, whatever text it has: no grey example on it.
        val hasMedia = (start == 0 && continuesBefore) || (end == text.length && continuesAfter) ||
            com.zilo1002.cangxia.data.PlaceholderRules.hasObject(line)
        val m = TemplateDoc.fieldLine.find(line)
        val field = m?.let { byLabel[it.groupValues[1].trim().lowercase()] }
        if (m != null && field != null && seen.add(field.key) && m.groupValues[2].isBlank() && !hasMedia) {
            val hint = field.hint(lang)
            if (hint.isNotEmpty()) out += end to hint
        }
        start = end + 1
    }
    return out
}


/**
 * 2.2.4 图片框: which line of [body] is [field]'s ("<label>：…" in any of its languages), or -1 when the letter has
 * none, and the picture anchor that line carries (null while no picture is chosen).
 */
fun imageFieldLine(field: TemplateField, body: String): Pair<Int, String?> {
    val labels = field.labels.values.mapTo(HashSet()) { it.trim().lowercase() }
    body.split('\n').forEachIndexed { i, raw ->
        val label = TemplateDoc.fieldLine.find(InlineMediaAnchors.withoutTokens(raw))?.groupValues?.get(1)?.trim()?.lowercase()
        if (label != null && label in labels) {
            val anchor = InlineMediaAnchors.parse(raw).firstNotNullOfOrNull { s ->
                s.anchorId?.takeIf { a -> s.token == InlineMediaAnchors.token("photo", a) }
            }
            return i to anchor
        }
    }
    return -1 to null
}

/**
 * 2.2.4 图片框: [body] with [field]'s picture set to the media token of [anchor]. The field's line keeps its words and
 * loses the picture it had (returned second, so the editor can let that photo go); without such a line one is
 * added at the end, labelled in [lang].
 */
fun withImageField(field: TemplateField, body: String, anchor: String, lang: String): Pair<String, String?> {
    val token = InlineMediaAnchors.token("photo", anchor)
    val (at, old) = imageFieldLine(field, body)
    if (at < 0) {
        val line = field.label(lang) + colonFor(lang).trimEnd() + token
        return (if (body.isEmpty()) line else body.trimEnd('\n') + "\n" + line) to null
    }
    val lines = body.split('\n').toMutableList()
    val kept = if (old != null) InlineMediaAnchors.remove(lines[at], old) else lines[at]
    lines[at] = kept.trimEnd() + token
    return lines.joinToString("\n") to old
}
