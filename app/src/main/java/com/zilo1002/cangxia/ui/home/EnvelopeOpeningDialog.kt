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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zilo1002.cangxia.data.Note
import com.zilo1002.cangxia.ui.theme.CangxiaInk
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.CangxiaPaper
import com.zilo1002.cangxia.util.formatDateTime

internal fun envelopeOpeningStageShowsPage(stage: Int): Boolean = stage >= 2

@Composable
fun EnvelopeOpeningDialog(note: Note, stage: Int, onStageChange: (Int) -> Unit, onClose: () -> Unit, onRead: () -> Unit) {
    val envelopeScale by animateFloatAsState(if (stage == 0) .94f else if (stage == 1) .86f else .38f, tween(520), label = "envelope-scale")
    val envelopeY by animateFloatAsState(if (stage == 0) 12f else if (stage == 1) -8f else -24f, tween(520), label = "envelope-float")
    val flapAngle by animateFloatAsState(if (stage == 1) -112f else 0f, tween(560), label = "flap-open")
    val pageReveal by animateFloatAsState(if (stage == 2) 1f else 0f, tween(650), label = "page-reveal")
    val envelopeTint = rememberEnvelopeStackTint(note)
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color(0xEE28241F))) {
            if (!envelopeOpeningStageShowsPage(stage)) {
                // The staged envelope is intentionally opaque: neither paper nor note text
                // is composed until the full-screen stage, even while the flap animates.
                Box(
                    Modifier.align(Alignment.Center).fillMaxWidth(.76f).height(210.dp)
                        .graphicsLayer { scaleX = envelopeScale; scaleY = envelopeScale; translationY = envelopeY }
                        .clickable { onStageChange((stage + 1).coerceAtMost(2)) },
                    contentAlignment = Alignment.Center,
                ) {
                    StackEnvelopeArt(tintHex = envelopeTint, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)))
                    if (stage == 1) {
                        Canvas(Modifier.fillMaxWidth().height(112.dp).align(Alignment.TopCenter).graphicsLayer {
                            rotationX = flapAngle; cameraDistance = 18 * density
                            transformOrigin = TransformOrigin(.5f, 0f)
                        }) {
                            val flap = Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2f, size.height * .92f); close() }
                            drawPath(flap, color = envelopeStackColor(envelopeTint), style = Fill)
                            drawLine(Color(0x887D6B55), Offset(0f, 0f), Offset(size.width / 2f, size.height * .92f), 2.dp.toPx())
                            drawLine(Color(0x887D6B55), Offset(size.width, 0f), Offset(size.width / 2f, size.height * .92f), 2.dp.toPx())
                        }
                    }
                }
            }
            if (envelopeOpeningStageShowsPage(stage)) {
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
