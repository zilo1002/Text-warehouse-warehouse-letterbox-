package com.zilo1002.cangxia.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Versioned, local-only archive for notes, attachment metadata and media bytes. */
object BackupManager {
    data class Summary(val formatVersion: Int, val noteCount: Int, val mediaCount: Int, val conflictCount: Int)
    data class RestoreResult(val imported: Int, val skipped: Int, val replaced: Int)

    suspend fun export(context: Context, db: AppDatabase, destination: Uri) {
        val resolver = context.contentResolver
        val output = resolver.openOutputStream(destination, "w")
            ?: error("无法写入所选文件")
        output.use { raw ->
            ZipOutputStream(raw).use { zip ->
                val notes = db.noteDao().getAllOnce()
                val manifest = JSONObject().put("formatVersion", 1).put("notes", JSONArray())
                val mediaWritten = mutableSetOf<String>()
                for (note in notes) {
                    val attachments = JSONArray()
                    for (attachment in db.attachmentDao().getByNote(note.id)) {
                        val entryName = "media/${attachment.path.substringAfterLast('/')}"
                        val file = MediaFiles.file(context, attachment.path)
                        val hasFile = file.isFile
                        attachments.put(JSONObject()
                            .put("kind", attachment.kind)
                            .put("path", attachment.path.substringAfterLast('/'))
                            .put("extra", attachment.extra)
                            .put("position", attachment.position)
                            .put("createdAt", attachment.createdAt)
                            .put("fileEntry", if (hasFile) entryName else ""))
                        if (hasFile && mediaWritten.add(entryName)) {
                            zip.putNextEntry(ZipEntry(entryName))
                            file.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                    val backgroundFile = note.envelopeBackgroundPath.takeIf { it.isNotBlank() }?.let { MediaFiles.file(context, it) }
                    val backgroundEntry = if (backgroundFile?.isFile == true) "media/${note.envelopeBackgroundPath}" else ""
                    if (backgroundEntry.isNotBlank() && mediaWritten.add(backgroundEntry)) {
                        zip.putNextEntry(ZipEntry(backgroundEntry))
                        backgroundFile!!.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                    manifest.getJSONArray("notes").put(note.toJson().put("attachments", attachments).put("envelopeBackgroundFileEntry", backgroundEntry))
                }
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
    }

    suspend fun inspect(context: Context, db: AppDatabase, source: Uri): Summary {
        val manifest = readManifest(context, source)
        val notes = manifest.getJSONArray("notes")
        var media = 0
        for (i in 0 until notes.length()) {
            val attachments = notes.getJSONObject(i).optJSONArray("attachments") ?: JSONArray()
            for (j in 0 until attachments.length()) {
                if (attachments.getJSONObject(j).optString("fileEntry").isNotBlank()) media++
            }
            if (notes.getJSONObject(i).optString("envelopeBackgroundFileEntry").isNotBlank()) media++
        }
        val existingIds = db.noteDao().getAllOnce().mapTo(mutableSetOf()) { it.id }
        val archiveIds = mutableSetOf<Long>()
        var conflicts = 0
        for (i in 0 until notes.length()) {
            val id = notes.getJSONObject(i).optLong("id", -1)
            if (id > 0 && id in existingIds && archiveIds.add(id)) conflicts++
        }
        return Summary(manifest.getInt("formatVersion"), notes.length(), media, conflicts)
    }

    suspend fun restore(context: Context, db: AppDatabase, source: Uri, replaceConflicts: Boolean = false): RestoreResult {
        val manifest = readManifest(context, source)
        require(manifest.optInt("formatVersion") == 1) { "不支持的备份版本" }
        val notes = manifest.getJSONArray("notes")
        val existing = db.noteDao().getAllOnce().map { it.id }.toHashSet()
        val importedIds = mutableSetOf<Long>()
        var skipped = 0
        var replaced = 0
        val tempDir = File(context.cacheDir, "restore-${UUID.randomUUID()}").apply { mkdirs() }
        val mediaFiles = mutableMapOf<String, File>()
        try {
            // Extract only safe media entries into a private temporary directory.
            context.contentResolver.openInputStream(source)?.use { input ->
                ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        if (!entry.isDirectory && name.startsWith("media/") &&
                            name.substringAfter("media/").matches(Regex("[A-Za-z0-9_.-]{1,180}"))) {
                            val out = File(tempDir, UUID.randomUUID().toString())
                            out.outputStream().use { zip.copyTo(it) }
                            mediaFiles[name] = out
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: error("无法读取备份文件")

            db.withTransaction {
                for (i in 0 until notes.length()) {
                    val item = notes.getJSONObject(i)
                    val originalId = item.getLong("id")
                    if (originalId <= 0 || originalId in importedIds) {
                        skipped++
                        continue
                    }
                    val replacing = originalId in existing
                    if (replacing && !replaceConflicts) {
                        skipped++
                        continue
                    }
                    val backgroundEntry = item.optString("envelopeBackgroundFileEntry")
                    val backgroundTemp = mediaFiles[backgroundEntry]
                    val backgroundPath = if (backgroundTemp != null && backgroundTemp.isFile) {
                        val extension = backgroundEntry.substringAfterLast('.', "").takeIf { it.matches(Regex("[A-Za-z0-9]{1,10}")) }.orEmpty()
                        val name = "restore_${UUID.randomUUID()}" + if (extension.isNotBlank()) ".$extension" else ""
                        backgroundTemp.copyTo(MediaFiles.file(context, name), overwrite = false)
                        name
                    } else ""
                    val note = item.toNote().copy(envelopeBackgroundPath = backgroundPath)
                    val insertedId = if (replacing) {
                        db.attachmentDao().deleteByNote(originalId)
                        db.noteDao().update(note)
                        replaced++
                        originalId
                    } else {
                        db.noteDao().insert(note).also { if (it <= 0) skipped++ }
                    }
                    if (insertedId <= 0) continue
                    importedIds.add(originalId)
                    val attachments = item.optJSONArray("attachments") ?: JSONArray()
                    for (j in 0 until attachments.length()) {
                        val a = attachments.getJSONObject(j)
                        val archivePath = a.optString("fileEntry")
                        val temp = mediaFiles[archivePath]
                        val storedName = if (temp != null && temp.isFile) {
                            val rawExtension = a.optString("path").substringAfterLast('.', "")
                            val extension = rawExtension.takeIf { it.matches(Regex("[A-Za-z0-9]{1,10}")) }.orEmpty()
                            val name = "restore_${UUID.randomUUID()}" + if (extension.isNotBlank()) ".$extension" else ""
                            temp.copyTo(MediaFiles.file(context, name), overwrite = false)
                            name
                        } else "missing_${UUID.randomUUID()}"
                        db.attachmentDao().insert(
                            Attachment(
                                noteId = insertedId,
                                kind = a.optString("kind", "photo"),
                                path = storedName,
                                extra = a.optString("extra"),
                                position = a.optInt("position"),
                                createdAt = a.optLong("createdAt", note.createdAt),
                            ),
                        )
                    }
                }
            }
            return RestoreResult(importedIds.size - replaced, skipped, replaced)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun readManifest(context: Context, uri: Uri): JSONObject {
        val input = context.contentResolver.openInputStream(uri) ?: error("无法读取备份文件")
        input.use { raw ->
            ZipInputStream(raw).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    if (entry.name == "manifest.json" && !entry.isDirectory) {
                        val text = zip.bufferedReader(Charsets.UTF_8).readText()
                        return JSONObject(text)
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }
        error("备份中缺少 manifest.json")
    }

    private fun Note.toJson() = JSONObject()
        .put("id", id).put("title", title).put("body", body)
        .put("envelopeStyle", envelopeStyle).put("createdAt", createdAt).put("updatedAt", updatedAt)
        .put("mood", mood).put("tags", tags).put("backgroundKey", backgroundKey)
        .put("fontFamily", fontFamily).put("fontSizeSp", fontSizeSp)
        .put("fontColorHex", fontColorHex).put("textAlign", textAlign).put("fold", fold)
        .put("envelopeColorHex", envelopeColorHex)
        .put("envelopeCropX", envelopeCropX).put("envelopeCropY", envelopeCropY)

    private fun JSONObject.toNote() = Note(
        id = getLong("id"), title = optString("title"), body = optString("body"),
        envelopeStyle = optString("envelopeStyle", "plain"), createdAt = getLong("createdAt"),
        updatedAt = optLong("updatedAt", getLong("createdAt")), mood = optString("mood"),
        tags = optString("tags"), backgroundKey = optString("backgroundKey", "paper"),
        fontFamily = optString("fontFamily", "default"), fontSizeSp = optDouble("fontSizeSp", 18.0).toFloat(),
        fontColorHex = optString("fontColorHex", "#1F1E1D"), textAlign = optString("textAlign", "left"),
        fold = optString("fold", "none"), envelopeColorHex = optString("envelopeColorHex", "#FFFFFF"),
        envelopeCropX = optDouble("envelopeCropX", 0.5).toFloat().coerceIn(0f, 1f),
        envelopeCropY = optDouble("envelopeCropY", 0.5).toFloat().coerceIn(0f, 1f),
    )
}
