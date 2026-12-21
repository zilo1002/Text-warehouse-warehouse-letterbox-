package com.zilo1002.cangxia.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import java.util.UUID
import java.util.zip.ZipInputStream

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
        val notes = parseAny(bytes) ?: return BackupManager.inspect(context, db, source)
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
        val restored = parseAny(bytes) ?: return BackupManager.restore(context, db, source, replaceConflicts)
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
                    title = r.title,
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

    private fun parseAny(bytes: ByteArray): List<RestoredNote>? = when {
        bytes.size >= 5 && String(bytes, 0, 5, Charsets.US_ASCII) == "%PDF-" -> runCatching { PdfTextCodec.parsePdf(bytes) }.getOrNull()
        isEpub(bytes) -> runCatching { EpubCodec.parseEpub(bytes) }.getOrNull()
        else -> null
    }

    private fun isEpub(bytes: ByteArray): Boolean {
        if (bytes.size < 4 || bytes[0] != 0x50.toByte() || bytes[1] != 0x4B.toByte()) return false
        return runCatching {
            ZipInputStream(bytes.inputStream()).use { zip ->
                var e = zip.nextEntry
                var found = false
                while (e != null && !found) {
                    if (e.name == "META-INF/container.xml") found = true
                    zip.closeEntry(); e = zip.nextEntry
                }
                found
            }
        }.getOrDefault(false)
    }

    private fun readBytes(context: Context, source: Uri): ByteArray =
        context.contentResolver.openInputStream(source)?.readBytes() ?: error("cannot read source")
}
