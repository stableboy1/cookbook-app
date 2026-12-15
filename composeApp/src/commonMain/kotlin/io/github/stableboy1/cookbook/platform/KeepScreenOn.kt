package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable

/** Keeps the screen from dimming or locking while this is on screen (e.g. an open recipe). */
@Composable
expect fun KeepScreenOn()
