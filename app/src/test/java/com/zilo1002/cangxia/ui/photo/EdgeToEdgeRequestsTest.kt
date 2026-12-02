package com.zilo1002.cangxia.ui.photo

import com.zilo1002.cangxia.ui.photo.EdgeToEdgeRequests.Action
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * 1.6.5: edge to edge is shared by the editor and the reader. The window must never fall back to the paper
 * status bar while any picture screen is still shown (reader → editor, editor → back to reader).
 */
class EdgeToEdgeRequestsTest {
    private val r = EdgeToEdgeRequests
    private val reader = Any()
    private val editor = Any()
    private val reader2 = Any()

    @Before fun reset() = r.resetForTests()

    @Test
    fun homeReaderEditorBackBack() {
        assertEquals(Action.Apply(false), r.enterState(reader, false))   // home → reader
        assertEquals(Action.Apply(true), r.updateState(reader, true))    // picture decoded: light icons
        assertEquals(Action.Apply(true), r.enterState(editor, true))     // reader → editor (both composed)
        assertEquals(Action.Apply(true), r.leaveState(reader))           // reader leaves after the transition: NOT restored
        assertEquals(Action.Apply(true), r.enterState(reader2, true))    // back: reader composed again
        assertEquals(Action.Apply(true), r.leaveState(editor))           // editor leaves: reader still edge to edge
        assertEquals(Action.Apply(true), r.resumeState(reader2))         // reader ON_RESUME re-applies
        assertEquals(Action.Restore, r.leaveState(reader2))              // back home: only now restored
        assertTrue(r.activeTokens.isEmpty())
    }

    @Test
    fun homeNewEditorBack() {
        assertEquals(Action.Apply(false), r.enterState(editor, false))
        assertEquals(Action.Restore, r.leaveState(editor))
    }

    @Test
    fun rotationDisposesTheOldScreenAndTheNewOneEntersAgain() {
        r.enterState(reader, true)
        assertEquals(Action.Restore, r.leaveState(reader))        // old activity's composition
        assertEquals(Action.Apply(true), r.enterState(reader2, true))   // recreated activity
        assertEquals(Action.Apply(true), r.resumeState(reader2))
    }

    @Test
    fun theTopScreenDecidesTheIconColour() {
        r.enterState(reader, false)
        r.enterState(editor, true)
        assertEquals(Action.None, r.updateState(reader, true))    // a screen underneath does not repaint the bars
        assertEquals(Action.Apply(true), r.resumeState(reader))   // until it is on top again (with its new colour)
        assertEquals(Action.None, r.updateState(editor, false))   // now the editor is underneath
        assertEquals(Action.Apply(false), r.leaveState(reader))   // editor's own (updated) colour comes back
    }

    @Test
    fun leavingTwiceOrUnknownTokensDoNothing() {
        assertEquals(Action.None, r.leaveState(reader))
        assertEquals(Action.None, r.resumeState(reader))
        assertEquals(Action.None, r.updateState(reader, true))
        r.enterState(reader, true)
        assertEquals(Action.Restore, r.leaveState(reader))
        assertEquals(Action.None, r.leaveState(reader))
    }

    @Test
    fun editorAndReaderBothUseTheSharedHelperAndThePaneDoesNot() {
        val editorSrc = File("src/main/java/com/zilo1002/cangxia/ui/editor/EditorScreen.kt").readText()
        val readerSrc = File("src/main/java/com/zilo1002/cangxia/ui/preview/PreviewScreen.kt").readText()
        assertTrue(editorSrc.contains("EdgeToEdgeWhile(enabled = hasPhoto"))
        assertTrue(readerSrc.contains("EdgeToEdgeWhile(enabled = hasPhoto && !inPane"))
        // Nobody restores the window on their own any more.
        listOf(editorSrc, readerSrc).forEach { assertTrue(!it.contains("setDecorFitsSystemWindows")) }
    }

    @Test
    fun toolbarOverAPictureIsTranslucent() {
        val dark = photoPalette(0.05f, 20)
        val light = photoPalette(0.8f, 20)
        assertEquals(TOOLBAR_SCRIM_ALPHA, toolbarScrimOver(dark).alpha, 0.01f)
        assertTrue(toolbarScrimOver(dark).alpha in 0.7f..0.8f)
        assertEquals(PhotoInk.copy(alpha = TOOLBAR_SCRIM_ALPHA), toolbarScrimOver(dark))
        assertEquals(PhotoLight.copy(alpha = TOOLBAR_SCRIM_ALPHA), toolbarScrimOver(light))
    }
}
