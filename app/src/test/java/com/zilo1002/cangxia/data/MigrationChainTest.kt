package com.zilo1002.cangxia.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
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

/**
 * Upgrades must never lose letters. These tests write a version-1 database with raw SQL
 * (the schema the first release shipped) and open it with the current Room database,
 * which runs MIGRATION_1_2 … MIGRATION_10_11. Room validates the migrated tables against
 * the entities, so a schema mismatch fails here instead of on a phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MigrationChainTest {
    private lateinit var context: Context
    private val dbName = "migration-chain-test.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    private fun createVersion1Database() {
        val file = context.getDatabasePath(dbName)
        file.parentFile?.mkdirs()
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `notes` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`title` TEXT NOT NULL, `body` TEXT NOT NULL, `envelopeStyle` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `drafts` (" +
                    "`key` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, " +
                    "`envelopeStyle` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`key`))",
            )
            db.execSQL(
                "INSERT INTO notes (id, title, body, envelopeStyle, createdAt, updatedAt) VALUES " +
                    "(1, '第一封信', '正文 🌱\n第二行', 'lace', 1700000000000, 1700000005000)",
            )
            db.execSQL(
                "INSERT INTO notes (id, title, body, envelopeStyle, createdAt, updatedAt) VALUES " +
                    "(7, '', '没有标题的信', 'plain', 1600000000000, 1600000000000)",
            )
            db.execSQL(
                "INSERT INTO drafts (`key`, title, body, envelopeStyle, updatedAt) VALUES " +
                    "('new', '草稿', '还没写完', 'plain', 1700000009000)",
            )
            db.version = 1
        } finally {
            db.close()
        }
    }

    private fun openCurrent(): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

    @Test
    fun version1DataSurvivesEveryMigrationToCurrent() = runBlocking {
        createVersion1Database()
        val db = openCurrent()
        try {
            val notes = db.noteDao().getAllOnce().associateBy { it.id }
            assertEquals(2, notes.size)
            val first = notes.getValue(1)
            assertEquals("第一封信", first.title)
            assertEquals("正文 🌱\n第二行", first.body)
            assertEquals("lace", first.envelopeStyle)
            assertEquals(1_700_000_000_000L, first.createdAt)
            assertEquals(1_700_000_005_000L, first.updatedAt)
            // New columns arrive with their declared defaults.
            assertEquals("", first.mood)
            assertEquals("", first.tags)
            assertEquals("paper", first.backgroundKey)
            assertEquals("default", first.fontFamily)
            assertEquals(18f, first.fontSizeSp)
            assertEquals("#1F1E1D", first.fontColorHex)
            assertEquals("left", first.textAlign)
            assertEquals("none", first.fold)
            assertEquals("a4", first.foldPaperSize)
            assertEquals("#FFFFFF", first.envelopeColorHex)
            assertEquals("", first.envelopeBackgroundPath)
            assertEquals(0.5f, first.envelopeCropX)
            assertEquals(0.5f, first.envelopeCropY)
            assertEquals("none", first.envelopePatternKey)
            assertEquals(0L, first.deletedAt)
            // 1.8.6 (version 11): 段落格式 and 置顶.
            assertEquals("", first.paraStyle)
            assertEquals(0L, first.pinnedAt)
            // 1.8.9 (version 12): 贴纸层.
            assertEquals("", first.stickers)
            // 2.2.0 (version 13): 模板市集.
            assertEquals("", first.templateId)
            // 2.2.9 (version 14): 笔记连线密码.
            assertEquals("", first.lockHash)
            // 2.5.1.1 (version 15): 照片定位与天气缓存, all empty until a located photo is kept.
            assertEquals(0.0, first.locationLat, 0.0)
            assertEquals(0.0, first.locationLng, 0.0)
            assertEquals("", first.locationName)
            assertEquals("", first.weatherText)
            assertEquals(0, first.importance)
            assertEquals(0.0, first.weatherTempC, 0.0)
            assertEquals("没有标题的信", notes.getValue(7).body)

            val draft = db.draftDao().getByKey("new")
            assertNotNull(draft)
            assertEquals("还没写完", draft!!.body)
            assertEquals("{}", draft.richJson)

            // Tables added along the way are usable.
            assertTrue(db.attachmentDao().getByNote(1).isEmpty())
            assertTrue(db.noteRevisionDao().forNote(1).isEmpty())
            val attachmentId = db.attachmentDao().insert(Attachment(noteId = 1, kind = "photo", path = "a.jpg"))
            assertTrue(attachmentId > 0)
            // New notes continue after the highest migrated id, never overwriting old letters.
            val newId = db.noteDao().insert(Note(title = "新信", body = "升级后写的"))
            assertTrue(newId > 7)
            assertEquals(3, db.noteDao().getAllOnce().size)
            // 置顶 is a plain column update: it does not change updatedAt.
            assertEquals(1, db.noteDao().setPinnedAt(1, 1_800_000_000_000L))
            val pinned = db.noteDao().getById(1)!!
            assertEquals(1_800_000_000_000L, pinned.pinnedAt)
            assertEquals(1_700_000_005_000L, pinned.updatedAt)
            for (level in 1..5) {
                assertEquals(1, db.noteDao().setImportance(1, level))
                assertEquals(level, db.noteDao().getById(1)!!.importance)
            }
            assertEquals(1, db.noteDao().setImportance(1, 0))
            assertEquals(0, db.noteDao().getById(1)!!.importance)
        } finally {
            db.close()
        }
    }

    @Test
    fun reopeningMigratedDatabaseKeepsData() = runBlocking {
        createVersion1Database()
        openCurrent().close()
        val db = openCurrent()
        try {
            assertEquals(2, db.noteDao().getAllOnce().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun migrationChainIsContiguousToCurrentVersion() {
        val steps = ALL_MIGRATIONS.map { it.startVersion to it.endVersion }
        assertEquals(1, steps.first().first)
        steps.zipWithNext().forEach { (a, b) -> assertEquals(a.second, b.first) }
        steps.forEach { (from, to) -> assertEquals(from + 1, to) }
        assertEquals(17, steps.last().second)
    }
}
