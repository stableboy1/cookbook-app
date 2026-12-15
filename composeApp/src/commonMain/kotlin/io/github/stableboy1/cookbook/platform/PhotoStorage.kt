package io.github.stableboy1.cookbook.platform

/** Platform file access for recipe photos (stored as files inside the app's private storage). */
interface PhotoStorage {
    suspend fun delete(path: String)
}
