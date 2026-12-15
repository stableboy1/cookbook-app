package io.github.stableboy1.cookbook.ui.importer

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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

    /** Opens the "Import from a link" dialog, optionally filled in (e.g. a link shared from Chrome). */
    fun askLink(initial: String = "") {
        stage = Stage.AskLink(initial)
    }

    fun chooseFiles() = pickFiles()
}

@Composable
fun rememberWebImport(backup: BackupService): WebImport {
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
        onSave = { recipes ->
            import.stage = WebImport.Stage.Reading
            job = scope.launch {
                val result = backup.importParsed(recipes)
                import.stage = WebImport.Stage.Message(
                    if (result.skipped == 0) {
                        getString(Res.string.import_done, result.imported)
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
    onSave: (List<ParsedRecipe>) -> Unit,
    onCancelReading: () -> Unit,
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
        is WebImport.Stage.Preview -> PreviewDialog(stage.recipes, onSave = onSave, onDismiss = close)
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
private fun PreviewDialog(recipes: List<ParsedRecipe>, onSave: (List<ParsedRecipe>) -> Unit, onDismiss: () -> Unit) {
    val selected = remember(recipes) { mutableStateListOf(*Array(recipes.size) { true }) }
    val count = selected.count { it }
    AlertDialog(
        onDismissRequest = onDismiss,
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
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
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
        },
        confirmButton = {
            TextButton(onClick = { onSave(recipes.filterIndexed { i, _ -> selected[i] }) }, enabled = count > 0) {
                Text(stringResource(Res.string.web_import_button, count))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
