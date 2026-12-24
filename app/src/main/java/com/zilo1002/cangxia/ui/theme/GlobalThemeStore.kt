package com.zilo1002.cangxia.ui.theme

import android.content.Context
import androidx.compose.ui.graphics.toArgb
import org.json.JSONObject
import java.io.File

/**
 * 2.5.2.8 downloadable global themes.
 *
 * A downloadable global theme is "downloaded" by materialising its pack file under
 * files/global_themes/<key>.json and recording the key in SharedPreferences. The pack bytes
 * are generated from the bundled palette definition (there is no remote theme release to
 * fetch from), but the download is still a real, persisted, per-theme state: once in the
 * downloaded set the theme is selectable offline forever, is included in backups, and a
 * download deadline passing afterwards never removes it.
 *
 * The Christmas pack is the only one with a deadline (see
 * [CHRISTMAS_B_DOWNLOAD_DEADLINE_EPOCH_MS]): after it, [download] refuses new downloads,
 * while [installFromBackup] still honours packs restored from a backup.
 */
object GlobalThemeStore {
    private const val PREFS = "cangxia_preferences"
    private const val KEY_DOWNLOADED = "global_theme_downloaded"
    private const val PACK_VERSION = 1

    /** 2.5.5.3: 主题曾在 2.5.5.2 按内置系列发布、现改为可下载全局；升级时正在用这两套的用户
     *  不丢主题（见 [init] 的迁移），未在用的仍按下载门槛走。 */
    private val MIGRATED_SERIES_KEYS = listOf("lighthouse_letter", "sunset_postbox")

    /** Load the downloaded set (preferences plus any pack files already on disk) before selection. */
    fun init(context: Context) {
        val app = context.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = prefs.getStringSet(KEY_DOWNLOADED, emptySet()).orEmpty()
        val onDisk = downloadableKeys().filter { packFile(app, it).isFile }
        val base = (stored + onDisk).filter { isDownloadableThemeKey(it) }.toSet()
        // 2.5.5.3 迁移: 2.5.5.2 里这两套无需下载就能选；若升级前正选着其中一套，补齐下载态并
        // 落盘 pack，使当前主题不被门槛弹回 warm，且自动进备份。没选过的按普通可下载主题走。
        val migrated = base.toMutableSet()
        val savedPalette = prefs.getString("interface_palette", null)
        for (key in MIGRATED_SERIES_KEYS) {
            if (savedPalette == key && key !in migrated && isDownloadableThemeKey(key)) {
                val palette = CangxiaPalettes.options.firstOrNull { it.key == key } ?: continue
                runCatching {
                    val file = packFile(app, key)
                    file.parentFile?.mkdirs()
                    if (!file.isFile) file.writeBytes(packBytes(palette))
                }
                migrated += key
            }
        }
        val merged = migrated.toSet()
        CangxiaPalettes.downloadedGlobalThemes = merged
        if (merged != stored) prefs.edit().putStringSet(KEY_DOWNLOADED, merged).apply()
    }

    /** Keys of every downloadable global theme currently known. */
    fun downloadableKeys(): List<String> = CangxiaPalettes.options.filter { it.requiresDownload }.map { it.key }

    /** True when [key] names a known downloadable global theme. */
    fun isDownloadableThemeKey(key: String): Boolean =
        CangxiaPalettes.options.any { it.key == key && it.requiresDownload }

    /** Downloaded downloadable-theme keys as currently recorded on this device. */
    fun downloadedKeys(context: Context): Set<String> {
        val present = downloadableKeys().filter { packFile(context.applicationContext, it).isFile }.toSet()
        return CangxiaPalettes.downloadedGlobalThemes.intersect(downloadableKeys().toSet()) + (present - CangxiaPalettes.downloadedGlobalThemes)
    }

    /** True when a fresh download of [key] is still allowed at [nowMs] (deadline rule). */
    fun canDownload(key: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val palette = CangxiaPalettes.options.firstOrNull { it.key == key && it.requiresDownload } ?: return false
        return palette.canDownloadAt(nowMs)
    }

    /**
     * Download (materialise) a global theme. Returns false without changing anything when
     * the key is unknown or its download deadline has passed. Already-downloaded themes are
     * never affected by the deadline.
     */
    fun download(context: Context, key: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val palette = CangxiaPalettes.options.firstOrNull { it.key == key && it.requiresDownload } ?: return false
        if (!palette.canDownloadAt(nowMs)) return false
        val app = context.applicationContext
        val file = packFile(app, key)
        file.parentFile?.mkdirs()
        file.writeBytes(packBytes(palette))
        markDownloaded(app, setOf(key))
        return true
    }

    /**
     * Install a theme pack coming from a backup. The deadline is deliberately not consulted:
     * a pack the writer already owned must come back after a restore even if the theme has
     * since been taken down.
     */
    fun installFromBackup(context: Context, key: String, bytes: ByteArray): Boolean {
        val palette = CangxiaPalettes.options.firstOrNull { it.key == key && it.requiresDownload } ?: return false
        val pack = runCatching { JSONObject(bytes.toString(Charsets.UTF_8)) }.getOrNull() ?: return false
        if (pack.optString("key") != key) return false
        val pattern = pack.optInt("pattern", -1)
        if (pattern !in ThemePattern.entries.indices) return false
        val app = context.applicationContext
        val file = packFile(app, key)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
        markDownloaded(app, setOf(key))
        return true
    }

    /** Backup entry path for a theme pack, or null for an unknown key. */
    fun backupEntryName(key: String): String? = if (isDownloadableThemeKey(key)) "global_themes/$key.json" else null

    /**
     * Pack bytes for [key] for a backup: the materialised pack file when present, otherwise
     * the deterministic pack generated from the bundled definition. Null for unknown keys.
     */
    fun packBytesForKey(context: Context, key: String): ByteArray? {
        val palette = CangxiaPalettes.options.firstOrNull { it.key == key && it.requiresDownload } ?: return null
        val file = packFile(context.applicationContext, key)
        return if (file.isFile) file.readBytes() else packBytes(palette)
    }

    /** The deterministic pack JSON for a palette (pattern stored as its ordinal in this build). */
    fun packBytes(palette: CangxiaPaletteOption): ByteArray {
        val pack = JSONObject()
            .put("v", PACK_VERSION)
            .put("key", palette.key)
            .put("pattern", palette.pattern.ordinal)
            .put("background", palette.background.toArgb())
            .put("paper", palette.paper.toArgb())
            .put("ink", palette.ink.toArgb())
            .put("muted", palette.muted.toArgb())
            .put("accent", palette.accent.toArgb())
            .put("accentDark", palette.accentDark.toArgb())
            .put("accentSoft", palette.accentSoft.toArgb())
            .put("border", palette.border.toArgb())
            .put("isDark", palette.isDark)
            .put("cornerDp", palette.card.cornerDp)
            .put("requiresDownload", true)
        palette.backdropInk?.let { pack.put("backdropInk", it.toArgb()) }
        palette.downloadDeadlineEpochMs?.let { pack.put("downloadDeadlineEpochMs", it) }
        return pack.toString().toByteArray(Charsets.UTF_8)
    }

    fun packFile(context: Context, key: String): File = File(dir(context), "$key.json")

    fun dir(context: Context): File = File(context.filesDir, "global_themes")

    private fun markDownloaded(context: Context, keys: Set<String>) {
        val merged = (CangxiaPalettes.downloadedGlobalThemes + keys).filter { isDownloadableThemeKey(it) }.toSet()
        CangxiaPalettes.downloadedGlobalThemes = merged
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(KEY_DOWNLOADED, merged).apply()
    }
}
