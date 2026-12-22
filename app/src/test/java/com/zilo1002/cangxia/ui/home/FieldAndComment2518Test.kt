package com.zilo1002.cangxia.ui.home

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.AppDatabase
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.data.MediaKinds
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.NoteRepository
import com.zilo1002.cangxia.ui.commentInsertPath
import com.zilo1002.cangxia.ui.theme.iconOutlineColor
import com.zilo1002.cangxia.ui.theme.themeFieldTextColor
import com.zilo1002.cangxia.ui.theme.themeTextNeedsOutline
import com.zilo1002.cangxia.ui.theme.themeTextOutlineColor
import kotlinx.coroutines.runBlocking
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

/**
 * 2.5.1.8 补测 (与 [MomentsCardColorTest] 分工):
 * - 输入框已输入值: 无论对比度如何都保留主题字色; 描边只由独立判定路径决定。
 * - 图标描边: 用户自选描边色只在对比不足时生效, 对比足够绝不描。
 * - 评论纯判定与三形态落库往返: 纯文字 / 纯媒体 / 图文, 含时间戳、顺序、关库重开仍在。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FieldAndComment2518Test {
    private lateinit var context: Context
    private lateinit var repo: NoteRepository
    private var db: AppDatabase? = null
    private lateinit var dbFile: File
    private val createdMedia = mutableListOf<String>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dbFile = File(context.cacheDir, "comment2518-${System.nanoTime()}.db")
        db = openDb()
        repo = NoteRepository(db!!)
    }

    @After
    fun tearDown() {
        runCatching { db?.close() }
        db = null
        createdMedia.forEach { runCatching { MediaFiles.delete(context, it) } }
        dbFile.delete()
        runCatching { File(dbFile.path + "-wal").delete() }
        runCatching { File(dbFile.path + "-shm").delete() }
    }

    private fun openDb(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, dbFile.absolutePath)
            .allowMainThreadQueries()
            .build()

    private suspend fun insertNote(id: Long): Long =
        db!!.noteDao().insert(
            Note(
                id = id,
                title = "评论测试信$id",
                body = "正文$id",
                envelopeStyle = "plain",
                createdAt = 1_700_000_000_000L + id,
                updatedAt = 42_000L,
            ),
        )

    @Test
    fun enteredValueAlwaysKeepsThemeInkAndOutlineIsSeparate() {
        val nearWhite = Color(0xFFFBFAF6)
        val darkGround = Color(0xFF171A20)
        val chosen = Color(0xFFD64541)
        val lightInk = Color.White
        val darkInk = Color(0xFF232323)

        // 低对比: 填充仍是用户选择的原字色；自选描边另行返回。
        assertEquals(lightInk, themeFieldTextColor(lightInk, nearWhite, chosen))
        assertEquals(chosen, themeTextOutlineColor(lightInk, nearWhite, chosen))
        assertEquals(darkInk, themeFieldTextColor(darkInk, darkGround, chosen))
        assertEquals(chosen, themeTextOutlineColor(darkInk, darkGround, chosen))
        // 对比足够: 字色仍原样，且即使设置了自选色也不画描边。
        assertEquals(darkInk, themeFieldTextColor(darkInk, nearWhite, chosen))
        assertNull(themeTextOutlineColor(darkInk, nearWhite, chosen))
        assertEquals(lightInk, themeFieldTextColor(lightInk, darkGround, chosen))
        assertNull(themeTextOutlineColor(lightInk, darkGround, chosen))
        // 自动描边也独立计算；填充从不被它替换。
        assertEquals(lightInk, themeFieldTextColor(lightInk, nearWhite))
        assertEquals(Color(0xFF1F1E1D), themeTextOutlineColor(lightInk, nearWhite))
        assertEquals(darkInk, themeFieldTextColor(darkInk, darkGround))
        assertEquals(Color(0xFFFBFAF6), themeTextOutlineColor(darkInk, darkGround))
    }

    @Test
    fun commentSendGuardRejectsRapidDuplicateAndReopensAfterCompletion() {
        val guard = CommentSendGuard()
        assertTrue(guard.begin())
        assertFalse(guard.begin())
        guard.finish()
        assertTrue(guard.begin())
        guard.finish()
    }

    @Test
    fun iconChosenOutlineOnlyOnInsufficientContrast() {
        val nearWhite = Color(0xFFFBFAF6)
        val darkGround = Color(0xFF171A20)
        val chosen = Color(0xFFD64541)

        // 浅底上的白形图标: 需要描边, 自选色生效。
        assertEquals(chosen, iconOutlineColor(Color.White, nearWhite, chosen))
        // 深底上的白形图标对比足够: 不描, 自选色不出现。
        assertNull(iconOutlineColor(Color.White, darkGround, chosen))
        // 深底上的深色图标: 需要描边, 自动取浅色描边。
        assertEquals(Color.White, iconOutlineColor(Color(0xFF232323), darkGround))
        // 浅底上的深色图标: 对比足够, 不描。
        assertNull(iconOutlineColor(Color(0xFF232323), nearWhite))
    }

    @Test
    fun commentCopyFailureStoresNothingPureRule() {
        // 没有附件: 空路径。请求了附件但复制失败/空白文件名: 整条不落库, 不静默只存文字/空媒体。
        assertEquals("", commentInsertPath(mediaRequested = false, copiedPath = null))
        assertEquals("", commentInsertPath(mediaRequested = false, copiedPath = "ignored.gif"))
        assertEquals("abc.gif", commentInsertPath(mediaRequested = true, copiedPath = "abc.gif"))
        assertNull(commentInsertPath(mediaRequested = true, copiedPath = null))
        assertNull(commentInsertPath(mediaRequested = true, copiedPath = "   "))
    }

    @Test
    fun copiedMediaSurvivesSourceRemoval() {
        val source = File(context.cacheDir, "comment2518-source-${System.nanoTime()}.gif")
        source.writeBytes(byteArrayOf(71, 73, 70, 56, 57, 97)) // GIF89a
        val copied = MediaFiles.copyUri(context, Uri.fromFile(source))
        assertNotNull(copied)
        createdMedia += copied!!
        assertTrue(source.delete())
        assertTrue(MediaFiles.exists(context, copied))
        assertTrue(MediaFiles.file(context, copied).readBytes().contentEquals(byteArrayOf(71, 73, 70, 56, 57, 97)))
    }

    @Test
    fun commentThreeFormsRoundTripAndSurviveReopen() = runBlocking {
        val noteId = insertNote(501)
        val otherNoteId = insertNote(502)

        // 纯文字。
        repo.addComment(noteId, "纯文字碎碎念")
        // 纯媒体 (GIF): 文件先落进应用自有存储, 路径类型按既有规则判定。
        val gifPath = MediaFiles.saveBytes(context, byteArrayOf(71, 73, 70, 56, 57, 97), "gif")
            .also(createdMedia::add)
        assertEquals(MediaKinds.GIF, MediaKinds.kindForPicked("image/gif", gifPath))
        repo.addComment(noteId, "", gifPath, MediaKinds.kindForPicked("image/gif", gifPath))
        // 图文。
        val photoPath = MediaFiles.saveBytes(context, byteArrayOf(1, 2, 3, 4), "jpg")
            .also(createdMedia::add)
        repo.addComment(noteId, "图文碎碎念", photoPath, MediaKinds.kindForPicked("image/jpeg", photoPath))
        // 别的笔记的评论不串台 (朋友圈按篇分组的存储层依据)。
        repo.addComment(otherNoteId, "别的信的碎碎念")

        val before = repo.commentsOf(noteId)
        assertEquals(listOf("纯文字碎碎念", "", "图文碎碎念"), before.map { it.text })
        assertEquals("", before[0].mediaPath)
        assertEquals("", before[0].mediaKind)
        assertEquals(gifPath, before[1].mediaPath)
        assertEquals("gif", before[1].mediaKind)
        assertEquals(photoPath, before[2].mediaPath)
        assertEquals("photo", before[2].mediaKind)
        assertTrue(before.all { it.createdAt > 0L })
        assertTrue(before.zipWithNext().all { (a, b) -> a.createdAt <= b.createdAt })
        assertEquals(listOf("别的信的碎碎念"), repo.commentsOf(otherNoteId).map { it.text })
        assertTrue(MediaFiles.exists(context, gifPath))
        assertTrue(MediaFiles.exists(context, photoPath))

        // 关库后用同一数据库文件重开 (真机对应关闭重进应用): 三形态、时间戳与媒体引用都还在。
        db!!.close()
        db = openDb()
        repo = NoteRepository(db!!)
        val after = repo.commentsOf(noteId)
        assertEquals(before.map { it.id }, after.map { it.id })
        assertEquals(before.map { it.text }, after.map { it.text })
        assertEquals(before.map { it.mediaPath }, after.map { it.mediaPath })
        assertEquals(before.map { it.mediaKind }, after.map { it.mediaKind })
        assertEquals(before.map { it.createdAt }, after.map { it.createdAt })
    }
}
