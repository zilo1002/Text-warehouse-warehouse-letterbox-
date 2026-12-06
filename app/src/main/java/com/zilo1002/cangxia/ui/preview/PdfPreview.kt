package com.zilo1002.cangxia.ui.preview

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.util.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 2.0.1: every PDF job (writing one, reading pages with PdfRenderer) runs one at a time. PdfRenderer is not thread
 * safe: two renderers working at once (the live first page and the full preview) can crash the app natively.
 */
internal object PdfJobs {
    private val lock = Any()
    fun <T> run(block: () -> T): T = synchronized(lock) { block() }
}

/** The options sheet's live first page and how many pages the PDF has. */
data class PdfThumb(val bitmap: Bitmap, val pages: Int)

internal fun pdfPageCount(file: File): Int = PdfJobs.run {
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd -> PdfRenderer(fd).use { it.pageCount } }
}

/** Page [index] of [file] as a picture [widthPx] wide (white paper), or null. */
internal fun renderPdfPage(file: File, index: Int, widthPx: Int): Bitmap? = PdfJobs.run {
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
        PdfRenderer(fd).use { renderer ->
            if (index !in 0 until renderer.pageCount) null
            else renderer.openPage(index).use { page ->
                val h = (widthPx.toFloat() * page.height / page.width).toInt().coerceIn(1, widthPx * 3)
                val bmp = Bitmap.createBitmap(widthPx, h, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(android.graphics.Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            }
        }
    }
}

/**
 * 2.0.1 PDF 预览: every page full size, each drawn only when it scrolls into view (a long letter never holds all its
 * pages in memory at once). 保存 picks where to save it, 返回修改 goes back to the options.
 */
@Composable
fun PdfPreviewDialog(file: File, onBack: () -> Unit, onSave: () -> Unit) {
    val count by produceState<Int?>(null, file) {
        value = withContext(Dispatchers.IO) { runCatching { pdfPageCount(file) }.getOrDefault(0) }
    }
    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFFE9E6DE)).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr(R.string.pdf_preview_title), fontSize = 18.sp, color = CangxiaInk, modifier = Modifier.weight(1f))
                TextButton(onClick = onBack) { Text(tr(R.string.pdf_preview_back)) }
                Button(onClick = onSave) { Text(tr(R.string.save)) }
            }
            val n = count
            if (n == null || n == 0) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (n == null) "…" else tr(R.string.pdf_create_failed), color = CangxiaMuted)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                ) {
                    items(n) { i ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            val bmp by produceState<Bitmap?>(null, file, i) {
                                value = withContext(Dispatchers.IO) { runCatching { renderPdfPage(file, i, 900) }.getOrNull() }
                            }
                            val page = bmp
                            if (page != null) {
                                Image(
                                    bitmap = androidx.compose.runtime.remember(page) { page.asImageBitmap() },
                                    contentDescription = null,
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth().shadow(3.dp).background(Color.White),
                                )
                            } else {
                                Box(Modifier.fillMaxWidth().aspectRatio(0.707f).background(Color.White), contentAlignment = Alignment.Center) {
                                    Text("…", color = CangxiaMuted)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("${i + 1} / $n", fontSize = 12.sp, color = CangxiaMuted)
                        }
                    }
                }
            }
        }
    }
}
