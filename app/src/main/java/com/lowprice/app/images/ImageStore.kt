package com.lowprice.app.images

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CropRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
)

/**
 * Copies picked photos into app-private storage, so no storage permission and no
 * long-lived content URI permission are required.
 */
class ImageStore(private val context: Context) {

    private val imageDir: File
        get() = File(context.filesDir, "product_images").apply { if (!exists()) mkdirs() }

    private val thumbDir: File
        get() = File(context.filesDir, "product_thumbs").apply { if (!exists()) mkdirs() }

    suspend fun loadForCrop(uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        decodeSampled(uri)
    }

    suspend fun saveCrop(source: Bitmap, crop: CropRect): String = withContext(Dispatchers.IO) {
        val left = crop.left.coerceIn(0, source.width - 1)
        val top = crop.top.coerceIn(0, source.height - 1)
        val width = crop.width.coerceIn(1, source.width - left)
        val height = crop.height.coerceIn(1, source.height - top)
        val cropped = Bitmap.createBitmap(source, left, top, width, height)

        val maxSide = 1024
        val scaled = if (cropped.width > maxSide || cropped.height > maxSide) {
            val ratio = maxSide.toFloat() / maxOf(cropped.width, cropped.height)
            Bitmap.createScaledBitmap(
                cropped,
                (cropped.width * ratio).toInt().coerceAtLeast(1),
                (cropped.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            cropped
        }

        val file = File(imageDir, "product_${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { output ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 88, output)
        }
        writeThumbnail(scaled, File(thumbDir, file.name))
        if (scaled !== cropped) scaled.recycle()
        if (cropped !== source) cropped.recycle()
        file.absolutePath
    }

    suspend fun ensureThumbnails() = withContext(Dispatchers.IO) {
        imageDir.listFiles()?.forEach { source ->
            if (!source.isFile || source.extension.lowercase() !in setOf("jpg", "jpeg", "png", "webp")) {
                return@forEach
            }
            val target = File(thumbDir, source.name)
            if (target.exists()) return@forEach
            runCatching { writeThumbnailFromFile(source, target) }
        }
    }

    private fun writeThumbnailFromFile(source: File, target: File) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return
        var sample = 1
        while (bounds.outWidth / sample > 640 || bounds.outHeight / sample > 640) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = BitmapFactory.decodeFile(source.absolutePath, options) ?: return
        writeThumbnail(bitmap, target)
        bitmap.recycle()
    }

    private fun writeThumbnail(source: Bitmap, target: File) {
        val maxSide = 320
        val ratio = minOf(1f, maxSide.toFloat() / maxOf(source.width, source.height))
        val thumb = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * ratio).toInt().coerceAtLeast(1),
                (source.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }
        target.parentFile?.mkdirs()
        FileOutputStream(target).use { output ->
            thumb.compress(Bitmap.CompressFormat.JPEG, 82, output)
        }
        if (thumb !== source) thumb.recycle()
    }

    suspend fun delete(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext
        val file = File(path)
        val root = imageDir.canonicalFile
        val target = runCatching { file.canonicalFile }.getOrNull()
        if (target != null && target.parentFile == root && target.exists()) {
            target.delete()
            File(thumbDir, target.name).delete()
        }
    }

    companion object {
        /** Derives the cached 320px thumbnail path for a full-size product image. */
        fun thumbnailPath(path: String): String {
            val file = File(path)
            return File(File(file.parentFile?.parentFile, "product_thumbs"), file.name).absolutePath
        }
    }

    private fun decodeSampled(uri: Uri): Bitmap {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "无法读取这张图片" }

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 2048 || bounds.outHeight / sampleSize > 2048) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: error("无法读取这张图片")

        val orientation = resolver.openInputStream(uri)?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        return applyOrientation(decoded, orientation)
    }

    private fun applyOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }
}
