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
 * the manual 检查更新 tap, plus a silent check on the 关于 page at most once a day that only decides the red dot
 * on that entry (see [UpdateNotice]) and never opens a dialog. Nothing about the user or their letters is sent.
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
 * Red dot on the 检查更新 entry (2.5.0): a silent check on the 关于 page (at most once a day) records a
 * discovered newer version as "pending"; opening the update dialog records it as "seen". The dot shows
 * only while a pending version is newer than both the installed and the seen version, so it survives a
 * restart, goes out once viewed (or once the app is no longer older), and a failed check never lights it.
 * Stored in the same cangxia_preferences file as [UpdatePackages].
 */
object UpdateNotice {
    private const val PREFS = "cangxia_preferences"
    private const val KEY_PENDING = "update_pending_version"
    private const val KEY_SEEN = "update_seen_version"
    private const val KEY_LAST_SILENT_DAY = "update_last_silent_check_day"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Pure predicate behind the dot; [pending] and [seen] are the persisted values, read back after a restart. */
    fun shouldShowRedDot(installed: String, pending: String?, seen: String?): Boolean {
        if (pending.isNullOrBlank()) return false
        if (compareVersionNames(pending, installed) <= 0) return false
        if (seen.isNullOrBlank()) return true
        return compareVersionNames(pending, seen) > 0
    }

    fun pendingVersion(context: Context): String? = prefs(context).getString(KEY_PENDING, null)

    fun seenVersion(context: Context): String? = prefs(context).getString(KEY_SEEN, null)

    /** A check found this version newer than the installed app: remember it so the dot can light. */
    fun recordDiscovered(context: Context, version: String) {
        prefs(context).edit().putString(KEY_PENDING, version).apply()
    }

    /** The user has now seen the update dialog for [version]: the dot for it goes out for good. */
    fun recordSeen(context: Context, version: String) {
        val edit = prefs(context).edit().putString(KEY_SEEN, version)
        val pending = prefs(context).getString(KEY_PENDING, null)
        if (pending != null && compareVersionNames(pending, version) <= 0) edit.remove(KEY_PENDING)
        edit.apply()
    }

    /** A check found nothing newer: no pending version, so no dot. */
    fun clearPending(context: Context) {
        prefs(context).edit().remove(KEY_PENDING).apply()
    }

    /** The silent 关于-page check runs at most once per local day. */
    fun shouldRunSilentCheck(context: Context, today: Long): Boolean =
        shouldRunDailyUpdateCheck(prefs(context).getLong(KEY_LAST_SILENT_DAY, Long.MIN_VALUE), today)

    fun recordSilentCheck(context: Context, today: Long) {
        prefs(context).edit().putLong(KEY_LAST_SILENT_DAY, today).apply()
    }
}
