package io.github.stableboy1.cookbook.data

import io.github.stableboy1.cookbook.platform.PhotoStorage
import io.github.stableboy1.cookbook.platform.resolvePhoto
import io.github.stableboy1.cookbook.platform.storedPhoto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    val createdAt: Long = 0,
    val servings: Int? = null,
    val totalMinutes: Int? = null,
    val updatedAt: Long = 0,
)

/**
 * What the editor (or an import) hands over when saving. [id] 0 means a new recipe.
 * [isFavorite] and [createdAt] only apply to new recipes; existing ones keep theirs.
 * [createdAt] null means now (a restored backup passes the original time).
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
    val createdAt: Long? = null,
    val servings: Int? = null,
    val totalMinutes: Int? = null,
)

enum class ViewMode { GRID, LIST }

/** Light, dark, or follow the phone's setting (the default). */
enum class ThemeMode { LIGHT, DARK, SYSTEM }

/** App languages. English is the default. */
enum class AppLanguage(val code: String) { ENGLISH("en"), DUTCH("nl") }

/** Home screen order. Favorites first is the default. */
enum class RecipeSort { FAVORITES_FIRST, NEWEST_FIRST, A_TO_Z }

class RecipeRepository(
    private val dao: RecipeDao,
    private val photoStorage: PhotoStorage,
) {
    /**
     * Recipes matching [query] that have all [tagIds] (and are favorites, if [favoritesOnly]).
     * The query is looked up in the title, ingredients, steps, extra info and tags, ignoring
     * accents; titles sort the same way ("Éclair" next to "Eclair", not after Z).
     */
    fun observeRecipes(
        query: String,
        favoritesOnly: Boolean,
        tagIds: Set<Long>,
        sort: RecipeSort,
    ): Flow<List<RecipeSummary>> {
        val rows = dao.observeRecipes("", favoritesOnly, tagIds.toList(), tagIds.size, sort.ordinal)
        val filtered = if (query.isBlank()) {
            rows
        } else {
            combine(rows, dao.observeSearchText()) { list, texts ->
                val found = texts.filter { TextSearch.matches(it.text, query) }.mapTo(HashSet()) { it.id }
                list.filter { it.recipe.id in found }
            }
        }
        return filtered.map { list ->
            val byTitle = compareBy<RecipeWithTags> { TextSearch.normalize(it.recipe.title) }
            list.sortedWith(
                when (sort) {
                    RecipeSort.FAVORITES_FIRST -> compareByDescending<RecipeWithTags> { it.recipe.isFavorite }.then(byTitle)
                    RecipeSort.NEWEST_FIRST -> compareByDescending<RecipeWithTags> { it.recipe.createdAt }.then(byTitle)
                    RecipeSort.A_TO_Z -> byTitle
                },
            ).map { row ->
                RecipeSummary(
                    id = row.recipe.id,
                    title = row.recipe.title,
                    photoPath = photoStorage.resolvePhoto(row.recipe.photoPath),
                    isFavorite = row.recipe.isFavorite,
                    tags = row.tags.map { it.name }.sortedBy { TextSearch.normalize(it) },
                )
            }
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
                photoPath = photoStorage.storedPhoto(draft.photoPath),
                isFavorite = draft.isFavorite,
                createdAt = draft.createdAt ?: now,
                updatedAt = now,
                notes = draft.notes.trim(),
                servings = draft.servings?.takeIf { it > 0 },
                totalMinutes = draft.totalMinutes?.takeIf { it > 0 },
            ),
            ingredients = ingredients,
            steps = steps,
            tagNames = normalizeTags(draft.tags),
        )
    }

    suspend fun setFavorite(id: Long, favorite: Boolean) = dao.setFavorite(id, favorite)

    suspend fun deleteRecipe(id: Long) {
        val photo = photoStorage.resolvePhoto(dao.getRecipeRow(id)?.photoPath)
        dao.deleteRecipe(id)
        if (photo != null) photoStorage.delete(photo)
    }

    suspend fun deletePhoto(path: String) = photoStorage.delete(path)

    /**
     * Run once per app start: older rows stored the photo's full path; keep only its file name
     * (see [storedPhoto]). Then removes photos no recipe uses anymore.
     */
    suspend fun tidyPhotos() {
        val rows = dao.getPhotoPaths()
        for (row in rows) {
            val stored = photoStorage.storedPhoto(row.photoPath)
            if (stored != row.photoPath) dao.setPhotoPath(row.id, stored)
        }
        val keep = rows.mapNotNullTo(HashSet()) { photoStorage.storedPhoto(it.photoPath)?.substringAfterLast('/') }
        photoStorage.cleanUp(keep)
    }

    fun observeViewMode(): Flow<ViewMode> = dao.observeSetting(KEY_VIEW_MODE).map { value ->
        ViewMode.entries.firstOrNull { it.name == value } ?: ViewMode.GRID
    }

    suspend fun setViewMode(mode: ViewMode) = dao.putSetting(SettingEntity(KEY_VIEW_MODE, mode.name))

    fun observeSort(): Flow<RecipeSort> = dao.observeSetting(KEY_SORT).map { value ->
        RecipeSort.entries.firstOrNull { it.name == value } ?: RecipeSort.FAVORITES_FIRST
    }

    suspend fun setSort(sort: RecipeSort) = dao.putSetting(SettingEntity(KEY_SORT, sort.name))

    /**
     * Follows the phone by default. Someone who switched dark mode on in the old menu
     * (milestone 2 "dark_mode" setting) keeps dark.
     */
    fun observeThemeMode(): Flow<ThemeMode> =
        combine(dao.observeSetting(KEY_THEME), dao.observeSetting(KEY_DARK_MODE)) { theme, oldDark ->
            ThemeMode.entries.firstOrNull { it.name == theme }
                ?: if (oldDark == "true") ThemeMode.DARK else ThemeMode.SYSTEM
        }

    suspend fun setThemeMode(mode: ThemeMode) = dao.putSetting(SettingEntity(KEY_THEME, mode.name))

    /** On by default: the screen stays on while a recipe page is open. */
    fun observeKeepScreenOn(): Flow<Boolean> = dao.observeSetting(KEY_KEEP_SCREEN_ON).map { it != "false" }

    suspend fun setKeepScreenOn(on: Boolean) = dao.putSetting(SettingEntity(KEY_KEEP_SCREEN_ON, on.toString()))

    fun observeLanguage(): Flow<AppLanguage> = dao.observeSetting(KEY_LANGUAGE).map { value ->
        AppLanguage.entries.firstOrNull { it.code == value } ?: AppLanguage.ENGLISH
    }

    suspend fun setLanguage(language: AppLanguage) = dao.putSetting(SettingEntity(KEY_LANGUAGE, language.code))

    /** When you last looked at the Feed (ms), for the "new posts" dot. */
    fun observeFeedSeen(): Flow<Long> = dao.observeSetting(KEY_FEED_SEEN).map { it?.toLongOrNull() ?: 0L }

    suspend fun setFeedSeen(millis: Long) = dao.putSetting(SettingEntity(KEY_FEED_SEEN, millis.toString()))

    /**
     * How many recipes were added since the last backup (export, or import of a backup file),
     * or null while that's fewer than [BACKUP_REMINDER_AFTER]. Photos only live on the phone.
     */
    fun observeBackupReminder(): Flow<Int?> =
        combine(dao.observeRecipeCount(), dao.observeSetting(KEY_BACKUP_MARK)) { count, mark ->
            val since = count - (mark?.toIntOrNull() ?: 0)
            since.takeIf { it >= BACKUP_REMINDER_AFTER }
        }

    /** Called after a backup (or "Later"): the reminder counts from [recipeCount] again. */
    suspend fun setBackupMark(recipeCount: Int) = dao.putSetting(SettingEntity(KEY_BACKUP_MARK, recipeCount.toString()))

    /** The first time: count from the recipes already there, so a new install isn't nagged at once. */
    suspend fun ensureBackupMark() {
        if (dao.observeSetting(KEY_BACKUP_MARK).first() == null) setBackupMark(recipeCount())
    }

    /** Emits whenever a recipe is added, changed or deleted. */
    fun observeChanges(): Flow<Pair<Int, Long>> =
        combine(dao.observeRecipeCount(), dao.observeLastUpdate()) { count, last -> count to last }

    suspend fun recipeCount(): Int = dao.observeRecipeCount().first()

    private fun RecipeFull.toRecipe() = Recipe(
        id = recipe.id,
        title = recipe.title,
        photoPath = photoStorage.resolvePhoto(recipe.photoPath),
        isFavorite = recipe.isFavorite,
        ingredients = ingredients.sortedBy { it.position }.map { Ingredient(it.quantity, it.unit, it.name) },
        steps = steps.sortedBy { it.position }.map { it.text },
        notes = recipe.notes,
        tags = tags.map { it.name }.sortedBy { it.lowercase() },
        createdAt = recipe.createdAt,
        servings = recipe.servings,
        totalMinutes = recipe.totalMinutes,
        updatedAt = recipe.updatedAt,
    )

    companion object {
        private const val KEY_VIEW_MODE = "view_mode"
        private const val KEY_SORT = "sort"
        private const val KEY_DARK_MODE = "dark_mode" // milestone 2, replaced by KEY_THEME
        private const val KEY_THEME = "theme"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_FEED_SEEN = "feed_seen"
        private const val KEY_BACKUP_MARK = "backup_mark"

        /** Remind about a backup after this many recipes were added since the last one. */
        const val BACKUP_REMINDER_AFTER = 10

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
