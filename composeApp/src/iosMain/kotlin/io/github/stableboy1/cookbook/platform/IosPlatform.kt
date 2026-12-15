package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager

class IosPhotoStorage : PhotoStorage {
    @OptIn(ExperimentalForeignApi::class)
    override suspend fun delete(path: String) {
        NSFileManager.defaultManager.removeItemAtPath(path, null)
    }
}

// TODO(milestone 3): camera and photo library via UIKit.
@Composable
actual fun rememberPhotoPicker(onPhoto: (String) -> Unit, onError: () -> Unit): PhotoPicker = remember {
    object : PhotoPicker {
        override fun takePicture() = onError()
        override fun pickFromGallery() = onError()
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // iOS uses on-screen back/close buttons.
}
