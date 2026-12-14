package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Test

class StickerDropMissingTest {
    @Test fun missingDrawnPicturesAreLeftOut() {
        val raw = StickerLayer.encode(listOf(
            PlacedSticker("1", PlacedSticker.KIND_DRAWN, "a.png", .1f, 10f, 80f, 80f),
            PlacedSticker("2", PlacedSticker.KIND_DRAWN, "b.png", .2f, 20f, 80f, 80f),
            PlacedSticker("3", PlacedSticker.KIND_EMOJI, "🐱", .3f, 30f, 80f, 80f),
        ))
        val out = StickerLayer.parse(StickerLayer.renameDrawnOrDrop(raw) { if (it == "a.png") "restore_a.png" else null })
        assertEquals(listOf("restore_a.png", "🐱"), out.map { it.value })
    }
}
