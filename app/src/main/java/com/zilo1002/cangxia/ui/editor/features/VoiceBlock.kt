package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.MaterialTheme

import com.zilo1002.cangxia.util.tr

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.AudioAttributes
import android.media.MediaExtractor
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.media.projection.MediaProjectionManager
import android.os.SystemClock
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaNoteInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import kotlinx.coroutines.delay
import java.io.File
import java.util.UUID

/** Confirm the finalized recording contains a readable audio track and duration. */
private fun isPlayableRecording(file: File): Boolean {
    if (!file.isFile || file.length() <= 0L) return false
    if (file.extension.equals("wav", ignoreCase = true)) {
        return runCatching {
            file.inputStream().use { input ->
                val header = ByteArray(44)
                if (input.read(header) != header.size) return@use false
                String(header, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                    String(header, 8, 4, Charsets.US_ASCII) == "WAVE" &&
                    String(header, 36, 4, Charsets.US_ASCII) == "data" && file.length() > 44
            }
        }.getOrDefault(false)
    }
    val hasAudioTrack = runCatching {
        MediaExtractor().let { extractor ->
            try {
                extractor.setDataSource(file.absolutePath)
                (0 until extractor.trackCount).any { index ->
                    extractor.getTrackFormat(index).getString(android.media.MediaFormat.KEY_MIME)
                        ?.startsWith("audio/") == true
                }
            } finally {
                extractor.release()
            }
        }
    }.getOrDefault(false)
    val durationMs = runCatching {
        MediaMetadataRetriever().let { retriever ->
            try {
                retriever.setDataSource(file.absolutePath)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } finally {
                retriever.release()
            }
        }
    }.getOrDefault(0L)
    return hasAudioTrack && durationMs > 0L
}

/** The finished file's own duration in ms (0 if it cannot be read). */
private fun recordingDurationMs(file: File): Long = runCatching {
    MediaMetadataRetriever().let { retriever ->
        try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } finally {
            retriever.release()
        }
    }
}.getOrDefault(0L).let { ms ->
    // WAV from system-audio capture: duration from the data size (16-bit stereo 44.1 kHz is what the capture writes).
    if (ms > 0 || !file.extension.equals("wav", true)) ms else ((file.length() - 44).coerceAtLeast(0) * 1000 / (44100L * 2 * 2))
}

internal fun hasCapturedAudioSignal(samples: Iterable<Int>): Boolean = samples.any { it > 0 }

private fun formatMmSs(totalSec: Int): String =
    "%02d:%02d".format(totalSec / 60, totalSec % 60)

/**
 * Bottom sheet that records a voice note with [MediaRecorder] (AAC .m4a).
 *
 * Flow: 开始录音 -> 停止 -> 保存 / 丢弃. The temp file is deleted on
 * discard and on sheet dismissal unless it was saved. The caller owns the
 * RECORD_AUDIO permission request; this sheet only checks it and shows a
 * note when it is missing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceRecorderSheet(
    onVoiceSaved: (fileName: String, durationSec: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val hasPermission = remember {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
    }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var tempFile by remember { mutableStateOf<File?>(null) }
    var isReadyToSave by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // 1.6.6: cleanup state lives outside Compose state (see RecordingSession / VoiceRecording.kt for the root cause).
    val session = remember { RecordingSession() }
    var recordedDurationMs by remember { mutableLongStateOf(0L) }
    var capturedAudioSignal by remember { mutableStateOf(false) }
    var systemAudioMode by remember { mutableStateOf(false) }
    val levels = remember { mutableStateListOf<Float>() }

    // Stop + release a still-running recorder and delete the take unless it was saved. Reads the plain session
    // object, which is always current (rememberUpdatedState was stale when 保存 closed the sheet in the same click).
    DisposableEffect(Unit) {
        onDispose {
            session.recorder?.let { active ->
                try { active.stop() } catch (ignored: Exception) { }
                try { active.release() } catch (ignored: Exception) { }
            }
            session.recorder = null
            if (session.systemAudio && !session.saved) PlaybackCaptureService.stopNow()
            session.disposeTake { it.delete() }
        }
    }

    // Live timer + amplitude sampling while recording.
    LaunchedEffect(isRecording) {
        if (!isRecording) return@LaunchedEffect
        val start = SystemClock.elapsedRealtime() - elapsedMs
        while (true) {
            delay(100)
            elapsedMs = SystemClock.elapsedRealtime() - start
            val amplitude = try {
                recorder?.maxAmplitude ?: 0
            } catch (ignored: Exception) {
                0
            }
            if (hasCapturedAudioSignal(listOf(amplitude))) capturedAudioSignal = true
            levels.add((amplitude / 32767f).coerceIn(0f, 1f))
            if (levels.size > 28) levels.removeAt(0)
        }
    }

    fun startSystemRecording(resultCode: Int, resultData: Intent) {
        if (!hasPermission || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        tempFile?.let { MediaFiles.delete(context, it.name) }
        val file = MediaFiles.file(context, newVoiceFileName(System.currentTimeMillis(), UUID.randomUUID().toString(), systemAudio = true))
        runCatching {
            PlaybackCaptureService.lastError = null
            val serviceIntent = Intent(context, PlaybackCaptureService::class.java).apply {
                action = PlaybackCaptureService.ACTION_START
                putExtra(PlaybackCaptureService.EXTRA_RESULT_CODE, resultCode)
                putExtra(PlaybackCaptureService.EXTRA_DATA, resultData)
                putExtra(PlaybackCaptureService.EXTRA_PATH, file.absolutePath)
            }
            ContextCompat.startForegroundService(context, serviceIntent)
            tempFile = file
            session.file = file
            session.systemAudio = true
            systemAudioMode = true
            elapsedMs = 0L
            levels.clear()
            capturedAudioSignal = false
            isReadyToSave = false
            error = null
            isRecording = true
        }.onFailure {
            file.delete()
            error = tr(R.string.sys_audio_start_failed)
        }
    }
    val playbackCaptureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == android.app.Activity.RESULT_OK && data != null) startSystemRecording(result.resultCode, data)
        else error = tr(R.string.sys_audio_cancelled)
    }

    fun startRecording() {
        if (!hasPermission) return
        tempFile?.let { MediaFiles.delete(context, it.name) }
        PlaybackCaptureService.stopNow()
        systemAudioMode = false
        session.systemAudio = false
        tempFile = null
        session.file = null
        isReadyToSave = false
        recordedDurationMs = 0L
        // Written straight into filesDir/media (the note stores only this file name; nothing moves or renames it later).
        val file = MediaFiles.file(context, newVoiceFileName(System.currentTimeMillis(), UUID.randomUUID().toString()))
        var created: MediaRecorder? = null
        val rec = try {
            // Order matters: source → format → encoder (+ rate) → output → prepare → start.
            @Suppress("DEPRECATION")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else MediaRecorder()
            created = r
            r.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
        } catch (e: Exception) {
            runCatching { created?.release() }
            file.delete()
            error = context.getString(R.string.m2_voice_failed) + (e.message?.let { " ($it)" } ?: "")
            return
        }
        tempFile = file
        session.file = file
        session.recorder = rec
        recorder = rec
        elapsedMs = 0L
        levels.clear()
        capturedAudioSignal = false
        error = null
        isRecording = true
    }

    fun discardTake() {
        tempFile?.let { MediaFiles.delete(context, it.name) }
        tempFile = null
        session.file = null
        isReadyToSave = false
    }

    fun stopRecording() {
        val file = tempFile
        val tookMs = elapsedMs
        isRecording = false
        if (systemAudioMode) {
            PlaybackCaptureService.stopNow()
            val finalized = file != null && file.length() > 44
            PlaybackCaptureService.lastError?.let { error = it }
            if (finalized && file != null && isPlayableRecording(file) && tookMs >= MIN_RECORDING_MS) {
                recordedDurationMs = recordingDurationMs(file)
                isReadyToSave = true
            } else {
                discardTake()
                if (tookMs < MIN_RECORDING_MS) Toast.makeText(context, tr(R.string.voice_too_short), Toast.LENGTH_SHORT).show()
                else if (error == null) error = tr(R.string.sys_audio_no_signal)
            }
            return
        }
        val active = recorder
        var stopped = false
        try {
            active?.stop()
            stopped = active != null
        } catch (e: Exception) {
            // MediaRecorder.stop() throws when (almost) nothing was recorded: handled below, never silently kept.
            stopped = false
        } finally {
            try { active?.release() } catch (ignored: Exception) { }
            recorder = null
            session.recorder = null
        }
        val fileMs = if (stopped && file != null && isPlayableRecording(file)) recordingDurationMs(file) else 0L
        when (recordingOutcome(stopped, tookMs, fileMs)) {
            RecordingOutcome.READY -> {
                recordedDurationMs = fileMs
                isReadyToSave = true
                error = if (!capturedAudioSignal) tr(R.string.voice_quiet_hint) else null
            }
            RecordingOutcome.TOO_SHORT -> {
                discardTake()
                elapsedMs = 0L
                Toast.makeText(context, tr(R.string.voice_too_short), Toast.LENGTH_SHORT).show()
            }
            RecordingOutcome.FAILED -> {
                discardTake()
                error = context.getString(R.string.m2_voice_failed)
            }
        }
    }

    com.zilo1002.cangxia.ui.theme.ThemedModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ThemeText(
                text = stringResource(R.string.m2_voice_title),
                fontSize = 18.sp,
                fontFamily = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleFamily,
                color = com.zilo1002.cangxia.ui.theme.CangxiaPopupTitleInk,
            backgroundForOutline = MaterialTheme.colorScheme.surface,)
            Spacer(modifier = Modifier.height(16.dp))
            ThemeText(
                text = formatMmSs((elapsedMs / 1000).toInt()),
                fontSize = 36.sp,
                color = CangxiaInk,
            backgroundForOutline = MaterialTheme.colorScheme.surface,)
            Spacer(modifier = Modifier.height(12.dp))
            // Waveform-ish level bar: recent amplitude samples as columns.
            Row(
                modifier = Modifier.height(48.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val bars = if (levels.isEmpty()) List(28) { 0f } else levels
                for (level in bars) {
                    Box(
                        modifier = Modifier
                            .width(5.dp)
                            .height((4 + level * 40).dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (isRecording) CangxiaAccentDark else CangxiaBorder,
                            ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (!isRecording && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ThemeText(tr(R.string.sys_audio_hint), fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
            if (isRecording && systemAudioMode) {
                ThemeText(tr(R.string.sys_audio_capturing), fontSize = 12.sp, color = CangxiaAccentDark, backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
            if (isRecording) {
                // Blinking red dot + "Recording" so it is obvious the microphone is live.
                val blink = (elapsedMs / 500) % 2 == 0L
                // 2.5.2.8 上班猫奶油粉: 藏青小标签 + 玫红呼吸点（设计稿 ②记录中提示），只在该主题换装。
                val deskRecording = com.zilo1002.cangxia.ui.theme.CangxiaPalettes.current.key == "desk_cream_pink"
                val breathe = rememberInfiniteTransition(label = "deskRecordDot")
                val breatheAlpha by breathe.animateFloat(
                    initialValue = .35f, targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "deskRecordDotAlpha",
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = if (deskRecording) Modifier.clip(RoundedCornerShape(8.dp))
                        .background(androidx.compose.ui.graphics.Color(0xFF2B3A4D))
                        .padding(horizontal = 10.dp, vertical = 5.dp) else Modifier,
                ) {
                    Box(
                        Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape)
                            .background(
                                if (deskRecording) com.zilo1002.cangxia.ui.theme.DeskRose.copy(alpha = breatheAlpha)
                                else if (blink) androidx.compose.ui.graphics.Color(0xFFE5484D) else androidx.compose.ui.graphics.Color(0x55E5484D),
                            ),
                    )
                    Spacer(Modifier.width(6.dp))
                    ThemeText(
                        text = stringResource(R.string.m2_voice_recording),
                        fontSize = 14.sp,
                        color = if (deskRecording) androidx.compose.ui.graphics.Color.White else CangxiaAccentDark,
                    backgroundForOutline = if (deskRecording) androidx.compose.ui.graphics.Color(0xFF2B3A4D) else CangxiaAccent,)
                }
            } else if (isReadyToSave && recordedDurationMs > 0) {
                ThemeText(tr(R.string.voice_recorded_length, formatMmSs(voiceDurationSec(recordedDurationMs, elapsedMs))), fontSize = 14.sp, color = CangxiaMuted, backgroundForOutline = MaterialTheme.colorScheme.surface)
            }
            if (!hasPermission) {
                ThemeText(
                    text = stringResource(R.string.m2_voice_permission_note),
                    fontSize = 14.sp,
                    color = CangxiaMuted,
                backgroundForOutline = MaterialTheme.colorScheme.surface,)
                Spacer(modifier = Modifier.height(16.dp))
            }
            error?.let {
                ThemeText(text = it, fontSize = 14.sp, color = CangxiaAccentDark, backgroundForOutline = MaterialTheme.colorScheme.surface)
                Spacer(modifier = Modifier.height(8.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    isRecording -> {
                        Button(
                            onClick = { stopRecording() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CangxiaAccent,
                                contentColor = CangxiaInk,
                            ),
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            ThemeText(text = stringResource(R.string.m2_voice_stop), backgroundForOutline = CangxiaAccent)
                        }
                    }
                    tempFile != null && isReadyToSave -> {
                        TextButton(onClick = {
                            discardTake()
                            onDismiss()
                        }) {
                            ThemeText(
                                text = stringResource(R.string.m2_voice_discard),
                                color = CangxiaAccentDark,
                            backgroundForOutline = MaterialTheme.colorScheme.surface,)
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Button(
                            onClick = {
                                val file = tempFile ?: return@Button
                                if (!isPlayableRecording(file)) {
                                    discardTake()
                                    error = context.getString(R.string.m2_voice_failed)
                                    return@Button
                                }
                                // Mark saved BEFORE the caller closes the sheet: onDispose must not delete this file.
                                session.markSaved()
                                onVoiceSaved(file.name, voiceDurationSec(recordedDurationMs, elapsedMs))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CangxiaAccent,
                                contentColor = CangxiaInk,
                            ),
                        ) {
                            ThemeText(text = stringResource(R.string.m2_voice_save), backgroundForOutline = CangxiaAccent)
                        }
                    }
                    else -> {
                        Button(
                            onClick = { startRecording() },
                            enabled = hasPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CangxiaAccent,
                                contentColor = CangxiaInk,
                            ),
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            ThemeText(text = stringResource(R.string.m2_voice_record), backgroundForOutline = CangxiaAccent)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            Spacer(modifier = Modifier.width(10.dp))
                            TextButton(onClick = {
                                if (!hasPermission) { error = tr(R.string.mic_permission_first); return@TextButton }
                                val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                                playbackCaptureLauncher.launch(manager.createScreenCaptureIntent())
                            }, enabled = hasPermission) { ThemeText(tr(R.string.record_system_audio), backgroundForOutline = MaterialTheme.colorScheme.surface) }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A playable voice block for a saved recording in filesDir/media.
 * Play/pause with [MediaPlayer], a progress bar, duration label and delete.
 * The player is released when the block leaves composition and before
 * [onDelete] runs; the caller deletes the file.
 */
@Composable
fun VoicePlayer(
    fileName: String,
    durationSec: Int,
    onDelete: (() -> Unit)?,
) {
    val context = LocalContext.current
    val file = remember(fileName) { MediaFiles.file(context, fileName) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    // Old notes may carry 0 / an unreadable duration: fall back to the file's own length once it is prepared.
    var preparedDurationMs by remember(fileName) { mutableIntStateOf(0) }
    val durationMs = if (durationSec > 0) durationSec * 1000 else preparedDurationMs
    val progress = if (durationMs > 0) {
        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }

    val playerRef by rememberUpdatedState(player)
    DisposableEffect(Unit) {
        onDispose {
            try {
                playerRef?.release()
            } catch (ignored: Exception) {
            }
        }
    }

    // Poll playback position while playing.
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (true) {
            delay(200)
            val p = player ?: break
            try {
                positionMs = p.currentPosition
                if (!p.isPlaying) {
                    isPlaying = false
                    positionMs = 0
                    break
                }
            } catch (ignored: Exception) {
                break
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CangxiaPaper)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!file.exists()) {
            ThemeText(
                text = stringResource(R.string.m2_voice_missing),
                fontSize = 14.sp,
                color = CangxiaMuted,
                modifier = Modifier.weight(1f),
                backgroundForOutline = CangxiaPaper,
            )
            // Same width as the play button, so the delete button lines up.
            Spacer(modifier = Modifier.size(48.dp))
        } else {
            IconButton(onClick = {
                if (isPlaying) {
                    try {
                        player?.pause()
                    } catch (ignored: Exception) {
                    }
                    isPlaying = false
                } else {
                    try {
                        val p = player ?: MediaPlayer().apply {
                            setAudioAttributes(AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build())
                            setDataSource(file.absolutePath)
                            setOnCompletionListener {
                                isPlaying = false
                                positionMs = 0
                            }
                            setOnErrorListener { _, _, _ ->
                                isPlaying = false
                                failed = true
                                true
                            }
                            prepare()
                            setVolume(1f, 1f)
                        }
                        if (durationSec <= 0) preparedDurationMs = runCatching { p.duration }.getOrDefault(0).coerceAtLeast(0)
                        player = p
                        p.seekTo(positionMs)
                        p.start()
                        isPlaying = true
                        failed = false
                    } catch (e: Exception) {
                        try {
                            player?.release()
                        } catch (ignored: Exception) {
                        }
                        player = null
                        isPlaying = false
                        failed = true
                    }
                }
            }) {
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) {
                        stringResource(R.string.m2_media_pause)
                    } else {
                        stringResource(R.string.m2_media_play)
                    },
                    tint = CangxiaNoteInk,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                LinearProgressIndicator(
                    progress = progress,
                    modifier = Modifier.fillMaxWidth(),
                    color = CangxiaAccentDark,
                    trackColor = CangxiaBorder,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row {
                    ThemeText(
                        text = formatMmSs(positionMs / 1000),
                        fontSize = 12.sp,
                        color = CangxiaMuted,
                        backgroundForOutline = CangxiaPaper,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    ThemeText(text = "/", fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = CangxiaPaper)
                    Spacer(modifier = Modifier.width(4.dp))
                    ThemeText(
                        text = formatMmSs(if (durationSec > 0) durationSec else (durationMs + 999) / 1000),
                        fontSize = 12.sp,
                        color = CangxiaMuted,
                        backgroundForOutline = CangxiaPaper,
                    )
                    if (failed) {
                        Spacer(modifier = Modifier.width(8.dp))
                        ThemeText(
                            text = stringResource(R.string.voice_play_failed),
                            fontSize = 12.sp,
                            color = CangxiaAccentDark,
                            backgroundForOutline = CangxiaPaper,
                        )
                    }
                }
            }
        }
        if (onDelete != null) {
            IconButton(onClick = {
                try {
                    player?.release()
                } catch (ignored: Exception) {
                }
                player = null
                isPlaying = false
                onDelete()
            }) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.m2_voice_delete),
                    tint = CangxiaMuted,
                )
            }
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }
    }
}
