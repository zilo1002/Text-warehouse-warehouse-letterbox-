package com.zilo1002.cangxia.data.templates

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 2.2.3 新建文件夹: a folder the writer made on the market's shelf. It only groups templates (built-in ones and
 * the writer's own, by id); deleting it never touches a template or a letter. A template may sit in several folders.
 * 收藏 and 最近使用 are not [UserFolder]s: they stay built-in with fixed names.
 */
data class UserFolder(
    /** "d…", never "favorites" / "recent". */
    val id: String,
    val name: String,
    /** The templates in the folder, in the writer's order. */
    val templateIds: List<String>,
    val createdAt: Long,
    val updatedAt: Long,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("name", name).put("createdAt", createdAt).put("updatedAt", updatedAt)
        .put("templates", JSONArray().apply { templateIds.forEach { put(it) } })

    companion object {
        fun fromJson(o: JSONObject): UserFolder? {
            val id = o.optString("id")
            if (!UserFolders.isFolderId(id)) return null
            val name = UserFolders.cleanName(o.optString("name"))
            if (name.isEmpty()) return null
            val arr = o.optJSONArray("templates") ?: JSONArray()
            val ids = (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotEmpty() }.distinct()
            return UserFolder(id, name, ids, o.optLong("createdAt"), o.optLong("updatedAt"))
        }
    }
}

/** What a typed folder name amounts to. */
enum class FolderNameCheck { OK, EMPTY, DUPLICATE, FULL }

/** The rules and list moves of the writer's folders, kept free of Android so they can be tested. */
object UserFolders {
    /** Characters (code points) a folder name may hold. */
    const val MAX_NAME = 12
    const val MAX_FOLDERS = 50

    fun isFolderId(id: String): Boolean = id.length in 2..40 && id[0] == 'd' && id.drop(1).all { it.isLetterOrDigit() }

    fun newId(now: Long = System.currentTimeMillis()): String =
        "d" + now.toString(36) + (0 until 3).map { "abcdefghijklmnopqrstuvwxyz0123456789"[(Math.random() * 36).toInt()] }.joinToString("")

    /** At most [MAX_NAME] characters, counted as code points so an emoji is never cut in half. */
    fun limit(raw: String): String {
        val n = raw.codePointCount(0, raw.length)
        return if (n <= MAX_NAME) raw else raw.substring(0, raw.offsetByCodePoints(0, MAX_NAME))
    }

    /** A name as it is kept: one line, spaces collapsed, trimmed, at most [MAX_NAME] characters. */
    fun cleanName(raw: String): String =
        limit(raw.replace(Regex("[\\r\\n\\t]"), " ").replace(Regex("\\s+"), " ").trim()).trim()

    /**
     * Whether [raw] can name a folder: not blank, and not the name of another folder (ignoring case and spaces at
     * the ends) or of a built-in one ([reserved], e.g. 收藏 / 最近使用 in the current language). [selfId] is the
     * folder being renamed; keeping its own name is fine.
     */
    fun check(raw: String, folders: List<UserFolder>, reserved: Collection<String> = emptyList(), selfId: String? = null): FolderNameCheck {
        val name = cleanName(raw)
        if (name.isEmpty()) return FolderNameCheck.EMPTY
        val key = name.lowercase()
        if (reserved.any { cleanName(it).lowercase() == key }) return FolderNameCheck.DUPLICATE
        if (folders.any { it.id != selfId && it.name.lowercase() == key }) return FolderNameCheck.DUPLICATE
        if (selfId == null && folders.size >= MAX_FOLDERS) return FolderNameCheck.FULL
        return FolderNameCheck.OK
    }

    /** A new folder at the end of the shelf, or null when [check] says no. */
    fun created(folders: List<UserFolder>, id: String, name: String, now: Long, reserved: Collection<String> = emptyList()): List<UserFolder>? {
        if (check(name, folders, reserved) != FolderNameCheck.OK) return null
        return folders + UserFolder(id, cleanName(name), emptyList(), now, now)
    }

    fun renamed(folders: List<UserFolder>, id: String, name: String, now: Long, reserved: Collection<String> = emptyList()): List<UserFolder>? {
        if (folders.none { it.id == id }) return null
        if (check(name, folders, reserved, selfId = id) != FolderNameCheck.OK) return null
        val clean = cleanName(name)
        return folders.map { if (it.id == id && it.name != clean) it.copy(name = clean, updatedAt = now) else it }
    }

    /** Only the grouping goes; the templates in it stay where they are. */
    fun deleted(folders: List<UserFolder>, id: String): List<UserFolder> = folders.filter { it.id != id }

    /** The folder tile moved [delta] places on the shelf (clamped to the ends). */
    fun folderMoved(folders: List<UserFolder>, id: String, delta: Int): List<UserFolder> {
        val from = folders.indexOfFirst { it.id == id }
        if (from < 0) return folders
        val to = (from + delta).coerceIn(0, folders.size - 1)
        if (to == from) return folders
        return folders.toMutableList().apply { add(to, removeAt(from)) }
    }

    private fun change(folders: List<UserFolder>, id: String, now: Long, f: (List<String>) -> List<String>): List<UserFolder> =
        folders.map { if (it.id != id) it else f(it.templateIds).let { next -> if (next == it.templateIds) it else it.copy(templateIds = next, updatedAt = now) } }

    /** [templateId] put first in the folder; a template already there keeps its place. */
    fun added(folders: List<UserFolder>, folderId: String, templateId: String, now: Long): List<UserFolder> =
        change(folders, folderId, now) { if (templateId in it) it else listOf(templateId) + it }

    fun removed(folders: List<UserFolder>, folderId: String, templateId: String, now: Long): List<UserFolder> =
        change(folders, folderId, now) { it - templateId }

    /** 上移 / 下移 inside a folder. */
    fun templateMoved(folders: List<UserFolder>, folderId: String, templateId: String, delta: Int, now: Long): List<UserFolder> =
        change(folders, folderId, now) { list ->
            val from = list.indexOf(templateId)
            if (from < 0) list else {
                val to = (from + delta).coerceIn(0, list.size - 1)
                if (to == from) list else list.toMutableList().apply { removeAt(from); add(to, templateId) }
            }
        }

    /** A deleted template leaves every folder. */
    fun forgotten(folders: List<UserFolder>, templateId: String, now: Long): List<UserFolder> =
        folders.map { if (templateId in it.templateIds) it.copy(templateIds = it.templateIds - templateId, updatedAt = now) else it }

    /**
     * Restore: folders from a backup join the ones here. One with the same id is replaced only when the backup's copy
     * is newer; new ones go to the end of the shelf. A name the shelf already uses gets " 2", " 3" … so names stay
     * unique. Returns the merged list and how many folders were added or updated.
     */
    fun merged(current: List<UserFolder>, incoming: List<UserFolder>): Pair<List<UserFolder>, Int> {
        val out = current.toMutableList()
        var changed = 0
        for (f in incoming) {
            val at = out.indexOfFirst { it.id == f.id }
            if (at >= 0 && f.updatedAt <= out[at].updatedAt) continue
            if (at < 0 && out.size >= MAX_FOLDERS) continue
            val others = out.filter { it.id != f.id }
            val name = uniqueName(f.name, others)
            val next = f.copy(name = name)
            if (at < 0) out += next else out[at] = next
            changed++
        }
        return out to changed
    }

    private fun uniqueName(name: String, others: List<UserFolder>): String {
        val taken = others.map { it.name.lowercase() }.toSet()
        if (name.lowercase() !in taken) return name
        var n = 2
        while (true) {
            val suffix = " $n"
            val base = limit(name).let { b -> if (b.codePointCount(0, b.length) + suffix.length > MAX_NAME) b.substring(0, b.offsetByCodePoints(0, MAX_NAME - suffix.length)) else b }
            val candidate = base.trim() + suffix
            if (candidate.lowercase() !in taken) return candidate
            n++
        }
    }
}

/** The writer's folders, kept in files/template_folders.json (shelf order) and carried in backups. */
object UserFolderStore {
    private const val FILE = "template_folders.json"

    @Volatile private var cache: List<UserFolder>? = null

    private fun file(context: Context) = File(context.filesDir, FILE)

    fun list(context: Context): List<UserFolder> = cache ?: synchronized(this) {
        cache ?: read(file(context)).also { cache = it }
    }

    fun get(context: Context, id: String): UserFolder? = list(context).firstOrNull { it.id == id }

    private inline fun update(context: Context, f: (List<UserFolder>) -> List<UserFolder>?): Boolean = synchronized(this) {
        val now = list(context)
        val next = f(now) ?: return false
        if (next != now) write(context, next)
        true
    }

    /** The new folder, or null when the name is empty, taken, or the shelf is full. */
    fun create(context: Context, name: String, reserved: Collection<String> = emptyList(), now: Long = System.currentTimeMillis()): UserFolder? {
        val id = UserFolders.newId(now)
        return if (update(context) { UserFolders.created(it, id, name, now, reserved) }) get(context, id) else null
    }

    fun rename(context: Context, id: String, name: String, reserved: Collection<String> = emptyList(), now: Long = System.currentTimeMillis()): Boolean =
        update(context) { UserFolders.renamed(it, id, name, now, reserved) }

    fun delete(context: Context, id: String) { update(context) { UserFolders.deleted(it, id) } }
    fun moveFolder(context: Context, id: String, delta: Int) { update(context) { UserFolders.folderMoved(it, id, delta) } }
    fun add(context: Context, folderId: String, templateId: String, now: Long = System.currentTimeMillis()) {
        update(context) { UserFolders.added(it, folderId, templateId, now) }
    }
    fun remove(context: Context, folderId: String, templateId: String, now: Long = System.currentTimeMillis()) {
        update(context) { UserFolders.removed(it, folderId, templateId, now) }
    }
    fun moveTemplate(context: Context, folderId: String, templateId: String, delta: Int, now: Long = System.currentTimeMillis()) {
        update(context) { UserFolders.templateMoved(it, folderId, templateId, delta, now) }
    }
    fun forgetTemplate(context: Context, templateId: String, now: Long = System.currentTimeMillis()) {
        update(context) { UserFolders.forgotten(it, templateId, now) }
    }

    fun toJsonArray(context: Context): JSONArray = JSONArray().apply { list(context).forEach { put(it.toJson()) } }

    /** Restore: merge by id, the newer copy wins (see [UserFolders.merged]). Returns how many were added or updated. */
    fun mergeFromBackup(context: Context, arr: JSONArray?): Int = synchronized(this) {
        if (arr == null || arr.length() == 0) return 0
        val incoming = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(UserFolder::fromJson) }
        val (next, changed) = UserFolders.merged(list(context), incoming)
        if (changed > 0) write(context, next)
        changed
    }

    private fun read(f: File): List<UserFolder> = runCatching {
        if (!f.isFile) return emptyList()
        val arr = JSONObject(f.readText()).optJSONArray("folders") ?: JSONArray()
        (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(UserFolder::fromJson) }.distinctBy { it.id }
    }.getOrDefault(emptyList())

    private fun write(context: Context, list: List<UserFolder>) {
        val f = file(context)
        val tmp = File(f.parentFile, "$FILE.tmp")
        tmp.writeText(JSONObject().put("version", 1).put("folders", JSONArray().apply { list.forEach { put(it.toJson()) } }).toString())
        if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
        cache = list
    }

    /** Tests: forget the in-memory copy. */
    internal fun resetForTests() { cache = null }
}
