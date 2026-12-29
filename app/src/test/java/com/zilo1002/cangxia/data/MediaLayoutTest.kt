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
        assertEquals(0.65f, MediaWrapLayout.besideFraction(MediaLayout(align = MediaAlign.LEFT, widthPercent = 100, wrap = MediaWrap.TIGHT))!!, 0f)
        assertEquals(0.5f, MediaWrapLayout.besideFraction(MediaLayout(align = MediaAlign.CENTER, widthPercent = 50, wrap = MediaWrap.SQUARE))!!, 0f)
        assertEquals(0.35f, MediaWrapLayout.besideFraction(MediaLayout(align = MediaAlign.CENTER, widthPercent = 33, wrap = MediaWrap.TIGHT))!!, 0f)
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
    fun besideMeasureKeyChangesWithWrapAlignAndWidthOnly() {
        val base = MediaLayout(MediaAlign.RIGHT, 35, wrap = MediaWrap.SQUARE)
        val key = MediaWrapLayout.besideMeasureKey("a1", base)
        assertEquals(key, MediaWrapLayout.besideMeasureKey("a1", base.copy()))
        // Mode / side / width switches must drop the recorded height and the
        // frozen split (fresh key), so the beside text re-cuts to the new picture.
        assertFalse(key == MediaWrapLayout.besideMeasureKey("a1", base.copy(wrap = MediaWrap.TIGHT)))
        assertFalse(key == MediaWrapLayout.besideMeasureKey("a1", base.copy(align = MediaAlign.LEFT)))
        assertFalse(key == MediaWrapLayout.besideMeasureKey("a1", base.copy(widthPercent = 45)))
        assertFalse(key == MediaWrapLayout.besideMeasureKey("a2", base))
        // Caption/corner changes do not affect the beside measurement.
        assertEquals(key, MediaWrapLayout.besideMeasureKey("a1", base.copy(caption = "x", rounded = false)))
    }
}
