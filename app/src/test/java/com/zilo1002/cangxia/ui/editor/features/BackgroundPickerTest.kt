package com.zilo1002.cangxia.ui.editor.features

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundPickerTest {
    @Test
    fun prdPaperStylesAreSelectable() {
        val keys = BackgroundOptions.map { it.key }
        assertTrue(keys.containsAll(listOf("blackgold", "silver", "vintagePaper", "code", "plantBorder")))
    }

    @Test
    fun plantBorderPaperIsLightEnoughForDarkText() {
        assertEquals(Color(0xFFF4F7EE), backgroundColors("plantBorder").first)
        assertEquals(Color(0xFF1F1E1D), backgroundColors("plantBorder").second)
    }

    @Test
    fun darkPaperStylesUseReadableAccentInk() {
        assertEquals(Color(0xFFE3C980), backgroundColors("blackgold").second)
        assertEquals(Color(0xFFB5E6C8), backgroundColors("code").second)
    }

    @Test
    fun arbitraryBackgroundHexUsesItsExactColorAndReadableInk() {
        val (surface, ink) = backgroundColors("custom:#19A78B")
        assertEquals(Color(0xFF19A78B), surface)
        assertEquals(Color(0xFF1F1E1D), ink)
        val (_, lightInk) = backgroundColors("custom:#17304A")
        assertEquals(Color(0xFFFFFCF5), lightInk)
    }

    @Test
    fun silverPaperUsesDarkInk() {
        assertEquals(Color(0xFFE2E4E6), backgroundColors("silver").first)
        assertEquals(Color(0xFF1F1E1D), backgroundColors("silver").second)
    }

    @Test
    fun everyPaperIsInExactlyOneGroup() {
        val keys = BackgroundOptions.map { it.key }
        val grouped = PaperGroups.flatMap { it.keys }
        assertEquals(keys.toSet(), grouped.toSet())
        assertEquals(grouped.size, grouped.toSet().size)
        assertEquals(PaperGroups.size, PaperGroups.map { it.titleRes }.toSet().size)
        // Texture / colour papers come two by two.
        assertTrue(PaperGroups.filter { !it.layoutPapers }.all { it.keys.size == 2 && it.keys[0] != it.keys[1] })
    }

    @Test
    fun layoutPapersHaveTheirOwnFixedGroupFirst() {
        // 2.2.6 版面适配纸: the ruled / grid papers, and only they, in one group at the top.
        assertTrue(PaperGroups.first().layoutPapers)
        assertEquals(1, PaperGroups.count { it.layoutPapers })
        val ruled = BackgroundOptions.map { it.key }.filter { com.zilo1002.cangxia.data.PaperWriting.of(it).ruled }.toSet()
        assertEquals(ruled, LayoutPaperGroup.keys.toSet())
        assertTrue(LayoutPaperGroup.keys.containsAll(listOf("lined", "narrowLined", "dottedPaper", "kraft")))
    }

    @Test
    fun paperSizesIncludeOriginalAndShowTheirProportions() {
        assertTrue(FoldPaperSizes.any { it.key == ORIGINAL_PAPER_SIZE })
        assertEquals(297f / 210f, paperSizeRatio("a4"), 1e-4f)
        assertEquals(1f, paperSizeRatio("square"), 0f)
        assertTrue(paperSizeRatio("legal") > paperSizeRatio("letter"))
        assertEquals(1f, foldPaperWidthFraction(ORIGINAL_PAPER_SIZE), 0f)
        // 2.2.7: 原版输出 is no longer a PDF paper; letters on it export on the default A4.
        assertEquals(com.zilo1002.cangxia.ui.preview.PdfPaper.A4, com.zilo1002.cangxia.ui.preview.PdfPaper.fromFoldSize(ORIGINAL_PAPER_SIZE))
        assertFalse(com.zilo1002.cangxia.ui.preview.PdfPaper.ORIGINAL in com.zilo1002.cangxia.ui.preview.PdfPaper.choices)
        assertEquals(com.zilo1002.cangxia.ui.preview.PdfPaper.A5, com.zilo1002.cangxia.ui.preview.PdfPaper.fromFoldSize("a5"))
        assertEquals(com.zilo1002.cangxia.ui.preview.PdfPaper.A4, com.zilo1002.cangxia.ui.preview.PdfPaper.fromFoldSize("square"))
    }

    @Test
    fun newPapersAreAddedAndOldIdsKept() {
        val keys = BackgroundOptions.map { it.key }
        assertTrue(keys.containsAll(listOf("narrowLined", "newsprint", "coldPress", "washi", "matte", "xuan", "parchment")))
        assertTrue(keys.containsAll(listOf("paper", "lined", "dottedPaper", "kraft", "watercolor", "marble", "blueprint", "starry", "floralPaper", "plantBorder")))
        // 2.2.9: 方格纸 and 田字格纸 were removed.
        assertFalse(keys.contains("gridPaper") || keys.contains("tianzige"))
        assertEquals(keys.size, keys.toSet().size)
        for (key in listOf("narrowLined", "newsprint", "coldPress", "washi", "matte", "xuan", "parchment")) {
            assertEquals(key, Color(0xFF1F1E1D), backgroundColors(key).second)
            assertTrue(key, com.zilo1002.cangxia.ui.paper.PaperArt.hasArt(key))
        }
    }
}
