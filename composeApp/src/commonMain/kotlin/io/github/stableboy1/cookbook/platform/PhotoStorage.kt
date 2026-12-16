package io.github.stableboy1.cookbook.platform

/** Platform file access for recipe photos (stored as files inside the app's private storage). */
interface PhotoStorage {
    /** The folder recipe photos are saved in (no trailing slash). */
    val photosDir: String

    suspend fun delete(path: String)

    /**
     * Removes photos in [photosDir] that no recipe uses ([keep] holds the stored names) and that
     * are older than a day (so a photo in an unsaved edit stays), plus old temporary files.
     */
    suspend fun cleanUp(keep: Set<String>) = Unit
}

/**
 * The database stores a photo inside [PhotoStorage.photosDir] by file name only, so it survives
 * the folder moving (another phone, a restored backup, the iPhone/web version).
 * Older rows hold the full path; [resolvePhoto] accepts both.
 */
fun PhotoStorage.storedPhoto(path: String?): String? =
    path?.let { if (it.startsWith("$photosDir/")) it.removePrefix("$photosDir/") else it }

fun PhotoStorage.resolvePhoto(stored: String?): String? =
    stored?.let { if ('/' in it) it else "$photosDir/$it" }
