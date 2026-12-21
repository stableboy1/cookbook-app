package io.github.stableboy1.cookbook.platform

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

actual fun hasPlatformBackHandler(): Boolean = false

actual fun dispatchPlatformBack(): Boolean = false

@Composable
actual fun rememberBackGesture(): BackGesture? = null
