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
    }
}
