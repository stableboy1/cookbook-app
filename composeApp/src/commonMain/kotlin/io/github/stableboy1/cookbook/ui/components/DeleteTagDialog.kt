package io.github.stableboy1.cookbook.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.delete
import io.github.stableboy1.cookbook.resources.tag_delete_body
import io.github.stableboy1.cookbook.resources.tag_delete_body_none
import io.github.stableboy1.cookbook.resources.tag_delete_body_one
import io.github.stableboy1.cookbook.resources.tag_delete_title
import org.jetbrains.compose.resources.stringResource

/** Warning before a tag is deleted from every recipe. */
@Composable
fun DeleteTagDialog(name: String, recipeCount: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.tag_delete_title, name)) },
        text = {
            Text(
                when (recipeCount) {
                    0 -> stringResource(Res.string.tag_delete_body_none)
                    1 -> stringResource(Res.string.tag_delete_body_one)
                    else -> stringResource(Res.string.tag_delete_body, recipeCount)
                },
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
    )
}
