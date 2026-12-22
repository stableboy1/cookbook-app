package io.github.stableboy1.cookbook.ui.scan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.platform.SCAN_PHOTO_SIDE
import io.github.stableboy1.cookbook.platform.rememberPhotoPicker
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.photo_error
import io.github.stableboy1.cookbook.resources.scan_another
import io.github.stableboy1.cookbook.resources.scan_fill_in
import io.github.stableboy1.cookbook.resources.scan_found
import io.github.stableboy1.cookbook.resources.scan_check_hint
import io.github.stableboy1.cookbook.resources.scan_from_photos
import io.github.stableboy1.cookbook.resources.scan_hide_text
import io.github.stableboy1.cookbook.resources.scan_intro
import io.github.stableboy1.cookbook.resources.scan_nothing
import io.github.stableboy1.cookbook.resources.scan_page
import io.github.stableboy1.cookbook.resources.scan_page_failed
import io.github.stableboy1.cookbook.resources.scan_private
import io.github.stableboy1.cookbook.resources.scan_reading
import io.github.stableboy1.cookbook.resources.scan_remove_page
import io.github.stableboy1.cookbook.resources.scan_show_text
import io.github.stableboy1.cookbook.resources.scan_take_photo
import io.github.stableboy1.cookbook.resources.scan_tip
import io.github.stableboy1.cookbook.resources.scan_title
import io.github.stableboy1.cookbook.resources.scan_use_photo
import io.github.stableboy1.cookbook.resources.scan_use_photo_hint
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.components.SwitchRow
import io.github.stableboy1.cookbook.ui.components.TextButton
import io.github.stableboy1.cookbook.ui.components.readableWidth
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * "Scan a cookbook page": take a photo of the page (or pick one), the text is read on the device,
 * more pages can be added, then the recipe is filled in to check and save.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(viewModel: ScanViewModel, onBack: () -> Unit, onDone: (text: String, photoPath: String?) -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val picker = rememberPhotoPicker(
        onPhoto = viewModel::addPage,
        onError = { scope.launch { snackbar.showSnackbar(getString(Res.string.photo_error)) } },
        maxSide = SCAN_PHOTO_SIDE,
    )
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.scan_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            if (viewModel.pages.isNotEmpty()) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Button(
                        onClick = { viewModel.finish(onDone) },
                        enabled = !viewModel.busy && !viewModel.preparing && !viewModel.nothingFound,
                        modifier = Modifier.readableWidth().fillMaxWidth().navigationBarsPadding().padding(16.dp).heightIn(min = 56.dp),
                    ) {
                        Text(stringResource(Res.string.scan_fill_in), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).readableWidth().fillMaxWidth().padding(16.dp),
        ) {
            if (viewModel.pages.isEmpty()) {
                Intro(onCamera = picker::takePicture, onPhotos = picker::pickFromGallery)
            } else {
                Review(viewModel, onCamera = picker::takePicture, onPhotos = picker::pickFromGallery)
            }
        }
    }
}

@Composable
private fun Intro(onCamera: () -> Unit, onPhotos: () -> Unit) {
    // A page outline with the tip, like the frame in the camera.
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 260.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(BorderStroke(2.dp, LocalAccent.current.copy(alpha = 0.5f)), RoundedCornerShape(20.dp))
            .padding(24.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, tint = LocalAccent.current, modifier = Modifier.size(56.dp))
            Text(stringResource(Res.string.scan_intro), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text(
                stringResource(Res.string.scan_tip),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
    Button(onClick = onCamera, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
        Spacer(Modifier.width(10.dp))
        Text(stringResource(Res.string.scan_take_photo), style = MaterialTheme.typography.titleMedium)
    }
    OutlinedButton(onClick = onPhotos, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
        Spacer(Modifier.width(10.dp))
        Text(stringResource(Res.string.scan_from_photos))
    }
    Text(
        stringResource(Res.string.scan_private),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun Review(viewModel: ScanViewModel, onCamera: () -> Unit, onPhotos: () -> Unit) {
    // The pages, in order, each removable; then "Scan another page".
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(viewModel.pages, key = { _, p -> p.id }) { index, page ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(width = 96.dp, height = 128.dp).clip(RoundedCornerShape(12.dp))) {
                    RecipeImage(page.photoPath, contentDescription = null, modifier = Modifier.fillMaxSize())
                    when {
                        page.blocks == null && !page.failed -> Box(
                            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f)),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator(Modifier.size(28.dp), color = MaterialTheme.colorScheme.surface) }
                        page.failed -> Box(
                            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
                                .clickable { viewModel.retry(page.id) },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Outlined.Refresh, contentDescription = stringResource(Res.string.scan_page_failed), tint = MaterialTheme.colorScheme.surface) }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(28.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                            .clickable { viewModel.removePage(page.id) },
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.scan_remove_page), modifier = Modifier.size(18.dp))
                    }
                }
                Text(stringResource(Res.string.scan_page, index + 1), style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
            }
        }
        item(key = "add") {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(width = 96.dp, height = 128.dp).clip(RoundedCornerShape(12.dp))
                        .border(BorderStroke(2.dp, LocalAccent.current.copy(alpha = 0.5f)), RoundedCornerShape(12.dp))
                        .clickable(onClick = onCamera),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Add, contentDescription = null, tint = LocalAccent.current)
                        Text(
                            stringResource(Res.string.scan_another),
                            style = MaterialTheme.typography.labelMedium,
                            color = LocalAccent.current,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
                TextButton(onClick = onPhotos) { Text(stringResource(Res.string.scan_from_photos), style = MaterialTheme.typography.labelMedium) }
            }
        }
    }

    when {
        viewModel.busy -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            Text(stringResource(Res.string.scan_reading), style = MaterialTheme.typography.bodyLarge)
        }
        viewModel.nothingFound -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Text(stringResource(Res.string.scan_nothing), style = MaterialTheme.typography.bodyLarge)
        }
        else -> Found(viewModel)
    }

    SwitchRow(
        title = stringResource(Res.string.scan_use_photo),
        subtitle = stringResource(Res.string.scan_use_photo_hint),
        checked = viewModel.usePagePhoto,
        onCheckedChange = { viewModel.usePagePhoto = it },
        sidePadding = 4.dp,
    )
}

/** What was found: the title and how many ingredients and steps, and the text itself on request. */
@Composable
private fun Found(viewModel: ScanViewModel) {
    val parsed = viewModel.parsed
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)).padding(16.dp),
    ) {
        if (parsed.title.isNotBlank()) Text(parsed.title, style = MaterialTheme.typography.titleLarge, color = LocalAccent.current)
        Text(
            stringResource(Res.string.scan_found, parsed.ingredients.size, parsed.steps.size),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            stringResource(Res.string.scan_check_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = { viewModel.showText = !viewModel.showText }, modifier = Modifier.padding(top = 2.dp)) {
            Text(stringResource(if (viewModel.showText) Res.string.scan_hide_text else Res.string.scan_show_text))
        }
        if (viewModel.showText) {
            Text(
                viewModel.text,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Default),
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface).padding(12.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
    }
}
