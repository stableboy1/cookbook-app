package io.github.stableboy1.cookbook.ui.detail

import androidx.compose.foundation.layout.Arrangement
import io.github.stableboy1.cookbook.resources.share_friends_done
import io.github.stableboy1.cookbook.social.SocialService
import io.github.stableboy1.cookbook.ui.share.ShareToFriendsSheet
import io.github.stableboy1.cookbook.ui.social.message
import androidx.compose.material.icons.filled.Timer
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import io.github.stableboy1.cookbook.resources.timer_step_label
import io.github.stableboy1.cookbook.resources.timer_title
import io.github.stableboy1.cookbook.timer.StepTimes
import io.github.stableboy1.cookbook.timer.TimerManager
import io.github.stableboy1.cookbook.ui.timer.RunningTimers
import io.github.stableboy1.cookbook.ui.timer.TimerSheet
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.data.Ingredient
import io.github.stableboy1.cookbook.data.Recipe
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.delete
import io.github.stableboy1.cookbook.resources.delete_confirm_body
import io.github.stableboy1.cookbook.resources.delete_confirm_title
import io.github.stableboy1.cookbook.resources.edit
import io.github.stableboy1.cookbook.resources.favorite_add
import io.github.stableboy1.cookbook.resources.favorite_remove
import io.github.stableboy1.cookbook.resources.section_extra_info
import io.github.stableboy1.cookbook.resources.section_ingredients
import io.github.stableboy1.cookbook.resources.section_steps
import io.github.stableboy1.cookbook.resources.share
import io.github.stableboy1.cookbook.resources.share_failed
import io.github.stableboy1.cookbook.resources.tag_delete_everywhere
import io.github.stableboy1.cookbook.resources.tag_options
import io.github.stableboy1.cookbook.resources.tag_remove_here
import io.github.stableboy1.cookbook.resources.tag_removed
import io.github.stableboy1.cookbook.resources.undo
import io.github.stableboy1.cookbook.platform.KeepScreenOn
import io.github.stableboy1.cookbook.ui.components.DeleteTagDialog
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.components.unitLabel
import io.github.stableboy1.cookbook.ui.share.ShareSheet
import io.github.stableboy1.cookbook.ui.share.rememberShareRecipe
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    keepScreenOn: Boolean,
    backup: BackupService,
    timers: TimerManager,
    social: SocialService,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onFriends: () -> Unit,
) {
    var sharingWithFriends by rememberSaveable { mutableStateOf(false) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val runningTimers by timers.timers.collectAsStateWithLifecycle()
    var timerSheet by rememberSaveable { mutableStateOf(false) }
    val tagUsage by viewModel.tagUsage.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var deleteTag by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Someone looking at a recipe is probably cooking: don't let the screen dim or lock.
    if (keepScreenOn) KeepScreenOn()
    var sharing by rememberSaveable { mutableStateOf(false) }
    val shareRecipe = rememberShareRecipe(backup, onFailed = {
        scope.launch { snackbar.showSnackbar(getString(Res.string.share_failed)) }
    })

    // Recipe gone (deleted): leave the screen.
    LaunchedEffect(state) {
        if (state is DetailState.Missing) onBack()
    }

    val recipe = (state as? DetailState.Loaded)?.recipe

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                actions = {
                    if (recipe != null) {
                        IconButton(onClick = { timerSheet = true }) {
                            Icon(Icons.Filled.Timer, contentDescription = stringResource(Res.string.timer_title))
                        }
                        IconButton(onClick = { sharing = true }) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(Res.string.share))
                        }
                        IconButton(onClick = viewModel::toggleFavorite) {
                            Icon(
                                imageVector = if (recipe.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = stringResource(
                                    if (recipe.isFavorite) Res.string.favorite_remove else Res.string.favorite_add,
                                ),
                                tint = LocalAccent.current,
                            )
                        }
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(Res.string.edit))
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(Res.string.delete))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = { RunningTimers(runningTimers, timers, Modifier.navigationBarsPadding()) },
    ) { padding ->
        if (recipe != null) {
            val stepLabel = stringResource(Res.string.timer_step_label)
            RecipeContent(
                recipe = recipe,
                onStepTime = { step, seconds -> timers.start(stepLabel.replace("%1\$d", step.toString()).replace("%2\$s", recipe.title), seconds.toLong()) },
                onRemoveTag = { tag ->
                    viewModel.removeTag(tag)
                    scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        val result = snackbar.showSnackbar(
                            message = getString(Res.string.tag_removed, tag),
                            actionLabel = getString(Res.string.undo),
                            duration = SnackbarDuration.Long,
                        )
                        if (result == SnackbarResult.ActionPerformed) viewModel.undoRemoveTag(tag)
                    }
                },
                onDeleteTag = { tag -> deleteTag = tag },
                modifier = Modifier.padding(padding),
            )
        }
    }

    if (timerSheet && recipe != null) {
        TimerSheet(
            defaultName = recipe.title,
            onStart = { label, seconds ->
                timers.start(label, seconds)
                timerSheet = false
            },
            onDismiss = { timerSheet = false },
        )
    }

    if (sharing && recipe != null) {
        ShareSheet(
            recipe = recipe,
            onShare = { options ->
                sharing = false
                shareRecipe(recipe, options)
            },
            onShareWithFriends = {
                sharing = false
                sharingWithFriends = true
            },
            onDismiss = { sharing = false },
        )
    }

    if (sharingWithFriends && recipe != null) {
        ShareToFriendsSheet(
            recipe = recipe,
            social = social,
            onSignIn = {
                sharingWithFriends = false
                onFriends()
            },
            onDone = { error ->
                sharingWithFriends = false
                scope.launch {
                    snackbar.showSnackbar(
                        if (error == null) {
                            getString(Res.string.share_friends_done)
                        } else {
                            getString(error.problem.message()) + (error.detail?.let { "\n($it)" } ?: "")
                        },
                    )
                }
            },
            onDismiss = { sharingWithFriends = false },
        )
    }

    deleteTag?.let { tag ->
        DeleteTagDialog(
            name = tag,
            recipeCount = tagUsage[tag.lowercase()] ?: 1,
            onConfirm = {
                deleteTag = null
                viewModel.deleteTagEverywhere(tag)
            },
            onDismiss = { deleteTag = null },
        )
    }

    if (confirmDelete && recipe != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(Res.string.delete_confirm_title)) },
            text = { Text(stringResource(Res.string.delete_confirm_body, recipe.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.delete(onDeleted = onBack)
                    },
                ) {
                    Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(Res.string.cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecipeContent(
    recipe: Recipe,
    onStepTime: (step: Int, seconds: Int) -> Unit,
    onRemoveTag: (String) -> Unit,
    onDeleteTag: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item {
            RecipeImage(
                photoPath = recipe.photoPath,
                contentDescription = recipe.title,
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
            )
        }
        item {
            Text(
                recipe.title,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp),
            )
        }
        if (recipe.tags.isNotEmpty()) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    recipe.tags.forEach { tag ->
                        TagChip(tag, onRemove = { onRemoveTag(tag) }, onDeleteEverywhere = { onDeleteTag(tag) })
                    }
                }
            }
        }
        if (recipe.ingredients.isNotEmpty()) {
            item { SectionTitle(stringResource(Res.string.section_ingredients)) }
            itemsIndexed(recipe.ingredients) { index, ingredient ->
                IngredientLine(ingredient)
                if (index < recipe.ingredients.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
        if (recipe.steps.isNotEmpty()) {
            item { SectionTitle(stringResource(Res.string.section_steps)) }
            itemsIndexed(recipe.steps) { index, step ->
                StepLine(number = index + 1, text = step, onTime = { seconds -> onStepTime(index + 1, seconds) })
            }
        }
        if (recipe.notes.isNotBlank()) {
            item { SectionTitle(stringResource(Res.string.section_extra_info)) }
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                ) {
                    Text(
                        recipe.notes,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
        item { Box(Modifier.navigationBarsPadding()) }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        color = LocalAccent.current,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
    )
}

@Composable
private fun IngredientLine(ingredient: Ingredient) {
    val amount = listOf(ingredient.quantity, unitLabel(ingredient.unit)).filter { it.isNotBlank() }.joinToString(" ")
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        if (amount.isNotEmpty()) {
            Text(
                amount,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.widthIn(min = 96.dp, max = 140.dp).padding(end = 12.dp),
            )
        }
        Text(ingredient.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun StepLine(number: Int, text: String, onTime: (Int) -> Unit) {
    // Times like "20 min" become tap-to-start timer buttons.
    val accent = MaterialTheme.colorScheme.primary
    val chipBackground = MaterialTheme.colorScheme.primaryContainer
    val annotated = remember(text, accent, chipBackground) {
        buildAnnotatedString {
            var last = 0
            StepTimes.find(text).forEach { time ->
                append(text.substring(last, time.range.first))
                withLink(
                    LinkAnnotation.Clickable(
                        tag = "timer",
                        styles = TextLinkStyles(SpanStyle(color = accent, background = chipBackground, fontWeight = FontWeight.Bold)),
                        linkInteractionListener = { onTime(time.seconds) },
                    ),
                ) { append("\u23F1\u00A0" + text.substring(time.range)) }
                last = time.range.last + 1
            }
            append(text.substring(last))
        }
    }
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(32.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    number.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
        Text(
            annotated,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(start = 14.dp, top = 2.dp),
        )
    }
}

/** A tag on the recipe page. Tapping it offers: remove from this recipe, or delete it everywhere. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TagChip(name: String, onRemove: () -> Unit, onDeleteEverywhere: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val description = stringResource(Res.string.tag_options, name)
    Box {
        Surface(
            onClick = { open = true },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.heightIn(min = 40.dp).semantics { contentDescription = description },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            ) {
                Text(
                    name,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Icon(
                    Icons.Filled.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.padding(start = 6.dp).size(16.dp),
                )
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.tag_remove_here)) },
                leadingIcon = { Icon(Icons.Filled.Close, contentDescription = null) },
                onClick = {
                    open = false
                    onRemove()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.tag_delete_everywhere), color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                onClick = {
                    open = false
                    onDeleteEverywhere()
                },
            )
        }
    }
}
