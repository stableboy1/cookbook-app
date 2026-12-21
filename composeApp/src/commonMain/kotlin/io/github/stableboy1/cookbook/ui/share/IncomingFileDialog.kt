package io.github.stableboy1.cookbook.ui.share

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.platform.BackupResult
import io.github.stableboy1.cookbook.platform.rememberBackupLauncher
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.close
import io.github.stableboy1.cookbook.resources.import_done
import io.github.stableboy1.cookbook.resources.import_done_skipped
import io.github.stableboy1.cookbook.resources.import_failed
import io.github.stableboy1.cookbook.resources.incoming_add
import io.github.stableboy1.cookbook.resources.incoming_body
import io.github.stableboy1.cookbook.resources.incoming_title
import io.github.stableboy1.cookbook.resources.shared_recipe_already_there
import io.github.stableboy1.cookbook.resources.shared_recipe_added
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Asks before adding the recipes from a file opened in another app, then says how it went. */
@Composable
fun IncomingFileDialog(backup: BackupService, file: String?, onHandled: () -> Unit) {
    var resultMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val launcher = rememberBackupLauncher(backup) { result ->
        scope.launch {
            resultMessage = when (result) {
                is BackupResult.Imported -> when {
                    result.imported == 1 && result.skipped == 0 -> getString(Res.string.shared_recipe_added)
                    result.imported == 0 && result.skipped == 1 -> getString(Res.string.shared_recipe_already_there)
                    result.skipped == 0 -> getPluralString(Res.plurals.import_done, result.imported, result.imported)
                    else -> getString(Res.string.import_done_skipped, result.imported, result.skipped)
                }
                else -> getString(Res.string.import_failed)
            }
        }
    }

    if (file != null) {
        AlertDialog(
            onDismissRequest = onHandled,
            title = { Text(stringResource(Res.string.incoming_title)) },
            text = { Text(stringResource(Res.string.incoming_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        launcher.importFrom(file)
                        onHandled()
                    },
                ) { Text(stringResource(Res.string.incoming_add)) }
            },
            dismissButton = { TextButton(onClick = onHandled) { Text(stringResource(Res.string.cancel)) } },
        )
    }

    resultMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { resultMessage = null },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { resultMessage = null }) { Text(stringResource(Res.string.close)) } },
        )
    }
}
