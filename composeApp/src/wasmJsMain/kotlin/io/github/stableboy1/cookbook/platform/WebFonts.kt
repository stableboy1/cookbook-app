package io.github.stableboy1.cookbook.platform

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import kotlin.io.encoding.Base64
import kotlin.js.Promise

private fun appFileJs(path: String): Promise<JsString?> = js("globalThis.cookbookWeb.appFile(path)")

/**
 * Browsers give the web app no system fonts, so emoji (😋 in a comment) and symbols like ★
 * would show as empty boxes. These fonts fill in any character the app fonts lack.
 */
internal object WebFonts {
    private val files = listOf("NotoSansSymbols2" to "fonts/NotoSansSymbols2.ttf", "NotoColorEmoji" to "fonts/NotoColorEmoji.ttf")

    suspend fun loadFallbacks(resolver: FontFamily.Resolver) {
        for ((name, path) in files) {
            val bytes = appFileJs(path).text()?.let { runCatching { Base64.decode(it) }.getOrNull() } ?: continue
            runCatching { resolver.preload(FontFamily(Font(name, bytes))) }
        }
    }
}
