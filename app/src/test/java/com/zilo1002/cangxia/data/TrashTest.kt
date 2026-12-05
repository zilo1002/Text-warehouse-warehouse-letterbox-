package com.zilo1002.cangxia.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TrashTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun daysLeftCountsDownFromThirtyAndExpires() {
        val t = 1_000_000_000_000L
        assertEquals(30, Trash.daysLeft(t, t))
        assertEquals(30, Trash.daysLeft(t, t + 1))
        assertEquals(1, Trash.daysLeft(t, t + Trash.KEEP_MS - 1))
        assertEquals(0, Trash.daysLeft(t, t + Trash.KEEP_MS))
        assertFalse(Trash.isExpired(t, t + Trash.KEEP_MS - 1))
        assertTrue(Trash.isExpired(t, t + Trash.KEEP_MS))
        assertFalse(Trash.isExpired(0, Long.MAX_VALUE))
    }

    @Test
    fun trashedLettersLeaveTheListAndComeBackWhenRestored() = runBlocking {
        val repo = NoteRepository(db)
        val dao = db.noteDao()
        val a = dao.insert(Note(title = "a", createdAt = 1))
        val b = dao.insert(Note(title = "b", createdAt = 2))
        db.attachmentDao().insert(Attachment(noteId = a, kind = "photo", path = "a.jpg"))

        assertTrue(repo.moveToTrash(a, now = 50))
        assertEquals(listOf(b), dao.observeAll().first().map { it.id })
        assertEquals(listOf(a), dao.observeTrash().first().map { it.id })
        assertEquals(1, dao.count())
        assertTrue(db.attachmentDao().observeGallery().first().isEmpty())
        assertEquals(listOf(b), dao.getLiveOnce().map { it.id })

        assertEquals(listOf(a), repo.expiredTrashIds(now = 50 + Trash.KEEP_MS))
        assertTrue(repo.expiredTrashIds(now = 51).isEmpty())

        assertTrue(repo.restoreFromTrash(a))
        assertEquals(listOf(b, a), dao.observeAll().first().map { it.id })
        assertEquals(1, db.attachmentDao().observeGallery().first().size)
        assertTrue(dao.observeTrash().first().isEmpty())
    }
}
