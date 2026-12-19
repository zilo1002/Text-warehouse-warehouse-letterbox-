package com.zilo1002.cangxia.data.templates

import com.zilo1002.cangxia.data.InlineMediaAnchors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 2.2.4 收集册: pages are written into the body and read back exactly; other bodies are read sensibly. */
class CollectionBookTest {
    private val a = "a1b2c3d4e5f6"
    private val b = "0123456789ab"

    @Test
    fun pagesRoundTrip() {
        val pages = listOf(
            CollectionEntry(a, "first ticket\nsecond line"),
            CollectionEntry(null, "words only"),
            CollectionEntry(b, ""),
            CollectionEntry(null, ""),
            CollectionEntry(a, "trailing newline\n"),
        )
        val body = CollectionBook.serialise(pages)
        assertEquals(pages, CollectionBook.parse(body))
        assertEquals(body, CollectionBook.serialise(CollectionBook.parse(body)))
        // The picture is an ordinary media token, so backups and other views find it.
        assertTrue(body.startsWith(InlineMediaAnchors.token("photo", a) + "\n"))
        assertTrue(body.contains(CollectionBook.divider))
    }

    @Test
    fun severalPicturesOnAPage() {
        val c = "fedcba987654"
        val pages = listOf(CollectionEntry(a, "two", listOf(b)), CollectionEntry(null, "x"), CollectionEntry(c, "", listOf(a, b)))
        val body = CollectionBook.serialise(pages)
        assertEquals(pages, CollectionBook.parse(body))
        assertEquals(listOf(a, b), CollectionBook.parse(body).first().anchors)
        assertTrue(body.startsWith(InlineMediaAnchors.token("photo", a) + "\n" + InlineMediaAnchors.token("photo", b) + "\n" + "two"))
        // Single-picture pages are written exactly as before (old letters and backups read the same).
        assertEquals(InlineMediaAnchors.token("photo", a) + "\nhi", CollectionBook.serialise(listOf(CollectionEntry(a, "hi"))))
        val many = (1..12).map { "%012x".format(it) }
        assertEquals(CollectionBook.MAX_PHOTOS, CollectionEntry().withAnchors(many).anchors.size)
    }

    @Test
    fun photoGrid() {
        assertEquals(1 to 1, CollectionBook.gridOf(1))
        assertEquals(2 to 1, CollectionBook.gridOf(2))
        assertEquals(3 to 1, CollectionBook.gridOf(3))
        assertEquals(2 to 2, CollectionBook.gridOf(4))
        assertEquals(3 to 2, CollectionBook.gridOf(5))
        assertEquals(3 to 2, CollectionBook.gridOf(6))
        assertEquals(3 to 3, CollectionBook.gridOf(7))
        assertEquals(3 to 3, CollectionBook.gridOf(9))
    }

    @Test
    fun emptyAndShown() {
        assertTrue(CollectionBook.parse("").isEmpty())
        assertTrue(CollectionBook.parse("  \n").isEmpty())
        val pages = listOf(CollectionEntry(a, ""), CollectionEntry(null, "  "), CollectionEntry(null, "x"))
        assertEquals(listOf(CollectionEntry(a, ""), CollectionEntry(null, "x")), CollectionBook.shown(pages))
    }

    @Test
    fun aPlainLetterSwitchedToTheCollectionIsReadLeniently() {
        val photoA = InlineMediaAnchors.token("photo", a)
        val photoB = InlineMediaAnchors.token("photo", b)
        val voice = InlineMediaAnchors.token("voice", "ffffffffffff")
        val body = "Intro words\n${photoA}\nabout A $voice\n${photoB}\nabout B\n〔分割线:solid:000000〕\nlast words"
        val pages = CollectionBook.parse(body)
        assertEquals(
            listOf(CollectionEntry(a, "Intro words\n\nabout A"), CollectionEntry(b, "about B"), CollectionEntry(null, "last words")),
            pages,
        )
    }

    @Test
    fun videoPagesRoundTrip() {
        val c = "fedcba987654"
        // 2.4.0: a page may hold a video; its token says so, and the words read back exactly.
        val pages = listOf(
            CollectionEntry(a, "a clip", videos = setOf(a)),
            CollectionEntry(b, "mixed", listOf(c), videos = setOf(c)),
            CollectionEntry(b, "photo only"),
        )
        val body = CollectionBook.serialise(pages)
        assertEquals(pages, CollectionBook.parse(body))
        assertEquals(body, CollectionBook.serialise(CollectionBook.parse(body)))
        assertTrue(body.startsWith(InlineMediaAnchors.token("video", a) + "\n"))
        assertTrue(body.contains(InlineMediaAnchors.token("photo", b) + "\n" + InlineMediaAnchors.token("video", c) + "\n"))
        assertTrue(CollectionBook.parse(body).first().isVideo(a))
        assertTrue(!CollectionBook.parse(body).first().isVideo(b))
        // Replacing the page's media drops video marks for anchors that are no longer there.
        assertEquals(emptySet<String>(), CollectionEntry(null, "", videos = setOf(a)).withAnchors(listOf(b)).videos)
        assertEquals(setOf(b), CollectionEntry(null, "", videos = setOf(a, b)).withAnchors(listOf(b)).videos)
    }

    @Test
    fun theTemplateNumber() {
        assertEquals("26", COLLECTION_TEMPLATE)
    }
}
