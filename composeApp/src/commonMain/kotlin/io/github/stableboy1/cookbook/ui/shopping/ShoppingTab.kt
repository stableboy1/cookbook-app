package io.github.stableboy1.cookbook.ui.shopping

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.data.ShoppingLine
import io.github.stableboy1.cookbook.data.ShoppingList
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.search_placeholder
import io.github.stableboy1.cookbook.resources.shopping_add_item
import io.github.stableboy1.cookbook.resources.shopping_add_recipes
import io.github.stableboy1.cookbook.resources.shopping_add_selected
import io.github.stableboy1.cookbook.resources.shopping_add_week
import io.github.stableboy1.cookbook.resources.shopping_basket
import io.github.stableboy1.cookbook.resources.shopping_clear_basket
import io.github.stableboy1.cookbook.resources.shopping_empty
import io.github.stableboy1.cookbook.resources.shopping_for
import io.github.stableboy1.cookbook.resources.shopping_picker_title
import io.github.stableboy1.cookbook.resources.shopping_recipes
import io.github.stableboy1.cookbook.resources.shopping_remove
import io.github.stableboy1.cookbook.resources.shopping_remove_recipe
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.components.unitLabels
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.stringResource

/**
 * The shopping list: add recipes (from the recipe page, this week's plan, or the picker)
 * or type an item. Equal ingredients are added up; tap a line to tick it off.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShoppingTab(
    viewModel: ShoppingViewModel,
    weekRecipeIds: List<Long>,
    modifier: Modifier = Modifier,
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val labels = unitLabels()
    val lines = remember(items, labels) { ShoppingList.combine(items.orEmpty()) { labels[it] ?: it } }
    val recipes = remember(items) {
        items.orEmpty().filter { it.recipeId != null }.distinctBy { it.recipeId }.map { it.recipeId!! to it.recipeTitle.orEmpty() }
    }
    var picking by rememberSaveable { mutableStateOf(false) }
    var newItem by rememberSaveable { mutableStateOf("") }
    val open = lines.filter { !it.checked }
    val done = lines.filter { it.checked }

    LazyColumn(
        modifier = modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newItem,
                    onValueChange = { newItem = it },
                    placeholder = { Text(stringResource(Res.string.shopping_add_item)) },
                    singleLine = true,
                    shape = CircleShape,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        viewModel.addText(newItem)
                        newItem = ""
                    }),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { viewModel.addText(newItem); newItem = "" }, enabled = newItem.isNotBlank()) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(Res.string.shopping_add_item), tint = LocalAccent.current)
                }
            }
        }
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                Button(onClick = { picking = true }, shape = MaterialTheme.shapes.large, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.shopping_add_recipes), modifier = Modifier.padding(start = 8.dp))
                }
                if (weekRecipeIds.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { viewModel.addRecipes(weekRecipeIds) },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(Res.string.shopping_add_week, weekRecipeIds.size), modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
        if (recipes.isNotEmpty()) {
            item {
                Text(stringResource(Res.string.shopping_recipes), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    recipes.forEach { (id, title) ->
                        InputChip(
                            selected = false,
                            onClick = { viewModel.removeRecipe(id) },
                            label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.shopping_remove_recipe, title), modifier = Modifier.size(InputChipDefaults.IconSize))
                            },
                        )
                    }
                }
            }
        }
        if (items != null && lines.isEmpty()) {
            item {
                Text(
                    stringResource(Res.string.shopping_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        }
        items(open, key = { it.key }) { line ->
            LineRow(line, Modifier.animateItem(), onToggle = { viewModel.setChecked(line.ids, true) }, onDelete = { viewModel.delete(line.ids) })
        }
        if (done.isNotEmpty()) {
            item(key = "basket") {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.animateItem().padding(top = 12.dp)) {
                    Text(
                        stringResource(Res.string.shopping_basket, done.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = viewModel::clearChecked) { Text(stringResource(Res.string.shopping_clear_basket)) }
                }
            }
            items(done, key = { it.key }) { line ->
                LineRow(line, Modifier.animateItem(), onToggle = { viewModel.setChecked(line.ids, false) }, onDelete = { viewModel.delete(line.ids) })
            }
        }
    }

    if (picking) {
        RecipesPicker(
            viewModel = viewModel,
            onAdd = { ids ->
                viewModel.addRecipes(ids)
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}

@Composable
private fun LineRow(line: ShoppingLine, modifier: Modifier, onToggle: () -> Unit, onDelete: () -> Unit) {
    val color by animateColorAsState(
        if (line.checked) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
    )
    val strike = if (line.checked) TextDecoration.LineThrough else TextDecoration.None
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(start = 4.dp),
    ) {
        Icon(
            if (line.checked) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
            contentDescription = null,
            tint = if (line.checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.size(24.dp),
        )
        if (line.amount.isNotBlank()) {
            Text(
                line.amount,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = color,
                textDecoration = strike,
                modifier = Modifier.padding(start = 12.dp).widthIn(min = 72.dp, max = 140.dp),
            )
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(line.name, style = MaterialTheme.typography.bodyLarge, color = color, textDecoration = strike)
            if (line.recipes.isNotEmpty()) {
                Text(
                    stringResource(Res.string.shopping_for, line.recipes.joinToString(", ")),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.shopping_remove, line.name), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Pick any number of recipes (search, tags, or just scroll) and add them all. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipesPicker(viewModel: ShoppingViewModel, onAdd: (Set<Long>) -> Unit, onDismiss: () -> Unit) {
    val recipes by viewModel.pickerRecipes.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(setOf<Long>()) }
    val filter = viewModel.pickerFilter
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.shopping_picker_title), style = MaterialTheme.typography.titleLarge, color = LocalAccent.current)
            OutlinedTextField(
                value = filter.query,
                onValueChange = { viewModel.pickerFilter = filter.copy(query = it) },
                placeholder = { Text(stringResource(Res.string.search_placeholder)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth(),
            )
            if (tags.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(tags, key = { it.id }) { tag ->
                        FilterChip(
                            selected = tag.id in filter.tagIds,
                            onClick = { viewModel.toggleTag(tag.id) },
                            label = { Text(tag.name) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.height(40.dp),
                        )
                    }
                }
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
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
                onClick = { onAdd(selected) },
                enabled = selected.isNotEmpty(),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().height(56.dp).padding(bottom = 4.dp),
            ) {
                Text(stringResource(Res.string.shopping_add_selected, selected.size))
            }
        }
    }
}
