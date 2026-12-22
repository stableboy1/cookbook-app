package io.github.stableboy1.cookbook.ui.social

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.feed_in_cookbook
import io.github.stableboy1.cookbook.resources.feed_save
import io.github.stableboy1.cookbook.resources.feed_save_short
import io.github.stableboy1.cookbook.resources.feed_saved_short
import io.github.stableboy1.cookbook.resources.time_minutes
import io.github.stableboy1.cookbook.social.FriendRecipe
import io.github.stableboy1.cookbook.social.PostRecipe
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.components.SaveToCookbookButton
import io.github.stableboy1.cookbook.ui.components.ShimmerImage
import io.github.stableboy1.cookbook.ui.components.TappablePhoto
import io.github.stableboy1.cookbook.ui.components.VegetarianMark
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.stringResource

/** A friend's whole recipe (from the Feed, a chat or their page), with Save at the bottom. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SharedRecipeSheet(
    title: String,
    recipe: PostRecipe,
    photoUrl: String?,
    saving: Boolean,
    saved: Boolean,
    /** Null for your own recipes: they are in your cookbook already. */
    onSave: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight(0.92f)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (photoUrl != null) {
                    TappablePhoto(photoUrl, title, Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(MaterialTheme.shapes.large))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f, fill = false))
                    if (recipe.vegetarian) VegetarianMark()
                }
                RecipeDetails(recipe)
            }
            if (onSave != null) {
                SaveToCookbookButton(
                    saving = saving,
                    saved = saved,
                    onSave = onSave,
                    modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth().heightIn(min = 56.dp),
                )
            }
        }
    }
}

/** The small "Save" on a post: a bookmark that fills once the recipe is in your cookbook. */
@Composable
internal fun SaveChip(saving: Boolean, saved: Boolean, onSave: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onSave,
        enabled = !saving && !saved,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
        modifier = modifier,
    ) {
        BookmarkIcon(saving, saved)
        Text(
            stringResource(if (saved) Res.string.feed_saved_short else Res.string.feed_save_short),
            color = LocalAccent.current,
            maxLines = 1,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

@Composable
private fun BookmarkIcon(saving: Boolean, saved: Boolean) {
    if (saving) {
        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
    } else {
        Icon(
            if (saved) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
            contentDescription = null,
            tint = LocalAccent.current,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** One of a friend's recipes on their page: like a card on your own Home, with a bookmark to save it. */
@Composable
internal fun FriendRecipeTile(
    recipe: FriendRecipe,
    saving: Boolean,
    saved: Boolean,
    onSave: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val saveLabel = stringResource(if (saved) Res.string.feed_in_cookbook else Res.string.feed_save)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = modifier,
    ) {
        Column(Modifier.clickable(onClick = onOpen)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1.15f)) {
                if (recipe.photoUrl != null) {
                    ShimmerImage(model = recipe.photoUrl, contentDescription = null, modifier = Modifier.matchParentSize())
                } else {
                    RecipeImage(null, contentDescription = null, modifier = Modifier.matchParentSize())
                }
                recipe.recipe.minutes?.let { minutes ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = androidx.compose.ui.graphics.Color(0xB3221F1A),
                        contentColor = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                    ) {
                        Text(
                            stringResource(Res.string.time_minutes, minutes),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 64.dp)) {
                Text(
                    recipe.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                )
                IconButton(onClick = onSave, enabled = !saving && !saved, modifier = Modifier.semanticsLabel(saveLabel)) {
                    BookmarkIcon(saving, saved)
                }
            }
        }
    }
}

private fun Modifier.semanticsLabel(label: String): Modifier =
    this.then(Modifier.semantics { contentDescription = label })
