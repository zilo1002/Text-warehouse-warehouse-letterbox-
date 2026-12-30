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
import kotlinx.coroutines.CancellationException

/**
 * 2.5.1.7: restore dispatch for zip / epub / pdf backups.
 * Zip keeps the full-fidelity BackupManager path (old backups included).
 * Epub/pdf always create NEW notes (never overwrite): title, paragraphs in
 * order, images, time are restored; tags and warehouse come from the
 * metadata our own exports embed, falling back to All Records.
 */
object FormatRestore {

    // 2.5.2.9: single-file import failures carry their own category so the UI can tell
    // "could not open the file" / "unsupported type" / "could not parse" / "could not save"
    // apart instead of wrapping every import problem as a damaged backup.
    enum class ImportErrorKind { READ, UNSUPPORTED, PARSE, SAVE }

    internal class ImportException(val kind: ImportErrorKind, message: String) : IllegalStateException(message)

    private const val MAX_PLAIN_TEXT_BYTES = 32 * 1024 * 1024

    // 2.5.2.9: the document picker is only a first filter. Real-world exports arrive with
    // variant MIME types (or a generic/octet-stream type), so the wildcard stays and
    // classify() by content + extension decides what the file actually is.
    internal val IMPORT_MIME_TYPES = arrayOf(
        "application/zip",
        "application/x-zip-compressed",
        "application/pdf",
        "application/epub+zip",
        "application/x-epub+zip",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/msword",
        "text/plain",
        "text/markdown",
        "text/x-markdown",
        "application/octet-stream",
        "*/*",
    )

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
        try {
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
                    } else if (p.startsWith(EpubCodec.TABLE_PREFIX)) {
                        val encoded = p.removePrefix(EpubCodec.TABLE_PREFIX)
                        val decoded = NoteTableData.decode(encoded)
                        if (decoded != null) {
                            // Jin: imported tables keep their original layout — a normal
                            // full-width table with following text below, never the
                            // beside-writing （四周式） layout manual inserts get.
                            val fullWidth = decoded.copy(
                                widthFraction = NoteTableData.MAX_WIDTH_FRACTION,
                            ).encode()
                            val anchor = UUID.randomUUID().toString().replace("-", "").take(12)
                            pending += PendingAttachment(kind = "table", path = "", extra = "$fullWidth|anchor=$anchor", position = pending.size)
                            body.append(InlineMediaAnchors.token("table", anchor)).append('\n')
                        }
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
                    // 2.5.4: imported files take the same default paper as new letters / diaries (A3).
                    // Only this new-note default changes; saved notes and old backups keep their paper.
                    foldPaperSize = "original", // imported letters default to 原版输出, like new letters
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
        } catch (e: CancellationException) {
            throw e
        } catch (e: ImportException) {
            throw e
        } catch (e: Exception) {
            throw ImportException(ImportErrorKind.SAVE, importSaveError())
        }
        return BackupManager.RestoreResult(imported = imported, skipped = 0, replaced = 0)
    }

    // 2.5.5.1: one picker selection can carry several files. planBatch separates backup zips
    // (which keep the single-backup manifest/conflict semantics) from single-file imports;
    // restoreSinglesBatch then imports each single file on its own so one bad file never
    // stops the rest, and every failure keeps its file name and categorized reason.
    data class BatchImportItem(val source: Uri, val name: String, val kind: ImportKind)

    data class ImportFailure(val name: String, val kind: ImportErrorKind, val message: String, val source: Uri? = null)

    data class BatchPlan(
        val singles: List<BatchImportItem>,
        val backups: List<BatchImportItem>,
        val failures: List<ImportFailure>,
    )

    data class BatchSinglesOutcome(
        val importedFiles: Int,
        val importedNotes: Int,
        val failures: List<ImportFailure>,
    )

    enum class BatchBackupAction { NONE, RESTORE_ONE, SKIP_MULTIPLE }

    internal fun batchBackupAction(backupCount: Int): BatchBackupAction = when {
        backupCount <= 0 -> BatchBackupAction.NONE
        backupCount == 1 -> BatchBackupAction.RESTORE_ONE
        else -> BatchBackupAction.SKIP_MULTIPLE
    }

    suspend fun planBatch(context: Context, sources: List<Uri>): BatchPlan {
        val singles = mutableListOf<BatchImportItem>()
        val backups = mutableListOf<BatchImportItem>()
        val failures = mutableListOf<ImportFailure>()
        for (source in sources.distinct()) {
            val rawName = displayName(context, source)
            val name = rawName.ifBlank { context.getString(R.string.import_note) }
            try {
                val bytes = readBytes(context, source)
                val item = BatchImportItem(source = source, name = name, kind = classify(bytes, name))
                when (item.kind) {
                    ImportKind.BACKUP_ZIP, ImportKind.BACKUP_LIKE -> backups += item
                    else -> singles += item
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ImportException) {
                failures += ImportFailure(name = name, kind = e.kind, message = e.message ?: importParseError(), source = source)
            } catch (e: Exception) {
                failures += ImportFailure(name = name, kind = ImportErrorKind.READ, message = importReadError(), source = source)
            }
        }
        return BatchPlan(singles = singles, backups = backups, failures = failures)
    }

    suspend fun restoreSinglesBatch(
        context: Context,
        db: AppDatabase,
        items: List<BatchImportItem>,
    ): BatchSinglesOutcome {
        var importedFiles = 0
        var importedNotes = 0
        val failures = mutableListOf<ImportFailure>()
        for (item in items) {
            if (item.kind == ImportKind.BACKUP_ZIP || item.kind == ImportKind.BACKUP_LIKE) {
                failures += ImportFailure(name = item.name, kind = ImportErrorKind.PARSE, message = importParseError(), source = item.source)
                continue
            }
            try {
                val result = restoreAny(context, db, item.source)
                importedFiles++
                importedNotes += result.imported
            } catch (e: CancellationException) {
                throw e
            } catch (e: ImportException) {
                failures += ImportFailure(name = item.name, kind = e.kind, message = e.message ?: importParseError(), source = item.source)
            } catch (e: Exception) {
                val message = e.message?.takeIf { it.isNotBlank() } ?: importParseError()
                failures += ImportFailure(name = item.name, kind = ImportErrorKind.PARSE, message = message, source = item.source)
            }
        }
        return BatchSinglesOutcome(importedFiles = importedFiles, importedNotes = importedNotes, failures = failures)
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
    enum class ImportKind { BACKUP_ZIP, BACKUP_LIKE, PDF, EPUB, DOCX, PLAIN_TEXT, LEGACY_DOC, UNKNOWN }

    internal fun classify(bytes: ByteArray, name: String): ImportKind {
        val ext = name.substringAfterLast('.', "").lowercase()
        if (ext == "doc") return ImportKind.LEGACY_DOC // Legacy binary .doc is not OOXML.
        if (bytes.size >= 5 && String(bytes, 0, 5, Charsets.US_ASCII) == "%PDF-") return ImportKind.PDF
        val entries = zipEntryNames(bytes)
        if ("META-INF/container.xml" in entries) return ImportKind.EPUB
        if ("word/document.xml" in entries) return ImportKind.DOCX
        if ("manifest.json" in entries) return ImportKind.BACKUP_ZIP
        if (entries.any { it.startsWith("media/") }) return ImportKind.BACKUP_LIKE
        // 2.5.2.9: extension fallbacks when zip sniffing comes up empty on a real-world archive
        // (odd entry naming or a streaming-reader quirk on device): let the typed parser try and
        // report a parse failure instead of misreporting the file kind.
        if (ext == "epub") return ImportKind.EPUB
        if (ext == "docx") return ImportKind.DOCX
        if (ext == "pdf") return ImportKind.PDF
        if (ext in setOf("txt", "md", "markdown", "text")) return ImportKind.PLAIN_TEXT
        if (looksLikePlainText(bytes)) return ImportKind.PLAIN_TEXT
        return ImportKind.UNKNOWN
    }

    private fun zipEntryNames(bytes: ByteArray): Set<String> {
        if (bytes.size < 4 || bytes[0] != 0x50.toByte() || bytes[1] != 0x4B.toByte()) return emptySet()
        val streamed = runCatching {
            val names = mutableSetOf<String>()
            ZipInputStream(bytes.inputStream()).use { zip ->
                var e = zip.nextEntry
                while (e != null) {
                    names += normalizeZipEntryName(e.name)
                    zip.closeEntry(); e = zip.nextEntry
                }
                names
            }
        }.getOrNull()
        if (!streamed.isNullOrEmpty()) return streamed
        // 2.5.2.9: fall back to the central-directory reader for archives the streaming
        // reader cannot walk on device (some other-app exporters write those).
        return runCatching {
            val tmp = java.io.File.createTempFile("cangxia-import-names-", ".zip")
            try {
                tmp.writeBytes(bytes)
                java.util.zip.ZipFile(tmp).use { zip ->
                    val names = mutableSetOf<String>()
                    val en = zip.entries()
                    while (en.hasMoreElements()) names += normalizeZipEntryName(en.nextElement().name)
                    names
                }
            } finally {
                tmp.delete()
            }
        }.getOrDefault(streamed ?: emptySet())
    }

    private fun looksLikePlainText(bytes: ByteArray): Boolean {
        if (bytes.isEmpty() || bytes.size > MAX_PLAIN_TEXT_BYTES) return false
        val text = decodePlainTextBytes(bytes) ?: return false
        return text.isNotBlank() && text.none { it == '\u0000' }
    }

    private fun importParseError(): String =
        runCatching { tr(R.string.import_err_parse) }.getOrDefault("Could not read this file. It may be damaged or in an unexpected format.")

    private fun importUnsupportedError(): String =
        runCatching { tr(R.string.import_err_unsupported) }.getOrDefault("This file type is not supported for import.")

    private fun importReadError(): String =
        runCatching { tr(R.string.import_err_read) }.getOrDefault("Could not open this file. Please choose it again.")

    private fun importSaveError(): String =
        runCatching { tr(R.string.import_err_save) }.getOrDefault("This file was read, but saving it as a note failed. Please try again.")

    /**
     * Parse a single (non-backup) imported file by its classified type. Recognised files
     * that fail to parse throw a parse error; unrecognised files throw an unsupported-file
     * error. Neither is ever reported as a missing backup manifest.
     */
    internal fun parseTyped(bytes: ByteArray, name: String, fallbackTitle: String = "Imported note"): List<RestoredNote> =
        when (classify(bytes, name)) {
            ImportKind.PDF -> runCatching { PdfTextCodec.parsePdf(bytes) }.getOrNull()?.takeIf { it.isNotEmpty() }
                ?: throw ImportException(ImportErrorKind.PARSE, importParseError())
            ImportKind.EPUB -> runCatching { EpubCodec.parseEpub(bytes) }.getOrNull()
                ?.takeIf { list -> list.any { note -> note.paragraphs.any { it.isNotBlank() } } }
                ?: throw ImportException(ImportErrorKind.PARSE, importParseError())
            ImportKind.DOCX -> runCatching { parseDocx(bytes, name, fallbackTitle) }.getOrNull()
                ?.takeIf { note -> note.paragraphs.any { it.isNotBlank() } }
                ?.let { listOf(it) }
                ?: throw ImportException(ImportErrorKind.PARSE, importParseError())
            ImportKind.PLAIN_TEXT -> parsePlainText(bytes, name, fallbackTitle)
                ?: throw ImportException(ImportErrorKind.PARSE, importParseError())
            ImportKind.LEGACY_DOC, ImportKind.UNKNOWN ->
                throw ImportException(ImportErrorKind.UNSUPPORTED, importUnsupportedError())
            ImportKind.BACKUP_ZIP, ImportKind.BACKUP_LIKE ->
                throw ImportException(ImportErrorKind.PARSE, importParseError())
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

    /**
     * 2.5.2.9: other apps export .txt/.md in more than strict UTF-8: UTF-8/UTF-16 BOMs,
     * UTF-16LE without BOM (NULs on the odd bytes), and GBK from some Chinese exporters.
     * Try strict decoders in that order; a replacement-char fallback is accepted only
     * when the text is mostly readable, so binary files still fail instead of gibberish.
     */
    internal fun decodePlainTextBytes(bytes: ByteArray): String? {
        if (bytes.isEmpty()) return null
        fun strict(charset: java.nio.charset.Charset, offset: Int = 0): String? =
            runCatching { charset.newDecoder().decode(ByteBuffer.wrap(bytes, offset, bytes.size - offset)).toString() }.getOrNull()
        val b0 = bytes.getOrElse(0) { 0 }.toInt() and 0xFF
        val b1 = bytes.getOrElse(1) { 0 }.toInt() and 0xFF
        val b2 = bytes.getOrElse(2) { 0 }.toInt() and 0xFF
        val decoded = when {
            bytes.size >= 3 && b0 == 0xEF && b1 == 0xBB && b2 == 0xBF ->
                strict(Charsets.UTF_8, 3) ?: String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
            bytes.size >= 2 && b0 == 0xFF && b1 == 0xFE ->
                strict(java.nio.charset.Charset.forName("UTF-16LE"), 2)
            bytes.size >= 2 && b0 == 0xFE && b1 == 0xFF ->
                strict(java.nio.charset.Charset.forName("UTF-16BE"), 2)
            bytes.size >= 4 && b1 == 0 && (bytes.getOrElse(3) { 0 }.toInt() and 0xFF) == 0 && b0 != 0 ->
                strict(java.nio.charset.Charset.forName("UTF-16LE"))
            else -> strict(Charsets.UTF_8)
                ?: strict(java.nio.charset.Charset.forName("GBK"))
                ?: run {
                    val replaced = String(bytes, Charsets.UTF_8)
                    val bad = replaced.count { it == '\uFFFD' }
                    // Only near-valid UTF-8 with rare stray bytes earns the fallback; tiny or
                    // heavily damaged inputs stay rejected instead of becoming gibberish notes.
                    if (replaced.length >= 20 && bad <= maxOf(2, replaced.length / 100)) replaced else null
                }
        } ?: return null
        return decoded.removePrefix("\uFEFF")
    }

    private fun parsePlainText(bytes: ByteArray, name: String, fallbackTitle: String): List<RestoredNote>? {
        if (bytes.isEmpty() || bytes.size > MAX_PLAIN_TEXT_BYTES) return null
        val text = decodePlainTextBytes(bytes) ?: return null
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
        val entries = readZipEntries(bytes)
        val xml = entries["word/document.xml"]
            ?: entries.entries.firstOrNull { it.key.equals("word/document.xml", ignoreCase = true) }?.value
            ?: error("Word document has no text")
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
        // Imported w:tbl becomes one EpubCodec.TABLE_PREFIX placeholder paragraph in document
        // order. Only the outermost table builds rows; a nested table's text flattens into the
        // cell holding it. Cell paragraphs join with newlines (normalizeImportedCell).
        var tableDepth = 0
        var tableRows: MutableList<MutableList<String>>? = null
        var tableRow: MutableList<String>? = null
        var tableCell: StringBuilder? = null
        fun appendRunText(text: String) {
            (tableCell ?: current).append(text)
        }
        fun finishTableCell() {
            tableCell?.let { tableRow?.add(EpubCodec.normalizeImportedCell(it.toString())) }
            tableCell = null
        }
        fun finishTableRow() {
            finishTableCell()
            tableRow?.takeIf { it.isNotEmpty() }?.let { tableRows?.add(it) }
            tableRow = null
        }
        // 2.5.2.9: the SAX stack differs on device (some builds reject FEATURE_SECURE_PROCESSING
        // or a document's DTD). Parsing is best-effort; on any refusal a regex extraction of the
        // same w:t runs below keeps the import working instead of failing the whole file.
        val saxOk = runCatching {
            val factory = javax.xml.parsers.SAXParserFactory.newInstance().apply {
                isNamespaceAware = true
                runCatching { setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING, true) }
            }
            factory.newSAXParser().parse(ByteArrayInputStream(xml), object : org.xml.sax.helpers.DefaultHandler() {
                private fun local(qName: String, localName: String) = localName.ifBlank { qName.substringAfter(':') }
                override fun startElement(uri: String?, localName: String?, qName: String?, attributes: org.xml.sax.Attributes?) {
                    when (local(qName.orEmpty(), localName.orEmpty())) {
                        "t" -> inText = true
                        "tab" -> appendRunText("\t")
                        "br" -> appendRunText("\n")
                        "tbl" -> {
                            if (tableDepth == 0) {
                                flushParagraph()
                                tableRows = mutableListOf()
                            }
                            tableDepth++
                        }
                        "tr" -> if (tableDepth == 1) {
                            finishTableRow()
                            tableRow = mutableListOf()
                        } else if (tableDepth > 1) appendRunText(" ")
                        "tc" -> if (tableDepth == 1) {
                            finishTableCell()
                            if (tableRow == null) tableRow = mutableListOf()
                            tableCell = StringBuilder()
                        } else if (tableDepth > 1) appendRunText(" ")
                        "blip" -> {
                            val embed = attributes?.let { attrs ->
                                (0 until attrs.length).firstOrNull { index ->
                                    local(attrs.getQName(index), attrs.getLocalName(index)) == "embed"
                                }?.let { attrs.getValue(it) }
                            }
                            val entryName = embed?.let { rels[it] }
                            val imageBytes = entryName?.let { entries[it] }
                            if (entryName != null && imageBytes != null) {
                                val imageName = entryName.substringAfterLast('/')
                                if (images.none { it.first == imageName }) images += imageName to imageBytes
                                if (tableDepth == 0) {
                                    flushParagraph()
                                    paragraphs += EpubCodec.IMG_PREFIX + imageName
                                }
                            }
                        }
                    }
                }
                override fun characters(ch: CharArray, start: Int, length: Int) {
                    if (inText) appendRunText(String(ch, start, length))
                }
                override fun endElement(uri: String?, localName: String?, qName: String?) {
                    when (local(qName.orEmpty(), localName.orEmpty())) {
                        "t" -> inText = false
                        "p" -> if (tableCell != null) appendRunText("\n") else flushParagraph()
                        "tc" -> if (tableDepth == 1) finishTableCell()
                        "tr" -> if (tableDepth == 1) finishTableRow()
                        "tbl" -> if (tableDepth > 0) {
                            tableDepth--
                            if (tableDepth == 0) {
                                finishTableRow()
                                EpubCodec.tablePlaceholder(tableRows.orEmpty())?.let { paragraphs += it }
                                tableRows = null
                            }
                        }
                    }
                }
            })
            true
        }.getOrDefault(false)
        flushParagraph()
        if (!saxOk || paragraphs.none { it.isNotBlank() && !it.startsWith(EpubCodec.IMG_PREFIX) }) {
            paragraphs.clear(); images.clear(); current.setLength(0)
            tableDepth = 0; tableRows = null; tableRow = null; tableCell = null
            parseDocxByRegex(String(xml, Charsets.UTF_8), rels, entries, paragraphs, images)
            flushParagraph()
        }
        flushParagraph()
        val title = name.substringBeforeLast('.', name).ifBlank { fallbackTitle }
        return RestoredNote(title = title, paragraphs = paragraphs, images = images)
    }


    /** Regex fallback for DOCX text when the on-device SAX stack refuses the document. */
    private fun parseDocxByRegex(
        xmlText: String,
        rels: Map<String, String>,
        entries: Map<String, ByteArray>,
        paragraphs: MutableList<String>,
        images: MutableList<Pair<String, ByteArray>>,
    ) {
        fun unescape(value: String): String =
            value.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'")
                .replace(Regex("&#x([0-9a-fA-F]+);")) { m ->
                    m.groupValues[1].toIntOrNull(16)?.takeIf { it in 0..0x10FFFF }
                        ?.let { String(Character.toChars(it)) } ?: m.value
                }
                .replace(Regex("&#(\\d+);")) { m ->
                    m.groupValues[1].toIntOrNull()?.takeIf { it in 0..0x10FFFF }
                        ?.let { String(Character.toChars(it)) } ?: m.value
                }
                .replace("&amp;", "&")
        // One token pass over the document: w:t runs, tab/br, images, paragraph ends and
        // w:tbl/w:tr/w:tc table structure (outermost table builds rows, nested flattens
        // into its cell), mirroring the SAX path above.
        val token = Regex(
            """<w:t\b[^>]*>(.*?)</w:t>|<w:tab\b[^>]*/>|<w:br\b[^>]*/>|<a:blip\b[^>]*>|<(/?)w:(tbl|tr|tc|p)\b[^>]*>""",
            setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE),
        )
        val current = StringBuilder()
        fun flush() {
            if (current.isNotEmpty()) paragraphs += current.toString()
            current.setLength(0)
        }
        var tableDepth = 0
        var tableRows: MutableList<MutableList<String>>? = null
        var tableRow: MutableList<String>? = null
        var tableCell: StringBuilder? = null
        fun appendRunText(text: String) {
            (tableCell ?: current).append(text)
        }
        fun finishTableCell() {
            tableCell?.let { tableRow?.add(EpubCodec.normalizeImportedCell(it.toString())) }
            tableCell = null
        }
        fun finishTableRow() {
            finishTableCell()
            tableRow?.takeIf { it.isNotEmpty() }?.let { tableRows?.add(it) }
            tableRow = null
        }
        token.findAll(xmlText).forEach { m ->
            val whole = m.value
            when {
                whole.startsWith("<a:blip", ignoreCase = true) -> {
                    val embed = Regex("""\br:embed\s*=\s*(?:"([^"]+)"|'([^']+)')""", RegexOption.IGNORE_CASE)
                        .find(whole)?.let { it.groupValues[1].ifBlank { it.groupValues[2] } }
                        ?: Regex("""\bembed\s*=\s*(?:"([^"]+)"|'([^']+)')""", RegexOption.IGNORE_CASE)
                            .find(whole)?.let { it.groupValues[1].ifBlank { it.groupValues[2] } }
                    val entryName = embed?.let { rels[it] }
                    val imageBytes = entryName?.let { entries[it] }
                    if (entryName != null && imageBytes != null) {
                        val imageName = entryName.substringAfterLast('/')
                        if (images.none { it.first == imageName }) images += imageName to imageBytes
                        if (tableDepth == 0) {
                            flush()
                            paragraphs += EpubCodec.IMG_PREFIX + imageName
                        }
                    }
                }
                whole.startsWith("<w:tab", ignoreCase = true) -> appendRunText("\t")
                whole.startsWith("<w:br", ignoreCase = true) -> appendRunText("\n")
                m.groupValues[3].isNotEmpty() -> {
                    val closing = m.groupValues[2] == "/"
                    val selfClosing = !closing && whole.endsWith("/>")
                    when (m.groupValues[3].lowercase()) {
                        "tbl" -> when {
                            closing -> if (tableDepth > 0) {
                                tableDepth--
                                if (tableDepth == 0) {
                                    finishTableRow()
                                    EpubCodec.tablePlaceholder(tableRows.orEmpty())?.let { paragraphs += it }
                                    tableRows = null
                                }
                            }
                            selfClosing -> Unit // empty table: skipped
                            else -> {
                                if (tableDepth == 0) {
                                    flush()
                                    tableRows = mutableListOf()
                                }
                                tableDepth++
                            }
                        }
                        "tr" -> when {
                            tableDepth == 1 && closing -> finishTableRow()
                            tableDepth == 1 && !selfClosing -> {
                                finishTableRow()
                                tableRow = mutableListOf()
                            }
                            tableDepth > 1 -> appendRunText(" ")
                        }
                        "tc" -> when {
                            tableDepth == 1 && closing -> finishTableCell()
                            tableDepth == 1 && selfClosing -> {
                                finishTableCell()
                                if (tableRow == null) tableRow = mutableListOf()
                                tableRow?.add("")
                            }
                            tableDepth == 1 -> {
                                finishTableCell()
                                if (tableRow == null) tableRow = mutableListOf()
                                tableCell = StringBuilder()
                            }
                            tableDepth > 1 -> appendRunText(" ")
                        }
                        "p" -> if (closing) {
                            if (tableCell != null) appendRunText("\n") else flush()
                        }
                    }
                }
                else -> appendRunText(unescape(m.groupValues[1]))
            }
        }
        flush()
    }

    private fun readBytes(context: Context, source: Uri): ByteArray =
        try {
            context.contentResolver.openInputStream(source)?.use { it.readBytes() }
                ?: throw ImportException(ImportErrorKind.READ, importReadError())
        } catch (e: ImportException) {
            throw e
        } catch (e: Exception) {
            throw ImportException(ImportErrorKind.READ, importReadError())
        }
}

/** 2.5.2.9: zip entry names from other-app exporters may carry a leading "./" or "/". */
internal fun normalizeZipEntryName(name: String): String {
    var n = name.replace('\\', '/')
    while (n.startsWith("./")) n = n.drop(2)
    return n.removePrefix("/")
}

/**
 * 2.5.2.9: read a zip package fully, normalizing entry names. The streaming reader is tried
 * first; archives it cannot walk on device fall back to the central-directory reader.
 */
internal fun readZipEntries(bytes: ByteArray): LinkedHashMap<String, ByteArray> {
    val fromStream = runCatching {
        val map = LinkedHashMap<String, ByteArray>()
        ZipInputStream(bytes.inputStream()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) map[normalizeZipEntryName(entry.name)] = zip.readBytes()
                zip.closeEntry(); entry = zip.nextEntry
            }
        }
        map
    }.getOrNull()
    val looksZip = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
    if (fromStream != null && fromStream.isNotEmpty()) return fromStream
    if (!looksZip) return fromStream ?: LinkedHashMap()
    return runCatching {
        val tmp = java.io.File.createTempFile("cangxia-import-", ".zip")
        try {
            tmp.writeBytes(bytes)
            val map = LinkedHashMap<String, ByteArray>()
            java.util.zip.ZipFile(tmp).use { zip ->
                val en = zip.entries()
                while (en.hasMoreElements()) {
                    val e = en.nextElement()
                    if (!e.isDirectory) {
                        map[normalizeZipEntryName(e.name)] = zip.getInputStream(e).use { it.readBytes() }
                    }
                }
            }
            map
        } finally {
            tmp.delete()
        }
    }.getOrDefault(fromStream ?: LinkedHashMap())
}
