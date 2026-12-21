package io.github.stableboy1.cookbook.platform

import kotlin.io.encoding.Base64
import kotlin.js.Promise
import kotlinx.coroutines.await

// Thin Kotlin side of cookbook-web.js (globalThis.cookbookWeb). Bytes travel as base64 strings.

private fun photoGetJs(name: String): Promise<JsString?> = js("globalThis.cookbookWeb.photoGet(name)")
private fun photoDeleteJs(name: String): Promise<JsAny?> = js("globalThis.cookbookWeb.photoDelete(name)")
private fun photoCleanUpJs(keepJson: String, olderThanMs: Double): Promise<JsAny?> =
    js("globalThis.cookbookWeb.photoCleanUp(keepJson, olderThanMs)")
internal fun pickPhotoJs(camera: Boolean, maxSide: Int): Promise<JsString?> = js("globalThis.cookbookWeb.pickPhoto(camera, maxSide)")
private fun photoStoreJs(b64: String): Promise<JsString?> = js("globalThis.cookbookWeb.photoStore(b64)")
private fun photoCropJs(name: String, left: Double, top: Double, width: Double, height: Double): Promise<JsString?> =
    js("globalThis.cookbookWeb.photoCrop(name, left, top, width, height)")
private fun photoJpegJs(name: String, maxSide: Int, maxBytes: Int): Promise<JsString?> =
    js("globalThis.cookbookWeb.photoJpeg(name, maxSide, maxBytes)")
internal fun pickTextFilesJs(accept: String): Promise<JsString?> = js("globalThis.cookbookWeb.pickTextFiles(accept)")
internal fun pickBackupJs(): Promise<JsString?> = js("globalThis.cookbookWeb.pickBackup()")
internal fun saveBackupJs(fileName: String, recipesJson: String, photosJson: String, preferShare: Boolean): Promise<JsString?> =
    js("globalThis.cookbookWeb.saveBackup(fileName, recipesJson, photosJson, preferShare)")
internal fun shareRecipeJs(
    title: String,
    text: String,
    photoName: String?,
    zipName: String?,
    recipesJson: String,
    photosJson: String,
): Promise<JsString?> = js("globalThis.cookbookWeb.shareRecipe(title, text, photoName, zipName, recipesJson, photosJson)")
private fun fetchPageJs(url: String): Promise<JsString?> = js("globalThis.cookbookWeb.fetchPage(url)")
private fun fetchPhotoJs(url: String): Promise<JsString?> = js("globalThis.cookbookWeb.fetchPhoto(url)")
private fun persistStorageJs(): Promise<JsAny?> = js("globalThis.cookbookWeb.persistStorage()")

internal fun keepScreenOnJs(on: Boolean): Unit = js("globalThis.cookbookWeb.keepScreenOn(on)")
internal fun alarmStartJs(sound: Boolean, vibrate: Boolean): Unit = js("globalThis.cookbookWeb.alarmStart(sound, vibrate)")
internal fun alarmStopJs(): Unit = js("globalThis.cookbookWeb.alarmStop()")
internal fun todayEpochDayJs(): Int = js("globalThis.cookbookWeb.todayEpochDay()")
internal fun setLanguageJs(code: String): Unit = js("globalThis.cookbookWeb.setLanguage(code)")
internal fun appVersionJs(): String = js("globalThis.cookbookWeb.version()")
internal fun isPhoneJs(): Boolean = js("globalThis.cookbookWeb.isPhone()")

/** The promised text, or null if it failed. */
internal suspend fun Promise<JsString?>.text(): String? = runCatching { await<JsString?>()?.toString() }.getOrNull()

/** All calls swallow errors: a failed browser call means "no result", like on the phone. */
internal object WebBridge {

    suspend fun photoBytes(name: String): ByteArray? = photoGetJs(name).text()?.let { Base64.decode(it) }
    suspend fun deletePhoto(name: String) { runCatching { photoDeleteJs(name).await<JsAny?>() } }
    suspend fun cleanUpPhotos(keepJson: String, olderThanMs: Double) { runCatching { photoCleanUpJs(keepJson, olderThanMs).await<JsAny?>() } }

    suspend fun storePhoto(bytes: ByteArray): String? = photoStoreJs(Base64.encode(bytes)).text()
    suspend fun cropPhoto(name: String, crop: CropRect): String? =
        photoCropJs(name, crop.left.toDouble(), crop.top.toDouble(), crop.width.toDouble(), crop.height.toDouble()).text()
    suspend fun photoJpeg(name: String, maxSide: Int, maxBytes: Int): ByteArray? =
        photoJpegJs(name, maxSide, maxBytes).text()?.let { Base64.decode(it) }

    /** "OK:<html>" or "ERR:<FetchProblem name>". */
    suspend fun fetchPage(url: String): String? = fetchPageJs(url).text()
    suspend fun fetchPhoto(url: String): String? = fetchPhotoJs(url).text()
    suspend fun persistStorage() { runCatching { persistStorageJs().await<JsAny?>() } }
}
