package io.github.stableboy1.cookbook.platform

import kotlin.js.Promise
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private fun readTextJs(name: String): Promise<JsString?> = js("globalThis.cookbookWeb.readText(name)")

@Serializable
private data class WebLine(val text: String, val l: Float, val r: Float)

@Serializable
private data class WebBlock(val l: Float, val t: Float, val r: Float, val b: Float, val lines: List<WebLine>)

private val json = Json { ignoreUnknownKeys = true }

actual val canReadPageText: Boolean = true

/** Tesseract.js (English + Dutch), in the browser; its files load the first time (see cookbook-web.js). */
actual suspend fun readPageText(path: String): List<TextBlock>? {
    val answer = readTextJs(WebPhotoStorage.nameOf(path)).text() ?: return null
    return runCatching {
        json.decodeFromString<List<WebBlock>>(answer).map { b ->
            TextBlock(b.lines.map { TextLine(it.text, it.l, it.r) }, b.l, b.t, b.r, b.b)
        }
    }.getOrNull()
}

/** The page at the normal photo size (the crop helper saves at most 1600 px). */
actual suspend fun recipePhotoFromScan(path: String): String? = cropPhoto(path, CropRect(0f, 0f, 1f, 1f))
