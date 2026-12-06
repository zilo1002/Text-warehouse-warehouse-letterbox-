package com.zilo1002.cangxia.ui.preview

import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.InlineMediaAnchors

/** Ordered, truthful content blocks for the preview image shared by the user. */
sealed class ShareCardBlock {
    /** [start]: where the text starts in the body (2.0.0: its formatting is looked up by body offset). */
    data class Text(val value: String, val start: Int = 0) : ShareCardBlock()
    data class Media(val attachment: Attachment) : ShareCardBlock()
    data class MissingMedia(val anchorId: String) : ShareCardBlock()
}

/**
 * Resolves media at its body anchor, then appends legacy/unanchored attachments in their
 * stored order. Missing anchored files remain visible as a fallback block rather than
 * silently disappearing or leaking the internal token into the card.
 */
fun buildShareCardBlocks(body: String, attachments: List<Attachment>): List<ShareCardBlock> {
    val byAnchor = linkedMapOf<String, Attachment>()
    attachments.forEach { attachment ->
        InlineMediaAnchors.anchorIdFromExtra(attachment.extra)?.let { anchor ->
            if (anchor !in byAnchor) byAnchor[anchor] = attachment
        }
    }
    val result = mutableListOf<ShareCardBlock>()
    val renderedIds = mutableSetOf<Long>()
    for (segment in InlineMediaAnchors.parse(body)) {
        if (segment.anchorId != null) {
            val attachment = byAnchor[segment.anchorId]
            if (attachment == null) result += ShareCardBlock.MissingMedia(segment.anchorId)
            else {
                result += ShareCardBlock.Media(attachment)
                renderedIds += attachment.id
            }
        } else if (!segment.text.isNullOrEmpty()) {
            result += ShareCardBlock.Text(segment.text, segment.start)
        }
    }
    attachments.filter { it.id !in renderedIds }.forEach { result += ShareCardBlock.Media(it) }
    return result
}
