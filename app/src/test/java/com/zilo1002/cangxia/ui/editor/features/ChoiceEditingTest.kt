package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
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
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val state = mutableStateOf(TextFieldValue(""))
    private val style = mutableStateOf(ParaStyle() to LineAlign())

    /** Draws the whole window in software, which runs every draw block (the painted ☐ / ○ included). */
    private fun drawNow() {
        rule.mainClock.advanceTimeBy(50)
        rule.runOnUiThread {
            val v = rule.activity.window.decorView
            val bmp = android.graphics.Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(bmp))
            bmp.recycle()
        }
    }

    @Composable
    private fun Host() {
        val (para, align) = style.value
        val v = state.value
        val transformation = formattedTransformation(0, 0, align, para)
        // Like the editor: the block field while the text has choices, a plain field once they are gone.
        if (ChoiceMarks.containsChoice(v.text)) {
            ParaTextField(
                value = v, onValueChange = { state.value = it }, textStyle = TextStyle(fontSize = 16.sp),
                visualTransformation = transformation, firstLine = 0, backgrounds = para.backgrounds,
                placeholder = null, modifier = Modifier.testTag(TAG),
                onToggleChoice = { at -> ChoiceMarks.toggleAt(state.value.text, at)?.let { state.value = state.value.copy(text = it) } },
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

    @org.junit.Before fun show() {
        // A focused field blinks its cursor forever; frames are advanced by hand so the test never waits on it.
        rule.mainClock.autoAdvance = false
        rule.setContent { Host() }
        rule.mainClock.advanceTimeByFrame()
    }

    @Test fun deletingMarksWithBackspaceNeverCrashes() {
        val start = "☐ 第一项\n○ 第二项\n◉ 第三项\n☑ 第四项"
        for ((para, align) in styles(start)) {
            rule.runOnUiThread { style.value = para to align; state.value = TextFieldValue(start) }
            rule.onNodeWithTag(TAG).performClick()
            // Delete every mark (and its space) from the end of the text backwards, one backspace at a time as the
            // IME sends it (the character before the cursor), drawing after each.
            var text = start
            var lineStart = text.lastIndexOf('\n') + 1
            while (true) {
                for (k in 0 until 2) {
                    val cursor = lineStart + 2 - k
                    text = text.removeRange(cursor - 1, cursor)
                    rule.onNodeWithTag(TAG).performTextReplacement(text)
                    // Let the field take the new text before moving the cursor (frames are advanced by hand here).
                    rule.mainClock.advanceTimeBy(50)
                    rule.onNodeWithTag(TAG).performTextInputSelection(TextRange(cursor - 1))
                    drawNow()
                }
                if (lineStart == 0) break
                lineStart = text.lastIndexOf('\n', lineStart - 2) + 1
            }
            drawNow()
            assertTrue("state: " + state.value.text, state.value.text == "第一项\n第二项\n第三项\n第四项")
            assertTrue("left: " + state.value.text, !ChoiceMarks.containsChoice(state.value.text))
        }
    }

    @Test fun replacingAndEmptyingNeverCrashes() {
        val start = "☐ a\n○ b\n◉ c"
        for ((para, align) in styles(start)) {
            rule.runOnUiThread { style.value = para to align; state.value = TextFieldValue(start) }
            for (next in listOf("☐a\n○ b\n◉ c", " a\n○ b\n◉ c", "a\n○ b\n◉ c", "a\nb\n◉ c", "a\nb\nc", "☐ ", "☐", "", "○ x", "")) {
                rule.onNodeWithTag(TAG).performTextReplacement(next)
                drawNow()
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

    /** 2.0.4: marks after a drawn zero-width-space line break are found too (they were missed, so untappable). */
    @Test fun marksAfterDrawnLineBreaksAreFound() {
        assertTrue(choiceMarkOffsets("☐ 一\u200B○ 二\n\u3000\u3000☑ 三\u200B普通") == listOf(0, 4, 10))
    }

    /** Where line [line]'s mark is drawn, in the field's own coordinates (the field pads its text by 16 dp). */
    private fun markBox(line: Int): androidx.compose.ui.geometry.Rect {
        var layout: androidx.compose.ui.text.TextLayoutResult? = null
        for (attempt in 0 until 30) {
            val node = rule.onNodeWithTag(TAG).fetchSemanticsNode()
            val results = ArrayList<androidx.compose.ui.text.TextLayoutResult>()
            node.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            layout = results.firstOrNull { it.layoutInput.text.text.isNotEmpty() && ChoiceMarks.containsChoice(it.layoutInput.text.text) }
            if (layout != null) break
            rule.mainClock.advanceTimeByFrame()
        }
        val l = checkNotNull(layout) { "the field never laid out its text" }
        val text = l.layoutInput.text.text
        val pad = 16f * rule.density.density
        val marks = choiceMarkOffsets(text)
        if (line < marks.size) return l.getBoundingBox(marks[line]).translate(pad, pad)
        // A plain line: where its first character would be, one line further down.
        val box = l.getBoundingBox(marks[0])
        val top = l.getLineTop(line)
        return androidx.compose.ui.geometry.Rect(box.left, top, box.right, top + box.height).translate(pad, pad)
    }

    private fun tap(at: androidx.compose.ui.geometry.Offset) {
        rule.onNodeWithTag(TAG).performTouchInput { click(at) }
        rule.mainClock.advanceTimeBy(400)
        drawNow()
    }

    /** 2.0.3 灵敏度: one tap = one tick, on the first touch, anywhere on a finger-sized area around the box. */
    @Test fun tappingMarksIsReliable() {
        val start = "☐ 第一项\n○ 第二项\n普通一行"
        for ((para, align) in styles(start)) {
            rule.runOnUiThread { style.value = para to align; state.value = TextFieldValue(start, TextRange(start.length)) }
            drawNow()
            val box = markBox(0)
            val h = box.height
            val selection = state.value.selection
            // Ten taps on the box alternate ☐ / ☑ every time, and never move the cursor.
            for (n in 1..10) {
                tap(box.center)
                val expect = if (n % 2 == 1) ChoiceMarks.BOX_ON else ChoiceMarks.BOX_OFF
                assertTrue("tap $n: ${state.value.text}", state.value.text[0] == expect)
                assertTrue("tap $n moved the cursor", state.value.selection == selection)
            }
            // The edges of the touch area count too: left in the padding, right over the space, a little above / below.
            val edges = listOf(
                androidx.compose.ui.geometry.Offset(maxOf(1f, box.left - box.width * .4f), box.center.y),
                androidx.compose.ui.geometry.Offset(box.right + box.width * .45f, box.center.y),
                androidx.compose.ui.geometry.Offset(box.center.x, box.center.y - h * .55f),
                // Below: the next line has a mark of its own, which wins once the finger is nearer to it.
                androidx.compose.ui.geometry.Offset(box.center.x, box.center.y + h * .45f),
            )
            for ((k, p) in edges.withIndex()) {
                val before = state.value.text[0]
                tap(p)
                assertTrue("edge $k did not tick", state.value.text[0] != before)
            }
            // The ○ on line 2 ticks on its own; line 1 stays as it is.
            val first = state.value.text[0]
            tap(markBox(1).center)
            assertTrue("line 2 not ticked: ${state.value.text.replace("\n", "⏎")}", state.value.text.lines()[1].startsWith(ChoiceMarks.RADIO_ON.toString()))
            assertTrue(state.value.text[0] == first)
            // Taps on the words, or on a plain line, tick nothing.
            val words = state.value.text
            tap(androidx.compose.ui.geometry.Offset(box.right + box.width * 3f, box.center.y))
            tap(androidx.compose.ui.geometry.Offset(markBox(2).center.x, markBox(2).center.y))
            assertTrue("a tap on text ticked a mark: ${state.value.text}", state.value.text == words)
        }
    }

    private companion object { const val TAG = "body" }
}
