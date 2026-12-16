package io.github.stableboy1.cookbook.platform

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AndroidPhotoStorage(private val context: Context) : PhotoStorage {
    override val photosDir: String get() = PhotoProcessor.photosDir(context).absolutePath

    override suspend fun delete(path: String) {
        withContext(Dispatchers.IO) {
            runCatching { File(path).delete() }
        }
    }

    override suspend fun cleanUp(keep: Set<String>) {
        withContext(Dispatchers.IO) {
            val dayAgo = System.currentTimeMillis() - DAY
            runCatching {
                PhotoProcessor.photosDir(context).listFiles()
                    ?.filter { it.isFile && it.name !in keep && it.lastModified() < dayAgo }
                    ?.forEach { it.delete() }
            }
            // Camera shots, shared files and unpacked imports only need to live for a while.
            for (name in listOf("camera", "share", "import")) {
                runCatching {
                    File(context.cacheDir, name).walkBottomUp()
                        .filter { it.isFile && it.lastModified() < dayAgo }
                        .forEach { it.delete() }
                }
            }
        }
    }

    private companion object {
        const val DAY = 24L * 60 * 60 * 1000
    }
}
