package com.zilo1002.cangxia.data

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** 2.5.1.7 邮仓 + 碎碎念 at the repository/database layer (Robolectric, in-memory Room). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WarehouseRepositoryTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var otherDb: AppDatabase
    private lateinit var repo: NoteRepository
    private lateinit var workDir: File
    private val createdMedia = mutableListOf<String>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        otherDb = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        repo = NoteRepository(db)
        workDir = File(context.cacheDir, "warehouse-tests-${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        db.close()
        otherDb.close()
        workDir.deleteRecursively()
        createdMedia.forEach { runCatching { MediaFiles.delete(context, it) } }
    }

    private suspend fun insertNote(id: Long, title: String, warehouseId: Long, updatedAt: Long = 42_000L): Long =
        db.noteDao().insert(
            Note(id = id, title = title, body = "正文$title", envelopeStyle = "plain",
                createdAt = 1_700_000_000_000L + id, updatedAt = updatedAt, warehouseId = warehouseId),
        )

    private suspend fun insertComment(noteId: Long, text: String, createdAt: Long, mediaPath: String = "", mediaKind: String = ""): Long =
        db.noteCommentDao().insert(NoteComment(noteId = noteId, text = text, mediaPath = mediaPath, mediaKind = mediaKind, createdAt = createdAt))

    @Test fun secondLevelAllowedThirdLevelRejectedAndRenameWorks() = runBlocking {
        val rootId = repo.createWarehouse("旅行")
        val childId = repo.createWarehouse("日本", parentId = rootId)
        assertEquals(rootId, db.warehouseDao().getById(childId)?.parentId)
        val failure = runCatching { repo.createWarehouse("三级仓", parentId = childId) }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
        assertEquals(2, db.warehouseDao().getAllOnce().size)
        repo.renameWarehouse(childId, "日本关西")
        assertEquals("日本关西", db.warehouseDao().getById(childId)?.name)
    }

    @Test fun notesMoveAcrossWarehousesIncludingBackToAllRecords() = runBlocking {
        val rootId = repo.createWarehouse("旅行")
        val childId = repo.createWarehouse("日本", parentId = rootId)
        val noteId = insertNote(501, "移动的信", warehouseId = rootId)
        repo.moveNotesToWarehouse(listOf(noteId), childId)
        var note = db.noteDao().getById(noteId)
        assertEquals(childId, note?.warehouseId)
        assertEquals(42_000L, note?.updatedAt)
        repo.moveNotesToWarehouse(listOf(noteId), 0L)
        note = db.noteDao().getById(noteId)
        assertEquals(0L, note?.warehouseId)
        assertEquals(42_000L, note?.updatedAt)
    }

    @Test fun deletingSecondLevelDeletesOnlyItsNotesAndComments() = runBlocking {
        val rootId = repo.createWarehouse("旅行")
        val childId = repo.createWarehouse("日本", parentId = rootId)
        val rootNote = insertNote(501, "一级仓的信", rootId)
        val childNote = insertNote(502, "二级仓的信", childId)
        insertComment(childNote, "二级仓碎碎念", 100)
        repo.deleteWarehouse(childId)
        assertNull(db.noteDao().getById(childNote))
        assertTrue(db.noteCommentDao().getAllOnce().isEmpty())
        assertNotNull(db.noteDao().getById(rootNote))
        assertNotNull(db.warehouseDao().getById(rootId))
        assertNull(db.warehouseDao().getById(childId))
    }

    @Test fun deletingFirstLevelDeletesWholeSubtreeWithNotesAndComments() = runBlocking {
        val rootId = repo.createWarehouse("旅行")
        val childId = repo.createWarehouse("日本", parentId = rootId)
        val outsideId = repo.createWarehouse("工作")
        val rootNote = insertNote(501, "一级仓的信", rootId)
        val childNote = insertNote(502, "二级仓的信", childId)
        val outsideNote = insertNote(503, "仓外的信", outsideId)
        insertComment(rootNote, "一级仓评论", 100)
        insertComment(childNote, "二级仓评论", 200)
        insertComment(outsideNote, "保留的评论", 300)
        repo.deleteWarehouse(rootId)
        assertTrue(db.warehouseDao().getAllOnce().map { it.id } == listOf(outsideId))
        assertNull(db.noteDao().getById(rootNote))
        assertNull(db.noteDao().getById(childNote))
        assertNotNull(db.noteDao().getById(outsideNote))
        assertEquals(listOf("保留的评论"), db.noteCommentDao().getAllOnce().map { it.text })
    }

    @Test fun deletingNoteDeletesItsComments() = runBlocking {
        val rootId = repo.createWarehouse("旅行")
        val noteId = insertNote(501, "要删的信", rootId)
        insertComment(noteId, "碎碎念", 100)
        repo.deleteNote(noteId)
        assertNull(db.noteDao().getById(noteId))
        assertTrue(db.noteCommentDao().getAllOnce().isEmpty())
    }

    @Test fun zipBackupRoundTripPreservesWarehouseHierarchyAndComments() = runBlocking {
        val gifPath = MediaFiles.saveBytes(context, byteArrayOf(71, 73, 70, 56, 57, 97), "gif").also(createdMedia::add)
        db.warehouseDao().insert(Warehouse(id = 101, name = "旅行", parentId = 0, createdAt = 10))
        db.warehouseDao().insert(Warehouse(id = 102, name = "日本", parentId = 101, createdAt = 20))
        val noteId = insertNote(501, "备份里的信", warehouseId = 102)
        insertComment(noteId, "带图碎碎念", 1_700_000_200_000L, mediaPath = gifPath, mediaKind = "gif")
        insertComment(noteId, "纯文字碎碎念", 1_700_000_300_000L)

        val archive = File(workDir, "warehouses.cangxia")
        BackupManager.export(context, db, Uri.fromFile(archive))
        val result = BackupManager.restore(context, otherDb, Uri.fromFile(archive))
        assertEquals(1, result.imported)

        val warehouses = otherDb.warehouseDao().getAllOnce()
        assertEquals(listOf("旅行", "日本"), warehouses.map { it.name })
        val child = warehouses.single { it.name == "日本" }
        val parent = warehouses.single { it.name == "旅行" }
        assertEquals(parent.id, child.parentId)

        val restoredNote = otherDb.noteDao().getAllOnce().single { it.title == "备份里的信" }
        assertEquals(child.id, restoredNote.warehouseId)

        val comments = otherDb.noteCommentDao().getByNote(restoredNote.id)
        assertEquals(listOf("带图碎碎念", "纯文字碎碎念"), comments.map { it.text })
        assertEquals("gif", comments[0].mediaKind)
        assertEquals(1_700_000_200_000L, comments[0].createdAt)
        createdMedia += comments.map { it.mediaPath }
        assertTrue(MediaFiles.file(context, comments[0].mediaPath).isFile)
    }

    @Test fun selectedZipExportOnlyContainsChosenNotes() = runBlocking {
        insertNote(501, "选中的信", 0)
        insertNote(502, "没选中的信", 0)
        val archive = File(workDir, "selected.cangxia")
        BackupManager.export(context, db, Uri.fromFile(archive), noteIds = setOf(501L))
        assertEquals(1, BackupManager.inspect(context, otherDb, Uri.fromFile(archive)).noteCount)
        BackupManager.restore(context, otherDb, Uri.fromFile(archive))
        assertEquals(listOf("选中的信"), otherDb.noteDao().getAllOnce().map { it.title })
    }

    @Test fun oldBackupWithoutWarehousesOrCommentsRestoresToAllRecords() = runBlocking {
        // Format-v2 manifest in the shape 2.5.1.6 wrote: no warehouseId, no comments, no warehouses key.
        val manifest = JSONObject()
            .put("formatVersion", 2)
            .put("notes", JSONArray().put(
                JSONObject()
                    .put("id", 601).put("title", "旧备份信").put("body", "旧正文")
                    .put("envelopeStyle", "plain").put("envelopeBackgroundFileEntry", "")
                    .put("createdAt", 1_700_000_000_000L).put("updatedAt", 1_700_000_001_000L)
                    .put("attachments", JSONArray()),
            ))
        val archive = File(workDir, "old-backup.zip")
        ZipOutputStream(archive.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(manifest.toString().toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        val result = BackupManager.restore(context, otherDb, Uri.fromFile(archive))
        assertEquals(1, result.imported)
        val restored = otherDb.noteDao().getAllOnce().single()
        assertEquals("旧备份信", restored.title)
        assertEquals(0L, restored.warehouseId)
        assertTrue(otherDb.warehouseDao().getAllOnce().isEmpty())
        assertTrue(otherDb.noteCommentDao().getAllOnce().isEmpty())
    }

    // 2.5.5.8 编辑页「切换邮仓」: a warehouse created in the editor lands in the same list the
    // home drawer reads, and a new note saved with that explicit warehouseId is filed there.
    @Test fun editorCreatedWarehouseReceivesNewNoteSavedWithExplicitId() = runBlocking {
        val newId = repo.createWarehouse("编辑新仓")
        assertEquals(listOf("编辑新仓"), db.warehouseDao().getAllOnce().map { it.name })
        val noteId = repo.saveNoteFull(
            id = null, title = "切换后保存的信", body = "未保存编辑都在这一封里", envelopeStyle = "plain",
            mood = "", tags = "", backgroundKey = "", fontFamily = "", fontSizeSp = 16f,
            fontColorHex = "", textAlign = "", fold = "", envelopeColorHex = "",
            envelopeBackgroundPath = "", envelopeCropX = 0f, envelopeCropY = 0f,
            pendingAttachments = emptyList(), createdAt = 1_700_000_000_037L, warehouseId = newId,
        )
        val saved = db.noteDao().getById(noteId)
        assertEquals(newId, saved?.warehouseId)
        assertEquals("未保存编辑都在这一封里", saved?.body)
        assertEquals(1_700_000_000_037L, saved?.createdAt)
    }
}
