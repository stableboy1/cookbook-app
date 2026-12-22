package io.github.stableboy1.cookbook.ui.edit

import io.github.stableboy1.cookbook.ui.components.DifficultyHats
import io.github.stableboy1.cookbook.ui.components.KitchenIcons
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.TextAutoSize
import io.github.stableboy1.cookbook.ui.report.showError
import io.github.stableboy1.cookbook.ui.components.popIn
import androidx.compose.runtime.key
import androidx.compose.animation.animateContentSize
import io.github.stableboy1.cookbook.resources.saved
import androidx.compose.animation.core.Animatable
import io.github.stableboy1.cookbook.ui.components.Motion
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import io.github.stableboy1.cookbook.ui.components.readableWidth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.ui.text.input.KeyboardType
import io.github.stableboy1.cookbook.resources.minutes_label
import io.github.stableboy1.cookbook.resources.servings_label
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.SwapVert
import io.github.stableboy1.cookbook.resources.move_down
import io.github.stableboy1.cookbook.resources.move_up
import io.github.stableboy1.cookbook.resources.reorder
import io.github.stableboy1.cookbook.resources.reorder_done
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.filled.Eco
import io.github.stableboy1.cookbook.resources.vegetarian
import io.github.stableboy1.cookbook.ui.components.difficultyLabel
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import io.github.stableboy1.cookbook.resources.video_cover
import io.github.stableboy1.cookbook.resources.video_cover_failed
import io.github.stableboy1.cookbook.resources.video_reading
import io.github.stableboy1.cookbook.resources.video_filled
import io.github.stableboy1.cookbook.resources.video_caption_only
import io.github.stableboy1.cookbook.resources.video_not_found
import io.github.stableboy1.cookbook.resources.video_not_found_instagram
import io.github.stableboy1.cookbook.resources.video_paste
import io.github.stableboy1.cookbook.resources.video_paste_title
import io.github.stableboy1.cookbook.resources.video_paste_hint
import io.github.stableboy1.cookbook.resources.video_paste_field
import io.github.stableboy1.cookbook.resources.video_paste_fill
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.resources.new_scan_soon
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Link
import io.github.stableboy1.cookbook.resources.new_scan_page
import io.github.stableboy1.cookbook.resources.new_from_link
import io.github.stableboy1.cookbook.platform.canReadPageText
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.platform.PlatformBackHandler
import io.github.stableboy1.cookbook.platform.rememberPhotoPicker
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.add_ingredient
import io.github.stableboy1.cookbook.resources.add_step
import io.github.stableboy1.cookbook.resources.add_tag
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.basics_hint
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.paste_add
import io.github.stableboy1.cookbook.resources.paste_field
import io.github.stableboy1.cookbook.resources.paste_hint
import io.github.stableboy1.cookbook.resources.paste_list
import io.github.stableboy1.cookbook.resources.paste_title
import io.github.stableboy1.cookbook.resources.steps_hint
import io.github.stableboy1.cookbook.resources.close
import io.github.stableboy1.cookbook.resources.discard
import io.github.stableboy1.cookbook.resources.draft_restored
import io.github.stableboy1.cookbook.resources.discard_body
import io.github.stableboy1.cookbook.resources.discard_title
import io.github.stableboy1.cookbook.resources.edit_recipe
import io.github.stableboy1.cookbook.resources.extra_info_hint
import io.github.stableboy1.cookbook.resources.extra_info_placeholder
import io.github.stableboy1.cookbook.resources.ingredient_free_placeholder
import io.github.stableboy1.cookbook.resources.ingredients_free_hint
import io.github.stableboy1.cookbook.resources.ingredients_mode_free
import io.github.stableboy1.cookbook.resources.ingredients_mode_structured
import io.github.stableboy1.cookbook.resources.unit_none
import io.github.stableboy1.cookbook.ui.components.unitLabel
import io.github.stableboy1.cookbook.resources.ingredient_name
import io.github.stableboy1.cookbook.resources.ingredient_quantity
import io.github.stableboy1.cookbook.resources.ingredient_unit
import io.github.stableboy1.cookbook.resources.ingredients_hint
import io.github.stableboy1.cookbook.resources.keep_editing
import io.github.stableboy1.cookbook.resources.new_recipe
import io.github.stableboy1.cookbook.resources.next
import io.github.stableboy1.cookbook.resources.photo_error
import io.github.stableboy1.cookbook.resources.photo_from_gallery
import io.github.stableboy1.cookbook.resources.photo_adjust_title
import io.github.stableboy1.cookbook.resources.photo_remove
import io.github.stableboy1.cookbook.resources.photo_take
import io.github.stableboy1.cookbook.resources.remove
import io.github.stableboy1.cookbook.resources.save
import io.github.stableboy1.cookbook.resources.save_error
import io.github.stableboy1.cookbook.resources.step_label_basics
import io.github.stableboy1.cookbook.resources.step_label_extra
import io.github.stableboy1.cookbook.resources.step_label_ingredients
import io.github.stableboy1.cookbook.resources.step_label_steps
import io.github.stableboy1.cookbook.resources.step_label_tags
import io.github.stableboy1.cookbook.resources.step_placeholder
import io.github.stableboy1.cookbook.resources.tag_input_label
import io.github.stableboy1.cookbook.resources.tags_hint
import io.github.stableboy1.cookbook.resources.tags_suggestions
import io.github.stableboy1.cookbook.resources.tags_fitting
import io.github.stableboy1.cookbook.resources.title
import io.github.stableboy1.cookbook.resources.title_required
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private val stepLabels: List<StringResource> = listOf(
    Res.string.step_label_basics,
    Res.string.step_label_ingredients,
    Res.string.step_label_steps,
    Res.string.step_label_extra,
    Res.string.step_label_tags,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditScreen(
    viewModel: EditViewModel,
    onClose: () -> Unit,
    onSaved: (Long) -> Unit,
    onFromLink: () -> Unit,
    onScan: () -> Unit,
) {
    // Back from "Scan a page" with a recipe.
    LaunchedEffect(Unit) { viewModel.takeScan() }
    val snackbar = remember { SnackbarHostState() }
    val reportProblem = io.github.stableboy1.cookbook.ui.report.LocalReportProblem.current
    LaunchedEffect(viewModel.restoredDraft) {
        if (viewModel.restoredDraft) {
            viewModel.draftNoticeShown()
            snackbar.showSnackbar(getString(Res.string.draft_restored))
        }
    }
    val scope = rememberCoroutineScope()
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    fun requestClose() {
        if (viewModel.hasChanges) confirmDiscard = true else onClose()
    }

    fun doSave() {
        focusManager.clearFocus()
        viewModel.save(
            onSaved = onSaved,
            onError = { scope.launch { snackbar.showError(getString(Res.string.save_error), reportProblem) } },
        )
    }

    LaunchedEffect(viewModel.missing) {
        if (viewModel.missing) onClose()
    }

    PlatformBackHandler(onBack = ::requestClose)

    val picker = rememberPhotoPicker(
        onPhoto = viewModel::onPhotoPicked,
        onError = { scope.launch { snackbar.showError(getString(Res.string.photo_error), reportProblem) } },
    )

    viewModel.adjustingPhoto?.let { path ->
        PhotoCropDialog(
            path = path,
            onDone = { viewModel.onPhotoAdjusted(it) },
            onCancel = { viewModel.onPhotoAdjusted(null) },
        )
    }

    // While typing, the keyboard needs the room: hide Back/Next so they never cover the form.
    // Save stays available in the top bar.
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (viewModel.isNew) Res.string.new_recipe else Res.string.edit_recipe))
                },
                navigationIcon = {
                    IconButton(onClick = ::requestClose) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.close))
                    }
                },
                actions = {
                    TextButton(
                        onClick = ::doSave,
                        enabled = !viewModel.saving && !viewModel.loading,
                        modifier = Modifier.padding(end = 8.dp).height(48.dp),
                    ) {
                        Text(stringResource(Res.string.save), style = MaterialTheme.typography.titleSmall)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            if (!imeVisible) BottomButtons(
                step = viewModel.step,
                saving = viewModel.saving,
                saved = viewModel.justSaved,
                onBack = { focusManager.clearFocus(); viewModel.goToStep(viewModel.step - 1) },
                onNext = { focusManager.clearFocus(); viewModel.goToStep(viewModel.step + 1) },
                onSave = ::doSave,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .fillMaxSize()
                .readableWidth(),
        ) {
            StepIndicator(current = viewModel.step, onSelect = { focusManager.clearFocus(); viewModel.goToStep(it) })
            if (!viewModel.loading) {
                // The next step slides in from the right (from the left when going back), like pages.
                AnimatedContent(
                    targetState = viewModel.step,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally(tween(Motion.MEDIUM)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(Motion.MEDIUM)))
                            .togetherWith(slideOutHorizontally(tween(Motion.MEDIUM)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(Motion.SHORT)))
                    },
                    modifier = Modifier.fillMaxSize(),
                ) { step ->
                    when (step) {
                        0 -> BasicsStep(
                            viewModel,
                            onTakePicture = picker::takePicture,
                            onPickFromGallery = picker::pickFromGallery,
                            onFromLink = { focusManager.clearFocus(); onFromLink() },
                            onScan = { focusManager.clearFocus(); onScan() },
                        )
                        1 -> IngredientsStep(viewModel)
                        2 -> StepsStep(viewModel)
                        3 -> ExtraInfoStep(viewModel)
                        else -> TagsStep(viewModel)
                    }
                }
            }
        }
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(Res.string.discard_title)) },
            text = { Text(stringResource(Res.string.discard_body)) },
            confirmButton = {
                TextButton(onClick = { confirmDiscard = false; onClose() }) {
                    Text(stringResource(Res.string.discard), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDiscard = false }) { Text(stringResource(Res.string.keep_editing)) }
            },
        )
    }
}

@Composable
private fun StepIndicator(current: Int, onSelect: (Int) -> Unit) {
    // A thin bar under the numbers fills up as you go through the steps.
    val progress by animateFloatAsState((current + 1f) / stepLabels.size, tween(Motion.MEDIUM))
    Column {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        stepLabels.forEachIndexed { index, label ->
            val active = index == current
            val circle by animateColorAsState(
                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                tween(Motion.MEDIUM),
            )
            val number by animateColorAsState(
                if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                tween(Motion.MEDIUM),
            )
            val grow by animateFloatAsState(if (active) 1.12f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onSelect(index) }
                    .padding(vertical = 8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = circle,
                    modifier = Modifier.size(30.dp).graphicsLayer { scaleX = grow; scaleY = grow },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            (index + 1).toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = number,
                        )
                    }
                }
                Text(
                    stringResource(label),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) LocalAccent.current else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    // Small phones: a little smaller instead of cut off.
                    autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = MaterialTheme.typography.labelSmall.fontSize, stepSize = 0.5.sp),
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
    LinearProgressIndicator(
        progress = { progress },
        drawStopIndicator = {},
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 2.dp, bottom = 6.dp).height(4.dp),
    )
    }
}

/** After saving: a round sage tick pops in where the buttons were, just before the screen closes. */
@Composable
private fun SavedTick() {
    val scale = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Check, contentDescription = stringResource(Res.string.saved), tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun BottomButtons(step: Int, saving: Boolean, saved: Boolean, onBack: () -> Unit, onNext: () -> Unit, onSave: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background) {
        if (saved) {
            SavedTick()
            return@Surface
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .navigationBarsPadding()
                .readableWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            if (step > 0) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f).height(56.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.back))
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            if (step < EditViewModel.LAST_STEP) {
                Button(onClick = onNext, modifier = Modifier.weight(1f).height(56.dp)) {
                    Text(stringResource(Res.string.next))
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null)
                }
            } else {
                Button(onClick = onSave, enabled = !saving, modifier = Modifier.weight(1f).height(56.dp)) {
                    Icon(Icons.Outlined.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.save))
                }
            }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    errorContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
)

/** Short grey line at the top of each step, like the tags step. */
/** The step's hint, with a "Change order" switch on the right once there are two rows. */
@Composable
private fun HintWithReorder(hint: String, show: Boolean, reordering: Boolean, onToggle: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { StepHint(hint) }
        if (show || reordering) {
            TextButton(onClick = onToggle) {
                Icon(if (reordering) Icons.Outlined.Check else Icons.Outlined.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    stringResource(if (reordering) Res.string.reorder_done else Res.string.reorder),
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}

/** Up and down arrows that move a row one place. */
@Composable
private fun MoveButtons(first: Boolean, last: Boolean, onMove: (Int) -> Unit) {
    Column {
        IconButton(onClick = { onMove(-1) }, enabled = !first, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = stringResource(Res.string.move_up))
        }
        IconButton(onClick = { onMove(1) }, enabled = !last, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = stringResource(Res.string.move_down))
        }
    }
}

@Composable
private fun StepHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Rounded "add" action, styled like the tag suggestion chips. */
@Composable
private fun PillButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = modifier.height(52.dp),
    ) {
        Icon(icon, contentDescription = null, tint = LocalAccent.current, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Scanning cookbook pages doesn't read well enough yet: its button is there, but can't be tapped. */
private const val PAGE_SCAN_READY = false

/** [notReady]: shown under the text, and the button can't be tapped. */
@Composable
private fun RowScope.StartButton(icon: ImageVector, text: String, onClick: () -> Unit, notReady: String? = null) {
    Button(
        onClick = onClick,
        enabled = notReady == null,
        shape = RoundedCornerShape(17.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        contentPadding = PaddingValues(horizontal = 10.dp),
        modifier = Modifier.weight(1f).height(52.dp),
    ) {
        Icon(icon, contentDescription = null, tint = if (notReady == null) LocalAccent.current else LocalContentColor.current, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            notReady?.let { Text(it, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
private fun BasicsStep(
    viewModel: EditViewModel,
    onTakePicture: () -> Unit,
    onPickFromGallery: () -> Unit,
    onFromLink: () -> Unit,
    onScan: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        // A new recipe can also start from a website, a video or a cookbook page.
        if (viewModel.isNew && viewModel.videoLink == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StartButton(Icons.Outlined.Link, stringResource(Res.string.new_from_link), onFromLink)
                if (canReadPageText) {
                    StartButton(
                        Icons.Outlined.DocumentScanner,
                        stringResource(Res.string.new_scan_page),
                        onScan,
                        notReady = if (PAGE_SCAN_READY) null else stringResource(Res.string.new_scan_soon),
                    )
                }
            }
        }
        if (viewModel.videoLink != null) VideoCard(viewModel) else StepHint(stringResource(Res.string.basics_hint))
        Box(
            Modifier
                // On a tablet in landscape the photo stays small enough to see the title field too.
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .align(Alignment.CenterHorizontally)
                .aspectRatio(4f / 3f)
                .clip(MaterialTheme.shapes.large),
        ) {
            RecipeImage(viewModel.photoPath, contentDescription = null, modifier = Modifier.fillMaxSize())
            if (viewModel.photoPath != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                        IconButton(onClick = viewModel::adjustPhoto) {
                            Icon(Icons.Outlined.Crop, contentDescription = stringResource(Res.string.photo_adjust_title))
                        }
                    }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                        IconButton(onClick = viewModel::removePhoto) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.photo_remove))
                        }
                    }
                }
            }
        }
        if (viewModel.photoPath == null && (viewModel.videoCover != null || viewModel.coverFailed)) {
            OutlinedButton(
                onClick = viewModel::useVideoCover,
                enabled = !viewModel.coverLoading && viewModel.videoCover != null,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                if (viewModel.coverLoading) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(Icons.Outlined.Image, contentDescription = null)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(if (viewModel.coverFailed) Res.string.video_cover_failed else Res.string.video_cover),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onTakePicture, contentPadding = PaddingValues(horizontal = 12.dp), modifier = Modifier.weight(1f).height(56.dp)) {
                Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.photo_take), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(onClick = onPickFromGallery, contentPadding = PaddingValues(horizontal = 12.dp), modifier = Modifier.weight(1f).height(56.dp)) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.photo_from_gallery), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        OutlinedTextField(
            value = viewModel.title,
            onValueChange = viewModel::updateTitle,
            label = { Text(stringResource(Res.string.title)) },
            isError = viewModel.titleError,
            supportingText = if (viewModel.titleError) {
                { Text(stringResource(Res.string.title_required)) }
            } else {
                null
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            colors = fieldColors(),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A recipe from a video: what was read from its caption, and "Paste text" when it couldn’t be. */
@Composable
private fun VideoCard(viewModel: EditViewModel) {
    var pasting by rememberSaveable { mutableStateOf(false) }
    if (pasting) {
        PasteDialog(
            onAdd = {
                viewModel.applyCaption(it)
                pasting = false
            },
            onDismiss = { pasting = false },
            title = stringResource(Res.string.video_paste_title),
            hint = stringResource(Res.string.video_paste_hint),
            placeholder = stringResource(Res.string.video_paste_field),
            confirm = stringResource(Res.string.video_paste_fill),
        )
    }
    val status = viewModel.videoStatus
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (status == VideoStatus.NOT_FOUND) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (status == VideoStatus.READING) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Icon(Icons.Outlined.Movie, contentDescription = null)
                }
                Text(
                    stringResource(
                        when (status) {
                            VideoStatus.READING, VideoStatus.NONE -> Res.string.video_reading
                            VideoStatus.FILLED -> Res.string.video_filled
                            VideoStatus.CAPTION_ONLY -> Res.string.video_caption_only
                            VideoStatus.NOT_FOUND ->
                                if ("instagram.com" in viewModel.videoLink.orEmpty()) Res.string.video_not_found_instagram else Res.string.video_not_found
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
            }
            TextButton(onClick = { pasting = true }, enabled = status != VideoStatus.READING, modifier = Modifier.align(Alignment.End)) {
                Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.video_paste))
            }
        }
    }
}

/** Requests focus for the row that was just added. */
@Composable
private fun FocusWhenRequested(viewModel: EditViewModel, key: Long, requester: FocusRequester) {
    LaunchedEffect(viewModel.focusRowKey) {
        if (viewModel.focusRowKey == key) {
            runCatching { requester.requestFocus() }
            viewModel.onFocusHandled()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IngredientsStep(viewModel: EditViewModel) {
    val free = viewModel.freeTextIngredients
    var pasting by rememberSaveable { mutableStateOf(false) }
    if (pasting) {
        PasteDialog(
            onAdd = { text ->
                pasting = false
                viewModel.pasteIngredients(text)
            },
            onDismiss = { pasting = false },
        )
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeChip(
                label = stringResource(Res.string.ingredients_mode_structured),
                selected = !free,
                onClick = { viewModel.updateFreeTextIngredients(false) },
            )
            ModeChip(
                label = stringResource(Res.string.ingredients_mode_free),
                selected = free,
                onClick = { viewModel.updateFreeTextIngredients(true) },
            )
        }
        var reordering by rememberSaveable { mutableStateOf(false) }
        HintWithReorder(
            hint = stringResource(if (free) Res.string.ingredients_free_hint else Res.string.ingredients_hint),
            show = viewModel.ingredients.size > 1,
            reordering = reordering,
            onToggle = { reordering = !reordering },
        )
        viewModel.ingredients.forEachIndexed { index, row -> key(row.key) {
            val firstField = remember(row.key) { FocusRequester() }
            val nameField = remember(row.key) { FocusRequester() }
            FocusWhenRequested(viewModel, row.key, firstField)
            val nextRow = viewModel.ingredients.getOrNull(index + 1)
            // Keyboard "Next": a new row at the end; between two filled rows a new row in between;
            // otherwise on to the next (empty) row.
            val onNameNext = {
                val filled = row.name.isNotBlank() || row.quantity.isNotBlank()
                val nextFilled = nextRow != null && (nextRow.name.isNotBlank() || nextRow.quantity.isNotBlank())
                when {
                    nextRow == null -> viewModel.addIngredient()
                    filled && nextFilled -> viewModel.addIngredient(afterKey = row.key)
                    else -> viewModel.requestFocus(nextRow.key)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (free) {
                    OutlinedTextField(
                        value = row.name,
                        onValueChange = {
                            if ('\n' in it) viewModel.pasteIntoRow(row.key, it) else viewModel.updateIngredient(row.copy(name = it))
                        },
                        placeholder = { Text(stringResource(Res.string.ingredient_free_placeholder), maxLines = 1) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(onNext = { onNameNext() }),
                        colors = fieldColors(),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f).focusRequester(firstField),
                    )
                } else {
                    OutlinedTextField(
                        value = row.quantity,
                        onValueChange = { viewModel.updateIngredient(row.copy(quantity = it)) },
                        placeholder = { Text(stringResource(Res.string.ingredient_quantity), maxLines = 1) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { runCatching { nameField.requestFocus() } }),
                        colors = fieldColors(),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.width(72.dp).focusRequester(firstField),
                    )
                    UnitPicker(
                        unit = row.unit,
                        onUnit = { viewModel.updateIngredient(row.copy(unit = it)) },
                        modifier = Modifier.width(84.dp),
                    )
                    OutlinedTextField(
                        value = row.name,
                        onValueChange = {
                            if ('\n' in it) viewModel.pasteIntoRow(row.key, it) else viewModel.updateIngredient(row.copy(name = it))
                        },
                        placeholder = { Text(stringResource(Res.string.ingredient_name), maxLines = 1) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Next,
                        ),
                        keyboardActions = KeyboardActions(onNext = { onNameNext() }),
                        colors = fieldColors(),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f).focusRequester(nameField),
                    )
                }
                if (reordering) {
                    MoveButtons(
                        first = index == 0,
                        last = index == viewModel.ingredients.lastIndex,
                        onMove = { delta -> viewModel.moveIngredient(row.key, delta) },
                    )
                } else {
                    IconButton(onClick = { viewModel.removeIngredient(row.key) }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.remove))
                    }
                }
            }
        } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(
                text = stringResource(Res.string.add_ingredient),
                icon = Icons.Outlined.Add,
                onClick = viewModel::addIngredient,
                modifier = Modifier.weight(1f),
            )
            PillButton(
                text = stringResource(Res.string.paste_list),
                icon = Icons.Outlined.ContentPaste,
                onClick = { pasting = true },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Dropdown with the common units. Units saved earlier as free text still show. */
@Composable
private fun UnitPicker(unit: String, onUnit: (String) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(
            onClick = { open = true },
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            contentPadding = PaddingValues(start = 12.dp, end = 4.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            Text(
                if (unit.isBlank()) stringResource(Res.string.ingredient_unit) else unitLabel(unit),
                style = MaterialTheme.typography.bodyLarge,
                color = if (unit.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.unit_none)) },
                onClick = {
                    onUnit("")
                    open = false
                },
            )
            EditViewModel.UNITS.forEach { option ->
                DropdownMenuItem(
                    text = { Text(unitLabel(option)) },
                    onClick = {
                        onUnit(option)
                        open = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtraInfoStep(viewModel: EditViewModel) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = viewModel.servings,
                onValueChange = viewModel::updateServings,
                label = { Text(stringResource(Res.string.servings_label)) },
                leadingIcon = { Icon(KitchenIcons.Plate, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                colors = fieldColors(),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = viewModel.minutes,
                onValueChange = viewModel::updateMinutes,
                label = { Text(stringResource(Res.string.minutes_label)) },
                leadingIcon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                colors = fieldColors(),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.weight(1f),
            )
        }
        // Vegetarian and difficulty: big chips, one tap each (tap again to clear).
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val colors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
            )
            FilterChip(
                selected = viewModel.vegetarian,
                onClick = { viewModel.updateVegetarian(!viewModel.vegetarian) },
                label = { Text(stringResource(Res.string.vegetarian)) },
                leadingIcon = { Icon(Icons.Outlined.Eco, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
                colors = colors,
                modifier = Modifier.height(44.dp),
            )
            listOf(1, 2, 3).forEach { level ->
                FilterChip(
                    selected = viewModel.difficulty == level,
                    onClick = { viewModel.updateDifficulty(level) },
                    label = { Text(stringResource(difficultyLabel(level)!!)) },
                    leadingIcon = { DifficultyHats(level) },
                    colors = colors,
                    modifier = Modifier.height(44.dp),
                )
            }
        }
        StepHint(stringResource(Res.string.extra_info_hint))
        OutlinedTextField(
            value = viewModel.notes,
            onValueChange = viewModel::updateNotes,
            placeholder = { Text(stringResource(Res.string.extra_info_placeholder)) },
            minLines = 6,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            colors = fieldColors(),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StepsStep(viewModel: EditViewModel) {
    val focusManager = LocalFocusManager.current
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        var reordering by rememberSaveable { mutableStateOf(false) }
        HintWithReorder(
            hint = stringResource(Res.string.steps_hint),
            show = viewModel.steps.size > 1,
            reordering = reordering,
            onToggle = { reordering = !reordering },
        )
        viewModel.steps.forEachIndexed { index, row -> key(row.key) {
            val requester = remember(row.key) { FocusRequester() }
            FocusWhenRequested(viewModel, row.key, requester)
            // Keyboard "Next" confirms this step and jumps to the next one (a new one if this is the last,
            // or a new one in between when the next step is already written).
            // Reads the steps as they are now (typing can run ahead of the screen).
            val onNext = {
                val steps = viewModel.steps
                val at = steps.indexOfFirst { it.key == row.key }
                val current = steps.getOrNull(at) ?: row
                val next = steps.getOrNull(at + 1)
                when {
                    next != null && current.text.isNotBlank() && next.text.isNotBlank() ->
                        viewModel.addStep(afterKey = current.key)
                    next != null -> viewModel.requestFocus(next.key)
                    current.text.isBlank() -> focusManager.clearFocus()
                    else -> viewModel.addStep()
                }
            }
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(top = 14.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                ) {
                    Text(
                        (index + 1).toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                OutlinedTextField(
                    value = row.text,
                    onValueChange = { new ->
                        val current = viewModel.steps.firstOrNull { it.key == row.key } ?: row
                        // Enter on a keyboard without a "Next" key (iPad, hardware keyboards) types a line
                        // break: treat it like Next, as on Android.
                        val old = current.text
                        // The one character that was typed: where the new text first differs from the old.
                        val typedAt = if (new.length == old.length + 1) old.indices.firstOrNull { new[it] != old[it] } ?: old.length else -1
                        val breakAt = typedAt.takeIf { it >= 0 && new[it] == '\n' }
                        if (breakAt != null) {
                            viewModel.updateStep(current.copy(text = new.removeRange(breakAt, breakAt + 1)))
                            onNext()
                        } else {
                            viewModel.updateStep(current.copy(text = new))
                        }
                    },
                    placeholder = { Text(stringResource(Res.string.step_placeholder)) },
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(onNext = { onNext() }),
                    colors = fieldColors(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f).focusRequester(requester),
                )
                if (reordering) {
                    MoveButtons(
                        first = index == 0,
                        last = index == viewModel.steps.lastIndex,
                        onMove = { delta -> viewModel.moveStep(row.key, delta) },
                    )
                } else {
                    IconButton(
                        onClick = { viewModel.removeStep(row.key) },
                        modifier = Modifier.padding(top = 8.dp).size(40.dp),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.remove))
                    }
                }
            }
        } }
        PillButton(
            text = stringResource(Res.string.add_step),
            icon = Icons.Outlined.Add,
            onClick = viewModel::addStep,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagsStep(viewModel: EditViewModel) {
    val knownTags by viewModel.knownTags.collectAsStateWithLifecycle()
    val input = viewModel.tagInput.trim()
    // "Fits this recipe" (from your own cookbook) first; the rest of your tags below.
    val fitting = if (input.isEmpty()) viewModel.suggestedTags else emptyList()
    val suggestions = knownTags.filter { known ->
        viewModel.tags.none { it.equals(known, ignoreCase = true) } &&
            fitting.none { it.equals(known, ignoreCase = true) } &&
            (input.isEmpty() || known.contains(input, ignoreCase = true))
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
    ) {
        StepHint(stringResource(Res.string.tags_hint))
        // Tags added now pop into the row; the ones the recipe already had stay still.
        val startTags = remember { viewModel.tags.map { it.lowercase() }.toSet() }
        if (viewModel.tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.animateContentSize(),
            ) {
                viewModel.tags.forEach { tag ->
                    key(tag) {
                    InputChip(
                        selected = true,
                        onClick = { viewModel.removeTag(tag) },
                        label = { Text(tag) },
                        trailingIcon = {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = stringResource(Res.string.remove),
                                modifier = Modifier.size(InputChipDefaults.IconSize),
                            )
                        },
                        colors = InputChipDefaults.inputChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier.popIn(tag.lowercase() !in startTags).height(40.dp),
                    )
                    }
                }
            }
        }
        OutlinedTextField(
            value = viewModel.tagInput,
            onValueChange = viewModel::updateTagInput,
            label = { Text(stringResource(Res.string.tag_input_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { viewModel.addTag(viewModel.tagInput) }),
            trailingIcon = {
                IconButton(onClick = { viewModel.addTag(viewModel.tagInput) }, enabled = input.isNotEmpty()) {
                    Icon(Icons.Outlined.Add, contentDescription = stringResource(Res.string.add_tag))
                }
            },
            colors = fieldColors(),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        )
        if (fitting.isNotEmpty()) {
            Text(
                stringResource(Res.string.tags_fitting),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                fitting.forEach { tag ->
                    key("fit-$tag") {
                        AssistChip(
                            onClick = { viewModel.addTag(tag) },
                            label = { Text(tag) },
                            leadingIcon = {
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp), tint = LocalAccent.current)
                            },
                            border = BorderStroke(1.dp, LocalAccent.current),
                            modifier = Modifier.popIn(true).height(40.dp),
                        )
                    }
                }
            }
        }
        if (suggestions.isNotEmpty()) {
            Text(
                stringResource(Res.string.tags_suggestions),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                suggestions.forEach { tag ->
                    AssistChip(
                        onClick = { viewModel.addTag(tag) },
                        label = { Text(tag) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.height(40.dp),
                    )
                }
            }
        }
    }
}

/** Pill chip for the "Amount + unit" / "Free text" choice, like the selected tag chips. */
@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) {
            { Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
        } else {
            null
        },
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier.height(40.dp),
    )
}

/** Paste a whole ingredient list at once; each line becomes a row. */
@Composable
private fun PasteDialog(
    onAdd: (String) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(Res.string.paste_title),
    hint: String = stringResource(Res.string.paste_hint),
    placeholder: String = stringResource(Res.string.paste_field),
    confirm: String = stringResource(Res.string.paste_add),
) {
    var text by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StepHint(hint)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(placeholder) },
                    minLines = 6,
                    maxLines = 12,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = fieldColors(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onAdd(text) }, enabled = text.isNotBlank()) {
                Text(confirm)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
    )
}
