package io.github.stableboy1.cookbook.data

import io.github.stableboy1.cookbook.platform.PhotoStorage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

data class Ingredient(val quantity: String, val unit: String, val name: String)

data class Tag(val id: Long, val name: String)

data class RecipeSummary(
    val id: Long,
    val title: String,
    val photoPath: String?,
    val isFavorite: Boolean,
    val tags: List<String>,
)

data class Recipe(
    val id: Long,
    val title: String,
    val photoPath: String?,
    val isFavorite: Boolean,
    val ingredients: List<Ingredient>,
    val steps: List<String>,
    val notes: String,
    val tags: List<String>,
)

/**
 * What the editor (or an import) hands over when saving. [id] 0 means a new recipe.
 * [isFavorite] only applies to new recipes; existing ones keep theirs.
 */
data class RecipeDraft(
    val id: Long,
    val title: String,
    val photoPath: String?,
    val ingredients: List<Ingredient>,
    val steps: List<String>,
    val notes: String,
    val tags: List<String>,
    val isFavorite: Boolean = false,
)

enum class ViewMode { GRID, LIST }

/** Home screen order. Favorites first is the default. */
enum class RecipeSort { FAVORITES_FIRST, NEWEST_FIRST, A_TO_Z }

class RecipeRepository(
    private val dao: RecipeDao,
    private val photoStorage: PhotoStorage,
) {
    /** Recipes matching [query] that have all [tagIds] (and are favorites, if [favoritesOnly]). */
    fun observeRecipes(
        query: String,
        favoritesOnly: Boolean,
        tagIds: Set<Long>,
        sort: RecipeSort,
    ): Flow<List<RecipeSummary>> =
        dao.observeRecipes(likePattern(query), favoritesOnly, tagIds.toList(), tagIds.size, sort.ordinal).map { rows ->
            rows.map { row ->
                RecipeSummary(
                    id = row.recipe.id,
                    title = row.recipe.title,
                    photoPath = row.recipe.photoPath,
                    isFavorite = row.recipe.isFavorite,
                    tags = row.tags.map { it.name }.sortedBy { it.lowercase() },
                )
            }
        }

    fun observeRecipe(id: Long): Flow<Recipe?> = dao.observeRecipe(id).map { it?.toRecipe() }

    suspend fun getRecipe(id: Long): Recipe? = dao.getRecipe(id)?.toRecipe()

    suspend fun getAllRecipes(): List<Recipe> = dao.getAllRecipes().map { it.toRecipe() }

    suspend fun getAllTitles(): List<String> = dao.getAllTitles()

    fun observeUsedTags(): Flow<List<Tag>> = dao.observeUsedTags().map { tags -> tags.map { Tag(it.id, it.name) } }

    fun observeTagUsage(): Flow<List<TagUsage>> = dao.observeTagUsage()

    /** Removes the tag from one recipe only. The tag stays available as a suggestion. */
    suspend fun removeTagFromRecipe(recipeId: Long, tagName: String) {
        val tag = dao.findTag(tagName) ?: return
        dao.deleteTagRef(recipeId, tag.id)
    }

    suspend fun addTagToRecipe(recipeId: Long, tagName: String) {
        val clean = normalizeTags(listOf(tagName)).firstOrNull() ?: return
        dao.addTagToRecipe(recipeId, clean)
    }

    /** Deletes a tag everywhere: it disappears from every recipe and from the suggestions. */
    suspend fun deleteTag(tagId: Long) = dao.deleteTag(tagId)

    suspend fun deleteTagByName(tagName: String) {
        dao.findTag(tagName)?.let { dao.deleteTag(it.id) }
    }

    /** Renames a tag; renaming to the name of another tag merges the two. */
    suspend fun renameTag(tagId: Long, newName: String) {
        val clean = normalizeTags(listOf(newName)).firstOrNull() ?: return
        dao.renameTag(tagId, clean)
    }

    fun observeAllTagNames(): Flow<List<String>> = dao.observeAllTags().map { tags -> tags.map { it.name } }

    @OptIn(ExperimentalTime::class)
    suspend fun saveRecipe(draft: RecipeDraft): Long {
        val now = Clock.System.now().toEpochMilliseconds()
        val ingredients = draft.ingredients
            .map { Ingredient(it.quantity.trim(), it.unit.trim(), it.name.trim()) }
            .filter { it.quantity.isNotEmpty() || it.unit.isNotEmpty() || it.name.isNotEmpty() }
            .map { IngredientEntity(recipeId = 0, position = 0, quantity = it.quantity, unit = it.unit, name = it.name) }
        val steps = draft.steps
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { StepEntity(recipeId = 0, position = 0, text = it) }
        return dao.saveRecipe(
            recipe = RecipeEntity(
                id = draft.id,
                title = draft.title.trim(),
                photoPath = draft.photoPath,
                isFavorite = draft.isFavorite,
                createdAt = now,
                updatedAt = now,
                notes = draft.notes.trim(),
            ),
            ingredients = ingredients,
            steps = steps,
            tagNames = normalizeTags(draft.tags),
        )
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)

    suspend fun deleteRecipe(id: Long) {
        val photo = dao.getRecipeRow(id)?.photoPath
        dao.deleteRecipe(id)
        if (photo != null) photoStorage.delete(photo)
    }

    suspend fun deletePhoto(path: String) = photoStorage.delete(path)

    fun observeViewMode(): Flow<ViewMode> = dao.observeSetting(KEY_VIEW_MODE).map { value ->
        ViewMode.entries.firstOrNull { it.name == value } ?: ViewMode.GRID
    }

    suspend fun setViewMode(mode: ViewMode) = dao.putSetting(SettingEntity(KEY_VIEW_MODE, mode.name))

    fun observeSort(): Flow<RecipeSort> = dao.observeSetting(KEY_SORT).map { value ->
        RecipeSort.entries.firstOrNull { it.name == value } ?: RecipeSort.FAVORITES_FIRST
    }

    suspend fun setSort(sort: RecipeSort) = dao.putSetting(SettingEntity(KEY_SORT, sort.name))

    /** Light is the default. */
    fun observeDarkMode(): Flow<Boolean> = dao.observeSetting(KEY_DARK_MODE).map { it == "true" }

    suspend fun setDarkMode(dark: Boolean) = dao.putSetting(SettingEntity(KEY_DARK_MODE, dark.toString()))

    private fun RecipeFull.toRecipe() = Recipe(
        id = recipe.id,
        title = recipe.title,
        photoPath = recipe.photoPath,
        isFavorite = recipe.isFavorite,
        ingredients = ingredients.sortedBy { it.position }.map { Ingredient(it.quantity, it.unit, it.name) },
        steps = steps.sortedBy { it.position }.map { it.text },
        notes = recipe.notes,
        tags = tags.map { it.name }.sortedBy { it.lowercase() },
    )

    companion object {
        private const val KEY_VIEW_MODE = "view_mode"
        private const val KEY_SORT = "sort"
        private const val KEY_DARK_MODE = "dark_mode"

        /** Trims, collapses spaces and removes duplicates (case-insensitive), keeping the first spelling. */
        fun normalizeTags(tags: List<String>): List<String> =
            tags.map { it.trim().replace(Regex("\\s+"), " ") }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }

        fun likePattern(query: String): String {
            val q = query.trim()
            if (q.isEmpty()) return ""
            val escaped = q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
            return "%$escaped%"
        }
    }
}
