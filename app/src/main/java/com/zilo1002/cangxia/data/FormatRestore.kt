package com.zilo1002.cangxia.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.util.tr
import java.util.UUID
import java.util.zip.ZipInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer

/**
 * 2.5.1.7: restore dispatch for zip / epub / pdf backups.
 * Zip keeps the full-fidelity BackupManager path (old backups included).
 * Epub/pdf always create NEW notes (never overwrite): title, paragraphs in
 * order, images, time are restored; tags and warehouse come from the
 * metadata our own exports embed, falling back to All Records.
 */
object FormatRestore {

    suspend fun inspectAny(context: Context, db: AppDatabase, source: Uri): BackupManager.Summary {
        val bytes = readBytes(context, source)
        val name = displayName(context, source)
        // 2.5.2.8: only an actual Cangxia backup zip goes through the backup path (and its
        // manifest check). A single Word/EPUB/TXT/Markdown file is parsed by its own type,
        // and a file that is none of those is reported as unsupported instead of being
        // mistaken for a damaged backup.
        if (classify(bytes, name) == ImportKind.BACKUP_ZIP || classify(bytes, name) == ImportKind.BACKUP_LIKE) {
            return BackupManager.inspect(context, db, source)
        }
        val notes = parseTyped(bytes, name, context.getString(R.string.import_note))
        return BackupManager.Summary(
            formatVersion = 3,
            noteCount = notes.size,
            mediaCount = notes.sumOf { it.images.size },
            conflictCount = 0,
        )
    }

    suspend fun restoreAny(
        context: Context,
        db: AppDatabase,
        source: Uri,
        replaceConflicts: Boolean = false,
    ): BackupManager.RestoreResult {
        val bytes = readBytes(context, source)
        val name = displayName(context, source)
        val fallbackTitle = context.getString(R.string.import_note)
        // 2.5.2.8: backup zips keep the full-fidelity manifest path; every other supported
        // single file is parsed by type here, never falling through to the manifest check.
        if (classify(bytes, name) == ImportKind.BACKUP_ZIP || classify(bytes, name) == ImportKind.BACKUP_LIKE) {
            return BackupManager.restore(context, db, source, replaceConflicts)
        }
        val restored = parseTyped(bytes, name, fallbackTitle)
        var imported = 0
        db.withTransaction {
            val warehouses = db.warehouseDao().getAllOnce()
            for (r in restored) {
                val now = System.currentTimeMillis()
                val createdAt = r.createdAt.takeIf { it > 0L } ?: now
                val imageByName = r.images.toMap()
                val body = StringBuilder()
                val pending = mutableListOf<PendingAttachment>()
                fun appendImage(name: String, bytes: ByteArray) {
                    val suffix = name.substringAfterLast('.', "").lowercase().ifBlank { "jpg" }
                    val stored = MediaFiles.saveBytes(context, bytes, suffix)
                    val kind = if (suffix == "gif" || bytes.size >= 6 && String(bytes, 0, 3, Charsets.US_ASCII).startsWith("GIF")) "gif" else "photo"
                    val anchor = UUID.randomUUID().toString().replace("-", "").take(12)
                    pending += PendingAttachment(kind = kind, path = stored, extra = "anchor=$anchor", position = pending.size)
                    body.append(InlineMediaAnchors.token(kind, anchor)).append('\n')
                }
                val seenImages = mutableSetOf<String>()
                for (p in r.paragraphs) {
                    if (p.startsWith(EpubCodec.IMG_PREFIX)) {
                        val name = p.removePrefix(EpubCodec.IMG_PREFIX)
                        val bytes = imageByName[name]
                        if (bytes != null && seenImages.add(name)) appendImage(name, bytes)
                    } else if (p == EpubCodec.DIVIDER) {
                        body.append('\n')
                    } else {
                        body.append(p).append("\n\n")
                    }
                }
                for ((name, bytes) in r.images) {
                    if (seenImages.add(name)) appendImage(name, bytes)
                }
                val note = Note(
                    title = r.title.ifBlank { fallbackTitle },
                    body = body.toString().trim('\n'),
                    envelopeStyle = "plain",
                    createdAt = createdAt,
                    updatedAt = now,
                    tags = r.tags,
                    warehouseId = resolveWarehouseId(warehouses, r.warehousePath),
                )
                val noteId = db.noteDao().insert(note)
                pending.forEachIndexed { i, p ->
                    db.attachmentDao().insert(Attachment(noteId = noteId, kind = p.kind, path = p.path, extra = p.extra, position = i, createdAt = createdAt))
                }
                imported++
            }
        }
        return BackupManager.RestoreResult(imported = imported, skipped = 0, replaced = 0)
    }

    /** Warehouse path "Root" or "Root/Child" -> id, or 0 (All Records) when not found. */
    fun resolveWarehouseId(warehouses: List<Warehouse>, path: String): Long {
        val parts = path.split('/').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return 0L
        val root = warehouses.firstOrNull { it.parentId == 0L && it.name == parts[0] }
            ?: warehouses.firstOrNull { it.name == parts[parts.size - 1] }
            ?: return 0L
        if (parts.size == 1) return root.id
        return warehouses.firstOrNull { it.parentId == root.id && it.name == parts[1] }?.id ?: root.id
    }

    /**
     * 2.5.2.8 import classification by content first (magic/zip entries), extension second.
     * BACKUP_LIKE is a zip that looks like a Cangxia backup (media entries) but has no
     * manifest.json: it still goes to BackupManager so a genuinely damaged backup reports
     * as a backup problem, while unrelated single files never reach the manifest check.
     */
    internal enum class ImportKind { BACKUP_ZIP, BACKUP_LIKE, PDF, EPUB, DOCX, PLAIN_TEXT, LEGACY_DOC, UNKNOWN }

    internal fun classify(bytes: ByteArray, name: String): ImportKind {
        val ext = name.substringAfterLast('.', "").lowercase()
        if (ext == "doc") return ImportKind.LEGACY_DOC // Legacy binary .doc is not OOXML.
        if (bytes.size >= 5 && String(bytes, 0, 5, Charsets.US_ASCII) == "%PDF-") return ImportKind.PDF
        val entries = zipEntryNames(bytes)
        if ("META-INF/container.xml" in entries) return ImportKind.EPUB
        if ("word/document.xml" in entries) return ImportKind.DOCX
        if ("manifest.json" in entries) return ImportKind.BACKUP_ZIP
        if (entries.any { it.startsWith("media/") }) return ImportKind.BACKUP_LIKE
        if (ext in setOf("txt", "md", "markdown", "text")) return ImportKind.PLAIN_TEXT
        if (looksLikePlainText(bytes)) return ImportKind.PLAIN_TEXT
        return ImportKind.UNKNOWN
    }

    private fun zipEntryNames(bytes: ByteArray): Set<String> {
        if (bytes.size < 4 || bytes[0] != 0x50.toByte() || bytes[1] != 0x4B.toByte()) return emptySet()
        return runCatching {
            ZipInputStream(bytes.inputStream()).use { zip ->
                val names = mutableSetOf<String>()
                var e = zip.nextEntry
                while (e != null) {
                    names += e.name
                    zip.closeEntry(); e = zip.nextEntry
                }
                names
            }
        }.getOrDefault(emptySet())
    }

    private fun looksLikePlainText(bytes: ByteArray): Boolean {
        if (bytes.isEmpty() || bytes.size > 12 * 1024 * 1024) return false
        val text = runCatching { Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString() }.getOrNull() ?: return false
        return text.isNotBlank() && text.none { it == '\u0000' }
    }

    private fun importParseError(): String =
        runCatching { tr(R.string.import_err_parse) }.getOrDefault("Could not read this file. It may be damaged or in an unexpected format.")

    private fun importUnsupportedError(): String =
        runCatching { tr(R.string.import_err_unsupported) }.getOrDefault("This file type is not supported for import.")

    /**
     * Parse a single (non-backup) imported file by its classified type. Recognised files
     * that fail to parse throw a parse error; unrecognised files throw an unsupported-file
     * error. Neither is ever reported as a missing backup manifest.
     */
    internal fun parseTyped(bytes: ByteArray, name: String, fallbackTitle: String = "Imported note"): List<RestoredNote> =
        when (classify(bytes, name)) {
            ImportKind.PDF -> runCatching { PdfTextCodec.parsePdf(bytes) }.getOrNull()?.takeIf { it.isNotEmpty() }
                ?: error(importParseError())
            ImportKind.EPUB -> runCatching { EpubCodec.parseEpub(bytes) }.getOrNull()?.takeIf { it.isNotEmpty() }
                ?: error(importParseError())
            ImportKind.DOCX -> runCatching { parseDocx(bytes, name, fallbackTitle) }.getOrNull()
                ?.takeIf { note -> note.paragraphs.any { it.isNotBlank() } }
                ?.let { listOf(it) }
                ?: error(importParseError())
            ImportKind.PLAIN_TEXT -> parsePlainText(bytes, name, fallbackTitle) ?: error(importParseError())
            ImportKind.LEGACY_DOC, ImportKind.UNKNOWN -> error(importUnsupportedError())
            ImportKind.BACKUP_ZIP, ImportKind.BACKUP_LIKE -> error(importParseError())
        }

    internal fun parseAny(bytes: ByteArray, name: String, fallbackTitle: String = "Imported note"): List<RestoredNote>? {
        return when (classify(bytes, name)) {
            ImportKind.LEGACY_DOC, ImportKind.BACKUP_ZIP, ImportKind.BACKUP_LIKE, ImportKind.UNKNOWN -> null
            ImportKind.PDF -> runCatching { PdfTextCodec.parsePdf(bytes) }.getOrNull()
            ImportKind.EPUB -> runCatching { EpubCodec.parseEpub(bytes) }.getOrNull()
            ImportKind.DOCX -> runCatching { listOf(parseDocx(bytes, name, fallbackTitle)) }.getOrNull()
            ImportKind.PLAIN_TEXT -> parsePlainText(bytes, name, fallbackTitle)
        }
    }

    private fun displayName(context: Context, uri: Uri): String {
        var name = uri.lastPathSegment.orEmpty().substringAfterLast('/')
        runCatching { context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) name = it.getString(0) ?: name } }
        return name
    }

    private fun parsePlainText(bytes: ByteArray, name: String, fallbackTitle: String): List<RestoredNote>? {
        if (bytes.isEmpty() || bytes.size > 12 * 1024 * 1024) return null
        val text = runCatching { Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString() }.getOrNull() ?: return null
        if (text.isBlank() || text.any { it == '\u0000' }) return null
        val filename = name.substringBeforeLast('.', name).ifBlank { fallbackTitle }
        val lines = text.replace("\r\n", "\n").replace('\r', '\n').lines()
        val heading = lines.firstOrNull { it.isNotBlank() }?.takeIf { it.trimStart().startsWith("# ") }
        val title = heading?.trimStart()?.removePrefix("# ")?.trim()?.ifBlank { filename } ?: filename
        val body = if (heading != null) text.replaceFirst(Regex("(?m)^\\s*#\\s+.*(?:\\n|$)"), "").trimStart() else text
        return listOf(RestoredNote(title = title, paragraphs = body.split(Regex("\\n{2,}"))))
    }


    private fun percentDecodePath(value: String): String {
        val out = java.io.ByteArrayOutputStream()
        var i = 0
        while (i < value.length) {
            val c = value[i]
            val hex = if (c == '%' && i + 2 < value.length) value.substring(i + 1, i + 3).toIntOrNull(16) else null
            if (hex != null) {
                out.write(hex); i += 3
            } else {
                out.write(c.toString().toByteArray(Charsets.UTF_8)); i++
            }
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun resolveDocxTarget(target: String): String {
        val t = percentDecodePath(target.trim()).removePrefix("/")
        return when {
            t.startsWith("word/") -> t
            t.startsWith("../") -> "word/" + t.removePrefix("../")
            else -> "word/$t"
        }
    }

    private fun parseDocx(bytes: ByteArray, name: String, fallbackTitle: String): RestoredNote {
        // 2.5.2.8: read the whole package once so embedded pictures can travel with the
        // text (Word documents from other apps carry images in word/media/, reached
        // through word/_rels/document.xml.rels). Text-only documents behave as before.
        val entries = LinkedHashMap<String, ByteArray>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) entries[entry.name] = zip.readBytes()
                zip.closeEntry(); entry = zip.nextEntry
            }
        }
        val xml = entries["word/document.xml"] ?: error("Word document has no text")
        val rels = mutableMapOf<String, String>()
        entries["word/_rels/document.xml.rels"]?.toString(Charsets.UTF_8)?.let { relsXml ->
            Regex("<Relationship[^>]*>").findAll(relsXml).forEach { tagMatch ->
                val tag = tagMatch.value
                val id = Regex("\\bId\\s*=\\s*\"([^\"]+)\"").find(tag)?.groupValues?.get(1)
                val target = Regex("\\bTarget\\s*=\\s*\"([^\"]+)\"").find(tag)?.groupValues?.get(1)
                if (!id.isNullOrBlank() && !target.isNullOrBlank()) rels[id] = resolveDocxTarget(target)
            }
        }
        val paragraphs = mutableListOf<String>()
        val images = mutableListOf<Pair<String, ByteArray>>()
        val current = StringBuilder()
        var inText = false
        fun flushParagraph() {
            if (current.isNotEmpty()) paragraphs += current.toString()
            current.setLength(0)
        }
        val factory = javax.xml.parsers.SAXParserFactory.newInstance().apply {
            isNamespaceAware = true
            setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING, true)
        }
        factory.newSAXParser().parse(ByteArrayInputStream(xml), object : org.xml.sax.helpers.DefaultHandler() {
            private fun local(qName: String, localName: String) = localName.ifBlank { qName.substringAfter(':') }
            override fun startElement(uri: String?, localName: String?, qName: String?, attributes: org.xml.sax.Attributes?) {
                when (local(qName.orEmpty(), localName.orEmpty())) {
                    "t" -> inText = true
                    "tab" -> current.append('\t')
                    "br" -> current.append('\n')
                    "blip" -> {
                        val embed = attributes?.let { attrs ->
                            (0 until attrs.length).firstOrNull { index ->
                                local(attrs.getQName(index), attrs.getLocalName(index)) == "embed"
                            }?.let { attrs.getValue(it) }
                        }
                        val entryName = embed?.let { rels[it] }
                        val imageBytes = entryName?.let { entries[it] }
                        if (entryName != null && imageBytes != null) {
                            flushParagraph()
                            val imageName = entryName.substringAfterLast('/')
                            if (images.none { it.first == imageName }) images += imageName to imageBytes
                            paragraphs += EpubCodec.IMG_PREFIX + imageName
                        }
                    }
                }
            }
            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inText) current.append(ch, start, length)
            }
            override fun endElement(uri: String?, localName: String?, qName: String?) {
                when (local(qName.orEmpty(), localName.orEmpty())) {
                    "t" -> inText = false
                    "p" -> flushParagraph()
                }
            }
        })
        flushParagraph()
        val title = name.substringBeforeLast('.', name).ifBlank { fallbackTitle }
        return RestoredNote(title = title, paragraphs = paragraphs, images = images)
    }


    private fun readBytes(context: Context, source: Uri): ByteArray =
        context.contentResolver.openInputStream(source)?.readBytes() ?: error("cannot read source")
}
