package com.zilo1002.cangxia.ui.editor.features

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FoldPanelTest {
    @Test fun exposesDistinctStandardSheetSizes() {
        assertEquals(listOf("a3", "a4", "a5", "letter", "legal", "square", "long", "original"), FoldPaperSizes.map { it.key })
        assertTrue(FoldPaperSizes.take(5).all { it.dimensions.contains("mm") })
    }

    @Test fun newLettersDefaultToOriginalPaper() {
        // 纸张默认就是原版输出; existing notes keep their own size.
        assertEquals(ORIGINAL_PAPER_SIZE, DEFAULT_PAPER_SIZE)
        assertTrue(FoldPaperSizes.any { it.key == DEFAULT_PAPER_SIZE })
    }

    @Test fun insertingMediaDoesNotChangePaperOrTextWidth() {
        // Reader plain text spans the full paper width (0 inset), so the wrap
        // flow a picture joins must keep that exact width on every paper size.
        val screenPx = 1080
        for (size in FoldPaperSizes.map { it.key }) {
            val paperPx = (screenPx * foldPaperWidthFraction(size)).toInt()
            assertEquals(paperPx, wrapFlowContentWidthPx(paperPx, 0f))
        }
        // Editor plain field inset is 16dp a side; the flow matches it.
        assertEquals(1080 - 96, wrapFlowContentWidthPx(1080, 48f))
    }

    @Test fun sizesChangeTheRenderedFoldedSheet() {
        assertTrue(foldPaperHeightDp("a5") < foldPaperHeightDp("a4"))
        assertTrue(foldPaperWidthFraction("a5") < foldPaperWidthFraction("a4"))
        assertEquals(foldPaperHeightDp("a4"), foldPaperHeightDp("unknown"))
    }

    @Test fun creasesSitBetweenEqualPanels() {
        assertEquals(emptyList<Float>(), creaseFractions(1))
        assertEquals(listOf(.5f), creaseFractions(2))
        assertEquals(listOf(1f / 3, 2f / 3), creaseFractions(3))
        assertEquals(emptyList<Float>(), creaseFractions(0))
    }

    @Test fun creasesAreStrongerShadowsOnDarkPaperAndBrighterHighlightsOnLightPaper() {
        val light = creaseStyle(.95f)
        val dark = creaseStyle(.03f)
        assertTrue(dark.shadow > light.shadow)
        assertTrue(light.highlight > dark.highlight)
        assertTrue(dark.panelShade > light.panelShade)
        // Subtle on any paper: never a hard line.
        listOf(light, dark, creaseStyle(-1f), creaseStyle(2f)).forEach {
            assertTrue(it.shadow in .05f..0.35f); assertTrue(it.highlight in .05f..0.45f); assertTrue(it.panelShade < .1f)
        }
    }

    @Test fun foldIsExplainedAndNoLongerADashedLine() {
        val src = java.io.File("src/main/java/com/zilo1002/cangxia/ui/editor/features/FoldPanel.kt").readText()
        assertTrue(src.contains("R.string.fold_only_stack_hint"))
        assertTrue(!src.contains("dashPathEffect"))
        val page = java.io.File("src/main/assets/letter_stack/index.html").readText()
        assertTrue(page.contains("function drawCreases("))
        assertTrue(page.contains(".creases .crease"))
    }
}
