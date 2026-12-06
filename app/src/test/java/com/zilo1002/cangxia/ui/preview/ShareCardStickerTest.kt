package com.zilo1002.cangxia.ui.preview

import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.data.PlacedSticker
import com.zilo1002.cangxia.data.StickerLayer
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 2.0.3: the 分享卡片 draws the 贴纸层, also stickers placed well below a short letter's last line. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareCardStickerTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun pixels(note: Note): Triple<Int, Int, IntArray> {
        val file = renderNoteCardImage(context, note, emptyList())
        val bmp = BitmapFactory.decodeFile(file.path)
        val px = IntArray(bmp.width * bmp.height)
        bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        return Triple(bmp.width, bmp.height, px)
    }

    @Test fun stickersAreDrawnOnTheCard() {
        val plain = Note(id = 7, title = "", body = "短短一行", createdAt = 1_700_000_000_000)
        for (y in listOf(20f, 300f, 900f)) {
            fun with(value: String) = plain.copy(
                stickers = StickerLayer.encode(listOf(PlacedSticker("s0", PlacedSticker.KIND_ART, value, .5f, y, 140f, 140f))),
            )
            // Same card size either way; only the real picture can be drawn.
            val (w0, h0, a) = pixels(with("cat/missing"))
            val (w1, h1, b) = pixels(with("cat/00"))
            assertTrue(w0 == w1 && h0 == h1)
            var differing = 0
            for (i in a.indices) {
                val p = a[i]; val q = b[i]
                if (kotlin.math.abs((p shr 16 and 255) - (q shr 16 and 255)) + kotlin.math.abs((p shr 8 and 255) - (q shr 8 and 255)) + kotlin.math.abs((p and 255) - (q and 255)) > 40) differing++
            }
            assertTrue("sticker at y=$y not drawn ($differing px differ, card $w1 x $h1)", differing > 2000)
        }
    }
}
