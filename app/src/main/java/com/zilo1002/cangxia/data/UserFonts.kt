package com.zilo1002.cangxia.data

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.util.UUID

/**
 * Fonts the user imported through the system file picker ("导入字体").
 *
 * Files live in app-private storage (filesDir/fonts/<uuid>.ttf|otf); the list is a small JSON index
 * next to them, so no database migration is needed. A note stores the stable id "user:<uuid>".
 * If that font is later deleted, [typefaceFor] returns null and the note renders in the default font.
 * Nothing here touches the network.
 */
object UserFontStore {
    data class UserFont(val id: String, val name: String, val file: String, val addedAt: Long)

    const val ID_PREFIX = "user:"
    const val MAX_FONT_BYTES: Long = 60L * 1024 * 1024
    private const val INDEX_FILE = "index.json"
    private val ID_REGEX = Regex("user:[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    private val FILE_REGEX = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(ttf|otf|ttc)")

    /** MIME types offered to ACTION_OPEN_DOCUMENT; many file managers label fonts as octet-stream. */
    val PICKER_MIME_TYPES: Array<String> = arrayOf(
        "font/ttf", "font/otf", "font/sfnt", "font/collection",
        "application/x-font-ttf", "application/x-font-otf", "application/font-sfnt",
        "application/vnd.ms-opentype", "application/octet-stream",
    )

    private val lock = Any()
    @Volatile private var dir: File? = null
    private val state = MutableStateFlow<List<UserFont>>(emptyList())
    private val typefaces = HashMap<String, Typeface>()

    /** The imported fonts, oldest first. Call [init] first (MainActivity does). */
    val fonts: StateFlow<List<UserFont>> = state.asStateFlow()

    fun isUserFontId(key: String): Boolean = ID_REGEX.matches(key)

    fun init(context: Context) {
        if (dir != null) return
        synchronized(lock) {
            if (dir != null) return
            val d = File(context.applicationContext.filesDir, "fonts").apply { mkdirs() }
            state.value = readIndex(d)
            dir = d
        }
    }

    fun list(context: Context): List<UserFont> {
        init(context)
        return state.value
    }

    fun fileOf(context: Context, font: UserFont): File {
        init(context)
        return File(dir!!, font.file)
    }

    /** 1.8.1: true when [typefaceFor] would still have to read the font file (imported, not loaded yet). */
    fun needsLoading(id: String): Boolean {
        if (dir == null) return false
        if (state.value.none { it.id == id }) return false
        return synchronized(typefaces) { typefaces[id] == null }
    }

    /** The loaded typeface for an imported font id, or null when it is unknown, deleted or unreadable. */
    fun typefaceFor(id: String): Typeface? {
        val d = dir ?: return null
        val font = state.value.firstOrNull { it.id == id } ?: return null
        synchronized(typefaces) { typefaces[id]?.let { return it } }
        val file = File(d, font.file)
        if (!file.isFile) return null
        val typeface = runCatching { Typeface.createFromFile(file) }.getOrNull() ?: return null
        synchronized(typefaces) { typefaces[id] = typeface }
        return typeface
    }

    /**
     * Copies the font at [uri] into app storage after checking it really is a TrueType/OpenType font
     * that Android can load. Throws IllegalArgumentException with a user-facing message otherwise.
     */
    suspend fun import(context: Context, uri: Uri): UserFont = withContext(Dispatchers.IO) {
        init(context)
        val d = dir!!
        val resolver = context.contentResolver
        var displayName = ""
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) displayName = c.getString(0).orEmpty()
            }
        }
        val temp = File(d, "import-${UUID.randomUUID()}.tmp")
        try {
            val input = resolver.openInputStream(uri) ?: throw IllegalArgumentException(tr(R.string.error_cannot_read_selected))
            input.use { src ->
                temp.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val n = src.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > MAX_FONT_BYTES) throw IllegalArgumentException(tr(R.string.font_too_large))
                        out.write(buffer, 0, n)
                    }
                }
            }
            val header = ByteArray(4)
            RandomAccessFile(temp, "r").use { raf ->
                if (raf.length() < 12) throw IllegalArgumentException(tr(R.string.font_not_valid))
                raf.readFully(header)
            }
            val kind = sniffFontKind(header) ?: throw IllegalArgumentException(
                if (header.contentEquals("wOFF".toByteArray()) || header.contentEquals("wOF2".toByteArray())) {
                    tr(R.string.font_woff_unsupported)
                } else {
                    tr(R.string.font_not_valid_ext)
                },
            )
            checkLoadable(temp)
            val name = (runCatching { readFontName(temp) }.getOrNull()
                ?: displayName.substringBeforeLast('.').trim())
                .ifBlank { tr(R.string.font_tab_mine) }
                .take(40)
            val uuid = UUID.randomUUID().toString()
            val fileName = "$uuid.$kind"
            val target = File(d, fileName)
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
            }
            val font = UserFont(ID_PREFIX + uuid, name, fileName, System.currentTimeMillis())
            synchronized(lock) {
                val next = state.value + font
                writeIndex(d, next)
                state.value = next
            }
            font
        } finally {
            temp.delete()
        }
    }

    /** Deletes an imported font. Notes that used it keep their id and render in the default font. */
    suspend fun delete(context: Context, id: String) = withContext(Dispatchers.IO) {
        init(context)
        val d = dir!!
        synchronized(lock) {
            val font = state.value.firstOrNull { it.id == id } ?: return@withContext
            val next = state.value.filterNot { it.id == id }
            writeIndex(d, next)
            state.value = next
            File(d, font.file).delete()
        }
        synchronized(typefaces) { typefaces.remove(id) }
    }

    /**
     * Restores a font from a backup under its original id so notes that reference it render again.
     * Returns false (and leaves nothing behind) when the id is already installed or the data is not a font.
     */
    internal fun installFromBackup(context: Context, id: String, name: String, source: File): Boolean {
        init(context)
        val d = dir!!
        if (!isUserFontId(id) || !source.isFile || source.length() !in 12..MAX_FONT_BYTES) return false
        if (state.value.any { it.id == id }) return false
        val header = ByteArray(4)
        RandomAccessFile(source, "r").use { it.readFully(header) }
        val kind = sniffFontKind(header) ?: return false
        val fileName = "${id.removePrefix(ID_PREFIX)}.$kind"
        val target = File(d, fileName)
        return try {
            source.copyTo(target, overwrite = true)
            synchronized(lock) {
                val next = state.value + UserFont(id, name.ifBlank { tr(R.string.font_tab_mine) }.take(40), fileName, System.currentTimeMillis())
                writeIndex(d, next)
                state.value = next
            }
            true
        } catch (failure: Exception) {
            target.delete()
            false
        }
    }

    /** Tests only: forget the cached directory so a new test's filesDir is used. */
    internal fun resetForTests() {
        synchronized(lock) {
            dir = null
            state.value = emptyList()
        }
        synchronized(typefaces) { typefaces.clear() }
    }

    /** "ttf" / "otf" / "ttc" for an sfnt header, null for anything else (including WOFF/WOFF2). */
    fun sniffFontKind(header: ByteArray): String? {
        if (header.size < 4) return null
        val tag = String(header, 0, 4, Charsets.ISO_8859_1)
        return when {
            header[0] == 0.toByte() && header[1] == 1.toByte() && header[2] == 0.toByte() && header[3] == 0.toByte() -> "ttf"
            tag == "true" -> "ttf"
            tag == "OTTO" -> "otf"
            tag == "ttcf" -> "ttc"
            else -> null
        }
    }

    private fun checkLoadable(file: File) {
        val loaded = try {
            if (Build.VERSION.SDK_INT >= 29) {
                // Throws when the font tables cannot be parsed.
                android.graphics.fonts.Font.Builder(file).build()
            }
            Typeface.Builder(file).build()
        } catch (e: Exception) {
            null
        }
        if (loaded == null) throw IllegalArgumentException(tr(R.string.font_cannot_load))
    }

    /**
     * Reads a human-readable family name from the font's `name` table: the Chinese name when there is one,
     * otherwise English, otherwise any Unicode name. Returns null when the table is missing or malformed.
     */
    fun readFontName(file: File): String? = RandomAccessFile(file, "r").use { raf ->
        val length = raf.length()
        fun u16(pos: Long): Int { raf.seek(pos); return raf.readUnsignedShort() }
        fun u32(pos: Long): Long { raf.seek(pos); return raf.readInt().toLong() and 0xFFFFFFFFL }
        var base = 0L
        raf.seek(0)
        val head = ByteArray(4).also { raf.readFully(it) }
        if (String(head, Charsets.ISO_8859_1) == "ttcf") base = u32(12)
        if (base + 12 > length) return null
        val numTables = u16(base + 4)
        if (numTables !in 1..200) return null
        var nameOffset = -1L
        for (i in 0 until numTables) {
            val rec = base + 12 + i * 16L
            if (rec + 16 > length) return null
            raf.seek(rec)
            val tag = ByteArray(4).also { raf.readFully(it) }
            if (String(tag, Charsets.ISO_8859_1) == "name") { nameOffset = u32(rec + 8); break }
        }
        if (nameOffset < 0 || nameOffset + 6 > length) return null
        val count = u16(nameOffset + 2)
        val stringBase = nameOffset + u16(nameOffset + 4)
        var best: String? = null
        var bestScore = -1
        for (i in 0 until minOf(count, 2000)) {
            val rec = nameOffset + 6 + i * 12L
            if (rec + 12 > length) break
            val platform = u16(rec)
            val encoding = u16(rec + 2)
            val language = u16(rec + 4)
            val nameId = u16(rec + 6)
            val len = u16(rec + 8)
            val off = u16(rec + 10)
            if (nameId != 1 && nameId != 16) continue
            val unicode = platform == 0 || (platform == 3 && (encoding == 1 || encoding == 10))
            if (!unicode || len == 0 || len % 2 != 0 || stringBase + off + len > length) continue
            val langScore = when {
                platform == 3 && language == 0x0804 -> 30
                platform == 3 && (language == 0x0404 || language == 0x0C04 || language == 0x1004 || language == 0x1404) -> 25
                platform == 3 && language == 0x0409 -> 20
                else -> 10
            }
            val score = langScore + if (nameId == 16) 1 else 0
            if (score <= bestScore) continue
            raf.seek(stringBase + off)
            val bytes = ByteArray(len).also { raf.readFully(it) }
            val text = String(bytes, Charsets.UTF_16BE).trim()
            if (text.isNotBlank()) { best = text; bestScore = score }
        }
        best
    }

    private fun readIndex(d: File): List<UserFont> {
        val file = File(d, INDEX_FILE)
        if (!file.isFile) return emptyList()
        return runCatching {
            val array = JSONArray(file.readText())
            (0 until array.length()).mapNotNull { i ->
                val o = array.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id")
                val name = o.optString("file")
                if (!isUserFontId(id) || !FILE_REGEX.matches(name)) return@mapNotNull null
                UserFont(id, o.optString("name").ifBlank { tr(R.string.font_tab_mine) }, name, o.optLong("addedAt"))
            }.distinctBy { it.id }
        }.getOrDefault(emptyList())
    }

    private fun writeIndex(d: File, fonts: List<UserFont>) {
        val array = JSONArray()
        fonts.forEach { array.put(JSONObject().put("id", it.id).put("name", it.name).put("file", it.file).put("addedAt", it.addedAt)) }
        val tmp = File(d, "$INDEX_FILE.tmp")
        tmp.writeText(array.toString())
        if (!tmp.renameTo(File(d, INDEX_FILE))) {
            File(d, INDEX_FILE).writeText(array.toString())
            tmp.delete()
        }
    }
}
