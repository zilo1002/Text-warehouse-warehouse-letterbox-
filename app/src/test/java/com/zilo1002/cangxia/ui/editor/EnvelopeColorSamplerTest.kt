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
        assertEquals("#FBFAF6", envelopeTintForBackground("unknown"))
        assertEquals("#336699", envelopeTintForBackground("custom:#336699"))
    }

    @Test
    fun stackEnvelopeColourComesFromTheNoteInsideNotAPickedEnvelopeColour() {
        val sampled = mutableListOf<String>()
        val sampler: (String) -> String? = { path -> sampled += path; "#ABCDEF" }
        assertEquals("#F7ECD4", stackEnvelopeColorHex("cream", "", sampler))
        assertEquals("#336699", stackEnvelopeColorHex("custom:#336699", "bg.jpg", sampler))
        assertEquals(emptyList<String>(), sampled)
        assertEquals("#ABCDEF", stackEnvelopeColorHex("photo", "bg.jpg", sampler))
        assertEquals(listOf("bg.jpg"), sampled)
        // A missing or unreadable photo falls back to the default paper colour.
        assertEquals("#FBFAF6", stackEnvelopeColorHex("photo", "", sampler))
        assertEquals("#FBFAF6", stackEnvelopeColorHex("photo", "gone.jpg") { null })
    }


    @Test
    fun transparentPixelsDoNotSetEnvelopeColor() {
        assertEquals("#3B6ED4", dominantEnvelopeHex(intArrayOf(0x003366CC, 0xFF3366CC.toInt())))
        assertNull(dominantEnvelopeHex(intArrayOf(0x003366CC)))
    }
}
