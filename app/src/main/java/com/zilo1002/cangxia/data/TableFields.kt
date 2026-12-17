package com.zilo1002.cangxia.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 2.2.7 表格字段: the columns of the home 表格 view after the fixed 标题. Built-in columns (创建时间, 修改时间, 心情,
 * 标签, 字数) can be renamed (display name only), removed from the table and added back; the writer's own fields have a
 * type and per-letter values. Kept in files/table_fields.json (no database change) and carried in backups.
 */
enum class TableFieldType(val key: String) {
    TEXT("text"), NUMBER("number"), DATE("date"), SELECT("select"), MULTI("multi"), CHECKBOX("checkbox"), RATING("rating");

    val hasOptions: Boolean get() = this == SELECT || this == MULTI

    companion object {
        fun of(key: String?): TableFieldType? = entries.firstOrNull { it.key == key }
    }
}

/** An option of a 单选 / 多选 field; [color] indexes [TableFields.OPTION_COLORS]. */
data class TableOption(val id: String, val name: String, val color: Int = 0)

data class TableField(
    /** Built-in: one of [TableFields.BUILT_INS]; the writer's own: "f…". */
    val id: String,
    /** Display name; empty for a built-in column that keeps its default name. */
    val name: String = "",
    /** Null for a built-in column. */
    val type: TableFieldType? = null,
    val hidden: Boolean = false,
    val options: List<TableOption> = emptyList(),
    /** 标签: added back by the writer, so it shows even before any letter is tagged. */
    val pinned: Boolean = false,
) {
    val builtIn: Boolean get() = type == null
}

/** The whole store: column order and each letter's values (letter id → field id → value). */
data class TableData(val fields: List<TableField>, val values: Map<Long, Map<String, String>> = emptyMap())

/** Rules and list moves, free of files so they can be tested. */
object TableFields {
    const val CREATED = "created"
    const val UPDATED = "updated"
    const val MOOD = "mood"
    const val TAGS = "tags"
    const val LENGTH = "length"
    val BUILT_INS = listOf(CREATED, MOOD, TAGS, LENGTH, UPDATED)
    const val MAX_NAME = 20
    const val MAX_FIELDS = 30
    const val MAX_OPTIONS = 30
    const val MAX_TEXT = 500

    /** Option chip colours (ARGB), light enough for dark ink. */
    val OPTION_COLORS = listOf(
        0xFFE8E2D6, 0xFFF6D6C8, 0xFFF8E3B5, 0xFFDDEBC8, 0xFFCDE5E3, 0xFFD3DDF2, 0xFFE4D5EE, 0xFFF2D3DF,
    ).map { it.toInt() }

    fun defaults(): List<TableField> = BUILT_INS.map { TableField(it, hidden = it == UPDATED) }

    fun isCustomId(id: String) = id.length in 2..40 && id[0] == 'f' && id.drop(1).all { it.isLetterOrDigit() }

    fun newId(prefix: Char = 'f', now: Long = System.currentTimeMillis()): String =
        prefix + now.toString(36) + (0 until 4).map { "abcdefghijklmnopqrstuvwxyz0123456789"[(Math.random() * 36).toInt()] }.joinToString("")

    fun cleanName(raw: String, max: Int = MAX_NAME): String {
        val one = raw.replace(Regex("\\s+"), " ").trim()
        val n = one.codePointCount(0, one.length)
        return if (n <= max) one else one.substring(0, one.offsetByCodePoints(0, max))
    }

    /** Every built-in present exactly once (missing ones appended with their default visibility), ids unique. */
    fun normalized(fields: List<TableField>): List<TableField> {
        val seen = HashSet<String>()
        val out = fields.filter { f ->
            (if (f.builtIn) f.id in BUILT_INS else isCustomId(f.id)) && seen.add(f.id)
        }.toMutableList()
        for (d in defaults()) if (d.id !in seen) out += d
        return out
    }

    fun added(fields: List<TableField>, field: TableField): List<TableField>? {
        if (field.builtIn || !isCustomId(field.id) || fields.any { it.id == field.id }) return null
        if (fields.count { !it.builtIn } >= MAX_FIELDS) return null
        val name = cleanName(field.name)
        if (name.isEmpty()) return null
        return fields + field.copy(name = name, options = cleanOptions(field.options))
    }

    fun cleanOptions(options: List<TableOption>): List<TableOption> {
        val seen = HashSet<String>()
        return options.map { it.copy(name = cleanName(it.name), color = it.color.coerceIn(0, OPTION_COLORS.size - 1)) }
            .filter { it.name.isNotEmpty() && it.id.isNotEmpty() && seen.add(it.id) }.take(MAX_OPTIONS)
    }

    /** Rename (an empty name puts a built-in back to its default name; a custom field must keep a name) and new options. */
    fun edited(fields: List<TableField>, id: String, name: String, options: List<TableOption>? = null): List<TableField>? {
        val f = fields.firstOrNull { it.id == id } ?: return null
        val clean = cleanName(name)
        if (!f.builtIn && clean.isEmpty()) return null
        val next = f.copy(name = clean, options = if (options != null && f.type?.hasOptions == true) cleanOptions(options) else f.options)
        return fields.map { if (it.id == id) next else it }
    }

    fun visibility(fields: List<TableField>, id: String, show: Boolean): List<TableField> =
        fields.map { if (it.id == id) it.copy(hidden = !show, pinned = show && it.id == TAGS) else it }

    /** Moves a shown column [delta] places among the shown columns (hidden ones keep their slot). */
    fun moved(fields: List<TableField>, id: String, delta: Int): List<TableField> {
        val shown = fields.filter { !it.hidden }
        val from = shown.indexOfFirst { it.id == id }
        if (from < 0) return fields
        val to = (from + delta).coerceIn(0, shown.size - 1)
        if (to == from) return fields
        val reordered = shown.toMutableList().apply { add(to, removeAt(from)) }
        val iter = reordered.iterator()
        return fields.map { if (it.hidden) it else iter.next() }
    }

    /** Deletes a custom field and every letter's value for it. Built-ins are only hidden, never deleted. */
    fun deleted(data: TableData, id: String): TableData {
        val f = data.fields.firstOrNull { it.id == id } ?: return data
        if (f.builtIn) return data.copy(fields = visibility(data.fields, id, false))
        return TableData(
            data.fields.filter { it.id != id },
            data.values.mapValues { (_, m) -> m - id }.filterValues { it.isNotEmpty() },
        )
    }

    /** A value as stored for [type], or null when it is empty / invalid (the value is then removed). */
    fun cleanValue(type: TableFieldType, raw: String, options: List<TableOption> = emptyList()): String? {
        val v = raw.trim()
        if (v.isEmpty()) return null
        return when (type) {
            TableFieldType.TEXT -> raw.take(MAX_TEXT).takeIf { it.isNotBlank() }
            TableFieldType.NUMBER -> v.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }?.let { formatNumber(it) }
            TableFieldType.DATE -> runCatching { java.time.LocalDate.parse(v).toString() }.getOrNull()
            TableFieldType.SELECT -> v.takeIf { id -> options.any { it.id == id } }
            TableFieldType.MULTI -> v.split(',').map { it.trim() }.filter { id -> options.any { it.id == id } }.distinct()
                .joinToString(",").ifEmpty { null }
            TableFieldType.CHECKBOX -> if (v == "1" || v.equals("true", true)) "1" else null
            TableFieldType.RATING -> v.toIntOrNull()?.takeIf { it in 1..5 }?.toString()
        }
    }

    fun formatNumber(d: Double): String =
        if (d == Math.rint(d) && kotlin.math.abs(d) < 1e15) d.toLong().toString() else d.toBigDecimal().stripTrailingZeros().toPlainString()

    fun withValue(values: Map<Long, Map<String, String>>, noteId: Long, fieldId: String, value: String?): Map<Long, Map<String, String>> {
        val row = values[noteId].orEmpty().let { if (value == null) it - fieldId else it + (fieldId to value) }
        return if (row.isEmpty()) values - noteId else values + (noteId to row)
    }

    // ---- JSON ----
    fun fieldToJson(f: TableField): JSONObject = JSONObject().put("id", f.id).put("name", f.name).put("hidden", f.hidden).apply {
        f.type?.let { put("type", it.key) }
        if (f.pinned) put("pinned", true)
        if (f.options.isNotEmpty()) put("options", JSONArray().apply {
            f.options.forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("color", it.color)) }
        })
    }

    fun fieldFromJson(o: JSONObject): TableField? {
        val id = o.optString("id")
        val typeKey = o.optString("type", "")
        val type = if (typeKey.isEmpty()) null else TableFieldType.of(typeKey) ?: return null
        if (type == null && id !in BUILT_INS) return null
        if (type != null && !isCustomId(id)) return null
        val arr = o.optJSONArray("options") ?: JSONArray()
        val options = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map {
            TableOption(it.optString("id"), it.optString("name"), it.optInt("color", 0))
        }
        val name = cleanName(o.optString("name"))
        if (type != null && name.isEmpty()) return null
        return TableField(id, name, type, o.optBoolean("hidden", false), if (type?.hasOptions == true) cleanOptions(options) else emptyList(), o.optBoolean("pinned", false))
    }

    fun fieldsToJson(fields: List<TableField>): JSONArray = JSONArray().apply { fields.forEach { put(fieldToJson(it)) } }

    fun fieldsFromJson(arr: JSONArray?): List<TableField> =
        if (arr == null) emptyList() else (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(::fieldFromJson) }

    fun rowToJson(row: Map<String, String>): JSONObject = JSONObject().apply { row.forEach { (k, v) -> put(k, v) } }

    fun rowFromJson(o: JSONObject?): Map<String, String> =
        if (o == null) emptyMap() else o.keys().asSequence().associateWith { o.optString(it) }.filterValues { it.isNotEmpty() }

    fun toJson(data: TableData): JSONObject = JSONObject().put("version", 1).put("fields", fieldsToJson(data.fields))
        .put("values", JSONObject().apply { data.values.forEach { (id, row) -> if (row.isNotEmpty()) put(id.toString(), rowToJson(row)) } })

    /** Reads the file's JSON; anything unreadable falls back to the default columns. */
    fun fromJson(text: String?): TableData {
        if (text.isNullOrBlank()) return TableData(defaults())
        return runCatching {
            val o = JSONObject(text)
            val fields = normalized(fieldsFromJson(o.optJSONArray("fields")))
            val vals = o.optJSONObject("values")
            val values = HashMap<Long, Map<String, String>>()
            if (vals != null) for (k in vals.keys()) {
                val id = k.toLongOrNull() ?: continue
                val row = rowFromJson(vals.optJSONObject(k))
                if (row.isNotEmpty()) values[id] = row
            }
            TableData(fields, values)
        }.getOrDefault(TableData(defaults()))
    }

    /** Restore: custom fields the device lacks are appended (local copies win); built-ins stay as they are here. */
    fun mergedFields(local: List<TableField>, incoming: List<TableField>): List<TableField> {
        val ids = local.mapTo(HashSet()) { it.id }
        val extra = incoming.filter { !it.builtIn && it.id !in ids }
        return normalized(local + extra).let { list ->
            var customs = 0
            list.filter { it.builtIn || ++customs <= MAX_FIELDS }
        }
    }
}

/** files/table_fields.json, observed by the 表格 view. */
object TableFieldStore {
    private const val FILE = "table_fields.json"
    private val state = MutableStateFlow<TableData?>(null)

    private fun file(context: Context) = File(context.filesDir, FILE)

    fun get(context: Context): TableData = state.value ?: synchronized(this) {
        state.value ?: TableFields.fromJson(file(context).takeIf { it.isFile }?.readText()).also { state.value = it }
    }

    fun flow(context: Context): StateFlow<TableData?> { get(context); return state }

    fun update(context: Context, f: (TableData) -> TableData?): Boolean = synchronized(this) {
        val now = get(context)
        val next = f(now) ?: return false
        if (next != now) write(context, next)
        true
    }

    fun updateFields(context: Context, f: (List<TableField>) -> List<TableField>?): Boolean =
        update(context) { d -> f(d.fields)?.let { d.copy(fields = it) } }

    fun setValue(context: Context, noteId: Long, fieldId: String, raw: String) {
        update(context) { d ->
            val field = d.fields.firstOrNull { it.id == fieldId && !it.builtIn } ?: return@update null
            d.copy(values = TableFields.withValue(d.values, noteId, fieldId, TableFields.cleanValue(field.type!!, raw, field.options)))
        }
    }

    fun row(context: Context, noteId: Long): Map<String, String> = get(context).values[noteId].orEmpty()

    /** Backups: the field definitions (values travel inside each letter). */
    fun fieldsJson(context: Context): JSONArray = TableFields.fieldsToJson(get(context).fields)

    /** Restore: merges fields, then sets the restored letters' values (letter id → row). */
    fun mergeFromBackup(context: Context, fields: JSONArray?, rows: Map<Long, Map<String, String>>) {
        if (fields == null && rows.isEmpty()) return
        update(context) { d ->
            val merged = TableFields.mergedFields(d.fields, TableFields.fieldsFromJson(fields))
            val known = merged.filter { !it.builtIn }.associateBy { it.id }
            var values = d.values
            for ((noteId, row) in rows) {
                val clean = row.mapNotNull { (k, v) -> known[k]?.let { f -> TableFields.cleanValue(f.type!!, v, f.options)?.let { k to it } } }.toMap()
                values = if (clean.isEmpty()) values - noteId else values + (noteId to clean)
            }
            TableData(merged, values)
        }
    }

    private fun write(context: Context, data: TableData) {
        val f = file(context)
        val tmp = File(f.parentFile, "$FILE.tmp")
        tmp.writeText(TableFields.toJson(data).toString())
        if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
        state.value = data
    }

    internal fun resetForTests() { state.value = null }
}
