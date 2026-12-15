package com.zilo1002.cangxia.data.templates

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.AppDatabase
import com.zilo1002.cangxia.data.BackupManager
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.templates.TemplateCatalog
import com.zilo1002.cangxia.ui.templates.TemplateRenderers
import com.zilo1002.cangxia.ui.templates.TplInput
import com.zilo1002.cangxia.ui.templates.TplPainter
import kotlinx.coroutines.runBlocking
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

/** 2.2.2 新建模板: building, saving, reading back, drawing and carrying the writer's own templates in backups. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UserTemplatesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun clean() {
        File(context.filesDir, "user_templates.json").delete()
        UserTemplateStore.resetForTests()
    }

    @After
    fun after() = clean()

    @Test
    fun labelsAreCleanedAndKeysKeptAcrossEdits() {
        val t = UserTemplate.build("u1", "  植物 观察 ", listOf("名称：", "  ", "浇水:日期", "名称", "光照\n时长"), null, 10L)!!
        assertEquals("植物 观察", t.name)
        assertEquals(listOf("名称", "浇水 日期", "光照 时长"), t.fields.map { it.label })
        assertEquals(listOf("f1", "f2", "f3"), t.fields.map { it.key })
        val edited = UserTemplate.build("u1", "植物观察", listOf("光照 时长", "名称", "花期"), t, 20L)!!
        assertEquals(listOf("f3", "f1", "f4"), edited.fields.map { it.key })
        assertEquals(10L, edited.createdAt)
        assertEquals(20L, edited.updatedAt)
        assertNull(UserTemplate.build("u1", "", listOf("a"), null, 1L))
        assertNull(UserTemplate.build("u1", "x", listOf(" ", "：："), null, 1L))
        assertTrue(UserTemplate.cleanLabel("一二三四五六七八九十一二三四").length <= UserTemplate.MAX_LABEL)
    }

    @Test
    fun savedTemplatesWorkLikeBuiltInOnes() {
        val id = UserTemplateStore.newId(1_797_000_000_000L)
        assertTrue(UserTemplateStore.isUserId(id))
        assertTrue(!UserTemplateStore.isUserId("07"))
        val t = UserTemplate.build(id, "植物观察", listOf("名称", "浇水"), null, 5L)!!
        UserTemplateStore.save(context, t)
        UserTemplateStore.resetForTests()
        val lt = TemplateCatalog.get(context, id)!!
        assertEquals("植物观察", lt.displayName)
        assertEquals("名称：\n浇水：", lt.skeleton("zh"))
        assertEquals("名称: \n浇水: ", lt.skeleton("en"))
        val doc = TemplateDoc.parse(lt, "绿萝", "名称：绿萝\n浇水：周三\n叶子又长了一片", emptyList(), 0L)
        assertEquals("绿萝", doc.value("f1"))
        assertEquals("周三", doc.value("f2"))
        assertEquals(listOf("叶子又长了一片"), doc.lines)
        assertTrue(TemplateCatalog.exists(context, id))
        val renderer = TemplateRenderers.get(id)
        assertNotNull(renderer)
        val input = TplInput(lt, doc, "zh", photo = { null }, art = { null })
        assertTrue(renderer!!.draw(TplPainter(null, 1f), input) >= 600f)
        UserTemplateStore.delete(context, id)
        assertNull(TemplateCatalog.get(context, id))
        assertTrue(!TemplateCatalog.exists(context, id))
    }

    @Test
    fun templatesTravelWithTheBackup(): Unit = runBlocking {
        val source = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val target = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        try {
            val t = UserTemplate.build("uabc", "读书卡", listOf("书名", "作者"), null, 7L)!!
            UserTemplateStore.save(context, t)
            source.noteDao().insert(Note(id = 5, title = "t", body = "书名：x", createdAt = 1L, updatedAt = 2L, templateId = "uabc"))
            val archive = File(context.cacheDir, "tpl-${System.nanoTime()}.cangxia")
            BackupManager.export(context, source, Uri.fromFile(archive))
            UserTemplateStore.delete(context, "uabc")
            assertNull(UserTemplateStore.get(context, "uabc"))
            BackupManager.restore(context, target, Uri.fromFile(archive))
            assertEquals(listOf("书名", "作者"), UserTemplateStore.get(context, "uabc")!!.fields.map { it.label })
            assertEquals("uabc", target.noteDao().getById(5)!!.templateId)
            archive.delete()
        } finally {
            source.close(); target.close()
        }
    }
}
