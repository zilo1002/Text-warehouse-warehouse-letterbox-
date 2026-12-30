package com.zilo1002.cangxia.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow

/**
 * Thin wrapper over the DAOs. All data stays on this device:
 * no account, no cloud sync, no network.
 */
class NoteRepository(private val db: AppDatabase) {
    private val noteDao = db.noteDao()
    private val draftDao = db.draftDao()
    private val attachmentDao = db.attachmentDao()
    private val revisionDao = db.noteRevisionDao()
    private val warehouseDao = db.warehouseDao()
    private val commentDao = db.noteCommentDao()

    fun observeAllNotes(): Flow<List<Note>> = noteDao.observeAll()

    fun observeNotesOnDay(startMs: Long, endMs: Long): Flow<List<Note>> =
        noteDao.observeOnDay(startMs, endMs)

    suspend fun getNote(id: Long): Note? = noteDao.getById(id)

    suspend fun getDaysWithNotes(): List<String> = noteDao.getDaysWithNotes()

    /**
     * Save a letter. New letters get a fresh createdAt; editing an existing
     * letter keeps its original createdAt (and therefore its sort order).
     * Returns the note id.
     */
    suspend fun saveNote(
        id: Long?,
        title: String,
        body: String,
        envelopeStyle: String,
    ): Long {
        val now = System.currentTimeMillis()
        return db.withTransaction {
            if (id == null || id <= 0) {
                val noteId = noteDao.insert(Note(title = title, body = body, envelopeStyle = envelopeStyle, createdAt = now, updatedAt = now))
                val note = noteDao.getById(noteId)!!
                addRevision(note, emptyList(), now)
                noteId
            } else {
                val old = noteDao.getById(id)
                if (old == null) {
                    val inserted = Note(id = id, title = title, body = body, envelopeStyle = envelopeStyle, createdAt = now, updatedAt = now)
                    noteDao.insert(inserted)
                    addRevision(inserted, emptyList(), now)
                } else if (old.title != title || old.body != body || old.envelopeStyle != envelopeStyle) {
                    ensureBaseline(old)
                    addRevision(old, attachmentDao.getByNote(id), now)
                    noteDao.update(old.copy(title = title, body = body, envelopeStyle = envelopeStyle, updatedAt = now))
                }
                id
            }
        }
    }

    /**
     * Save a letter with all milestone-2 fields and its attachments.
     * New letters get a fresh createdAt; editing an existing letter keeps
     * its original createdAt (and therefore its sort order), exactly like
     * [saveNote]. The note and its attachments are written in one
     * transaction: the note's old attachments are replaced wholesale with
     * [pendingAttachments]. Returns the note id.
     */
    suspend fun updateNoteWeather(id: Long, text: String, tempC: Double) { noteDao.setWeather(id, text, tempC) }

    suspend fun saveNoteFull(
        id: Long?,
        title: String,
        body: String,
        envelopeStyle: String,
        mood: String,
        tags: String,
        backgroundKey: String,
        fontFamily: String,
        fontSizeSp: Float,
        fontColorHex: String,
        textAlign: String,
        fold: String,
        foldPaperSize: String = "original", // 原版输出 is the default paper for new letters (existing notes keep their own size)
        envelopeColorHex: String,
        envelopeBackgroundPath: String,
        envelopeCropX: Float,
        envelopeCropY: Float,
        envelopePatternKey: String = "none",
        pendingAttachments: List<PendingAttachment>,
        createdAt: Long? = null,
        paraStyle: String = "",
        stickers: String = "",
        templateId: String = "",
        // 2.5.1.1 照片定位: null keeps the saved place (callers that never touch it must not erase it).
        locationLat: Double? = null,
        locationLng: Double? = null,
        locationName: String? = null,
        weatherText: String? = null,
        weatherTempC: Double? = null,
        // 2.5.1.7 邮仓：null = 新建落全部记录(0)、编辑保持原归属；显式值（含 0）= 落指定仓。
        warehouseId: Long? = null,
    ): Long {
        val now = System.currentTimeMillis()
        return db.withTransaction {
            val old = id?.takeIf { it > 0 }?.let { noteDao.getById(it) }
            val noteId = if (id == null || id <= 0 || old == null) {
                noteDao.insert(
                    Note(
                        id = id?.takeIf { it > 0 } ?: 0,
                        title = title, body = body, envelopeStyle = envelopeStyle,
                        createdAt = createdAt ?: now, updatedAt = now, mood = mood, tags = tags,
                        backgroundKey = backgroundKey, fontFamily = fontFamily, fontSizeSp = fontSizeSp,
                        fontColorHex = fontColorHex, textAlign = textAlign, fold = fold,
                        foldPaperSize = foldPaperSize, envelopeColorHex = envelopeColorHex,
                        envelopeBackgroundPath = envelopeBackgroundPath,
                        envelopeCropX = envelopeCropX.coerceIn(0f, 1f), envelopeCropY = envelopeCropY.coerceIn(0f, 1f),
                        envelopePatternKey = envelopePatternKey, paraStyle = paraStyle, stickers = stickers, templateId = templateId,
                        locationLat = (locationLat ?: 0.0).coerceIn(-90.0, 90.0),
                        locationLng = (locationLng ?: 0.0).coerceIn(-180.0, 180.0),
                        locationName = locationName.orEmpty(),
                        weatherText = weatherText.orEmpty(),
                        weatherTempC = weatherTempC ?: 0.0,
                        warehouseId = warehouseId ?: 0L,
                    ),
                )
            } else id

            val previousAttachments = if (old != null) attachmentDao.getByNote(noteId) else emptyList()
            val nextNote = (old ?: Note(id = noteId, createdAt = createdAt ?: now)).copy(
                title = title, body = body, envelopeStyle = envelopeStyle,
                createdAt = createdAt ?: old?.createdAt ?: now, updatedAt = now,
                mood = mood, tags = tags, backgroundKey = backgroundKey, fontFamily = fontFamily,
                fontSizeSp = fontSizeSp, fontColorHex = fontColorHex, textAlign = textAlign,
                fold = fold, foldPaperSize = foldPaperSize, envelopeColorHex = envelopeColorHex,
                envelopeBackgroundPath = envelopeBackgroundPath,
                envelopeCropX = envelopeCropX.coerceIn(0f, 1f), envelopeCropY = envelopeCropY.coerceIn(0f, 1f),
                envelopePatternKey = envelopePatternKey, paraStyle = paraStyle, stickers = stickers, templateId = templateId,
                locationLat = (locationLat ?: old?.locationLat ?: 0.0).coerceIn(-90.0, 90.0),
                locationLng = (locationLng ?: old?.locationLng ?: 0.0).coerceIn(-180.0, 180.0),
                locationName = locationName ?: old?.locationName.orEmpty(),
                weatherText = weatherText ?: old?.weatherText.orEmpty(),
                weatherTempC = weatherTempC ?: old?.weatherTempC ?: 0.0,
                warehouseId = warehouseId ?: old?.warehouseId ?: 0L,
            )
            if (old != null) {
                ensureBaseline(old, previousAttachments)
                val changed = old.copy(updatedAt = nextNote.updatedAt) != nextNote ||
                    previousAttachments.map { listOf(it.kind, it.path, it.extra, it.position) } !=
                    pendingAttachments.map { listOf(it.kind, it.path, it.extra, it.position) }
                if (changed) addRevision(old, previousAttachments, now)
                // 2.2.4: 最后修改时间 moves only on a real edit. Saving a letter that was just looked at (opened in the
                // editor and saved unchanged) keeps its time, so the 最后修改时间 sort never reorders on a view.
                if (!changed) return@withTransaction noteId
                noteDao.update(nextNote)
            }
            attachmentDao.deleteByNote(noteId)
            pendingAttachments.forEach { pending ->
                attachmentDao.insert(Attachment(noteId = noteId, kind = pending.kind, path = pending.path,
                    extra = pending.extra, position = pending.position, createdAt = now))
            }
            if (old == null) addRevision(nextNote, pendingAttachments.map { Attachment(noteId = noteId, kind = it.kind, path = it.path, extra = it.extra, position = it.position, createdAt = now) }, now)
            noteId
        }

    }

    /** Attachments of a note, in display order, as a live stream. */
    fun observeAttachments(noteId: Long): Flow<List<Attachment>> =
        attachmentDao.observeByNote(noteId)

    fun observeGalleryAttachments(): Flow<List<Attachment>> = attachmentDao.observeGallery()

    fun observeAllAttachments(): Flow<List<Attachment>> = attachmentDao.observeAllAttachments()

    suspend fun getAttachments(noteId: Long): List<Attachment> =
        attachmentDao.getByNote(noteId)

    /**
     * 2.2.0 月度回顾: the numbers of [month], read from the letters on this device (review letters themselves,
     * template 25, are not counted).
     */
    suspend fun monthStats(month: java.time.YearMonth, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): com.zilo1002.cangxia.data.templates.MonthStats {
        val photos = attachmentDao.getLivePhotosOnce().groupingBy { it.noteId }.eachCount()
        val letters = noteDao.getLiveOnce().filter { it.templateId != com.zilo1002.cangxia.data.templates.MONTH_REVIEW_TEMPLATE }.map {
            com.zilo1002.cangxia.data.templates.MonthLetter(it.createdAt, it.title, it.body, it.mood, photos[it.id] ?: 0)
        }
        return com.zilo1002.cangxia.data.templates.MonthStats.of(month, letters, zone)
    }

    suspend fun deleteAttachment(attachment: Attachment) =
        attachmentDao.delete(attachment)

    /** Delete a saved note and its attachment rows atomically; return local files for cleanup. */
    suspend fun deleteNote(noteId: Long): List<String>? {
        val note = noteDao.getById(noteId) ?: return null
        val attachments = attachmentDao.getByNote(noteId)
        val noteComments = commentDao.getByNote(noteId)
        val revisions = revisionDao.forNote(noteId)
        val historicalPaths = revisions.flatMap { revision ->
            runCatching {
                val root = org.json.JSONObject(revision.snapshotJson)
                val attachmentPaths = NoteRevisionSnapshot.decode(revision.snapshotJson).second.map { it.path }
                attachmentPaths + root.optJSONObject("note")?.optString("envelopeBackgroundPath").orEmpty() +
                    StickerLayer.drawnFiles(root.optJSONObject("note")?.optString("stickers"))
            }.getOrDefault(emptyList())
        }
        db.withTransaction {
            attachmentDao.deleteByNote(noteId)
            commentDao.deleteByNote(noteId)
            revisionDao.deleteForNote(noteId)
            noteDao.delete(note)
        }
        return (attachments.map { it.path } + noteComments.map { it.mediaPath } + historicalPaths + listOf(note.envelopeBackgroundPath) + StickerLayer.drawnFiles(note.stickers)).filter { it.isNotBlank() }.distinct()
    }

    /** 回收站 (1.8.0) */
    fun observeTrash(): Flow<List<Note>> = noteDao.observeTrash()

    suspend fun moveToTrash(noteId: Long, now: Long = System.currentTimeMillis()): Boolean =
        noteDao.setDeletedAt(noteId, now.coerceAtLeast(1)) > 0

    suspend fun restoreFromTrash(noteId: Long): Boolean = noteDao.setDeletedAt(noteId, 0) > 0

    /** 1.8.6 置顶 / 取消置顶. */
    suspend fun setPinned(noteId: Long, pinned: Boolean, now: Long = System.currentTimeMillis()): Boolean =
        noteDao.setPinnedAt(noteId, if (pinned) now.coerceAtLeast(1) else 0) > 0

    /** 2.2.9 笔记连线密码: [hash] from NoteLock.hash, or "" to remove the lock. */
    suspend fun setLockHash(noteId: Long, hash: String): Boolean = noteDao.setLockHash(noteId, hash) > 0

    suspend fun setImportance(noteId: Long, importance: Int): Boolean = noteDao.setImportance(noteId, importance.coerceIn(0, 5)) > 0

    suspend fun setTags(noteId: Long, tags: String): Boolean = noteDao.setTags(noteId, tags, System.currentTimeMillis()) > 0

    /** 2.0.0: tick / untick the choice mark at [at] in a saved letter; returns the new body, or null. */
    /**
     * 2.0.8: the tick updates 修改时间, and with [snapshot] (the first tick since the letter was opened) the state
     * before it is kept as one history version, so a run of mistaken ticks can be undone in one step.
     */
    suspend fun toggleChoice(noteId: Long, at: Int, snapshot: Boolean = false): Note? = db.withTransaction {
        val note = noteDao.getById(noteId) ?: return@withTransaction null
        val body = ChoiceMarks.toggleAt(note.body, at) ?: return@withTransaction null
        val now = System.currentTimeMillis()
        if (snapshot) {
            val attachments = attachmentDao.getByNote(note.id)
            ensureBaseline(note, attachments)
            addRevision(note, attachments, now)
        }
        val updated = note.copy(body = body, updatedAt = now)
        noteDao.update(updated)
        updated
    }

    /** Ids of trashed letters whose 30 days are over. */
    suspend fun expiredTrashIds(now: Long = System.currentTimeMillis()): List<Long> =
        noteDao.getTrashOnce().filter { Trash.isExpired(it.deletedAt, now) }.map { it.id }

    suspend fun trashIds(): List<Long> = noteDao.getTrashOnce().map { it.id }

    suspend fun noteRevisions(noteId: Long): List<NoteRevision> = db.withTransaction {
        val note = noteDao.getById(noteId) ?: return@withTransaction emptyList()
        ensureBaseline(note, attachmentDao.getByNote(noteId))
        revisionDao.forNote(noteId)
    }

    suspend fun restoreRevision(noteId: Long, revisionId: Long): Boolean = db.withTransaction {
        val current = noteDao.getById(noteId) ?: return@withTransaction false
        val revision = revisionDao.get(noteId, revisionId) ?: return@withTransaction false
        val currentAttachments = attachmentDao.getByNote(noteId)
        val (restored, restoredAttachments) = NoteRevisionSnapshot.decode(revision.snapshotJson)
        val now = System.currentTimeMillis()
        addRevision(current, currentAttachments, now)
        noteDao.update(restored.copy(id = noteId, createdAt = current.createdAt, updatedAt = now, deletedAt = current.deletedAt, pinnedAt = current.pinnedAt,
            lockHash = current.lockHash, warehouseId = current.warehouseId, backgroundKey = PaperWriting.resolveKey(restored.backgroundKey)))
        attachmentDao.deleteByNote(noteId)
        restoredAttachments.forEachIndexed { index, item ->
            attachmentDao.insert(Attachment(noteId = noteId, kind = item.kind, path = item.path,
                extra = item.extra, position = index, createdAt = now))
        }
        true
    }

    private suspend fun ensureBaseline(note: Note, attachments: List<Attachment>? = null) {
        if (revisionDao.forNote(note.id).isEmpty()) addRevision(note, attachments ?: attachmentDao.getByNote(note.id), note.updatedAt)
    }

    private suspend fun addRevision(note: Note, attachments: List<Attachment>, savedAt: Long) {
        revisionDao.insert(NoteRevision(noteId = note.id, savedAt = savedAt, title = note.title,
            body = note.body, snapshotJson = NoteRevisionSnapshot.encode(note, attachments)))
    }

    suspend fun deleteNoteAttachments(noteId: Long) =
        attachmentDao.deleteByNote(noteId)

    /** Split a note's comma-joined tags into a clean list (no '#', no blanks). */
    fun tagsList(note: Note): List<String> =
        note.tags.split(",")
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }

    /** Rename one exact tag across all notes, preserving each note's creation time and content. */
    suspend fun renameTag(oldTag: String, newTag: String) {
        val old = oldTag.trim().removePrefix("#")
        val new = TagText.single(newTag)
        require(old.isNotBlank() && new.isNotBlank())
        if (old == new) return
        db.withTransaction {
            noteDao.getAllOnce().forEach { note ->
                val tags = tagsList(note)
                if (old in tags) {
                    val updated = tags.map { if (it == old) new else it }.distinct().joinToString(",")
                    val now = System.currentTimeMillis()
                    ensureBaseline(note)
                    addRevision(note, attachmentDao.getByNote(note.id), now)
                    noteDao.update(note.copy(tags = updated, updatedAt = now))
                }
            }
        }
    }

    /** Remove one exact tag from every note without deleting any records. */
    suspend fun deleteTag(tag: String) {
        val target = tag.trim().removePrefix("#")
        if (target.isBlank()) return
        db.withTransaction {
            noteDao.getAllOnce().forEach { note ->
                val tags = tagsList(note)
                if (target in tags) {
                    val now = System.currentTimeMillis()
                    ensureBaseline(note)
                    addRevision(note, attachmentDao.getByNote(note.id), now)
                    noteDao.update(note.copy(tags = tags.filterNot { it == target }.joinToString(","), updatedAt = now))
                }
            }
        }
    }

    // 2.5.1.7 邮仓与碎碎念 -------------------------------------------------

    fun observeWarehouses(): Flow<List<Warehouse>> = warehouseDao.observeAll()

    suspend fun allWarehousesOnce(): List<Warehouse> = warehouseDao.getAllOnce()

    /** Create a warehouse; [parentId] 0 = 一级仓，非 0 时父仓必须是一级仓（最多两级）。 */
    suspend fun createWarehouse(name: String, parentId: Long = 0L): Long {
        val clean = name.trim()
        require(clean.isNotBlank())
        if (parentId > 0L) {
            val parent = warehouseDao.getById(parentId)
            require(WarehouseTree.canHostChild(parent)) { "second level only under a first-level warehouse" }
        }
        return warehouseDao.insert(Warehouse(name = clean, parentId = parentId))
    }

    suspend fun renameWarehouse(id: Long, name: String) {
        val clean = name.trim()
        if (clean.isBlank()) return
        warehouseDao.getById(id)?.let { warehouseDao.update(it.copy(name = clean)) }
    }

    /**
     * 整仓删除：仓内笔记（连同媒体文件路径）、二级仓及其笔记一并删除，绝不只删空壳留孤儿。
     * 返回要清理的本地文件名。删一级仓时子树整体删除；删二级仓时只删该仓笔记。
     */
    suspend fun deleteWarehouse(rootId: Long): List<String> {
        val all = warehouseDao.getAllOnce()
        val ids = WarehouseTree.subtreeIds(all, rootId)
        if (ids.isEmpty()) return emptyList()
        val notes = noteDao.getLiveOnce().filter { it.warehouseId in ids }
        val files = mutableListOf<String>()
        for (note in notes) deleteNote(note.id)?.let(files::addAll)
        db.withTransaction { ids.forEach { warehouseDao.deleteById(it) } }
        return files.distinct()
    }

    /** 笔记跨仓移动（“移动”只有这一种含义）：只改归属，不动内容/时间/标签/媒体。 */
    suspend fun moveNotesToWarehouse(noteIds: Collection<Long>, warehouseId: Long) {
        val valid = if (warehouseId <= 0L) 0L else warehouseId
        db.withTransaction { noteIds.forEach { noteDao.setWarehouse(it, valid) } }
    }

    fun observeComments(): Flow<List<NoteComment>> = commentDao.observeAll()

    fun observeComments(noteId: Long): Flow<List<NoteComment>> = commentDao.observeByNote(noteId)

    suspend fun commentsOf(noteId: Long): List<NoteComment> = commentDao.getByNote(noteId)

    /** [mediaPath] must already be an app-owned media file name (copied on import). */
    suspend fun addComment(noteId: Long, text: String, mediaPath: String = "", mediaKind: String = ""): Long =
        commentDao.insert(NoteComment(noteId = noteId, text = text, mediaPath = mediaPath, mediaKind = mediaKind))

    /** Deletes one comment; returns its media file name ("" = nothing to clean). */
    suspend fun deleteComment(commentId: Long): String {
        val comment = commentDao.getById(commentId) ?: return ""
        commentDao.deleteById(commentId)
        return comment.mediaPath
    }

    suspend fun loadDraft(key: String): Draft? = draftDao.getByKey(key)
    suspend fun saveDraft(key: String, title: String, body: String, envelopeStyle: String, richJson: String = "{}") {
        draftDao.save(
            Draft(
                key = key,
                title = title,
                body = body,
                envelopeStyle = envelopeStyle,
                updatedAt = System.currentTimeMillis(),
                richJson = richJson,
            ),
        )
    }

    suspend fun deleteDraft(key: String) = draftDao.deleteByKey(key)
    suspend fun deleteStaleNewDrafts(keep: String) = draftDao.deleteStaleNewDrafts(keep)
}
