package com.zilo1002.cangxia.ui.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EnvelopeOpeningVisibilityTest {
    @Test fun envelopeStagesHidePaperAndOnlyFullOpenShowsPage() {
        assertFalse(envelopeOpeningStageShowsPage(0))
        assertFalse(envelopeOpeningStageShowsPage(1))
        assertTrue(envelopeOpeningStageShowsPage(2))
    }
}
