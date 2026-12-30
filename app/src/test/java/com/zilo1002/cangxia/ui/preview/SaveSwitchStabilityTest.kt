package com.zilo1002.cangxia.ui.preview

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Regression guard for 保存会跳一下: saving / editor <-> reader switches showed both top bars
 * and both texts overlapped (cross-fade ghost), revealed the old reader for a frame, and lost
 * the scroll place. The switch must stay instant, single-step, and scroll-carrying.
 */
class SaveSwitchStabilityTest {
    private val activity = File("src/main/java/com/zilo1002/cangxia/MainActivity.kt").readText()
    private val editor = File("src/main/java/com/zilo1002/cangxia/ui/editor/EditorScreen.kt").readText()
    private val preview = File("src/main/java/com/zilo1002/cangxia/ui/preview/PreviewScreen.kt").readText()

    @Test fun navHostNeverCrossFadesOpaqueScreens() {
        // A fade between two opaque full-size screens draws both at once; a half-fade flashes
        // the window background. The NavHost default must be instant on every side.
        assertFalse(activity.contains("navEnter"))
        assertFalse(activity.contains("navExit"))
        val navHost = activity.substringAfter("NavHost(").substringBefore(") {")
        assertTrue(navHost.contains("enterTransition = { androidx.compose.animation.EnterTransition.None }"))
        assertTrue(navHost.contains("exitTransition = { androidx.compose.animation.ExitTransition.None }"))
        assertTrue(navHost.contains("popEnterTransition = { androidx.compose.animation.EnterTransition.None }"))
        assertTrue(navHost.contains("popExitTransition = { androidx.compose.animation.ExitTransition.None }"))
        // Home's own exit/pop-enter must also treat the editor as instant.
        assertTrue(activity.contains("this?.startsWith(\"editor?\") == true"))
    }

    @Test fun saveIsOneNavigationCarryingScroll() {
        // No pop-then-navigate: popping the editor first revealed the old reader for a frame.
        assertFalse(activity.contains("if (fromReader) navController.popBackStack()"))
        assertTrue(activity.contains("onSaved = { id, scrollPx ->"))
        assertTrue(activity.contains("navigate(\"preview/\$id?originView=\$originView&scroll=\$scrollPx\")"))
        assertTrue(editor.contains("onSaved(id, editorScroll.value)"))
    }

    @Test fun scrollOffsetTravelsBothWays() {
        // Reader -> editor and editor -> reader both carry the offset in the route.
        assertTrue(activity.contains("route = \"editor?noteId={noteId}&returnView={returnView}&template={template}&scroll={scroll}\""))
        assertTrue(activity.contains("route = \"preview/{noteId}?originView={originView}&scroll={scroll}\""))
        assertTrue(activity.contains("EDITOR_ROUTE = \"editor?noteId={noteId}&returnView={returnView}&template={template}&scroll={scroll}\""))
        assertTrue(activity.contains("onEdit = { scrollPx ->"))
        assertTrue(preview.contains("onEdit(currentReaderOffsetPx())"))
        // Editor seeds + settles on the carried offset (the async body load clamps a bare seed).
        assertTrue(editor.contains("rememberScrollState(initialScrollPx?.coerceAtLeast(0) ?: 0)"))
        assertTrue(editor.contains("snapshotFlow { editorScroll.maxValue }.first { it >= target && it != Int.MAX_VALUE }"))
        // Reader seeds its scroll column / anchor / page from the carried offset, ahead of the
        // saved place, so saving does not jump back to the pre-edit spot.
        assertTrue(preview.contains("if (scrollSession == 0 && initialScrollPx != null) initialScrollPx.coerceAtLeast(0)"))
        assertTrue(preview.contains("var readerAnchorOffset by remember(noteId) { mutableStateOf(initialScrollPx) }"))
        assertTrue(preview.contains("val carried = initialScrollPx"))
    }

    @Test fun readerAdoptsJustSavedRowFromLiveStream() {
        // A just-saved letter missing from the seed showed the placeholder / pre-edit text first.
        assertTrue(preview.contains("val fresh = seedNoteFor(noteId, liveSeedNotes)"))
        assertTrue(preview.contains("fresh.updatedAt > (note?.updatedAt ?: 0L)"))
    }
}
