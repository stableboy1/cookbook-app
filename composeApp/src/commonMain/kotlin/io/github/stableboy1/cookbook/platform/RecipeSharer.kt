package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable

/** Opens the phone's share sheet (WhatsApp, Messenger, mail, ...). */
interface RecipeSharer {
    /** Returns false if nothing could be opened. */
    fun share(subject: String, text: String, photoPath: String?, chooserTitle: String): Boolean
}

@Composable
expect fun rememberRecipeSharer(): RecipeSharer
