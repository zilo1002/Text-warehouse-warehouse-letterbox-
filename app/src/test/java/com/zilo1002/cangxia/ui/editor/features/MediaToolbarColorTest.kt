package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.ui.theme.CangxiaPalettes
import com.zilo1002.cangxia.ui.theme.contrastRatio
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.6.7: the floating media toolbar takes its colour from the interface palette and stays readable in every one. */
class MediaToolbarColorTest {
    @After fun reset() {
        CangxiaPalettes.select(CangxiaPalettes.options.first().key)
        CangxiaPalettes.downloadedGlobalThemes = emptySet()
    }

    @Test
    fun toolbarFollowsEveryPaletteWithReadableIcons() {
        // 2.5.2.8: downloadable global themes fall back to the first palette until downloaded,
        // so mark them downloaded first or they would all read as the first palette's colour.
        CangxiaPalettes.markGlobalThemesDownloaded(CangxiaPalettes.options.filter { it.requiresDownload }.map { it.key })
        val bars = CangxiaPalettes.options.map { palette ->
            CangxiaPalettes.select(palette.key)
            val ratio = contrastRatio(MediaToolbarOnColor, MediaToolbarColor)
            assertTrue("${palette.key}: icon contrast $ratio", ratio >= 4.5)
            MediaToolbarColor
        }
        // Switching palettes really recolours it (no fixed colour left over).
        assertNotEquals(bars.first(), bars[1])
        assertTrue(bars.toSet().size >= CangxiaPalettes.options.size - 1)
    }
}
