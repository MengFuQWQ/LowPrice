package com.lowprice.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalMall
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.lowprice.app.domain.Platform
import com.lowprice.app.images.ImageStore
import java.io.File

@Composable
fun ProductImage(
    path: String?,
    platform: Platform,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    decodeSize: Dp = 160.dp,
    useThumbnail: Boolean = false
) {
    val shape = RoundedCornerShape(cornerRadius)
    var failed by remember(path) { mutableStateOf(false) }
    var useOriginal by remember(path) { mutableStateOf(false) }
    val context = LocalContext.current
    val sizePx = with(LocalDensity.current) { decodeSize.roundToPx() }
    val thumbnail = remember(path) { path?.let { ImageStore.thumbnailPath(it) } }
    val model = remember(path, thumbnail, sizePx, context, useOriginal) {
        val requestPath = if (useThumbnail && !useOriginal) thumbnail ?: path else path
        requestPath?.let {
            ImageRequest.Builder(context)
                .data(File(it))
                .size(sizePx)
                .memoryCacheKey(it)
                .diskCacheKey(it)
                .crossfade(false)
                .build()
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(platform.accent.copy(alpha = 0.09f)),
        contentAlignment = Alignment.Center
    ) {
        if (model != null && !failed) {
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                onError = {
                    if (useThumbnail && !useOriginal) useOriginal = true else failed = true
                }
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.LocalMall,
                contentDescription = null,
                tint = platform.accent.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxSize(0.35f)
            )
        }
    }
}

@Composable
fun ProductImagePlaceholder(
    platform: Platform,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    tint: Color = platform.accent
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(platform.accent.copy(alpha = 0.09f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.LocalMall,
            contentDescription = null,
            tint = tint.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxSize(0.35f)
        )
    }
}
