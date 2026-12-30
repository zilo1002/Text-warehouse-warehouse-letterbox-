package com.zilo1002.cangxia

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageInstaller
import android.os.Build
import android.provider.DocumentsContract
import android.widget.Toast

/** Installs a user-selected compatible APK through Android's verified installer. */
object UpdateInstaller {
    private const val ACTION_INSTALL_STATUS = "com.zilo1002.cangxia.UPDATE_INSTALL_STATUS"

    fun installSelected(context: Context, apkUri: Uri) {
        // Persist only grants the provider actually offers; deletion is attempted only after success.
        runCatching { context.contentResolver.takePersistableUriPermission(apkUri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        runCatching { context.contentResolver.takePersistableUriPermission(apkUri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            throw SecurityException(context.getString(R.string.update_allow_install_first))
        }
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
        }
        val installer = context.packageManager.packageInstaller
        val sessionId = installer.createSession(params)
        val session = installer.openSession(sessionId)
        try {
            val input = context.contentResolver.openInputStream(apkUri)
                ?: error(context.getString(R.string.update_apk_unreadable))
            input.use { source ->
                session.openWrite("cangxia-update.apk", 0, -1).use { target ->
                    source.copyTo(target)
                    session.fsync(target)
                }
            }
            val callback = Intent(context, UpdateInstallResultReceiver::class.java)
                .setAction(ACTION_INSTALL_STATUS)
                .putExtra(PackageInstaller.EXTRA_SESSION_ID, sessionId)
                .putExtra("selected_apk_uri", apkUri.toString())
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                callback,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(pendingIntent.intentSender)
        } catch (error: Throwable) {
            runCatching { session.abandon() }
            throw error
        } finally {
            session.close()
        }
    }

    internal fun deleteSelectedApk(resolver: ContentResolver, uri: Uri): Boolean {
        // An APK taken out of a downloaded artifact zip lives in our own cache.
        if (uri.scheme == "file") return runCatching { java.io.File(uri.path ?: return false).delete() }.getOrDefault(false)
        val documentDeleted = runCatching { DocumentsContract.deleteDocument(resolver, uri) }.getOrDefault(false)
        if (documentDeleted) return true
        return runCatching { resolver.delete(uri, null, null) > 0 }.getOrDefault(false)
    }
}

class UpdateInstallResultReceiver : BroadcastReceiver() {
    @Suppress("DEPRECATION")
    private fun getConfirmationIntent(intent: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        else intent.getParcelableExtra(Intent.EXTRA_INTENT)

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val source = intent.getStringExtra("selected_apk_uri")?.let(Uri::parse)
        when (status) {
            PackageInstaller.STATUS_SUCCESS -> {
                val removed = source?.let { UpdateInstaller.deleteSelectedApk(context.contentResolver, it) } ?: false
                val message = if (removed) context.getString(R.string.update_installed_cleaned) else context.getString(R.string.update_installed_not_cleaned)
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                // 2.6.5.3: the update killed the old process, but its task could stay in recents.
                removeAppTasks(context)
            }
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = getConfirmationIntent(intent)
                val started = confirm?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ?.let { runCatching { context.startActivity(it) }.isSuccess } == true
                if (started) {
                    // 2.6.5.4: the installer runs in its own task (NEW_TASK); close every task of ours
                    // right away (no delay) so no old-version card / snapshot is left in recents.
                    removeAppTasks(context)
                }
            }
            else -> {
                val details = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                Toast.makeText(context, if (details.isBlank()) context.getString(R.string.update_not_installed) else context.getString(R.string.update_not_installed_detail, details), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun removeAppTasks(context: Context) {
        removeAppTasksOf(context)
    }

    companion object {
        /** Finishes and removes every task of this app from recents, except [keepTaskId]. */
        fun removeAppTasksOf(context: Context, keepTaskId: Int = -1) = runCatching {
            context.getSystemService(android.app.ActivityManager::class.java)?.appTasks?.forEach {
                if (keepTaskId != -1 && runCatching { it.taskInfo.taskId }.getOrNull() == keepTaskId) return@forEach
                runCatching { it.finishAndRemoveTask() }
            }
        }
    }
}
