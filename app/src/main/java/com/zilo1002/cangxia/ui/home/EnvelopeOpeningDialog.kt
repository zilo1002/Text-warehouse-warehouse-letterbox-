package com.zilo1002.cangxia.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.editor.EnvelopeArt
import com.zilo1002.cangxia.ui.editor.EnvelopeStyle
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.util.formatDateTime

@Composable
fun EnvelopeOpeningDialog(note: Note, stage: Int, onStageChange: (Int) -> Unit, onClose: () -> Unit, onRead: () -> Unit) {
    val envelopeScale by animateFloatAsState(if (stage == 0) .94f else if (stage == 1) .86f else .38f, tween(520), label = "envelope-scale")
    val envelopeY by animateFloatAsState(if (stage == 0) 12f else if (stage == 1) -8f else -24f, tween(520), label = "envelope-float")
    val paperLift by animateFloatAsState(if (stage == 0) 46f else if (stage == 1) -36f else -190f, tween(560), label = "letter-lift")
    val flapAngle by animateFloatAsState(if (stage == 0) 0f else if (stage == 1) -112f else -178f, tween(560), label = "flap-open")
    val pageReveal by animateFloatAsState(if (stage == 2) 1f else 0f, tween(650), label = "page-reveal")
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xEE28241F))) {
            if (stage < 2) {
                Column(
                    Modifier.align(Alignment.Center).fillMaxWidth(.88f).graphicsLayer {
                        scaleX = envelopeScale; scaleY = envelopeScale; translationY = envelopeY
                    }.clickable { onStageChange((stage + 1).coerceAtMost(2)) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.fillMaxWidth(.74f).height(185.dp).graphicsLayer { translationY = paperLift; alpha = if (stage == 0) .45f else 1f }
                        .shadow(12.dp, RoundedCornerShape(5.dp)).background(Color(0xFFFFFCF5)).padding(18.dp)) {
                        Column {
                            Text(formatDateTime(note.createdAt), color = CangxiaMuted, style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(12.dp))
                            Text(note.title.ifBlank { "一封信" }, color = CangxiaInk, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(8.dp))
                            Text(note.body, color = CangxiaInk, maxLines = 4, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(205.dp)) {
                        EnvelopeArt(
                            style = EnvelopeStyle.fromKey(note.envelopeStyle),
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)),
                            colorHex = note.envelopeColorHex,
                            imageFileName = note.envelopeBackgroundPath,
                            cropX = note.envelopeCropX,
                            cropY = note.envelopeCropY,
                            patternKey = note.envelopePatternKey,
                        )
                        // The raised triangular flap visibly rotates open on the second tap.
                        Canvas(Modifier.fillMaxWidth().height(112.dp).align(Alignment.TopCenter).graphicsLayer {
                            rotationX = flapAngle; cameraDistance = 18 * density
                            transformOrigin = TransformOrigin(.5f, 0f)
                        }) {
                            val flap = Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2f, size.height * .92f); close() }
                            drawPath(flap, color = runCatching { Color(android.graphics.Color.parseColor(note.envelopeColorHex)) }.getOrDefault(CangxiaPaper), style = Fill)
                            drawLine(Color(0x887D6B55), Offset(0f, 0f), Offset(size.width / 2f, size.height * .92f), 2.dp.toPx())
                            drawLine(Color(0x887D6B55), Offset(size.width, 0f), Offset(size.width / 2f, size.height * .92f), 2.dp.toPx())
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(if (stage == 0) "信封浮到中央 · 再点一下半开" else "信封已半开 · 再点一下展开", color = Color.White.copy(alpha = .86f), style = MaterialTheme.typography.labelMedium)
                }
            }
            if (stage == 2) {
                Column(Modifier.fillMaxSize().graphicsLayer { alpha = pageReveal; scaleX = .84f + .16f * pageReveal; scaleY = .84f + .16f * pageReveal }
                    .background(Color(0xFFFFFCF5)).clickable { onRead() }.padding(horizontal = 24.dp, vertical = 28.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("信笺已展开", color = CangxiaMuted, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                        IconButton(onClick = onRead) { Icon(Icons.Default.Edit, contentDescription = "继续编辑", tint = CangxiaInk) }
                    }
                    Text(formatDateTime(note.createdAt), style = MaterialTheme.typography.labelMedium, color = CangxiaMuted)
                    Spacer(Modifier.height(16.dp))
                    Text(note.title.ifBlank { "未命名" }, style = MaterialTheme.typography.headlineSmall, color = CangxiaInk)
                    Spacer(Modifier.height(16.dp))
                    Text(note.body, style = MaterialTheme.typography.bodyLarge, color = CangxiaInk)
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(48.dp)) {
                Icon(Icons.Default.Close, contentDescription = "返回信桶", tint = Color.White)
            }
        }
    }
}
