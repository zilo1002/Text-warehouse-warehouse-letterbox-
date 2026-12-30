package com.zilo1002.cangxia.data

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * 2.5.4: a single-file import must take the same default paper as a new letter / diary (原版输出).
 * Only the new-note default changes: an already-saved note keeps its saved paper, and the
 * Note entity / old-backup fallback (a4) is untouched for compatibility.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ImportDefaultPaperTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var workDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        workDir = File(context.cacheDir, "import-paper-tests-${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        db.close()
        workDir.deleteRecursively()
    }

    private fun zipBytes(entries: Map<String, Any>): ByteArray = ByteArrayOutputStream().also { output ->
        ZipOutputStream(output).use { zip ->
            for ((name, value) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(when (value) {
                    is String -> value.toByteArray(Charsets.UTF_8)
                    is ByteArray -> value
                    else -> error("unsupported fixture")
                })
                zip.closeEntry()
            }
        }
    }.toByteArray()

    private fun importOne(bytes: ByteArray, fileName: String) = runBlocking {
        val file = File(workDir, fileName).apply { writeBytes(bytes) }
        val result = FormatRestore.restoreAny(context, db, Uri.fromFile(file))
        assertEquals(1, result.imported)
        db.noteDao().getAllOnce().single().foldPaperSize
    }

    @Test
    fun txtImportDefaultsToOriginal() {
        assertEquals("original", importOne("正文一段。\n\n第二段。".toByteArray(Charsets.UTF_8), "笔记.txt"))
    }

    @Test
    fun markdownImportDefaultsToOriginal() {
        assertEquals("original", importOne("# 标题\n\n正文一段。".toByteArray(Charsets.UTF_8), "笔记.md"))
    }

    @Test
    fun docxImportDefaultsToOriginal() {
        val xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body><w:p><w:r><w:t>正文一段。</w:t></w:r></w:p></w:body></w:document>"
        assertEquals("original", importOne(zipBytes(mapOf("word/document.xml" to xml)), "笔记.docx"))
    }

    @Test
    fun epubImportDefaultsToOriginal() {
        val bytes = EpubCodec.buildEpub(listOf(EpubCodec.ChapterIn(title = "章节", paragraphs = listOf("正文一段。"))))
        assertEquals("original", importOne(bytes, "笔记.epub"))
    }
}
