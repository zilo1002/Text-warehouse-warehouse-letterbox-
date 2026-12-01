package com.zilo1002.cangxia.ui

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.AppDatabase
import com.zilo1002.cangxia.data.Draft
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 新建 must always open blank; editing an existing note keeps restoring its own unsaved edits. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NewNoteDraftTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun everyNewSessionHasItsOwnKeyAndExistingNotesKeepTheirs() {
        assertEquals("new:abc", draftKey(null, "abc"))
        assertEquals("new:abc", draftKey(-1, "abc"))
        assertNotEquals(draftKey(null, "first"), draftKey(null, "second"))
        assertEquals("note:42", draftKey(42, "anything"))
        assertTrue(isNewLetterDraftKey("new"))
        assertTrue(isNewLetterDraftKey("new:abc"))
        assertFalse(isNewLetterDraftKey("note:1"))
    }

    @Test
    fun onlyADraftSavedUnderTheSameKeyIsRestored() {
        val old = Draft(key = "new:first", title = "上次的标题", body = "上次没写完")
        assertNull(draftToRestore(draftKey(null, "second"), old))
        assertNull(draftToRestore(draftKey(null, "second"), Draft(key = "new", body = "1.5.x 的草稿")))
        assertEquals(old, draftToRestore("new:first", old)) // same session after rotation / process death
        val noteDraft = Draft(key = "note:7", body = "改到一半")
        assertEquals(noteDraft, draftToRestore(draftKey(7, "x"), noteDraft))
        assertNull(draftToRestore(draftKey(8, "x"), noteDraft))
        assertNull(draftToRestore("new:first", null))
    }

    @Test
    fun openingANewLetterClearsOtherNewDraftsButNeverAnExistingNotesDraft() = runBlocking {
        val dao = db.draftDao()
        dao.save(Draft(key = "new", title = "旧版草稿", body = "1.5.x"))
        dao.save(Draft(key = "new:first", title = "上次的标题", body = "上次没写完"))
        dao.save(Draft(key = "note:7", body = "改到一半"))

        val key = draftKey(null, "second")
        dao.deleteStaleNewDrafts(keep = key)
        assertNull(draftToRestore(key, dao.getByKey(key)))
        assertNull(dao.getByKey("new"))
        assertNull(dao.getByKey("new:first"))
        assertNotNull(dao.getByKey("note:7"))

        // The same session (e.g. after rotation) keeps and restores its own text.
        dao.save(Draft(key = key, body = "这次写的"))
        dao.deleteStaleNewDrafts(keep = key)
        assertEquals("这次写的", draftToRestore(key, dao.getByKey(key))?.body)
        assertEquals("改到一半", draftToRestore(draftKey(7, "second"), dao.getByKey("note:7"))?.body)
    }
}
