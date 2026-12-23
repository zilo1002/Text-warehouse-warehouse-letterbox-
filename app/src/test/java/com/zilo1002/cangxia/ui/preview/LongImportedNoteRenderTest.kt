package com.zilo1002.cangxia.ui.preview

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.data.LineAlign
import com.zilo1002.cangxia.data.ParaStyle
import com.zilo1002.cangxia.data.ReaderTextSplit
import com.zilo1002.cangxia.ui.editor.features.ParaText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 2.5.3 crash regression: an imported ~83k-word Word note flash-crashed the
 * app when opened because the reader composed it as one giant text layout.
 * The reader now renders each segment through ReaderTextSplit chunks; these
 * replicas render the same chunked column (scroll and paged slice) and check
 * the first chunk is actually composed and readable.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp")
class LongImportedNoteRenderTest {

    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun longBody(): String {
        val para = "第，这是导入的长段落。" + "正文内容用来模拟一本小说的章节长度，反复出现以接近八万字量级。"
        val sb = StringBuilder()
        var i = 0
        while (sb.length < 85000) {
            if (i > 0) sb.append("\n\n")
            sb.append("第").append(i).append("段：").append(para)
            i++
        }
        return sb.toString()
    }

    private val style = TextStyle(fontSize = 18.sp, lineHeight = 27.sp)

    @androidx.compose.runtime.Composable
    private fun ChunkedBody(body: String) {
        for ((start, end) in ReaderTextSplit.chunks(body)) {
            ParaText(
                rawText = body.substring(start, end),
                firstLine = LineAlign.lineOf(body, start),
                segmentStart = start,
                align = LineAlign.parse("left"),
                para = ParaStyle(),
                style = style,
            )
        }
    }

    @Test
    fun scrollColumnWithChunkedLongBodyComposes() {
        val body = longBody()
        composeRule.setContent {
            Column(Modifier.fillMaxSize().height(640.dp).verticalScroll(rememberScrollState())) {
                ChunkedBody(body)
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(body.substring(0, 24), substring = true).assertExists()
    }

    @Test
    fun pagedSliceWithChunkedLongBodyComposes() {
        val body = longBody()
        composeRule.setContent {
            Box(Modifier.size(360.dp, 640.dp).clipToBounds()) {
                Box(
                    Modifier.fillMaxWidth()
                        .wrapContentHeight(unbounded = true, align = Alignment.Top)
                        .offset { IntOffset(0, 0) }
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        ChunkedBody(body)
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(body.substring(0, 24), substring = true).assertExists()
    }
}
