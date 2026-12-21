package io.github.stableboy1.cookbook.platform

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import java.io.File

@Composable
actual fun rememberPhotoPicker(onPhoto: (String) -> Unit, onError: () -> Unit, maxSide: Int): PhotoPicker {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val currentOnPhoto by rememberUpdatedState(onPhoto)
    val currentOnError by rememberUpdatedState(onError)
    // Survives the activity being recreated while the camera app is open.
    val pendingCapture = rememberSaveable { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val path = pendingCapture.value
        pendingCapture.value = null
        if (path == null) return@rememberLauncherForActivityResult
        val capture = File(path)
        if (!success) {
            capture.delete()
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val saved = PhotoProcessor.import(context, maxSide) { capture.takeIf { it.exists() }?.inputStream() }
            capture.delete()
            if (saved != null) currentOnPhoto(saved) else currentOnError()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = PhotoProcessor.import(context, maxSide) { context.contentResolver.openInputStream(uri) }
            if (saved != null) currentOnPhoto(saved) else currentOnError()
        }
    }

    return remember(cameraLauncher, galleryLauncher) {
        object : PhotoPicker {
            override fun takePicture() {
                try {
                    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    pendingCapture.value = file.absolutePath
                    cameraLauncher.launch(uri)
                } catch (e: ActivityNotFoundException) {
                    pendingCapture.value = null
                    currentOnError()
                } catch (e: IllegalArgumentException) {
                    pendingCapture.value = null
                    currentOnError()
                }
            }

            override fun pickFromGallery() {
                try {
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } catch (e: ActivityNotFoundException) {
                    currentOnError()
                }
            }
        }
    }
}
