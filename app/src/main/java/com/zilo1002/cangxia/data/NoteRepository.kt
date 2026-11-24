package com.zilo1002.cangxia.data

import kotlinx.coroutines.flow.Flow

/**
 * Thin wrapper over the DAOs. All data stays on this device:
 * no account, no cloud sync, no network.
 */
class NoteRepository(private val db: AppDatabase) {
    private val noteDao = db.noteDao()
    private val draftDao = db.draftDao()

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

    suspend fun loadDraft(key: String): Draft? = draftDao.getByKey(key)

    suspend fun saveDraft(key: String, title: String, body: String, envelopeStyle: String) {
        draftDao.save(
            Draft(
                key = key,
                title = title,
                body = body,
                envelopeStyle = envelopeStyle,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteDraft(key: String) = draftDao.deleteByKey(key)
}
