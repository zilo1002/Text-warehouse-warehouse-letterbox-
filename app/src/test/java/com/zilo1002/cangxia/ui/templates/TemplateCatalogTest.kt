package com.zilo1002.cangxia.ui.templates

import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.templates.TemplateDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 2.2.0 模板市集: the built-in templates load, keep their numbers and order, and read their own lines back. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TemplateCatalogTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun catalogKeepsTheNumbersAndPutsTheChecklistFirst() {
        assertEquals(listOf("01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12", "13", "15", "17", "18", "19", "20", "23", "24", "25", "26", "27", "28"), TemplateCatalog.ids)
        assertEquals("01", TemplateCatalog.ids.first())
    }

    @Test
    fun everyLoadedTemplateIsComplete() {
        val all = TemplateCatalog.all(context)
        val categories = TemplateCatalog.categories.map { it.first }.drop(1).toSet()
        for ((id, t) in all) {
            assertEquals(id, t.id)
            assertTrue("$id category ${t.category}", t.category in categories)
            assertTrue("$id samples", "zh" in t.samples && "en" in t.samples)
            for (f in t.fields) assertEquals("$id/${f.key} labels", setOf("zh", "zh-Hant", "en", "ja", "ko"), f.labels.keys)
        }
    }

    @Test
    fun aTemplateReadsItsSkeletonAndSampleBack() {
        for ((id, t) in TemplateCatalog.all(context)) {
            for (lang in listOf("zh", "zh-Hant", "en", "ja", "ko")) {
                val doc = TemplateDoc.parse(t, "", t.skeleton(lang), emptyList(), 0L)
                for (f in t.fields.filter { it.inSkeleton }) assertTrue("$id/$lang ${f.key}", f.key in doc.fields)
            }
            for (lang in listOf("zh", "en")) {
                val s = t.sample(lang)
                val doc = TemplateDoc.parse(t, s.title, s.body, s.art, s.date)
                for (f in t.fields.filter { it.inSkeleton && t.startBody.isEmpty() }) assertTrue("$id/$lang sample ${f.key}", doc.value(f.key).isNotEmpty())
            }
        }
    }

    @Test
    fun fieldLinesAreReadInAnyLanguageAndOtherLinesStayText() {
        val t = TemplateCatalog.get(context, "09")!!
        val doc = TemplateDoc.parse(t, "演出", "Date: 12月6日\n场馆：木木美术馆\n随便写的一行：不是字段\n\n最后一行", emptyList(), 0L)
        assertEquals("12月6日", doc.value("date"))
        assertEquals("木木美术馆", doc.value("venue"))
        assertEquals(listOf("随便写的一行：不是字段", "", "最后一行"), doc.lines)
    }

    @Test
    fun checklistMarksAreFoundForTicking() {
        val body = "○ a\n  ◉ b\nplain\n☐ c"
        assertEquals(0, nthChoiceMarkOffset(body, 0))
        assertEquals(6, nthChoiceMarkOffset(body, 1))
        assertEquals(16, nthChoiceMarkOffset(body, 2))
        assertEquals(null, nthChoiceMarkOffset(body, 3))
    }
}
