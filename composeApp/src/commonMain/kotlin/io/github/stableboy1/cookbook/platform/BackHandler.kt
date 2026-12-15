package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable

/** System back button/gesture handling (no-op where the platform has none). */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)
