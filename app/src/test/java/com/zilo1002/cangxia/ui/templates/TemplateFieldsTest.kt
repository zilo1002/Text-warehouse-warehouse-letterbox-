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

    @Test
    fun theIndexCardHasExactlyItsSixFields() {
        val t = TemplateCatalog.get(context, "07")!!
        val skeleton = t.fields.filter { it.inSkeleton }
        assertEquals(listOf("name", "kind", "date", "state", "remark", "observe"), skeleton.map { it.key })
        assertEquals(listOf("\u540D\u79F0", "\u5206\u7C7B", "\u65E5\u671F", "\u72B6\u6001", "\u5907\u6CE8", "\u89C2\u5BDF\u8BB0\u5F55"), skeleton.map { it.label("zh") })
        assertEquals(listOf("Name", "Type", "Date", "Status", "Note", "Observations"), skeleton.map { it.label("en") })
        for (lang in listOf("zh", "zh-Hant", "en", "ja", "ko")) assertEquals(6, t.skeleton(lang).lines().size)
        // An old letter's 编号 line is still read as a field, not as an observation.
        val old = TemplateDoc.parse(t, "", "\u7F16\u53F7\uFF1A0013\n\u540D\u79F0\uFF1Ax\n\u89C2\u5BDF\u8BB0\u5F55\uFF1A\u53F6\u5B50\n\u7B2C\u4E8C\u884C", emptyList(), 0L)
        assertEquals("0013", old.value("number"))
        assertEquals("x", old.value("name"))
        assertEquals("\u53F6\u5B50", old.value("observe"))
        assertEquals(listOf("\u7B2C\u4E8C\u884C"), old.lines)
    }

    @Test
    fun everyTemplateHasTheFieldsItsDesignShows() {
        val expected = mapOf(
            "01" to listOf(), "02" to listOf("lead", "issue", "page", "column"), "03" to listOf("place"),
            "04" to listOf("author", "page", "note"), "05" to listOf("status", "route", "stamp"), "06" to listOf("goal"),
            "07" to listOf("name", "kind", "date", "state", "remark", "observe"),
            "08" to listOf("issue", "subtitle", "caption", "supplement", "masthead"),
            "09" to listOf("date", "venue", "time", "seat", "price", "number", "stamp"), "10" to listOf("page", "brand"),
            "11" to listOf("alt", "artist", "year", "material", "size"), "12" to listOf("seal"), "13" to listOf("to", "place", "address"),
            "15" to listOf("library", "notice"), "17" to listOf("rating", "closing", "shop"),
            "18" to listOf("number", "woke", "slept", "lucid", "mood", "repeat", "scale"),
            "19" to listOf("name", "dept", "fee", "symptom", "advice", "doctor", "clinic", "kind"),
            "20" to listOf("times", "cinema", "company", "rating", "line", "stamp"), "23" to listOf("film", "frame"),
            "24" to listOf("subtitle", "issue", "caption", "masthead", "pages", "footer"), "25" to listOf("month", "photo", "subtitle"), "26" to listOf(),
            "27" to listOf("sign", "seal"), "28" to listOf("target", "repeat", "remind", "calendar"),
        )
        assertEquals(TemplateCatalog.ids.toSet(), expected.keys)
        for ((id, keys) in expected) {
            val t = TemplateCatalog.get(context, id)!!
            assertEquals(id, keys, t.fields.filter { it.inSkeleton }.map { it.key })
            // Labels never collide inside one template, in any language.
            val owners = HashMap<String, String>()
            for (f in t.fields) for (l in f.labels.values) {
                val prev = owners.put(l.trim().lowercase(), f.key)
                assertTrue("$id label $l", prev == null || prev == f.key)
            }
        }
    }

    @Test
    fun printedDefaultsAreReadFromTheirFields() {
        assertEquals(3, dreamScale(""))
        assertEquals(4, dreamScale("4/5"))
        assertEquals(5, dreamScale("9"))
        assertEquals(2, dreamScale("\u25CF\u25CF"))
        assertEquals(12, filmFrameStart(""))
        assertEquals(24, filmFrameStart("24A"))
        val t = TemplateCatalog.get(context, "24")!!
        val doc = TemplateDoc.parse(t, "", "\u7248\u6570\uFF1A8\n\u62A5\u5934\uFF1A\u5468\u62A5", emptyList(), 0L)
        val input = TplInput(t, doc, "zh", photo = { null }, art = { null })
        assertEquals("8", input.fieldOr("pages", "4"))
        assertEquals("\u5468\u62A5", input.fieldOr("masthead", "x"))
        assertEquals("x", input.fieldOr("footer", "x"))
    }

    @Test
    fun foldersMoveAndReorder() {
        assertEquals(listOf("b", "a", "c"), TemplateFolders.moved(listOf("a", "b", "c"), "b", -1))
        assertEquals(listOf("a", "c", "b"), TemplateFolders.moved(listOf("a", "b", "c"), "b", 5))
        assertEquals(listOf("a", "b"), TemplateFolders.moved(listOf("a", "b"), "z", 1))
        assertEquals(listOf("a") to listOf("b", "x"), TemplateFolders.transferred(listOf("a", "b"), listOf("x", "b"), "b"))
        assertEquals(emptyList<String>() to listOf("a", "x"), TemplateFolders.transferred(listOf("a"), listOf("x", "y"), "a", 2))
    }

    @Test
    fun favouritesAndRecentAreTwoFoldersWithTheirOwnOrder() {
        context.getSharedPreferences("cangxia_preferences", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        TemplateMarketPrefs.markUsed(context, "03"); TemplateMarketPrefs.markUsed(context, "07"); TemplateMarketPrefs.markUsed(context, "09")
        assertEquals(listOf("09", "07", "03"), TemplateMarketPrefs.recent(context))
        TemplateMarketPrefs.moveToOther(context, TemplateFolders.RECENT, "07")
        assertEquals(listOf("09", "03"), TemplateMarketPrefs.recent(context))
        assertEquals(listOf("07"), TemplateMarketPrefs.favorites(context))
        TemplateMarketPrefs.toggleFavorite(context, "01")
        TemplateMarketPrefs.move(context, TemplateFolders.FAVORITES, "07", -1)
        assertEquals(listOf("07", "01"), TemplateMarketPrefs.favorites(context))
        TemplateMarketPrefs.moveToOther(context, TemplateFolders.FAVORITES, "01")
        assertEquals(listOf("01", "09", "03"), TemplateMarketPrefs.recent(context))
        TemplateMarketPrefs.remove(context, TemplateFolders.RECENT, "09")
        assertEquals(listOf("01", "03"), TemplateMarketPrefs.recent(context))
        TemplateMarketPrefs.forget(context, "07")
        assertEquals(emptyList<String>(), TemplateMarketPrefs.favorites(context))
        // A template that no longer exists is not listed.
        TemplateMarketPrefs.markUsed(context, "u404")
        assertEquals(listOf("01", "03"), TemplateMarketPrefs.recent(context))
    }

    @Test
    fun verticalLetterTitleAndSide() {
        // Right (the default) fills from the right edge; left keeps the right-to-left run against the left edge.
        assertEquals(listOf(0, 1, 2), (0 until 3).map { vertical12Slot(it, 3, 9, left = false) })
        assertEquals(listOf(6, 7, 8), (0 until 3).map { vertical12Slot(it, 3, 9, left = true) })
        assertEquals((0 until 9).toList(), (0 until 9).map { vertical12Slot(it, 9, 9, left = true) })
        val t = TemplateCatalog.get(context, "12")!!
        val titled = TplInput(t, TemplateDoc.parse(t, "\u51AC\u591C", "x", emptyList(), 0L), "zh", photo = { null }, art = { null })
        assertEquals("\u51AC\u591C", vertical12Title(titled))
        val fromLine = TplInput(t, TemplateDoc.parse(t, "", "\u6807\u9898\uFF1A\u5BC4\u53CB\nx", emptyList(), 0L), "zh", photo = { null }, art = { null })
        assertEquals("\u5BC4\u53CB", vertical12Title(fromLine))
    }

    @Test
    fun aFontPickedWhileEditingOverridesTheTemplatesOwn() {
        val t = TemplateCatalog.get(context, "27")!!
        assertEquals("lxgwWenKai", t.fontOverride("lxgwWenKai"))
        assertEquals(null, t.fontOverride(t.fontFamily))
        assertEquals(null, t.fontOverride("default"))
        assertEquals(null, t.fontOverride(""))
    }

    @Test
    fun theVerticalBodyFollowsTheTitleWithNoEmptyColumn() {
        // 2.2.6: title column(s), then the body straight away — no blank column, also when the body starts blank.
        val cols = vertical12Columns(listOf("冬夜"), listOf("", "", "展信佳。", "日期"))
        assertEquals(listOf("冬夜" to true, "展信佳。" to false, "日期" to false), cols)
        assertEquals(listOf("a" to false, "" to false, "b" to false), vertical12Columns(emptyList(), listOf("a", "", "b")))
    }

    @Test
    fun aFieldLineWithAPictureShowsNoGreyExample() {
        val t = LetterTemplateJson.parse(
            """{"id":"98","category":"record","fields":[{"key":"pic","label":{"zh":"照片"},"hint":{"zh":"选一张图"}},
               {"key":"date","label":{"zh":"日期"},"hint":{"zh":"12月6日"}}],"sample":{"zh":{"title":"T","body":"日期：1日"}}}""",
        )
        val token = com.zilo1002.cangxia.data.InlineMediaAnchors.token("photo", "0123456789ab")
        // Empty field lines show their example ...
        assertEquals(2, emptyFieldHints(t, "zh", "照片：\n日期：").size)
        // ... but not a line that holds a picture, whether in the text or right after this block.
        assertEquals(listOf("12月6日"), emptyFieldHints(t, "zh", "照片：$token\n日期：").map { it.second })
        assertEquals(listOf("12月6日"), emptyFieldHints(t, "zh", "日期：\n照片：", continuesAfter = true).map { it.second })
        assertEquals(listOf("选一张图"), emptyFieldHints(t, "zh", "日期：\n照片：", continuesBefore = true).map { it.second })
    }
}
