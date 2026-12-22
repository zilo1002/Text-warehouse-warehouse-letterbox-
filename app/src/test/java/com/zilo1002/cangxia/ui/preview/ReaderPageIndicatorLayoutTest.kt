package com.zilo1002.cangxia.ui.preview

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Keeps the page counter in the ordinary paged reading canvas, not its settings or text footer. */
class ReaderPageIndicatorLayoutTest {
    @Test
    fun ordinaryPagedReaderStacksCurrentSlashTotalInLeftGutterAndHasNoBottomBadge() {
        val source = File("src/main/java/com/zilo1002/cangxia/ui/preview/PreviewScreen.kt").readText()
        val pagedBranch = source.substringAfter("val pagedReading =")
            .substringBefore("// 2.4.9.1: one ScrollState per SCROLL entry")
        assertTrue("indicator is inside the ordinary paged reading branch", pagedBranch.contains("if (pagedReading)"))
        val currentIndex = pagedBranch.indexOf("text = ((pending ?: pageNow) + 1).toString()")
        val slashIndex = pagedBranch.indexOf("ThemeText(text = \"/\", color = effectiveTextColor")
        val totalIndex = pagedBranch.indexOf("text = pageCountNow.toString()")
        assertTrue("counter is vertically stacked, not laid out in a horizontal row", pagedBranch.contains("Column(") && pagedBranch.contains("horizontalAlignment = Alignment.CenterHorizontally"))
        assertTrue("current page is above the opaque separator and total below it", currentIndex >= 0 && currentIndex < slashIndex && slashIndex < totalIndex)
        assertTrue("counter is in the left gutter", pagedBranch.contains("Modifier.align(Alignment.CenterStart).offset(x = (-14).dp)"))
        assertFalse("the text-obscuring bottom-center counter is removed", pagedBranch.contains("Alignment.BottomCenter"))
        assertFalse("the settings dialog does not own the counter", source.substringAfter("if (showReaderSettings)").contains("reader_page_of"))
    }
}
