package io.github.stableboy1.cookbook.ui.shopping

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.border
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import io.github.stableboy1.cookbook.resources.plan_add
import io.github.stableboy1.cookbook.resources.shopping_for_recipes
import io.github.stableboy1.cookbook.resources.shopping_progress
import androidx.compose.runtime.mutableIntStateOf
import io.github.stableboy1.cookbook.resources.shopping_remove_item
import io.github.stableboy1.cookbook.resources.shopping_options
import io.github.stableboy1.cookbook.resources.edit
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.save
import io.github.stableboy1.cookbook.resources.shopping_edit_hint
import io.github.stableboy1.cookbook.resources.shopping_edit_title
import io.github.stableboy1.cookbook.resources.aisle_bakery
import io.github.stableboy1.cookbook.resources.aisle_dairy
import io.github.stableboy1.cookbook.resources.aisle_drinks
import io.github.stableboy1.cookbook.resources.aisle_frozen
import io.github.stableboy1.cookbook.resources.aisle_meat_fish
import io.github.stableboy1.cookbook.resources.aisle_other
import io.github.stableboy1.cookbook.resources.aisle_pantry
import io.github.stableboy1.cookbook.resources.aisle_produce
import io.github.stableboy1.cookbook.data.Aisle
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Check
import io.github.stableboy1.cookbook.resources.aisle_move
import io.github.stableboy1.cookbook.resources.aisle_move_title
import io.github.stableboy1.cookbook.resources.aisle_move_hint
import androidx.compose.material.icons.outlined.Edit
import org.jetbrains.compose.resources.StringResource
import io.github.stableboy1.cookbook.resources.shopping_clear_all_body
import io.github.stableboy1.cookbook.resources.shopping_clear_all_title
import io.github.stableboy1.cookbook.resources.shopping_clear_list
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.AlertDialog
import io.github.stableboy1.cookbook.ui.components.Motion
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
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
import io.github.stableboy1.cookbook.resources.shopping_remove_recipe
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.components.unitLabels
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.stringResource

/**
 * The shopping list: add recipes (from the recipe page, this week's plan, or the picker)
 * or type an item. Equal ingredients are added up; tap a line to tick it off.
 */
@Composable
fun ShoppingTab(
    viewModel: ShoppingViewModel,
    weekRecipeIds: List<Long>,
    modifier: Modifier = Modifier,
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val labels = unitLabels()
    var confirmClearAll by rememberSaveable { mutableStateOf(false) }
    val aisleOf by viewModel.aisleOf.collectAsStateWithLifecycle()
    val lines = remember(items, labels, aisleOf) { ShoppingList.combine(items.orEmpty(), { labels[it] ?: it }, aisleOf) }
    val recipes = remember(items) {
        items.orEmpty().filter { it.recipeId != null }.distinctBy { it.recipeId }.map { it.recipeId!! to it.recipeTitle.orEmpty() }
    }
    var picking by rememberSaveable { mutableStateOf(false) }
    var newItem by rememberSaveable { mutableStateOf("") }
    // Open items by shop aisle (typed-in items first within each aisle).
    // Ticked items keep their place while you're still ticking: they go to the basket together
    // once you pause, so nothing moves under your finger. (They are saved as ticked right away.)
    var staying by remember { mutableStateOf(emptySet<String>()) }
    var ticks by remember { mutableIntStateOf(0) }
    LaunchedEffect(ticks) {
        delay(PAUSE)
        staying = emptySet()
    }
    val place = remember(items) { items.orEmpty().withIndex().associate { (i, item) -> item.id to i } }
    val open = lines.filter { !it.checked || it.key in staying }
        .sortedWith(compareBy({ it.aisle.ordinal }, { it.recipes.isNotEmpty() }, { place[it.ids.first()] }))
    val done = lines.filter { it.checked && it.key !in staying }
    var editing by remember { mutableStateOf<ShoppingLine?>(null) }
    var moving by remember { mutableStateOf<ShoppingLine?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            OutlinedTextField(
                value = newItem,
                onValueChange = { newItem = it },
                placeholder = { Text(stringResource(Res.string.shopping_add_item)) },
                trailingIcon = {
                    IconButton(onClick = { viewModel.addText(newItem); newItem = "" }, enabled = newItem.isNotBlank()) {
                        Icon(Icons.Outlined.Add, contentDescription = stringResource(Res.string.plan_add), tint = LocalAccent.current)
                    }
                },
                singleLine = true,
                shape = CircleShape,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    viewModel.addText(newItem)
                    newItem = ""
                }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                Button(
                    onClick = { picking = true },
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.shopping_add_recipes), maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                }
                if (lines.isNotEmpty()) {
                    TextButton(
                        onClick = { confirmClearAll = true },
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(Res.string.shopping_clear_list), maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
        if (recipes.isNotEmpty()) {
            item(key = "recipes") {
                RecipesOnList(recipes, photos, done = lines.count { it.checked }, total = lines.size, onRemove = viewModel::removeRecipe)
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
        val aisles = open.groupBy { it.aisle }
        aisles.forEach { (aisle, group) ->
            if (aisles.size > 1) item(key = "aisle-" + aisle.name) {
                Text(
                    stringResource(aisleLabel(aisle)),
                    style = MaterialTheme.typography.labelLarge,
                    color = LocalAccent.current,
                    modifier = Modifier.animateItem().padding(top = 12.dp, start = 4.dp),
                )
            }
            items(group, key = { it.key }) { line ->
                LineRow(
                    line, Modifier.animateItem(),
                    onToggle = {
                        staying = staying + line.key
                        ticks++
                        viewModel.setChecked(line.ids, !line.checked)
                    },
                    onDelete = { viewModel.delete(line.ids) },
                    onEdit = { editing = line },
                    onMoveAisle = { moving = line },
                )
            }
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

    moving?.let { line ->
        AislePicker(
            line = line,
            onPick = { aisle -> viewModel.moveToAisle(line.name, aisle); moving = null },
            onDismiss = { moving = null },
        )
    }

    editing?.let { line ->
        EditLineDialog(
            line = line,
            onSave = { text -> viewModel.replace(line.ids, text); editing = null },
            onDismiss = { editing = null },
        )
    }

    if (confirmClearAll) {
        ClearListDialog(
            count = lines.size,
            onClear = { viewModel.clearAll(); confirmClearAll = false },
            onDismiss = { confirmClearAll = false },
        )
    }

    if (picking) {
        RecipesPicker(
            viewModel = viewModel,
            weekRecipeIds = weekRecipeIds,
            onAdd = { ids ->
                viewModel.addRecipes(ids)
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}

/** The recipes on the list in one line; tap it to see them and take one off. */
@Composable
private fun RecipesOnList(recipes: List<Pair<Long, String>>, photos: Map<Long, String?>, done: Int, total: Int, onRemove: (Long) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.animateContentSize(tween(Motion.MEDIUM))) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { expanded = !expanded }.heightIn(min = 52.dp).padding(horizontal = 4.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                recipes.take(3).forEach { (id, _) ->
                    RecipeImage(
                        photos[id],
                        contentDescription = null,
                        modifier = Modifier.size(36.dp).clip(CircleShape).border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                    )
                }
            }
            Text(
                pluralStringResource(Res.plurals.shopping_for_recipes, recipes.size, recipes.size),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 10.dp),
            )
            Text(
                stringResource(Res.string.shopping_progress, done, total),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Icon(
                if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = stringResource(Res.string.shopping_recipes),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        if (expanded) recipes.forEach { (id, title) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 4.dp)) {
                RecipeImage(photos[id], contentDescription = null, modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
                Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 12.dp))
                IconButton(onClick = { onRemove(id) }) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = stringResource(Res.string.shopping_remove_recipe, title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** How long after the last tick the ticked items go to the basket. */
private const val PAUSE = 1000L

@Composable
private fun LineRow(
    line: ShoppingLine,
    modifier: Modifier,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onMoveAisle: (() -> Unit)? = null,
) {
    // Ticking off: the circle fills and a pen line crosses the item out.
    val checked = line.checked
    val color by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
    )
    val strike by animateFloatAsState(if (checked) 1f else 0f, tween(if (checked) 320 else Motion.SHORT))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(start = 4.dp),
    ) {
        Crossfade(checked, animationSpec = tween(Motion.SHORT)) { on ->
            Icon(
                if (on) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                contentDescription = null,
                tint = if (on) LocalAccent.current else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(24.dp),
            )
        }
        // One pen stroke across amount and name: the amount gets the first part of it.
        // The amount column has a fixed width, so all names start at the same place.
        val hasAmount = line.amount.isNotBlank()
        PenStrikeText(
            line.amount,
            progress = if (hasAmount) (strike / 0.35f).coerceIn(0f, 1f) else 0f,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 12.dp).width(76.dp),
        )
        PenStrikeText(
            line.name,
            progress = if (hasAmount) ((strike - 0.35f) / 0.65f).coerceIn(0f, 1f) else strike,
            color = color,
            modifier = Modifier.weight(1f).padding(start = 8.dp, top = 6.dp, bottom = 6.dp),
        )
        Box {
            var menu by remember { mutableStateOf(false) }
            IconButton(onClick = { menu = true }) {
                Icon(
                    Icons.Outlined.MoreVert,
                    contentDescription = stringResource(Res.string.shopping_options, line.name),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (line.recipes.isNotEmpty()) {
                    Text(
                        stringResource(Res.string.shopping_for, line.recipes.joinToString(", ")),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(max = 260.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
                if (onEdit != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.edit)) },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = { menu = false; onEdit() },
                    )
                }
                if (onMoveAisle != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.aisle_move)) },
                        leadingIcon = { Icon(Icons.Outlined.SwapVert, contentDescription = null) },
                        onClick = { menu = false; onMoveAisle() },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.shopping_remove_item)) },
                    leadingIcon = { Icon(Icons.Outlined.Close, contentDescription = null) },
                    onClick = { menu = false; onDelete() },
                )
            }
        }
    }
}

/** Pick any number of recipes (search, tags, or just scroll) and add them all. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipesPicker(
    viewModel: ShoppingViewModel,
    weekRecipeIds: List<Long>,
    onAdd: (Collection<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    val recipes by viewModel.pickerRecipes.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf(setOf<Long>()) }
    val filter = viewModel.pickerFilter
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        // Always the same height, so the sheet doesn't jump while you search.
        Column(Modifier.fillMaxHeight(0.9f).padding(horizontal = 16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.shopping_picker_title), style = MaterialTheme.typography.titleLarge, color = LocalAccent.current)
            // Everything from the meal plan in one tap.
            if (weekRecipeIds.isNotEmpty()) {
                OutlinedButton(
                    onClick = { onAdd(weekRecipeIds) },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.shopping_add_week, weekRecipeIds.size), modifier = Modifier.padding(start = 8.dp))
                }
            }
            OutlinedTextField(
                value = filter.query,
                onValueChange = { viewModel.pickerFilter = filter.copy(query = it) },
                placeholder = { Text(stringResource(Res.string.search_placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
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


/** Text with a line drawn through it from left to right as [progress] goes from 0 to 1 (line by line). */
@Composable
private fun PenStrikeText(text: String, progress: Float, color: Color, modifier: Modifier = Modifier, fontWeight: FontWeight? = null) {
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val pen = MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = fontWeight,
        color = color,
        onTextLayout = { layout = it },
        modifier = modifier.drawWithContent {
            drawContent()
            val l = layout ?: return@drawWithContent
            if (progress <= 0f || l.lineCount == 0) return@drawWithContent
            val lines = l.lineCount
            for (i in 0 until lines) {
                val part = (progress * lines - i).coerceIn(0f, 1f)
                if (part <= 0f) break
                val left = l.getLineLeft(i)
                val right = l.getLineRight(i)
                val y = (l.getLineTop(i) + l.getLineBottom(i)) / 2f + 1.dp.toPx()
                drawLine(pen, Offset(left, y), Offset(left + (right - left) * part, y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
        },
    )
}


/** "Clear the whole list?" with how many items go, so it's never a surprise. */
@Composable
internal fun ClearListDialog(count: Int, onClear: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.DeleteSweep, contentDescription = null) },
        title = { Text(stringResource(Res.string.shopping_clear_all_title)) },
        text = { Text(pluralStringResource(Res.plurals.shopping_clear_all_body, count, count)) },
        confirmButton = {
            TextButton(onClick = onClear) { Text(stringResource(Res.string.shopping_clear_list), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}


private fun aisleLabel(aisle: Aisle): StringResource = when (aisle) {
    Aisle.PRODUCE -> Res.string.aisle_produce
    Aisle.MEAT_FISH -> Res.string.aisle_meat_fish
    Aisle.DAIRY -> Res.string.aisle_dairy
    Aisle.BAKERY -> Res.string.aisle_bakery
    Aisle.PANTRY -> Res.string.aisle_pantry
    Aisle.FROZEN -> Res.string.aisle_frozen
    Aisle.DRINKS -> Res.string.aisle_drinks
    Aisle.OTHER -> Res.string.aisle_other
}

/** Correct a line by hand: one text field with "amount name", like adding an item. */
@Composable
private fun EditLineDialog(line: ShoppingLine, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(listOf(line.amount, line.name).filter { it.isNotBlank() }.joinToString(" ")) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.shopping_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.shopping_edit_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (text.isNotBlank()) onSave(text) }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }, enabled = text.isNotBlank()) { Text(stringResource(Res.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}


/** "Move to another aisle": the aisles as big rows; the current one is ticked. Remembered for this item from now on. */
@Composable
private fun AislePicker(line: ShoppingLine, onPick: (Aisle) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.aisle_move_title, line.name)) },
        text = {
            Column {
                Text(
                    stringResource(Res.string.aisle_move_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                Aisle.entries.forEach { aisle ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                            .clickable { onPick(aisle) }.padding(horizontal = 8.dp),
                    ) {
                        Text(stringResource(aisleLabel(aisle)), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        if (aisle == line.aisle) Icon(Icons.Outlined.Check, contentDescription = null, tint = LocalAccent.current)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
