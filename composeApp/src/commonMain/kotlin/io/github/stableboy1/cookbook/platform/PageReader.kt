package io.github.stableboy1.cookbook.platform

/** One line of printed text, with its left and right edge in the photo (pixels). */
data class TextLine(val text: String, val left: Float, val right: Float)

/** A block (paragraph) of printed text and where it is in the photo (pixels). */
data class TextBlock(val lines: List<TextLine>, val left: Float, val top: Float, val right: Float, val bottom: Float)

/** Scanned cookbook pages are kept larger than recipe photos, so small print stays readable. */
const val SCAN_PHOTO_SIDE = 2400

/** True where the app can read text from a photo (Android: ML Kit, web: Tesseract). */
expect val canReadPageText: Boolean

/**
 * Reads the printed text in the photo at [path], on the device itself (nothing is uploaded).
 * Returns the blocks of text (empty when there is none), or null when reading failed.
 */
expect suspend fun readPageText(path: String): List<TextBlock>?

/** A normal-sized recipe photo (~1600 px) made from a scanned page; returns its path, or null. */
expect suspend fun recipePhotoFromScan(path: String): String?
