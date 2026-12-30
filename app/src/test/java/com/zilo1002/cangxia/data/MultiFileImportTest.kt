package com.zilo1002.cangxia.data

import android.content.Context
import android.net.Uri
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * 2.5.5.1: "恢复备份/导入文件" accepts a multi-file selection. Single files each import as
 * their own note (default 原版输出, same as one-by-one), one bad file never stops the rest, every
 * failure keeps its file name + categorized reason, and backup zips keep their separate
 * single-backup manifest path instead of being imported as notes or silently dropped.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MultiFileImportTest {
    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var workDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries().build()
        workDir = File(context.cacheDir, "multi-import-tests-${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        db.close()
        workDir.deleteRecursively()
    }

    private fun fileUri(bytes: ByteArray, fileName: String): Uri =
        Uri.fromFile(File(workDir, fileName).apply { writeBytes(bytes) })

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

    private fun txtBytes(body: String = "正文一段。\n\n第二段。") = body.toByteArray(Charsets.UTF_8)

    private fun mdBytes() = "# 标题二\n\n正文内容。".toByteArray(Charsets.UTF_8)

    private fun docxBytes() = zipBytes(mapOf(
        "word/document.xml" to "<?xml version=\"1.0\" encoding=\"UTF-8\"?><w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body><w:p><w:r><w:t>Word正文一段。</w:t></w:r></w:p></w:body></w:document>"
    ))

    private fun epubBytes() = EpubCodec.buildEpub(listOf(EpubCodec.ChapterIn(title = "章节四", paragraphs = listOf("EPUB正文一段。"))))

    private fun backupZipBytes() = zipBytes(mapOf("manifest.json" to "{\"formatVersion\":2,\"notes\":[]}"))

    @Test
    fun planBatchSeparatesSinglesBackupsAndReadFailures() = runBlocking {
        val missing = Uri.fromFile(File(workDir, "gone.txt"))
        val plan = FormatRestore.planBatch(context, listOf(
            fileUri(backupZipBytes(), "backup.zip"),
            fileUri(txtBytes(), "one.txt"),
            fileUri(zipBytes(mapOf("media/photo.png" to byteArrayOf(1, 2, 3))), "backup-like.zip"),
            fileUri(mdBytes(), "two.md"),
            fileUri(docxBytes(), "three.docx"),
            fileUri(epubBytes(), "four.epub"),
            missing,
        ))
        assertEquals(listOf("one.txt", "two.md", "three.docx", "four.epub"), plan.singles.map { it.name })
        assertEquals(listOf("backup.zip", "backup-like.zip"), plan.backups.map { it.name })
        assertEquals(1, plan.failures.size)
        assertEquals("gone.txt", plan.failures.single().name)
        assertEquals(FormatRestore.ImportErrorKind.READ, plan.failures.single().kind)
        assertNotNull("a read failure keeps its Uri so the picker grant can be released", plan.failures.single().source)
        assertEquals(FormatRestore.BatchBackupAction.NONE, FormatRestore.batchBackupAction(0))
        assertEquals(FormatRestore.BatchBackupAction.RESTORE_ONE, FormatRestore.batchBackupAction(1))
        assertEquals(FormatRestore.BatchBackupAction.SKIP_MULTIPLE, FormatRestore.batchBackupAction(2))
    }

    @Test
    fun restoreSinglesBatchImportsEveryGoodFileAsItsOwnOriginalNote() = runBlocking {
        val plan = FormatRestore.planBatch(context, listOf(
            fileUri(txtBytes(), "one.txt"),
            fileUri(mdBytes(), "two.md"),
            fileUri(docxBytes(), "three.docx"),
            fileUri(epubBytes(), "four.epub"),
        ))
        assertTrue(plan.failures.isEmpty())
        val outcome = FormatRestore.restoreSinglesBatch(context, db, plan.singles)
        assertEquals(4, outcome.importedFiles)
        assertEquals(4, outcome.importedNotes)
        assertTrue(outcome.failures.isEmpty())
        val notes = db.noteDao().getAllOnce()
        assertEquals(4, notes.size)
        assertTrue("every batch-imported note defaults to 原版输出", notes.all { it.foldPaperSize == "original" })
        assertEquals(setOf("one", "标题二", "three", "章节四"), notes.map { it.title }.toSet())
    }

    @Test
    fun restoreSinglesBatchOneBadFileNeverStopsTheRest() = runBlocking {
        val plan = FormatRestore.planBatch(context, listOf(
            fileUri(txtBytes(), "good.txt"),
            fileUri("not really a doc".toByteArray(Charsets.UTF_8), "old.doc"),
            fileUri(zipBytes(mapOf("random/data.bin" to byteArrayOf(1, 2, 3))), "broken.docx"),
            fileUri(mdBytes(), "good2.md"),
        ))
        assertTrue(plan.failures.isEmpty())
        val outcome = FormatRestore.restoreSinglesBatch(context, db, plan.singles)
        assertEquals(2, outcome.importedFiles)
        assertEquals(2, outcome.importedNotes)
        assertEquals(2, outcome.failures.size)
        val byName = outcome.failures.associateBy { it.name }
        assertEquals(FormatRestore.ImportErrorKind.UNSUPPORTED, byName.getValue("old.doc").kind)
        assertEquals(FormatRestore.ImportErrorKind.PARSE, byName.getValue("broken.docx").kind)
        assertTrue(outcome.failures.all { it.message.isNotBlank() && it.source != null })
        val notes = db.noteDao().getAllOnce()
        assertEquals(2, notes.size)
        assertTrue(notes.all { it.foldPaperSize == "original" })
    }

    @Test
    fun restoreSinglesBatchSkipsBackupKindItemsInsteadOfImportingThemAsNotes() = runBlocking {
        val item = FormatRestore.BatchImportItem(
            source = fileUri(backupZipBytes(), "backup.zip"),
            name = "backup.zip",
            kind = FormatRestore.ImportKind.BACKUP_ZIP,
        )
        val outcome = FormatRestore.restoreSinglesBatch(context, db, listOf(item))
        assertEquals(0, outcome.importedFiles)
        assertEquals(0, outcome.importedNotes)
        assertEquals(1, outcome.failures.size)
        assertEquals("backup.zip", outcome.failures.single().name)
        assertEquals(FormatRestore.ImportErrorKind.PARSE, outcome.failures.single().kind)
        assertTrue(db.noteDao().getAllOnce().isEmpty())
    }

    @Test
    fun homePickerUsesMultipleDocumentsAndReleasesGrants() {
        val source = File("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt").readText()
        assertTrue("picker must allow a multi-file selection", source.contains("ActivityResultContracts.OpenMultipleDocuments()"))
        assertTrue("each picked Uri gets a persistable read grant", source.contains("takePersistableUriPermission"))
        assertTrue("batch grants are released when the import finishes", source.contains("releasePersistableUriPermission"))
        assertTrue("a single pick keeps the existing inspect/restore path", source.contains("picked.size == 1"))
    }
}
