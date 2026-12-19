package io.github.stableboy1.cookbook.platform

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.roundToInt

actual suspend fun cropPhoto(path: String, crop: CropRect): String? = withContext(Dispatchers.IO) {
    runCatching {
        val source = File(path)
        // Photos in app storage are already upright and at most 1600 px (see PhotoProcessor).
        val bitmap = BitmapFactory.decodeFile(source.absolutePath) ?: return@runCatching null
        val x = (crop.left * bitmap.width).roundToInt().coerceIn(0, bitmap.width - 1)
        val y = (crop.top * bitmap.height).roundToInt().coerceIn(0, bitmap.height - 1)
        val w = (crop.width * bitmap.width).roundToInt().coerceIn(1, bitmap.width - x)
        val h = (crop.height * bitmap.height).roundToInt().coerceIn(1, bitmap.height - y)
        val cropped = Bitmap.createBitmap(bitmap, x, y, w, h)
        val file = File(source.parentFile, "${UUID.randomUUID()}.jpg")
        FileOutputStream(file).use { cropped.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        if (cropped !== bitmap) cropped.recycle()
        bitmap.recycle()
        file.absolutePath
    }.getOrNull()
}

actual suspend fun avatarJpeg(path: String): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        val bitmap = BitmapFactory.decodeFile(path) ?: return@runCatching null
        val side = 512
        val scaled = if (bitmap.width > side || bitmap.height > side) {
            val scale = side.toFloat() / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).roundToInt(), (bitmap.height * scale).roundToInt(), true)
        } else {
            bitmap
        }
        val out = java.io.ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        if (scaled !== bitmap) scaled.recycle()
        bitmap.recycle()
        out.toByteArray()
    }.getOrNull()
}

actual suspend fun shareJpeg(path: String): ByteArray? = withContext(Dispatchers.IO) {
    runCatching {
        val file = java.io.File(path)
        if (!file.exists()) return@runCatching null
        if (file.length() <= 2_000_000) return@runCatching file.readBytes()
        val bitmap = BitmapFactory.decodeFile(path) ?: return@runCatching null
        val out = java.io.ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, out)
        bitmap.recycle()
        out.toByteArray().takeIf { it.size <= 2_000_000 }
    }.getOrNull()
}

actual suspend fun storePhotoBytes(bytes: ByteArray): String? = runCatching {
    PhotoProcessor.import(AppContext.get()) { java.io.ByteArrayInputStream(bytes) }
}.getOrNull()
