package com.zilo1002.cangxia.ui.preview

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.AppDatabase
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.EpubCodec
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.NoteLock
import com.zilo1002.cangxia.data.PdfTextCodec
import com.zilo1002.cangxia.data.Warehouse
import com.zilo1002.cangxia.util.tr
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * 2.5.1.7: epub / pdf book export for one note (reading page) or many notes
 * (batch from Backup & Restore). Reading order comes from DocxExport.blocks,
 * so template notes export in reading render order. Locked notes are never
 * exported as plaintext here (the reading page gate already unlocks the
 * single-note path; batch skips locked notes). Comments are deliberately
 * NOT included: they show only in the Moments view.
 */
object BookExport {

    const val EPUB_MIME = "application/epub+zip"
    const val PDF_MIME = "application/pdf"

    private data class ChapterData(
        val title: String,
        val paragraphs: List<String>,
        val images: List<Pair<String, ByteArray>>,
        val createdAt: Long,
        val tags: String,
        val warehousePath: String,
    )

    private fun warehousePath(warehouses: List<Warehouse>, warehouseId: Long): String {
        if (warehouseId <= 0L) return ""
        val w = warehouses.firstOrNull { it.id == warehouseId } ?: return ""
        if (w.parentId == 0L) return w.name
        val parent = warehouses.firstOrNull { it.id == w.parentId } ?: return w.name
        return parent.name + "/" + w.name
    }

    private fun chapterData(context: Context, note: Note, attachments: List<Attachment>, warehouses: List<Warehouse>): ChapterData {
        val blocks = DocxExport.blocks(context, note, attachments)
        var title = note.title.trim()
        val paragraphs = mutableListOf<String>()
        val images = mutableListOf<Pair<String, ByteArray>>()
        for (block in blocks) {
            when (block) {
                is DocxExport.Block.Para -> {
                    if (block.title && title.isBlank()) title = block.text.trim()
                    if (block.title && paragraphs.isEmpty() && images.isEmpty() && block.text.trim() == title) continue
                    val text = if (block.label != null && !block.text.startsWith(block.label)) block.label + block.text else block.text
                    if (text.isNotBlank()) paragraphs += text
                }
                is DocxExport.Block.Picture -> {
                    val ext = when { block.gif -> "gif"; block.png -> "png"; else -> "jpg" }
                    val name = "img${images.size + 1}.$ext"
                    images += name to block.bytes
                    paragraphs += EpubCodec.IMG_PREFIX + name
                }
                is DocxExport.Block.Divider -> paragraphs += EpubCodec.DIVIDER
                // 2.5.7.6: tables travel as TABLE_PREFIX paragraphs; EPUB renders a real
                // <table>, the text-layer PDF converts them to grid lines in pdfBytes.
                is DocxExport.Block.Table -> paragraphs += EpubCodec.TABLE_PREFIX + block.table.encode()
            }
        }
        return ChapterData(title, paragraphs, images, note.createdAt, note.tags, warehousePath(warehouses, note.warehouseId))
    }

    private fun toJpeg(bytes: ByteArray): PdfTextCodec.JpegImage? {
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) {
            val size = PdfTextCodec.jpegSize(bytes) ?: return null
            return PdfTextCodec.JpegImage(bytes, size.first, size.second)
        }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
        return try {
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
            PdfTextCodec.JpegImage(out.toByteArray(), bmp.width, bmp.height)
        } finally {
            bmp.recycle()
        }
    }

    private fun epubBytes(context: Context, chapters: List<ChapterData>): ByteArray =
        EpubCodec.buildEpub(chapters.map { EpubCodec.ChapterIn(it.title, it.paragraphs, it.images, it.createdAt, it.tags, it.warehousePath) })

    private fun pdfBytes(chapters: List<ChapterData>): ByteArray {
        val pdfChapters = chapters.map { ch ->
            PdfTextCodec.ChapterIn(
                title = ch.title,
                paragraphs = ch.paragraphs.flatMap { para ->
                    when {
                        para.startsWith(EpubCodec.IMG_PREFIX) || para == EpubCodec.DIVIDER -> emptyList()
                        para.startsWith(EpubCodec.TABLE_PREFIX) ->
                            com.zilo1002.cangxia.data.NoteTableData.decode(para.removePrefix(EpubCodec.TABLE_PREFIX))
                                ?.let { listOf(DocxExport.tableTextLines(it).joinToString("\n")) }
                                ?: emptyList()
                        else -> listOf(para)
                    }
                },
                createdAt = ch.createdAt,
                tags = ch.tags,
                warehousePath = ch.warehousePath,
            )
        }
        val images = chapters.map { ch -> ch.images.mapNotNull { (_, bytes) -> toJpeg(bytes) } }
        return PdfTextCodec.buildPdf(pdfChapters, images)
    }

    private suspend fun loadChapters(context: Context, db: AppDatabase, noteIds: Set<Long>): List<ChapterData> {
        val warehouses = db.warehouseDao().getAllOnce()
        val notes = db.noteDao().getLiveOnce().filter { it.id in noteIds && (!NoteLock.isLocked(it) || NoteLock.isOpen(it)) }
        return notes.map { note -> chapterData(context, note, db.attachmentDao().getByNote(note.id), warehouses) }
    }

    suspend fun exportEpubToUri(context: Context, db: AppDatabase, noteIds: Set<Long>, destination: Uri) {
        val chapters = loadChapters(context, db, noteIds)
        require(chapters.isNotEmpty()) { tr(R.string.error_cannot_write_selected) }
        val bytes = epubBytes(context, chapters)
        context.contentResolver.openOutputStream(destination, "w")?.use { it.write(bytes) } ?: error(tr(R.string.error_cannot_write_selected))
    }

    suspend fun exportPdfToUri(context: Context, db: AppDatabase, noteIds: Set<Long>, destination: Uri) {
        val chapters = loadChapters(context, db, noteIds)
        require(chapters.isNotEmpty()) { tr(R.string.error_cannot_write_selected) }
        val bytes = pdfBytes(chapters)
        context.contentResolver.openOutputStream(destination, "w")?.use { it.write(bytes) } ?: error(tr(R.string.error_cannot_write_selected))
    }

    private fun cacheFile(context: Context, note: Note, ext: String): File {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val stem = note.title.ifBlank { tr(R.string.pdf_default_stem) }.replace(Regex("[\\\\/:*?\"<>|\\n]"), "_").take(36)
        return File(dir, "$stem.$ext")
    }

    /** Single note (reading page, already unlocked by its gate) as .epub in the share cache. */
    suspend fun writeEpubToCache(context: Context, db: AppDatabase, note: Note, attachments: List<Attachment>): File {
        check(NoteLock.isOpen(note)) { "locked note" }
        val warehouses = db.warehouseDao().getAllOnce()
        val file = cacheFile(context, note, "epub")
        file.outputStream().use { it.write(epubBytes(context, listOf(chapterData(context, note, attachments, warehouses)))) }
        return file
    }

    /** Single note as a restorably-extractable text-layer .pdf in the share cache. */
    suspend fun writePdfToCache(context: Context, db: AppDatabase, note: Note, attachments: List<Attachment>): File {
        check(NoteLock.isOpen(note)) { "locked note" }
        val warehouses = db.warehouseDao().getAllOnce()
        val file = cacheFile(context, note, "pdf")
        file.outputStream().use { it.write(pdfBytes(listOf(chapterData(context, note, attachments, warehouses)))) }
        return file
    }
}
