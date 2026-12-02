package com.zilo1002.cangxia.ui.editor.features

import android.media.MediaRecorder
import com.zilo1002.cangxia.data.InlineMediaAnchors
import java.io.File
import kotlin.math.ceil

/*
 * 1.6.6 voice recording fix (pure parts, unit-tested in VoiceRecordingTest).
 *
 * Root cause of "录音 never worked": the recorder sheet kept its "saved" flag in Compose state and read it in its
 * onDispose through rememberUpdatedState. Tapping 保存 set saved = true and, in the same click, the editor closed the
 * sheet (sheet = null). The sheet left composition WITHOUT recomposing first, so rememberUpdatedState still held
 * false and onDispose deleted the freshly recorded file. The note kept a voice attachment pointing at a deleted file
 * ("fake" attachment, "recording file not found" on play). The flags now live in a plain [RecordingSession] that is
 * updated synchronously, so dispose sees the truth.
 */

/** Shorter recordings are discarded (with a toast): MediaRecorder.stop() throws for almost-empty files anyway. */
internal const val MIN_RECORDING_MS = 500L

/** What happens after the user stops a microphone recording. */
internal enum class RecordingOutcome { READY, TOO_SHORT, FAILED }

/**
 * [stopSucceeded]: MediaRecorder.stop() returned normally; [elapsedMs]: wall-clock length; [fileDurationMs]: the
 * finished file's own duration (0 if unreadable). A stop() that throws on a very short take counts as too short.
 */
internal fun recordingOutcome(stopSucceeded: Boolean, elapsedMs: Long, fileDurationMs: Long): RecordingOutcome = when {
    elapsedMs < MIN_RECORDING_MS -> RecordingOutcome.TOO_SHORT
    !stopSucceeded -> RecordingOutcome.FAILED
    fileDurationMs in 1 until MIN_RECORDING_MS -> RecordingOutcome.TOO_SHORT
    fileDurationMs <= 0L -> RecordingOutcome.FAILED
    else -> RecordingOutcome.READY
}

/** Whole seconds shown and stored for a recording: rounded up, at least 1. Prefers the file's own duration. */
internal fun voiceDurationSec(fileDurationMs: Long, elapsedMs: Long): Int {
    val ms = if (fileDurationMs > 0) fileDurationMs else elapsedMs
    return ceil(ms / 1000.0).toInt().coerceAtLeast(1)
}

/** Duration seconds stored in a voice attachment's extra ("12", "12|anchor=…", old "12|xfm=…"); 0 if unknown. */
internal fun voiceDurationFromExtra(extra: String): Int =
    InlineMediaAnchors.semanticExtra(extra).substringBefore("|").trim().toIntOrNull()?.coerceAtLeast(0) ?: 0

/** New recording file name (inside filesDir/media, never cache): voice_<time>_<uuid>.m4a. */
internal fun newVoiceFileName(now: Long, uuid: String, systemAudio: Boolean = false): String =
    "voice_${now}_$uuid.${if (systemAudio) "wav" else "m4a"}"

/**
 * Everything the sheet must clean up, held outside Compose state so writes are visible immediately (also inside
 * onDispose in the same frame as the click that closed the sheet).
 */
internal class RecordingSession {
    var recorder: MediaRecorder? = null
    var file: File? = null
    var saved: Boolean = false
        private set
    var systemAudio: Boolean = false

    /** The file was handed to the note: never delete it from here on. */
    fun markSaved() { saved = true }

    /** Called when the sheet goes away: deletes the take unless it was saved. Returns the deleted file, if any. */
    fun disposeTake(delete: (File) -> Unit): File? {
        val f = file
        if (!saved && f != null) { delete(f); file = null; return f }
        return null
    }
}
