package io.github.stableboy1.cookbook.ui.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.feed_new_post
import io.github.stableboy1.cookbook.resources.feed_photo_hint
import io.github.stableboy1.cookbook.resources.feed_photo_post
import io.github.stableboy1.cookbook.resources.feed_photo_text
import io.github.stableboy1.cookbook.resources.feed_photo_title
import io.github.stableboy1.cookbook.resources.photo_from_gallery
import io.github.stableboy1.cookbook.resources.photo_take
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.stringResource

/** "New post" at the bottom of the Feed. */
@Composable
internal fun NewPostButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth().height(60.dp),
    ) {
        Icon(Icons.Filled.AddAPhoto, contentDescription = null)
        Text(stringResource(Res.string.feed_new_post), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 10.dp))
    }
}

/** After "New post": take a new picture or pick one from the gallery. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewPostSourceSheet(onCamera: () -> Unit, onGallery: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.feed_photo_title), style = MaterialTheme.typography.titleLarge, color = LocalAccent.current)
            OutlinedButton(onClick = onCamera, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                Text(stringResource(Res.string.photo_take), modifier = Modifier.padding(start = 8.dp))
            }
            OutlinedButton(onClick = onGallery, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                Text(stringResource(Res.string.photo_from_gallery), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** The photo just taken or picked, a text field, and Post. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewPhotoSheet(photoPath: String, sending: Boolean, onPost: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable(photoPath) { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.feed_photo_title), style = MaterialTheme.typography.titleLarge, color = LocalAccent.current)
            RecipeImage(
                photoPath,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(MaterialTheme.shapes.large),
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(500) },
                label = { Text(stringResource(Res.string.feed_photo_text)) },
                placeholder = { Text(stringResource(Res.string.feed_photo_hint)) },
                minLines = 2,
                maxLines = 5,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onPost(text) },
                enabled = !sending,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                if (sending) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text(stringResource(Res.string.feed_photo_post), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
