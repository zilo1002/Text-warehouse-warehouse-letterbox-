package com.zilo1002.cangxia.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 2.2.4: looking at a letter (or saving it unchanged) never moves it; only a real edit changes 最后修改时间. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ViewKeepsOrderTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun NoteRepository.resave(note: Note, body: String = note.body, attachments: List<PendingAttachment> = emptyList()) = saveNoteFull(
        id = note.id, title = note.title, body = body, envelopeStyle = note.envelopeStyle, mood = note.mood, tags = note.tags,
        backgroundKey = note.backgroundKey, fontFamily = note.fontFamily, fontSizeSp = note.fontSizeSp, fontColorHex = note.fontColorHex,
        textAlign = note.textAlign, fold = note.fold, foldPaperSize = note.foldPaperSize, envelopeColorHex = note.envelopeColorHex,
        envelopeBackgroundPath = note.envelopeBackgroundPath, envelopeCropX = note.envelopeCropX, envelopeCropY = note.envelopeCropY,
        envelopePatternKey = note.envelopePatternKey, pendingAttachments = attachments, createdAt = note.createdAt,
        paraStyle = note.paraStyle, stickers = note.stickers, templateId = note.templateId,
    )

    @Test
    fun openingAndSavingUnchangedKeepsTheTimeAndTheOrder() = runBlocking {
        val repo = NoteRepository(db)
        val a = db.noteDao().insert(Note(title = "a", body = "one", tags = "x", createdAt = 100, updatedAt = 100))
        val b = db.noteDao().insert(Note(title = "b", body = "two", tags = "x", createdAt = 200, updatedAt = 200))
        val order = repo.observeAllNotes().first().map { it.id }
        assertEquals(listOf(b, a), order)

        // Viewing = reading the letter and its media.
        val viewed = repo.getNote(a)!!
        repo.getAttachments(a)
        assertEquals(100L, repo.getNote(a)!!.updatedAt)

        // Opening it in the editor and saving without a change.
        repo.resave(viewed)
        assertEquals(100L, repo.getNote(a)!!.updatedAt)
        assertEquals(100L, repo.getNote(a)!!.createdAt)
        assertEquals(order, repo.observeAllNotes().first().map { it.id })

        // A real edit moves 最后修改时间 only.
        repo.resave(viewed, body = "one, edited")
        val edited = repo.getNote(a)!!
        assertTrue(edited.updatedAt > 100L)
        assertEquals(100L, edited.createdAt)
        assertEquals(order, repo.observeAllNotes().first().map { it.id })
    }
}
