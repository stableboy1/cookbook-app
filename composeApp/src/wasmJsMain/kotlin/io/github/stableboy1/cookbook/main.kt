package io.github.stableboy1.cookbook

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.window.ComposeViewport
import androidx.room3.Room
import androidx.sqlite.driver.web.WebWorkerSQLiteDriver
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import io.github.stableboy1.cookbook.data.AppDatabase
import io.github.stableboy1.cookbook.data.DATABASE_NAME
import io.github.stableboy1.cookbook.data.buildDatabase
import io.github.stableboy1.cookbook.platform.WebBridge
import io.github.stableboy1.cookbook.platform.WebFonts
import io.github.stableboy1.cookbook.platform.WebPhotoFetcher
import io.github.stableboy1.cookbook.platform.WebPhotoStorage
import io.github.stableboy1.cookbook.platform.WebPush
import io.github.stableboy1.cookbook.platform.WebTimerAlarm
import io.github.stableboy1.cookbook.platform.themeBackgroundHook
import kotlinx.browser.document
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import org.w3c.dom.Worker

/** SQLite runs in this worker (db-worker.mjs, next to index.html), stored in the browser's private files. */
private fun createWorker(): Worker = js("""(() => {
    // Each copy of the page gets its own id, so a newer copy can ask an older one to hand over the files.
    globalThis.cookbookInstance = globalThis.cookbookInstance || Math.random().toString(36).slice(2);
    let memory = false;
    try { memory = sessionStorage.getItem('cookbook-memory') === '1'; } catch (e) {}
    const url = new URL("db-worker.mjs?i=" + globalThis.cookbookInstance + (memory ? "&m=1" : ""), document.baseURI);
    return new Worker(url, { type: "module" });
})()""")

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val database = buildDatabase(
        Room.databaseBuilder<AppDatabase>(name = DATABASE_NAME).setDriver(WebWorkerSQLiteDriver(createWorker())),
    )
    themeBackgroundHook = { argb -> setThemeColorJs("#" + (argb and 0xFFFFFF).toString(16).padStart(6, '0')) }
    val container = AppContainer(database, WebPhotoStorage(), WebTimerAlarm, WebPush)
    // Recipes only live in this browser: ask it not to clear them when space runs low.
    MainScope().launch { WebBridge.persistStorage() }
    keepLoadingOnTop()
    ComposeViewport(document.body!!) {
        setSingletonImageLoaderFactory { context ->
            ImageLoader.Builder(context)
                .components { add(WebPhotoFetcher.Factory()) }
                .build()
        }
        val fonts = LocalFontFamilyResolver.current
        LaunchedEffect(fonts) { if (!skipFontsJs()) WebFonts.loadFallbacks(fonts) }
        App(container)
    }
    fadeOutLoading()
    markStarted()
}

/** For the browser test in CI: the app got as far as drawing. */
private fun markStarted(): Unit = js("globalThis.cookbookStarted = true")

/** Page background + theme-color, so the iPhone status bar and edges match light/dark mode. */
private fun setThemeColorJs(color: String): Unit = js("""{
    document.documentElement.style.background = color;
    document.body.style.background = color;
    document.querySelector('meta[name=theme-color]')?.setAttribute('content', color);
}""")

/** The app draws into a shadow root on <body>, which hides body's other children: keep the loading screen visible above it. */
private fun keepLoadingOnTop(): Unit = js("""{ const l = document.getElementById('loading'); if (l) document.documentElement.appendChild(l); }""")

/** Lets the first frame draw, then fades the loading screen out. */
private fun fadeOutLoading(): Unit = js("""{
    const l = document.getElementById('loading');
    if (l) requestAnimationFrame(() => requestAnimationFrame(() => { l.classList.add('done'); setTimeout(() => l.remove(), 400); }));
}""")

/** ?nofonts: start without the emoji/symbol fonts (to rule them out when something goes wrong). */
private fun skipFontsJs(): Boolean = js("/[?&]nofonts/.test(location.search)")
