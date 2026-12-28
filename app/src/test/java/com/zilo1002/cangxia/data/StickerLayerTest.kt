package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StickerLayerTest {
    @Test
    fun encodeParseRoundTrip() {
        val list = listOf(
            PlacedSticker("a", PlacedSticker.KIND_ART, "cat/03", .42f, 180.5f, 96f, 120f, 30f, flip = true),
            PlacedSticker("b", PlacedSticker.KIND_EMOJI, "🐱", .1f, 12f, 72f, 72f, -45f),
        )
        val back = StickerLayer.parse(StickerLayer.encode(list))
        assertEquals(2, back.size)
        assertEquals("cat/03", back[0].value)
        assertEquals(.42f, back[0].x, .001f)
        assertEquals(180.5f, back[0].y, .001f)
        assertEquals(120f, back[0].h, .001f)
        assertTrue(back[0].flip)
        assertEquals("🐱", back[1].value)
        assertTrue(back[1].isEmoji)
        assertEquals(-45f, back[1].rotation, .001f)
        assertFalse(back[1].flip)
    }

    @Test
    fun damagedLinesAreSkippedAndValuesClamped() {
        val raw = "art|sky/00|0.5|10|5000|1|720|0\nnonsense\nemoji||0.5|1|1|1|0|0\nart|cat/00|x|1|1|1|0|0"
        val back = StickerLayer.parse(raw)
        assertEquals(1, back.size)
        assertEquals(PlacedSticker.MAX_SIDE, back[0].w, .001f)
        assertEquals(PlacedSticker.MIN_SIDE, back[0].h, .001f)
        assertEquals(0f, back[0].rotation, .001f)
        assertTrue(StickerLayer.parse("").isEmpty())
        assertTrue(StickerLayer.parse(null).isEmpty())
    }

    @Test
    fun doodleOverlayRoundTripsAndOldRowsStillRead() {
        // Old 8-field row: no doodle, encodes back byte for byte.
        val old = "emoji|🐱|0.5|100|72|72|0|0"
        val parsedOld = StickerLayer.parse(old)
        assertNull(parsedOld[0].doodle)
        assertEquals(old, StickerLayer.encode(parsedOld))
        // 9th field carries the doodle file; drawnFiles / rename cover it.
        val raw = "art|cat/03|0.5|100|96|96|0|1|doodle_1.png\ndrawn|drawing_sticker_2.png|0.2|50|80|80|0|0|doodle_3.png"
        val list = StickerLayer.parse(raw)
        assertEquals("doodle_1.png", list[0].doodle)
        assertEquals(raw, StickerLayer.encode(list))
        assertEquals(listOf("doodle_1.png", "drawing_sticker_2.png", "doodle_3.png"), StickerLayer.drawnFiles(raw))
        val renamed = StickerLayer.renameDrawn(raw) { "new_$it" }
        assertTrue(renamed.contains("|new_doodle_1.png"))
        assertTrue(renamed.contains("drawn|new_drawing_sticker_2.png"))
        // Missing doodle file: doodle dropped, sticker kept. Missing drawn picture: sticker dropped.
        val dropped = StickerLayer.parse(StickerLayer.renameDrawnOrDrop(raw) { if (it.startsWith("doodle")) null else it })
        assertEquals(2, dropped.size)
        assertNull(dropped[0].doodle)
        assertEquals(1, StickerLayer.parse(StickerLayer.renameDrawnOrDrop(raw) { if (it.startsWith("drawing")) null else it }).size)
        // A doodle that is not a plain file name is ignored, never a path escape.
        assertNull(StickerLayer.parse("emoji|🐱|0.5|100|72|72|0|0|../secret.png")[0].doodle)
    }

    @Test
    fun newIdIsUnique() {
        val list = StickerLayer.parse("emoji|🌙|0.5|1|50|50|0|0\nemoji|⭐|0.5|1|50|50|0|0")
        val id = StickerLayer.newId(list)
        assertTrue(list.none { it.id == id })
    }

    @Test
    fun historyUndoRedo() {
        val h = EditHistory<String>(same = { a, b -> a == b })
        h.reset("a")
        assertFalse(h.canUndo)
        h.record("ab")
        h.record("abc")
        assertTrue(h.canUndo)
        assertEquals("ab", h.undo("abc"))
        assertEquals("a", h.undo("ab"))
        assertNull(h.undo("a"))
        assertEquals("ab", h.redo("a"))
        // A new change after undo drops the redo branch.
        assertNull(h.redo("abX"))
        assertFalse(h.canRedo)
        // A change typed just before 上一步 is kept as its own step.
        assertEquals("abX", h.undo("abXY"))
        assertEquals("abXY", h.redo("abX"))
    }

    @Test
    fun historyIsBounded() {
        val h = EditHistory<Int>(limit = 3, same = { a, b -> a == b })
        h.reset(0)
        for (i in 1..10) h.record(i)
        var steps = 0
        var live = 10
        while (true) { live = h.undo(live) ?: break; steps++ }
        assertEquals(3, steps)
    }
}
