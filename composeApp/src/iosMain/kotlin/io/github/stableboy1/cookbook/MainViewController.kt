package io.github.stableboy1.cookbook

import androidx.compose.ui.window.ComposeUIViewController
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import io.github.stableboy1.cookbook.data.AppDatabase
import io.github.stableboy1.cookbook.data.DATABASE_NAME
import io.github.stableboy1.cookbook.data.buildDatabase
import io.github.stableboy1.cookbook.platform.IosPhotoStorage
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

// iOS entry point, scaffolded for milestone 4 (not built or tested yet).

private val container: AppContainer by lazy {
    AppContainer(
        database = buildDatabase(Room.databaseBuilder<AppDatabase>(name = documentsPath() + "/" + DATABASE_NAME)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)),
        photoStorage = IosPhotoStorage(documentsPath() + "/photos"),
    )
}

@OptIn(ExperimentalForeignApi::class)
private fun documentsPath(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    return requireNotNull(url?.path)
}

@Suppress("FunctionName", "unused")
fun MainViewController() = ComposeUIViewController { App(container) }
