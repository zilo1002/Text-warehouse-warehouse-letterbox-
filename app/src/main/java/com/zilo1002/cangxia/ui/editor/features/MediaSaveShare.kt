package com.zilo1002.cangxia.ui.editor.features
import com.zilo1002.cangxia.ui.theme.ThemeText

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 2.2.9 下载 / 分享 for a picture, drawing or video opened full screen: 下载 copies the ORIGINAL file (not a
 * re-encoded copy) into the phone's gallery (Pictures/Cangxia or Movies/Cangxia via MediaStore); 分享 opens the
 * system share sheet with it. The letter's own file is never moved or changed.
 */
object MediaExport {
    private const val FOLDER = "Cangxia"

    fun mimeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "heic", "heif" -> "image/heic"
        "mp4", "m4v" -> "video/mp4"
        "3gp" -> "video/3gpp"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "mov" -> "video/quicktime"
        else -> "image/jpeg"
    }

    fun isVideo(name: String): Boolean = mimeOf(name).startsWith("video")

    /** Copies the original file into the gallery; false when it is missing or the system refused. */
    fun saveToGallery(context: Context, fileName: String): Boolean {
        val src = MediaFiles.file(context, fileName)
        if (!src.isFile || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val video = isVideo(fileName)
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "cangxia_" + src.name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeOf(fileName))
            put(MediaStore.MediaColumns.RELATIVE_PATH, (if (video) "Movies/" else "Pictures/") + FOLDER)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection = if (video) MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            else MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val resolver = context.contentResolver
        val uri = resolver.insert(collection, values) ?: return false
        return try {
            resolver.openOutputStream(uri)?.use { out -> src.inputStream().use { it.copyTo(out) } } ?: error("no stream")
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            true
        } catch (_: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            false
        }
    }

    /** Opens the share sheet with a copy of the original file (in the share cache, which 清理缓存 may empty). */
    fun share(context: Context, fileName: String) {
        val src = MediaFiles.file(context, fileName)
        if (!src.isFile) {
            Toast.makeText(context, tr(R.string.image_missing), Toast.LENGTH_SHORT).show()
            return
        }
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val copy = File(dir, src.name)
        runCatching { src.copyTo(copy, overwrite = true) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", copy)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeOf(fileName)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = android.content.ClipData.newUri(context.contentResolver, src.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, tr(R.string.media_share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** The 下载 · 分享 pair shown at the bottom of a full-screen picture / drawing / video. */
@Composable
fun MediaSaveShareBar(fileName: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Row(
        modifier.padding(16.dp).background(Color(0x99000000), RoundedCornerShape(22.dp)).padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TextButton(onClick = {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                // Android 8–9 would need a storage permission: offer the share sheet (save there) instead.
                Toast.makeText(context, tr(R.string.media_save_use_share), Toast.LENGTH_LONG).show()
                MediaExport.share(context, fileName)
                return@TextButton
            }
            scope.launch {
                val ok = withContext(Dispatchers.IO) { runCatching { MediaExport.saveToGallery(context, fileName) }.getOrDefault(false) }
                Toast.makeText(context, tr(if (ok) R.string.media_saved_to_gallery else R.string.media_save_failed), Toast.LENGTH_SHORT).show()
            }
        }) { ThemeText(tr(R.string.media_download), color = Color.White, backgroundForOutline = Color.Black) }
        TextButton(onClick = { MediaExport.share(context, fileName) }) { ThemeText(tr(R.string.media_share), color = Color.White, backgroundForOutline = Color.Black) }
    }
}
