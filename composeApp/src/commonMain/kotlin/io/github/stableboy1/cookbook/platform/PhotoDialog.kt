package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.window.DialogProperties

/** A dialog over the whole screen that brings its own background and animation. */
expect fun photoDialogProperties(): DialogProperties

/** Inside such a dialog: switches off the phone's own dialog animation and dimming. */
@Composable
expect fun PlainDialogWindow()

/** Top left corner, in a measure that's the same for the page and a dialog above it. */
expect fun LayoutCoordinates.originOnScreen(): Offset
