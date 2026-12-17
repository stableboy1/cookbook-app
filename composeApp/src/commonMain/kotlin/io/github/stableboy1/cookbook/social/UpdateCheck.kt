package io.github.stableboy1.cookbook.social

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.withTimeoutOrNull

/** "Check for updates": the newest build number on the app's website (Cloudflare Pages). */
object UpdateCheck {
    const val SITE = "https://seppes-cookbook.pages.dev"
    const val APK = "$SITE/Cookbook.apk"

    /** The newest build number, or null when it couldn't be read (offline, site down). */
    suspend fun latestBuild(): Int? = runCatching {
        withTimeoutOrNull(10_000) {
            HttpClient(socialHttpEngine()).use { client ->
                val json = client.get("$SITE/version.json").bodyAsText()
                Regex(""""versionCode"\s*:\s*(\d+)""").find(json)?.groupValues?.get(1)?.toIntOrNull()
            }
        }
    }.getOrNull()

    /** The build number in a version name like "0.1.76". */
    fun buildOf(versionName: String): Int? = versionName.substringAfterLast('.').toIntOrNull()
}
