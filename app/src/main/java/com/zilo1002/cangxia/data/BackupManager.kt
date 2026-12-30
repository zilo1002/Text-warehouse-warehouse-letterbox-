package com.zilo1002.cangxia.data

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.GlobalThemeStore
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.UserThemeConfig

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

    suspend fun export(context: Context, db: AppDatabase, destination: Uri, noteIds: Set<Long>? = null) {
        val resolver = context.contentResolver
        val output = resolver.openOutputStream(destination, "w")
            ?: error(tr(R.string.error_cannot_write_selected))
        val tableData = TableFieldStore.get(context)
        output.use { raw ->
            ZipOutputStream(raw).use { zip ->
                // 1.8.0: letters in the trash are not exported.
                // 2.0.9: letters, attachments and versions are read together in one transaction, so a letter
                // edited during export cannot end up half old, half new. Files are written afterwards.
                val snapshot = db.withTransaction {
                    db.noteDao().getLiveOnce().filter { noteIds == null || it.id in noteIds }.map { note ->
                        var revisions = db.noteRevisionDao().forNote(note.id)
                        val noteAttachments = db.attachmentDao().getByNote(note.id)
                        val noteComments = db.noteCommentDao().getByNote(note.id)
                        if (revisions.isEmpty()) {
                            db.noteRevisionDao().insert(NoteRevision(noteId = note.id, savedAt = note.updatedAt,
                                title = note.title, body = note.body, snapshotJson = NoteRevisionSnapshot.encode(note, noteAttachments)))
                            revisions = db.noteRevisionDao().forNote(note.id)
                        }
                        Triple(note, noteAttachments, revisions to noteComments)
                    }
                }
                val manifest = JSONObject().put("formatVersion", 2).put("notes", JSONArray())
                val mediaWritten = mutableSetOf<String>()
                val usedUserFonts = mutableSetOf<String>()
                for ((note, noteAttachments, revComments) in snapshot) { val revisions = revComments.first; val noteComments = revComments.second
                    if (UserFontStore.isUserFontId(note.fontFamily)) usedUserFonts += note.fontFamily
                    val attachments = JSONArray()
                    for (attachment in noteAttachments) {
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
                    // 1.9.0: drawn stickers' pictures travel with the letter.
                    for (drawn in StickerLayer.drawnFiles(note.stickers)) {
                        val entryName = "media/$drawn"
                        val file = MediaFiles.file(context, drawn)
                        if (file.isFile && mediaWritten.add(entryName)) {
                            zip.putNextEntry(ZipEntry(entryName))
                            file.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                    val commentsArray = JSONArray()
                    for (comment in noteComments) {
                        val cFile = comment.mediaPath.takeIf { it.isNotBlank() }?.let { MediaFiles.file(context, it) }
                        val cEntry = if (cFile?.isFile == true) "media/${comment.mediaPath.substringAfterLast('/')}" else ""
                        commentsArray.put(JSONObject().put("text", comment.text).put("mediaPath", comment.mediaPath.substringAfterLast('/'))
                            .put("mediaKind", comment.mediaKind).put("createdAt", comment.createdAt).put("fileEntry", cEntry))
                        if (cEntry.isNotBlank() && mediaWritten.add(cEntry)) {
                            zip.putNextEntry(ZipEntry(cEntry))
                            cFile!!.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                    val revisionArray = JSONArray()
                    for (revision in revisions) {
                        val snapshot = JSONObject(revision.snapshotJson)
                        val revisionNote = snapshot.optJSONObject("note")
                        revisionNote?.optString("fontFamily")?.takeIf { UserFontStore.isUserFontId(it) }?.let(usedUserFonts::add)
                        val paths = mutableSetOf<String>()
                        revisionNote?.optString("envelopeBackgroundPath")?.takeIf { it.isNotBlank() }?.let(paths::add)
                        paths += StickerLayer.drawnFiles(revisionNote?.optString("stickers"))
                        val revisionAttachments = snapshot.optJSONArray("attachments") ?: JSONArray()
                        for (index in 0 until revisionAttachments.length()) {
                            revisionAttachments.optJSONObject(index)?.optString("path")?.takeIf { it.isNotBlank() }?.let(paths::add)
                        }
                        for (path in paths) {
                            val entryName = "media/${path.substringAfterLast('/')}"
                            val file = MediaFiles.file(context, path)
                            if (file.isFile && mediaWritten.add(entryName)) {
                                zip.putNextEntry(ZipEntry(entryName))
                                file.inputStream().use { it.copyTo(zip) }
                                zip.closeEntry()
                            }
                        }
                        revisionArray.put(JSONObject().put("savedAt", revision.savedAt).put("title", revision.title)
                            .put("body", revision.body).put("snapshotJson", revision.snapshotJson))
                    }
                    // 2.2.7 表格字段: the letter's own field values. Older versions ignore the key.
                    val tableRow = tableData.values[note.id].orEmpty()
                    manifest.getJSONArray("notes").put(note.toJson().put("attachments", attachments)
                        .put("envelopeBackgroundFileEntry", backgroundEntry).put("revisions", revisionArray).put("comments", commentsArray)
                        .apply { if (tableRow.isNotEmpty()) put("tableValues", TableFields.rowToJson(tableRow)) })
                }
                // 1.6.1: imported fonts that a note (or one of its versions) uses travel with the backup,
                // under their original id. Older versions ignore the extra "fonts/" entries and key.
                val fontArray = JSONArray()
                for (font in UserFontStore.list(context)) {
                    if (font.id !in usedUserFonts) continue
                    val file = UserFontStore.fileOf(context, font)
                    if (!file.isFile) continue
                    val entryName = "fonts/${font.file}"
                    zip.putNextEntry(ZipEntry(entryName))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    fontArray.put(JSONObject().put("id", font.id).put("name", font.name).put("fileEntry", entryName))
                }
                manifest.put("userFonts", fontArray)
                // 2.2.2: the writer's own templates (新建模板). Older versions ignore the key.
                manifest.put("userTemplates", com.zilo1002.cangxia.data.templates.UserTemplateStore.toJsonArray(context))
                // 2.2.3: the writer's own folders on the market shelf (names, order, which templates). Older versions ignore it.
                manifest.put("templateFolders", com.zilo1002.cangxia.data.templates.UserFolderStore.toJsonArray(context))
                // 2.2.7: the 表格 view's columns (built-in names / visibility, the writer's own fields). Older versions ignore it.
                manifest.put("tableFields", TableFields.fieldsToJson(tableData.fields))
                val warehouseArray = JSONArray()
                db.warehouseDao().getAllOnce().forEach { w -> warehouseArray.put(JSONObject().put("id", w.id).put("name", w.name).put("parentId", w.parentId).put("createdAt", w.createdAt)) }
                manifest.put("warehouses", warehouseArray)
                // 2.5.2.8: downloaded global-theme packs travel with the backup, with the
                // downloaded state in the manifest. A limited theme (the Christmas one) may
                // no longer be downloadable when the backup is restored, but the copy the
                // writer already downloaded must come back and stay usable offline.
                // Older versions simply ignore the extra entries and key.
                val themeArray = JSONArray()
                for (key in GlobalThemeStore.downloadedKeys(context).sorted()) {
                    val entryName = GlobalThemeStore.backupEntryName(key) ?: continue
                    val packBytes = GlobalThemeStore.packBytesForKey(context, key) ?: continue
                    zip.putNextEntry(ZipEntry(entryName))
                    zip.write(packBytes)
                    zip.closeEntry()
                    themeArray.put(JSONObject().put("key", key).put("fileEntry", entryName))
                }
                manifest.put("globalThemes", themeArray)
                // 2.5.5.6: the working custom theme and every saved「另存」copy travel with the
                // backup — full config plus its picture — so names and values round-trip and
                // stay usable offline. Older versions ignore the extra keys/entries.
                run {
                    // 2.5.5.7: 写备份前先从 prefs 同步一次副本列表（apply 异步写盘期刚另存的副本不丢）。
                    runCatching { UserTheme.load(context) }
                    val writtenThemeImages = mutableSetOf<String>()
                    fun themeImageEntry(fileName: String): String {
                        if (fileName.isBlank()) return ""
                        val base = fileName.substringAfterLast('/')
                        val entryName = "user_theme_media/$base"
                        if (base !in writtenThemeImages) {
                            val direct = File(UserTheme.dir(context), base)
                            val file = if (direct.isFile) direct else File(fileName)
                            if (!file.isFile) return ""
                            zip.putNextEntry(ZipEntry(entryName))
                            file.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                            writtenThemeImages += base
                        }
                        return entryName
                    }
                    val savedThemeArray = JSONArray()
                    for (saved in UserTheme.savedThemes) {
                        savedThemeArray.put(saved.toJson().put("imageEntry", themeImageEntry(saved.config.image)))
                    }
                    manifest.put("savedUserThemes", savedThemeArray)
                    val workingTheme = UserTheme.config
                    if (workingTheme != null) {
                        manifest.put("userTheme", JSONObject()
                            .put("config", JSONObject(workingTheme.encode()))
                            .put("imageEntry", themeImageEntry(workingTheme.image))
                            .put("activeSavedId", UserTheme.activeSavedId ?: ""))
                    }
                }
                // 2.5.6.7: the writer's avatar and signature travel with the local backup too —
                // they live only in preferences + a media file, so without this a restore on a
                // new phone brought back every letter but lost who wrote them. Older versions
                // ignore the extra key/entry.
                run {
                    val prefs = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
                    val signature = prefs.getString("author_signature", "") ?: ""
                    val avatarName = prefs.getString("profile_avatar_media", null)?.takeIf { it.isNotBlank() }
                    val avatarFile = avatarName?.let { MediaFiles.file(context, it.substringAfterLast('/')) }
                    var avatarEntry = ""
                    if (avatarName != null && avatarFile?.isFile == true) {
                        avatarEntry = "profile/${avatarName.substringAfterLast('/')}"
                        zip.putNextEntry(ZipEntry(avatarEntry))
                        avatarFile.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                    // 2.5.8.3: the moments （朋友圈） background travels too — cover media
                    // (photo or video), its representative frame, kind, video framing and
                    // the dynamic-background switch. Nested under profile so older backups
                    // (profile without momentsCover) leave the current background untouched,
                    // while a backup whose momentsCover has no entry clears it, matching
                    // the avatar semantics above.
                    val writtenProfileEntries = mutableSetOf<String>()
                    if (avatarEntry.isNotBlank()) writtenProfileEntries += avatarEntry
                    fun profileMediaEntry(prefix: String, storedName: String?): String {
                        val base = storedName?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: return ""
                        val file = MediaFiles.file(context, base)
                        if (!file.isFile) return ""
                        val entry = "profile/$prefix$base"
                        if (entry !in writtenProfileEntries) {
                            zip.putNextEntry(ZipEntry(entry))
                            file.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                            writtenProfileEntries += entry
                        }
                        return entry
                    }
                    val coverName = prefs.getString("moments_profile_cover_path", null)?.takeIf { it.isNotBlank() }
                    val coverKind = prefs.getString("moments_profile_cover_kind", "photo")
                        ?.takeIf { it == "photo" || it == "video" } ?: "photo"
                    val coverEntry = profileMediaEntry("moments_cover_", coverName)
                    val frameEntry = if (coverKind == "video") {
                        profileMediaEntry("moments_frame_", prefs.getString("moments_profile_cover_frame_path", null))
                    } else ""
                    val transformPrefix = "moments_cover_video_transform_" + coverName.orEmpty()
                    val momentsCover = JSONObject()
                        .put("kind", if (coverEntry.isBlank()) "" else coverKind)
                        .put("coverEntry", coverEntry)
                        .put("frameEntry", frameEntry)
                        .put("dynamicBackground", prefs.getBoolean("moments_dynamic_background_enabled", false))
                        .put("transform", JSONObject()
                            .put("scale", prefs.getFloat("$transformPrefix.scale", 1f).toDouble())
                            .put("x", prefs.getFloat("$transformPrefix.x", 0f).toDouble())
                            .put("y", prefs.getFloat("$transformPrefix.y", 0f).toDouble()))
                    manifest.put("profile", JSONObject().put("signature", signature).put("avatarEntry", avatarEntry)
                        .put("momentsCover", momentsCover))
                }
                // 2.6.5.3: the 开屏动画 settings and its picture/video travel too. Only written
                // once the splash was ever set up; older backups have no "splash" key and
                // restore leaves the current splash untouched.
                run {
                    val raw = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
                        .getString("splash_config", null)
                    if (!raw.isNullOrBlank()) {
                        val cfg = com.zilo1002.cangxia.ui.splash.SplashConfig.parse(raw)
                        val file = cfg.file.takeIf { it.matches(Regex("[A-Za-z0-9_.-]{1,180}")) }
                            ?.let { com.zilo1002.cangxia.ui.splash.SplashStore.file(context, it) }
                        var fileEntry = ""
                        if (file?.isFile == true) {
                            fileEntry = "splash/${file.name}"
                            zip.putNextEntry(ZipEntry(fileEntry))
                            file.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                        manifest.put("splash", JSONObject().put("config", JSONObject(cfg.encode())).put("fileEntry", fileEntry))
                    }
                }
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
    }

    suspend fun inspect(context: Context, db: AppDatabase, source: Uri): Summary {
        val manifest = readAndValidateArchive(context, source)
        val notes = manifest.getJSONArray("notes")
        // 2.0.8: the media files actually in the backup (each stored once, including history and drawn stickers).
        val media = lastMediaEntryCount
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
        val manifest = readAndValidateArchive(context, source)
        val notes = manifest.getJSONArray("notes")
        val existing = db.noteDao().getAllOnce().map { it.id }.toHashSet()
        val importedIds = mutableSetOf<Long>()
        val restoredTableRows = HashMap<Long, Map<String, String>>()
        var skipped = 0
        var replaced = 0
        val tempDir = File(context.cacheDir, "restore-${UUID.randomUUID()}").apply { mkdirs() }
        val mediaFiles = mutableMapOf<String, File>()
        val fontFiles = mutableMapOf<String, File>()
        val themeFiles = mutableMapOf<String, File>()
        val userThemeFiles = mutableMapOf<String, File>()
        val profileFiles = mutableMapOf<String, File>()
        val splashFiles = mutableMapOf<String, File>()
        val installedFiles = mutableListOf<File>()
        val installedPaths = mutableMapOf<String, String>()
        fun installMediaOrNull(entryName: String, originalName: String): String? {
            installedPaths[entryName]?.let { return it }
            val temp = mediaFiles[entryName]?.takeIf { it.isFile } ?: return null
            val ext = originalName.substringAfterLast('.', "").takeIf { it.matches(Regex("[A-Za-z0-9]{1,10}")) }.orEmpty()
            val stored = "restore_${UUID.randomUUID()}" + if (ext.isNotBlank()) ".$ext" else ""
            val installed = temp.copyTo(MediaFiles.file(context, stored), overwrite = false)
            installedFiles += installed
            installedPaths[entryName] = stored
            return stored
        }
        fun installMedia(entryName: String, originalName: String): String =
            installMediaOrNull(entryName, originalName) ?: "missing_${UUID.randomUUID()}"
        // 2.0.8: files of letters being replaced; the ones nothing refers to afterwards are deleted.
        val replacedFiles = mutableSetOf<String>()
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
                        } else if (!entry.isDirectory && name.matches(USER_FONT_ENTRY)) {
                            val out = File(tempDir, UUID.randomUUID().toString())
                            out.outputStream().use { zip.copyTo(it) }
                            fontFiles[name] = out
                        } else if (!entry.isDirectory && name.matches(GLOBAL_THEME_ENTRY)) {
                            val out = File(tempDir, UUID.randomUUID().toString())
                            out.outputStream().use { zip.copyTo(it) }
                            themeFiles[name] = out
                        } else if (!entry.isDirectory && name.matches(USER_THEME_ENTRY)) {
                            val out = File(tempDir, UUID.randomUUID().toString())
                            out.outputStream().use { zip.copyTo(it) }
                            userThemeFiles[name] = out
                        } else if (!entry.isDirectory && name.matches(PROFILE_ENTRY)) {
                            val out = File(tempDir, UUID.randomUUID().toString())
                            out.outputStream().use { zip.copyTo(it) }
                            profileFiles[name] = out
                        } else if (!entry.isDirectory && name.matches(SPLASH_ENTRY)) {
                            val out = File(tempDir, UUID.randomUUID().toString())
                            out.outputStream().use { zip.copyTo(it) }
                            splashFiles[name] = out
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: error(tr(R.string.backup_err_unreadable))

            db.withTransaction {
                val warehouseIdMap = mutableMapOf<Long, Long>()
                val existingWarehouseIds = db.warehouseDao().getAllOnce().mapTo(mutableSetOf()) { it.id }
                val backupWarehouses = manifest.optJSONArray("warehouses") ?: JSONArray()
                val parsedWarehouses = (0 until backupWarehouses.length()).mapNotNull { backupWarehouses.optJSONObject(it) }
                    .sortedWith(compareBy({ if (it.optLong("parentId", 0L) > 0L) 1 else 0 }, { it.optLong("createdAt", 0L) }))
                for (w in parsedWarehouses) {
                    val wid = w.optLong("id", 0L)
                    if (wid <= 0L || wid in warehouseIdMap) continue
                    if (wid in existingWarehouseIds) { warehouseIdMap[wid] = wid; continue }
                    val parent = w.optLong("parentId", 0L)
                    val mappedParent = if (parent > 0L) (warehouseIdMap[parent] ?: 0L) else 0L
                    val inserted = db.warehouseDao().insert(Warehouse(id = wid, name = w.optString("name").ifBlank { "\u90AE\u4ED3" }, parentId = mappedParent, createdAt = w.optLong("createdAt", System.currentTimeMillis())))
                    warehouseIdMap[wid] = if (inserted > 0L) inserted else wid
                }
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
                    val backgroundPath = if (backgroundEntry.isNotBlank()) installMedia(backgroundEntry, backgroundEntry) else ""
                    val note = item.toNote().let { restored ->
                        restored.copy(
                            warehouseId = warehouseIdMap[restored.warehouseId] ?: 0L,
                            envelopeBackgroundPath = backgroundPath,
                            // 2.0.8: a drawn sticker whose picture is not in the backup is left out, not shown broken.
                            stickers = StickerLayer.renameDrawnOrDrop(restored.stickers) { installMediaOrNull("media/$it", it) },
                        )
                    }
                    val insertedId = if (replacing) {
                        replacedFiles += mediaReferences(db, originalId)
                        db.attachmentDao().deleteByNote(originalId)
                        db.noteCommentDao().deleteByNote(originalId)
                        db.noteRevisionDao().deleteForNote(originalId)
                        db.noteDao().update(note)
                        replaced++
                        originalId
                    } else {
                        db.noteDao().insert(note).also { if (it <= 0) skipped++ }
                    }
                    if (insertedId <= 0) continue
                    importedIds.add(originalId)
                    item.optJSONObject("tableValues")?.let { restoredTableRows[insertedId] = TableFields.rowFromJson(it) }
                    val attachments = item.optJSONArray("attachments") ?: JSONArray()
                    for (j in 0 until attachments.length()) {
                        val a = attachments.getJSONObject(j)
                        val archivePath = a.optString("fileEntry")
                        val storedName = if (archivePath.isNotBlank()) installMedia(archivePath, a.optString("path"))
                            else "missing_${UUID.randomUUID()}"
                        db.attachmentDao().insert(
                            Attachment(
                                noteId = insertedId,
                                // 2.5.1.1: a GIF saved by an older version as a plain photo (its file still ends .gif) restores as gif.
                                kind = MediaKinds.effectiveKind(a.optString("kind", "photo"), a.optString("path")),
                                path = storedName,
                                extra = a.optString("extra"),
                                position = a.optInt("position"),
                                createdAt = a.optLong("createdAt", note.createdAt),
                            ),
                        )
                    }
                    db.noteCommentDao().deleteByNote(insertedId)
                    val archiveComments = item.optJSONArray("comments") ?: JSONArray()
                    for (j in 0 until archiveComments.length()) {
                        val c = archiveComments.optJSONObject(j) ?: continue
                        val cEntry = c.optString("fileEntry")
                        val cPath = if (cEntry.isNotBlank()) installMedia(cEntry, c.optString("mediaPath")) else ""
                        db.noteCommentDao().insert(NoteComment(noteId = insertedId, text = c.optString("text"), mediaPath = cPath, mediaKind = c.optString("mediaKind"), createdAt = c.optLong("createdAt", note.createdAt)))
                    }
                    val revisions = item.optJSONArray("revisions") ?: JSONArray()
                    for (j in 0 until revisions.length()) {
                        val rev = revisions.optJSONObject(j) ?: continue
                        val snapshot = runCatching { JSONObject(rev.getString("snapshotJson")) }.getOrNull() ?: continue
                        val snapNote = snapshot.optJSONObject("note") ?: continue
                        val oldBackground = snapNote.optString("envelopeBackgroundPath")
                        if (oldBackground.isNotBlank()) snapNote.put("envelopeBackgroundPath", installMedia("media/${oldBackground.substringAfterLast('/')}" , oldBackground))
                        snapNote.optString("stickers").takeIf { it.isNotBlank() }?.let { raw ->
                            snapNote.put("stickers", StickerLayer.renameDrawnOrDrop(raw) { installMediaOrNull("media/$it", it) })
                        }
                        val snapAttachments = snapshot.optJSONArray("attachments") ?: JSONArray()
                        for (k in 0 until snapAttachments.length()) {
                            val historicalAttachment = snapAttachments.optJSONObject(k) ?: continue
                            val oldPath = historicalAttachment.optString("path")
                            if (oldPath.isNotBlank()) {
                                historicalAttachment.put("path", installMedia("media/${oldPath.substringAfterLast('/')}" , oldPath))
                            }
                        }
                        db.noteRevisionDao().insert(NoteRevision(noteId = insertedId, savedAt = rev.optLong("savedAt", note.updatedAt),
                            title = rev.optString("title", note.title), body = rev.optString("body", note.body), snapshotJson = snapshot.toString()))
                    }
                }
            }
            // 2.0.8: old pictures of replaced letters that no letter or version uses any more.
            if (replacedFiles.isNotEmpty()) runCatching {
                val stillUsed = db.noteDao().getAllOnce().flatMapTo(mutableSetOf()) { mediaReferences(db, it.id) }
                // An unsaved draft may still point at an old picture: those stay.
                val draftText = db.draftDao().getAll().joinToString("\n") { it.richJson }
                replacedFiles.filter { it !in stillUsed && it !in draftText && StickerLayer.isPlainFileName(it) }
                    .forEach { MediaFiles.delete(context, it) }
            }
            // Imported fonts are best effort and outside the database transaction: a font that is
            // already installed or unreadable is skipped and notes simply fall back to the default font.
            val userFonts = manifest.optJSONArray("userFonts") ?: JSONArray()
            for (i in 0 until userFonts.length()) {
                val font = userFonts.optJSONObject(i) ?: continue
                val temp = fontFiles[font.optString("fileEntry")] ?: continue
                runCatching { UserFontStore.installFromBackup(context, font.optString("id"), font.optString("name"), temp) }
            }
            // 2.2.2: the writer's own templates join the ones on this device (best effort, like fonts).
            runCatching { com.zilo1002.cangxia.data.templates.UserTemplateStore.mergeFromBackup(context, manifest.optJSONArray("userTemplates")) }
            // 2.2.3: folders merge by id, the newer copy wins.
            runCatching { com.zilo1002.cangxia.data.templates.UserFolderStore.mergeFromBackup(context, manifest.optJSONArray("templateFolders")) }
            // 2.2.7: table fields merge (local copies win), then the restored letters' values (best effort).
            runCatching { TableFieldStore.mergeFromBackup(context, manifest.optJSONArray("tableFields"), restoredTableRows) }
            // 2.5.2.8: downloaded global themes come back with the backup (best effort, like
            // fonts). Install deliberately ignores any download deadline: the pack is a copy
            // the writer already owned, so it must survive the theme being taken down.
            // Backups from older versions have no such key and simply restore as before.
            runCatching {
                val globalThemes = manifest.optJSONArray("globalThemes") ?: JSONArray()
                for (i in 0 until globalThemes.length()) {
                    val theme = globalThemes.optJSONObject(i) ?: continue
                    val temp = themeFiles[theme.optString("fileEntry")] ?: continue
                    runCatching { GlobalThemeStore.installFromBackup(context, theme.optString("key"), temp.readBytes()) }
                }
            }
            // 2.5.5.6: saved custom-theme copies (and the working custom theme) come back
            // with the backup (best effort, like fonts). Older backups have no such keys.
            runCatching {
                UserTheme.installFromBackup(context, manifest.optJSONArray("savedUserThemes"), manifest.optJSONObject("userTheme")) { entry ->
                    userThemeFiles[entry]?.takeIf { it.isFile }?.readBytes()
                }
            }
            // 2.5.6.7: avatar + signature come back with the backup (best effort, like themes).
            // A backup that carries a profile replaces both — including clearing them when the
            // backed-up profile had none; older backups without the key leave the current
            // avatar and signature untouched.
            runCatching {
                val profile = manifest.optJSONObject("profile")
                if (profile != null) {
                    val prefs = context.getSharedPreferences("cangxia_preferences", Context.MODE_PRIVATE)
                    val oldAvatar = prefs.getString("profile_avatar_media", null)
                    val entry = profile.optString("avatarEntry")
                    var newAvatar: String? = null
                    var avatarResolved = entry.isBlank()
                    if (entry.isNotBlank()) {
                        profileFiles[entry]?.takeIf { it.isFile }?.let { temp ->
                            val ext = entry.substringAfterLast('.', "").takeIf { it.matches(Regex("[A-Za-z0-9]{1,10}")) }.orEmpty()
                            val stored = "profile_avatar_${UUID.randomUUID()}" + if (ext.isNotBlank()) ".$ext" else ""
                            temp.copyTo(MediaFiles.file(context, stored), overwrite = false)
                            newAvatar = stored
                            avatarResolved = true
                        }
                    }
                    val edit = prefs.edit().putString("author_signature", profile.optString("signature").take(24))
                    if (avatarResolved) {
                        if (newAvatar != null) edit.putString("profile_avatar_media", newAvatar) else edit.remove("profile_avatar_media")
                    }
                    edit.apply()
                    if (avatarResolved && !oldAvatar.isNullOrBlank() && oldAvatar != newAvatar) {
                        runCatching { MediaFiles.delete(context, oldAvatar.substringAfterLast('/')) }
                    }
                    // 2.5.8.3: moments background. Only when the backup carries the
                    // momentsCover object (older backups leave the current one alone);
                    // a blank coverEntry is the backed-up "no background" state and clears.
                    val momentsCover = profile.optJSONObject("momentsCover")
                    if (momentsCover != null) {
                        val oldCover = prefs.getString("moments_profile_cover_path", null)
                        val oldFrame = prefs.getString("moments_profile_cover_frame_path", null)
                        val coverEntry = momentsCover.optString("coverEntry")
                        val frameEntry = momentsCover.optString("frameEntry")
                        var newCover: String? = null
                        var coverResolved = coverEntry.isBlank()
                        if (coverEntry.isNotBlank()) {
                            profileFiles[coverEntry]?.takeIf { it.isFile }?.let { temp ->
                                val ext = coverEntry.substringAfterLast('.', "")
                                    .takeIf { it.matches(Regex("[A-Za-z0-9]{1,10}")) }.orEmpty()
                                val stored = "moments_cover_${UUID.randomUUID()}" + if (ext.isNotBlank()) ".$ext" else ""
                                temp.copyTo(MediaFiles.file(context, stored), overwrite = false)
                                newCover = stored
                                coverResolved = true
                            }
                        }
                        if (coverResolved) {
                            var newFrame: String? = null
                            if (newCover != null && frameEntry.isNotBlank()) {
                                profileFiles[frameEntry]?.takeIf { it.isFile }?.let { temp ->
                                    val ext = frameEntry.substringAfterLast('.', "")
                                        .takeIf { it.matches(Regex("[A-Za-z0-9]{1,10}")) }.orEmpty()
                                    val stored = "moments_frame_${UUID.randomUUID()}" + if (ext.isNotBlank()) ".$ext" else ""
                                    temp.copyTo(MediaFiles.file(context, stored), overwrite = false)
                                    newFrame = stored
                                }
                            }
                            val kind = momentsCover.optString("kind")
                                .takeIf { it == "photo" || it == "video" } ?: "photo"
                            val coverEdit = prefs.edit()
                                .putBoolean("moments_dynamic_background_enabled",
                                    momentsCover.optBoolean("dynamicBackground", false))
                            if (newCover != null) {
                                coverEdit.putString("moments_profile_cover_path", newCover)
                                    .putString("moments_profile_cover_kind", kind)
                                if (newFrame != null) coverEdit.putString("moments_profile_cover_frame_path", newFrame)
                                else coverEdit.remove("moments_profile_cover_frame_path")
                                // Video framing, clamped exactly like MomentsCoverVideoTransform.normalized().
                                val transform = momentsCover.optJSONObject("transform")
                                val rawScale = transform?.optDouble("scale", 1.0)?.toFloat() ?: 1f
                                val scale = if (rawScale.isFinite()) rawScale.coerceIn(1f, 5f) else 1f
                                val range = (scale - 1f) / 2f
                                fun offset(key: String): Float {
                                    val v = transform?.optDouble(key, 0.0)?.toFloat() ?: 0f
                                    return if (v.isFinite()) v.coerceIn(-range, range) else 0f
                                }
                                val prefix = "moments_cover_video_transform_$newCover"
                                coverEdit.putFloat("$prefix.scale", scale)
                                    .putFloat("$prefix.x", offset("x"))
                                    .putFloat("$prefix.y", offset("y"))
                            } else {
                                coverEdit.remove("moments_profile_cover_path")
                                    .remove("moments_profile_cover_kind")
                                    .remove("moments_profile_cover_frame_path")
                            }
                            coverEdit.apply()
                            if (!oldCover.isNullOrBlank() && oldCover != newCover) {
                                runCatching { MediaFiles.delete(context, oldCover.substringAfterLast('/')) }
                                val oldPrefix = "moments_cover_video_transform_$oldCover"
                                prefs.edit().remove("$oldPrefix.scale").remove("$oldPrefix.x")
                                    .remove("$oldPrefix.y").apply()
                            }
                            if (!oldFrame.isNullOrBlank() && oldFrame != newFrame) {
                                runCatching { MediaFiles.delete(context, oldFrame.substringAfterLast('/')) }
                            }
                        }
                    }
                }
            }
            // 2.6.5.3: 开屏动画 settings + media (best effort, like the profile). A backup that
            // carries a splash replaces the current one; older backups leave it untouched.
            runCatching {
                val splash = manifest.optJSONObject("splash")
                if (splash != null) {
                    var cfg = com.zilo1002.cangxia.ui.splash.SplashConfig.parse(splash.optJSONObject("config")?.toString())
                    val entry = splash.optString("fileEntry")
                    val temp = entry.takeIf { it.isNotBlank() }?.let { splashFiles[it] }?.takeIf { it.isFile }
                    if (entry.isBlank() || temp != null) {
                        val newName = if (temp != null) {
                            val video = cfg.type == "video"
                            val name = (if (video) "splash_" else "splash_img_") + System.currentTimeMillis() + if (video) ".mp4" else ".img"
                            temp.copyTo(File(com.zilo1002.cangxia.ui.splash.SplashStore.dir(context), name), overwrite = true)
                            name
                        } else ""
                        cfg = cfg.copy(file = newName, enabled = cfg.enabled && newName.isNotEmpty())
                        com.zilo1002.cangxia.ui.splash.SplashStore.save(context, cfg)
                    }
                }
            }
            return RestoreResult(importedIds.size - replaced, skipped, replaced)
        } catch (failure: Throwable) {
            // Room rolls back database rows, but filesystem writes are outside its transaction.
            // Remove any copied media so a failed restore leaves no partial files behind.
            installedFiles.forEach { runCatching { it.delete() } }
            throw failure
        } finally {
            tempDir.deleteRecursively()
        }
    }

    /**
     * Read and fully validate a backup before the user can confirm restore.
     * In particular, a manifest that references an absent media entry is
     * rejected instead of importing rows that point at missing files.
     */
    private fun readAndValidateArchive(context: Context, uri: Uri): JSONObject {
        val input = context.contentResolver.openInputStream(uri) ?: error(tr(R.string.backup_err_unreadable))
        val entries = mutableSetOf<String>()
        var manifestText: String? = null
        var totalBytes = 0L
        val freeBytes = runCatching { context.filesDir.usableSpace }.getOrDefault(Long.MAX_VALUE).takeIf { it > 0 } ?: Long.MAX_VALUE
        input.use { raw ->
            ZipInputStream(raw).use { zip ->
                val buffer = ByteArray(16 * 1024)
                var entry = zip.nextEntry
                while (entry != null) {
                    val name = entry.name
                    require(name.isNotBlank() && !name.startsWith("/") && ".." !in name.split('/')) { tr(R.string.backup_err_unsafe_path) }
                    if (!entry.isDirectory) {
                        require(entries.add(name)) { tr(R.string.backup_err_duplicate_entry) }
                        require(entries.size <= MAX_ENTRIES) { tr(R.string.backup_err_too_large) }
                        val isManifest = name == "manifest.json"
                        val captured = if (isManifest) java.io.ByteArrayOutputStream() else null
                        var size = 0
                        var entryBytes = 0L
                        while (true) {
                            val count = zip.read(buffer)
                            if (count < 0) break
                            entryBytes += count
                            totalBytes += count
                            require(entryBytes <= MAX_ENTRY_BYTES && totalBytes <= MAX_TOTAL_BYTES && totalBytes <= freeBytes) {
                                tr(R.string.backup_err_too_large)
                            }
                            if (captured != null) {
                                size += count
                                require(size <= MAX_MANIFEST_BYTES) { tr(R.string.backup_err_manifest_large) }
                                captured.write(buffer, 0, count)
                            }
                        }
                        if (captured != null) {
                            require(manifestText == null) { tr(R.string.backup_err_multiple_manifests) }
                            manifestText = captured.toString(Charsets.UTF_8.name())
                        }
                    }
                    zip.closeEntry() // also checks each entry's CRC
                    entry = zip.nextEntry
                }
            }
        }
        lastMediaEntryCount = entries.count { it.startsWith("media/") }
        val manifest = JSONObject(manifestText ?: error(tr(R.string.backup_err_no_manifest)))
        require(manifest.optInt("formatVersion") in 1..SUPPORTED_FORMAT_VERSION) { tr(R.string.backup_err_version) }
        val notes = manifest.optJSONArray("notes") ?: error(tr(R.string.backup_err_no_notes))
        val ids = mutableSetOf<Long>()
        for (i in 0 until notes.length()) {
            val note = notes.optJSONObject(i) ?: error(tr(R.string.backup_err_note_format))
            val id = note.optLong("id", -1)
            require(id > 0 && ids.add(id)) { tr(R.string.backup_err_note_id) }
            require(note.has("body") && note.has("createdAt")) { tr(R.string.backup_err_note_fields) }
            note.getString("body")
            note.getLong("createdAt")
            validateArchiveMediaReference(note.optString("envelopeBackgroundFileEntry"), entries)
            val attachments = note.optJSONArray("attachments") ?: JSONArray()
            for (j in 0 until attachments.length()) {
                val attachment = attachments.optJSONObject(j) ?: error(tr(R.string.backup_err_attachment))
                require(attachment.optString("kind") in ALLOWED_ATTACHMENT_KINDS) { tr(R.string.backup_err_attachment_kind) }
                validateArchiveMediaReference(attachment.optString("fileEntry"), entries)
            }
            val archiveComments = note.optJSONArray("comments") ?: JSONArray()
            for (c in 0 until archiveComments.length()) {
                val comment = archiveComments.optJSONObject(c) ?: error(tr(R.string.backup_err_note_format))
                validateArchiveMediaReference(comment.optString("fileEntry"), entries)
            }
            val revisions = note.optJSONArray("revisions") ?: JSONArray()
            for (j in 0 until revisions.length()) {
                val revision = revisions.optJSONObject(j) ?: error(tr(R.string.backup_err_revision))
                val snapshot = JSONObject(revision.optString("snapshotJson"))
                val snapNote = snapshot.optJSONObject("note") ?: error(tr(R.string.backup_err_revision_note))
                val background = snapNote.optString("envelopeBackgroundPath")
                if (background.isNotBlank()) validateArchiveMediaReference("media/${background.substringAfterLast('/')}", entries)
                val revisionAttachments = snapshot.optJSONArray("attachments") ?: JSONArray()
                for (k in 0 until revisionAttachments.length()) {
                    val path = revisionAttachments.optJSONObject(k)?.optString("path").orEmpty()
                    if (path.isNotBlank() && !path.startsWith("missing_")) validateArchiveMediaReference("media/${path.substringAfterLast('/')}", entries)
                }
            }
        }
        val archiveWarehouses = manifest.optJSONArray("warehouses") ?: JSONArray()
        val warehouseIds = mutableSetOf<Long>()
        for (i in 0 until archiveWarehouses.length()) {
            val w = archiveWarehouses.optJSONObject(i) ?: error(tr(R.string.backup_err_note_format))
            val wid = w.optLong("id", -1)
            require(wid > 0 && warehouseIds.add(wid)) { tr(R.string.backup_err_note_id) }
        }
        val userFonts = manifest.optJSONArray("userFonts") ?: JSONArray()
        for (i in 0 until userFonts.length()) {
            val font = userFonts.optJSONObject(i) ?: error(tr(R.string.backup_err_font))
            require(UserFontStore.isUserFontId(font.optString("id"))) { tr(R.string.backup_err_font_id) }
            val entry = font.optString("fileEntry")
            require(entry.matches(USER_FONT_ENTRY)) { tr(R.string.backup_err_font_path) }
            require(entry in entries) { tr(R.string.backup_err_font_missing) }
        }
        // 2.5.2.8: an older backup has no globalThemes key and validates exactly as before;
        // when the key is present every entry must name a known downloadable theme pack
        // that is actually in the archive.
        val globalThemes = manifest.optJSONArray("globalThemes") ?: JSONArray()
        val themeKeys = mutableSetOf<String>()
        for (i in 0 until globalThemes.length()) {
            val theme = globalThemes.optJSONObject(i) ?: error(tr(R.string.backup_err_theme_pack))
            val key = theme.optString("key")
            require(GlobalThemeStore.isDownloadableThemeKey(key) && themeKeys.add(key)) { tr(R.string.backup_err_theme_pack) }
            val entry = theme.optString("fileEntry")
            require(entry == GlobalThemeStore.backupEntryName(key) && entry in entries) { tr(R.string.backup_err_theme_pack) }
        }
        // 2.5.5.6: an older backup has no savedUserThemes/userTheme keys and validates exactly
        // as before; when present, ids/names must be sane, configs parseable, and every
        // picture entry must really be in the archive.
        val savedUserThemes = manifest.optJSONArray("savedUserThemes") ?: JSONArray()
        val savedThemeIds = mutableSetOf<String>()
        for (i in 0 until savedUserThemes.length()) {
            val saved = savedUserThemes.optJSONObject(i) ?: error(tr(R.string.backup_err_user_theme_pack))
            val sid = saved.optString("id").trim()
            require(sid.matches(Regex("[A-Za-z0-9_-]{1,64}")) && savedThemeIds.add(sid)) { tr(R.string.backup_err_user_theme_pack) }
            require(saved.optString("name").isNotBlank()) { tr(R.string.backup_err_user_theme_pack) }
            require(UserThemeConfig.parse(saved.optJSONObject("config")?.toString()) != null) { tr(R.string.backup_err_user_theme_pack) }
            val entry = saved.optString("imageEntry")
            require(entry.isBlank() || (entry.matches(USER_THEME_ENTRY) && entry in entries)) { tr(R.string.backup_err_user_theme_pack) }
        }
        val currentUserTheme = manifest.optJSONObject("userTheme")
        if (currentUserTheme != null) {
            require(UserThemeConfig.parse(currentUserTheme.optJSONObject("config")?.toString()) != null) { tr(R.string.backup_err_user_theme_pack) }
            val entry = currentUserTheme.optString("imageEntry")
            require(entry.isBlank() || (entry.matches(USER_THEME_ENTRY) && entry in entries)) { tr(R.string.backup_err_user_theme_pack) }
        }
        // 2.5.6.7: an older backup has no profile key and validates exactly as before; when
        // present, the signature must be sane and the avatar entry really in the archive.
        val profile = manifest.optJSONObject("profile")
        if (profile != null) {
            require(profile.optString("signature").length <= 200) { tr(R.string.backup_err_note_format) }
            val entry = profile.optString("avatarEntry")
            require(entry.isBlank() || (entry.matches(PROFILE_ENTRY) && entry in entries)) { tr(R.string.backup_err_media_missing) }
            // 2.5.8.3: moments background, when present, must name a sane kind and
            // entries really in the archive (same profile/ path rule as the avatar).
            val momentsCover = profile.optJSONObject("momentsCover")
            if (momentsCover != null) {
                require(momentsCover.optString("kind") in setOf("", "photo", "video")) { tr(R.string.backup_err_note_format) }
                for (key in listOf("coverEntry", "frameEntry")) {
                    val coverEntry = momentsCover.optString(key)
                    require(coverEntry.isBlank() || (coverEntry.matches(PROFILE_ENTRY) && coverEntry in entries)) {
                        tr(R.string.backup_err_media_missing)
                    }
                }
                val transform = momentsCover.optJSONObject("transform")
                if (transform != null) {
                    for (key in listOf("scale", "x", "y")) {
                        require(transform.optDouble(key, 0.0).isFinite()) { tr(R.string.backup_err_note_format) }
                    }
                }
            }
        }
        // 2.6.5.3: splash, when present, must name a file really in the archive.
        manifest.optJSONObject("splash")?.let { splash ->
            val entry = splash.optString("fileEntry")
            require(entry.isBlank() || (entry.matches(SPLASH_ENTRY) && entry in entries)) { tr(R.string.backup_err_media_missing) }
        }
        return manifest
    }

    /** 2.0.8: every media file name a letter (and its history versions) refers to. */
    private suspend fun mediaReferences(db: AppDatabase, noteId: Long): Set<String> {
        val names = mutableSetOf<String>()
        val note = db.noteDao().getById(noteId) ?: return names
        note.envelopeBackgroundPath.takeIf { it.isNotBlank() }?.let { names += it.substringAfterLast('/') }
        names += StickerLayer.drawnFiles(note.stickers)
        db.attachmentDao().getByNote(noteId).forEach { if (it.path.isNotBlank()) names += it.path.substringAfterLast('/') }
        db.noteCommentDao().getByNote(noteId).forEach { if (it.mediaPath.isNotBlank()) names += it.mediaPath.substringAfterLast('/') }
        for (revision in db.noteRevisionDao().forNote(noteId)) {
            val snapshot = runCatching { JSONObject(revision.snapshotJson) }.getOrNull() ?: continue
            snapshot.optJSONObject("note")?.let { n ->
                n.optString("envelopeBackgroundPath").takeIf { it.isNotBlank() }?.let { names += it.substringAfterLast('/') }
                names += StickerLayer.drawnFiles(n.optString("stickers"))
            }
            val list = snapshot.optJSONArray("attachments") ?: continue
            for (i in 0 until list.length()) list.optJSONObject(i)?.optString("path")?.takeIf { it.isNotBlank() }?.let { names += it.substringAfterLast('/') }
        }
        return names
    }

    @Volatile private var lastMediaEntryCount = 0
    private const val SUPPORTED_FORMAT_VERSION = 2
    // 2.0.8: limits far above any real backup, so a broken or hostile file cannot fill the phone.
    internal const val MAX_ENTRIES = 100_000
    internal const val MAX_ENTRY_BYTES = 4L * 1024 * 1024 * 1024
    internal const val MAX_TOTAL_BYTES = 32L * 1024 * 1024 * 1024
    private val USER_FONT_ENTRY = Regex("fonts/[A-Za-z0-9_.-]{1,180}")
    private val GLOBAL_THEME_ENTRY = Regex("global_themes/[A-Za-z0-9_.-]{1,180}")
    private val USER_THEME_ENTRY = Regex("user_theme_media/[A-Za-z0-9_.-]{1,180}")
    private val PROFILE_ENTRY = Regex("profile/[A-Za-z0-9_.-]{1,180}")
    private val SPLASH_ENTRY = Regex("splash/[A-Za-z0-9_.-]{1,180}")
    private const val MAX_MANIFEST_BYTES = 32 * 1024 * 1024
    private val ALLOWED_ATTACHMENT_KINDS = setOf("voice", "drawing", "photo", "video", "gif", "sticker")

    private fun Note.toJson() = JSONObject()
        .put("id", id).put("title", title).put("body", body)
        .put("envelopeStyle", envelopeStyle).put("createdAt", createdAt).put("updatedAt", updatedAt)
        .put("mood", mood).put("tags", tags).put("backgroundKey", backgroundKey)
        .put("fontFamily", fontFamily).put("fontSizeSp", fontSizeSp)
        .put("fontColorHex", fontColorHex).put("textAlign", textAlign).put("fold", fold)
        .put("foldPaperSize", foldPaperSize)
        .put("envelopeColorHex", envelopeColorHex)
        .put("envelopeCropX", envelopeCropX).put("envelopeCropY", envelopeCropY)
        .put("envelopePatternKey", envelopePatternKey)
        .put("paraStyle", paraStyle).put("pinnedAt", pinnedAt)
        .put("stickers", stickers)
        .put("templateId", templateId)
        .put("lockHash", lockHash)
        .put("locationLat", locationLat).put("locationLng", locationLng).put("locationName", locationName)
        .put("weatherText", weatherText).put("weatherTempC", weatherTempC).put("warehouseId", warehouseId).put("importance", importance)

    private fun JSONObject.toNote() = Note(
        id = getLong("id"), title = optString("title"), body = optString("body"),
        envelopeStyle = optString("envelopeStyle", "plain"), createdAt = getLong("createdAt"),
        updatedAt = optLong("updatedAt", getLong("createdAt")), mood = optString("mood"),
        tags = optString("tags"), backgroundKey = PaperWriting.resolveKey(optString("backgroundKey", "paper")),
        fontFamily = optString("fontFamily", "default"), fontSizeSp = optDouble("fontSizeSp", 18.0).toFloat(),
        fontColorHex = optString("fontColorHex", "#1F1E1D"), textAlign = optString("textAlign", "left"),
        fold = optString("fold", "none"), foldPaperSize = optString("foldPaperSize", "a4"),
        envelopeColorHex = optString("envelopeColorHex", "#FFFFFF"),
        envelopeCropX = optDouble("envelopeCropX", 0.5).toFloat().coerceIn(0f, 1f),
        envelopeCropY = optDouble("envelopeCropY", 0.5).toFloat().coerceIn(0f, 1f),
        envelopePatternKey = optString("envelopePatternKey", "none"),
        paraStyle = optString("paraStyle", ""), pinnedAt = optLong("pinnedAt", 0L).coerceAtLeast(0L),
        stickers = optString("stickers", ""),
        templateId = optString("templateId", ""),
        lockHash = optString("lockHash", "").takeIf { NoteLock.isValidHash(it) }.orEmpty(),
        locationLat = optDouble("locationLat", 0.0).coerceIn(-90.0, 90.0),
        locationLng = optDouble("locationLng", 0.0).coerceIn(-180.0, 180.0),
        locationName = optString("locationName", ""),
        weatherText = optString("weatherText", ""),
        weatherTempC = optDouble("weatherTempC", 0.0),
        warehouseId = optLong("warehouseId", 0L).coerceAtLeast(0L),
        importance = optInt("importance", 0).coerceIn(0, 5),
    )
}


/** Validates a referenced archive media entry; blank references preserve legacy text-only backups. */
internal fun validateArchiveMediaReference(path: String, entries: Set<String>) {
    if (path.isBlank()) return
    require(path.matches(Regex("media/[A-Za-z0-9_.-]{1,180}"))) { tr(R.string.backup_err_media_path) }
    require(path in entries) { tr(R.string.backup_err_media_missing) }
}
