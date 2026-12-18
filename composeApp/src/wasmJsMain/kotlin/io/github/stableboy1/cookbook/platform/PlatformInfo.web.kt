package io.github.stableboy1.cookbook.platform

actual val isWebApp: Boolean = true

actual fun webRedirectUrl(): String? = pageUrlJs()

private fun pageUrlJs(): String = js("window.location.origin + window.location.pathname")
