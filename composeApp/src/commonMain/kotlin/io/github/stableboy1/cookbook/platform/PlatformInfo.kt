package io.github.stableboy1.cookbook.platform

/** True in the iPhone/iPad web app (updates itself; no APK download or update check). */
expect val isWebApp: Boolean

/** Where Google sign-in returns to in the web app (this page); null on phones (they sign in natively). */
expect fun webRedirectUrl(): String?
