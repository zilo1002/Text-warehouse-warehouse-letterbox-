package com.zilo1002.cangxia.ui.preview

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.text.Layout
import android.text.StaticLayout
import com.zilo1002.cangxia.data.LineAlign
import com.zilo1002.cangxia.data.ParaStyle
import com.zilo1002.cangxia.ui.templates.TemplateExport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PdfAlignSpreadTest {

    private fun layout(text: String, width: Float = 162f, justify: Boolean = false): StaticLayout =
        RichCanvasText.layout(
            text, 0, 0, LineAlign(), ParaStyle(),
            width, 1f, 16f, Color.BLACK, Layout.Alignment.ALIGN_NORMAL,
            justify = justify,
        )

    @Test
    fun cjkDominanceCountsCjkLettersAgainstOtherLetters() {
        assertTrue(RichCanvasText.isCjkDominant("这是一段中文文本"))
        assertTrue(RichCanvasText.isCjkDominant("hi 世界世界"))
        assertFalse(RichCanvasText.isCjkDominant("the quick brown fox jumps"))
        assertFalse(RichCanvasText.isCjkDominant("hello 世界"))
        assertFalse(RichCanvasText.isCjkDominant(""))
    }

    @Test
    fun paragraphLastLineDetection() {
        val l = layout("第一段占满一行还有后续内容继续写下去\n第二段\n第三段也继续写下去凑成多行文本")
        // Every line except a paragraph's last is not last; the final line always is.
        var sawNonLast = false
        var sawMidLast = false
        for (line in 0 until l.lineCount) {
            if (RichCanvasText.isParagraphLastLine(l, line)) {
                if (line < l.lineCount - 1) sawMidLast = true
            } else {
                sawNonLast = true
            }
        }
        assertTrue("expected a wrapped non-last line", sawNonLast)
        assertTrue("expected a mid-text paragraph-last line", sawMidLast)
        assertTrue(RichCanvasText.isParagraphLastLine(l, l.lineCount - 1))
    }

    @Test
    fun chineseJustifyLineIsSpreadToFullColumnWidth() {
        val text = "这是一段用于测试两端对齐效果的中文文本内容它应该被拉伸到整列宽度"
        val l = layout(text, justify = true)
        assertTrue(l.lineCount > 1)
        assertFalse(RichCanvasText.isParagraphLastLine(l, 0))
        val spread = RichCanvasText.spreadLineLayout(l, 0)
        assertNotNull(spread)
        val (spreadLayout, margin) = spread!!
        val avail = l.width - margin
        val filled = (spreadLayout.getLineRight(0) - spreadLayout.getLineLeft(0)) -
            spreadLayout.paint.letterSpacing * spreadLayout.paint.textSize
        assertEquals(avail.toFloat(), filled.toFloat(), 1.5f)
    }

    @Test
    fun chineseParagraphLastLineCanBeSpreadForDistribute() {
        val l = layout("前面的段落内容写得很长很长需要换行继续\n短尾")
        val last = l.lineCount - 1
        assertTrue(RichCanvasText.isParagraphLastLine(l, last))
        val spread = RichCanvasText.spreadLineLayout(l, last)
        assertNotNull(spread)
        val (spreadLayout, margin) = spread!!
        val avail = l.width - margin
        val filled = (spreadLayout.getLineRight(0) - spreadLayout.getLineLeft(0)) -
            spreadLayout.paint.letterSpacing * spreadLayout.paint.textSize
        assertEquals(avail.toFloat(), filled.toFloat(), 1.5f)
    }

    @Test
    fun englishPlatformJustificationStillReachesFullWidth() {
        val text = "the quick brown fox jumps over the lazy dog and then keeps running far away today"
        val l = layout(text, width = 240f, justify = true)
        assertTrue(l.lineCount > 1)
        assertEquals(240f, l.getLineRight(0).toFloat(), 1.5f)
    }

    @Test
    fun singleGraphemeLineIsNotSpread() {
        val l = layout("好")
        assertNull(RichCanvasText.spreadLineLayout(l, 0))
    }

    @Test
    fun spreadDrawingReachesFarBeyondNaturalRightEdge() {
        val l = layout("短尾", justify = true)
        val naturalRight = l.getLineRight(0)
        val bmp = Bitmap.createBitmap(l.width, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        assertTrue(RichCanvasText.drawSpreadLine(canvas, l, 0, 0f, 0f))
        var rightmost = -1
        for (x in 0 until bmp.width) {
            for (y in 0 until bmp.height) {
                val p = bmp.getPixel(x, y)
                if (Color.red(p) < 128 && Color.green(p) < 128 && Color.blue(p) < 128) {
                    if (x > rightmost) rightmost = x
                }
            }
        }
        assertTrue("rightmost=$rightmost natural=$naturalRight", rightmost > naturalRight + 40)
    }

    @Test
    fun paperThumbnailHeightScalesWithPhysicalWidth() {
        val a5 = pdfPaperThumbHeightDp(PdfPaper.A5)
        val a4 = pdfPaperThumbHeightDp(PdfPaper.A4)
        val a3 = pdfPaperThumbHeightDp(PdfPaper.A3)
        assertTrue(a5 < a4)
        assertTrue(a4 < a3)
        assertEquals(a4, pdfPaperThumbHeightDp(PdfPaper.ORIGINAL), 0.001f)
    }

    @Test
    fun templateRasterScaleCapsPixels() {
        assertEquals(2f, TemplateExport.templateRasterScale(595, 842), 0.001f)
        val s = TemplateExport.templateRasterScale(842, 14400)
        assertTrue(s < 2f)
        val pixels = (842 * s) * (14400 * s)
        assertTrue("pixels=$pixels", pixels <= 16_000_001f)
        assertEquals(2f, TemplateExport.templateRasterScale(0, 842), 0.001f)
        assertEquals(2f, TemplateExport.templateRasterScale(595, 0), 0.001f)
    }
}
