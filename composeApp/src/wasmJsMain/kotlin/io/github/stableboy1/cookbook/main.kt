package io.github.stableboy1.cookbook

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import androidx.room3.Room
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import io.github.stableboy1.cookbook.data.AppDatabase
import io.github.stableboy1.cookbook.data.DATABASE_NAME
import io.github.stableboy1.cookbook.data.buildDatabase
import io.github.stableboy1.cookbook.platform.WebBridge
import io.github.stableboy1.cookbook.platform.WebPhotoFetcher
import io.github.stableboy1.cookbook.platform.WebPhotoStorage
import io.github.stableboy1.cookbook.platform.WebTimerAlarm
import kotlinx.browser.document
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.w3c.dom.Worker

/** SQLite runs in this worker (db-worker.mjs, next to index.html), stored in the browser's private files. */
private fun createWorker(): Worker = js("""new Worker(new URL("db-worker.mjs", document.baseURI), { type: "module" })""")

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val database = buildDatabase(
        Room.databaseBuilder<AppDatabase>(name = DATABASE_NAME).setDriver(WebWorkerSQLiteDriver(createWorker())),
    )
    val container = AppContainer(database, WebPhotoStorage(), WebTimerAlarm)
    // Recipes only live in this browser: ask it not to clear them when space runs low.
    MainScope().launch { WebBridge.persistStorage() }
    ComposeViewport(document.body!!) {
        setSingletonImageLoaderFactory { context ->
            ImageLoader.Builder(context)
                .components { add(WebPhotoFetcher.Factory()) }
                .build()
        }
        App(container)
    }
    document.getElementById("loading")?.remove()
    markStarted()
}

/** For the browser test in CI: the app got as far as drawing. */
private fun markStarted(): Unit = js("globalThis.cookbookStarted = true")
