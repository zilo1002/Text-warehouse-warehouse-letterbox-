package com.zilo1002.cangxia.data.templates

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.ui.templates.TemplateRenderers
import com.zilo1002.cangxia.ui.templates.TplInput
import com.zilo1002.cangxia.ui.templates.TplPainter
import com.zilo1002.cangxia.ui.templates.templatePhotoAnchors
import com.zilo1002.cangxia.ui.templates.templatePhotoPaths
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** 2.2.4 图片框: image boxes in the writer's own templates — saved, read back, filled in a letter and drawn. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UserTemplateImageTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Before
    fun clean() {
        File(context.filesDir, "user_templates.json").delete()
        UserTemplateStore.resetForTests()
    }

    @After
    fun after() = clean()

    private fun template() = UserTemplate.buildFields(
        "uimg", "Plant", listOf(FieldDraft("Name"), FieldDraft("Cover", image = true), FieldDraft("Notes")), null, 5L,
    )!!

    @Test
    fun imageBoxesAreSavedWithATypeAndOldTemplatesStayText() {
        val t = template()
        assertEquals(listOf(false, true, false), t.fields.map { it.image })
        val json = t.toJson()
        val fields = json.getJSONArray("fields")
        assertEquals("image", fields.getJSONObject(1).getString("type"))
        assertFalse(fields.getJSONObject(0).has("type"))
        assertEquals(t, UserTemplate.fromJson(JSONObject(json.toString())))
        // A 2.2.2 / 2.2.3 template has no "type": every field is text.
        val old = JSONObject("""{"id":"uold","name":"Old","createdAt":1,"updatedAt":1,"fields":[{"key":"f1","label":"A"},{"key":"f2","label":"B"}]}""")
        assertTrue(UserTemplate.fromJson(old)!!.fields.none { it.image })
        // Store round trip.
        UserTemplateStore.save(context, t)
        UserTemplateStore.resetForTests()
        val lt = UserTemplateStore.get(context, "uimg")!!.toLetterTemplate()
        assertTrue(lt.field("f2")!!.image)
        assertEquals("Name: \nCover: \nNotes: ", lt.skeleton("en"))
    }

    @Test
    fun keysFollowLabelAndKind() {
        val t = template()
        val edited = UserTemplate.buildFields("uimg", "Plant", listOf(FieldDraft("Cover", image = true), FieldDraft("Name"), FieldDraft("Notes", image = true)), t, 9L)!!
        assertEquals(listOf("f2", "f1", "f4"), edited.fields.map { it.key })
        // A label is used once whatever its kind.
        val dup = UserTemplate.buildFields("uimg", "Plant", listOf(FieldDraft("Cover"), FieldDraft("cover", image = true)), null, 1L)!!
        assertEquals(1, dup.fields.size)
    }

    @Test
    fun aLetterPutsThePictureOnTheFieldLineAndTheDrawingFindsIt() {
        val lt = template().toLetterTemplate()
        val cover = lt.field("f2")!!
        val start = lt.skeleton("en")
        assertEquals(-1 to null, imageFieldLine(cover, "Name: x"))
        val anchor = "abcdefabcdef"
        val (body, old) = withImageField(cover, start, anchor, "en")
        assertNull(old)
        assertEquals("Name: \nCover:" + InlineMediaAnchors.token("photo", anchor) + "\nNotes: ", body)
        assertEquals(1 to anchor, imageFieldLine(cover, body))
        // Choosing again swaps the picture and reports the old one.
        val (body2, old2) = withImageField(cover, body, "111111111111", "en")
        assertEquals(anchor, old2)
        assertEquals(1 to "111111111111", imageFieldLine(cover, body2))
        // A letter without the line gets one at the end.
        assertEquals("hello\nCover:" + InlineMediaAnchors.token("photo", anchor), withImageField(cover, "hello\n", anchor, "en").first)

        val attachments = listOf(
            Attachment(id = 1, noteId = 1, kind = "photo", path = "other.jpg", extra = "|anchor=999999999999"),
            Attachment(id = 2, noteId = 1, kind = "photo", path = "cover.jpg", extra = "|anchor=$anchor"),
        )
        val paths = templatePhotoPaths(body, attachments)
        val doc = TemplateDoc.parse(lt, "t", "Name: Ivy\n" + body.substringAfter("\n"), paths, 0L, anchors = templatePhotoAnchors(attachments))
        assertEquals("Ivy", doc.value("f1"))
        assertEquals("cover.jpg", paths[doc.fieldPhotos.getValue("f2")])
        assertTrue(doc.lines.isEmpty())
        val input = TplInput(lt, doc, "en", photo = { null }, art = { null })
        assertTrue(TemplateRenderers.get(lt.id)!!.draw(TplPainter(null, 1f), input) >= 600f)
    }
}
