package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.6.6: picture / video layout stored in the attachment extra — round trips and backward compatibility. */
class MediaLayoutTest {
    @Test
    fun oldExtrasReadAsTheOldLook() {
        for (old in listOf("", "|anchor=0123456789ab", "|anchor=0123456789ab|xfm=1.0,0.0,0.0,0.0", "picture|xfm=1.2,0.0,0.0,0.0", "garbage|lay=", "|lay=zz,999,x,q")) {
            val layout = MediaLayout.parse(old)
            assertEquals(old, MediaAlign.FILL, layout.align)
            assertEquals(old, 1f, layout.widthFraction, 0f)
            assertTrue(old, layout.rounded)
            assertEquals(old, MediaFrame.NONE, layout.frame)
            assertEquals(old, "", layout.caption)
            assertEquals(old, MediaWrap.INLINE, layout.wrap)
        }
        assertTrue(MediaLayout.parse("|anchor=0123456789ab|xfm=1.0,0.0,0.0,0.0").isDefault)
    }

    @Test
    fun defaultLayoutAddsNothingSoUntouchedLettersAreStoredExactlyAsBefore() {
        assertEquals("", MediaLayout.DEFAULT.encode())
        assertEquals("|anchor=0123456789ab|xfm=1.0,0.0,0.0,0.0", MediaLayout.withLayout("|anchor=0123456789ab|xfm=1.0,0.0,0.0,0.0", MediaLayout.DEFAULT))
    }

    @Test
    fun everyOptionRoundTrips() {
        for (align in MediaAlign.values()) for (w in MediaLayout.WIDTHS) for (r in listOf(true, false)) for (frame in MediaFrame.values()) {
            val layout = MediaLayout(align, w, r, frame, "海边 | 2026, \"夏天\" 100% =&")
            val extra = "|anchor=abcdefabcdef|xfm=1.0,0.0,0.0,0.0" + layout.encode()
            val back = MediaLayout.parse(extra)
            assertEquals(align, back.align); assertEquals(r, back.rounded); assertEquals(frame, back.frame)
            assertEquals("海边 | 2026, \"夏天\" 100% =&", back.caption)
            if (align.usesWidth) assertEquals(w, back.widthPercent)
            // Older readers still find their own fields.
            assertEquals("abcdefabcdef", InlineMediaAnchors.anchorIdFromExtra(extra))
            assertEquals("", InlineMediaAnchors.semanticExtra(extra))
        }
    }

    @Test
    fun captionNeverBreaksTheExtraFormat() {
        val extra = MediaLayout(caption = "a|lay=b,1,0,p|cap=x").encode()
        assertEquals(1, Regex("\\|cap=").findAll(extra).count())
        assertFalse(extra.contains("|lay="))
        assertEquals("a|lay=b,1,0,p|cap=x", MediaLayout.parse(extra).caption)
    }

    @Test
    fun widthsSnapAndOnlyApplyToLeftCentreRight() {
        assertEquals(50, MediaLayout.snapWidth(48))
        assertEquals(33, MediaLayout.snapWidth(1))
        assertEquals(100, MediaLayout.snapWidth(400))
        assertEquals(.75f, MediaLayout(MediaAlign.RIGHT, 75).widthFraction, 0f)
        assertEquals(1f, MediaLayout(MediaAlign.FILL, 33).widthFraction, 0f)
        assertEquals(1f, MediaLayout(MediaAlign.BLEED, 33).widthFraction, 0f)
    }

    @Test
    fun everyWrapModeRoundTrips() {
        for (wrap in MediaWrap.values()) {
            val layout = MediaLayout(wrap = wrap)
            val extra = "|anchor=abcdefabcdef" + layout.encode()
            assertEquals(wrap, MediaLayout.parse(extra).wrap)
            if (wrap == MediaWrap.INLINE) {
                assertEquals("", layout.encode())
                assertFalse(extra.contains("|wrp="))
            } else {
                assertEquals(1, Regex("\\|wrp=").findAll(extra).count())
                assertTrue(extra.contains("|wrp=${wrap.key}"))
            }
        }
        // Unknown wrap keys fall back to the old embedded look, never a crash.
        assertEquals(MediaWrap.INLINE, MediaLayout.parse("|anchor=abcdefabcdef|wrp=z").wrap)
    }

    @Test
    fun wrapSurvivesAlongsideAlignCaptionAndReplacesCleanly() {
        val first = MediaLayout.withLayout(
            "|anchor=0123456789ab",
            MediaLayout(align = MediaAlign.LEFT, widthPercent = 50, caption = "图", wrap = MediaWrap.SQUARE),
        )
        val parsed = MediaLayout.parse(first)
        assertEquals(MediaWrap.SQUARE, parsed.wrap)
        assertEquals(MediaAlign.LEFT, parsed.align)
        assertEquals("图", parsed.caption)
        // Replacing the layout replaces the old wrap too: exactly one |wrp= survives.
        val second = MediaLayout.withLayout(first, MediaLayout(wrap = MediaWrap.TIGHT))
        assertEquals(1, Regex("\\|wrp=").findAll(second).count())
        assertEquals(MediaWrap.TIGHT, MediaLayout.parse(second).wrap)
        // Strip removes the wrap suffix with the rest of the layout, keeping anchor/xfm.
        assertEquals("|anchor=0123456789ab", MediaLayout.strip(second))
        assertEquals("|anchor=0123456789ab|xfm=1.0,0.0,0.0,0.0", MediaLayout.strip("|anchor=0123456789ab|xfm=1.0,0.0,0.0,0.0|wrp=b|lay=f,100,1,n"))
    }

    @Test
    fun changingTheLayoutReplacesTheOldOne() {
        val first = MediaLayout.withLayout("|anchor=0123456789ab", MediaLayout(MediaAlign.LEFT, 50, caption = "一"))
        val second = MediaLayout.withLayout(first, MediaLayout(MediaAlign.RIGHT, 33, frame = MediaFrame.POLAROID))
        assertEquals(1, Regex("\\|lay=").findAll(second).count())
        assertEquals(0, Regex("\\|wrp=").findAll(second).count())
        assertNull(Regex("\\|cap=").find(second))
        assertEquals(MediaAlign.RIGHT, MediaLayout.parse(second).align)
        assertEquals("|anchor=0123456789ab", MediaLayout.strip(second))
    }

@Test
    fun wrapPairingSharesOneJudgementForEditorAndReader() {
        // INLINE （嵌入式） never pairs, however small: always a block, text below.
        val shrunkInline = MediaLayout(align = MediaAlign.LEFT, widthPercent = 50, wrap = MediaWrap.INLINE)
        assertNull(MediaWrapLayout.besideFraction(shrunkInline))
        assertEquals(MediaWrapLayout.Pairing.STACKED, MediaWrapLayout.pairing(shrunkInline))
        val fullInline = MediaLayout(wrap = MediaWrap.INLINE)
        assertNull(MediaWrapLayout.besideFraction(fullInline))
        assertEquals(MediaWrapLayout.Pairing.STACKED, MediaWrapLayout.pairing(fullInline))
        // SQUARE pairs clamped to [.25,.75]; TIGHT pairs wider, [.15,.9], flush with a 0dp gap.
        assertEquals(0.55f, MediaWrapLayout.besideFraction(MediaLayout(wrap = MediaWrap.SQUARE))!!, 0f)
        assertEquals(0.65f, MediaWrapLayout.besideFraction(MediaLayout(wrap = MediaWrap.TIGHT))!!, 0f)
        // 铺满/全屏宽/大尺寸都不能把旁边的文字挤成一列：图片封顶，文字留可读宽度。
        assertEquals(0.55f, MediaWrapLayout.besideFraction(MediaLayout(align = MediaAlign.BLEED, wrap = MediaWrap.SQUARE))!!, 0f)
        assertEquals(0.80f, MediaWrapLayout.besideFraction(MediaLayout(align = MediaAlign.LEFT, widthPercent = 100, wrap = MediaWrap.TIGHT))!!, 0f)
        assertEquals(0.5f, MediaWrapLayout.besideFraction(MediaLayout(align = MediaAlign.CENTER, widthPercent = 50, wrap = MediaWrap.SQUARE))!!, 0f)
        assertEquals(0.33f, MediaWrapLayout.besideFraction(MediaLayout(align = MediaAlign.CENTER, widthPercent = 33, wrap = MediaWrap.TIGHT))!!, 0f)
        assertEquals(12, MediaWrapLayout.besideGapDp(MediaLayout(wrap = MediaWrap.SQUARE)))
        assertEquals(0, MediaWrapLayout.besideGapDp(MediaLayout(wrap = MediaWrap.TIGHT)))
        assertEquals(MediaWrapLayout.Pairing.BESIDE, MediaWrapLayout.pairing(MediaLayout(wrap = MediaWrap.TIGHT)))
        // BEHIND is its own pairing (text over the full-opacity picture); TOP_BOTTOM stacks full-width.
        assertEquals(MediaWrapLayout.Pairing.BEHIND, MediaWrapLayout.pairing(MediaLayout(wrap = MediaWrap.BEHIND)))
        assertNull(MediaWrapLayout.besideFraction(MediaLayout(wrap = MediaWrap.BEHIND)))
        assertEquals(MediaWrapLayout.Pairing.STACKED, MediaWrapLayout.pairing(MediaLayout(wrap = MediaWrap.TOP_BOTTOM)))
        // A right-aligned picture keeps its text on the left.
        assertTrue(MediaWrapLayout.mediaOnRight(MediaLayout(align = MediaAlign.RIGHT, widthPercent = 50, wrap = MediaWrap.SQUARE)))
        assertFalse(MediaWrapLayout.mediaOnRight(shrunkInline))
    }

    @Test
    fun wrapSplitPutsFirstChunkBesideAndRestBelow() {
        // Short segment: nothing below, whole thing beside.
        val short = "短短一段。"
        assertEquals(short.length, MediaWrapLayout.wrapSplitOffset(short))
        // Paragraphs: beside takes whole paragraphs, below keeps the rest, partition exact.
        val para1 = "第一段" + "字".repeat(80)
        val para2 = "第二段" + "字".repeat(80)
        val text = "\n" + para1 + "\n" + para2
        val split = MediaWrapLayout.wrapSplitOffset(text, 100)
        assertEquals("\n" + para1 + "\n", text.take(split))
        assertEquals(para2, text.drop(split))
        // Short paragraphs accumulate until the beside block is readable, but bounded.
        val many = (1..20).joinToString("\n") { "第${it}行短句。" }
        val manySplit = MediaWrapLayout.wrapSplitOffset(many)
        assertTrue(manySplit in 1 until many.length)
        assertTrue(manySplit <= 36 + 10)
        assertEquals(many, many.take(manySplit) + many.drop(manySplit))
        // One long paragraph splits after a sentence break near the cap.
        val long = "句".repeat(90) + "。" + "后".repeat(120)
        assertEquals(91, MediaWrapLayout.wrapSplitOffset(long, 100))
        // No sentence break: hard split at the cap, still partitions exactly.
        val plain = "字".repeat(300)
        assertEquals(36, MediaWrapLayout.wrapSplitOffset(plain))
        // Jin's case: one long paragraph with only commas — beside stays bounded and
        // the remainder flows full-width below instead of running down the narrow column.
        val commaOnly = ("隐私设置里关闭正在使用，这样就可以预防一些偷穿搭的人了，" ).repeat(8)
        val commaSplit = MediaWrapLayout.wrapSplitOffset(commaOnly)
        assertTrue(commaSplit in 24..36)
        assertTrue(commaOnly.drop(commaSplit).isNotEmpty())
        assertEquals(commaOnly, commaOnly.take(commaSplit) + commaOnly.drop(commaSplit))
        // Table cap is smaller: beside chunk fits beside a short grid.
        val tableSplit = MediaWrapLayout.wrapSplitOffset(commaOnly, 28)
        assertTrue(tableSplit in 18..28)
        assertTrue(commaOnly.drop(tableSplit).isNotEmpty())
    }

    @Test
    fun besideCapFitsMeasuredMediaHeight() {
        // 300px media, 50px lines = 6 lines +1 headroom; 180px column,
        // 20px font at 0.92 glyph factor = 9 chars/line. Old estimate was 54
        // and left blank beside the picture bottom.
        assertEquals(63, MediaWrapLayout.besideCapFor(300, 50f, 180, 20f))
        // Short media: ceil(120/50)=3 lines +1, beside chunk stays bounded.
        assertEquals(36, MediaWrapLayout.besideCapFor(120, 50f, 180, 20f))
        // Jin's typical case in dp: 360dp row, image 55% wide portrait
        // 300dp tall, beside column 118dp, font 18sp, line 27dp.
        // Old: floor(300/27)=11 lines x floor(118/18)=6 -> 66, beside text
        // ended lines above the picture bottom. New fills the height: 91.
        assertEquals(91, MediaWrapLayout.besideCapFor(300, 27f, 118, 18f))
        // Unmeasured: small fallback, never the old overshoot.
        assertEquals(36, MediaWrapLayout.besideCapFor(0, 50f, 180, 20f))
        // Huge media clamps.
        assertEquals(180, MediaWrapLayout.besideCapFor(5000, 50f, 400, 20f))
    }

    @Test
    fun frozenBesideSplitOnlyMovesByEditDelta() {
        val f = MediaWrapLayout::adjustFrozenSplit
        // Typing at end of beside chunk (split 40, len 100 -> 101, cursor 41): split grows, below unchanged.
        assertEquals(41, f(40, 100, 101, 41))
        // Typing inside beside chunk.
        assertEquals(41, f(40, 100, 101, 10))
        // Typing in below chunk: split unchanged.
        assertEquals(40, f(40, 100, 101, 80))
        // Deleting last beside char / first below char.
        assertEquals(39, f(40, 100, 99, 39))
        assertEquals(40, f(40, 100, 99, 40))
        // No edit (cursor move / cap change): split unchanged.
        assertEquals(40, f(40, 100, 100, 41))
        // Clamped to text.
        assertEquals(5, f(40, 100, 5, 5))
    }

    @Test
    fun continuousFlowLinesNarrowBesideMediaAndFullWidthBelow() {
        // Content 1000px, media exclusion 550px wide / 300px tall.
        assertEquals(450, MediaWrapLayout.flowLineWidth(1000, 550, 0f, 300))
        assertEquals(450, MediaWrapLayout.flowLineWidth(1000, 550, 299f, 300))
        // At/below the media bottom the same flow returns to full width.
        assertEquals(1000, MediaWrapLayout.flowLineWidth(1000, 550, 300f, 300))
        assertEquals(1000, MediaWrapLayout.flowLineWidth(1000, 550, 600f, 300))
        // No exclusion (unmeasured / stacked): always full width.
        assertEquals(1000, MediaWrapLayout.flowLineWidth(1000, 0, 0f, 300))
        assertEquals(1000, MediaWrapLayout.flowLineWidth(1000, 550, 0f, 0))
    }

    @Test
    fun mergedFlowSplicesTokenBackAtMovedInsertion() {
        val token = "〔媒体:图片:0123456789ab〕"
        val body = "上文" + token + "旁文下文"
        val tracker = WrapMergeTracker()
        // Merged field text is 上文旁文下文, float anchored after 上文 (offset 2).
        tracker.sync(0, listOf(token), listOf(2), "上文旁文下文", body)
        // Typing above the picture moves the token with it.
        assertEquals("上文新" + token + "旁文下文", tracker.splice(body, "上文新旁文下文"))
        assertEquals(listOf(3), tracker.insertions)
        // Typing beside/below leaves the token where it is.
        val body2 = "上文新" + token + "旁文下文"
        assertEquals("上文新" + token + "旁文下文尾", tracker.splice(body2, "上文新旁文下文尾"))
        assertEquals(listOf(3), tracker.insertions)
        // Backspace at the insertion point eats the char above, token follows.
        val body3 = "上文新" + token + "旁文下文尾"
        assertEquals("上文" + token + "旁文下文尾", tracker.splice(body3, "上文旁文下文尾"))
        assertEquals(listOf(2), tracker.insertions)
        // Forward-delete at the insertion point eats the first beside char.
        val body4 = "上文" + token + "旁文下文尾"
        assertEquals("上文" + token + "文下文尾", tracker.splice(body4, "上文文下文尾"))
        assertEquals(listOf(2), tracker.insertions)
        // Selection spanning the picture replaced: token survives after the
        // replacement, above/beside text is one selection in the field.
        val body5 = "上文" + token + "文下文尾"
        assertEquals("上X" + token + "下文尾", tracker.splice(body5, "上X下文尾"))
        assertEquals(listOf(2), tracker.insertions)
    }

    @Test
    fun mergedFlowOffsetsRoundTripAcrossToken() {
        val token = "〔媒体:表格:0123456789ab〕"
        val tokens = listOf(token)
        val insertions = listOf(2)
        // Local (merged) -> body: before token, at insertion (before token),
        // first beside char (after token), end.
        assertEquals(0, WrapFlowMerge.bodyOffset(0, tokens, insertions, 0))
        assertEquals(2, WrapFlowMerge.bodyOffset(0, tokens, insertions, 2))
        assertEquals(2 + token.length + 1, WrapFlowMerge.bodyOffset(0, tokens, insertions, 3))
        assertEquals(6 + token.length, WrapFlowMerge.bodyOffset(0, tokens, insertions, 6))
        // Body -> local is the inverse outside the token; inside maps to insertion.
        assertEquals(2, WrapFlowMerge.localOffset(0, tokens, insertions, 2))
        assertEquals(2, WrapFlowMerge.localOffset(0, tokens, insertions, 2 + token.length))
        assertEquals(3, WrapFlowMerge.localOffset(0, tokens, insertions, 2 + token.length + 1))
        assertEquals(6, WrapFlowMerge.localOffset(0, tokens, insertions, 6 + token.length))
        // Two floats sharing one text segment: both insertions adjust.
        assertEquals(
            listOf(3, 6),
            WrapFlowMerge.adjustInsertions("甲乙丙丁戊", "甲新乙丙丁戊", listOf(2, 5)),
        )
        assertEquals(
            "甲乙T1丙丁T2戊",
            WrapFlowMerge.interleave("甲乙丙丁戊", listOf("T1", "T2"), listOf(2, 4)),
        )
    }

    @Test
    fun flowLinesFullAboveFloatNarrowBesideFullBelow() {
        // Float top at 300px (insertion line part-way down), bottom 600px.
        assertEquals(1000, MediaWrapLayout.flowLineWidth(1000, 550, 0f, 300f, 600f))
        assertEquals(1000, MediaWrapLayout.flowLineWidth(1000, 550, 299f, 300f, 600f))
        assertEquals(450, MediaWrapLayout.flowLineWidth(1000, 550, 300f, 300f, 600f))
        assertEquals(450, MediaWrapLayout.flowLineWidth(1000, 550, 599f, 300f, 600f))
        assertEquals(1000, MediaWrapLayout.flowLineWidth(1000, 550, 600f, 300f, 600f))
    }

    @Test
    fun everyWrapModeHasAFlowKindInTheOneFlow() {
        assertEquals(MediaWrapLayout.FlowKind.BESIDE, MediaWrapLayout.flowKind(MediaLayout(wrap = MediaWrap.SQUARE)))
        assertEquals(MediaWrapLayout.FlowKind.BESIDE, MediaWrapLayout.flowKind(MediaLayout(wrap = MediaWrap.TIGHT)))
        assertEquals(MediaWrapLayout.FlowKind.BLOCK, MediaWrapLayout.flowKind(MediaLayout(wrap = MediaWrap.TOP_BOTTOM)))
        assertEquals(MediaWrapLayout.FlowKind.BLOCK, MediaWrapLayout.flowKind(MediaLayout(wrap = MediaWrap.INLINE)))
        assertEquals(MediaWrapLayout.FlowKind.BEHIND, MediaWrapLayout.flowKind(MediaLayout(wrap = MediaWrap.BEHIND)))
        // Block/behind fractions follow the explicit size (resize reflows).
        assertEquals(0.5f, MediaWrapLayout.flowFraction(
            MediaLayout(align = MediaAlign.CENTER, widthPercent = 50, wrap = MediaWrap.TOP_BOTTOM)), 0f)
        assertEquals(1f, MediaWrapLayout.flowFraction(MediaLayout(wrap = MediaWrap.BEHIND)), 0f)
    }

    @Test
    fun deleteBackfillAnchoredAtCursorInRepeatedText() {
        // Jin's note repeats the same passage; a diff-only adjustment
        // attributes a beside-delete to an identical later passage.
        val token = "〔媒体:图片:0123456789ab〕"
        val passage = "嗯宝宝如果你介意"
        val merged = passage + passage + passage
        val ins = passage.length // picture after the first passage
        val tracker = WrapMergeTracker()
        tracker.sync(0, listOf(token), listOf(ins), merged, passage + token + passage + passage)
        // Delete one char BESIDE the picture (cursor right after it):
        // token stays, following text backfills beside immediately.
        val afterBesideDelete = merged.removeRange(ins, ins + 1)
        assertEquals(passage + token + passage.drop(1) + passage,
            tracker.splice(passage + token + passage + passage, afterBesideDelete, ins))
        assertEquals(listOf(ins), tracker.insertions)
        // Delete one char ABOVE the picture: token moves up with the text.
        val cur = afterBesideDelete
        val bodyCur = passage + token + passage.drop(1) + passage
        val afterAboveDelete = cur.removeRange(0, 1)
        assertEquals(passage.drop(1) + token + passage.drop(1) + passage,
            tracker.splice(bodyCur, afterAboveDelete, 0))
        assertEquals(listOf(ins - 1), tracker.insertions)
        // Delete BELOW (far after the picture): token unmoved.
        val cur2 = afterAboveDelete
        val body2 = passage.drop(1) + token + passage.drop(1) + passage
        val afterBelowDelete = cur2.dropLast(1)
        assertEquals(body2.dropLast(1), tracker.splice(body2, afterBelowDelete, afterBelowDelete.length))
        assertEquals(listOf(ins - 1), tracker.insertions)
        // Insert at the insertion point: joins the text above the picture
        // (established rule), token travels after the new char.
        val at = ins - 1
        val afterInsert = afterBelowDelete.substring(0, at) + "新" + afterBelowDelete.substring(at)
        assertEquals(passage.drop(1) + "新" + token + passage.drop(1) + passage.dropLast(1),
            tracker.splice(body2.dropLast(1), afterInsert, at + 1))
        assertEquals(listOf(at + 1), tracker.insertions)
    }
}
