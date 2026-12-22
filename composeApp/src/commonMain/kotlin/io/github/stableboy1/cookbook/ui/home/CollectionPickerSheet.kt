package io.github.stableboy1.cookbook.ui.home

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.data.RecipeCollection
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.collection_pick_save
import io.github.stableboy1.cookbook.resources.collection_pick_title
import io.github.stableboy1.cookbook.resources.search_placeholder
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.stringResource

/** Tick the recipes that belong in [collection]; Save adds and removes them. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CollectionPickerSheet(collection: RecipeCollection, viewModel: HomeViewModel, onDismiss: () -> Unit) {
    val recipes by viewModel.pickerRecipes.collectAsStateWithLifecycle()
    var before by remember { mutableStateOf<Set<Long>?>(null) }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    LaunchedEffect(collection.id) {
        viewModel.pickerQuery = ""
        val now = viewModel.collectionMembers(collection.id)
        before = now
        selected = now
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        // Always the same height, so the sheet doesn't jump while you search.
        Column(Modifier.fillMaxHeight(0.9f).padding(horizontal = 16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.collection_pick_title, collection.name), style = MaterialTheme.typography.titleLarge, color = LocalAccent.current)
            OutlinedTextField(
                value = viewModel.pickerQuery,
                onValueChange = { viewModel.pickerQuery = it },
                placeholder = { Text(stringResource(Res.string.search_placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(recipes, key = { it.id }) { recipe ->
                    val on = recipe.id in selected
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { selected = if (on) selected - recipe.id else selected + recipe.id }
                            .padding(vertical = 4.dp),
                    ) {
                        Checkbox(checked = on, onCheckedChange = null)
                        RecipeImage(recipe.photoPath, contentDescription = null, modifier = Modifier.padding(start = 8.dp).size(44.dp).clip(RoundedCornerShape(10.dp)))
                        Text(
                            recipe.title,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 12.dp).weight(1f),
                        )
                    }
                }
            }
            Button(
                onClick = {
                    before?.let { viewModel.setCollectionMembers(collection.id, it, selected) }
                    onDismiss()
                },
                enabled = before != null,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().height(56.dp).padding(bottom = 4.dp),
            ) { Text(stringResource(Res.string.collection_pick_save, selected.size)) }
        }
    }
}
