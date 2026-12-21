package io.github.stableboy1.cookbook.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import io.github.stableboy1.cookbook.ui.components.readableWidth
import io.github.stableboy1.cookbook.ui.components.screenLeaves
import io.github.stableboy1.cookbook.ui.components.screenArrives
import io.github.stableboy1.cookbook.ui.components.rememberPhotoOrigin
import io.github.stableboy1.cookbook.ui.components.photoOrigin
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedContent
import io.github.stableboy1.cookbook.resources.cook_stop
import io.github.stableboy1.cookbook.resources.cook_continue
import io.github.stableboy1.cookbook.ui.home.homeChipColors
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import io.github.stableboy1.cookbook.ui.components.FullScreenPhoto
import io.github.stableboy1.cookbook.ui.report.showError
import io.github.stableboy1.cookbook.ui.timer.trackLastTap
import io.github.stableboy1.cookbook.ui.timer.FlyingTimer
import io.github.stableboy1.cookbook.ui.timer.TimerFlight
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.Offset
import io.github.stableboy1.cookbook.ui.components.RollingText
import io.github.stableboy1.cookbook.ui.components.linkified
import io.github.stableboy1.cookbook.ui.components.StarRating
import io.github.stableboy1.cookbook.ui.components.difficultyLabel
import io.github.stableboy1.cookbook.ui.plan.PlanDayDialog
import io.github.stableboy1.cookbook.ui.plan.formatDay
import io.github.stableboy1.cookbook.resources.plan_added
import io.github.stableboy1.cookbook.resources.plan_button
import io.github.stableboy1.cookbook.resources.collection_add
import androidx.compose.material3.AssistChip
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import io.github.stableboy1.cookbook.ui.components.Motion
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.stableboy1.cookbook.resources.servings_count
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import io.github.stableboy1.cookbook.data.QuantityScaler
import io.github.stableboy1.cookbook.ui.components.HeartIcon
import io.github.stableboy1.cookbook.data.IngredientParser
import io.github.stableboy1.cookbook.platform.PlatformBackHandler
import io.github.stableboy1.cookbook.resources.cook_start
import io.github.stableboy1.cookbook.resources.scale_label
import io.github.stableboy1.cookbook.resources.share_friends_done
import io.github.stableboy1.cookbook.social.SocialService
import io.github.stableboy1.cookbook.ui.share.ShareToFriendsSheet
import io.github.stableboy1.cookbook.ui.social.message
import androidx.compose.material.icons.filled.Timer
import io.github.stableboy1.cookbook.resources.timer_step_label
import io.github.stableboy1.cookbook.resources.timer_title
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
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.BoxWithConstraints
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
import io.github.stableboy1.cookbook.ui.components.TextButton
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
import io.github.stableboy1.cookbook.resources.delete_recipe
import io.github.stableboy1.cookbook.resources.more_options
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Calculate
import io.github.stableboy1.cookbook.data.UnitConverter
import io.github.stableboy1.cookbook.ui.components.LocalMetric
import io.github.stableboy1.cookbook.ui.components.ConverterSheet
import io.github.stableboy1.cookbook.resources.metric_toggle
import io.github.stableboy1.cookbook.resources.converter_title
import io.github.stableboy1.cookbook.ui.components.formatMinutes
import io.github.stableboy1.cookbook.ui.components.sharedRecipePhoto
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
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material3.AssistChipDefaults
import io.github.stableboy1.cookbook.resources.shopping_add_recipe
import io.github.stableboy1.cookbook.resources.shopping_added
import io.github.stableboy1.cookbook.resources.shopping_open
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material3.IconToggleButton
import androidx.compose.ui.graphics.Color
import io.github.stableboy1.cookbook.resources.vegetarian
import io.github.stableboy1.cookbook.resources.vegetarian_off
import io.github.stableboy1.cookbook.resources.vegetarian_on
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.SmallFloatingActionButton
import io.github.stableboy1.cookbook.platform.rememberPhotoPicker
import io.github.stableboy1.cookbook.ui.edit.PhotoCropDialog
import io.github.stableboy1.cookbook.resources.photo_change
import io.github.stableboy1.cookbook.resources.photo_take
import io.github.stableboy1.cookbook.resources.photo_from_gallery
import io.github.stableboy1.cookbook.resources.edit_section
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
    onEditStep: (Int) -> Unit,
    onFriends: () -> Unit,
    onOpenShopping: () -> Unit,
) {
    var sharingWithFriends by rememberSaveable { mutableStateOf(false) }
    // Signed in: friends first, with "Another app" below them. Signed out: straight to the other apps.
    val signedIn = social.account.collectAsStateWithLifecycle().value is io.github.stableboy1.cookbook.social.Account.SignedIn
    // "Change photo" on the recipe page: pick or take one, frame it, saved right away.
    val photoPicker = rememberPhotoPicker(onPhoto = viewModel::onPhotoPicked, onError = {})
    viewModel.adjustingPhoto?.let { path ->
        PhotoCropDialog(
            path = path,
            onDone = { viewModel.onPhotoAdjusted(it) },
            onCancel = { viewModel.onPhotoAdjusted(null) },
        )
    }
    var scale by rememberSaveable { mutableStateOf(1.0) }
    var metric by rememberSaveable { mutableStateOf(false) }
    var converter by rememberSaveable { mutableStateOf(false) }
    var checked by rememberSaveable { mutableStateOf(listOf<Int>()) }
    var cooking by rememberSaveable { mutableStateOf(false) }
    val timesCooked by viewModel.timesCooked.collectAsStateWithLifecycle()
    var cookStep by rememberSaveable { mutableStateOf(CookingProgress.stepOf(viewModel.recipeId)) }
    val setCookStep = { step: Int -> cookStep = step; CookingProgress.save(viewModel.recipeId, step) }
    var finished by rememberSaveable { mutableStateOf(false) }
    var cookedCount by rememberSaveable { mutableStateOf(0) }
    val closeCooking = { cooking = false; finished = false }
    PlatformBackHandler(enabled = cooking || finished) {
        if (finished) setCookStep(0)
        closeCooking()
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val runningTimers by timers.timers.collectAsStateWithLifecycle()
    var timerSheet by rememberSaveable { mutableStateOf(false) }
    val tagUsage by viewModel.tagUsage.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var deleteTag by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val reportProblem = io.github.stableboy1.cookbook.ui.report.LocalReportProblem.current

    // Someone looking at a recipe is probably cooking: don't let the screen dim or lock.
    if (keepScreenOn) KeepScreenOn()
    var sharing by rememberSaveable { mutableStateOf(false) }
    val onShare = { if (signedIn) sharingWithFriends = true else sharing = true }
    val shareRecipe = rememberShareRecipe(backup, onFailed = {
        scope.launch { snackbar.showError(getString(Res.string.share_failed), reportProblem) }
    })

    // Recipe gone (deleted): leave the screen.
    LaunchedEffect(state) {
        if (state is DetailState.Missing) onBack()
    }

    val recipe = (state as? DetailState.Loaded)?.recipe
    var collectionsSheet by rememberSaveable { mutableStateOf(false) }
    var planning by rememberSaveable { mutableStateOf(false) }
    val allCollections by viewModel.collections.collectAsStateWithLifecycle()

    // Photo is item 0, the name item 1.
    val listState = rememberLazyListState()
    val scrolled by remember { derivedStateOf { listState.firstVisibleItemIndex > 1 } }

    // Where the last tap was, so a timer started from a step can fly from there to its bar.
    var lastTap by remember { mutableStateOf(Offset.Unspecified) }
    var flight by remember { mutableStateOf<TimerFlight?>(null) }
    Box(Modifier.fillMaxSize().trackLastTap { lastTap = it }) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    title = {
                        // The recipe's name moves up here once it has scrolled away, and while cooking.
                        AnimatedVisibility(
                            recipe != null && (cooking || scrolled),
                            enter = fadeIn(tween(Motion.SHORT)),
                            exit = fadeOut(tween(Motion.SHORT)),
                        ) {
                            Text(
                                recipe?.title.orEmpty(),
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { if (cooking) closeCooking() else onBack() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(if (cooking) Res.string.cook_stop else Res.string.back),
                            )
                        }
                    },
                    actions = {
                        if (recipe != null) {
                            IconButton(onClick = { timerSheet = true }) {
                                Icon(Icons.Filled.Timer, contentDescription = stringResource(Res.string.timer_title))
                            }
                        }
                        if (recipe != null && !cooking) {
                            val favoriteLabel = stringResource(if (recipe.isFavorite) Res.string.favorite_remove else Res.string.favorite_add)
                            if (!scrolled) {
                                IconButton(onClick = onShare) {
                                    Icon(Icons.Filled.Share, contentDescription = stringResource(Res.string.share))
                                }
                                IconButton(onClick = viewModel::toggleFavorite) {
                                    HeartIcon(liked = recipe.isFavorite, contentDescription = favoriteLabel, likedColor = LocalAccent.current)
                                }
                                IconButton(onClick = onEdit) {
                                    Icon(Icons.Filled.Edit, contentDescription = stringResource(Res.string.edit))
                                }
                            }
                            // Delete sits behind ⋮, away from Edit, so one slip can't remove a recipe.
                            Box {
                                var moreMenu by remember { mutableStateOf(false) }
                                IconButton(onClick = { moreMenu = true }) {
                                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.more_options))
                                }
                                DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                                    @Composable
                                    fun Item(label: String, icon: ImageVector, onClick: () -> Unit) = DropdownMenuItem(
                                        text = { Text(label) },
                                        leadingIcon = { Icon(icon, contentDescription = null) },
                                        onClick = { moreMenu = false; onClick() },
                                    )
                                    // Scrolled down, the name takes the place of these buttons.
                                    if (scrolled) {
                                        Item(stringResource(Res.string.share), Icons.Filled.Share, onShare)
                                        Item(
                                            favoriteLabel,
                                            if (recipe.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            viewModel::toggleFavorite,
                                        )
                                        Item(stringResource(Res.string.edit), Icons.Filled.Edit, onEdit)
                                    }
                                    Item(stringResource(Res.string.converter_title), Icons.Filled.Calculate) { converter = true }
                                    Item(stringResource(Res.string.delete_recipe), Icons.Filled.Delete) { confirmDelete = true }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
            },
            bottomBar = {
                Column(Modifier.background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
                    RunningTimers(runningTimers, timers)
                    // Always in reach, so the ingredients can start higher on the page.
                    if (recipe != null && !cooking && recipe.steps.isNotEmpty()) {
                        val step = cookStep.coerceIn(0, recipe.steps.lastIndex)
                        Button(
                            onClick = { cooking = true },
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.readableWidth().padding(horizontal = 16.dp, vertical = 10.dp).fillMaxWidth().heightIn(min = 56.dp),
                        ) {
                            Icon(Icons.Filled.Restaurant, contentDescription = null)
                            Text(
                                if (step > 0) stringResource(Res.string.cook_continue, step + 1) else stringResource(Res.string.cook_start),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(start = 10.dp),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            if (recipe != null) {
                val stepLabel = stringResource(Res.string.timer_step_label)
                val startTimer = { step: Int, seconds: Int ->
                    timers.start(stepLabel.replace("%1\$d", step.toString()).replace("%2\$s", recipe.title), seconds.toLong(), running = false)
                    if (lastTap.isSpecified) flight = TimerFlight(lastTap, (flight?.id ?: 0) + 1)
                }
                val toggle = { index: Int -> checked = if (index in checked) checked - index else checked + index }
                CompositionLocalProvider(LocalMetric provides metric) {
                // Cooking mode opens and closes like any other screen.
                AnimatedContent(
                    targetState = cooking,
                    transitionSpec = { (screenArrives(targetState) togetherWith screenLeaves(targetState)).using(null) },
                ) { cookingNow ->
                if (cookingNow) {
                    CookingMode(
                        recipe = recipe,
                        scale = scale,
                        checked = checked.toSet(),
                        onToggle = toggle,
                        onStepTime = startTimer,
                        step = cookStep,
                        onStep = setCookStep,
                        onDone = {
                            cookedCount = timesCooked + 1
                            viewModel.markCooked()
                            finished = true
                            CookingProgress.save(viewModel.recipeId, 0)
                        },
                        modifier = Modifier.padding(padding),
                    )
                } else RecipeContent(
                    recipe = recipe,
                    scale = scale,
                    onScale = { scale = it },
                    checked = checked.toSet(),
                    onToggle = toggle,
                    onStepTime = startTimer,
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
                    onRate = viewModel::setRating,
                    onCollections = { collectionsSheet = true },
                    onPlan = { planning = true },
                    onMetric = { metric = !metric },
                    listState = listState,
                    onEditStep = onEditStep,
                    onChangePhoto = { camera -> if (camera) photoPicker.takePicture() else photoPicker.pickFromGallery() },
                    onVegetarian = { on ->
                        viewModel.setVegetarian(on)
                        scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            snackbar.showSnackbar(getString(if (on) Res.string.vegetarian_on else Res.string.vegetarian_off))
                        }
                    },
                    onShopping = {
                        viewModel.addToShopping(scale)
                        scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            val result = snackbar.showSnackbar(
                                getString(Res.string.shopping_added),
                                actionLabel = getString(Res.string.shopping_open),
                                duration = SnackbarDuration.Short,
                            )
                            if (result == SnackbarResult.ActionPerformed) onOpenShopping()
                        }
                    },
                    modifier = Modifier.padding(padding),
                )
                }
                }
            }
        }
        flight?.let { f -> FlyingTimer(f, onLanded = { if (flight == f) flight = null }) }
        if (recipe != null) {
            CookedOverlay(
                visible = finished,
                recipe = recipe,
                timesCooked = cookedCount,
                onRate = viewModel::setRating,
                onClose = { closeCooking(); setCookStep(0) },
            )
        }
    }

    if (collectionsSheet && recipe != null) {
        CollectionsSheet(
            all = allCollections,
            selected = recipe.collections.map { it.id }.toSet(),
            onToggle = viewModel::setInCollection,
            onCreate = viewModel::addToNewCollection,
            onDismiss = { collectionsSheet = false },
        )
    }

    if (planning && recipe != null) {
        PlanDayDialog(
            repository = viewModel.repository,
            onPick = { day ->
                planning = false
                viewModel.plan(day)
                scope.launch { snackbar.showSnackbar(getString(Res.string.plan_added, formatDay(day))) }
            },
            onDismiss = { planning = false },
        )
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
            onShareWithFriends = if (signedIn) null else ({
                sharing = false
                sharingWithFriends = true
            }),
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
            onOtherApp = {
                sharingWithFriends = false
                sharing = true
            },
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

    if (converter) ConverterSheet(onDismiss = { converter = false })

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
    onMetric: () -> Unit,
    listState: LazyListState,
    onShopping: () -> Unit,
    onVegetarian: (Boolean) -> Unit,
    onEditStep: (Int) -> Unit,
    onChangePhoto: (camera: Boolean) -> Unit,
    recipe: Recipe,
    scale: Double,
    onScale: (Double) -> Unit,
    checked: Set<Int>,
    onToggle: (Int) -> Unit,
    onStepTime: (step: Int, seconds: Int) -> Unit,
    onRemoveTag: (String) -> Unit,
    onDeleteTag: (String) -> Unit,
    onRate: (Int?) -> Unit,
    onCollections: () -> Unit,
    onPlan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val header: LazyListScope.() -> Unit = {
        item {
            Box(Modifier.sharedRecipePhoto(recipe.id)) {
                var viewer by remember { mutableStateOf(false) }
                val origin = rememberPhotoOrigin()
                RecipeImage(
                    photoPath = recipe.photoPath,
                    contentDescription = recipe.title,
                    onPainter = { origin.painter = it },
                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f)
                        .photoOrigin(origin)
                        .then(if (recipe.photoPath != null) Modifier.clickable { viewer = true } else Modifier),
                )
                if (viewer) FullScreenPhoto(recipe.photoPath, recipe.title, origin) { viewer = false }
                // Quick photo change, without opening the editor.
                var photoMenu by remember { mutableStateOf(false) }
                Box(Modifier.align(Alignment.BottomEnd).padding(12.dp)) {
                    SmallFloatingActionButton(
                        onClick = { photoMenu = true },
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        contentColor = LocalAccent.current,
                    ) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = stringResource(Res.string.photo_change))
                    }
                    DropdownMenu(expanded = photoMenu, onDismissRequest = { photoMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.photo_take)) },
                            leadingIcon = { Icon(Icons.Filled.PhotoCamera, contentDescription = null) },
                            onClick = { photoMenu = false; onChangePhoto(true) },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.photo_from_gallery)) },
                            leadingIcon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null) },
                            onClick = { photoMenu = false; onChangePhoto(false) },
                        )
                    }
                }
            }
        }
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp),
            ) {
                Text(recipe.title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f, fill = false))
                // Tap the leaf to mark or unmark the recipe as vegetarian.
                IconToggleButton(checked = recipe.vegetarian, onCheckedChange = onVegetarian) {
                    Icon(
                        if (recipe.vegetarian) Icons.Filled.Eco else Icons.Outlined.Eco,
                        contentDescription = stringResource(Res.string.vegetarian),
                        tint = if (recipe.vegetarian) Color(0xFF4E8A4F) else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
        if (recipe.servings != null || recipe.totalMinutes != null || recipe.difficulty != null) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp),
                ) {
                    recipe.servings?.let { servings ->
                        val shown = QuantityScaler.format(servings * scale)
                        InfoItem(Icons.Filled.People, pluralStringResource(Res.plurals.servings_count, (servings * scale).toInt().coerceAtLeast(1), shown))
                    }
                    recipe.totalMinutes?.let { minutes -> InfoItem(Icons.Filled.Schedule, formatMinutes(minutes)) }
                    difficultyLabel(recipe.difficulty)?.let { InfoItem(Icons.Filled.BarChart, stringResource(it)) }
                }
            }
        }
        // Rating, Plan and collections in one compact row, so the ingredients come sooner.
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 15.dp, end = 8.dp),
            ) {
                StarRating(recipe.myRating, onRate = onRate, size = 24.dp, touchWidth = 34.dp)
                AssistChip(
                    onClick = onPlan,
                    label = { Text(stringResource(Res.string.plan_button), maxLines = 1, softWrap = false) },
                    leadingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) },
                )
                recipe.collections.forEach { c ->
                    AssistChip(
                        onClick = onCollections,
                        label = { Text(c.name) },
                        leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                }
                if (recipe.collections.isEmpty()) {
                    IconButton(onClick = onCollections) {
                        Icon(Icons.Filled.CreateNewFolder, contentDescription = stringResource(Res.string.collection_add), tint = LocalAccent.current)
                    }
                }
            }
        }
        if (recipe.tags.isNotEmpty()) {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                ) {
                    recipe.tags.forEach { tag ->
                        TagChip(tag, onRemove = { onRemoveTag(tag) }, onDeleteEverywhere = { onDeleteTag(tag) })
                    }
                }
            }
        }
    }
    val ingredientsPart: LazyListScope.() -> Unit = {
        if (recipe.ingredients.isNotEmpty()) {
            item { SectionTitle(stringResource(Res.string.section_ingredients)) { onEditStep(1) } }
            val scales = recipe.ingredients.any { i -> scalable(i).let { QuantityScaler.scale(it.quantity, 2.0) != it.quantity || it.name != i.name } }
            // American amounts (cups, oz, °F) can be shown in metric.
            val convertible = recipe.ingredients.any { UnitConverter.convert(it) != null } ||
                recipe.steps.any { UnitConverter.hasFahrenheit(it) } || UnitConverter.hasFahrenheit(recipe.notes)
            if (scales || convertible) {
                item {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
                    ) {
                        if (scales) ScaleChips(scale, onScale)
                        if (convertible) {
                            FilterChip(
                                selected = LocalMetric.current,
                                onClick = onMetric,
                                label = { Text(stringResource(Res.string.metric_toggle)) },
                                leadingIcon = { Icon(Icons.Filled.Straighten, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
                                colors = homeChipColors(),
                            )
                        }
                    }
                }
            }
            itemsIndexed(recipe.ingredients) { index, ingredient ->
                IngredientLine(ingredient, scale, index in checked) { onToggle(index) }
                if (index < recipe.ingredients.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
            item {
                AssistChip(
                    onClick = onShopping,
                    label = { Text(stringResource(Res.string.shopping_add_recipe)) },
                    leadingIcon = { Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
                )
            }
        }
    }
    val stepsPart: LazyListScope.() -> Unit = {
        if (recipe.steps.isNotEmpty()) {
            item { SectionTitle(stringResource(Res.string.section_steps)) { onEditStep(2) } }
            itemsIndexed(recipe.steps) { index, step ->
                StepLine(number = index + 1, text = step, onTime = { seconds -> onStepTime(index + 1, seconds) })
            }
        }
        if (recipe.notes.isNotBlank()) {
            item { SectionTitle(stringResource(Res.string.section_extra_info)) { onEditStep(3) } }
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                ) {
                    Text(
                        linkified(if (LocalMetric.current) UnitConverter.addCelsius(recipe.notes) else recipe.notes),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
    // Tablets: ingredients on the left, steps on the right; otherwise one column (at most 720 dp wide).
    BoxWithConstraints(modifier.fillMaxSize()) {
        if (maxWidth >= 840.dp) {
            Row(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.weight(0.45f).fillMaxHeight(), state = listState, contentPadding = PaddingValues(bottom = 32.dp)) {
                    header()
                    ingredientsPart()
                    item { Box(Modifier.navigationBarsPadding()) }
                }
                LazyColumn(Modifier.weight(0.55f).fillMaxHeight(), contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp)) {
                    stepsPart()
                    item { Box(Modifier.navigationBarsPadding()) }
                }
            }
        } else {
            val side = ((maxWidth - 720.dp) / 2).coerceAtLeast(0.dp)
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = side, end = side, bottom = 32.dp),
            ) {
                header()
                ingredientsPart()
                stepsPart()
                item { Box(Modifier.navigationBarsPadding()) }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String, onEdit: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 24.dp, bottom = 8.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleLarge,
            color = LocalAccent.current,
            modifier = Modifier.weight(1f),
        )
        // Pencil: opens the editor right at this part.
        if (onEdit != null) {
            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = stringResource(Res.string.edit_section, text),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** One ingredient. Tapping it ticks it off (struck through) while cooking. */
@Composable
internal fun IngredientLine(original: Ingredient, scale: Double, checked: Boolean, onToggle: () -> Unit) {
    // A free-text line ("200 gr flour") is split only when scaled, so its amount can change.
    val metric = if (LocalMetric.current) UnitConverter.convert(original, scale) else null
    val ingredient = metric ?: if (scale != 1.0) scalable(original, scale) else original
    // A converted amount is already scaled.
    val amount = amountText(ingredient, if (metric != null) 1.0 else scale)
    // Ticking off fades the line and fills the circle, softly.
    val faded by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
        tween(Motion.SHORT),
    )
    val amountColor by animateColorAsState(
        when {
            checked -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            scale != 1.0 || metric != null -> LocalAccent.current
            else -> MaterialTheme.colorScheme.onSurface
        },
        tween(Motion.SHORT),
    )
    val strike = if (checked) TextDecoration.LineThrough else TextDecoration.None
    // Amounts roll like a counter when you scale: up for more, down for less.
    var lastScale by remember { mutableStateOf(scale) }
    var rollUp by remember { mutableStateOf(true) }
    if (scale != lastScale) {
        rollUp = scale > lastScale
        lastScale = scale
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
            .toggleable(value = checked, onValueChange = { onToggle() }, role = Role.Checkbox)
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Crossfade(checked, animationSpec = tween(Motion.SHORT), modifier = Modifier.padding(end = 12.dp)) { done ->
            Icon(
                if (done) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                contentDescription = null,
                tint = if (done) LocalAccent.current else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        if (amount.isNotEmpty()) {
            RollingText(
                amount,
                up = rollUp,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = amountColor,
                textDecoration = strike,
                modifier = Modifier.widthIn(min = 80.dp, max = 140.dp).padding(end = 12.dp),
            )
        }
        Text(ingredient.name, style = MaterialTheme.typography.bodyLarge, color = faded, textDecoration = strike, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun StepLine(number: Int, text: String, onTime: (Int) -> Unit) {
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
        StepText(
            text,
            onTime = onTime,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(start = 14.dp, top = 2.dp),
        )
    }
}

@Composable
private fun InfoItem(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = LocalAccent.current, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 6.dp))
    }
}

/** Splits a free-text line into amount, unit and name when it starts with an amount. */
internal fun scalable(ingredient: Ingredient, scale: Double = 2.0): Ingredient {
    if (ingredient.quantity.isNotBlank() || ingredient.unit.isNotBlank()) return ingredient
    val parsed = IngredientParser.parseLine(ingredient.name)
    if (parsed.quantity.isNotBlank()) return parsed
    // "Milk 200ml": scale the amount where it stands in the line.
    return ingredient.copy(name = QuantityScaler.scaleInText(ingredient.name, scale))
}

/** Amount as shown: scaled by [scale], unit in the app language ("el" in Dutch). */
@Composable
internal fun amountText(ingredient: Ingredient, scale: Double): String =
    listOf(QuantityScaler.scale(ingredient.quantity, scale), unitLabel(ingredient.unit))
        .filter { it.isNotBlank() }.joinToString(" ")

/** "½×", "1×", "2×", "3×": tapping one scales every amount. */
@Composable
internal fun ScaleChips(scale: Double, onScale: (Double) -> Unit, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Text(
            stringResource(Res.string.scale_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).padding(end = 2.dp),
        )
        listOf(0.5 to "½×", 1.0 to "1×", 2.0 to "2×", 3.0 to "3×").forEach { (value, label) ->
            FilterChip(
                selected = scale == value,
                onClick = { onScale(value) },
                label = { Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 1, softWrap = false) },
                colors = homeChipColors(),
            )
        }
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
