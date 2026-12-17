package com.zilo1002.cangxia.data

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** 2.2.7 表格字段: definitions, moves, values, the JSON file and backups. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TableFieldsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun clean() {
        File(context.filesDir, "table_fields.json").delete()
        TableFieldStore.resetForTests()
    }

    @After
    fun after() = clean()

    private val mood = TableField("fmood1", "Feel", TableFieldType.SELECT, options = listOf(TableOption("oa", "好", 2), TableOption("ob", "坏", 5)))

    @Test
    fun defaultsKeepTheOldColumnsAndHideModified() {
        val d = TableFields.defaults()
        assertEquals(listOf("created", "mood", "tags", "length", "updated"), d.map { it.id })
        assertEquals(listOf("updated"), d.filter { it.hidden }.map { it.id })
        assertEquals(TableData(d), TableFields.fromJson(null))
        assertEquals(TableData(d), TableFields.fromJson("not json"))
    }

    @Test
    fun everyTypeRoundTripsThroughJson() {
        var fields = TableFields.defaults()
        for ((i, t) in TableFieldType.entries.withIndex()) {
            fields = TableFields.added(fields, TableField("f$i", "F$i", t, options = if (t.hasOptions) mood.options else emptyList()))!!
        }
        fields = TableFields.edited(fields, "mood", "情绪")!!
        val data = TableData(fields, mapOf(7L to mapOf("f0" to "hi", "f6" to "4")))
        assertEquals(data, TableFields.fromJson(TableFields.toJson(data).toString()))
        assertEquals(7, TableFieldType.entries.size)
    }

    @Test
    fun missingBuiltInsAreAddedAndBadFieldsDropped() {
        val json = """{"version":1,"fields":[{"id":"length","name":"","hidden":true},{"id":"x","type":"text","name":"bad"},{"id":"f1","type":"nope","name":"n"}]}"""
        val d = TableFields.fromJson(json)
        assertEquals(listOf("length", "created", "mood", "tags", "updated"), d.fields.map { it.id })
        assertTrue(d.fields.first().hidden)
    }

    @Test
    fun renameMoveHideAndDelete() {
        var f = TableFields.added(TableFields.defaults(), mood)!!
        assertNull(TableFields.edited(f, mood.id, "  "))
        f = TableFields.edited(f, "created", "写于")!!
        assertEquals("写于", f.first().name)
        f = TableFields.edited(f, "created", "")!!
        assertEquals("", f.first().name)
        f = TableFields.moved(f, mood.id, -1)
        assertEquals(listOf("created", "mood", "tags", mood.id, "updated", "length"), f.map { it.id })
        f = TableFields.visibility(f, "mood", false)
        assertTrue(f.first { it.id == "mood" }.hidden)
        f = TableFields.moved(f, mood.id, -1)
        assertEquals(listOf("created", "mood", mood.id, "tags", "updated", "length"), f.map { it.id })
        val data = TableFields.deleted(TableData(f, mapOf(1L to mapOf(mood.id to "oa"), 2L to mapOf(mood.id to "ob", "fx" to "1"))), mood.id)
        assertFalse(data.fields.any { it.id == mood.id })
        assertEquals(mapOf(2L to mapOf("fx" to "1")), data.values)
        // Built-ins are never deleted, only hidden.
        assertTrue(TableFields.deleted(data, "tags").fields.first { it.id == "tags" }.hidden)
    }

    @Test
    fun valuesAreCleanedByType() {
        assertEquals("12.5", TableFields.cleanValue(TableFieldType.NUMBER, "12,50"))
        assertEquals("3", TableFields.cleanValue(TableFieldType.NUMBER, "3.0"))
        assertNull(TableFields.cleanValue(TableFieldType.NUMBER, "abc"))
        assertEquals("2026-12-17", TableFields.cleanValue(TableFieldType.DATE, "2026-12-17"))
        assertNull(TableFields.cleanValue(TableFieldType.DATE, "17/12"))
        assertEquals("oa", TableFields.cleanValue(TableFieldType.SELECT, "oa", mood.options))
        assertNull(TableFields.cleanValue(TableFieldType.SELECT, "zz", mood.options))
        assertEquals("oa,ob", TableFields.cleanValue(TableFieldType.MULTI, "oa,zz,ob,oa", mood.options))
        assertEquals("1", TableFields.cleanValue(TableFieldType.CHECKBOX, "1"))
        assertNull(TableFields.cleanValue(TableFieldType.CHECKBOX, ""))
        assertEquals("5", TableFields.cleanValue(TableFieldType.RATING, "5"))
        assertNull(TableFields.cleanValue(TableFieldType.RATING, "6"))
    }

    @Test
    fun storeKeepsValuesInTheFile() {
        TableFieldStore.updateFields(context) { TableFields.added(it, mood) }
        TableFieldStore.setValue(context, 4L, mood.id, "ob")
        TableFieldStore.resetForTests()
        assertEquals(mapOf(mood.id to "ob"), TableFieldStore.row(context, 4L))
        TableFieldStore.setValue(context, 4L, mood.id, "")
        assertEquals(emptyMap<String, String>(), TableFieldStore.row(context, 4L))
    }

    @Test
    fun fieldsAndValuesTravelWithTheBackup(): Unit = runBlocking {
        val source = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        val target = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
        try {
            TableFieldStore.updateFields(context) { TableFields.added(it, mood) }
            TableFieldStore.setValue(context, 9L, mood.id, "oa")
            source.noteDao().insert(Note(id = 9, title = "t", body = "x", createdAt = 1L, updatedAt = 2L))
            source.noteDao().insert(Note(id = 10, title = "u", body = "y", createdAt = 1L, updatedAt = 2L))
            val archive = File(context.cacheDir, "table-${System.nanoTime()}.cangxia")
            BackupManager.export(context, source, Uri.fromFile(archive))
            clean()
            BackupManager.restore(context, target, Uri.fromFile(archive))
            assertTrue(TableFieldStore.get(context).fields.any { it.id == mood.id })
            assertEquals(mapOf(mood.id to "oa"), TableFieldStore.row(context, 9L))
            assertEquals(emptyMap<String, String>(), TableFieldStore.row(context, 10L))
            archive.delete()
        } finally {
            source.close(); target.close()
        }
    }
}
