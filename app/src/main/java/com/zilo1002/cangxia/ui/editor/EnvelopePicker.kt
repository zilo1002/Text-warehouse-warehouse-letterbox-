package com.zilo1002.cangxia.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import android.graphics.BitmapFactory
import com.zilo1002.cangxia.data.MediaFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.R
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBackground
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.ui.theme.CangxiaRose
import com.zilo1002.cangxia.ui.theme.CangxiaRoseDeep
import com.zilo1002.cangxia.ui.theme.CangxiaRoseLight

/**
 * The two envelope styles of V1.0.
 * LACE is *inspired by* a white satin envelope with lace trim, pearl beads
 * and a large satin rose — drawn here with plain Compose shapes, no photo,
 * and deliberately simpler than the real thing. It is not a copy.
 */
enum class EnvelopeStyle(val key: String) {
    PLAIN("plain"),
    LACE("lace"),
    CARTOON("cartoon"),
    VINTAGE("vintage"),
    CYBERPUNK("cyberpunk"),
    ;

    companion object {
        fun fromKey(key: String): EnvelopeStyle =
            entries.firstOrNull { it.key == key } ?: PLAIN
    }
}

fun EnvelopeStyle.displayName(): String = when (this) {
    EnvelopeStyle.PLAIN -> "纯白"
    EnvelopeStyle.LACE -> "蕾丝白"
    EnvelopeStyle.CARTOON -> "卡通"
    EnvelopeStyle.VINTAGE -> "复古"
    EnvelopeStyle.CYBERPUNK -> "赛博朋克"
}

/**
 * The envelope itself, drawn with Compose shapes only.
 * Plain: a white card with a simple flap line.
 * Lace: the same card with a scalloped lace edge, a row of pearl beads
 * and a satin rose (concentric petals) in the middle.
 */
private fun envelopeColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color.White)

@Composable
fun EnvelopeArt(
    style: EnvelopeStyle,
    modifier: Modifier = Modifier,
    colorHex: String = "#FFFFFF",
    imageFileName: String = "",
    cropX: Float = 0.5f,
    cropY: Float = 0.5f,
    patternKey: String = "none",
) {
    val context = LocalContext.current
    val envelopeColor = envelopeColor(colorHex)
    val backgroundImage by produceState<ImageBitmap?>(initialValue = null, imageFileName) {
        value = withContext(Dispatchers.IO) {
            if (imageFileName.isBlank()) null else runCatching {
                val file = MediaFiles.file(context, imageFileName)
                if (!file.isFile) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                val maxDimension = maxOf(bounds.outWidth, bounds.outHeight)
                val sampleSize = if (maxDimension > 1200) (maxDimension / 1200).coerceAtLeast(1) else 1
                val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                BitmapFactory.decodeFile(file.absolutePath, options)?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(envelopeColor)
            .border(1.dp, if (style == EnvelopeStyle.VINTAGE) Color(0xFF9A7752) else CangxiaBorder, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        backgroundImage?.let { bitmap ->
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(
                    horizontalBias = (cropX.coerceIn(0f, 1f) * 2f) - 1f,
                    verticalBias = (cropY.coerceIn(0f, 1f) * 2f) - 1f,
                ),
            )
        }
        if (patternKey != "none") {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val ink = if (patternKey == "gold") Color(0xFFC3A35B).copy(alpha = 0.48f) else Color.Black.copy(alpha = 0.13f)
                val step = 18.dp.toPx()
                when (patternKey) {
                    "dots", "floral", "gold" -> {
                        var y = step / 2f
                        while (y < size.height) {
                            var x = step / 2f
                            while (x < size.width) {
                                drawCircle(ink, radius = if (patternKey == "floral") 2.dp.toPx() else 1.2.dp.toPx(), center = Offset(x, y))
                                if (patternKey == "floral") {
                                    drawCircle(ink.copy(alpha = 0.55f), radius = 3.dp.toPx(), center = Offset(x + 3.dp.toPx(), y - 2.dp.toPx()))
                                }
                                x += step
                            }
                            y += step
                        }
                    }
                    "grid", "linen" -> {
                        var p = 0f
                        while (p <= size.width) { drawLine(ink, Offset(p, 0f), Offset(p, size.height), 0.7.dp.toPx()); p += step }
                        p = 0f
                        while (p <= size.height) { drawLine(ink, Offset(0f, p), Offset(size.width, p), 0.7.dp.toPx()); p += step }
                    }
                    "waves" -> {
                        var y = step
                        while (y < size.height) {
                            var x = 0f
                            var last = Offset(0f, y)
                            while (x <= size.width) {
                                val point = Offset(x, y + kotlin.math.sin(x / step) * 3.dp.toPx())
                                drawLine(ink, last, point, 1.dp.toPx())
                                last = point
                                x += 2.dp.toPx()
                            }
                            y += step
                        }
                    }
                    "stars" -> {
                        var y = step / 2f
                        while (y < size.height) {
                            var x = step / 2f
                            while (x < size.width) {
                                drawLine(ink, Offset(x - 3.dp.toPx(), y), Offset(x + 3.dp.toPx(), y), 1.dp.toPx())
                                drawLine(ink, Offset(x, y - 3.dp.toPx()), Offset(x, y + 3.dp.toPx()), 1.dp.toPx())
                                x += step * 1.5f
                            }
                            y += step * 1.5f
                        }
                    }
                }
            }
        }
        when (style) {
            EnvelopeStyle.PLAIN, EnvelopeStyle.CARTOON, EnvelopeStyle.VINTAGE, EnvelopeStyle.CYBERPUNK -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val flap = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w / 2f, h * 0.55f)
                        lineTo(w, 0f)
                    }
                    val lineColor = when (style) {
                        EnvelopeStyle.CARTOON -> Color(0xFF597A57)
                        EnvelopeStyle.VINTAGE -> Color(0xFF8A6845)
                        EnvelopeStyle.CYBERPUNK -> Color(0xFF00A9B7)
                        else -> CangxiaBorder
                    }
                    drawPath(flap, color = lineColor, style = Stroke(width = 2.dp.toPx()))
                    if (style == EnvelopeStyle.CYBERPUNK) {
                        // Restrained neon corner marks make this variant distinct without reducing legibility.
                        val accent = Color(0xFFB23DAA)
                        drawLine(accent, Offset(w * .08f, h * .78f), Offset(w * .28f, h * .78f), 2.dp.toPx())
                        drawLine(accent, Offset(w * .72f, h * .78f), Offset(w * .92f, h * .78f), 2.dp.toPx())
                    } else if (style == EnvelopeStyle.VINTAGE) {
                        drawCircle(Color(0xFFB18A5A), 3.dp.toPx(), Offset(w * .16f, h * .78f))
                        drawCircle(Color(0xFFB18A5A), 3.dp.toPx(), Offset(w * .84f, h * .78f))
                    } else if (style == EnvelopeStyle.CARTOON) {
                        drawCircle(Color(0xFFFFB84D), 5.dp.toPx(), Offset(w * .2f, h * .76f))
                        drawCircle(Color(0xFF78B9D0), 5.dp.toPx(), Offset(w * .8f, h * .76f))
                    }
                    drawCircle(
                        color = if (style == EnvelopeStyle.CYBERPUNK) Color(0xFF00A9B7) else CangxiaAccent,
                        radius = 7.dp.toPx(),
                        center = Offset(w / 2f, h * 0.55f),
                    )
                }
            }
            EnvelopeStyle.LACE -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Scalloped lace edge along the top and bottom.
                    val scallopR = 7.dp.toPx()
                    var x = scallopR
                    while (x < w) {
                        drawCircle(
                            color = CangxiaRoseLight,
                            radius = scallopR,
                            center = Offset(x, 0f),
                        )
                        drawCircle(
                            color = CangxiaRoseLight,
                            radius = scallopR,
                            center = Offset(x, h),
                        )
                        x += scallopR * 2f
                    }
                    // Row of pearl beads under the top edge.
                    val beadR = 3.dp.toPx()
                    var bx = w * 0.12f
                    while (bx < w * 0.88f) {
                        drawCircle(
                            color = Color.White,
                            radius = beadR,
                            center = Offset(bx, h * 0.18f),
                        )
                        drawCircle(
                            color = CangxiaBorder,
                            radius = beadR,
                            center = Offset(bx, h * 0.18f),
                            style = Stroke(width = 1.dp.toPx()),
                        )
                        bx += beadR * 4f
                    }
                    // Satin rose: concentric petals in the middle.
                    val cx = w / 2f
                    val cy = h * 0.52f
                    drawCircle(color = CangxiaRoseLight, radius = 26.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = CangxiaRose, radius = 18.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = CangxiaRoseDeep, radius = 10.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = CangxiaAccent, radius = 4.dp.toPx(), center = Offset(cx, cy))
                }
            }
        }
    }
}

@Composable
fun EnvelopePickerScreen(
    onEnvelopeSelected: (EnvelopeStyle) -> Unit,
    onBack: () -> Unit,
) {
    val styles = listOf(
        EnvelopeStyle.PLAIN to "纯白信封，线条简洁",
        EnvelopeStyle.LACE to "蕾丝边、珍珠与缎面玫瑰",
        EnvelopeStyle.CARTOON to "轻快的彩色装饰",
        EnvelopeStyle.VINTAGE to "复古纸感与暖金细节",
        EnvelopeStyle.CYBERPUNK to "克制的霓虹线条",
    )
    Scaffold(
        containerColor = CangxiaBackground,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = CangxiaInk,
                    )
                }
                Text(
                    text = stringResource(R.string.envelope_title),
                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                    color = CangxiaInk,
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            items(styles) { (style, description) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onEnvelopeSelected(style) }
                        .padding(0.dp),
                ) {
                    EnvelopeArt(
                        style = style,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = style.displayName(),
                            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                            color = CangxiaInk,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = description,
                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                            color = CangxiaMuted,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            item {
                // A little breathing room at the bottom.
                Spacer(modifier = Modifier.height(16.dp))
                Box(modifier = Modifier.size(1.dp))
            }
        }
    }
}
