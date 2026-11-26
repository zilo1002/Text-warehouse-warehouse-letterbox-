package com.zilo1002.cangxia.ui.editor.features

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceSignalTest {
    @Test fun silentCaptureIsNotAcceptedAsSavedVoice() {
        assertFalse(hasCapturedAudioSignal(listOf(0, 0, 0)))
        assertTrue(hasCapturedAudioSignal(listOf(0, 1, 0)))
    }
}
