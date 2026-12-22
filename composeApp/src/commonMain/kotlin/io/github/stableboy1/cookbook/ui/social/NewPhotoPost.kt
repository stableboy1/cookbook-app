package io.github.stableboy1.cookbook.ui.social

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import io.github.stableboy1.cookbook.data.RecipeSummary
import io.github.stableboy1.cookbook.resources.new_post_recipe
import io.github.stableboy1.cookbook.resources.new_post_recipe_hint
import io.github.stableboy1.cookbook.resources.new_post_title
import io.github.stableboy1.cookbook.resources.search_recipes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.feed_new_post
import io.github.stableboy1.cookbook.resources.feed_photo_hint
import io.github.stableboy1.cookbook.resources.feed_photo_post
import io.github.stableboy1.cookbook.resources.feed_photo_text
import io.github.stableboy1.cookbook.resources.feed_photo_title
import io.github.stableboy1.cookbook.resources.photo_from_gallery
import io.github.stableboy1.cookbook.resources.photo_take
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.stringResource

/** "New post" at the bottom of the Feed. */
@Composable
internal fun NewPostButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth().height(60.dp),
    ) {
        Icon(Icons.Outlined.AddAPhoto, contentDescription = null)
        Text(stringResource(Res.string.feed_new_post), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 10.dp))
    }
}

/**
 * After "New post": take a new picture, pick one from the gallery, or post one of your own recipes
 * ([onRecipe]; not offered in a chat).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewPostSourceSheet(onCamera: () -> Unit, onGallery: () -> Unit, onDismiss: () -> Unit, onRecipe: (() -> Unit)? = null) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(if (onRecipe != null) Res.string.new_post_title else Res.string.feed_photo_title),
                style = MaterialTheme.typography.titleLarge,
                color = LocalAccent.current,
            )
            SourceRow(Icons.Outlined.PhotoCamera, stringResource(Res.string.photo_take), onClick = onCamera)
            SourceRow(Icons.Outlined.PhotoLibrary, stringResource(Res.string.photo_from_gallery), onClick = onGallery)
            if (onRecipe != null) {
                SourceRow(
                    Icons.AutoMirrored.Outlined.MenuBook,
                    stringResource(Res.string.new_post_recipe),
                    hint = stringResource(Res.string.new_post_recipe_hint),
                    onClick = onRecipe,
                )
            }
        }
    }
}

@Composable
private fun SourceRow(icon: ImageVector, title: String, hint: String? = null, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Icon(icon, contentDescription = null, tint = LocalAccent.current, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (hint != null) Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Pick one of your own recipes to post, with a search field. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PickRecipeSheet(recipes: List<RecipeSummary>, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = recipes.filter { it.title.contains(query.trim(), ignoreCase = true) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        // Always the same height, so the sheet doesn't jump while you search.
        Column(Modifier.fillMaxHeight(0.9f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.new_post_recipe), style = MaterialTheme.typography.titleLarge, color = LocalAccent.current)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(Res.string.search_recipes), maxLines = 1) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(shown, key = { it.id }) { recipe ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable { onPick(recipe.id) }.heightIn(min = 60.dp).padding(vertical = 4.dp),
                    ) {
                        RecipeImage(recipe.photoPath, contentDescription = null, modifier = Modifier.size(48.dp).clip(MaterialTheme.shapes.small))
                        Text(recipe.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** The photo just taken or picked, a text field, and Post. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewPhotoSheet(photoPath: String, sending: Boolean, onPost: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable(photoPath) { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.feed_photo_title), style = MaterialTheme.typography.titleLarge, color = LocalAccent.current)
            RecipeImage(
                photoPath,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(MaterialTheme.shapes.large),
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(500) },
                label = { Text(stringResource(Res.string.feed_photo_text)) },
                placeholder = { Text(stringResource(Res.string.feed_photo_hint)) },
                minLines = 2,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onPost(text) },
                enabled = !sending,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                if (sending) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text(stringResource(Res.string.feed_photo_post), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
