package com.zilo1002.cangxia.data.templates

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.AppDatabase
import com.zilo1002.cangxia.data.BackupManager
import com.zilo1002.cangxia.data.Note
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** 2.2.3 新建文件夹: naming rules, membership, order, deleting and carrying the writer's folders in backups. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UserFoldersTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val reserved = listOf("收藏", "最近使用")

    @Before
    fun clean() {
        File(context.filesDir, "template_folders.json").delete()
        File(context.filesDir, "user_templates.json").delete()
        UserFolderStore.resetForTests()
        UserTemplateStore.resetForTests()
    }

    @After
    fun after() = clean()

    private fun folder(id: String, name: String, ids: List<String> = emptyList(), at: Long = 1L) = UserFolder(id, name, ids, at, at)

    @Test
    fun namesAreCleanedAndLimited() {
        assertEquals("植物 观察", UserFolders.cleanName("  植物\n  观察 "))
        assertEquals(UserFolders.MAX_NAME, UserFolders.cleanName("一二三四五六七八九十一二三四五").length)
        // Code points: an emoji is never cut in half.
        val emoji = "🌿".repeat(13)
        val cut = UserFolders.limit(emoji)
        assertEquals(12, cut.codePointCount(0, cut.length))
        assertTrue(UserFolders.isFolderId(UserFolders.newId(1_797_000_000_000L)))
        assertFalse(UserFolders.isFolderId("favorites"))
        assertFalse(UserFolders.isFolderId("u123"))
    }

    @Test
    fun emptyAndDuplicateNamesAreRefused() {
        val list = listOf(folder("d1", "植物"), folder("d2", "Travel"))
        assertEquals(FolderNameCheck.EMPTY, UserFolders.check("   ", list, reserved))
        assertEquals(FolderNameCheck.DUPLICATE, UserFolders.check(" 植物 ", list, reserved))
        assertEquals(FolderNameCheck.DUPLICATE, UserFolders.check("travel", list, reserved))
        // The built-in folders keep their names to themselves.
        assertEquals(FolderNameCheck.DUPLICATE, UserFolders.check("收藏", list, reserved))
        assertEquals(FolderNameCheck.DUPLICATE, UserFolders.check("最近使用", list, reserved))
        assertEquals(FolderNameCheck.OK, UserFolders.check("书", list, reserved))
        // Renaming a folder to its own name is fine; to another's is not.
        assertEquals(FolderNameCheck.OK, UserFolders.check("植物", list, reserved, selfId = "d1"))
        assertEquals(FolderNameCheck.DUPLICATE, UserFolders.check("植物", list, reserved, selfId = "d2"))
        assertNull(UserFolders.created(list, "d3", "TRAVEL", 5L, reserved))
        assertNull(UserFolders.renamed(list, "d2", "植物", 5L, reserved))
        assertNull(UserFolders.renamed(list, "dmissing", "新", 5L, reserved))
        val full = (1..UserFolders.MAX_FOLDERS).map { folder("d$it", "f$it") }
        assertEquals(FolderNameCheck.FULL, UserFolders.check("new", full))
    }

    @Test
    fun createRenameDeleteAndReorder() {
        val a = UserFolderStore.create(context, "植物", reserved, now = 10L)!!
        val b = UserFolderStore.create(context, "旅行", reserved, now = 11L)!!
        val c = UserFolderStore.create(context, "书", reserved, now = 12L)!!
        assertNull(UserFolderStore.create(context, "植物", reserved))
        assertNull(UserFolderStore.create(context, "收藏", reserved))
        assertEquals(listOf("植物", "旅行", "书"), UserFolderStore.list(context).map { it.name })

        assertTrue(UserFolderStore.rename(context, b.id, "远方", reserved, now = 20L))
        assertFalse(UserFolderStore.rename(context, b.id, "书", reserved))
        assertFalse(UserFolderStore.rename(context, b.id, " ", reserved))
        assertEquals("远方", UserFolderStore.get(context, b.id)!!.name)
        assertEquals(20L, UserFolderStore.get(context, b.id)!!.updatedAt)

        UserFolderStore.moveFolder(context, c.id, -1)
        assertEquals(listOf(a.id, c.id, b.id), UserFolderStore.list(context).map { it.id })
        UserFolderStore.moveFolder(context, a.id, -1) // already first
        UserFolderStore.moveFolder(context, b.id, 5)  // already last
        assertEquals(listOf(a.id, c.id, b.id), UserFolderStore.list(context).map { it.id })

        // Read back from the file.
        UserFolderStore.resetForTests()
        assertEquals(listOf("植物", "书", "远方"), UserFolderStore.list(context).map { it.name })

        // Deleting a folder takes only the grouping: the template in it stays.
        val t = UserTemplate.build("uplant", "植物观察", listOf("名称"), null, 1L)!!
        UserTemplateStore.save(context, t)
        UserFolderStore.add(context, a.id, "uplant")
        UserFolderStore.delete(context, a.id)
        assertNull(UserFolderStore.get(context, a.id))
        assertNotNull(UserTemplateStore.get(context, "uplant"))
        assertEquals(listOf(c.id, b.id), UserFolderStore.list(context).map { it.id })
    }

    @Test
    fun membershipAndOrderInsideAFolder() {
        val a = UserFolderStore.create(context, "植物", reserved)!!
        val b = UserFolderStore.create(context, "旅行", reserved)!!
        UserFolderStore.add(context, a.id, "07")
        UserFolderStore.add(context, a.id, "20")
        UserFolderStore.add(context, a.id, "uplant")
        UserFolderStore.add(context, a.id, "07") // already there: keeps its place
        assertEquals(listOf("uplant", "20", "07"), UserFolderStore.get(context, a.id)!!.templateIds)
        // A template may sit in several folders.
        UserFolderStore.add(context, b.id, "07")
        assertEquals(listOf("07"), UserFolderStore.get(context, b.id)!!.templateIds)

        UserFolderStore.moveTemplate(context, a.id, "07", -1)
        assertEquals(listOf("uplant", "07", "20"), UserFolderStore.get(context, a.id)!!.templateIds)
        UserFolderStore.moveTemplate(context, a.id, "uplant", -1)
        assertEquals(listOf("uplant", "07", "20"), UserFolderStore.get(context, a.id)!!.templateIds)
        UserFolderStore.moveTemplate(context, a.id, "uplant", 1)
        assertEquals(listOf("07", "uplant", "20"), UserFolderStore.get(context, a.id)!!.templateIds)

        UserFolderStore.remove(context, a.id, "07")
        assertEquals(listOf("uplant", "20"), UserFolderStore.get(context, a.id)!!.templateIds)
        assertEquals(listOf("07"), UserFolderStore.get(context, b.id)!!.templateIds)

        // A deleted template leaves every folder.
        UserFolderStore.add(context, b.id, "uplant")
        UserFolderStore.forgetTemplate(context, "uplant")
        assertEquals(listOf("20"), UserFolderStore.get(context, a.id)!!.templateIds)
        assertEquals(listOf("07"), UserFolderStore.get(context, b.id)!!.templateIds)
    }

    @Test
    fun mergeKeepsTheNewerCopyAndUniqueNames() {
        val here = listOf(folder("d1", "植物", listOf("07"), at = 10L), folder("d2", "旅行", at = 10L))
        val backup = listOf(
            folder("d1", "植物园", listOf("07", "20"), at = 20L), // newer: wins
            folder("d2", "OLD", at = 5L),                        // older: ignored
            folder("d3", "植物园", listOf("13"), at = 1L),        // new, but the name is taken: gets " 2"
        )
        val (merged, changed) = UserFolders.merged(here, backup)
        assertEquals(2, changed)
        assertEquals(listOf("d1", "d2", "d3"), merged.map { it.id })
        assertEquals(listOf("植物园", "旅行", "植物园 2"), merged.map { it.name })
        assertEquals(listOf("07", "20"), merged[0].templateIds)
        // Bad entries are dropped when read.
        assertNull(UserFolder.fromJson(folder("favorites", "x").toJson()))
        assertNull(UserFolder.fromJson(folder("d9", "  ").toJson()))
        assertEquals(0, UserFolderStore.mergeFromBackup(context, JSONArray()))
    }

    @Test
    fun foldersTravelWithTheBackup(): Unit = runBlocking {
        val source = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val target = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        try {
            val plants = UserFolderStore.create(context, "植物", reserved, now = 100L)!!
            val books = UserFolderStore.create(context, "书", reserved, now = 101L)!!
            UserFolderStore.add(context, plants.id, "07", now = 102L)
            UserFolderStore.add(context, plants.id, "13", now = 103L)
            UserFolderStore.add(context, books.id, "15", now = 104L)
            source.noteDao().insert(Note(id = 9, title = "t", body = "x", createdAt = 1L, updatedAt = 2L))
            val archive = File(context.cacheDir, "folders-${System.nanoTime()}.cangxia")
            BackupManager.export(context, source, Uri.fromFile(archive))

            // On this device: one folder gone, the other renamed later than the backup.
            UserFolderStore.delete(context, plants.id)
            UserFolderStore.rename(context, books.id, "读书", reserved, now = System.currentTimeMillis())
            BackupManager.restore(context, target, Uri.fromFile(archive))

            val restored = UserFolderStore.get(context, plants.id)!!
            assertEquals("植物", restored.name)
            assertEquals(listOf("13", "07"), restored.templateIds)
            assertEquals("读书", UserFolderStore.get(context, books.id)!!.name) // the newer local copy stays
            UserFolderStore.resetForTests()
            assertEquals(setOf("植物", "读书"), UserFolderStore.list(context).map { it.name }.toSet())
            archive.delete()
        } finally {
            source.close(); target.close()
        }
    }
}
