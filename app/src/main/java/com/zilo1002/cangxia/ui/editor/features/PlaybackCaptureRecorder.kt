package com.zilo1002.cangxia.ui.editor.features

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Captures eligible playback streams on Android 10+ after the system's screen/audio consent. */
internal class PlaybackCaptureRecorder(
    context: Context,
    resultCode: Int,
    resultData: Intent,
    private val output: File,
) {
    private val sampleRate = 44_100
    private val channelCount = 2
    private val projection: MediaProjection
    private val recorder: AudioRecord
    @Volatile private var running = false
    @Volatile var bytesWritten: Long = 0
        private set
    @Volatile var hasSignal: Boolean = false
        private set
    private var thread: Thread? = null

    init {
        check(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) { "Playback capture requires Android 10 or newer" }
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = manager.getMediaProjection(resultCode, resultData)
        val config = AudioPlaybackCaptureConfiguration.Builder(projection)
            .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
            .addMatchingUsage(AudioAttributes.USAGE_GAME)
            .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN)
            .build()
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_IN_STEREO)
            .build()
        val minSize = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT)
        recorder = AudioRecord.Builder().setAudioFormat(format)
            .setBufferSizeInBytes((minSize.coerceAtLeast(4096) * 2))
            .setAudioPlaybackCaptureConfig(config).build()
        check(recorder.state == AudioRecord.STATE_INITIALIZED) { "System audio capture could not start" }
    }

    fun start() {
        output.parentFile?.mkdirs()
        RandomAccessFile(output, "rw").use { it.setLength(0); it.write(ByteArray(44)) }
        recorder.startRecording()
        running = true
        thread = Thread {
            val buffer = ByteArray(8192)
            runCatching {
                RandomAccessFile(output, "rw").use { file ->
                    file.seek(44)
                    while (running) {
                        val count = recorder.read(buffer, 0, buffer.size, AudioRecord.READ_BLOCKING)
                        if (count > 0) {
                            file.write(buffer, 0, count)
                            bytesWritten += count
                            if (!hasSignal && buffer.take(count).any { it != 0.toByte() }) hasSignal = true
                        }
                    }
                    writeWavHeader(file, bytesWritten, sampleRate, channelCount)
                }
            }
        }.apply { name = "cangxia-playback-capture"; start() }
    }

    fun stop() {
        running = false
        runCatching { recorder.stop() }
        runCatching { thread?.join(1500) }
        runCatching { recorder.release() }
        runCatching { projection.stop() }
        if (output.isFile && bytesWritten > 0) {
            runCatching { RandomAccessFile(output, "rw").use { writeWavHeader(it, bytesWritten, sampleRate, channelCount) } }
        }
    }

    private fun writeWavHeader(file: RandomAccessFile, dataSize: Long, rate: Int, channels: Int) {
        val byteRate = rate * channels * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII)); header.putInt((36 + dataSize).toInt())
        header.put("WAVEfmt ".toByteArray(Charsets.US_ASCII)); header.putInt(16); header.putShort(1.toShort())
        header.putShort(channels.toShort()); header.putInt(rate); header.putInt(byteRate)
        header.putShort((channels * 2).toShort()); header.putShort(16.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII)); header.putInt(dataSize.toInt())
        file.seek(0); file.write(header.array())
    }
}
