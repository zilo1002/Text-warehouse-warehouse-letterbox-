package com.zilo1002.cangxia.ui.preview

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Keeps the page counter in the ordinary paged reading canvas, not its settings or text footer. */
class ReaderPageIndicatorLayoutTest {
    @Test
    fun ordinaryPagedReaderShowsCurrentThenTotalOnLeftAndHasNoBottomBadge() {
        val source = File("src/main/java/com/zilo1002/cangxia/ui/preview/PreviewScreen.kt").readText()
        val pagedBranch = source.substringAfter("val pagedReading =")
            .substringBefore("// 2.4.9.1: one ScrollState per SCROLL entry")
        assertTrue("indicator is inside the ordinary paged reading branch", pagedBranch.contains("if (pagedReading)"))
        assertTrue("current page is the first stacked value", pagedBranch.indexOf("text = ((pending ?: pageNow) + 1).toString()") < pagedBranch.indexOf("text = pageCountNow.toString()"))
        assertTrue("page values are vertically stacked at the left edge", pagedBranch.contains("Modifier.align(Alignment.CenterStart).offset(x = (-14).dp)"))
        assertFalse("the text-obscuring bottom-center counter is removed", pagedBranch.contains("Alignment.BottomCenter"))
        assertFalse("the settings dialog does not own the counter", source.substringAfter("if (showReaderSettings)").contains("reader_page_of"))
    }
}
