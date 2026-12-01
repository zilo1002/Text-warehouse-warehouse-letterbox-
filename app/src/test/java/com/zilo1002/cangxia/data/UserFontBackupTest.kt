package com.zilo1002.cangxia.data

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UserFontBackupTest {
    private lateinit var context: Context
    private lateinit var sourceDb: AppDatabase
    private lateinit var restoredDb: AppDatabase
    private lateinit var workDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        UserFontStore.resetForTests()
        File(context.filesDir, "fonts").deleteRecursively()
        sourceDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        restoredDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        workDir = File(context.cacheDir, "font-backup-${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        sourceDb.close()
        restoredDb.close()
        workDir.deleteRecursively()
        File(context.filesDir, "fonts").deleteRecursively()
        UserFontStore.resetForTests()
    }

    @Test
    fun aUsedImportedFontTravelsWithTheBackupUnderItsOriginalId() = runBlocking {
        val id = "user:123e4567-e89b-12d3-a456-426614174000"
        val unusedId = "user:00000000-0000-4000-8000-000000000000"
        val fontBytes = byteArrayOf(0, 1, 0, 0) + ByteArray(60) { it.toByte() }
        val source = File(workDir, "f.ttf").apply { writeBytes(fontBytes) }
        assertTrue(UserFontStore.installFromBackup(context, id, "我的手写", source))
        assertTrue(UserFontStore.installFromBackup(context, unusedId, "没用到", source))
        sourceDb.noteDao().insert(Note(id = 7, title = "t", body = "用导入字体写的信", createdAt = 1L, updatedAt = 2L, fontFamily = id))

        val archive = File(workDir, "fonts.cangxia")
        BackupManager.export(context, sourceDb, Uri.fromFile(archive))

        // A fresh install: no imported fonts yet.
        UserFontStore.delete(context, id)
        UserFontStore.delete(context, unusedId)
        assertTrue(UserFontStore.list(context).isEmpty())

        val result = BackupManager.restore(context, restoredDb, Uri.fromFile(archive))
        assertEquals(1, result.imported)
        assertEquals(id, restoredDb.noteDao().getById(7)!!.fontFamily)
        val restored = UserFontStore.list(context)
        assertEquals(listOf(id), restored.map { it.id })
        assertEquals("我的手写", restored.single().name)
        assertArrayEquals(fontBytes, UserFontStore.fileOf(context, restored.single()).readBytes())
    }
}
