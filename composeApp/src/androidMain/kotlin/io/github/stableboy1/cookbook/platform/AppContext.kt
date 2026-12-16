package io.github.stableboy1.cookbook.platform

import android.content.Context

/** The application context, for platform code that runs outside a screen. */
internal object AppContext {
    private lateinit var context: Context

    fun set(value: Context) {
        context = value
    }

    fun get(): Context = context
}
