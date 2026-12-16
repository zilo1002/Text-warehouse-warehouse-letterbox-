package com.zilo1002.cangxia.ui.preview

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import kotlinx.coroutines.launch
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

/** 2.2.6: every page's size in points (width, height) — pages may differ (a long page among standard ones). */
internal fun pdfPageSizes(file: File): List<Pair<Int, Int>> = PdfJobs.run {
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
        PdfRenderer(fd).use { r -> (0 until r.pageCount).map { i -> r.openPage(i).use { it.width to it.height } } }
    }
}

/** 2.2.6: a page is "long" when it is clearly taller than a standard sheet of its width (√2 ≈ A4). */
internal fun isLongPdfPage(width: Int, height: Int): Boolean = width > 0 && height.toFloat() / width > 1.5f

/** Page [index] of [file] as a picture [widthPx] wide (white paper), or null. */
internal fun renderPdfPage(file: File, index: Int, widthPx: Int): Bitmap? = PdfJobs.run {
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
        PdfRenderer(fd).use { renderer ->
            if (index !in 0 until renderer.pageCount) null
            else renderer.openPage(index).use { page ->
                // 2.2.6: long pages (and 原版输出) keep their proportions; very tall ones are drawn narrower (≤ 4000 px tall).
                val ratio = page.height.toFloat() / page.width.coerceAtLeast(1)
                val w = minOf(widthPx, (4000f / ratio).toInt()).coerceAtLeast(60)
                val h = (w * ratio).toInt().coerceIn(1, 4000)
                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(android.graphics.Color.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            }
        }
    }
}

/**
 * 2.0.1 PDF 预览: every page full size, each drawn only when it scrolls into view (a long letter never holds all its
 * pages in memory at once). 2.2.6: always shown before exporting — 「共 N 页」 at the top, a strip of page thumbnails
 * (tap one to jump to it), each page labelled with its number and whether it is a long page, then 导出.
 */
@Composable
fun PdfPreviewDialog(file: File, onBack: () -> Unit, onSave: () -> Unit) {
    val sizes by produceState<List<Pair<Int, Int>>?>(null, file) {
        value = withContext(Dispatchers.IO) { runCatching { pdfPageSizes(file) }.getOrDefault(emptyList()) }
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFFE9E6DE)).statusBarsPadding().navigationBarsPadding()) {
            val n = sizes?.size
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr(R.string.pdf_preview_title), fontSize = 18.sp, color = CangxiaInk)
                    if (n != null && n > 0) Text(tr(R.string.pdf_preview_count, n), fontSize = 13.sp, color = CangxiaMuted)
                }
                TextButton(onClick = onBack) { Text(tr(R.string.pdf_preview_back)) }
                Button(onClick = onSave, enabled = n != null && n > 0) { Text(tr(R.string.pdf_export)) }
            }
            val pages = sizes
            if (pages == null || pages.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (pages == null) "…" else tr(R.string.pdf_create_failed), color = CangxiaMuted)
                }
            } else {
                // Thumbnails of every page (mixed sizes shown at their own proportions).
                androidx.compose.foundation.lazy.LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().height(96.dp),
                ) {
                    items(pages.size) { i ->
                        val (pw, ph) = pages[i]
                        val thumb by produceState<Bitmap?>(null, file, i) {
                            value = withContext(Dispatchers.IO) { runCatching { renderPdfPage(file, i, 160) }.getOrNull() }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { scope.launch { listState.animateScrollToItem(i) } }) {
                            Box(Modifier.height(76.dp).aspectRatio(pw.toFloat() / ph.coerceAtLeast(1)).shadow(1.dp).background(Color.White)) {
                                thumb?.let { Image(bitmap = androidx.compose.runtime.remember(it) { it.asImageBitmap() }, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize()) }
                            }
                            Text("${i + 1}", fontSize = 11.sp, color = CangxiaMuted)
                        }
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                ) {
                    items(pages.size) { i ->
                        val (pw, ph) = pages[i]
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
                                Box(Modifier.fillMaxWidth().aspectRatio(pw.toFloat() / ph.coerceAtLeast(1)).background(Color.White), contentAlignment = Alignment.Center) {
                                    Text("…", color = CangxiaMuted)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            val label = tr(R.string.pdf_page_n_of, i + 1, pages.size) + if (isLongPdfPage(pw, ph)) " · " + tr(R.string.pdf_page_long) else ""
                            Text(label, fontSize = 12.sp, color = CangxiaMuted)
                        }
                    }
                }
            }
        }
    }
}
