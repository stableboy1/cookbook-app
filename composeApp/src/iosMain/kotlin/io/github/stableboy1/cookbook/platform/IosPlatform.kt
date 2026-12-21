package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import io.github.stableboy1.cookbook.data.BackupService
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSBundle
import platform.Foundation.NSFileManager
import platform.UIKit.UIApplication

class IosPhotoStorage(override val photosDir: String) : PhotoStorage {
    @OptIn(ExperimentalForeignApi::class)
    override suspend fun delete(path: String) {
        NSFileManager.defaultManager.removeItemAtPath(path, null)
    }
}

// TODO(milestone 4): camera and photo library via UIKit.
@Composable
actual fun rememberPhotoPicker(onPhoto: (String) -> Unit, onError: () -> Unit, maxSide: Int): PhotoPicker = remember {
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
        override fun shareBackup(subject: String, body: suspend (recipeCount: Int) -> String, chooserTitle: String) =
            onResult(BackupResult.ExportFailed)
        override fun importRecipes() = onResult(BackupResult.ImportFailed)
        override fun importFrom(fileRef: String) = onResult(BackupResult.ImportFailed)
    }
}

@Composable
actual fun KeepScreenOn() {
    DisposableEffect(Unit) {
        UIApplication.sharedApplication.idleTimerDisabled = true
        onDispose { UIApplication.sharedApplication.idleTimerDisabled = false }
    }
}

// TODO(milestone 4): follow the chosen language on iOS too.
@Composable
actual fun ProvideAppLanguage(languageCode: String, content: @Composable () -> Unit) = content()

@Composable
actual fun rememberAppVersion(): String = remember {
    NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""
}

// TODO(milestone 4): UIActivityViewController.
@Composable
actual fun rememberRecipeSharer(backup: BackupService): RecipeSharer = remember {
    object : RecipeSharer {
        override fun share(request: ShareRequest, onFailed: () -> Unit) = onFailed()
    }
}

// TODO(milestone 4): crop with UIKit / Core Graphics.
actual suspend fun cropPhoto(path: String, crop: CropRect): String? = null

// TODO(milestone 4): web import on iOS / web.
actual suspend fun fetchWebPage(url: String): String = throw FetchException(FetchProblem.FAILED)

actual suspend fun downloadPhoto(url: String): String? = null

@Composable
actual fun rememberHtmlFilePicker(onFiles: (List<HtmlFile>) -> Unit): HtmlFilePicker = remember {
    object : HtmlFilePicker {
        override fun pick() = onFiles(emptyList())
    }
}

actual suspend fun avatarJpeg(path: String): ByteArray? = null

actual suspend fun shareJpeg(path: String): ByteArray? = null

actual fun todayEpochDay(): Int {
    val now = platform.Foundation.NSDate()
    val offset = platform.Foundation.NSTimeZone.localTimeZone.secondsFromGMT
    return ((now.timeIntervalSince1970 + offset) / 86_400).toInt()
}

actual fun hasPlatformBackHandler(): Boolean = false

actual fun dispatchPlatformBack(): Boolean = false

@Composable
actual fun rememberBackGesture(): BackGesture? = null

// TODO(milestone 4): Vision text recognition for scanning cookbook pages.
actual val canReadPageText: Boolean = false

actual suspend fun readPageText(path: String): List<TextBlock>? = null

actual suspend fun recipePhotoFromScan(path: String): String? = null
