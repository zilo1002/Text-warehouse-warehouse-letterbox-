package com.zilo1002.cangxia.ui.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EnvelopeColorSamplerTest {
    @Test
    fun selectsMostCommonQuantizedCoverColor() {
        val blue = 0xFF3366CC.toInt()
        val red = 0xFFCC3333.toInt()
        assertEquals("#3B6ED4", dominantEnvelopeHex(intArrayOf(blue, blue, blue, red)))
    }

    @Test
    fun envelopeUsesExactSelectedPaperColorForEveryBackgroundPreset() {
        assertEquals("#FBFAF6", envelopeTintForBackground("paper"))
        assertEquals("#F7ECD4", envelopeTintForBackground("cream"))
        assertEquals("#26324A", envelopeTintForBackground("navy"))
        assertEquals("#FFFFFF", envelopeTintForBackground("unknown"))
    }


    @Test
    fun transparentPixelsDoNotSetEnvelopeColor() {
        assertEquals("#3B6ED4", dominantEnvelopeHex(intArrayOf(0x003366CC, 0xFF3366CC.toInt())))
        assertNull(dominantEnvelopeHex(intArrayOf(0x003366CC)))
    }
}
