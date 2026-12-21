package io.github.stableboy1.cookbook.platform

actual val isWebApp: Boolean = false

actual fun webRedirectUrl(): String? = null

actual fun deviceDescription(): String {
    val metrics = runCatching { AppContext.get().resources.displayMetrics }.getOrNull()
    val screen = metrics?.let { " · screen ${it.widthPixels}×${it.heightPixels} @${it.density}x" }.orEmpty()
    return "Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT}) · " +
        "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}$screen"
}
