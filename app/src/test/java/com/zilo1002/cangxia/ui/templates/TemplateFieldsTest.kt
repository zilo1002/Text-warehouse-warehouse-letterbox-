package com.zilo1002.cangxia.ui.templates

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.VisualTransformation
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.templates.LetterTemplateJson
import com.zilo1002.cangxia.data.templates.TemplateDoc
import com.zilo1002.cangxia.data.templates.emptyFieldHints
import com.zilo1002.cangxia.ui.editor.FieldHintTransformation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 2.2.0 模板市集: template JSON, the 图文杂志 footer fields, line parsers and the editor's grey examples. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TemplateFieldsTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun aMinimalTemplateJsonGetsItsDefaults() {
        val t = LetterTemplateJson.parse(
            """{"id":"99","category":"record","fields":[{"key":"date","label":{"zh":"日期","en":"Date"},"hint":{"zh":"12月6日"}}],
               "sample":{"zh":{"title":"T","body":"日期：1日"}}}""",
        )
        assertEquals("99", t.id)
        assertEquals(1, t.version)
        assertEquals("2.2.0", t.minAppVersion)
        assertEquals("warmFiber", t.background)
        assertEquals("日期：", t.skeleton("zh"))
        assertEquals("Date: ", t.skeleton("en"))
        assertEquals("12月6日", t.field("date")!!.hint("zh-Hant"))
        assertEquals("T", t.sample("en").title)
        assertTrue(t.sample("zh").art.isEmpty())
    }

    @Test
    fun theMagazineFooterHasAnIssueAndAPageToFillIn() {
        val t = TemplateCatalog.get(context, "02")!!
        assertTrue(t.field("issue")!!.inSkeleton && t.field("page")!!.inSkeleton)
        val doc = TemplateDoc.parse(t, "图文杂志", "期号：08\n页码：23\n正文", emptyList(), 0L)
        assertEquals("08", doc.value("issue"))
        assertEquals("23", doc.value("page"))
        assertEquals(listOf("正文"), doc.lines)
        assertEquals("08 \u00B7 图文杂志", magazineFooter(doc.value("issue"), "图文杂志"))
        assertEquals("图文杂志", magazineFooter("  ", "图文杂志"))
    }

    @Test
    fun routesProgressAndReviewMonthAreReadFromTheirLines() {
        assertEquals(listOf("车站", "老街", "河边", "山顶"), routeStops("车站 → 老街 → 河边 → 山顶"))
        assertEquals(listOf("A", "B"), routeStops("A -> B"))
        assertEquals("分类梳理" to 100, progressLine("分类梳理 100%"))
        assertEquals("Launch" to 0, progressLine("Launch: 0%"))
        assertNull(progressLine("☑ 例图风格确认"))
        val review = TemplateCatalog.get(context, "25")!!
        assertEquals("2026-11", TemplateDoc.parse(review, "", "月份：2026-11", emptyList(), 0L).value("month"))
    }

    @Test
    fun emptyFieldsGetTheirExampleRightAfterTheColon() {
        val t = TemplateCatalog.get(context, "09")!!
        val text = "日期：\n场馆：木木美术馆\n时间："
        val hints = emptyFieldHints(t, "zh", text)
        assertEquals(listOf(3 to t.field("date")!!.hint("zh"), text.length to t.field("time")!!.hint("zh")), hints)
        // Shown, never stored: the cursor maps around the grey text.
        val shown = FieldHintTransformation(VisualTransformation.None, t, "zh", Color.Gray).filter(AnnotatedString(text))
        val dateHint = t.field("date")!!.hint("zh")
        assertEquals("日期：$dateHint\n", shown.text.text.substring(0, 4 + dateHint.length))
        assertEquals(3, shown.offsetMapping.originalToTransformed(3))
        assertEquals(4 + dateHint.length, shown.offsetMapping.originalToTransformed(4))
        assertEquals(3, shown.offsetMapping.transformedToOriginal(5))
        assertEquals(4, shown.offsetMapping.transformedToOriginal(4 + dateHint.length))
        assertEquals(text.length, shown.offsetMapping.transformedToOriginal(shown.text.length))
        assertTrue(emptyFieldHints(t, "zh", "日期：12月6日").isEmpty())
    }
}
