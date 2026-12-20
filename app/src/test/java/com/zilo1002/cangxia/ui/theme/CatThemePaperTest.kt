package com.zilo1002.cangxia.ui.theme

import com.zilo1002.cangxia.ui.editor.features.catThemePaperColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatThemePaperTest {
    private fun palette(key: String) = CangxiaPalettes.options.first { it.key == key }

    @Test
    fun catThemesFollowTheDefaultPaper() {
        val day = palette("cat_day")
        val night = palette("cat_night")
        assertEquals(day.background to day.ink, catThemePaperColors("paper", day, panel = false))
        assertEquals(night.paper to night.ink, catThemePaperColors("paper", night, panel = true))
        assertEquals(day.background to day.ink, catThemePaperColors("", day, panel = false))
    }

    @Test
    fun otherPapersAndThemesKeepTheirOwnColours() {
        val day = palette("cat_day")
        assertNull(catThemePaperColors("lined", day, panel = false))
        assertNull(catThemePaperColors("kraft", day, panel = true))
        assertNull(catThemePaperColors("custom:112233", day, panel = false))
        assertNull(catThemePaperColors("paper", palette("warm"), panel = false))
        assertNull(catThemePaperColors("paper", palette("kraft"), panel = true))
    }
}
