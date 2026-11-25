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
        return if (id == null || id <= 0) {
            noteDao.insert(
                Note(
                    title = title,
                    body = body,
                    envelopeStyle = envelopeStyle,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        } else {
            val old = noteDao.getById(id)
            noteDao.update(
                (old ?: Note(id = id)).copy(
                    title = title,
                    body = body,
                    envelopeStyle = envelopeStyle,
                    updatedAt = now,
                ),
            )
            id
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
        foldPaperSize: String = "a4",
        envelopeColorHex: String,
        envelopeBackgroundPath: String,
        envelopeCropX: Float,
        envelopeCropY: Float,
        envelopePatternKey: String = "none",
        pendingAttachments: List<PendingAttachment>,
        createdAt: Long? = null,
    ): Long {
        val now = System.currentTimeMillis()
        return db.withTransaction {
            val noteId = if (id == null || id <= 0) {
                noteDao.insert(
                    Note(
                        title = title,
                        body = body,
                        envelopeStyle = envelopeStyle,
                        createdAt = createdAt ?: now,
                        updatedAt = now,
                        mood = mood,
                        tags = tags,
                        backgroundKey = backgroundKey,
                        fontFamily = fontFamily,
                        fontSizeSp = fontSizeSp,
                        fontColorHex = fontColorHex,
                        textAlign = textAlign,
                        fold = fold,
                        foldPaperSize = foldPaperSize,
                        envelopeColorHex = envelopeColorHex,
                        envelopeBackgroundPath = envelopeBackgroundPath,
                        envelopeCropX = envelopeCropX.coerceIn(0f, 1f),
                        envelopeCropY = envelopeCropY.coerceIn(0f, 1f),
                        envelopePatternKey = envelopePatternKey,
                    ),
                )
            } else {
                val old = noteDao.getById(id)
                noteDao.update(
                    (old ?: Note(id = id)).copy(
                        title = title,
                        body = body,
                        envelopeStyle = envelopeStyle,
                        createdAt = createdAt ?: old?.createdAt ?: now,
                        updatedAt = now,
                        mood = mood,
                        tags = tags,
                        backgroundKey = backgroundKey,
                        fontFamily = fontFamily,
                        fontSizeSp = fontSizeSp,
                        fontColorHex = fontColorHex,
                        textAlign = textAlign,
                        fold = fold,
                        foldPaperSize = foldPaperSize,
                        envelopeColorHex = envelopeColorHex,
                        envelopeBackgroundPath = envelopeBackgroundPath,
                        envelopeCropX = envelopeCropX.coerceIn(0f, 1f),
                        envelopeCropY = envelopeCropY.coerceIn(0f, 1f),
                        envelopePatternKey = envelopePatternKey,
                    ),
                )
                id
            }
            attachmentDao.deleteByNote(noteId)
            pendingAttachments.forEach { pending ->
                attachmentDao.insert(
                    Attachment(
                        noteId = noteId,
                        kind = pending.kind,
                        path = pending.path,
                        extra = pending.extra,
                        position = pending.position,
                        createdAt = now,
                    ),
                )
            }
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

    suspend fun deleteAttachment(attachment: Attachment) =
        attachmentDao.delete(attachment)

    /** Delete a saved note and its attachment rows atomically; return local files for cleanup. */
    suspend fun deleteNote(noteId: Long): List<String>? {
        val note = noteDao.getById(noteId) ?: return null
        val attachments = attachmentDao.getByNote(noteId)
        db.withTransaction {
            attachmentDao.deleteByNote(noteId)
            noteDao.delete(note)
        }
        return attachments.map { it.path } + listOf(note.envelopeBackgroundPath).filter { it.isNotBlank() }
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
        val new = newTag.trim().removePrefix("#")
        require(old.isNotBlank() && new.isNotBlank() && ',' !in new)
        db.withTransaction {
            noteDao.getAllOnce().forEach { note ->
                val tags = tagsList(note)
                if (old in tags) {
                    val updated = tags.map { if (it == old) new else it }.distinct().joinToString(",")
                    noteDao.update(note.copy(tags = updated, updatedAt = System.currentTimeMillis()))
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
                    noteDao.update(note.copy(tags = tags.filterNot { it == target }.joinToString(","), updatedAt = System.currentTimeMillis()))
                }
            }
        }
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
}
