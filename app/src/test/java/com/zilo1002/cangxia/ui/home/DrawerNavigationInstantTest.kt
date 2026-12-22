package com.zilo1002.cangxia.ui.home

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Regression guard for the observed drawer-close delay before route navigation. */
class DrawerNavigationInstantTest {
    @Test fun trashAndCalendarNavigateWithoutWaitingForDrawerCloseOrFade() {
        val home = File("src/main/java/com/zilo1002/cangxia/ui/home/HomeScreen.kt").readText()
        assertTrue(home.contains("onCalendar = { onCalendarClick() }"))
        assertTrue(home.contains("onTrash = { onTrashClick() }"))
        val activity = File("src/main/java/com/zilo1002/cangxia/MainActivity.kt").readText()
        assertTrue(activity.contains("this == \"trash\" || this == \"calendar\""))
        for (route in listOf("trash", "calendar")) {
            val block = activity.substringAfter("\"$route\",").substringBefore("SystemBarsFrame {")
            assertTrue("$route destination has no enter fade", block.contains("enterTransition = { androidx.compose.animation.EnterTransition.None }"))
            assertTrue("$route destination has no exit fade", block.contains("exitTransition = { androidx.compose.animation.ExitTransition.None }"))
        }
    }
}
