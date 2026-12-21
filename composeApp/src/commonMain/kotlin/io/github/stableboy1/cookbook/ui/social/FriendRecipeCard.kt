package io.github.stableboy1.cookbook.ui.social

import io.github.stableboy1.cookbook.ui.components.TappablePhoto
import io.github.stableboy1.cookbook.ui.report.showError
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.feed_hide_recipe
import io.github.stableboy1.cookbook.resources.feed_save
import io.github.stableboy1.cookbook.resources.feed_show_recipe
import io.github.stableboy1.cookbook.resources.friend_recipes_empty
import io.github.stableboy1.cookbook.resources.friend_recipes_not_shared
import io.github.stableboy1.cookbook.resources.try_again
import io.github.stableboy1.cookbook.social.FriendRecipe
import io.github.stableboy1.cookbook.social.SocialException
import io.github.stableboy1.cookbook.social.SocialProblem
import io.github.stableboy1.cookbook.ui.components.SaveToCookbookButton
import io.github.stableboy1.cookbook.ui.components.ShimmerImage
import io.github.stableboy1.cookbook.ui.components.VegetarianMark
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** One of a friend's shared recipes, on their profile page. */
@Composable
internal fun FriendRecipeCard(recipe: FriendRecipe, saving: Boolean, saved: Boolean, onSave: () -> Unit) {
    var expanded by rememberSaveable(recipe.localId) { mutableStateOf(false) }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
        Column {
            if (recipe.photoUrl != null) {
                TappablePhoto(
                    model = recipe.photoUrl,
                    contentDescription = recipe.title,
                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                )
            }
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(recipe.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f, fill = false))
                    if (recipe.recipe.vegetarian) VegetarianMark()
                }
                if (expanded) HideRecipeButton { expanded = false }
                if (expanded) RecipeDetails(recipe.recipe)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { expanded = !expanded }) {
                        Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
                        Text(stringResource(if (expanded) Res.string.feed_hide_recipe else Res.string.feed_show_recipe))
                    }
                    Box(Modifier.weight(1f))
                    SaveToCookbookButton(saving = saving, saved = saved, onSave = onSave)
                }
            }
        }
    }
}
