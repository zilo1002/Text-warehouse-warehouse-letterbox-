package com.zilo1002.cangxia.ui.preview

import com.zilo1002.cangxia.data.Attachment
import com.zilo1002.cangxia.data.InlineMediaAnchors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCardContentTest {
    private fun attachment(id: Long, kind: String, extra: String = "", position: Int = 0) =
        Attachment(id = id, noteId = 1, kind = kind, path = "media-$id", extra = extra, position = position)

    @Test
    fun anchoredMediaFollowsBodyOrderAndLegacyAttachmentsAppendInStoredOrder() {
        val photo = attachment(1, "photo", "|anchor=abc123def456", 0)
        val voice = attachment(2, "voice", "12|anchor=123456abcdef", 1)
        val oldPhoto = attachment(3, "photo", "", 2)
        val body = "先${InlineMediaAnchors.token("voice", "123456abcdef")}再${InlineMediaAnchors.token("photo", "abc123def456")}后"

        val blocks = buildShareCardBlocks(body, listOf(photo, voice, oldPhoto))

        assertEquals(listOf("先", "voice:2", "再", "photo:1", "后", "photo:3"), blocks.map {
            when (it) {
                is ShareCardBlock.Text -> it.value
                is ShareCardBlock.Media -> "${it.attachment.kind}:${it.attachment.id}"
                is ShareCardBlock.MissingMedia -> "missing:${it.anchorId}"
            }
        })
    }

    @Test
    fun missingAnchorProducesVisibleFallbackAndDoesNotConsumeOtherAttachment() {
        val unanchored = attachment(4, "drawing")
        val body = "文字${InlineMediaAnchors.token("photo", "abc123def456")}结束"

        val blocks = buildShareCardBlocks(body, listOf(unanchored))

        assertTrue(blocks[1] is ShareCardBlock.MissingMedia)
        assertEquals("文字", (blocks[0] as ShareCardBlock.Text).value)
        assertEquals("结束", (blocks[2] as ShareCardBlock.Text).value)
        assertEquals(unanchored, (blocks[3] as ShareCardBlock.Media).attachment)
    }

    @Test
    fun legacyBodyKeepsAttachmentOrderWithoutInternalAnchorTokens() {
        val first = attachment(7, "video", position = 0)
        val second = attachment(8, "voice", position = 1)
        val blocks = buildShareCardBlocks("旧记录正文", listOf(first, second))

        assertEquals("旧记录正文", (blocks.first() as ShareCardBlock.Text).value)
        assertEquals(listOf(first, second), blocks.drop(1).map { (it as ShareCardBlock.Media).attachment })
    }
}
