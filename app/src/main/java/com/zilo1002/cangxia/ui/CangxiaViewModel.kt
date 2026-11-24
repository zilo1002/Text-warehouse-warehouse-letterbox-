package com.zilo1002.cangxia.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zilo1002.cangxia.data.AppDatabase
import com.zilo1002.cangxia.data.Draft
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.NoteRepository
import com.zilo1002.cangxia.util.toDayEndMillis
import com.zilo1002.cangxia.util.toDayStartMillis
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Draft key for a letter that has never been saved, or for editing note [id]. */
fun draftKey(noteId: Long?): String =
    if (noteId == null || noteId <= 0) "new" else "note:$noteId"

class CangxiaViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NoteRepository(AppDatabase.get(application))
    private val prefs =
        application.getSharedPreferences("cangxia_prefs", Context.MODE_PRIVATE)

    /** All letters, newest first by creation time. */
    val notes: StateFlow<List<Note>> = repository.observeAllNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _daysWithNotes = MutableStateFlow<Set<String>>(emptySet())
    /** "yyyy-MM-dd" keys of days that have at least one letter. */
    val daysWithNotes: StateFlow<Set<String>> = _daysWithNotes

    private val _eyeProtection =
        MutableStateFlow(prefs.getBoolean("eye_protection", false))
    val eyeProtection: StateFlow<Boolean> = _eyeProtection

    init {
        refreshDays()
    }

    fun refreshDays() {
        viewModelScope.launch {
            _daysWithNotes.value = repository.getDaysWithNotes().toSet()
        }
    }

    fun toggleEyeProtection() {
        val next = !_eyeProtection.value
        _eyeProtection.value = next
        prefs.edit().putBoolean("eye_protection", next).apply()
    }

    fun notesOnDay(date: LocalDate): Flow<List<Note>> =
        repository.observeNotesOnDay(date.toDayStartMillis(), date.toDayEndMillis())

    suspend fun getNote(id: Long): Note? = repository.getNote(id)

    /** Saves a letter and returns its id. Editing keeps the original createdAt. */
    suspend fun saveNote(
        id: Long?,
        title: String,
        body: String,
        envelopeStyle: String,
    ): Long {
        val savedId = repository.saveNote(id, title, body, envelopeStyle)
        refreshDays()
        return savedId
    }

    suspend fun loadDraft(key: String): Draft? = repository.loadDraft(key)

    suspend fun saveDraft(key: String, title: String, body: String, envelopeStyle: String) {
        repository.saveDraft(key, title, body, envelopeStyle)
    }

    suspend fun deleteDraft(key: String) = repository.deleteDraft(key)
}
