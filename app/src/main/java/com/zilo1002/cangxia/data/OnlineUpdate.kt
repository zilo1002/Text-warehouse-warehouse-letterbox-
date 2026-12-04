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
 * the other as fallback ([DownloadSource]). Besides downloading Chinese fonts on first use (CloudFonts), this is the app's only network use,
 * and it happens only when the user taps 检查更新. Nothing about the user or their letters is sent.
 */
object OnlineUpdate {
    private const val MAX_APK_BYTES = 300L * 1024 * 1024

    /**
     * Call off the main thread. Tries each source in order and returns the first release that carries an APK
     * (a release still uploading has none yet, so the next source is asked). Throws when every source fails.
     */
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

    /** Downloads [release] into the cache and returns the file. Call off the main thread. */
    fun download(context: Context, release: RemoteRelease): File {
        val dir = File(context.cacheDir, "online-update").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val target = File(dir, "cangxia-${safeName(release.versionName)}.apk")
        val connection = open(release.apkUrl)
        try {
            if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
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

/** Reads a Gitee or GitHub latest-release JSON (same tag_name / assets[].browser_download_url shape). Pure, unit-tested. */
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
