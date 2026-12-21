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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

/** A friend's cookbook, when they share it ("Friends can see my recipes"). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendRecipesScreen(viewModel: FeedViewModel, friendId: String, onBack: () -> Unit) {
    val friends by viewModel.friends.collectAsStateWithLifecycle()
    val friend = friends.friends.firstOrNull { it.id == friendId }
    var recipes by remember { mutableStateOf<List<FriendRecipe>?>(null) }
    var problem by remember { mutableStateOf<SocialProblem?>(null) }
    var attempt by remember { mutableStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val reportProblem = io.github.stableboy1.cookbook.ui.report.LocalReportProblem.current
    LaunchedEffect(Unit) {
        viewModel.messages.collect { m ->
            val text = getString(m.text) + (m.detail?.let { "\n($it)" } ?: "")
            // An error (it has a technical reason): offer "Report".
            if (m.detail != null) snackbar.showError(text, reportProblem)
            else snackbar.showSnackbar(text)
        }
    }
    LaunchedEffect(friend?.id, attempt) {
        if (friend == null) {
            if (attempt > 0) viewModel.refresh()
            return@LaunchedEffect
        }
        problem = null
        recipes = try {
            viewModel.social.friendRecipes(friend)
        } catch (e: SocialException) {
            problem = e.problem
            null
        }
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(friend?.name.orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            val list = recipes
            when {
                problem != null || (friend == null && viewModel.offline) -> Column(
                    Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val p = problem
                    if (p == null || p == SocialProblem.NO_CONNECTION) OfflineBanner()
                    else Text(stringResource(p.message()), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(onClick = { attempt++ }) { Text(stringResource(Res.string.try_again)) }
                }
                friend == null || list == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                list.isEmpty() -> Text(
                    stringResource(if (friend.shareRecipes) Res.string.friend_recipes_empty else Res.string.friend_recipes_not_shared, friend.name),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                ) {
                    items(list, key = { it.localId }) { recipe ->
                        val key = "${recipe.owner.id}/${recipe.localId}"
                        FriendRecipeCard(recipe, saving = key in viewModel.saving, saved = key in viewModel.savedKeys, onSave = { viewModel.save(recipe) })
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendRecipeCard(recipe: FriendRecipe, saving: Boolean, saved: Boolean, onSave: () -> Unit) {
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
