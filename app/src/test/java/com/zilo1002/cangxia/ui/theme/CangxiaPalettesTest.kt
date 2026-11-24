package com.zilo1002.cangxia.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CangxiaPalettesTest {
    @Test
    fun exposesWarmSilverAndDarkInterfacePalettes() {
        assertEquals(listOf("warm", "silver", "night"), CangxiaPalettes.options.map { it.key })
        assertTrue(CangxiaPalettes.options.last().isDark)
    }

    @Test
    fun selectionChangesPaletteAndUnknownKeyFallsBackSafely() {
        try {
            CangxiaPalettes.select("silver")
            assertEquals("silver", CangxiaPalettes.current.key)
            CangxiaPalettes.select("night")
            assertEquals("night", CangxiaPalettes.current.key)
            CangxiaPalettes.select("missing")
            assertEquals("warm", CangxiaPalettes.current.key)
        } finally {
            CangxiaPalettes.select("warm")
        }
    }
}
