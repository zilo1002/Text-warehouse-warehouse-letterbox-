package com.zilo1002.cangxia.ui.home

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zilo1002.cangxia.data.MediaFiles
import com.zilo1002.cangxia.ui.theme.CangxiaAccent
import com.zilo1002.cangxia.ui.theme.CangxiaBorder
import com.zilo1002.cangxia.ui.theme.CangxiaMuted
import com.zilo1002.cangxia.ui.theme.ThemeText
import com.zilo1002.cangxia.util.tr
import com.zilo1002.cangxia.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The same locally chosen profile picture (or signature initial placeholder) for Moments and the drawer. */
@Composable
internal fun ProfileAvatar(
    author: String,
    fileName: String?,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, fileName) {
        value = if (fileName.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val file = MediaFiles.file(context, fileName)
                if (!file.isFile) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
                BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
            }.getOrNull()
        }
    }
    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Box(
        modifier.size(size).then(clickableModifier).clip(CircleShape).background(Color(0xFFE7E9E3)).border(1.dp, CangxiaBorder, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap!!, contentDescription = author, modifier = Modifier.matchParentSize().clip(CircleShape), contentScale = ContentScale.Crop)
        } else {
            ThemeText(avatarInitial(author).ifBlank { tr(R.string.feed_default_author) }, color = CangxiaAccent, modifier = Modifier, backgroundForOutline = Color(0xFFE7E9E3))
        }
    }
}
