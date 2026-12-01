package com.zilo1002.cangxia.data

import com.zilo1002.cangxia.util.tr

import com.zilo1002.cangxia.R

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 防丢信: weekly automatic backup into a folder the user picked with the system
 * folder picker (Storage Access Framework). Nothing leaves the device unless the
 * user's chosen folder itself is synced by another app.
 *
 * A backup runs when the app starts and the last automatic backup is older than
 * [AUTO_BACKUP_INTERVAL_MS]. Each run writes one archive in the existing
 * [BackupManager] format, then keeps the newest [AUTO_BACKUP_KEEP] archives that
 * this feature made (recognised by [AUTO_BACKUP_PREFIX]); other files in the folder
 * are never touched.
 */
object AutoBackup {
    const val PREFS = "cangxia_prefs"
    private const val KEY_TREE_URI = "auto_backup_tree_uri"
    private const val KEY_LAST_BACKUP_AT = "last_backup_at"
    private const val KEY_LAST_AUTO_BACKUP_AT = "last_auto_backup_at"
    private const val KEY_LAST_AUTO_ERROR = "last_auto_backup_error"
    private const val KEY_REMINDER_DISMISSED_AT = "backup_reminder_dismissed_at"

    private val mutex = Mutex()

    data class Status(
        val autoEnabled: Boolean,
        val folderLabel: String,
        val lastBackupAt: Long,
        val lastAutoBackupAt: Long,
        val lastAutoError: String,
        val showReminder: Boolean,
    )

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun treeUri(context: Context): Uri? = prefs(context).getString(KEY_TREE_URI, null)?.let(Uri::parse)

    fun status(context: Context, hasNotes: Boolean, now: Long = System.currentTimeMillis()): Status {
        val p = prefs(context)
        val tree = treeUri(context)
        val lastBackup = p.getLong(KEY_LAST_BACKUP_AT, 0L)
        val lastAuto = p.getLong(KEY_LAST_AUTO_BACKUP_AT, 0L)
        val error = p.getString(KEY_LAST_AUTO_ERROR, "").orEmpty()
        val installedAt = runCatching {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        }.getOrDefault(now)
        return Status(
            autoEnabled = tree != null,
            folderLabel = tree?.let(::folderLabel).orEmpty(),
            lastBackupAt = lastBackup,
            lastAutoBackupAt = lastAuto,
            lastAutoError = error,
            showReminder = shouldShowBackupReminder(
                autoEnabled = tree != null,
                autoFailing = error.isNotBlank(),
                hasNotes = hasNotes,
                lastBackupAt = lastBackup,
                referenceAt = installedAt,
                dismissedAt = p.getLong(KEY_REMINDER_DISMISSED_AT, 0L),
                now = now,
            ),
        )
    }

    /** Any successful backup, manual or automatic, resets the 30-day reminder. */
    fun recordBackup(context: Context, now: Long = System.currentTimeMillis()) {
        prefs(context).edit().putLong(KEY_LAST_BACKUP_AT, now).apply()
    }

    fun dismissReminder(context: Context, now: Long = System.currentTimeMillis()) {
        prefs(context).edit().putLong(KEY_REMINDER_DISMISSED_AT, now).apply()
    }

    /** Remember the picked folder across restarts, then back up right away. */
    fun enable(context: Context, tree: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(tree, flags)
        val previous = treeUri(context)
        if (previous != null && previous != tree) releasePermission(context, previous)
        prefs(context).edit()
            .putString(KEY_TREE_URI, tree.toString())
            .putLong(KEY_LAST_AUTO_BACKUP_AT, 0L)
            .remove(KEY_LAST_AUTO_ERROR)
            .apply()
    }

    /** Stop automatic backups. Archives already written stay in the folder. */
    fun disable(context: Context) {
        treeUri(context)?.let { releasePermission(context, it) }
        prefs(context).edit().remove(KEY_TREE_URI).remove(KEY_LAST_AUTO_ERROR).apply()
    }

    private fun releasePermission(context: Context, tree: Uri) {
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
    }

    /** Runs a backup only if automatic backup is on and one is due. Never throws. */
    suspend fun runIfDue(context: Context, db: AppDatabase, now: Long = System.currentTimeMillis()): Boolean {
        val tree = treeUri(context) ?: return false
        if (!isAutoBackupDue(prefs(context).getLong(KEY_LAST_AUTO_BACKUP_AT, 0L), now)) return false
        return runNow(context, db, tree, now).isSuccess
    }

    /** Writes one archive into the chosen folder now and prunes older automatic archives. */
    suspend fun runNow(
        context: Context,
        db: AppDatabase,
        tree: Uri? = treeUri(context),
        now: Long = System.currentTimeMillis(),
    ): Result<String> = mutex.withLock {
        withContext(Dispatchers.IO) {
            val result = runCatching {
                val folder = tree ?: error(tr(R.string.autobackup_no_folder))
                val resolver = context.contentResolver
                val dirUri = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
                val name = autoBackupFileName(now)
                val target = DocumentsContract.createDocument(resolver, dirUri, "application/zip", name)
                    ?: error(tr(R.string.autobackup_cannot_create))
                try {
                    BackupManager.export(context, db, target)
                } catch (failure: Throwable) {
                    runCatching { DocumentsContract.deleteDocument(resolver, target) }
                    throw failure
                }
                prune(context, folder)
                name
            }
            val edit = prefs(context).edit()
            result.onSuccess {
                edit.putLong(KEY_LAST_AUTO_BACKUP_AT, now).putLong(KEY_LAST_BACKUP_AT, now).remove(KEY_LAST_AUTO_ERROR)
            }.onFailure { failure ->
                edit.putString(KEY_LAST_AUTO_ERROR, failure.message ?: tr(R.string.autobackup_folder_not_writable))
            }
            edit.apply()
            result
        }
    }

    /** Deletes only this feature's archives beyond the newest [AUTO_BACKUP_KEEP]. */
    private fun prune(context: Context, tree: Uri) {
        val resolver = context.contentResolver
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val found = mutableListOf<Pair<String, String>>() // documentId to displayName
        resolver.query(
            children,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                found += id to name
            }
        }
        val doomed = autoBackupNamesToDelete(found.map { it.second }).toSet()
        found.filter { it.second in doomed }.forEach { (id, _) ->
            runCatching { DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, id)) }
        }
    }

    private fun folderLabel(tree: Uri): String = runCatching {
        DocumentsContract.getTreeDocumentId(tree).substringAfterLast(':').ifBlank { tr(R.string.autobackup_chosen_folder) }
    }.getOrDefault(tr(R.string.autobackup_chosen_folder))
}

const val AUTO_BACKUP_PREFIX = "cangxia-auto-backup-"
const val AUTO_BACKUP_KEEP = 5
const val AUTO_BACKUP_INTERVAL_MS = 7L * 24 * 60 * 60 * 1000
const val BACKUP_REMINDER_AFTER_MS = 30L * 24 * 60 * 60 * 1000

private val autoBackupStamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)
private val autoBackupNamePattern = Regex("^${Regex.escape(AUTO_BACKUP_PREFIX)}(\\d{8}-\\d{6})(?: \\(\\d+\\))?(?:\\.zip)?$")

/** "cangxia-auto-backup-20261129-230900.zip": sortable, and recognisable as ours. */
fun autoBackupFileName(now: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    AUTO_BACKUP_PREFIX + Instant.ofEpochMilli(now).atZone(zone).format(autoBackupStamp) + ".zip"

fun isAutoBackupDue(lastAutoBackupAt: Long, now: Long, intervalMs: Long = AUTO_BACKUP_INTERVAL_MS): Boolean =
    lastAutoBackupAt <= 0L || now - lastAutoBackupAt >= intervalMs || now < lastAutoBackupAt

/** Names of automatic archives to delete so only the newest [keep] remain. Other files are ignored. */
fun autoBackupNamesToDelete(names: List<String>, keep: Int = AUTO_BACKUP_KEEP): List<String> =
    names.mapNotNull { name -> autoBackupNamePattern.find(name)?.let { name to it.groupValues[1] } }
        .sortedWith(compareByDescending<Pair<String, String>> { it.second }.thenByDescending { it.first })
        .drop(keep)
        .map { it.first }

/**
 * Gentle home-screen reminder: shown when there are letters, no backup (manual or automatic)
 * has succeeded for over 30 days, and automatic backup is off (or on but failing). Dismissing
 * it hides it for another 30 days.
 */
fun shouldShowBackupReminder(
    autoEnabled: Boolean,
    autoFailing: Boolean,
    hasNotes: Boolean,
    lastBackupAt: Long,
    referenceAt: Long,
    dismissedAt: Long,
    now: Long,
    afterMs: Long = BACKUP_REMINDER_AFTER_MS,
): Boolean {
    if (!hasNotes) return false
    if (autoEnabled && !autoFailing) return false
    val since = maxOf(lastBackupAt, referenceAt)
    if (now - since <= afterMs) return false
    return dismissedAt <= 0L || now - dismissedAt > afterMs
}
