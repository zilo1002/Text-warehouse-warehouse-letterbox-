package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * 1.7.1: picture / video thumbnails on the outside of a letter in 网格, 卡片 and 动态 (the list already had them,
 * 瀑布流 has its cover). Same media as the 瀑布流 cover: photos, drawings and videos inserted into the letter, in
 * letter order, small drawn stickers excluded. 1.7.2: shown as one small square beside the text, the rest as "+N".
 */

private val ThumbKinds = setOf("photo", "drawing", "video")

/** Thumbnail media of a letter, in letter order (same rules as [waterfallCover]). */
internal fun letterThumbMedia(attachments: List<Attachment>): List<Attachment> =
    attachments
        .filter { it.kind in ThumbKinds && it.path.isNotBlank() && !(it.kind == "drawing" && it.extra == "sticker") }
        .sortedWith(compareBy<Attachment> { it.position }.thenBy { it.createdAt }.thenBy { it.id })

/** What a strip of at most [max] thumbnails shows: the thumbnails, and how many more there are ("+N", 0 = none). */
internal data class ThumbStrip(val shown: List<Attachment>, val more: Int)

internal fun thumbStrip(attachments: List<Attachment>, max: Int): ThumbStrip {
    val media = letterThumbMedia(attachments)
    val shown = media.take(max.coerceAtLeast(0))
    return ThumbStrip(shown, media.size - shown.size)
}

/** 1.7.2: one thumbnail on the right of the text; its size per view. */
internal val GridThumbSize = 44.dp
internal val CardsThumbSize = 72.dp
internal val FeedThumbSize = 64.dp

/**
 * 1.7.2: the letter's first picture / video as ONE small square to the right of the text, with "+N" on its corner
 * when there are more (1.7.1 put a full-width strip under the text, which took over the screen). Nothing when the
 * letter has no picture / video. Taps go to the card underneath.
 */
@Composable
internal fun LetterSideThumb(attachments: List<Attachment>, size: Dp, modifier: Modifier = Modifier) {
    val strip = remember(attachments) { thumbStrip(attachments, 1) }
    val first = strip.shown.firstOrNull() ?: return
    val small = size < 56.dp
    Box(modifier.size(size).clip(RoundedCornerShape(if (small) 6.dp else 10.dp)).background(CangxiaBorder.copy(alpha = .35f)).clearAndSetSemantics { }) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LetterThumbImage(first) }
        if (first.kind == "video") {
            Text(
                "▶", color = Color.White, fontSize = if (small) 9.sp else 12.sp,
                modifier = Modifier.align(Alignment.Center).background(Color(0x77000000), RoundedCornerShape(20.dp)).padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
        if (strip.more > 0) {
            Text(
                "+${strip.more}", color = Color.White, fontSize = if (small) 9.sp else 11.sp,
                modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp).background(Color(0x99000000), RoundedCornerShape(6.dp)).padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun LetterThumbImage(attachment: Attachment) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = WaterfallThumbCache.peek(attachment), attachment.path, attachment.kind) {
        if (value == null) value = withContext(Dispatchers.IO) { WaterfallThumbCache.load(context, attachment) }
    }
    bitmap?.let { Image(bitmap = it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        ?: Text(if (attachment.kind == "video") "▶" else "✎", color = CangxiaMuted, style = MaterialTheme.typography.labelSmall)
}
