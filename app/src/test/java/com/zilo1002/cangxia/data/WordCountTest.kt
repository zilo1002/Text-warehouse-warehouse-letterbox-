package com.zilo1002.cangxia.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** 2.2.7 字数: non-white-space characters of the body; media / divider tokens and the title do not count. */
class WordCountTest {
    @Test
    fun countsNonWhitespaceCharacters() {
        assertEquals(6, WordCount.count("花间一壶酒。"))
        assertEquals(12, WordCount.count("我爱 Kotlin 2026"))
        assertEquals(0, WordCount.count(" \n\t\u3000\u00A0"))
        assertEquals(1, WordCount.count("\uD83D\uDE0A"))
        assertEquals(2, WordCount.count("a\u200Db\uFE0F"))
        assertEquals(5, WordCount.count("こんにちは"))
        assertEquals(2, WordCount.count("안녕"))
    }

    @Test
    fun mediaAndDividerTokensAreNotText() {
        val body = "春眠\n" + InlineMediaAnchors.token("photo", "0123456789ab") + "\n不觉晓" + DividerToken("dashed", "9C4A2E").token()
        assertEquals(5, WordCount.ofBody(body))
        assertEquals(5, WordCount.of(Note(title = "很长的标题", body = body)))
    }

    @Test
    fun templateFieldLinesCount() {
        assertEquals(6, WordCount.ofBody("收信人：小明\n")) // 收信人 + ： + 小明
    }
}
