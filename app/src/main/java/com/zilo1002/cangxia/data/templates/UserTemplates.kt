package com.zilo1002.cangxia.data.templates

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 2.2.2 新建模板: a template the writer made in the market: a name and a list of field labels, drawn with the
 * generic labelled card. Like the built-in ones it only changes how a letter looks; the letter keeps
 * "<label>：<value>" lines in its body.
 */
data class UserTemplate(
    /** "u…", never a built-in number. */
    val id: String,
    val name: String,
    val fields: List<UserTemplateField>,
    val createdAt: Long,
    val updatedAt: Long,
) {
    /** The template as the editor, reader and market use it (the same label in every language). */
    fun toLetterTemplate(): LetterTemplate {
        val langs = listOf("zh", "zh-Hant", "en", "ja", "ko")
        val fs = fields.map { f -> TemplateField(f.key, langs.associateWith { f.label }, image = f.image) }
        return LetterTemplate(
            id = id, version = 1, minAppVersion = "2.2.2", category = USER_TEMPLATE_CATEGORY,
            background = "warmFiber", fontFamily = "notoSerifSc", textColor = "#2B2622",
            fields = fs, startBody = "",
            samples = mapOf(
                "zh" to TemplateSample(name, fs.joinToString("\n") { it.label("zh") + colonFor("zh") }),
                "en" to TemplateSample(name, fs.joinToString("\n") { it.label("en") + colonFor("en") }),
            ),
            displayName = name,
        )
    }

    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name).put("createdAt", createdAt).put("updatedAt", updatedAt)
        .put("fields", JSONArray().apply {
            // 2.2.4: an image box says so with "type": "image"; a text field writes no type (as 2.2.2 / 2.2.3 did).
            fields.forEach { f -> put(JSONObject().put("key", f.key).put("label", f.label).apply { if (f.image) put("type", FIELD_TYPE_IMAGE) }) }
        })

    companion object {
        const val MAX_NAME = 20
        const val MAX_LABEL = 12
        const val MAX_FIELDS = 30

        /** A field label as a letter line can carry it: no colons or line breaks, at most [MAX_LABEL] characters. */
        fun cleanLabel(raw: String): String =
            raw.replace(Regex("[:：\\r\\n\\t]"), " ").replace(Regex("\\s+"), " ").trim().take(MAX_LABEL).trim()

        fun cleanName(raw: String): String = raw.replace(Regex("[\\r\\n\\t]"), " ").replace(Regex("\\s+"), " ").trim().take(MAX_NAME).trim()

        /**
         * A template from what the writer typed: labels cleaned, blank and repeated ones dropped. Fields whose
         * label is unchanged keep their key; new ones get the next free "f<n>". Null when nothing is left to save.
         */
        fun build(id: String, name: String, labels: List<String>, previous: UserTemplate?, now: Long): UserTemplate? =
            buildFields(id, name, labels.map { FieldDraft(it, image = false) }, previous, now)

        /**
         * 2.2.4: the same with image boxes ([FieldDraft.image]) among the text fields. A label is used once whichever
         * kind it is; a field keeps its key while its label and kind stay the same.
         */
        fun buildFields(id: String, name: String, drafts: List<FieldDraft>, previous: UserTemplate?, now: Long): UserTemplate? {
            val clean = cleanName(name)
            val seen = HashSet<String>()
            val wanted = drafts.map { it.copy(label = cleanLabel(it.label)) }.filter { it.label.isNotEmpty() && seen.add(it.label.lowercase()) }.take(MAX_FIELDS)
            if (clean.isEmpty() || wanted.isEmpty()) return null
            val oldKeys = previous?.fields.orEmpty().associate { (it.label.lowercase() to it.image) to it.key }
            var next = (previous?.fields.orEmpty().mapNotNull { it.key.removePrefix("f").toIntOrNull() }.maxOrNull() ?: 0) + 1
            val fields = wanted.map { d -> UserTemplateField(oldKeys[d.label.lowercase() to d.image] ?: "f${next++}", d.label, d.image) }
            return UserTemplate(id, clean, fields, previous?.createdAt ?: now, now)
        }

        fun fromJson(o: JSONObject): UserTemplate? {
            val id = o.optString("id")
            if (!UserTemplateStore.isUserId(id)) return null
            val arr = o.optJSONArray("fields") ?: JSONArray()
            val fields = (0 until arr.length()).mapNotNull { i ->
                val f = arr.optJSONObject(i) ?: return@mapNotNull null
                val label = cleanLabel(f.optString("label"))
                val key = f.optString("key").ifEmpty { "f${i + 1}" }
                // 2.2.4: no "type" (every template made before) is a text field.
                if (label.isEmpty()) null else UserTemplateField(key, label, image = f.optString("type") == FIELD_TYPE_IMAGE)
            }
            val name = cleanName(o.optString("name"))
            if (name.isEmpty() || fields.isEmpty()) return null
            return UserTemplate(id, name, fields, o.optLong("createdAt"), o.optLong("updatedAt"))
        }
    }
}

data class UserTemplateField(val key: String, val label: String, val image: Boolean = false)

/** 2.2.4: one row of the template editor before it is cleaned: a label, and whether it is an image box. */
data class FieldDraft(val label: String, val image: Boolean = false)

/** 2.2.4 图片框: the "type" an image box is saved with in user_templates.json. */
const val FIELD_TYPE_IMAGE = "image"

const val USER_TEMPLATE_CATEGORY = "mine"

/** The writer's templates, kept in files/user_templates.json (newest first) and carried in backups. */
object UserTemplateStore {
    private const val FILE = "user_templates.json"

    @Volatile private var cache: List<UserTemplate>? = null

    fun isUserId(id: String): Boolean = id.length in 2..40 && id[0] == 'u' && id.drop(1).all { it.isLetterOrDigit() }

    fun newId(now: Long = System.currentTimeMillis()): String =
        "u" + now.toString(36) + (0 until 3).map { "abcdefghijklmnopqrstuvwxyz0123456789"[(Math.random() * 36).toInt()] }.joinToString("")

    private fun file(context: Context) = File(context.filesDir, FILE)

    fun list(context: Context): List<UserTemplate> = cache ?: synchronized(this) {
        cache ?: read(file(context)).also { cache = it }
    }

    /** The name of a template already read by [list] (for labels drawn without a context). */
    fun cachedName(id: String): String? = cache?.firstOrNull { it.id == id }?.name

    fun get(context: Context, id: String): UserTemplate? = list(context).firstOrNull { it.id == id }

    fun save(context: Context, template: UserTemplate) = synchronized(this) {
        val now = list(context)
        val next = if (now.any { it.id == template.id }) now.map { if (it.id == template.id) template else it } else listOf(template) + now
        write(context, next)
    }

    fun delete(context: Context, id: String) = synchronized(this) {
        write(context, list(context).filter { it.id != id })
    }

    fun toJsonArray(context: Context): JSONArray = JSONArray().apply { list(context).forEach { put(it.toJson()) } }

    /**
     * Restore: templates from a backup join the ones on this device. One with the same id is replaced only when
     * the backup's copy is newer. Returns how many were added or updated.
     */
    fun mergeFromBackup(context: Context, arr: JSONArray?): Int = synchronized(this) {
        if (arr == null || arr.length() == 0) return 0
        val current = list(context).toMutableList()
        var changed = 0
        for (i in 0 until arr.length()) {
            val t = arr.optJSONObject(i)?.let(UserTemplate::fromJson) ?: continue
            val at = current.indexOfFirst { it.id == t.id }
            if (at < 0) { current += t; changed++ } else if (t.updatedAt > current[at].updatedAt) { current[at] = t; changed++ }
        }
        if (changed > 0) write(context, current)
        changed
    }

    private fun read(f: File): List<UserTemplate> = runCatching {
        if (!f.isFile) return emptyList()
        val arr = JSONObject(f.readText()).optJSONArray("templates") ?: JSONArray()
        (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(UserTemplate::fromJson) }
    }.getOrDefault(emptyList())

    private fun write(context: Context, list: List<UserTemplate>) {
        val f = file(context)
        val tmp = File(f.parentFile, "$FILE.tmp")
        tmp.writeText(JSONObject().put("version", 1).put("templates", JSONArray().apply { list.forEach { put(it.toJson()) } }).toString())
        if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
        cache = list
    }

    /** Tests: forget the in-memory copy. */
    internal fun resetForTests() { cache = null }
}
