package com.zilo1002.cangxia.ui.preview

import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 2.3.0: 分享图片 holds the whole letter — long letters, two-line titles and ruled papers are never cut off. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareCardLongNoteTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun sizeScalesDownInsteadOfCropping() {
        assertEquals(1080 to 5000, shareImageSize(1080f, 5000f))
        val (w, h) = shareImageSize(1080f, 24000f)
        assertEquals(SHARE_CARD_MAX_HEIGHT_PX, h)
        assertEquals(540, w)
    }

    @Test fun longLetterIsDrawnWhole() {
        val body = (1..400).joinToString("\n") { "第 $it 行：今天的风很大，窗外的树一直在摇。" }
        val title = "一个很长很长很长很长很长很长很长很长的标题，需要占两行才放得下的那种标题"
        for (paper in listOf("paper", "lined")) {
            val note = Note(id = 31, title = title, body = body, backgroundKey = paper, createdAt = 1_700_000_000_000)
            val file = renderNoteCardImage(context, note, emptyList())
            assertFalse("$paper: card cut off", ShareCardDebug.truncated)
            assertTrue("$paper: card ${ShareCardDebug.logicalHeight} px", ShareCardDebug.logicalHeight > 6000)
            val bmp = BitmapFactory.decodeFile(file.path)
            assertTrue(bmp.height <= SHARE_CARD_MAX_HEIGHT_PX)
            // Same proportions as the drawing: nothing cropped off the bottom.
            val ratio = bmp.height.toFloat() / bmp.width
            // (the scaled width is rounded to whole pixels, so allow 2 %)
            val expected = ShareCardDebug.logicalHeight / 1080f
            assertEquals(expected, ratio, expected * 0.02f)
        }
    }

    @Test fun shortLetterWithTwoLineTitleKeepsItsLastLine() {
        val title = "一个很长很长很长很长很长很长很长很长的标题，需要占两行才放得下的那种标题"
        val body = (1..34).joinToString("\n") { "第 $it 行" }
        renderNoteCardImage(context, Note(id = 32, title = title, body = body, createdAt = 1_700_000_000_000), emptyList())
        assertFalse(ShareCardDebug.truncated)
    }

    @Test fun longTemplateLetterIsDrawnWhole() {
        val t = com.zilo1002.cangxia.ui.templates.TemplateCatalog.get(context, "27")!!
        val body = "署名：阿瑾\n" + (1..600).joinToString("\n") { "第 $it 行，很长的一封信。" }
        val note = Note(id = 33, title = "长信", body = body, backgroundKey = t.background, templateId = "27", createdAt = 1_700_000_000_000)
        val ex = com.zilo1002.cangxia.ui.templates.TemplateExport
        val input = ex.prepare(context, note, emptyList())!!
        val hDp = ex.shareHeightDp(context, input, note)
        assertTrue("template drawing $hDp dp", hDp * 1080f / 340f > SHARE_CARD_MAX_HEIGHT_PX)
        val bmp = ex.cardBitmap(context, note, emptyList())!!
        assertEquals(hDp / 340f, bmp.height.toFloat() / bmp.width, hDp / 340f * 0.02f)
    }
}
