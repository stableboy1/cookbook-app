package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable

interface PhotoPicker {
    /** Opens the camera right away. */
    fun takePicture()

    /** Opens the system photo picker. */
    fun pickFromGallery()
}

/**
 * Returns a picker whose results are compressed (longest side ~1600 px), saved in app storage,
 * and passed to [onPhoto] as a file path. [onError] runs when no photo could be taken or read.
 */
@Composable
expect fun rememberPhotoPicker(onPhoto: (String) -> Unit, onError: () -> Unit): PhotoPicker
