package com.zilo1002.cangxia.ui.editor.features

import com.zilo1002.cangxia.R

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import java.io.File

/** Foreground host required by Android 14 for a user-consented playback-capture session. */
internal class PlaybackCaptureService : Service() {
    private var capture: PlaybackCaptureRecorder? = null
    private var output: File? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopCapture()
                stopSelf(startId)
            }
            ACTION_START -> startCapture(intent, startId)
            else -> stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun startCapture(intent: Intent, startId: Int) {
        try {
            createNotificationChannel()
            val notification = Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle(getString(R.string.sys_audio_notif_title))
                .setContentText(getString(R.string.sys_audio_notif_text))
                .setOngoing(true)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            } else startForeground(NOTIFICATION_ID, notification)
            @Suppress("DEPRECATION")
            val data = intent.getParcelableExtra<Intent>(EXTRA_DATA) ?: error("Missing screen-capture consent")
            val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
            val path = intent.getStringExtra(EXTRA_PATH) ?: error("Missing recording path")
            output = File(path)
            capture = PlaybackCaptureRecorder(this, resultCode, data, output!!).also { it.start() }
            active = this
        } catch (e: Exception) {
            lastError = e.message ?: getString(R.string.sys_audio_start_failed_short)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.recording_channel), NotificationManager.IMPORTANCE_LOW))
        }
    }

    fun stopCapture() {
        runCatching { capture?.stop() }.onFailure { lastError = it.message ?: getString(R.string.recording_stop_failed) }
        capture = null
        active = null
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onDestroy() {
        stopCapture()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.zilo1002.cangxia.action.START_PLAYBACK_CAPTURE"
        const val ACTION_STOP = "com.zilo1002.cangxia.action.STOP_PLAYBACK_CAPTURE"
        const val EXTRA_DATA = "capture_data"
        const val EXTRA_RESULT_CODE = "capture_result_code"
        const val EXTRA_PATH = "capture_output_path"
        private const val CHANNEL = "playback_capture"
        private const val NOTIFICATION_ID = 7149
        @Volatile var active: PlaybackCaptureService? = null
            private set
        @Volatile var lastError: String? = null

        fun stopNow() {
            active?.let { service ->
                service.stopCapture()
                service.stopSelf()
            }
        }
    }
}
