package io.github.stableboy1.cookbook.platform

/** Part of a photo, as fractions (0..1) of its width and height. */
data class CropRect(val left: Float, val top: Float, val width: Float, val height: Float)

/** Saves the [crop] part of the photo at [path] as a new photo file. Returns its path, or null. */
expect suspend fun cropPhoto(path: String, crop: CropRect): String?

/** A small (512 px) JPEG of the photo at [path], for a profile picture. */
expect suspend fun avatarJpeg(path: String): ByteArray?
