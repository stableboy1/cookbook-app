package io.github.stableboy1.cookbook.platform

actual val isWebApp: Boolean = false

actual fun webRedirectUrl(): String? = null

actual fun deviceDescription(): String = "iOS"
