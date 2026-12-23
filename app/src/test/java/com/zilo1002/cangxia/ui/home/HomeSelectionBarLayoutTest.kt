package com.zilo1002.cangxia.ui.home

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.util.L10n
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/**
 * 2.5.5.1 real-device regression: with one note selected, "已选 1 条" was squeezed into a
 * weighted share of the crowded action row and wrapped into a tall vertical column
 * (count above the row, "1" beside the icons, "条" below it). The count now sits
 * horizontally on one line directly under "全选", and the close / tags / lock / move /
 * delete actions keep their own buttons beside it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp")
class HomeSelectionBarLayoutTest {

    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        L10n.init(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun selectedCountIsHorizontalUnderSelectAllAndActionsStayPut() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        composeRule.setContent {
            MaterialTheme {
                HomeTopBar(
                    onOpenDrawer = {},
                    searchOpen = false,
                    onToggleSearch = {},
                    query = "",
                    onQueryChange = {},
                    onCalendarClick = {},
                    mindMapGrouping = "",
                    homeSort = HomeSort.DEFAULT,
                    homeGroup = HomeGroup.DEFAULT,
                    onViewModeChange = {},
                    onToggleMindMapGrouping = {},
                    onSortChange = {},
                    onGroupChange = {},
                    selectionMode = true,
                    selectedCount = 1,
                    allCandidatesSelected = false,
                    onExitSelection = {},
                    onToggleSelectAll = {},
                    onDeleteSelected = {},
                    showBackupReminder = false,
                    onReminderBackup = {},
                    onReminderDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()

        val selectAll = composeRule.onNodeWithText(context.getString(R.string.select_all)).fetchSemanticsNode().boundsInRoot
        val countText = context.resources.getQuantityString(R.plurals.selected_count, 1, 1)
        val count = composeRule.onNodeWithText(countText).fetchSemanticsNode().boundsInRoot

        assertTrue("count must be one horizontal line, not a vertical stack (bounds=$count)", count.width > count.height * 2)
        assertTrue("count must sit below Select all (selectAll=$selectAll count=$count)", count.top >= selectAll.top)
        val selectCenter = (selectAll.left + selectAll.right) / 2f
        val countCenter = (count.left + count.right) / 2f
        assertTrue(
            "count must be centered under Select all (selectCenter=$selectCenter countCenter=$countCenter)",
            abs(selectCenter - countCenter) < 48f,
        )

        // The crowded row keeps every action as its own tappable button.
        composeRule.onNodeWithContentDescription(context.getString(R.string.exit_selection)).assertExists()
        composeRule.onNodeWithContentDescription(context.getString(R.string.bulk_add_tags)).assertExists()
        composeRule.onNodeWithContentDescription(context.getString(R.string.bulk_lock)).assertExists()
        composeRule.onNodeWithContentDescription(context.getString(R.string.warehouse_move_to)).assertExists()
        composeRule.onNodeWithContentDescription(context.getString(R.string.delete_selected)).assertExists()
    }

    @Test
    fun sourceKeepsCountOutOfTheWeightedActionRow() {
        val source = File("src/main/java/com/zilo1002/cangxia/ui/home/HomeTopBar.kt").readText()
        val branch = source.substringAfter("// 2.5.2.8 多选专用面")
        val selectAllIndex = branch.indexOf("R.string.select_all")
        val countIndex = branch.indexOf("R.plurals.selected_count")
        assertTrue("selection branch found", selectAllIndex >= 0 && countIndex > selectAllIndex)
        assertTrue(
            "count is stacked in a centered column under Select all",
            branch.contains("Column(horizontalAlignment = Alignment.CenterHorizontally)"),
        )
        assertTrue(
            "count never wraps again",
            branch.contains("maxLines = 1") && branch.contains("softWrap = false"),
        )
        assertFalse(
            "the weighted count that caused the vertical wrap is gone",
            branch.contains("R.plurals.selected_count, selectedCount), modifier = Modifier.weight(1f)"),
        )

        val calendar = File("src/main/java/com/zilo1002/cangxia/ui/calendar/CalendarScreen.kt").readText()
        val calendarBranch = calendar.substringAfter("if (selectionMode)")
        assertTrue(
            "calendar selection count is also kept on one line",
            calendarBranch.contains("maxLines = if (selectionMode) 1 else Int.MAX_VALUE") &&
                calendarBranch.contains("softWrap = !selectionMode"),
        )
    }
}
