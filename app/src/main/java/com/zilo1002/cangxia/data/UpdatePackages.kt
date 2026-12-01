package com.zilo1002.cangxia.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import androidx.core.content.pm.PackageInfoCompat
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * One update package found on the device: an APK in the chosen folder (or in a GitHub artifact .zip there).
 * [uri] is what [com.zilo1002.cangxia.UpdateInstaller.installSelected] reads: the document itself for a plain APK,
 * or a file:// copy in the cache for an APK taken out of a zip.
 */
data class ApkCandidate(
    val packageName: String,
    val versionCode: Long,
    val versionName: String,
    val lastModified: Long,
    val displayName: String,
    val uri: String = "",
    /** true = signed with the installed app's certificate, false = a different one, null = couldn't tell. */
    val sameSignature: Boolean? = null,
)

/**
 * Picks the update package to offer: only [ownPackage], highest versionCode, a tie goes to the newest file.
 * Pure, unit-tested.
 */
fun pickLatestUpdate(candidates: List<ApkCandidate>, ownPackage: String): ApkCandidate? =
    candidates.filter { it.packageName == ownPackage }
        .maxWithOrNull(compareBy<ApkCandidate>({ it.versionCode }, { it.lastModified }))

/** What the 安装更新包 dialog says about [latest] compared with the installed version code. */
enum class UpdateVerdict { NONE_FOUND, NEWER, SAME_OR_OLDER }

fun updateVerdict(latest: ApkCandidate?, installedVersionCode: Long): UpdateVerdict = when {
    latest == null -> UpdateVerdict.NONE_FOUND
    latest.versionCode > installedVersionCode -> UpdateVerdict.NEWER
    else -> UpdateVerdict.SAME_OR_OLDER
}

/** The once-a-day launch check runs only on a new local day. */
fun shouldRunDailyUpdateCheck(lastCheckDay: Long, today: Long): Boolean = today != lastCheckDay

/**
 * 安装更新包: remembers one folder the user picked (usually 下载 / Download) and looks there, plus one level of
 * subfolders, for this app's APKs, and for APKs inside .zip files (GitHub Actions artifacts download as a zip).
 * Nothing is read outside that folder; the app has no network access.
 */
object UpdatePackages {
    private const val PREFS = "cangxia_preferences"
    private const val KEY_FOLDER = "update_folder_uri"
    private const val KEY_LAST_CHECK_DAY = "update_last_check_day"
    private const val KEY_SCAN_CACHE = "update_scan_cache"
    private const val MAX_APK_BYTES = 300L * 1024 * 1024
    private const val MAX_ZIP_BYTES = 600L * 1024 * 1024
    private const val MAX_ZIP_ENTRIES = 500
    private const val MAX_FILES_PER_FOLDER = 2000

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Download's document in the system file picker, offered as the picker's starting folder. */
    val downloadInitialUri: Uri =
        DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Download")

    /** The remembered folder, only while the persisted permission still exists. */
    fun folder(context: Context): Uri? {
        val saved = prefs(context).getString(KEY_FOLDER, null)?.let(Uri::parse) ?: return null
        val granted = context.contentResolver.persistedUriPermissions.any { it.uri == saved && it.isReadPermission }
        return if (granted) saved else null
    }

    fun rememberFolder(context: Context, tree: Uri) {
        val resolver = context.contentResolver
        val previous = prefs(context).getString(KEY_FOLDER, null)?.let(Uri::parse)
        // Write access lets a successful install remove the APK it used, as picking a single file always did.
        runCatching {
            resolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        }.recoverCatching { resolver.takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        if (previous != null && previous != tree && !isBackupFolder(context, previous)) {
            runCatching { resolver.releasePersistableUriPermission(previous, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
        }
        prefs(context).edit().putString(KEY_FOLDER, tree.toString()).remove(KEY_SCAN_CACHE).apply()
    }

    /** The auto-backup folder may be the same tree: never release a grant that feature still needs. */
    private fun isBackupFolder(context: Context, uri: Uri): Boolean =
        context.getSharedPreferences(AutoBackup.PREFS, Context.MODE_PRIVATE).all.values.any { it == uri.toString() }

    fun installedVersion(context: Context): Pair<String, Long> = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        (info.versionName ?: "?") to PackageInfoCompat.getLongVersionCode(info)
    }.getOrDefault("?" to 0L)

    /** Scans the remembered folder; null when no folder is granted. Call off the main thread. */
    fun findLatest(context: Context): ApkCandidate? {
        val tree = folder(context) ?: return null
        return pickLatestUpdate(scan(context, tree), context.packageName)
    }

    /**
     * Launch check, at most once per local day and only if a folder was granted earlier: the newest package
     * when it is newer than the installed app, else null.
     */
    fun dailyCheck(context: Context, today: Long = java.time.LocalDate.now().toEpochDay()): ApkCandidate? {
        val p = prefs(context)
        if (folder(context) == null) return null
        if (!shouldRunDailyUpdateCheck(p.getLong(KEY_LAST_CHECK_DAY, Long.MIN_VALUE), today)) return null
        p.edit().putLong(KEY_LAST_CHECK_DAY, today).apply()
        val latest = runCatching { findLatest(context) }.getOrNull()
        return latest?.takeIf { updateVerdict(it, installedVersion(context).second) == UpdateVerdict.NEWER }
    }

    private data class Doc(val uri: Uri, val name: String, val mime: String, val size: Long, val modified: Long)

    private fun children(context: Context, tree: Uri, parentDocId: String): List<Doc> {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentDocId)
        val out = mutableListOf<Doc>()
        val cols = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        runCatching {
            context.contentResolver.query(childrenUri, cols, null, null, null)?.use { c ->
                while (c.moveToNext() && out.size < MAX_FILES_PER_FOLDER) {
                    val id = c.getString(0) ?: continue
                    out += Doc(
                        uri = DocumentsContract.buildDocumentUriUsingTree(tree, id),
                        name = c.getString(1).orEmpty(),
                        mime = c.getString(2).orEmpty(),
                        size = if (c.isNull(3)) -1L else c.getLong(3),
                        modified = if (c.isNull(4)) 0L else c.getLong(4),
                    )
                }
            }
        }
        return out
    }

    /** All of this app's packages in [tree] and its direct subfolders. */
    fun scan(context: Context, tree: Uri): List<ApkCandidate> {
        val rootId = DocumentsContract.getTreeDocumentId(tree)
        val top = children(context, tree, rootId)
        val files = top + top.filter { it.mime == DocumentsContract.Document.MIME_TYPE_DIR }
            .flatMap { dir -> children(context, tree, DocumentsContract.getDocumentId(dir.uri)) }
        val cache = loadCache(context)
        val freshCache = JSONObject()
        val found = mutableListOf<ApkCandidate>()
        for (doc in files) {
            if (doc.mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
            val lower = doc.name.lowercase()
            val isApk = lower.endsWith(".apk") || doc.mime == "application/vnd.android.package-archive"
            val isZip = lower.endsWith(".zip")
            if (!isApk && !isZip) continue
            if (isApk && doc.size > MAX_APK_BYTES) continue
            if (isZip && doc.size > MAX_ZIP_BYTES) continue
            val key = "${doc.uri}|${doc.size}|${doc.modified}"
            // Remember what each file was, so the daily check doesn't copy every old APK again.
            val cached = cache.optJSONObject(key)
            val probe = { if (isApk) readApk(context, doc) else readZip(context, doc) }
            val result: ApkCandidate? = when {
                cached == null -> probe()
                cached.optBoolean("none") -> null
                // A zip's extracted copy lives in the cache, which the system may have cleared.
                else -> fromJson(cached, doc).takeIf { !isZip || File(Uri.parse(it.uri).path ?: "").isFile } ?: probe()
            }
            freshCache.put(key, result?.let(::toJson) ?: JSONObject().put("none", true))
            if (result != null) found += result
        }
        prefs(context).edit().putString(KEY_SCAN_CACHE, freshCache.toString()).apply()
        // Drop APKs extracted from zips that are no longer in the folder.
        val keep = found.mapNotNull { Uri.parse(it.uri).takeIf { u -> u.scheme == "file" }?.path }.toSet()
        scanDir(context).listFiles()?.forEach { if (it.path !in keep) it.delete() }
        return found
    }

    private fun loadCache(context: Context): JSONObject =
        runCatching { JSONObject(prefs(context).getString(KEY_SCAN_CACHE, "{}") ?: "{}") }.getOrDefault(JSONObject())

    private fun toJson(c: ApkCandidate) = JSONObject()
        .put("pkg", c.packageName).put("code", c.versionCode).put("name", c.versionName)
        .put("uri", c.uri).put("sig", c.sameSignature?.toString() ?: "")

    private fun fromJson(o: JSONObject, doc: Doc) = ApkCandidate(
        packageName = o.optString("pkg"), versionCode = o.optLong("code"), versionName = o.optString("name"),
        lastModified = doc.modified, displayName = doc.name, uri = o.optString("uri"),
        sameSignature = o.optString("sig").takeIf { it.isNotEmpty() }?.toBoolean(),
    )

    private fun scanDir(context: Context) = File(context.cacheDir, "update-scan").apply { mkdirs() }

    private fun hashName(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).take(12).joinToString("") { "%02x".format(it) }

    /** Copies at most [limit] bytes; returns false (and leaves a partial file to delete) when the source is larger. */
    private fun copyLimited(input: InputStream, target: File, limit: Long): Boolean {
        var total = 0L
        target.outputStream().use { out ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                total += n
                if (total > limit) return false
                out.write(buf, 0, n)
            }
        }
        return true
    }

    /** Reads one APK the user picked by hand, so the dialog can warn about an old or differently signed package. */
    fun probe(context: Context, uri: Uri, name: String): ApkCandidate? =
        readApk(context, Doc(uri, name, "application/vnd.android.package-archive", -1L, System.currentTimeMillis()))

    private fun readApk(context: Context, doc: Doc): ApkCandidate? {
        val tmp = File(scanDir(context), "probe-${hashName(doc.uri.toString())}.apk")
        return try {
            val ok = context.contentResolver.openInputStream(doc.uri)?.use { copyLimited(it, tmp, MAX_APK_BYTES) } ?: false
            if (!ok) null else archiveCandidate(context, tmp, doc.name, doc.modified, doc.uri.toString())
        } catch (_: Exception) {
            null
        } finally {
            tmp.delete()
        }
    }

    /**
     * A GitHub artifact zip: the first entry that is this app's APK is copied to the cache (under a fixed name,
     * never the entry's own path, so a crafted "../" entry can't write elsewhere) and offered as file://.
     */
    private fun readZip(context: Context, doc: Doc): ApkCandidate? {
        val out = File(scanDir(context), "zip-${hashName(doc.uri.toString() + doc.modified)}.apk")
        try {
            context.contentResolver.openInputStream(doc.uri)?.use { raw ->
                ZipInputStream(raw.buffered()).use { zip ->
                    var entries = 0
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        if (++entries > MAX_ZIP_ENTRIES) break
                        if (entry.isDirectory || !entry.name.lowercase().endsWith(".apk")) continue
                        if (entry.size > MAX_APK_BYTES) continue
                        if (!copyLimited(zip, out, MAX_APK_BYTES)) { out.delete(); continue }
                        val c = archiveCandidate(context, out, "${doc.name} › ${entry.name.substringAfterLast('/')}", doc.modified, Uri.fromFile(out).toString())
                        if (c != null && c.packageName == context.packageName) return c
                        out.delete()
                    }
                }
            }
        } catch (_: Exception) {
            out.delete()
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun archiveCandidate(context: Context, file: File, name: String, modified: Long, uri: String): ApkCandidate? {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val info: PackageInfo = pm.getPackageArchiveInfo(file.path, flags) ?: return null
        return ApkCandidate(
            packageName = info.packageName,
            versionCode = PackageInfoCompat.getLongVersionCode(info),
            versionName = info.versionName ?: "?",
            lastModified = modified,
            displayName = name,
            uri = uri,
            sameSignature = if (info.packageName == context.packageName) sameSigner(context, info) else null,
        )
    }

    @Suppress("DEPRECATION")
    private fun sameSigner(context: Context, archive: PackageInfo): Boolean? = runCatching {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= 28) {
            val mine = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo
            val theirs = archive.signingInfo ?: return@runCatching null
            val a = (if (mine.hasMultipleSigners()) mine.apkContentsSigners else mine.signingCertificateHistory).map { it.toCharsString() }.toSet()
            val b = (if (theirs.hasMultipleSigners()) theirs.apkContentsSigners else theirs.signingCertificateHistory).map { it.toCharsString() }.toSet()
            if (b.isEmpty()) null else a.intersect(b).isNotEmpty()
        } else {
            val mine = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures.orEmpty().map { it.toCharsString() }.toSet()
            val theirs = archive.signatures.orEmpty().map { it.toCharsString() }.toSet()
            if (theirs.isEmpty()) null else mine == theirs
        }
    }.getOrNull()
}
