package com.zilo1002.cangxia.ui.home

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 2.5.2.7 guards: importance (five dots + right-swipe picker) is reachable from every home view
 * and every note type, unset importance renders nothing, and the splash / moments-cover first
 * frames are preloaded instead of decoded on entry.
 */
class ImportanceEverywhereTest {
    private fun src(path: String) = File(path).readText()

    @Test fun homeWiresOneImportanceSaverIntoEveryLayoutView() {
        val home = src("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt")
        assertTrue(home.contains("val setNoteImportance: (Long, Int) -> Unit"))
        assertTrue(home.contains("viewModel.setNoteImportance(id, level)"))
        val wirings = Regex("onSetImportance = setNoteImportance").findAll(home).count()
        assertTrue("expected at least 8 wired views, found $wirings", wirings >= 8)
        for (view in listOf("LetterGrid(", "LetterWaterfall(", "LetterCards(", "LetterTable(", "LetterFeed(", "MomentsView(", "LetterStackWebView(", "TimelineNoteRow(")) {
            assertTrue("home never composes $view", home.contains(view))
        }
    }

    @Test fun tableTimelineMomentsShowDotsAndRightSwipe() {
        val table = src("src/main/java/com/zilo1002/cangxia/ui/home/LetterTableView.kt")
        assertTrue(table.contains("importanceSwipe(enabled = !selected)"))
        assertTrue(table.contains("ImportanceDots(note.importance"))
        assertTrue(table.contains("ImportanceDialog("))
        // Unset rows keep their exact title width: the 69dp reserve is conditional on a set level.
        assertTrue(table.contains("if (note.importance.coerceIn(0, 5) > 0) 69.dp else 0.dp"))

        val home = src("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt")
        val timeline = home.substringAfter("private fun TimelineNoteRow(")
        assertTrue(timeline.contains("importanceSwipe(enabled = !isSelected)"))
        assertTrue(timeline.contains("ImportanceDots(note.importance)"))
        assertTrue(timeline.contains("ImportanceDialog("))

        val moments = src("src/main/java/com/zilo1002/cangxia/ui/home/MomentsView.kt")
        assertTrue(moments.contains("importanceSwipe(enabled = !isSelected)"))
        assertTrue(moments.contains("ImportanceDots(note.importance)"))
        assertTrue(moments.contains("ImportanceDialog("))
    }

    @Test fun unsetImportanceRendersNothingAnywhere() {
        val ui = src("src/main/java/com/zilo1002/cangxia/ui/home/ImportanceUi.kt")
        assertTrue(ui.contains("if (level == 0) return"))
        val payload = src("src/main/java/com/zilo1002/cangxia/ui/home/EnvelopeStackLayout.kt")
        assertTrue(payload.contains("if (importance > 0)"))
        assertTrue(payload.contains("\\\"importance\\\""))
        val page = File("src/main/assets/letter_stack/index.html").readText()
        assertTrue(page.contains("if (!n) return '';"))
    }

    @Test fun envelopeViewsCarryDotsAndRightSwipe() {
        val layout = src("src/main/java/com/zilo1002/cangxia/ui/home/EnvelopeStackLayout.kt")
        assertTrue(layout.contains("note.importance.coerceIn(0, 5)"))
        val web = src("src/main/java/com/zilo1002/cangxia/ui/home/LetterStackWebView.kt")
        assertTrue(web.contains("fun setImportance(id: String?)"))
        assertTrue(web.contains("bridge.onImportance = {}"))
        assertTrue(web.contains("ImportanceDialog("))
        val page = File("src/main/assets/letter_stack/index.html").readText()
        assertTrue(page.contains("function importanceDotsHtml(level)"))
        assertTrue(page.contains("bridge.setImportance(String(swipeId))"))
        assertTrue(page.contains("dx > 64"))
        assertTrue(page.contains("limp.innerHTML = importanceDotsHtml(l.importance)"))
        assertTrue(page.contains("item.imp.innerHTML = importanceDotsHtml(l && l.importance)"))
        // The swipe must never advance the flap or open the letter: it is eaten before the click.
        assertTrue(page.contains("suppressClick = true; cancelPress();"))
    }

    @Test fun splashAndMomentsFirstFramesPreloadBeforeEntry() {
        val splash = src("src/main/java/com/zilo1002/cangxia/ui/splash/Splash.kt")
        assertTrue(splash.contains("object SplashPreload"))
        assertTrue(splash.contains("fun splashFirstFrame(file: File, type: String)"))
        assertTrue(splash.contains("SplashPreload.peek(file, cfg.type)"))
        val main = src("src/main/java/com/zilo1002/cangxia/MainActivity.kt")
        assertTrue(main.contains("coldSplashShowing"))
        assertTrue(main.contains("SplashPreload.preloadSync(applicationContext, splashCfg)"))
        // Reader -> editor must not fade over the splash-canvas window background, and
        // the window background returns to theme paper after the splash.
        assertTrue(main.contains("route = \"editor?noteId={noteId}&returnView={returnView}&template={template}\",\n                        // Reading -> editing is instant"))
        val editor = src("src/main/java/com/zilo1002/cangxia/ui/editor/EditorScreen.kt")
        assertTrue(editor.contains("EditorTextToolbar(editorView)"))
        assertTrue(editor.contains("Lifecycle.Event.ON_PAUSE) {"))
        assertTrue(editor.contains("focusManager.clearFocus(force = true)"))
        // Global / eye themes: selection actions in a bottom capsule, not the top bar.
        val homeScreen = src("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt")
        val topBar = src("src/main/java/com/zilo1002/cangxia/ui/home/HomeTopBar.kt")
        assertTrue(homeScreen.contains("PaletteCategory.GLOBAL"))
        assertTrue(homeScreen.contains("PaletteCategory.EYE"))
        assertTrue(homeScreen.contains("SelectionActionCapsule("))
        assertTrue(topBar.contains("selectionActionsAtBottom"))
        assertTrue(main.contains("window.setBackgroundDrawable"))
        val home = src("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt")
        assertTrue(home.contains("preloadedMomentsCoverBitmap by produceState"))
        assertTrue(home.contains("loadMomentsCoverBitmap(context, momentsCoverPath, momentsCoverKind, momentsCoverFramePath)"))
        val moments = src("src/main/java/com/zilo1002/cangxia/ui/home/MomentsView.kt")
        assertTrue(moments.contains("fun loadMomentsCoverBitmap("))
        assertTrue(moments.contains("preloadedCoverBitmap ?: withContext(Dispatchers.IO)"))
    }

    @Test fun legalTextLoadsOffTheMainThread() {
        val legal = src("src/main/java/com/zilo1002/cangxia/ui/about/LegalScreen.kt")
        assertTrue(legal.contains("produceState"))
        assertTrue(legal.contains("withContext(Dispatchers.IO)"))
        assertTrue(!legal.contains("val blocks = remember(doc, context.resources.configuration)"))
    }
}
