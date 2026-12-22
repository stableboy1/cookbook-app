package io.github.stableboy1.cookbook.platform

import android.net.Uri
import android.os.Build
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

// The text reader is left out for x86 (emulators), to keep the download small.
actual val canReadPageText: Boolean = Build.SUPPORTED_ABIS.firstOrNull()?.startsWith("arm") == true

/** ML Kit text recognition (Latin script: English, Dutch, …), fully on the phone. */
actual suspend fun readPageText(path: String): List<TextBlock>? {
    val context = AppContext.get()
    val image = withContext(Dispatchers.IO) {
        runCatching { InputImage.fromFilePath(context, Uri.fromFile(File(path))) }.getOrNull()
    } ?: return null
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    return try {
        val text = suspendCancellableCoroutine<com.google.mlkit.vision.text.Text?> { cont ->
            recognizer.process(image)
                .addOnSuccessListener { cont.resume(it) }
                .addOnFailureListener { cont.resume(null) }
        } ?: return null
        text.textBlocks.mapNotNull { block ->
            val box = block.boundingBox ?: return@mapNotNull null
            TextBlock(
                lines = block.lines.map { line ->
                    val lb = line.boundingBox
                    TextLine(line.text, (lb?.left ?: box.left).toFloat(), (lb?.right ?: box.right).toFloat())
                },
                left = box.left.toFloat(),
                top = box.top.toFloat(),
                right = box.right.toFloat(),
                bottom = box.bottom.toFloat(),
            )
        }
    } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        null
    } finally {
        recognizer.close()
    }
}

actual suspend fun recipePhotoFromScan(path: String): String? =
    PhotoProcessor.import(AppContext.get()) { File(path).takeIf { it.exists() }?.inputStream() }
