package io.github.stableboy1.cookbook.ui.share

import io.github.stableboy1.cookbook.social.UpdateCheck
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import androidx.compose.material.icons.outlined.People
import io.github.stableboy1.cookbook.resources.share_friends_open
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.data.Recipe
import io.github.stableboy1.cookbook.data.RecipeShareText
import io.github.stableboy1.cookbook.data.ShareLabels
import io.github.stableboy1.cookbook.platform.ShareRequest
import io.github.stableboy1.cookbook.platform.rememberRecipeSharer
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.section_extra_info
import io.github.stableboy1.cookbook.resources.section_ingredients
import io.github.stableboy1.cookbook.resources.section_steps
import io.github.stableboy1.cookbook.resources.share_button
import io.github.stableboy1.cookbook.resources.share_chooser
import io.github.stableboy1.cookbook.resources.share_footer
import io.github.stableboy1.cookbook.resources.share_hint
import io.github.stableboy1.cookbook.resources.share_include_extra
import io.github.stableboy1.cookbook.resources.share_include_photo
import io.github.stableboy1.cookbook.resources.share_include_file
import io.github.stableboy1.cookbook.resources.share_include_file_hint
import io.github.stableboy1.cookbook.resources.share_include_photo_hint
import io.github.stableboy1.cookbook.resources.share_text_copied_hint
import io.github.stableboy1.cookbook.resources.share_title
import io.github.stableboy1.cookbook.ui.components.SwitchRow
import io.github.stableboy1.cookbook.ui.components.unitLabels
import org.jetbrains.compose.resources.stringResource

/** Photo is on by default (Seppe's choice), as is the extra info. The recipe file is opt-in. */
data class ShareOptions(
    val includePhoto: Boolean = true,
    val includeExtraInfo: Boolean = true,
    val includeRecipeFile: Boolean = false,
)

/** Returns a function that opens the phone's share sheet with the recipe as text (and photo). */
@Composable
fun rememberShareRecipe(backup: BackupService, onFailed: () -> Unit): (Recipe, ShareOptions) -> Unit {
    val sharer = rememberRecipeSharer(backup)
    val labels = ShareLabels(
        ingredients = stringResource(Res.string.section_ingredients),
        steps = stringResource(Res.string.section_steps),
        extraInfo = stringResource(Res.string.section_extra_info),
        footer = stringResource(Res.string.share_footer, UpdateCheck.SITE),
        units = unitLabels(),
    )
    val chooserTitle = stringResource(Res.string.share_chooser)
    val currentOnFailed by rememberUpdatedState(onFailed)
    return { recipe, options ->
        sharer.share(
            ShareRequest(
                recipeId = recipe.id,
                title = recipe.title,
                text = RecipeShareText.build(recipe, labels, options.includeExtraInfo),
                photoPath = recipe.photoPath.takeIf { options.includePhoto },
                includeRecipeFile = options.includeRecipeFile,
                chooserTitle = chooserTitle,
            ),
            onFailed = { currentOnFailed() },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareSheet(recipe: Recipe, onShare: (ShareOptions) -> Unit, onShareWithFriends: (() -> Unit)?, onDismiss: () -> Unit) {
    var includePhoto by rememberSaveable { mutableStateOf(true) }
    var includeExtra by rememberSaveable { mutableStateOf(true) }
    var includeFile by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(
                stringResource(Res.string.share_title, recipe.title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Text(
                stringResource(Res.string.share_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 8.dp),
            )
            if (recipe.photoPath != null) {
                SwitchRow(
                    title = stringResource(Res.string.share_include_photo),
                    subtitle = stringResource(Res.string.share_include_photo_hint),
                    checked = includePhoto,
                    onCheckedChange = { includePhoto = it },
                    icon = Icons.Outlined.Image,
                )
            }
            if (recipe.notes.isNotBlank()) {
                SwitchRow(
                    title = stringResource(Res.string.share_include_extra),
                    subtitle = recipe.notes.trim().lineSequence().first().let { if (it.length > 40) it.take(40) + "…" else it },
                    checked = includeExtra,
                    onCheckedChange = { includeExtra = it },
                    icon = Icons.AutoMirrored.Outlined.Notes,
                )
            }
            SwitchRow(
                title = stringResource(Res.string.share_include_file),
                subtitle = stringResource(Res.string.share_include_file_hint),
                checked = includeFile,
                onCheckedChange = { includeFile = it },
                icon = Icons.AutoMirrored.Outlined.MenuBook,
            )
            if ((recipe.photoPath != null && includePhoto) || includeFile) {
                Text(
                    stringResource(Res.string.share_text_copied_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
                )
            }
            Button(
                onClick = { onShare(ShareOptions(includePhoto, includeExtra, includeFile)) },
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).fillMaxWidth().height(60.dp),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.share_button), style = MaterialTheme.typography.titleSmall)
            }
            // Signed in, friends come first and this sheet is only for other apps.
            if (onShareWithFriends != null) {
                OutlinedButton(
                    onClick = onShareWithFriends,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).fillMaxWidth().height(56.dp),
                ) {
                    Icon(Icons.Outlined.People, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.share_friends_open), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}
