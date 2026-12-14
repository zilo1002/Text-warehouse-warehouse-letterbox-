package com.zilo1002.cangxia.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReaderChoiceTickTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun tickUpdatesTimeAndOnlyTheFirstTickKeepsAVersion() = runBlocking {
        val repo = NoteRepository(db)
        val id = db.noteDao().insert(Note(title = "list", body = "☐ milk\n☐ eggs", createdAt = 1, updatedAt = 1))

        val first = repo.toggleChoice(id, 0, snapshot = true)
        assertNotNull(first)
        assertEquals("☑ milk\n☐ eggs", first!!.body)
        assertTrue(first.updatedAt > 1)
        val afterFirst = db.noteRevisionDao().forNote(id)
        assertTrue(afterFirst.any { it.body == "☐ milk\n☐ eggs" })

        val second = repo.toggleChoice(id, "☑ milk\n".length, snapshot = false)
        assertEquals("☑ milk\n☑ eggs", second!!.body)
        assertEquals(afterFirst.size, db.noteRevisionDao().forNote(id).size)
        assertEquals("☑ milk\n☑ eggs", db.noteDao().getById(id)!!.body)
    }

    @Test
    fun renamingATagToItselfChangesNothing() = runBlocking {
        val repo = NoteRepository(db)
        val id = db.noteDao().insert(Note(title = "t", body = "b", tags = "a,b", createdAt = 1, updatedAt = 1))
        repo.renameTag("a", "#a")
        assertEquals(1L, db.noteDao().getById(id)!!.updatedAt)
        assertTrue(db.noteRevisionDao().forNote(id).isEmpty())
    }
}
