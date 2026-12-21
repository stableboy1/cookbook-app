package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable

/** Why a recipe link couldn't be read. */
enum class FetchProblem { INVALID_LINK, NO_CONNECTION, NOT_A_PAGE, TOO_LARGE, FAILED }

class FetchException(val problem: FetchProblem) : Exception(problem.name)

/**
 * Downloads the HTML of a recipe page (text only, nothing else on the page is loaded or run).
 * Only https, at most [MAX_PAGE_BYTES], no addresses inside the home network, and every
 * redirect is checked the same way. Throws [FetchException].
 */
expect suspend fun fetchWebPage(url: String): String

const val MAX_PAGE_BYTES = 3 * 1024 * 1024
const val MAX_PHOTO_BYTES = 8 * 1024 * 1024

/**
 * Downloads one picture from a recipe page (only when you choose to), with the same checks as
 * [fetchWebPage] plus "must be a jpeg/png/webp picture", and saves it like a picked photo.
 * Returns its path, or null.
 */
expect suspend fun downloadPhoto(url: String): String?

/** The first https link in [text] (a pasted address, or what Chrome sends when sharing), cleaned up. */
fun findRecipeLink(text: String): String? {
    val raw = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE).find(text)?.value
        ?: text.trim().takeIf { it.isNotEmpty() && ' ' !in it && '.' in it }?.let { "https://$it" }
        ?: return null
    val link = raw.trimEnd('.', ',', ')', ';').replaceFirst(Regex("^http://", RegexOption.IGNORE_CASE), "https://")
    return link.takeIf { isAllowedLink(it) }
}

/**
 * A TikTok, Instagram or YouTube Shorts link in shared text: such pages hold a video, not a
 * written recipe, so Yummi starts a new recipe with the link (and the caption) instead.
 */
fun findVideoLink(text: String): String? {
    val link = findRecipeLink(text) ?: return null
    val host = link.removePrefix("https://").substringBefore('/').substringBefore('?').lowercase()
    val video = listOf("tiktok.com", "instagram.com", "youtu.be").any { host == it || host.endsWith(".$it") } ||
        (host == "youtube.com" || host.endsWith(".youtube.com")) && "/shorts/" in link
    return link.takeIf { video }
}

/** https only, a real host name, no "user:password@" and no unusual port. */
fun isAllowedLink(link: String): Boolean {
    val m = Regex("""^https://([^/?#]+)(?:[/?#].*)?$""", RegexOption.IGNORE_CASE).matchEntire(link) ?: return false
    val authority = m.groupValues[1]
    if ('@' in authority) return false
    val host = authority.substringBefore(':').lowercase()
    val port = authority.substringAfter(':', "")
    if (port.isNotEmpty() && port != "443") return false
    if (host == "localhost" || host.endsWith(".local") || '.' !in host) return false
    return true
}

data class HtmlFile(val name: String, val text: String)

interface HtmlFilePicker {
    /** Lets the user pick one or more files (HTML exports or saved web pages). */
    fun pick()
}

/** [onFiles] gets the picked files as text (very large or unreadable files are left out). */
@Composable
expect fun rememberHtmlFilePicker(onFiles: (List<HtmlFile>) -> Unit): HtmlFilePicker
