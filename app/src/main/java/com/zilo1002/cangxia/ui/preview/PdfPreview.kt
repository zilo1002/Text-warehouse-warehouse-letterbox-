package com.zilo1002.cangxia.ui.preview

import com.zilo1002.cangxia.ui.theme.CleanDialogWindow
import com.zilo1002.cangxia.ui.theme.ThemeText
import androidx.compose.material3.MaterialTheme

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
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
    /**
     * 2.3.1: a lock that can be given up while waiting — a job whose coroutine was cancelled (the options changed, the
     * sheet closed, the time limit passed) stops waiting at once instead of queueing behind other jobs. Reentrant, so a
     * job may read the PDF it just wrote. Callers run inside `runInterruptible` so cancelling interrupts the thread.
     */
    private val lock = java.util.concurrent.locks.ReentrantLock()

    /** Bumped whenever a newer PDF is wanted: an older live-page job still drawing gives up at its next [checkpoint]. */
    val generation = java.util.concurrent.atomic.AtomicInteger(0)

    fun <T> run(block: () -> T): T {
        lock.lockInterruptibly()
        try { return block() } finally { lock.unlock() }
    }

    /** Called between pages while writing: stops a job whose thread was interrupted (its coroutine was cancelled). */
    fun checkpoint() {
        if (Thread.currentThread().isInterrupted) throw InterruptedException("PDF job cancelled")
    }

    /** Longest a PDF may take to write before the app gives up with a message instead of hanging. */
    const val WRITE_TIMEOUT_MS = 60_000L

    /** Longest the options sheet's live first page may take. */
    const val THUMB_TIMEOUT_MS = 25_000L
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
        PdfRenderer(fd).use { renderer -> renderPageOf(renderer, index, widthPx) }
    }
}

private fun renderPageOf(renderer: PdfRenderer, index: Int, widthPx: Int): Bitmap? =
    if (index !in 0 until renderer.pageCount) null
    else renderer.openPage(index).use { page ->
        // 2.2.6: long pages keep their proportions; very tall ones are drawn narrower (≤ 4000 px tall).
        val ratio = page.height.toFloat() / page.width.coerceAtLeast(1)
        val w = minOf(widthPx, (4000f / ratio).toInt()).coerceAtLeast(60)
        val h = (w * ratio).toInt().coerceIn(1, 4000)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.WHITE)
        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        bmp
    }

/**
 * 2.2.7: what a PDF in the cache was written from — the letter (with its attachments) and the options. The full
 * preview / export reuses the options sheet's live-page PDF when it was written from exactly what is being exported.
 */
internal data class PdfWriteKey(val content: Any?, val options: PdfOptions)

internal fun canReusePdf(written: PdfWriteKey?, wanted: PdfWriteKey, fileExists: Boolean): Boolean =
    fileExists && written != null && written == wanted

/** 2.2.7: the size of a page's thumbnail scaled from its full picture (keeps the proportions). */
internal fun pdfThumbSize(width: Int, height: Int, thumbWidth: Int): Pair<Int, Int> {
    if (width <= 0 || height <= 0) return thumbWidth to thumbWidth
    val w = minOf(thumbWidth, width)
    return w to (height.toLong() * w / width).toInt().coerceAtLeast(1)
}

/**
 * 2.2.7: one PdfRenderer for the whole preview (opened on first use, closed by [close]), every call serialized through
 * [PdfJobs]. Each page is drawn once at [pageWidth]; its thumbnail is scaled down from that picture. Both caches are
 * bounded by bytes, so a long letter never holds every page at once.
 */
internal class PdfPageSource(private val file: File, private val pageWidth: Int = 900, private val thumbWidth: Int = 160) {
    private var fd: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    private var closed = false
    private val budget = (Runtime.getRuntime().maxMemory() / 8).coerceIn(8L shl 20, 64L shl 20).toInt()
    private val pages = object : android.util.LruCache<Int, Bitmap>(budget) {
        override fun sizeOf(key: Int, value: Bitmap) = value.byteCount
    }
    private val thumbs = object : android.util.LruCache<Int, Bitmap>(6 shl 20) {
        override fun sizeOf(key: Int, value: Bitmap) = value.byteCount
    }

    private fun open(): PdfRenderer? {
        if (closed) return null
        renderer?.let { return it }
        val f = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        fd = f
        return PdfRenderer(f).also { renderer = it }
    }

    fun sizes(): List<Pair<Int, Int>> = PdfJobs.run {
        val r = open() ?: return@run emptyList()
        (0 until r.pageCount).map { i -> r.openPage(i).use { it.width to it.height } }
    }

    fun page(index: Int): Bitmap? = PdfJobs.run { pageLocked(index) }

    private fun pageLocked(index: Int): Bitmap? {
        pages.get(index)?.let { return it }
        val r = open() ?: return null
        return renderPageOf(r, index, pageWidth)?.also { pages.put(index, it) }
    }

    fun thumb(index: Int): Bitmap? = PdfJobs.run {
        thumbs.get(index)?.let { return@run it }
        // Scale only when the full page is already cached; otherwise draw at thumbnail size directly instead of
        // rendering the whole 900px page just to shrink it (a long letter's preview strip used to crawl).
        val bmp = pages.get(index)?.let { full ->
            val (w, h) = pdfThumbSize(full.width, full.height, thumbWidth)
            Bitmap.createScaledBitmap(full, w, h, true)
        } ?: open()?.let { renderPageOf(it, index, thumbWidth) }
        bmp?.also { thumbs.put(index, it) }
    }

    fun close() = PdfJobs.run {
        closed = true
        runCatching { renderer?.close() }
        runCatching { fd?.close() }
        renderer = null
        fd = null
        pages.evictAll()
        thumbs.evictAll()
    }
}

/**
 * 2.0.1 PDF 预览: every page full size, each drawn only when it scrolls into view (a long letter never holds all its
 * pages in memory at once). Opened by tapping the thumbnail in the options sheet — 「共 N 页」 at the top, a strip
 * of page thumbnails (tap one to jump to it), each page labelled with its number and whether it is a long page, then 导出.
 */
@Composable
fun PdfPreviewDialog(file: File, onBack: () -> Unit, onSave: () -> Unit) {
    // 2.2.7: one renderer for the dialog's lifetime; each page drawn once, thumbnails scaled from it.
    val source = androidx.compose.runtime.remember(file) { PdfPageSource(file) }
    androidx.compose.runtime.DisposableEffect(source) {
        onDispose { Thread { runCatching { source.close() } }.start() }
    }
    val sizes by produceState<List<Pair<Int, Int>>?>(null, source) {
        value = withContext(Dispatchers.IO) { runCatching { source.sizes() }.getOrDefault(emptyList()) }
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) { CleanDialogWindow();
        Column(Modifier.fillMaxSize().background(Color(0xFFE9E6DE)).statusBarsPadding().navigationBarsPadding()) {
            val n = sizes?.size
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    ThemeText(tr(R.string.pdf_preview_title), fontSize = 18.sp, color = CangxiaInk, backgroundForOutline = Color(0xFFE9E6DE))
                    if (n != null && n > 0) ThemeText(tr(R.string.pdf_preview_count, n), fontSize = 13.sp, color = CangxiaMuted, backgroundForOutline = Color(0xFFE9E6DE))
                }
                TextButton(onClick = onBack) { ThemeText(tr(R.string.pdf_preview_back), backgroundForOutline = Color(0xFFE9E6DE)) }
                Button(onClick = onSave, enabled = n != null && n > 0) { ThemeText(tr(R.string.pdf_export), backgroundForOutline = MaterialTheme.colorScheme.primary) }
            }
            val pages = sizes
            if (pages == null || pages.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ThemeText(if (pages == null) "…" else tr(R.string.pdf_create_failed), color = CangxiaMuted, backgroundForOutline = Color(0xFFE9E6DE))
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
                        val thumb by produceState<Bitmap?>(null, source, i) {
                            value = withContext(Dispatchers.IO) { runCatching { source.thumb(i) }.getOrNull() }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { scope.launch { listState.animateScrollToItem(i) } }) {
                            Box(Modifier.height(76.dp).aspectRatio(pw.toFloat() / ph.coerceAtLeast(1)).shadow(1.dp).background(Color.White)) {
                                thumb?.let { Image(bitmap = androidx.compose.runtime.remember(it) { it.asImageBitmap() }, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize()) }
                            }
                            ThemeText("${i + 1}", fontSize = 11.sp, color = CangxiaMuted, backgroundForOutline = Color(0xFFE9E6DE))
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
                        // 2.3.0: on tablets / landscape a page is shown at most 560 dp wide, centred, not stretched across.
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().wrapContentWidth().widthIn(max = 560.dp)) {
                            val bmp by produceState<Bitmap?>(null, source, i) {
                                value = withContext(Dispatchers.IO) { runCatching { source.page(i) }.getOrNull() }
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
                                    ThemeText("…", color = CangxiaMuted, backgroundForOutline = Color.White)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            val label = tr(R.string.pdf_page_n_of, i + 1, pages.size) + if (isLongPdfPage(pw, ph)) " · " + tr(R.string.pdf_page_long) else ""
                            ThemeText(label, fontSize = 12.sp, color = CangxiaMuted, backgroundForOutline = Color(0xFFE9E6DE))
                        }
                    }
                }
            }
        }
    }
}
