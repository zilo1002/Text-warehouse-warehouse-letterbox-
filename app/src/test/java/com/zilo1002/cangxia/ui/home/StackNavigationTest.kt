package com.zilo1002.cangxia.ui.home

import com.zilo1002.cangxia.data.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

// Robolectric: an untitled letter gets the localised "untitled" label from string resources (1.6.2).
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StackNavigationTest {
    @Test
    fun envelopesAreNewestFirstAndEveryNoteRemainsSelectableByItsPosition() {
        val notes = listOf(
            Note(id = 10, title = "older", createdAt = 100, body = "older body"),
            Note(id = 20, title = "newest", createdAt = 300, body = "newest body"),
            Note(id = 30, title = "middle", createdAt = 200, body = "middle body"),
        )

        val stack = envelopeStackNotes(notes)

        assertEquals(listOf(20L, 30L, 10L), stack.map { it.id })
        assertEquals(10L, selectEnvelopeStackNote(stack, 10L)?.id)
        assertEquals(null, selectEnvelopeStackNote(stack, 999L))
        val tappedOlderEnvelope = envelopeStackNoteAtPosition(stack, 2)
        assertEquals(10L, tappedOlderEnvelope?.id)
        assertEquals("older body", tappedOlderEnvelope?.body)
        assertEquals(null, envelopeStackNoteAtPosition(stack, 3))
    }

    @Test
    fun frontFaceDepthMapsTopToNewestAndBottomToOldest() {
        assertEquals(-1, letterStackIndexForDepth(0, .5f))
        assertEquals(0, letterStackIndexForDepth(1, 0f))
        assertEquals(0, letterStackIndexForDepth(1, 1f))
        assertEquals(0, letterStackIndexForDepth(3, 0f))
        assertEquals(0, letterStackIndexForDepth(3, .2f))
        assertEquals(1, letterStackIndexForDepth(3, .5f))
        assertEquals(2, letterStackIndexForDepth(3, .9f))
        assertEquals(2, letterStackIndexForDepth(3, 1f))
        assertEquals(2, letterStackIndexForDepth(3, 7f))
        assertEquals(0, letterStackIndexForDepth(3, -1f))
        assertEquals(99, letterStackIndexForDepth(100, .999f))
    }

    @Test
    fun payloadIsNewestFirstWithIdsAsStringsAndDerivedEnvelopeColours() {
        val notes = listOf(
            Note(id = 1, title = "old", createdAt = 100, backgroundKey = "cream", fold = "tri"),
            Note(id = 9_007_199_254_740_993L, title = "  ", createdAt = 300, backgroundKey = "navy", fold = "weird"),
        )
        val json = letterStackPayloadJson(
            notes,
            envelopeColorHex = { if (it.backgroundKey == "navy") "#26324a" else "oops" },
            formatDate = { "d$it" },
        )
        assertEquals(
            "[{\"id\":\"9007199254740993\",\"title\":\"\",\"color\":\"#26324A\",\"date\":\"d300\",\"fold\":\"none\",\"body\":\"\"}," +
                "{\"id\":\"1\",\"title\":\"old\",\"color\":\"#FFFFFF\",\"date\":\"d100\",\"fold\":\"tri\",\"body\":\"\"}]",
            json,
        )
        assertEquals("[]", letterStackPayloadJson(emptyList(), { "#FFFFFF" }, { "" }))
    }

    @Test
    fun titlesAreEscapedForJsonAndNeverCarryRawMarkup() {
        assertEquals("\"a\\\"b\\\\c\\nd\\u003C/script>\\u2028\"", jsonString("a\"b\\c\nd</script>\u2028"))
        assertEquals("\"\\u0001\"", jsonString("\u0001"))
        assertEquals("#ABCDEF", normalizeEnvelopeHex("#80abcdef"))
        assertEquals("#FFFFFF", normalizeEnvelopeHex("#GGGGGG"))
        assertEquals("#FFFFFF", normalizeEnvelopeHex(""))
    }

    @Test
    fun noteIdsFromThePageAreParsedDefensively() {
        assertEquals(42L, letterStackNoteIdFromJs("42"))
        assertEquals(42L, letterStackNoteIdFromJs(" 42 "))
        assertEquals(null, letterStackNoteIdFromJs("demo-1"))
        assertEquals(null, letterStackNoteIdFromJs(null))
    }

    @Test
    fun stackRendersExactlyOneEnvelopePerNoteWithoutACountCap() {
        listOf(0, 1, 2, 128).forEach { count ->
            val notes = (0 until count).map { index ->
                Note(id = index.toLong() + 1L, title = "note-$index", createdAt = index.toLong())
            }
            assertEquals(count, envelopeStackNotes(notes).size)
        }
    }

    @Test
    fun pileKeepsTheTenLetterHeightInBothModes() {
        assertEquals(0, letterStackPileHeightPx(0))
        assertEquals(300, letterStackPileHeightPx(3))
        assertEquals(1000, letterStackPileHeightPx(10))
        assertEquals(1000, letterStackPileHeightPx(11))
        assertEquals(1000, letterStackPileHeightPx(200))
        assertEquals(10, LETTER_STACK_PILE_CAP)
    }

    @Test
    fun chooserPositionSnapsToTheNearestRealNoteAndClampsToThePile() {
        assertEquals(-1, letterStackChooserIndex(0f, 0))
        assertEquals(0, letterStackChooserIndex(0f, 1))
        assertEquals(0, letterStackChooserIndex(5f, 1))
        assertEquals(0, letterStackChooserIndex(-3f, 3))
        assertEquals(0, letterStackChooserIndex(.49f, 3))
        assertEquals(1, letterStackChooserIndex(.51f, 3))
        assertEquals(2, letterStackChooserIndex(2.4f, 3))
        assertEquals(2, letterStackChooserIndex(9f, 3))
        assertEquals(0, letterStackChooserIndex(Float.NaN, 3))
        assertEquals(199, letterStackChooserIndex(250f, 200))

        // Index → note: every one of 200+ notes can be chosen, newest at index 0, oldest at the bottom.
        val notes = (0 until 230).map { Note(id = 9_000L + it, title = "n$it", createdAt = it.toLong()) }
        val stack = envelopeStackNotes(notes)
        assertEquals(9_229L, letterStackChooserNote(stack, 0f)?.id)
        assertEquals(9_000L, letterStackChooserNote(stack, 229f)?.id)
        assertEquals(9_000L, letterStackChooserNote(stack, 400f)?.id)
        for (i in stack.indices) {
            val chosen = letterStackChooserNote(stack, i + .3f)!!
            assertEquals(stack[i], chosen)
            // The page reports the pulled envelope back by id; it resolves to the same record.
            assertEquals(chosen, selectEnvelopeStackNote(stack, letterStackNoteIdFromJs(chosen.id.toString())!!))
        }
        assertEquals(null, letterStackChooserNote(emptyList(), 0f))
    }

    @Test
    fun backClosesTheReelTheCardOrPutsTheEnvelopeBackButNotWhileIdle() {
        assertFalse(letterStackBackResets(LETTER_STACK_STATE_IDLE))
        assertTrue(letterStackBackResets(LETTER_STACK_STATE_PULLED))
        assertTrue(letterStackBackResets(LETTER_STACK_STATE_FLAP_OPEN))
        // 1.7.3: the opened letter is a card inside the page, so back folds it away.
        assertTrue(letterStackBackResets(LETTER_STACK_STATE_READING))
        assertTrue(letterStackBackResets(LETTER_STACK_STATE_CHOOSING))
    }

    @Test
    fun letterCardBodyIsPlainParagraphsWithoutMediaPlaceholders() {
        assertEquals("", letterStackBodyText(""))
        assertEquals("第一段\n第二段", letterStackBodyText("  第一段  \n\n\n第二段\n"))
        assertEquals("前", letterStackBodyText("前〔媒体:图片:0123456789ab〕\n〔媒体:视频:0123456789ab〕"))
        val long = "字".repeat(LETTER_STACK_BODY_MAX + 10)
        val cut = letterStackBodyText(long)
        assertEquals(LETTER_STACK_BODY_MAX + 1, cut.length)
        assertTrue(cut.endsWith("…"))
    }

    @Test
    fun themeJsonCarriesNormalisedPaletteColours() {
        assertEquals(
            "{\"background\":\"#111519\",\"paper\":\"#1B2127\",\"ink\":\"#E8ECEF\",\"muted\":\"#FFFFFF\",\"dark\":true}",
            letterStackThemeJson("#111519", "#ff1b2127", "#e8ecef", "bad", true),
        )
    }

    @Test
    fun blindDrawIsUniformOverEveryNoteAndMapsBackToThatNote() {
        assertEquals(-1, letterStackBlindDrawIndex(0, Random(1)))
        assertEquals(0, letterStackBlindDrawIndex(1, Random(1)))
        val notes = (0 until 11).map { Note(id = 500L + it, title = "n$it", createdAt = it.toLong()) }
        val stack = envelopeStackNotes(notes)
        val random = Random(42)
        val hits = IntArray(stack.size)
        repeat(22_000) {
            val index = letterStackBlindDrawIndex(stack.size, random)
            assertTrue(index in stack.indices)
            hits[index]++
            // The page reports the drawn envelope back by id; it must resolve to the same record.
            val drawn = envelopeStackNoteAtPosition(stack, index)!!
            assertEquals(drawn, selectEnvelopeStackNote(stack, letterStackNoteIdFromJs(drawn.id.toString())!!))
        }
        hits.forEach { assertTrue("bucket $it", it in 1_700..2_300) }
        // Large piles: every position, including the oldest at the bottom, can be drawn.
        val seen = HashSet<Int>()
        val r2 = Random(7)
        repeat(5_000) { seen += letterStackBlindDrawIndex(200, r2) }
        assertEquals(200, seen.size)
    }

    @Test
    fun pageIsABundledLocalAsset() {
        assertTrue(LETTER_STACK_ASSET_URL.startsWith("file:///android_asset/"))
        assertFalse(LETTER_STACK_ASSET_URL.contains("http"))
    }

    @Test
    fun savingAnEditReturnsToItsOriginatingFixedView() {
        assertEquals("home", editorSaveReturnDestination("home"))
        assertEquals("calendar", editorSaveReturnDestination("calendar"))
        assertEquals("home", editorSaveReturnDestination("preview"))
    }
    @Test
    fun envelopePayloadIncludesMoodEmojiWithoutChangingUnmarkedLetters() {
        val note = Note(id = 27, title = "letter", createdAt = 100, body = "", mood = "happy")
        val json = letterStackPayloadJson(listOf(note), { "#FFFFFF" }, { "date" })
        assertTrue(json.contains("\"mood\":\"😊\""))
        val unmarked = letterStackPayloadJson(listOf(note.copy(mood = "")), { "#FFFFFF" }, { "date" })
        assertFalse(unmarked.contains("\"mood\":"))
        val page = java.io.File("src/main/assets/letter_stack/index.html").readText()
        assertTrue("pulled-letter title reserves its mood marker lane", page.contains(".letter3d.has-mood .ltitle{right:24%;}") && page.contains("sheet.classList.toggle('has-mood', !!l.mood)"))
        assertTrue("reel mood sits beside, not over, the postage stamp and shortens title", page.contains(".reel-env .rmood{position:absolute;right:42px") && page.contains(".reel-env.has-mood .rt{right:78px;}") && page.contains("item.env.classList.toggle('has-mood', !!(l && l.mood))"))
    }

}
