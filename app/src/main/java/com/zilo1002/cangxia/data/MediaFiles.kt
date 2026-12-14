package com.zilo1002.cangxia.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * On-device media files for letter attachments. Files live in the app's
 * private files dir, under a "media" folder. Everything stays on this
 * device: nothing is ever uploaded, and only file names (never absolute
 * paths) are stored in the database.
 */
object MediaFiles {
    private const val DIR_NAME = "media"

    /** The "media" folder under the app files dir; created on first use. */
    fun dir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    /**
     * Save raw bytes under a unique name; returns the file name (not a path).
     * [suffix] is a bare extension like "mp3" or "jpg" (a leading dot is ok).
     */
    fun saveBytes(context: Context, bytes: ByteArray, suffix: String): String {
        val name = uniqueName(suffix)
        FileOutputStream(file(context, name)).use { it.write(bytes) }
        return name
    }

    /**
     * Copy a content URI (e.g. from the system Photo Picker) into the media
     * dir. Returns the file name, or null if the copy fails.
     */
    fun copyUri(context: Context, uri: Uri): String? {
        var created: File? = null
        return try {
            val name = uniqueName(suffixFor(context, uri))
            context.contentResolver.openInputStream(uri)?.use { input ->
                val target = file(context, name)
                created = target
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            name
        } catch (_: Exception) {
            // 2.0.8: no half-copied file left behind.
            runCatching { created?.delete() }
            null
        }
    }

    /** Delete a media file by name; a no-op if it does not exist. */
    fun delete(context: Context, fileName: String) {
        file(context, fileName).takeIf { it.exists() }?.delete()
    }

    /** The [File] for a stored media file name. */
    fun file(context: Context, fileName: String): File = File(dir(context), fileName)

    /** True if a media file with this name exists. */
    fun exists(context: Context, fileName: String): Boolean =
        file(context, fileName).exists()

    private fun uniqueName(suffix: String): String {
        val clean = suffix.trimStart('.').takeIf { it.isNotEmpty() }
        val ext = if (clean == null) "" else ".$clean"
        return "${System.currentTimeMillis()}_${UUID.randomUUID()}$ext"
    }

    private fun suffixFor(context: Context, uri: Uri): String {
        val mime = context.contentResolver.getType(uri) ?: return ""
        return when (mime) {
            "image/jpeg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "video/mp4" -> "mp4"
            "video/quicktime" -> "mov"
            "audio/mpeg" -> "mp3"
            "audio/mp4" -> "m4a"
            "audio/ogg" -> "ogg"
            else -> ""
        }
    }
}
