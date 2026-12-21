package io.github.stableboy1.cookbook.platform

actual val isWebApp: Boolean = true

actual fun webRedirectUrl(): String? = pageUrlJs()

private fun pageUrlJs(): String = js("window.location.origin + window.location.pathname")

actual fun deviceDescription(): String = deviceJs()

private fun deviceJs(): String = js(
    "'Web app · ' + navigator.userAgent + ' · screen ' + screen.width + '×' + screen.height + ' @' + window.devicePixelRatio + 'x' + " +
        "(window.matchMedia('(display-mode: standalone)').matches ? ' · Home Screen' : ' · browser')",
)
