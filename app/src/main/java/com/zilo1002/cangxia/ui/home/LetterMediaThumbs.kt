package com.zilo1002.cangxia.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
 * letter order, small drawn stickers excluded. A strip shows the first few; the rest are counted as "+N".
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

/** Grid cards keep their fixed height: up to 3 small thumbnails. */
internal const val GRID_THUMBS = 3
internal val GridThumbSize = 34.dp
/** 卡片: up to 4. */
internal const val CARDS_THUMBS = 4
internal val CardsThumbSize = 76.dp
/** 动态: up to 3, like a social post. */
internal const val FEED_THUMBS = 3
internal val FeedThumbSize = 92.dp

/** A row of thumbnails, or nothing when the letter has no picture / video. Taps go to the card underneath. */
@Composable
internal fun LetterThumbStrip(attachments: List<Attachment>, max: Int, size: Dp, moreColor: Color, modifier: Modifier = Modifier) {
    val strip = remember(attachments, max) { thumbStrip(attachments, max) }
    if (strip.shown.isEmpty()) return
    val corner = RoundedCornerShape(if (size < 48.dp) 6.dp else 10.dp)
    Row(modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        strip.shown.forEach { attachment ->
            Box(Modifier.size(size).clip(corner).background(CangxiaBorder.copy(alpha = .35f)), contentAlignment = Alignment.Center) {
                LetterThumbImage(attachment)
                if (attachment.kind == "video") {
                    Text(
                        "▶", color = Color.White, fontSize = if (size < 48.dp) 9.sp else 13.sp,
                        modifier = Modifier.background(Color(0x77000000), RoundedCornerShape(20.dp)).padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
        if (strip.more > 0) Text("+${strip.more}", style = MaterialTheme.typography.labelMedium, color = moreColor)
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
