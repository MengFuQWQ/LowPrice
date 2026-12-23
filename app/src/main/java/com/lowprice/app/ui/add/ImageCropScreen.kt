package com.lowprice.app.ui.add

import android.app.Activity
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.compose.foundation.gestures.detectTransformGestures
import com.lowprice.app.images.CropRect
import com.lowprice.app.images.ImageStore
import com.lowprice.app.ui.theme.Champagne
import com.lowprice.app.ui.theme.MutedInk
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val CropBackground = Color(0xFF1B1A19)

@Composable
fun ImageCropScreen(
    uri: Uri,
    imageStore: ImageStore,
    onCancel: () -> Unit,
    onCropped: (String) -> Unit
) {
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var loadError by remember(uri) { mutableStateOf<String?>(null) }
    var cropRect by remember { mutableStateOf<CropRect?>(null) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    LaunchedEffect(uri) {
        runCatching { imageStore.loadForCrop(uri) }
            .onSuccess { bitmap = it }
            .onFailure { loadError = it.message ?: "无法读取图片" }
    }

    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        if (controller != null) controller.isAppearanceLightStatusBars = false
        onDispose {
            if (controller != null && previous != null) {
                controller.isAppearanceLightStatusBars = previous
            }
        }
    }

    // The bitmap is owned by this composable and released by GC. Do not recycle it
    // on dispose: the effect can re-run when `bitmap` changes and would free the
    // bitmap that Canvas is still drawing.
    BackHandler(enabled = !saving) { onCancel() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CropBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onCancel) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "取消",
                    tint = Color.White
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "调整图片",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
            Spacer(Modifier.weight(1f))
            if (saving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = Champagne,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(16.dp))
            } else {
                TextButton(
                    onClick = {
                        val source = bitmap ?: return@TextButton
                        val rect = cropRect ?: return@TextButton
                        saving = true
                        saveError = null
                        scope.launch {
                            runCatching { imageStore.saveCrop(source, rect) }
                                .onSuccess(onCropped)
                                .onFailure { saveError = it.message ?: "保存图片失败" }
                            saving = false
                        }
                    },
                    enabled = bitmap != null && cropRect != null
                ) {
                    Text(
                        text = "完成",
                        style = MaterialTheme.typography.titleSmall,
                        color = Champagne
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            when {
                bitmap != null -> {
                    CropViewport(
                        bitmap = bitmap!!,
                        onRectChanged = { cropRect = it }
                    )
                }

                loadError != null -> {
                    Text(
                        text = loadError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE7A7A0)
                    )
                }

                else -> {
                    CircularProgressIndicator(color = Champagne, strokeWidth = 2.dp)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "双指缩放 · 拖动调整画面",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.62f)
            )
            if (saveError != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = saveError!!,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFE7A7A0)
                )
            }
        }
    }
}

@Composable
private fun CropViewport(
    bitmap: Bitmap,
    onRectChanged: (CropRect) -> Unit
) {
    val density = LocalDensity.current
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    var viewportPx by remember { mutableFloatStateOf(0f) }
    var measuredViewport by remember { mutableStateOf(IntSize.Zero) }
    var scale by remember(bitmap) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap) { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { measuredViewport = it },
        contentAlignment = Alignment.Center
    ) {
        // Use the measured parent size so the crop frame is always square, even
        // when the dialog gives us less height than width.
        val sidePx = when {
            measuredViewport.width > 0 && measuredViewport.height > 0 ->
                min(measuredViewport.width, measuredViewport.height).toFloat()
            else -> min(constraints.maxWidth, constraints.maxHeight).toFloat()
        }
        val sideDp = with(density) { sidePx.toDp() }
        val baseScale = max(sidePx / image.width, sidePx / image.height)
        val totalScale = baseScale * scale
        val imageWidth = image.width * totalScale
        val imageHeight = image.height * totalScale
        val clampedOffset = clampOffset(offset, imageWidth, imageHeight, sidePx)
        val left = (sidePx - imageWidth) / 2f + clampedOffset.x
        val top = (sidePx - imageHeight) / 2f + clampedOffset.y

        LaunchedEffect(scale, clampedOffset, sidePx) {
            if (sidePx <= 0f || totalScale <= 0f) return@LaunchedEffect
            val sourceLeft = ((0f - left) / totalScale).roundToInt().coerceIn(0, bitmap.width - 1)
            val sourceTop = ((0f - top) / totalScale).roundToInt().coerceIn(0, bitmap.height - 1)
            val sourceSize = (sidePx / totalScale).roundToInt()
                .coerceIn(1, min(bitmap.width - sourceLeft, bitmap.height - sourceTop))
            onRectChanged(
                CropRect(
                    left = sourceLeft,
                    top = sourceTop,
                    width = sourceSize,
                    height = sourceSize
                )
            )
        }

        Canvas(
            modifier = Modifier
                .size(sideDp)
                .clipToBounds()
                .onSizeChanged { viewportPx = it.width.toFloat() }
                .pointerInput(bitmap, sidePx) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val previous = scale
                        val next = (previous * zoom).coerceIn(1f, 5f)
                        val ratio = next / previous
                        val center = Offset(sidePx / 2f, sidePx / 2f)
                        val anchor = centroid - center - offset
                        val candidate = offset + pan - anchor * (ratio - 1f)
                        scale = next
                        val nextWidth = bitmap.width * baseScale * next
                        val nextHeight = bitmap.height * baseScale * next
                        offset = clampOffset(candidate, nextWidth, nextHeight, sidePx)
                    }
                }
        ) {
            drawImage(
                image = image,
                dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                dstSize = IntSize(imageWidth.roundToInt(), imageHeight.roundToInt()),
                filterQuality = FilterQuality.High
            )

            // Rule-of-thirds guides, a hairline frame and champagne corner marks.
            val third = size.width / 3f
            for (index in 1..2) {
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(third * index, 0f),
                    end = Offset(third * index, size.height),
                    strokeWidth = 1f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(0f, third * index),
                    end = Offset(size.width, third * index),
                    strokeWidth = 1f
                )
            }
            drawRect(
                color = Color.White.copy(alpha = 0.42f),
                style = Stroke(width = 1.dp.toPx())
            )
            val corner = 24.dp.toPx()
            val stroke = 3.dp.toPx()
            val w = size.width
            val h = size.height
            val gold = Champagne.copy(alpha = 0.95f)
            // top-left
            drawLine(gold, Offset(0f, 0f), Offset(corner, 0f), stroke)
            drawLine(gold, Offset(0f, 0f), Offset(0f, corner), stroke)
            // top-right
            drawLine(gold, Offset(w, 0f), Offset(w - corner, 0f), stroke)
            drawLine(gold, Offset(w, 0f), Offset(w, corner), stroke)
            // bottom-left
            drawLine(gold, Offset(0f, h), Offset(corner, h), stroke)
            drawLine(gold, Offset(0f, h), Offset(0f, h - corner), stroke)
            // bottom-right
            drawLine(gold, Offset(w, h), Offset(w - corner, h), stroke)
            drawLine(gold, Offset(w, h), Offset(w, h - corner), stroke)
        }
    }
}

private fun clampOffset(offset: Offset, imageWidth: Float, imageHeight: Float, side: Float): Offset {
    val maxX = max(0f, (imageWidth - side) / 2f)
    val maxY = max(0f, (imageHeight - side) / 2f)
    return Offset(
        x = offset.x.coerceIn(-maxX, maxX),
        y = offset.y.coerceIn(-maxY, maxY)
    )
}
