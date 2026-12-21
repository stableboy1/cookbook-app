package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.window.DialogProperties

actual fun photoDialogProperties() =
    DialogProperties(usePlatformDefaultWidth = false, usePlatformInsets = false, scrimColor = Color.Transparent)

@Composable
actual fun PlainDialogWindow() = Unit

actual fun LayoutCoordinates.originOnScreen(): Offset = positionInWindow()
