package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.data.ChoiceMarks
import com.zilo1002.cangxia.data.LineAlign
import com.zilo1002.cangxia.data.ParaStyle
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 2.0.3: editing ☐ / ○ lines (deleting the marks with the keyboard, replacing them, emptying the field) never
 * crashes, with or without other formatting, and the field keeps drawing.
 */
@OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ChoiceEditingTest {
    @get:Rule val rule = createComposeRule()

    private val state = mutableStateOf(TextFieldValue(""))

    @Composable
    private fun Host(para: ParaStyle, align: LineAlign) {
        val v = state.value
        val transformation = formattedTransformation(0, 0, align, para)
        // Like the editor: the block field while the text has choices, a plain field once they are gone.
        if (ChoiceMarks.containsChoice(v.text)) {
            ParaTextField(
                value = v, onValueChange = { state.value = it }, textStyle = TextStyle(fontSize = 16.sp),
                visualTransformation = transformation, firstLine = 0, backgrounds = para.backgrounds,
                placeholder = null, modifier = Modifier.testTag(TAG),
            )
        } else {
            BasicTextField(v, { state.value = it }, visualTransformation = transformation, modifier = Modifier.testTag(TAG))
        }
    }

    private fun styles(text: String): List<Pair<ParaStyle, LineAlign>> = listOf(
        ParaStyle() to LineAlign(),
        ParaStyle(indentAll = true) to LineAlign(),
        ParaStyle().toggledMark(com.zilo1002.cangxia.data.Mark.BOLD, 0, text.length, text.length) to LineAlign(base = "center"),
        ParaStyle(indentAll = true, backgrounds = mapOf(0 to "FFE0B2")) to LineAlign(lines = mapOf(1 to "right")),
    )

    @Test fun deletingMarksWithBackspaceNeverCrashes() {
        val start = "☐ 第一项\n○ 第二项\n◉ 第三项\n☑ 第四项"
        for ((para, align) in styles(start)) {
            state.value = TextFieldValue(start)
            rule.setContent { Host(para, align) }
            val node = rule.onNodeWithTag(TAG)
            node.performClick()
            // Delete every mark (and its space) from the end of the text backwards, drawing after each key.
            var text = state.value.text
            var lineStart = text.lastIndexOf('\n') + 1
            while (true) {
                rule.onNodeWithTag(TAG).performTextInputSelection(TextRange(lineStart + 2))
                repeat(2) { rule.onNodeWithTag(TAG).performKeyInput { pressKey(Key.Backspace) }; rule.waitForIdle(); rule.onNodeWithTag(TAG).captureToImage() }
                text = state.value.text
                if (lineStart == 0) break
                lineStart = text.lastIndexOf('\n', lineStart - 2) + 1
            }
            assertTrue(state.value.text, !ChoiceMarks.containsChoice(state.value.text))
        }
    }

    @Test fun replacingAndEmptyingNeverCrashes() {
        val start = "☐ a\n○ b\n◉ c"
        for ((para, align) in styles(start)) {
            state.value = TextFieldValue(start)
            rule.setContent { Host(para, align) }
            for (next in listOf("☐a\n○ b\n◉ c", " a\n○ b\n◉ c", "a\n○ b\n◉ c", "a\nb\n◉ c", "a\nb\nc", "☐ ", "☐", "", "○ x", "")) {
                rule.onNodeWithTag(TAG).performTextReplacement(next)
                rule.waitForIdle()
                rule.onNodeWithTag(TAG).captureToImage()
            }
        }
    }

    /** Every edit's drawn text has a mapping the text field accepts (what Compose checks before drawing). */
    @Test fun mappingStaysValidThroughEveryDeletion() {
        val start = "☐ 一\n○ 二\n\n◉ 三\n☑"
        for ((para, align) in styles(start)) {
            for (a in 0..start.length) for (b in a..start.length) {
                val text = start.removeRange(a, b)
                val t = formattedTransformed(text, 0, 0, align, para)
                val m: OffsetMapping = t.offsetMapping
                for (o in 0..text.length) assertTrue("$text o=$o", m.originalToTransformed(o) in 0..t.text.length)
                for (o in 0..t.text.length) assertTrue("$text t=$o", m.transformedToOriginal(o) in 0..text.length)
                for (r in t.text.spanStyles) assertTrue(r.start in 0..r.end && r.end <= t.text.length)
            }
        }
    }

    private companion object { const val TAG = "body" }
}
