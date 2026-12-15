package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import io.github.stableboy1.cookbook.data.BackupService
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.UIKit.UIApplication

class IosPhotoStorage : PhotoStorage {
    @OptIn(ExperimentalForeignApi::class)
    override suspend fun delete(path: String) {
        NSFileManager.defaultManager.removeItemAtPath(path, null)
    }
}

// TODO(milestone 4): camera and photo library via UIKit.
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

// TODO(milestone 4): document picker for export/import.
@Composable
actual fun rememberBackupLauncher(service: BackupService, onResult: (BackupResult) -> Unit): BackupLauncher = remember {
    object : BackupLauncher {
        override fun exportRecipes() = onResult(BackupResult.ExportFailed)
        override fun importRecipes() = onResult(BackupResult.ImportFailed)
    }
}

@Composable
actual fun KeepScreenOn() {
    DisposableEffect(Unit) {
        UIApplication.sharedApplication.idleTimerDisabled = true
        onDispose { UIApplication.sharedApplication.idleTimerDisabled = false }
    }
}
