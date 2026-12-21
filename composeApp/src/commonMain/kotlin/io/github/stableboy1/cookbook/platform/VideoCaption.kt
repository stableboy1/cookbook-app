package io.github.stableboy1.cookbook.platform

import io.github.stableboy1.cookbook.data.RecipeHtmlParser
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** The text under a video and its cover picture (a link; downloaded only when the user taps it). */
data class VideoInfo(val caption: String, val coverUrl: String?)

/**
 * Reads the caption of a TikTok, Instagram or YouTube Shorts video, with the same safe download
 * as link import (no account, nothing is run). TikTok has a public oEmbed address; for the others
 * the page's share text is used. Returns null when the site doesn't show it (Instagram often asks
 * to log in): the user can then paste the caption themselves.
 */
suspend fun fetchVideoCaption(link: String): VideoInfo? {
    val host = link.removePrefix("https://").substringBefore('/').lowercase()
    return try {
        if (host == "tiktok.com" || host.endsWith(".tiktok.com")) {
            tiktok(link)
        } else {
            fromPage(link)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }?.takeIf { it.caption.isNotBlank() || it.coverUrl != null }
}

private suspend fun tiktokOEmbed(link: String): VideoInfo? = try {
    val json = fetchWebPage("https://www.tiktok.com/oembed?url=" + encodeQuery(link))
    val obj = Json.parseToJsonElement(json) as? JsonObject
    val title = obj?.get("title")?.jsonPrimitive?.contentOrNull.orEmpty()
    val cover = obj?.get("thumbnail_url")?.jsonPrimitive?.contentOrNull?.takeIf { isAllowedLink(it) }
    if (title.isBlank() && cover == null) null else VideoInfo(title, cover)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null
}

/**
 * TikTok's share links are short (vm.tiktok.com/…, tiktok.com/t/…) and its caption service only
 * knows full video addresses. So: a full address goes straight to it; otherwise the page is read
 * (redirects followed) for its full address, and for the caption in the page itself.
 */
private suspend fun tiktok(link: String): VideoInfo? {
    if ("/video/" in link) tiktokOEmbed(link.substringBefore('?'))?.let { return it }
    val html = try {
        fetchWebPage(link)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        return null
    }
    val page = VideoPage.read(html)
    val full = VideoPage.tiktokVideoUrl(html)
    val fromOEmbed = full?.takeIf { it != link }?.let { tiktokOEmbed(it) }
    return when {
        fromOEmbed != null && fromOEmbed.caption.isNotBlank() -> fromOEmbed.copy(coverUrl = fromOEmbed.coverUrl ?: page?.coverUrl)
        page != null && page.caption.isNotBlank() -> page.copy(coverUrl = page.coverUrl ?: fromOEmbed?.coverUrl)
        else -> fromOEmbed ?: page
    }
}

private suspend fun fromPage(link: String): VideoInfo? {
    val html = fetchWebPage(link)
    return VideoPage.read(html)
}

/** Reads the share text of a video page (pure, for tests). */
object VideoPage {
    private val metaTag = Regex("""<meta\s[^>]*>""", RegexOption.IGNORE_CASE)
    private val shortDescription = Regex(""""shortDescription":"((?:[^"\\]|\\.)*)"""")
    private val tiktokDesc = Regex(""""desc":"((?:[^"\\]|\\.)*)"""")
    private val tiktokVideo = Regex("""https:(?:\\u002F|/){2}(?:www\.)?tiktok\.com(?:\\u002F|/)@[\w.\-]+(?:\\u002F|/)video(?:\\u002F|/)\d+""")

    /** The full address of a TikTok video in its page (canonical link or page data), or null. */
    fun tiktokVideoUrl(html: String): String? =
        tiktokVideo.find(html)?.value?.replace("\\u002F", "/")

    fun read(html: String): VideoInfo? {
        val meta = metaTag.findAll(html).mapNotNull { m ->
            val tag = m.value
            val key = attr(tag, "property") ?: attr(tag, "name") ?: return@mapNotNull null
            val content = attr(tag, "content") ?: return@mapNotNull null
            key.lowercase() to RecipeHtmlParser.decode(content)
        }.toList()
        fun value(vararg keys: String) = keys.firstNotNullOfOrNull { k -> meta.firstOrNull { it.first == k }?.second?.takeIf { it.isNotBlank() } }

        // YouTube keeps the whole description in its page data; the share text is cut short.
        val youtube = shortDescription.find(html)?.groupValues?.get(1)?.let { raw ->
            runCatching { Json.parseToJsonElement("\"$raw\"").jsonPrimitive.content }.getOrNull()
        }
        // TikTok keeps the caption in its page data as "desc".
        val tiktok = if (youtube == null) {
            tiktokDesc.find(html)?.groupValues?.get(1)?.let { raw ->
                runCatching { Json.parseToJsonElement("\"$raw\"").jsonPrimitive.content }.getOrNull()
            }?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val description = youtube?.takeIf { it.isNotBlank() } ?: tiktok ?: value("og:description", "description", "twitter:description")
        val caption = listOfNotNull(
            value("og:title", "twitter:title")?.takeIf { youtube != null }, // a YouTube title is the dish name
            description?.let(::instagramCaption),
        ).joinToString("\n")
        val cover = value("og:image", "og:image:url", "twitter:image")?.takeIf { isAllowedLink(it) }
        return if (caption.isBlank() && cover == null) null else VideoInfo(caption, cover)
    }

    /** Instagram: `12 likes, 3 comments - name on May 1, 2026: "the caption".` → the caption. */
    internal fun instagramCaption(text: String): String {
        val m = Regex("""^[\d.,KkMm\s]+(?:likes?|vind-ik-leuks?)[^:]*?:\s*["“]([\s\S]*)["”]\s*\.?\s*$""")
            .find(text.trim())
        return m?.groupValues?.get(1)?.trim() ?: text.trim()
    }

    private fun attr(tag: String, name: String): String? =
        Regex("""\s$name\s*=\s*(?:"([^"]*)"|'([^']*)')""", RegexOption.IGNORE_CASE).find(tag)
            ?.let { it.groupValues[1].ifEmpty { it.groupValues[2] } }
}

private fun encodeQuery(value: String): String = buildString {
    for (b in value.encodeToByteArray()) {
        val c = b.toInt() and 0xFF
        if (c.toChar().isLetterOrDigit() && c < 128 || c.toChar() in "-._~") append(c.toChar()) else {
            append('%')
            append("0123456789ABCDEF"[c shr 4])
            append("0123456789ABCDEF"[c and 15])
        }
    }
}
