package com.zilo1002.cangxia.ui.preview

import com.zilo1002.cangxia.data.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.2.7: 下一步 reuses the live-page PDF only when it was written from exactly what is exported. */
class PdfReuseTest {
    private val note = Note(id = 3, title = "t", body = "b", createdAt = 1, updatedAt = 2)
    private val key = PdfWriteKey(note to emptyList<Any>(), PdfOptions())

    @Test
    fun reusesOnlyTheSameLetterAndOptions() {
        assertTrue(canReusePdf(key, PdfWriteKey(note.copy() to emptyList<Any>(), PdfOptions()), fileExists = true))
        assertFalse(canReusePdf(key, key, fileExists = false))
        assertFalse(canReusePdf(null, key, fileExists = true))
        assertFalse(canReusePdf(key, PdfWriteKey(note to emptyList<Any>(), PdfOptions(paper = PdfPaper.A5)), true))
        assertFalse(canReusePdf(key, PdfWriteKey(note to emptyList<Any>(), PdfOptions(columns = 2)), true))
        assertFalse(canReusePdf(key, PdfWriteKey(note.copy(body = "c") to emptyList<Any>(), PdfOptions()), true))
    }

    @Test
    fun thumbnailsScaleFromThePagePicture() {
        assertEquals(160 to 226, pdfThumbSize(900, 1273, 160))
        assertEquals(100 to 50, pdfThumbSize(100, 50, 160))
        assertEquals(160 to 160, pdfThumbSize(0, 0, 160))
    }

    @Test
    fun originalSizeIsNoLongerOffered() {
        assertFalse(PdfPaper.ORIGINAL in PdfPaper.choices)
        assertEquals(PdfPaper.A4, PdfPaper.fromFoldSize("original"))
        assertEquals(PdfPaper.A5, PdfPaper.fromFoldSize("a5"))
    }
}
