package com.zilo1002.cangxia.ui.editor

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.data.LineAlign
import com.zilo1002.cangxia.data.ParaStyle
import com.zilo1002.cangxia.data.ReaderTextSplit
import com.zilo1002.cangxia.ui.editor.features.ParaTextField
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 2.5.4 editor regression: entering edit on a long imported note flash-crashed because the whole
 * body became one text field laying out tens of thousands of characters at once. The editor now
 * splits long text segments into bounded fields (InlineMediaAnchors.parseForEditor) and always
 * uses the block layout for long bodies. This renders those bounded fields the way SegmentTextField
 * does and checks the first and last chunks compose, in order, without one giant layout.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp")
class LongImportedNoteEditorRenderTest {

    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun longBody(): String {
        val sb = StringBuilder()
        var i = 0
        while (sb.length < 24000) {
            if (i > 0) sb.append("\n\n")
            sb.append("独特标记${i}号：正文内容用来模拟导入长文打开编辑，重复出现形成长笔记。")
            i++
        }
        return sb.toString()
    }

    @Test
    fun boundedEditorFieldsComposeInOrderForLongImportedBody() {
        val body = longBody()
        val segments = InlineMediaAnchors.parseForEditor(body)
        assertTrue("body must split into several bounded fields", segments.size > 4)
        assertTrue(segments.all { (it.text?.length ?: 0) <= ReaderTextSplit.MAX_CHARS })
        val captured = mutableMapOf<Int, androidx.compose.ui.geometry.Rect>()
        composeRule.setContent {
            MaterialTheme {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    for ((index, segment) in segments.withIndex()) {
                        ParaTextField(
                            value = TextFieldValue(segment.text.orEmpty()),
                            onValueChange = {},
                            textStyle = TextStyle(fontSize = 18.sp, lineHeight = 27.sp, color = Color.Black),
                            visualTransformation = VisualTransformation.None,
                            firstLine = LineAlign.lineOf(body, segment.start),
                            backgrounds = ParaStyle().backgrounds,
                            placeholder = null,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                val at = coords.positionInRoot()
                                captured[index] = androidx.compose.ui.geometry.Rect(at.x, at.y, at.x + coords.size.width, at.y + coords.size.height)
                            },
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("独特标记0号", substring = true).assertExists()
        // One editable-text node per bounded field, in composition order.
        val nodes = composeRule.onAllNodesWithText("独特标记", substring = true).fetchSemanticsNodes()
        assertTrue("expected one node per editor field, got ${nodes.size} for ${segments.size} fields", nodes.size == segments.size)
        val first = captured.getValue(0)
        val last = captured.getValue(segments.lastIndex)
        assertTrue(
            "last editor field must sit below the first (first=$first last=$last)",
            last.top >= first.bottom - 1f,
        )
    }
}
