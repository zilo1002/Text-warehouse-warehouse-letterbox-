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
    fun changingTheLayoutReplacesTheOldOne() {
        val first = MediaLayout.withLayout("|anchor=0123456789ab", MediaLayout(MediaAlign.LEFT, 50, caption = "一"))
        val second = MediaLayout.withLayout(first, MediaLayout(MediaAlign.RIGHT, 33, frame = MediaFrame.POLAROID))
        assertEquals(1, Regex("\\|lay=").findAll(second).count())
        assertNull(Regex("\\|cap=").find(second))
        assertEquals(MediaAlign.RIGHT, MediaLayout.parse(second).align)
        assertEquals("|anchor=0123456789ab", MediaLayout.strip(second))
    }
}
