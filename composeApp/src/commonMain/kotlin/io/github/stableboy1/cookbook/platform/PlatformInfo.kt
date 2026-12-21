package io.github.stableboy1.cookbook.platform

/** True in the iPhone/iPad web app (updates itself; no APK download or update check). */
expect val isWebApp: Boolean

/** Where Google sign-in returns to in the web app (this page); null on phones (they sign in natively). */
expect fun webRedirectUrl(): String?

/** Set by the web app: colours the browser around the app (iPhone status bar, overscroll) to match the theme. */
var themeBackgroundHook: ((argb: Int) -> Unit)? = null

/** Phone or browser, system version and screen, for problem reports (no personal data). */
expect fun deviceDescription(): String
