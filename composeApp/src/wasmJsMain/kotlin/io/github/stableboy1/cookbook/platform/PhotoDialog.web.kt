package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.window.DialogProperties

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
actual fun photoDialogProperties() = DialogProperties(
    dismissOnBackPress = true,
    dismissOnClickOutside = true,
    usePlatformDefaultWidth = false,
    usePlatformInsets = false,
    useSoftwareKeyboardInset = true,
    scrimColor = Color.Transparent,
    animateTransition = false,
)

@Composable
actual fun PlainDialogWindow() = Unit

actual fun LayoutCoordinates.originOnScreen(): Offset = positionInWindow()
