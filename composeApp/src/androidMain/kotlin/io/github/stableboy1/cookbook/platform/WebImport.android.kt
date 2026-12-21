package io.github.stableboy1.cookbook.platform

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import android.provider.OpenableColumns
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.nio.charset.Charset
import javax.net.ssl.HttpsURLConnection

private const val MAX_REDIRECTS = 5
private const val TIMEOUT_MS = 15_000

actual suspend fun fetchWebPage(url: String): String {
    val (bytes, type) = fetchChecked(url, accept = "text/html,application/xhtml+xml,application/json", maxBytes = MAX_PAGE_BYTES) { type ->
        type.isEmpty() || "html" in type || "json" in type
    }
    val charset = Regex("""charset=([\w-]+)""").find(type)?.groupValues?.get(1)
        ?.let { runCatching { Charset.forName(it) }.getOrNull() } ?: Charsets.UTF_8
    return String(bytes, charset)
}

actual suspend fun downloadPhoto(url: String): String? = try {
    val (bytes, _) = fetchChecked(url, accept = "image/jpeg,image/png,image/webp", maxBytes = MAX_PHOTO_BYTES) { type ->
        type.startsWith("image/") && "svg" !in type
    }
    PhotoProcessor.import(AppContext.get()) { ByteArrayInputStream(bytes) }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null
}

/**
 * Downloads [url] with every safety check: https only, public addresses only, each redirect
 * checked again, a size limit and a content type check. Returns the bytes and content type.
 */
private suspend fun fetchChecked(
    url: String,
    accept: String,
    maxBytes: Int,
    typeOk: (String) -> Boolean,
): Pair<ByteArray, String> = withContext(Dispatchers.IO) {
    var current = url
    repeat(MAX_REDIRECTS + 1) {
        if (!isAllowedLink(current)) throw FetchException(FetchProblem.INVALID_LINK)
        val target = URL(current)
        checkPublicHost(target.host)
        val connection = target.openConnection() as? HttpsURLConnection ?: throw FetchException(FetchProblem.INVALID_LINK)
        try {
            connection.instanceFollowRedirects = false // each redirect is checked above
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.useCaches = false
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Mobile")
            connection.setRequestProperty("Accept", accept)
            val code = try {
                connection.responseCode
            } catch (e: IOException) {
                throw FetchException(FetchProblem.NO_CONNECTION)
            }
            when (code) {
                in 300..399 -> {
                    val location = connection.getHeaderField("Location") ?: throw FetchException(FetchProblem.FAILED)
                    current = URL(target, location).toString()
                    return@repeat
                }
                !in 200..299 -> throw FetchException(FetchProblem.FAILED)
            }
            val type = connection.contentType.orEmpty().lowercase()
            if (!typeOk(type)) throw FetchException(FetchProblem.NOT_A_PAGE)
            if (connection.contentLengthLong > maxBytes) throw FetchException(FetchProblem.TOO_LARGE)
            val bytes = connection.inputStream.use { readLimited(it, maxBytes) } ?: throw FetchException(FetchProblem.TOO_LARGE)
            return@withContext bytes to type
        } catch (e: FetchException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw FetchException(FetchProblem.NO_CONNECTION)
        } finally {
            connection.disconnect()
        }
    }
    throw FetchException(FetchProblem.FAILED) // too many redirects
}

/** Refuses addresses inside the phone's own network (router, other devices, the phone itself). */
private fun checkPublicHost(host: String) {
    val addresses = try {
        InetAddress.getAllByName(host)
    } catch (e: IOException) {
        throw FetchException(FetchProblem.NO_CONNECTION)
    }
    val private = addresses.any {
        it.isAnyLocalAddress || it.isLoopbackAddress || it.isLinkLocalAddress || it.isSiteLocalAddress ||
            it.isMulticastAddress || (it.address.size == 16 && (it.address[0].toInt() and 0xFE) == 0xFC)
    }
    if (private) throw FetchException(FetchProblem.INVALID_LINK)
}

/** Reads at most [max] bytes; null if there is more. */
private fun readLimited(input: InputStream, max: Int = MAX_PAGE_BYTES): ByteArray? {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val n = input.read(buffer)
        if (n < 0) return out.toByteArray()
        out.write(buffer, 0, n)
        if (out.size() > max) return null
    }
}

@Composable
actual fun rememberHtmlFilePicker(onFiles: (List<HtmlFile>) -> Unit): HtmlFilePicker {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val currentOnFiles by rememberUpdatedState(onFiles)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val files = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    runCatching {
                        val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: uri.lastPathSegment.orEmpty()
                        val bytes = context.contentResolver.openInputStream(uri)?.use { readLimited(it) } ?: return@runCatching null
                        HtmlFile(name, bytes.decodeToString())
                    }.getOrNull()
                }
            }
            currentOnFiles(files)
        }
    }
    return remember(launcher) {
        object : HtmlFilePicker {
            override fun pick() {
                // HTML files are often labelled text/html, text/plain or application/octet-stream.
                runCatching { launcher.launch(arrayOf("text/html", "application/xhtml+xml", "text/plain", "application/octet-stream")) }
            }
        }
    }
}
