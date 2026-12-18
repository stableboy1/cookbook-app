package io.github.stableboy1.cookbook.platform

import coil3.ImageLoader
import coil3.Uri
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import okio.Buffer

/** Web photos live in the browser's IndexedDB; their "paths" look like webphoto:/p/<name>.jpg. */
class WebPhotoStorage : PhotoStorage {
    override val photosDir: String = PHOTOS_DIR

    override suspend fun delete(path: String) = WebBridge.deletePhoto(nameOf(path))

    override suspend fun cleanUp(keep: Set<String>) {
        val json = keep.joinToString(",", "[", "]") { "\"" + it.replace("\\", "\\\\").replace("\"", "\\\"") + "\"" }
        WebBridge.cleanUpPhotos(json, DAY)
    }

    companion object {
        const val SCHEME = "webphoto"
        const val PHOTOS_DIR = "$SCHEME:/p"
        private const val DAY = 24.0 * 60 * 60 * 1000

        fun pathOf(name: String) = "$PHOTOS_DIR/$name"
        fun nameOf(path: String) = path.substringAfterLast('/')
        fun isPhotoPath(path: String) = path.startsWith("$SCHEME:")
    }
}

/** Lets Coil show webphoto: paths (AsyncImage(model = path) works the same as on the phone). */
class WebPhotoFetcher(private val name: String, private val options: Options) : Fetcher {
    override suspend fun fetch(): FetchResult? {
        val bytes = WebBridge.photoBytes(name) ?: return null
        return SourceFetchResult(
            source = ImageSource(Buffer().apply { write(bytes) }, options.fileSystem),
            mimeType = "image/jpeg",
            dataSource = DataSource.DISK,
        )
    }

    class Factory : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? =
            if (data.scheme == WebPhotoStorage.SCHEME) WebPhotoFetcher(WebPhotoStorage.nameOf(data.toString()), options) else null
    }
}
