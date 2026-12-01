package com.zilo1002.cangxia.data

import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric: the rejection messages are localised string resources (1.6.2).
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BackupArchiveValidationTest {
    @Test
    fun acceptsReferencedMediaAndLegacyEmptyReferences() {
        validateArchiveMediaReference("media/photo.webp", setOf("media/photo.webp"))
        validateArchiveMediaReference("", emptySet())
    }

    @Test
    fun rejectsMissingOrUnsafeMediaReferencesBeforeRestore() {
        assertThrows(IllegalArgumentException::class.java) {
            validateArchiveMediaReference("media/missing.jpg", emptySet())
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateArchiveMediaReference("media/../outside.jpg", setOf("media/../outside.jpg"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateArchiveMediaReference("/media/photo.jpg", setOf("/media/photo.jpg"))
        }
    }
}
