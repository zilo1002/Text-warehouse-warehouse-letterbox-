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
import androidx.compose.runtime.DisposableEffect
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

/** 2.0.0: the exported PDF's pages as pictures (off the main thread), at most [maxPages]. */
internal fun renderPdfPages(file: File, widthPx: Int, maxPages: Int = 30): List<Bitmap> {
    val out = ArrayList<Bitmap>()
    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
        PdfRenderer(fd).use { renderer ->
            for (i in 0 until minOf(renderer.pageCount, maxPages)) {
                renderer.openPage(i).use { page ->
                    val h = (widthPx.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(widthPx, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(android.graphics.Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    out += bmp
                }
            }
        }
    }
    return out
}

/**
 * 2.0.0 PDF 预览: the PDF as it will be saved, page by page; 保存 picks where to save it, 返回修改 goes back to the
 * options.
 */
@Composable
fun PdfPreviewDialog(file: File, onBack: () -> Unit, onSave: () -> Unit) {
    val pages by produceState<List<Bitmap>?>(null, file) {
        value = withContext(Dispatchers.IO) { runCatching { renderPdfPages(file, 1080) }.getOrDefault(emptyList()) }
    }
    DisposableEffect(pages) { onDispose { pages?.forEach { it.recycle() } } }
    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(0xFFE9E6DE)).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr(R.string.pdf_preview_title), fontSize = 18.sp, color = CangxiaInk, modifier = Modifier.weight(1f))
                TextButton(onClick = onBack) { Text(tr(R.string.pdf_preview_back)) }
                Button(onClick = onSave) { Text(tr(R.string.save)) }
            }
            val list = pages
            if (list == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("…", color = CangxiaMuted) }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                ) {
                    items(list.size) { i ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Image(
                                bitmap = list[i].asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth().shadow(3.dp).background(Color.White),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("${i + 1} / ${list.size}", fontSize = 12.sp, color = CangxiaMuted)
                        }
                    }
                }
            }
        }
    }
}
