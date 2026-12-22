package com.zilo1002.cangxia.ui.home

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.zilo1002.cangxia.data.InlineMediaAnchors
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.UserTheme
import com.zilo1002.cangxia.ui.theme.UserThemeConfig
import com.zilo1002.cangxia.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSearchTest {
    private val notes = listOf(
        Note(id = 1, title = "周末旅行", body = "去海边看日出，拍了很多照片", tags = "旅行,海", createdAt = 3),
        Note(id = 2, title = "读书笔记", body = "Kotlin coroutines are FUN", tags = "读书", createdAt = 2),
        Note(id = 3, title = "", body = "普通的一天", tags = "", createdAt = 1),
    )


    @Test
    fun homeTagLabelsUseThemeInkAndAccessibleSelectedPillColors() {
        val darkPhotoTheme = UserTheme.palette(
            UserThemeConfig(base = "warm", textColor = Color.White.toArgb(), accent = 0xFF805333.toInt(), outlineEnabled = true)
        )
        val darkBackdrop = listOf(Color(0xFF565B60), Color(0xFF484D52))
        assertEquals(Color.White, homeTagFilterLabelColor(darkPhotoTheme, selected = false))
        assertEquals(darkPhotoTheme.ink, homeTagFilterLabelColor(darkPhotoTheme, selected = false))
        val darkSelectedInk = homeTagFilterLabelColor(darkPhotoTheme, selected = true)
        assertTrue(contrastRatio(darkSelectedInk, darkPhotoTheme.accent) >= 4.5f)
        assertEquals(Color.White, darkSelectedInk)
        assertEquals(null, homeTagFilterOutlineColor(darkPhotoTheme, false, darkBackdrop))

        val lightTheme = UserTheme.palette(UserThemeConfig(base = "matcha", outlineEnabled = true))
        val lightBackdrop = listOf(lightTheme.background, lightTheme.paper)
        assertEquals(lightTheme.ink, homeTagFilterLabelColor(lightTheme, selected = false))
        val expectedLightSelected = lightTheme.card.onAccent ?: if (lightTheme.isDark) com.zilo1002.cangxia.ui.theme.CangxiaDarkOnAccent else Color.White
        assertEquals(expectedLightSelected, homeTagFilterLabelColor(lightTheme, selected = true))
        assertTrue(contrastRatio(homeTagFilterLabelColor(lightTheme, true), lightTheme.accent) >= 4.5f)
        assertEquals(null, homeTagFilterOutlineColor(lightTheme, false, lightBackdrop))
    }

    @Test
    fun homeTagOutlinesOnlyWhenEnabledAndActuallyNeeded() {
        val base = CangxiaPalettes.options.first { it.key == "warm" }
        val customOutline = Color(0xFF00AA88)
        val ink = Color.White
        val poorGround = listOf(Color(0xFFF8F8F8))
        val goodGround = listOf(Color(0xFF252525))
        val enabled = base.copy(ink = ink, themeTextColor = ink, outlineEnabled = true, outlineColor = customOutline)
        val disabled = enabled.copy(outlineEnabled = false)
        assertEquals(customOutline, homeTagFilterOutlineColor(enabled, false, poorGround))
        assertEquals(null, homeTagFilterOutlineColor(disabled, false, poorGround))
        assertEquals(null, homeTagFilterOutlineColor(enabled, false, goodGround))
    }

    @Test
    fun termsSplitOnWhitespaceAndDropBlanks() {
        assertEquals(listOf("海边", "日出"), searchTerms("  海边   日出 "))
        assertTrue(searchTerms("   ").isEmpty())
    }

    @Test
    fun matchesTitleBodyAndTagsCaseInsensitively() {
        assertEquals(listOf(2L), filterHomeNotes(notes, "kotlin", null, false).map { it.id })
        assertEquals(listOf(1L), filterHomeNotes(notes, "旅行", null, false).map { it.id })
        assertEquals(listOf(1L), filterHomeNotes(notes, "海", null, false).map { it.id })
    }

    @Test
    fun everyKeywordMustMatch() {
        assertEquals(listOf(1L), filterHomeNotes(notes, "海边 照片", null, false).map { it.id })
        assertTrue(filterHomeNotes(notes, "海边 Kotlin", null, false).isEmpty())
    }

    @Test
    fun blankQueryKeepsOrderAndTagFilter() {
        assertEquals(listOf(1L, 2L, 3L), filterHomeNotes(notes, "", null, false).map { it.id })
        assertEquals(listOf(3L, 2L, 1L), filterHomeNotes(notes, "", null, true).map { it.id })
        assertEquals(listOf(2L), filterHomeNotes(notes, "", "读书", false).map { it.id })
    }

    @Test
    fun matchRangesAreMergedAndCaseInsensitive() {
        assertEquals(listOf(0..1, 9..10), searchMatchRanges("Funny or fun", listOf("fu")))
        assertEquals(listOf(0..4), searchMatchRanges("abcde", listOf("abc", "cde")))
        assertTrue(searchMatchRanges("abc", listOf("x")).isEmpty())
    }

    @Test
    fun snippetCentresOnFirstMatch() {
        val text = "开头".repeat(40) + "关键字在这里" + "结尾".repeat(80)
        val snippet = searchSnippet(text, listOf("关键字"))
        assertTrue(snippet.startsWith("…"))
        assertTrue(snippet.endsWith("…"))
        assertTrue("关键字" in snippet)
        assertTrue(snippet.indexOf("关键字") <= 26)
    }

    @Test
    fun snippetCollapsesLineBreaks() {
        assertEquals("第一行 第二行 关键", searchSnippet("第一行\n\n第二行\n关键", listOf("关键")))
    }

    @Test
    fun searchableBodyHidesMediaTokens() {
        val body = "前" + InlineMediaAnchors.token("photo", "abcdef123456") + "后"
        assertFalse("媒体" in searchableBody(body))
        assertEquals("前 后", searchableBody(body))
    }

    @Test
    fun highlightMarksEachMatch() {
        val styled = highlightSearchMatches("海边和海", listOf("海"), SpanStyle())
        assertEquals("海边和海", styled.text)
        assertEquals(2, styled.spanStyles.size)
        assertEquals(0, styled.spanStyles[0].start)
        assertEquals(3, styled.spanStyles[1].start)
    }

    @Test
    fun pinnedLettersComeFirstInBothSortOrders() {
        val pinned = notes.map { if (it.id == 3L) it.copy(pinnedAt = 100) else if (it.id == 2L) it.copy(pinnedAt = 50) else it }
        assertEquals(listOf(3L, 2L, 1L), filterHomeNotes(pinned, "", null, false).map { it.id })
        assertEquals(listOf(3L, 2L, 1L), filterHomeNotes(pinned, "", null, true).map { it.id })
        val one = notes.map { if (it.id == 2L) it.copy(pinnedAt = 7) else it }
        assertEquals(listOf(2L, 1L, 3L), filterHomeNotes(one, "", null, false).map { it.id })
        assertEquals(listOf(2L, 3L, 1L), filterHomeNotes(one, "", null, true).map { it.id })
    }

    @Test
    fun dividerTokensBecomeLineBreaksInPlainBody() {
        val body = "上面${com.zilo1002.cangxia.data.DividerToken("dotted", "D4A017").token()}下面"
        assertEquals("上面\n下面", searchableBody(body))
        assertEquals("上面\n下面", previewBody(body))
        assertFalse(searchableBody(body).contains("分割线"))
    }
}
