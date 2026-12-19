package io.github.stableboy1.cookbook.platform

/** Part of a photo, as fractions (0..1) of its width and height. */
data class CropRect(val left: Float, val top: Float, val width: Float, val height: Float)

/** Saves the [crop] part of the photo at [path] as a new photo file. Returns its path, or null. */
expect suspend fun cropPhoto(path: String, crop: CropRect): String?

/** The photo at [path] as a JPEG of at most 2 MB, for sharing with friends. */
expect suspend fun shareJpeg(path: String): ByteArray?

/** A small (512 px) JPEG of the photo at [path], for a profile picture. */
expect suspend fun avatarJpeg(path: String): ByteArray?

/** Saves a JPEG as a recipe photo (same as a picked photo); returns its path, or null. */
expect suspend fun storePhotoBytes(bytes: ByteArray): String?
