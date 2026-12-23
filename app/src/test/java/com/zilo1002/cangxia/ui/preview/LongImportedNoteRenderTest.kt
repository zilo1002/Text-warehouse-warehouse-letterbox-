package com.zilo1002.cangxia.ui.preview

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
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
import org.junit.Assert.assertTrue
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
 *
 * 2.5.4 blur regression: on device the 2.5.3 chunks printed as thick black
 * bars. SelectionContainer places its direct children at one shared origin
 * (SimpleLayout), so every chunk drew over the first. The real paraSegment
 * now stacks its chunks in a Column inside the container; these replicas use
 * that exact structure and assert later chunks sit below earlier ones.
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
    private fun ChunkedBody(body: String, chunkModifier: (Int) -> Modifier = { Modifier }) {
        // The exact 2.5.4 paraSegment structure: chunks inside a Column inside
        // the SelectionContainer (a bare SelectionContainer overlaps them).
        SelectionContainer {
            Column {
                for ((index, range) in ReaderTextSplit.chunks(body).withIndex()) {
                    ParaText(
                        rawText = body.substring(range.first, range.second),
                        firstLine = LineAlign.lineOf(body, range.first),
                        segmentStart = range.first,
                        align = LineAlign.parse("left"),
                        para = ParaStyle(),
                        style = style,
                        modifier = chunkModifier(index),
                    )
                }
            }
        }
    }

    /** Unique-marked paragraphs: marker i lands in a known early/late chunk. */
    private fun markedBody(): String =
        (0 until 6).joinToString("\n\n") { i -> "独特标记${i}号" + ('甲' + i).toString().repeat(700) }

    // Layout-captured bounds: SelectionContainer merges semantics, so node bounds cannot tell
    // chunks apart, and boundsInRoot clips tall content to the 640dp test window (later chunks
    // read as empty). positionInRoot + size is unclipped, so it reports each chunk's real rect.
    private fun capture(): MutableMap<Int, androidx.compose.ui.geometry.Rect> = mutableMapOf()
    private fun recording(into: MutableMap<Int, androidx.compose.ui.geometry.Rect>): (Int) -> Modifier =
        { index ->
            Modifier.onGloballyPositioned { coords ->
                val at = coords.positionInRoot()
                into[index] = androidx.compose.ui.geometry.Rect(at.x, at.y, at.x + coords.size.width, at.y + coords.size.height)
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

    @Test
    fun chunksStackWithoutOverlapInsideSelectionContainer() {
        val body = markedBody()
        val chunks = ReaderTextSplit.chunks(body)
        assertTrue("sample must span at least two chunks", chunks.size >= 2)
        val captured = capture()
        composeRule.setContent { ChunkedBody(body, recording(captured)) }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("独特标记4号", substring = true).assertExists()
        val first = captured.getValue(0)
        val later = captured.getValue(chunks.lastIndex)
        assertTrue(
            "later chunk must start at or below earlier chunk bottom (first=$first later=$later)",
            later.top >= first.bottom - 1f,
        )
    }

    @Test
    fun searchHighlightInLaterChunkStillStacksAndStaysReadable() {
        val body = markedBody()
        val chunks = ReaderTextSplit.chunks(body)
        val targetChunk = chunks.last()
        val targetText = body.substring(targetChunk.first, targetChunk.second)
        val hit = targetText.indexOf("独特标记5号")
        assertTrue("hit must be inside the last chunk", hit >= 0)
        val hitRange = hit until (hit + 4)
        val captured = capture()
        composeRule.setContent {
            SelectionContainer {
                Column {
                    for ((index, range) in chunks.withIndex()) {
                        val isTarget = index == chunks.lastIndex
                        ParaText(
                            rawText = body.substring(range.first, range.second),
                            firstLine = LineAlign.lineOf(body, range.first),
                            segmentStart = range.first,
                            align = LineAlign.parse("left"),
                            para = ParaStyle(),
                            style = style,
                            matches = if (isTarget) listOf(hitRange) else emptyList(),
                            currentMatch = if (isTarget) 0 else -1,
                            modifier = recording(captured)(index),
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("独特标记5号", substring = true).assertExists()
        val first = captured.getValue(0)
        val later = captured.getValue(chunks.lastIndex)
        assertTrue(
            "searched later chunk must sit below the first chunk (first=$first later=$later)",
            later.top >= first.bottom - 1f,
        )
    }

    @Test
    fun pagedSliceLaterChunksStackBelowEarlierOnes() {
        val body = markedBody()
        val captured = capture()
        composeRule.setContent {
            Box(Modifier.size(360.dp, 640.dp).clipToBounds()) {
                Box(
                    Modifier.fillMaxWidth()
                        .wrapContentHeight(unbounded = true, align = Alignment.Top)
                        .offset { IntOffset(0, -400) }
                ) {
                    ChunkedBody(body, recording(captured))
                }
            }
        }
        composeRule.waitForIdle()
        val first = captured.getValue(0)
        val later = captured.getValue(2)
        assertTrue(
            "paged slice chunks must stack in order (first=$first later=$later)",
            later.top > first.top,
        )
    }
}
