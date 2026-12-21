package com.zilo1002.cangxia.data

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** The newest published release: its version name (from the tag) and the APK to download. */
data class RemoteRelease(val versionName: String, val apkUrl: String, val apkName: String)

/**
 * 检查更新 (1.6.9): asks for the latest public release of 仓匣 — 1.7.2: Gitee in mainland China, GitHub elsewhere,
 * the other as fallback ([DownloadSource]). Besides downloading Chinese fonts on first use (CloudFonts), this is the app's only network use:
 * the manual 检查更新 tap, plus a short-throttled silent check when the home/关于 page appears or resumes that
 * only decides the red dot (see [UpdateNotice]) and never opens a dialog. Nothing about the user or their letters is sent.
 */
object OnlineUpdate {
    private const val MAX_APK_BYTES = 300L * 1024 * 1024

    fun fetchLatest(context: Context): RemoteRelease? {
        var failure: Throwable? = null
        for (source in DownloadSource.order(context)) {
            val release = runCatching { parseLatestRelease(httpGet(source.latestReleaseApi)) }
                .onFailure { failure = it }
                .getOrNull()
            if (release != null) return release
        }
        failure?.let { throw it }
        return null
    }

    /**
     * Downloads [release] into the cache and returns the file. Call off the main thread.
     * [onProgress] reports the real bytes written so far and the total from Content-Length
     * (-1 when the server sent none, so the caller shows an indeterminate bar). It is also
     * called once with 0 downloaded right after the response, so the dialog can show the total.
     */
    fun download(
        context: Context,
        release: RemoteRelease,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): File {
        val dir = File(context.cacheDir, "online-update").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val target = File(dir, "cangxia-${safeName(release.versionName)}.apk")
        val connection = open(release.apkUrl)
        try {
            if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
            val totalBytes = connection.contentLengthLong
            onProgress(0L, totalBytes)
            connection.inputStream.use { input ->
                target.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > MAX_APK_BYTES) error("APK too large")
                        out.write(buffer, 0, n)
                        onProgress(total, totalBytes)
                    }
                }
            }
        } catch (e: Throwable) {
            target.delete()
            throw e
        } finally {
            connection.disconnect()
        }
        return target
    }

    private fun httpGet(url: String): String {
        val connection = open(url)
        try {
            if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Cangxia")
            setRequestProperty("Accept", "application/json, application/octet-stream, */*")
        }

    private fun safeName(name: String) = name.replace(Regex("[^0-9A-Za-z._-]"), "_")
}

/** Reads a Gitee or GitHub latest-release JSON. Pure, unit-tested. */
fun parseLatestRelease(json: String): RemoteRelease? {
    val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
    val version = root.optString("tag_name").trim().removePrefix("v").removePrefix("V")
    if (version.isEmpty()) return null
    val assets = root.optJSONArray("assets") ?: return null
    for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        val name = asset.optString("name")
        val url = asset.optString("browser_download_url")
        if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) return RemoteRelease(version, url, name)
    }
    return null
}

/** Compares dotted version names numerically ("1.7.0" > "1.6.9"); missing parts count as 0. Pure, unit-tested. */
fun compareVersionNames(a: String, b: String): Int {
    val pa = a.trim().removePrefix("v").split('.', '-', ' ').map { it.toIntOrNull() ?: 0 }
    val pb = b.trim().removePrefix("v").split('.', '-', ' ').map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(pa.size, pb.size)) {
        val c = pa.getOrElse(i) { 0 }.compareTo(pb.getOrElse(i) { 0 })
        if (c != 0) return c
    }
    return 0
}

/**
 * Real download progress as a 0..1 fraction, or null when the total length is unknown
 * (Content-Length absent) so the caller shows an indeterminate bar instead of inventing one.
 */
fun downloadFraction(downloadedBytes: Long, totalBytes: Long): Float? {
    if (totalBytes <= 0L) return null
    if (downloadedBytes <= 0L) return 0f
    return (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
}

/** Whole-percent progress (floored), or null when the total length is unknown. */
fun downloadPercent(downloadedBytes: Long, totalBytes: Long): Int? =
    downloadFraction(downloadedBytes, totalBytes)?.let { (it * 100f).toInt() }

/** Byte count for the progress text, e.g. "0 B", "512 B", "1.5 KB", "50.0 MB". Pure, unit-tested. */
fun formatDownloadSize(bytes: Long): String {
    val value = bytes.coerceAtLeast(0L)
    if (value < 1024L) return "$value B"
    val units = arrayOf("KB", "MB", "GB")
    var scaled = value.toDouble() / 1024.0
    var unit = 0
    while (scaled >= 1024.0 && unit < units.lastIndex) {
        scaled /= 1024.0
        unit++
    }
    return String.format(java.util.Locale.US, "%.1f %s", scaled, units[unit])
}

/**
 * Red dots for a newer version (2.5.0: on the 检查更新 entry; 2.5.1.1: the home menu button, the drawer
 * 关于仓匣 entry and that same entry, all together): a silent check (short-throttled, run when the home
 * screen appears/resumes and when 关于仓匣 appears/resumes, timestamp recorded only after a successful
 * fetch so a later same-day release or a failed fetch is not suppressed for a whole day) records a
 * discovered newer version as "pending" before any manual tap. The dots show exactly while a
 * pending version is newer than the installed app: they survive a restart, viewing the update dialog
 * no longer extinguishes them, they go out together once the app is updated or no pending version
 * remains, and a failed check never lights them. A "seen" version left by 2.5.0 (which cleared the
 * pending one when the dialog was opened) still counts as proof of that discovery while it is newer
 * than the installed app, so the upgrade neither leaves a stale dot nor loses a real one.
 * Stored in the same cangxia_preferences file as [UpdatePackages].
 */
object UpdateNotice {
    private const val PREFS = "cangxia_preferences"
    private const val KEY_PENDING = "update_pending_version"
    private const val KEY_SEEN = "update_seen_version"
    private const val KEY_LAST_SILENT_CHECK_MS = "update_last_silent_check_ms"

    /** Minimum gap between silent checks, counted from the last *successful* fetch (2.5.1.5). */
    const val SILENT_CHECK_INTERVAL_MS: Long = 2L * 60L * 1000L

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /**
     * Pure predicate behind every update dot; [pending] and [seen] are the persisted values, read back
     * after a restart. 2.5.1.1: only whether a discovered version is still newer than the installed app
     * decides — `seen` no longer extinguishes the dot, it only stands in while an older version had
     * already cleared `pending` on view.
     */
    fun shouldShowRedDot(installed: String, pending: String?, seen: String?): Boolean {
        val discovered = pending?.takeIf { it.isNotBlank() } ?: seen?.takeIf { it.isNotBlank() } ?: return false
        return compareVersionNames(discovered, installed) > 0
    }

    /** The installed version name ("?" when it cannot be read), for the same predicate on the home screen. */
    fun installedVersion(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "?" 

    fun pendingVersion(context: Context): String? = prefs(context).getString(KEY_PENDING, null)

    fun seenVersion(context: Context): String? = prefs(context).getString(KEY_SEEN, null)

    /** A check found this version newer than the installed app: remember it so the dot can light. */
    fun recordDiscovered(context: Context, version: String) {
        prefs(context).edit().putString(KEY_PENDING, version).apply()
    }

    /**
     * Kept for the stored value's sake: 2.5.1.1 no longer calls this to extinguish the dots (viewing the
     * dialog does not clear them any more), but a `seen` value written by 2.5.0 stays readable as the
     * fallback discovery record in [shouldShowRedDot]. Writing it never removes `pending` now.
     */
    fun recordSeen(context: Context, version: String) {
        prefs(context).edit().putString(KEY_SEEN, version).apply()
    }

    /** A check found nothing newer: no pending version, so no dot (a legacy `seen` value may still stand in). */
    fun clearPending(context: Context) {
        prefs(context).edit().remove(KEY_PENDING).apply()
    }

    /**
     * A successful check definitively found nothing newer than the installed app: forget both discovery
     * records, so a stale legacy `seen` newer than the installed app cannot keep a dot lit forever.
     * Only called on a successful up-to-date result; a failed check calls neither this nor [clearPending].
     */
    fun clearDiscovered(context: Context) {
        prefs(context).edit().remove(KEY_PENDING).remove(KEY_SEEN).apply()
    }

    /**
     * 2.5.1.5: the silent check is throttled to a short interval from the last successful fetch, not once
     * per local day. The old once-a-day gate (recorded before fetching) meant a release published later the
     * same day stayed invisible until a manual tap recorded it. The legacy day key is ignored on purpose.
     */
    fun shouldRunSilentCheck(context: Context, nowMs: Long): Boolean =
        shouldRunSilentCheck(prefs(context).getLong(KEY_LAST_SILENT_CHECK_MS, Long.MIN_VALUE), nowMs)

    fun shouldRunSilentCheck(lastSuccessfulCheckMs: Long, nowMs: Long): Boolean {
        if (lastSuccessfulCheckMs == Long.MIN_VALUE) return true
        return nowMs - lastSuccessfulCheckMs >= SILENT_CHECK_INTERVAL_MS
    }

    /** Records a silent check only after its fetch succeeded; failures leave the old timestamp untouched. */
    fun recordSilentCheck(context: Context, nowMs: Long) {
        prefs(context).edit().putLong(KEY_LAST_SILENT_CHECK_MS, nowMs).apply()
    }
}
