package com.zilo1002.cangxia.ui.editor.features

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 1.6.6 录音 fix: the saved take is never deleted, short takes are discarded, durations are read back. */
class VoiceRecordingTest {
    @Test
    fun savedTakeSurvivesTheSheetClosingInTheSameClick() {
        // The 1.6.5 bug: 保存 marked "saved" in Compose state, the sheet closed before recomposing, and onDispose
        // (reading a stale copy) deleted the file. The session object is plain and current.
        val file = File.createTempFile("voice_", ".m4a")
        val session = RecordingSession().apply { this.file = file }
        session.markSaved()
        assertNull(session.disposeTake { it.delete() })
        assertTrue(file.exists())
        file.delete()
    }

    @Test
    fun unsavedTakeIsDeletedWhenTheSheetCloses() {
        val file = File.createTempFile("voice_", ".m4a")
        val session = RecordingSession().apply { this.file = file }
        assertEquals(file, session.disposeTake { it.delete() })
        assertFalse(file.exists())
    }

    @Test
    fun recordingOutcomes() {
        assertEquals(RecordingOutcome.TOO_SHORT, recordingOutcome(stopSucceeded = false, elapsedMs = 300, fileDurationMs = 0))
        assertEquals(RecordingOutcome.TOO_SHORT, recordingOutcome(stopSucceeded = true, elapsedMs = 499, fileDurationMs = 480))
        assertEquals(RecordingOutcome.TOO_SHORT, recordingOutcome(stopSucceeded = true, elapsedMs = 800, fileDurationMs = 300))
        assertEquals(RecordingOutcome.FAILED, recordingOutcome(stopSucceeded = false, elapsedMs = 5000, fileDurationMs = 0))
        assertEquals(RecordingOutcome.FAILED, recordingOutcome(stopSucceeded = true, elapsedMs = 5000, fileDurationMs = 0))
        assertEquals(RecordingOutcome.READY, recordingOutcome(stopSucceeded = true, elapsedMs = 5000, fileDurationMs = 4900))
    }

    @Test
    fun durationIsRoundedUpFromTheFileItself() {
        assertEquals(5, voiceDurationSec(fileDurationMs = 4_100, elapsedMs = 9_000))
        assertEquals(1, voiceDurationSec(fileDurationMs = 600, elapsedMs = 600))
        assertEquals(3, voiceDurationSec(fileDurationMs = 0, elapsedMs = 2_500))
    }

    @Test
    fun durationReadsBackFromEveryExtraShape() {
        assertEquals(12, voiceDurationFromExtra("12"))
        assertEquals(12, voiceDurationFromExtra("12|anchor=0123456789ab"))
        assertEquals(7, voiceDurationFromExtra("7|xfm=1.0,0.0,0.0,0.0"))
        assertEquals(0, voiceDurationFromExtra(""))
        assertEquals(0, voiceDurationFromExtra("|anchor=0123456789ab"))
    }

    @Test
    fun recordingsAreWrittenStraightIntoTheMediaFolderUnderTheirStoredName() {
        val name = newVoiceFileName(1700000000000, "abc")
        assertEquals("voice_1700000000000_abc.m4a", name)
        assertFalse(name.contains('/'))
        assertTrue(newVoiceFileName(1, "x", systemAudio = true).endsWith(".wav"))
        val src = File("src/main/java/com/zilo1002/cangxia/ui/editor/features/VoiceBlock.kt").readText()
        assertTrue(src.contains("MediaFiles.file(context, newVoiceFileName("))
        assertFalse("saved flag must not be read through rememberUpdatedState", src.contains("rememberUpdatedState(saved)"))
        assertTrue(src.contains("session.markSaved()"))
        assertTrue(src.indexOf("session.markSaved()") < src.indexOf("onVoiceSaved(file.name"))
    }

    @Test
    fun editorAndReaderHaveOneDeleteButtonPerPicture() {
        val editor = File("src/main/java/com/zilo1002/cangxia/ui/editor/EditorAttachment.kt").readText()
        assertFalse(editor.contains("PhotoBlock(fileName = item.path, onDelete = onDelete"))
        assertFalse(editor.contains("VideoBlock(fileName = item.path, onDelete = onDelete"))
    }
}
