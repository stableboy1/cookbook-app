package io.github.stableboy1.cookbook.ui.importer

import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import coil3.compose.AsyncImage
import io.github.stableboy1.cookbook.platform.downloadPhoto
import io.github.stableboy1.cookbook.resources.web_import_photo_failed
import io.github.stableboy1.cookbook.resources.web_import_photo_hint
import io.github.stableboy1.cookbook.resources.web_import_photo_loading
import io.github.stableboy1.cookbook.resources.web_import_photo_none
import io.github.stableboy1.cookbook.resources.web_import_photo_show
import io.github.stableboy1.cookbook.resources.web_import_photo_title
import io.github.stableboy1.cookbook.resources.web_import_photos_all
import io.github.stableboy1.cookbook.resources.web_import_photos_all_hint
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.data.ParsedRecipe
import io.github.stableboy1.cookbook.data.RecipeHtmlParser
import io.github.stableboy1.cookbook.platform.FetchException
import io.github.stableboy1.cookbook.platform.FetchProblem
import io.github.stableboy1.cookbook.platform.HtmlFile
import io.github.stableboy1.cookbook.platform.fetchWebPage
import io.github.stableboy1.cookbook.platform.findVideoLink
import io.github.stableboy1.cookbook.platform.findRecipeLink
import io.github.stableboy1.cookbook.platform.rememberHtmlFilePicker
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.close
import io.github.stableboy1.cookbook.resources.import_done
import io.github.stableboy1.cookbook.resources.import_done_skipped
import io.github.stableboy1.cookbook.resources.web_import_button
import io.github.stableboy1.cookbook.resources.web_import_counts
import io.github.stableboy1.cookbook.resources.web_import_error_connection
import io.github.stableboy1.cookbook.resources.web_import_error_failed
import io.github.stableboy1.cookbook.resources.web_import_error_link
import io.github.stableboy1.cookbook.resources.web_import_error_not_page
import io.github.stableboy1.cookbook.resources.web_import_error_too_large
import io.github.stableboy1.cookbook.resources.web_import_found
import io.github.stableboy1.cookbook.resources.web_import_found_one
import io.github.stableboy1.cookbook.resources.web_import_link_field
import io.github.stableboy1.cookbook.resources.web_import_link_hint
import io.github.stableboy1.cookbook.resources.web_import_link_title
import io.github.stableboy1.cookbook.resources.web_import_none
import io.github.stableboy1.cookbook.resources.web_import_reading
import io.github.stableboy1.cookbook.resources.web_import_read
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Import recipes from a link or from HTML files: ask, read, show what was found, save. */
class WebImport internal constructor() {
    internal sealed interface Stage {
        data object Idle : Stage
        data class AskLink(val initial: String) : Stage
        data object Reading : Stage
        data class Preview(val recipes: List<ParsedRecipe>) : Stage
        data class Message(val text: String) : Stage
    }

    internal var stage by mutableStateOf<Stage>(Stage.Idle)
    internal var pickFiles: () -> Unit = {}

    /** The New recipe page the link was asked from, if any: it fills itself in, or closes after an import. */
    class NewRecipePage(val onVideo: (String) -> Unit, val onImported: () -> Unit)

    internal var page: NewRecipePage? = null

    /** Opens the "Import from a link" dialog, optionally filled in (e.g. a link shared from Chrome). */
    fun askLink(initial: String = "", from: NewRecipePage? = null) {
        page = from
        stage = Stage.AskLink(initial)
    }

    fun chooseFiles() {
        page = null
        pickFiles()
    }
}

@Composable
fun rememberWebImport(backup: BackupService, onVideo: (String) -> Unit): WebImport {
    val import = remember { WebImport() }
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }

    fun showFound(recipes: List<ParsedRecipe>) {
        import.stage = if (recipes.isEmpty()) WebImport.Stage.Message("") else WebImport.Stage.Preview(recipes)
    }

    val picker = rememberHtmlFilePicker { files: List<HtmlFile> ->
        import.stage = WebImport.Stage.Reading
        job = scope.launch {
            val recipes = withContext(Dispatchers.Default) { files.flatMap { RecipeHtmlParser.parse(it.text) } }
            showFound(recipes.distinctBy { it.title.lowercase() })
        }
    }
    import.pickFiles = picker::pick

    WebImportDialogs(
        import = import,
        onReadLink = { link ->
            // A video has no written recipe page: start a recipe from its caption instead.
            val video = findVideoLink(link)
            if (video != null) {
                import.stage = WebImport.Stage.Idle
                import.page?.onVideo?.invoke(video) ?: onVideo(video)
                return@WebImportDialogs
            }
            import.stage = WebImport.Stage.Reading
            job = scope.launch {
                try {
                    val html = fetchWebPage(link)
                    showFound(withContext(Dispatchers.Default) { RecipeHtmlParser.parse(html, sourceUrl = link) })
                } catch (e: CancellationException) {
                    throw e
                } catch (e: FetchException) {
                    import.stage = WebImport.Stage.Message(getString(problemText(e.problem)))
                } catch (e: Exception) {
                    import.stage = WebImport.Stage.Message(getString(Res.string.web_import_error_failed))
                }
            }
        },
        onSave = { recipes, downloadPhotos ->
            import.stage = WebImport.Stage.Reading
            job = scope.launch {
                val withPhotos = if (!downloadPhotos) {
                    recipes
                } else {
                    recipes.map { recipe ->
                        if (recipe.photoPath != null) {
                            recipe
                        } else {
                            recipe.copy(photoPath = recipe.imageUrls.firstNotNullOfOrNull { downloadPhoto(it) })
                        }
                    }
                }
                val result = backup.importParsed(withPhotos)
                if (result.imported > 0) import.page?.onImported?.invoke()
                import.stage = WebImport.Stage.Message(
                    if (result.skipped == 0) {
                        getPluralString(Res.plurals.import_done, result.imported, result.imported)
                    } else {
                        getString(Res.string.import_done_skipped, result.imported, result.skipped)
                    },
                )
            }
        },
        onCancelReading = {
            job?.cancel()
            import.stage = WebImport.Stage.Idle
        },
        onDiscardPhotos = { paths -> scope.launch { backup.discardPhotos(paths) } },
    )
    return import
}

private fun problemText(problem: FetchProblem): StringResource = when (problem) {
    FetchProblem.INVALID_LINK -> Res.string.web_import_error_link
    FetchProblem.NO_CONNECTION -> Res.string.web_import_error_connection
    FetchProblem.NOT_A_PAGE -> Res.string.web_import_error_not_page
    FetchProblem.TOO_LARGE -> Res.string.web_import_error_too_large
    FetchProblem.FAILED -> Res.string.web_import_error_failed
}

@Composable
private fun WebImportDialogs(
    import: WebImport,
    onReadLink: (String) -> Unit,
    onSave: (List<ParsedRecipe>, Boolean) -> Unit,
    onCancelReading: () -> Unit,
    onDiscardPhotos: (List<String>) -> Unit,
) {
    val close = { import.stage = WebImport.Stage.Idle }
    when (val stage = import.stage) {
        WebImport.Stage.Idle -> Unit
        is WebImport.Stage.AskLink -> LinkDialog(stage.initial, onRead = onReadLink, onDismiss = close)
        WebImport.Stage.Reading -> AlertDialog(
            onDismissRequest = {},
            text = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CircularProgressIndicator()
                    Text(stringResource(Res.string.web_import_reading))
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = onCancelReading) { Text(stringResource(Res.string.cancel)) } },
        )
        is WebImport.Stage.Preview -> PreviewDialog(stage.recipes, onSave = onSave, onDismiss = close, onDiscardPhotos = onDiscardPhotos)
        is WebImport.Stage.Message -> AlertDialog(
            onDismissRequest = close,
            text = { Text(stage.text.ifEmpty { stringResource(Res.string.web_import_none) }) },
            confirmButton = { TextButton(onClick = close) { Text(stringResource(Res.string.close)) } },
        )
    }
}

@Composable
private fun LinkDialog(initial: String, onRead: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    val link = findRecipeLink(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.web_import_link_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.web_import_link_hint), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(Res.string.web_import_link_field)) },
                    singleLine = true,
                    isError = text.isNotBlank() && link == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { link?.let(onRead) }, enabled = link != null) {
                Text(stringResource(Res.string.web_import_read))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun PreviewDialog(
    recipes: List<ParsedRecipe>,
    onSave: (List<ParsedRecipe>, Boolean) -> Unit,
    onDismiss: () -> Unit,
    onDiscardPhotos: (List<String>) -> Unit,
) {
    val selected = remember(recipes) { mutableStateListOf(*Array(recipes.size) { true }) }
    val count = selected.count { it }
    val single = recipes.singleOrNull()
    // One recipe: choose one of the page's photos (downloaded only after "Show photos").
    val photos = remember(recipes) { PagePhotos() }
    // Several recipes: one switch to take each recipe's first photo.
    var downloadAll by remember(recipes) { mutableStateOf(false) }
    val withPhotoCount = recipes.count { it.imageUrls.isNotEmpty() }

    fun dismiss() {
        onDiscardPhotos(photos.downloaded.values.filterNotNull())
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = ::dismiss,
        title = {
            Text(
                if (recipes.size == 1) {
                    stringResource(Res.string.web_import_found_one)
                } else {
                    stringResource(Res.string.web_import_found, recipes.size)
                },
            )
        },
        text = {
            Column {
                LazyColumn(Modifier.heightIn(max = if (single != null) 120.dp else 320.dp)) {
                    itemsIndexed(recipes) { index, recipe ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selected[index] = !selected[index] }
                                .padding(vertical = 4.dp),
                        ) {
                            Checkbox(checked = selected[index], onCheckedChange = { selected[index] = it })
                            Column(Modifier.weight(1f)) {
                                Text(recipe.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    stringResource(Res.string.web_import_counts, recipe.ingredients.size, recipe.steps.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                if (single != null && single.imageUrls.isNotEmpty()) {
                    PhotoChooser(single.imageUrls, photos)
                } else if (withPhotoCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { downloadAll = !downloadAll }.padding(top = 8.dp),
                    ) {
                        Checkbox(checked = downloadAll, onCheckedChange = { downloadAll = it })
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(Res.string.web_import_photos_all), style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(Res.string.web_import_photos_all_hint, withPhotoCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val chosen = photos.chosen?.let { photos.downloaded[it] }
                    onDiscardPhotos(photos.downloaded.values.filterNotNull().filter { it != chosen })
                    val toSave = recipes.filterIndexed { i, _ -> selected[i] }
                        .map { if (it === single) it.copy(photoPath = chosen) else it }
                    if (chosen != null && toSave.isEmpty()) onDiscardPhotos(listOf(chosen))
                    onSave(toSave, downloadAll)
                },
                enabled = count > 0 && !photos.loading,
            ) {
                Text(stringResource(Res.string.web_import_button, count))
            }
        },
        dismissButton = { TextButton(onClick = ::dismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** Photos of one page: which were downloaded (url → saved file, null if it failed) and which is chosen. */
private class PagePhotos {
    val downloaded = mutableStateMapOf<String, String?>()
    var loading by mutableStateOf(false)
    var shown by mutableStateOf(false)
    var chosen by mutableStateOf<String?>(null)
}

@Composable
private fun PhotoChooser(urls: List<String>, photos: PagePhotos) {
    val scope = rememberCoroutineScope()
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.web_import_photo_title), style = MaterialTheme.typography.titleSmall)
        if (!photos.shown) {
            Text(
                stringResource(Res.string.web_import_photo_hint, urls.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = {
                    photos.shown = true
                    photos.loading = true
                    scope.launch {
                        // A few at a time, in page order.
                        urls.chunked(3).forEach { chunk ->
                            chunk.map { url -> async { url to downloadPhoto(url) } }.awaitAll()
                                .forEach { (url, path) -> photos.downloaded[url] = path }
                        }
                        photos.chosen = urls.firstOrNull { photos.downloaded[it] != null }
                        photos.loading = false
                    }
                },
                shape = MaterialTheme.shapes.large,
            ) {
                Icon(Icons.Outlined.Image, contentDescription = null)
                Text(stringResource(Res.string.web_import_photo_show), modifier = Modifier.padding(start = 8.dp))
            }
            return@Column
        }
        if (photos.loading) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Text(stringResource(Res.string.web_import_photo_loading), style = MaterialTheme.typography.bodySmall)
            }
            return@Column
        }
        val ready = urls.filter { photos.downloaded[it] != null }
        if (ready.isEmpty()) {
            Text(stringResource(Res.string.web_import_photo_failed), style = MaterialTheme.typography.bodySmall)
            return@Column
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                PhotoTile(selected = photos.chosen == null, onClick = { photos.chosen = null }) {
                    Text(
                        stringResource(Res.string.web_import_photo_none),
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(6.dp),
                    )
                }
            }
            items(ready) { url ->
                PhotoTile(selected = photos.chosen == url, onClick = { photos.chosen = url }) {
                    AsyncImage(
                        model = photos.downloaded[url],
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoTile(selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 96.dp, height = 72.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.medium,
            )
            .clickable(onClick = onClick),
    ) {
        content()
        if (selected) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = LocalAccent.current,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape),
            )
        }
    }
}
