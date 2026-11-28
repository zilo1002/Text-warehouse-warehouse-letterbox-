package com.zilo1002.cangxia.ui.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class EditorActionIconsTest {
    @Test
    fun editorActionsUseDistinctIconsInEitherEyeProtectionState() {
        val enabled = EditorActionIcons.all(eyeProtectionEnabled = true)
        val disabled = EditorActionIcons.all(eyeProtectionEnabled = false)
        assertEquals(enabled.size, enabled.distinct().size)
        assertEquals(disabled.size, disabled.distinct().size)
        assertEquals(false, EditorActionIcons.preview == EditorActionIcons.eyeProtection(true))
        assertEquals(false, EditorActionIcons.preview == EditorActionIcons.eyeProtection(false))
    }
}
