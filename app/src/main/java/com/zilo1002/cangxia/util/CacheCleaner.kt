package com.zilo1002.cangxia.util

import android.content.Context
import java.io.File

/**
 * 2.2.9 清理缓存: removes only what the app made while being used and can make again — everything under the cache
 * folders (PDF previews and exports, share cards and shared copies, Word files, update downloads, thumbnails) — and
 * the pictures held in memory. It never touches letters, the pictures / videos / recordings in letters (files/media),
 * imported fonts, backups or settings, which all live outside the cache folders. A restore in progress is skipped.
 */
object CacheCleaner {
    /** Cache entries that are in use while they exist (a restore unpacks into one). */
    fun isBusy(name: String): Boolean = name.startsWith("restore-")

    /** Bytes the cache folders hold now. */
    fun size(context: Context): Long = roots(context).sumOf { root -> root.listFiles().orEmpty().filter { !isBusy(it.name) }.sumOf { sizeOf(it) } }

    /** Empties the cache folders; returns the bytes freed. */
    fun clear(context: Context): Long {
        var freed = 0L
        for (root in roots(context)) for (child in root.listFiles().orEmpty()) {
            if (isBusy(child.name)) continue
            val bytes = sizeOf(child)
            if (child.deleteRecursively()) freed += bytes else freed += bytes - sizeOf(child)
        }
        runCatching { com.zilo1002.cangxia.ui.home.WaterfallThumbCache.clear() }
        return freed
    }

    private fun roots(context: Context): List<File> = listOfNotNull(context.cacheDir, context.externalCacheDir).filter { it.isDirectory }

    fun sizeOf(f: File): Long = if (f.isDirectory) f.listFiles().orEmpty().sumOf { sizeOf(it) } else if (f.exists()) f.length() else 0L
}
