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
import androidx.compose.ui.Alignment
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
    ;

    companion object {
        fun fromKey(key: String): EnvelopeStyle =
            entries.firstOrNull { it.key == key } ?: PLAIN
    }
}

fun EnvelopeStyle.displayName(): String = when (this) {
    EnvelopeStyle.PLAIN -> "纯白"
    EnvelopeStyle.LACE -> "蕾丝白"
}

/**
 * The envelope itself, drawn with Compose shapes only.
 * Plain: a white card with a simple flap line.
 * Lace: the same card with a scalloped lace edge, a row of pearl beads
 * and a satin rose (concentric petals) in the middle.
 */
@Composable
fun EnvelopeArt(
    style: EnvelopeStyle,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CangxiaPaper)
            .border(1.dp, CangxiaBorder, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        when (style) {
            EnvelopeStyle.PLAIN -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val flap = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w / 2f, h * 0.55f)
                        lineTo(w, 0f)
                    }
                    drawPath(flap, color = CangxiaBorder, style = Stroke(width = 2.dp.toPx()))
                    drawCircle(
                        color = CangxiaAccent,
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
        EnvelopeStyle.PLAIN to Pair(R.string.envelope_plain, R.string.envelope_plain_desc),
        EnvelopeStyle.LACE to Pair(R.string.envelope_lace, R.string.envelope_lace_desc),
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
            items(styles) { (style, texts) ->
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
                            text = stringResource(texts.first),
                            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                            color = CangxiaInk,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(texts.second),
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
