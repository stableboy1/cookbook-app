package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable
import io.github.stableboy1.cookbook.data.BackupService

data class ShareRequest(
    val recipeId: Long,
    val title: String,
    val text: String,
    /** Sent as a picture, or null for text only. */
    val photoPath: String?,
    /** Adds a small file that opens in Seppe’s cookbook (recipe and photo). */
    val includeRecipeFile: Boolean,
    val chooserTitle: String,
)

/** Opens the phone's share sheet (WhatsApp, Messenger, mail, ...). */
interface RecipeSharer {
    fun share(request: ShareRequest, onFailed: () -> Unit)
}

@Composable
expect fun rememberRecipeSharer(backup: BackupService): RecipeSharer
