package com.zilo1002.cangxia.ui.editor.features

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
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaAccentDark
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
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
    var saved by remember { mutableStateOf(false) }
    var capturedAudioSignal by remember { mutableStateOf(false) }
    var systemAudioMode by remember { mutableStateOf(false) }
    val levels = remember { mutableStateListOf<Float>() }

    // Latest values for the dispose block: stop + release the recorder and
    // delete the temp file if the user never saved it.
    val currentRecorder by rememberUpdatedState(recorder)
    val currentTempFile by rememberUpdatedState(tempFile)
    val currentSaved by rememberUpdatedState(saved)
    val currentSystemAudioMode by rememberUpdatedState(systemAudioMode)
    DisposableEffect(Unit) {
        onDispose {
            try {
                currentRecorder?.stop()
            } catch (ignored: Exception) {
            }
            try {
                currentRecorder?.release()
            } catch (ignored: Exception) {
            }
            if (currentSystemAudioMode && !currentSaved) PlaybackCaptureService.stopNow()
            if (!currentSaved) {
                currentTempFile?.delete()
            }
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
        val file = MediaFiles.file(context, "voice_${System.currentTimeMillis()}_${UUID.randomUUID()}.wav")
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
        tempFile = null
        isReadyToSave = false
        val file = MediaFiles.file(
            context,
            "voice_${System.currentTimeMillis()}_${UUID.randomUUID()}.m4a",
        )
        val rec = try {
            @Suppress("DEPRECATION")
            MediaRecorder().apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
        } catch (e: Exception) {
            file.delete()
            error = context.getString(R.string.m2_voice_failed)
            return
        }
        tempFile = file
        recorder = rec
        elapsedMs = 0L
        levels.clear()
        capturedAudioSignal = false
        error = null
        isRecording = true
    }

    fun stopRecording() {
        val file = tempFile
        var finalized = false
        if (systemAudioMode) {
            PlaybackCaptureService.stopNow()
            capturedAudioSignal = file?.length()?.let { it > 44 } == true
            finalized = file != null && file.length() > 44
            PlaybackCaptureService.lastError?.let { error = it }
        } else {
            val active = recorder
            try {
                active?.stop()
                finalized = active != null
            } catch (e: Exception) {
                error = context.getString(R.string.m2_voice_failed)
            } finally {
                try { active?.release() } catch (ignored: Exception) { }
                recorder = null
            }
        }
        isRecording = false
        if (finalized && file != null && isPlayableRecording(file) && (systemAudioMode || capturedAudioSignal)) {
            isReadyToSave = true
        } else {
            file?.let { MediaFiles.delete(context, it.name) }
            tempFile = null
            isReadyToSave = false
            error = if (finalized && file != null && isPlayableRecording(file) && !capturedAudioSignal)
                tr(R.string.sys_audio_no_signal)
            else context.getString(R.string.m2_voice_failed)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.m2_voice_title),
                fontSize = 18.sp,
                color = CangxiaInk,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = formatMmSs((elapsedMs / 1000).toInt()),
                fontSize = 36.sp,
                color = CangxiaInk,
            )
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
                Text(tr(R.string.sys_audio_hint), fontSize = 12.sp, color = CangxiaMuted)
            }
            if (isRecording && systemAudioMode) {
                Text(tr(R.string.sys_audio_capturing), fontSize = 12.sp, color = CangxiaAccentDark)
            }
            if (isRecording) {
                Text(
                    text = stringResource(R.string.m2_voice_recording),
                    fontSize = 14.sp,
                    color = CangxiaAccentDark,
                )
            }
            if (!hasPermission) {
                Text(
                    text = stringResource(R.string.m2_voice_permission_note),
                    fontSize = 14.sp,
                    color = CangxiaMuted,
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            error?.let {
                Text(text = it, fontSize = 14.sp, color = CangxiaAccentDark)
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
                            Text(text = stringResource(R.string.m2_voice_stop))
                        }
                    }
                    tempFile != null && isReadyToSave -> {
                        TextButton(onClick = {
                            tempFile?.delete()
                            tempFile = null
                            onDismiss()
                        }) {
                            Text(
                                text = stringResource(R.string.m2_voice_discard),
                                color = CangxiaAccentDark,
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Button(
                            onClick = {
                                val file = tempFile ?: return@Button
                                if (!isPlayableRecording(file) || (!systemAudioMode && !capturedAudioSignal)) {
                                    MediaFiles.delete(context, file.name)
                                    tempFile = null
                                    isReadyToSave = false
                                    error = if (!capturedAudioSignal && !systemAudioMode) tr(R.string.mic_no_signal) else context.getString(R.string.m2_voice_failed)
                                    return@Button
                                }
                                saved = true
                                onVoiceSaved(file.name, (elapsedMs / 1000).toInt().coerceAtLeast(1))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CangxiaAccent,
                                contentColor = CangxiaInk,
                            ),
                        ) {
                            Text(text = stringResource(R.string.m2_voice_save))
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
                            Text(text = stringResource(R.string.m2_voice_record))
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            Spacer(modifier = Modifier.width(10.dp))
                            TextButton(onClick = {
                                if (!hasPermission) { error = tr(R.string.mic_permission_first); return@TextButton }
                                val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                                playbackCaptureLauncher.launch(manager.createScreenCaptureIntent())
                            }, enabled = hasPermission) { Text(tr(R.string.record_system_audio)) }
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
    val durationMs = durationSec * 1000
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
            Text(
                text = stringResource(R.string.m2_voice_missing),
                fontSize = 14.sp,
                color = CangxiaMuted,
                modifier = Modifier.weight(1f),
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
                    tint = CangxiaInk,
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
                    Text(
                        text = formatMmSs(positionMs / 1000),
                        fontSize = 12.sp,
                        color = CangxiaMuted,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "/", fontSize = 12.sp, color = CangxiaMuted)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatMmSs(durationSec),
                        fontSize = 12.sp,
                        color = CangxiaMuted,
                    )
                    if (failed) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.m2_voice_failed),
                            fontSize = 12.sp,
                            color = CangxiaAccentDark,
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
