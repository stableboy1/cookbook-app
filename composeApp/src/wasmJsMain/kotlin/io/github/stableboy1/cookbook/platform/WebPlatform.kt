package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.data.ExportData
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

private fun photosJson(data: ExportData): String =
    json.encodeToString(
        MapSerializer(String.serializer(), String.serializer()),
        data.photos.mapValues { WebPhotoStorage.nameOf(it.value) },
    )

@Composable
actual fun ProvideAppLanguage(languageCode: String, content: @Composable () -> Unit) {
    // Compose resources read the browser's language; point it at the app's choice and redraw.
    remember(languageCode) { setLanguageJs(languageCode) }
    key(languageCode) { content() }
}

@Composable
actual fun rememberAppVersion(): String = remember { appVersionJs() }

@Composable
actual fun KeepScreenOn() {
    DisposableEffect(Unit) {
        keepScreenOnJs(true)
        onDispose { keepScreenOnJs(false) }
    }
}

private class WebBackEntry(var enabled: Boolean, var onBack: () -> Unit)

/** Back handlers of the screens that are open, newest last (the edge swipe asks them first). */
private val webBackEntries = mutableListOf<WebBackEntry>()

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val entry = remember { WebBackEntry(enabled, onBack) }
    SideEffect {
        entry.enabled = enabled
        entry.onBack = onBack
    }
    DisposableEffect(entry) {
        webBackEntries.add(entry)
        onDispose { webBackEntries.remove(entry) }
    }
}

actual fun hasPlatformBackHandler(): Boolean = webBackEntries.any { it.enabled }

actual fun dispatchPlatformBack(): Boolean {
    val entry = webBackEntries.lastOrNull { it.enabled } ?: return false
    entry.onBack()
    return true
}

actual fun todayEpochDay(): Int = todayEpochDayJs()

@Composable
actual fun rememberPhotoPicker(onPhoto: (String) -> Unit, onError: () -> Unit, maxSide: Int): PhotoPicker {
    val scope = rememberCoroutineScope()
    val currentOnPhoto by rememberUpdatedState(onPhoto)
    val currentOnError by rememberUpdatedState(onError)
    return remember {
        object : PhotoPicker {
            // The picker opens inside the tap itself (browsers only allow that), then we wait.
            private fun open(camera: Boolean) {
                val picking = pickPhotoJs(camera, maxSide)
                scope.launch {
                    when (val name = picking.text()) {
                        null -> currentOnError()
                        "" -> Unit
                        else -> currentOnPhoto(WebPhotoStorage.pathOf(name))
                    }
                }
            }

            override fun takePicture() = open(camera = true)
            override fun pickFromGallery() = open(camera = false)
        }
    }
}

actual suspend fun cropPhoto(path: String, crop: CropRect): String? =
    WebBridge.cropPhoto(WebPhotoStorage.nameOf(path), crop)?.let(WebPhotoStorage::pathOf)

actual suspend fun shareJpeg(path: String): ByteArray? = WebBridge.photoJpeg(WebPhotoStorage.nameOf(path), 4096, 2_000_000)

actual suspend fun avatarJpeg(path: String): ByteArray? = WebBridge.photoJpeg(WebPhotoStorage.nameOf(path), 512, 2_000_000)

@Serializable
private class PickedBackup(val json: String, val photos: Map<String, String> = emptyMap())

@Composable
actual fun rememberBackupLauncher(service: BackupService, onResult: (BackupResult) -> Unit): BackupLauncher {
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)
    return remember(service) {
        object : BackupLauncher {
            private fun save(preferShare: Boolean) {
                scope.launch {
                    val result = try {
                        val data = service.export()
                        val outcome = saveBackupJs(backupFileName(), data.json, photosJson(data), preferShare).text()
                        if (outcome == "cancelled") return@launch
                        if (outcome == null) BackupResult.ExportFailed else BackupResult.Exported(data.recipeCount).also { service.backedUp() }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        BackupResult.ExportFailed
                    }
                    currentOnResult(result)
                }
            }

            override fun exportRecipes() = save(preferShare = isPhoneJs())

            override fun shareBackup(subject: String, body: suspend (recipeCount: Int) -> String, chooserTitle: String) =
                save(preferShare = true)

            override fun importFrom(fileRef: String) = currentOnResult(BackupResult.ImportFailed)

            override fun importRecipes() {
                val picking = pickBackupJs()
                scope.launch {
                    val text = picking.text()
                    if (text == "") return@launch
                    val result = try {
                        val picked = json.decodeFromString(PickedBackup.serializer(), requireNotNull(text))
                        val r = service.import(picked.json) { entry -> picked.photos[entry]?.let(WebPhotoStorage::pathOf) }
                        BackupResult.Imported(r.imported, r.skipped)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        BackupResult.ImportFailed
                    }
                    currentOnResult(result)
                }
            }
        }
    }
}

private fun backupFileName(): String {
    val day = todayEpochDay()
    return "seppes-cookbook-${epochDayToIso(day)}.zip"
}

/** 2026-12-18 style date for an epoch day (civil-from-days, proleptic Gregorian). */
internal fun epochDayToIso(epochDay: Int): String {
    val z = epochDay + 719468
    val era = (if (z >= 0) z else z - 146096) / 146097
    val doe = z - era * 146097
    val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
    val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1
    val m = if (mp < 10) mp + 3 else mp - 9
    val y = yoe + era * 400 + if (m <= 2) 1 else 0
    return "$y-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
}

@Composable
actual fun rememberRecipeSharer(backup: BackupService): RecipeSharer {
    val scope = rememberCoroutineScope()
    return remember(backup) {
        object : RecipeSharer {
            override fun share(request: ShareRequest, onFailed: () -> Unit) {
                scope.launch {
                    val outcome = try {
                        val data = if (request.includeRecipeFile) backup.export(request.recipeId) else null
                        val zipName = data?.let { "${request.title.take(40).ifBlank { "recipe" }} - cookbook.zip" }
                        shareRecipeJs(
                            request.title,
                            request.text,
                            request.photoPath?.takeIf(WebPhotoStorage::isPhotoPath)?.let(WebPhotoStorage::nameOf),
                            zipName,
                            data?.json ?: "",
                            data?.let(::photosJson) ?: "{}",
                        ).text()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        null
                    }
                    if (outcome == null) onFailed()
                }
            }
        }
    }
}

actual suspend fun fetchWebPage(url: String): String {
    if (!isAllowedLink(url)) throw FetchException(FetchProblem.INVALID_LINK)
    val answer = WebBridge.fetchPage(url) ?: throw FetchException(FetchProblem.NO_CONNECTION)
    if (answer.startsWith("OK:")) return answer.removePrefix("OK:")
    val problem = FetchProblem.entries.firstOrNull { it.name == answer.removePrefix("ERR:") } ?: FetchProblem.FAILED
    throw FetchException(problem)
}

actual suspend fun downloadPhoto(url: String): String? {
    if (!isAllowedLink(url)) return null
    return WebBridge.fetchPhoto(url)?.let(WebPhotoStorage::pathOf)
}

@Serializable
private class PickedText(val name: String, val text: String)

@Composable
actual fun rememberHtmlFilePicker(onFiles: (List<HtmlFile>) -> Unit): HtmlFilePicker {
    val scope = rememberCoroutineScope()
    val currentOnFiles by rememberUpdatedState(onFiles)
    return remember {
        object : HtmlFilePicker {
            override fun pick() {
                val picking = pickTextFilesJs(".html,.htm,text/html")
                scope.launch {
                    val files = picking.text()?.let {
                        runCatching { json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(PickedText.serializer()), it) }.getOrNull()
                    }.orEmpty()
                    if (files.isEmpty() && picking.text() == "[]") return@launch // cancelled
                    currentOnFiles(files.map { HtmlFile(it.name, it.text) })
                }
            }
        }
    }
}

actual suspend fun storePhotoBytes(bytes: ByteArray): String? =
    runCatching { WebBridge.storePhoto(bytes)?.let(WebPhotoStorage::pathOf) }.getOrNull()
