package io.github.stableboy1.cookbook.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import kotlin.math.max

/** Scales a photo to at most [MAX_SIDE] px on its longest side, fixes rotation, and saves it as JPEG. */
object PhotoProcessor {
    private const val MAX_SIDE = 1600
    private const val JPEG_QUALITY = 85

    fun photosDir(context: Context): File = File(context.filesDir, "photos").apply { mkdirs() }

    /** [open] must return a fresh stream on every call. Returns the saved file path, or null. */
    suspend fun import(context: Context, maxSide: Int = MAX_SIDE, open: () -> InputStream?): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val width = bounds.outWidth
            val height = bounds.outHeight
            if (width <= 0 || height <= 0) return@runCatching null

            var sample = 1
            while (max(width, height) / (sample * 2) >= maxSide) sample *= 2

            val decoded = open()?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching null

            val orientation = runCatching {
                open()?.use {
                    ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                }
            }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

            val matrix = Matrix()
            val longest = max(decoded.width, decoded.height)
            if (longest > maxSide) {
                val scale = maxSide.toFloat() / longest
                matrix.postScale(scale, scale)
            }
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
            }
            val result = if (matrix.isIdentity) {
                decoded
            } else {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            }

            val file = File(photosDir(context), "${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { out -> result.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out) }
            if (result !== decoded) result.recycle()
            decoded.recycle()
            file.absolutePath
        }.getOrNull()
    }
}
