package com.zilo1002.cangxia.data

import org.junit.Assert.assertThrows
import org.junit.Test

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
