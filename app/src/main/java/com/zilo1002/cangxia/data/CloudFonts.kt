package com.zilo1002.cangxia.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * 1.7.1: the large Chinese fonts are no longer inside the APK (they were ~54 MB of a 46 MB package).
 * Each one is downloaded from Cangxia's public release "fonts-1" (1.7.2: Gitee in mainland China, GitHub elsewhere) the first time it is chosen or a letter
 * using it is shown, checked against its size and SHA-256, and kept in the app's private files for offline use.
 * Until it is ready, text falls back to the default font; nothing in the letter changes.
 */
object CloudFonts {
    const val BASE_URL = "https://gitee.com/zilozarael/cangxia/releases/download/fonts-1/"
    /** 1.7.2: sources in the order to try (Gitee in mainland China, GitHub elsewhere); set by [init]. */
    @Volatile private var sources: List<DownloadSource> = listOf(DownloadSource.GITEE, DownloadSource.GITHUB)
    private const val DIR = "fonts-cloud"
    /** An automatic (not user-tapped) retry waits this long after a failure, so offline lists never hammer. */
    private const val AUTO_RETRY_MS = 60_000L

    /** A downloadable font file: its name on the release, exact size and SHA-256 (hex). */
    data class Spec(val file: String, val bytes: Long, val sha256: String) {
        val url: String get() = BASE_URL + file
        fun urlFrom(source: DownloadSource): String = source.fontsBaseUrl + file
    }

    private var dir: File? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val running = HashMap<String, Deferred<Boolean>>()
    private val lastFailure = HashMap<String, Long>()

    private val _ready = MutableStateFlow<Set<String>>(emptySet())
    /** File names that are downloaded and verified. */
    val ready: StateFlow<Set<String>> = _ready

    private val _downloading = MutableStateFlow<Set<String>>(emptySet())
    /** File names being downloaded right now. */
    val downloading: StateFlow<Set<String>> = _downloading

    fun init(context: Context) {
        sources = runCatching { DownloadSource.order(context) }.getOrDefault(sources)
        if (dir != null) return
        val d = File(context.applicationContext.filesDir, DIR).apply { mkdirs() }
        d.listFiles()?.filter { it.name.endsWith(".part") }?.forEach { it.delete() }
        dir = d
        _ready.value = d.listFiles()?.filter { it.isFile && it.name.endsWith(".ttf") }?.map { it.name }?.toSet().orEmpty()
    }

    /** Tests: index [context]'s font folder again (files copied in after an earlier test's init). */
    internal fun reindexForTests(context: Context) { dir = null; init(context) }

    fun isReady(spec: Spec): Boolean = spec.file in _ready.value

    /** The verified local file, or null when it is not downloaded yet. */
    fun fileFor(spec: Spec): File? = if (isReady(spec)) dir?.let { File(it, spec.file) } else null

    /** Starts a background download when a letter needs [spec] and it is missing (rate-limited after failures). */
    fun request(spec: Spec) {
        if (dir == null || isReady(spec)) return
        synchronized(running) {
            if (running.containsKey(spec.file)) return
            val failedAt = lastFailure[spec.file]
            if (failedAt != null && System.currentTimeMillis() - failedAt < AUTO_RETRY_MS) return
        }
        scope.launch { ensure(spec) }
    }

    /** Downloads [spec] if needed; true once it is ready. Concurrent callers share one download. */
    suspend fun ensure(spec: Spec): Boolean {
        if (isReady(spec)) return true
        val d = dir ?: return false
        val job = synchronized(running) {
            running.getOrPut(spec.file) {
                _downloading.value = _downloading.value + spec.file
                scope.async {
                    val ok = sources.any { source -> runCatching { download(d, spec, spec.urlFrom(source)) }.isSuccess }
                    synchronized(running) {
                        running.remove(spec.file)
                        if (ok) lastFailure.remove(spec.file) else lastFailure[spec.file] = System.currentTimeMillis()
                    }
                    if (ok) _ready.value = _ready.value + spec.file
                    _downloading.value = _downloading.value - spec.file
                    ok
                }
            }
        }
        return job.await()
    }

    private fun download(dir: File, spec: Spec, url: String) {
        val part = File(dir, spec.file + ".part")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Cangxia")
        }
        try {
            if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            connection.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        total += n
                        if (total > spec.bytes) error("font larger than expected")
                        digest.update(buffer, 0, n)
                        out.write(buffer, 0, n)
                    }
                }
            }
            if (total != spec.bytes) error("font size mismatch")
            if (hex(digest.digest()) != spec.sha256.lowercase()) error("font checksum mismatch")
            if (!part.renameTo(File(dir, spec.file))) error("rename failed")
        } catch (e: Throwable) {
            part.delete()
            throw e
        } finally {
            connection.disconnect()
        }
    }

    internal fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }
}
