package com.zilo1002.cangxia.ui.templates

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.CloudFonts
import com.zilo1002.cangxia.data.templates.TemplateDoc
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 2.2.0 模板市集: draws every template with its example at the drawings' scale (340 × 600 dp at ×3, 1020 px wide)
 * into app/build/template-shots/, so each can be laid beside its design image. Also checks each one draws.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TemplateShotsTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun installFonts() {
        val repo = listOf(File("../cloud-fonts"), File("cloud-fonts")).first { it.isDirectory }
        val dir = File(context.filesDir, "fonts-cloud").apply { mkdirs() }
        listOf(TplFonts.SERIF_VF, TplFonts.SANS_VF).forEach { File(repo, it.file).copyTo(File(dir, it.file), overwrite = true) }
        CloudFonts.reindexForTests(context)
        TplFonts.init(context)
    }

    @Test
    fun everyTemplateDrawsItsExample() {
        installFonts()
        val out = File("build/template-shots").apply { mkdirs() }
        for (lang in listOf("zh", "en")) {
            // The template's own words (stamps, mastheads) in the same language as its example.
            org.robolectric.RuntimeEnvironment.setQualifiers(if (lang == "zh") "zh-rCN" else "en")
            for (id in TemplateCatalog.ids) {
                val renderer = TemplateRenderers.get(id) ?: continue
                val t = TemplateCatalog.get(context, id)!!
                val sample = t.sample(lang)
                val doc = TemplateDoc.parse(t, sample.title, sample.body, sample.art, sample.date)
                val input = TplInput(t, doc, lang, photo = { i -> doc.photos.getOrNull(i)?.let { TemplateArt.art(context, it) } },
                    art = { TemplateArt.art(context, it) }, sample = true)
                val measure = TplPainter(null, 1f)
                val h = renderer.draw(measure, input)
                assertTrue("$id height $h", h >= 500f)
                val s = 3f
                val bmp = Bitmap.createBitmap((340 * s).toInt(), (h * s).toInt(), Bitmap.Config.ARGB_8888)
                val p = TplPainter(Canvas(bmp), s).also { it.pageH = h }
                renderer.draw(p, input)
                File(out, "${id}_$lang.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        // 2.2.2 新建模板: a writer's own template, filled in, drawn with the generic labelled card.
        org.robolectric.RuntimeEnvironment.setQualifiers("zh-rCN")
        val mine = com.zilo1002.cangxia.data.templates.UserTemplate.build(
            "ushot", "\u690D\u7269\u89C2\u5BDF", listOf("\u540D\u79F0", "\u54C1\u79CD", "\u6D47\u6C34\u65E5\u671F", "\u5149\u7167", "\u72B6\u6001"), null, 0L,
        )!!.toLetterTemplate()
        val body = "\u540D\u79F0\uFF1A\u7EFF\u841D\n\u54C1\u79CD\uFF1A\u9EC4\u91D1\u845B\n\u6D47\u6C34\u65E5\u671F\uFF1A12\u670816\u65E5\n\u5149\u7167\uFF1A\u6563\u5C04\u5149\n\u72B6\u6001\uFF1A\u53C8\u957F\u4E86\u4E00\u7247\u65B0\u53F6\n\u53F6\u5B50\u5F80\u7A97\u8FB9\u4FA7\uFF0C\u4E0B\u5468\u8F6C\u4E2A\u65B9\u5411\u3002"
        val doc = TemplateDoc.parse(mine, "\u7A97\u53F0\u4E0A\u7684\u7EFF\u841D", body, emptyList(), 1797307200000L)
        val input = TplInput(mine, doc, "zh", photo = { null }, art = { null }, sample = false)
        val h = TemplateRenderers.get(mine.id)!!.draw(TplPainter(null, 1f), input)
        val bmp = Bitmap.createBitmap(1020, (h * 3f).toInt(), Bitmap.Config.ARGB_8888)
        TemplateRenderers.get(mine.id)!!.draw(TplPainter(Canvas(bmp), 3f).also { it.pageH = h }, input)
        File(out, "user_zh.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }

        // 2.2.4 图片框: a writer's template with a picture box, its picture chosen; and an empty one (placeholder).
        val withImage = com.zilo1002.cangxia.data.templates.UserTemplate.buildFields(
            "ushot2", "\u65C5\u884C\u5361",
            listOf(
                com.zilo1002.cangxia.data.templates.FieldDraft("\u5730\u70B9"),
                com.zilo1002.cangxia.data.templates.FieldDraft("\u5C01\u9762", image = true),
                com.zilo1002.cangxia.data.templates.FieldDraft("\u5FC3\u60C5"),
                com.zilo1002.cangxia.data.templates.FieldDraft("\u5C0F\u56FE", image = true),
            ), null, 0L,
        )!!.toLetterTemplate()
        val anchor = "abcdefabcdef"
        val imageBody = "\u5730\u70B9\uFF1A\u6D77\u8FB9\n\u5C01\u9762\uFF1A" + com.zilo1002.cangxia.data.InlineMediaAnchors.token("photo", anchor) +
            "\n\u5FC3\u60C5\uFF1A\u5F88\u597D\n\u5C0F\u56FE\uFF1A"
        val imageDoc = TemplateDoc.parse(withImage, "\u590F\u5929", imageBody, listOf("postcard"), 1797307200000L, anchors = mapOf(anchor to "postcard"))
        val imageInput = TplInput(withImage, imageDoc, "zh", photo = { i -> imageDoc.photos.getOrNull(i)?.let { TemplateArt.art(context, it) } }, art = { null })
        val ih = TemplateRenderers.get(withImage.id)!!.draw(TplPainter(null, 1f), imageInput)
        val ibmp = Bitmap.createBitmap(1020, (ih * 3f).toInt(), Bitmap.Config.ARGB_8888)
        TemplateRenderers.get(withImage.id)!!.draw(TplPainter(Canvas(ibmp), 3f).also { it.pageH = ih }, imageInput)
        File(out, "user_image_zh.png").outputStream().use { ibmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        // 2.2.4 新建模板 preview: the same template with its example (empty picture boxes show the placeholder).
        val prevDoc = withImage.sample("zh").let { TemplateDoc.parse(withImage, it.title, it.body, emptyList(), 1797307200000L) }
        val prevInput = TplInput(withImage, prevDoc, "zh", photo = { null }, art = { null }, sample = true)
        val ph = TemplateRenderers.get(withImage.id)!!.draw(TplPainter(null, 1f), prevInput)
        val pbmp = Bitmap.createBitmap(1020, (ph * 3f).toInt(), Bitmap.Config.ARGB_8888)
        TemplateRenderers.get(withImage.id)!!.draw(TplPainter(Canvas(pbmp), 3f).also { it.pageH = ph }, prevInput)
        File(out, "user_image_preview_zh.png").outputStream().use { pbmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
