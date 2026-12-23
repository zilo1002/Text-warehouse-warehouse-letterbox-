package com.zilo1002.cangxia.ui.preview

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.data.LineAlign
import com.zilo1002.cangxia.data.LongReaderItems
import com.zilo1002.cangxia.data.ParaStyle
import com.zilo1002.cangxia.ui.editor.features.ParaText
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 2.5.5 windowed reader regression: an ~85k imported note opens through a LazyColumn
 * fed by LongReaderItems (the production longReaderContent path), so only the chunks
 * near the viewport compose. The tail chunk must not compose until the list scrolls
 * there — that windowing is what stops the device measuring one giant layout on open
 * (2.5.2.9 and 2.5.4 both flash-crashed doing exactly that).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp")
class LongWindowedReaderTest {

    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun markedBody(): String {
        val sb = StringBuilder()
        var i = 0
        while (sb.length < 30000) {
            if (i > 0) sb.append("\n\n")
            sb.append("独特标记${i}号").append(('甲' + i % 20).toString().repeat(650))
            i++
        }
        return sb.toString()
    }

    private val style = TextStyle(fontSize = 18.sp, lineHeight = 27.sp)

    @Test
    fun onlyNearbyChunksComposeUntilScrolledToTail() {
        val body = markedBody()
        val segments = InlineMediaAnchors.parse(body)
        val items = LongReaderItems.build(segments, segments.map { emptyList() })
        assertTrue("sample must span many chunks", items.size > 8)
        val lastMarker = "独特标记${(body.split("独特标记").size - 2)}号"
        composeRule.setContent {
            Column {
                val listState = rememberLazyListState()
                var target by remember { mutableStateOf(-1) }
                LaunchedEffect(target) {
                    if (target >= 0) listState.scrollToItem(target)
                }
                Button(onClick = { target = items.size - 1 }) { Text("跳到末尾") }
                Box(Modifier.height(480.dp)) {
                    LazyColumn(state = listState) {
                        itemsIndexed(items, key = { _, item -> item.key }) { _, item ->
                            if (item is LongReaderItems.TextChunk) {
                                val seg = segments[item.segmentIndex]
                                ParaText(
                                    rawText = seg.text.orEmpty().substring(item.chunkStart, item.chunkEnd),
                                    firstLine = LineAlign.lineOf(body, seg.start + item.chunkStart),
                                    segmentStart = seg.start + item.chunkStart,
                                    align = LineAlign.parse("left"),
                                    para = ParaStyle(),
                                    style = style,
                                )
                            }
                        }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("独特标记0号", substring = true).assertExists()
        // Windowed: the tail is far below the viewport and must not be composed yet.
        composeRule.onNodeWithText(lastMarker, substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("跳到末尾").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(lastMarker, substring = true).assertExists()
    }
}
