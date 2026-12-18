package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable

/** System back button/gesture handling (no-op where the platform has none). */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)

/** True if a screen part (cooking mode, an open chat, unsaved edits) wants the next Back itself. Web app only. */
expect fun hasPlatformBackHandler(): Boolean

/** Gives Back to the newest such handler; false if there was none. Web app only (other platforms have their own Back). */
expect fun dispatchPlatformBack(): Boolean
