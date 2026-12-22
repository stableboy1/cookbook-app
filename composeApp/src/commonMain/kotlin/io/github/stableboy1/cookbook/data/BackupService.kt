package io.github.stableboy1.cookbook.data

import kotlin.time.Clock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Backup format. A backup is a .zip with `recipes.json` (this structure) and `photos/<n>.jpg`.
 * A plain .json file in the same structure (no photos) can be imported too, e.g. the demo recipes.
 */
@Serializable
data class BackupFile(
    val format: String = BackupService.FORMAT,
    val version: Int = 1,
    val recipes: List<BackupRecipe>,
)

@Serializable
data class BackupRecipe(
    val title: String,
    val favorite: Boolean = false,
    val ingredients: List<BackupIngredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val extraInfo: String = "",
    val tags: List<String> = emptyList(),
    /** Entry name inside the zip, e.g. "photos/3.jpg". */
    val photo: String? = null,
    /** When the recipe was first added (epoch milliseconds), so "Newest first" survives a restore. */
    val createdAt: Long? = null,
    val servings: Int? = null,
    /** Total time in minutes. */
    val minutes: Int? = null,
    val vegetarian: Boolean = false,
    /** Your own rating, 1 to 5 (not included when sharing one recipe). */
    val rating: Int? = null,
    /** 1 easy, 2 medium, 3 hard. */
    val difficulty: Int? = null,
    /** Names of the collections it is in (not included when sharing one recipe). */
    val collections: List<String> = emptyList(),
)

@Serializable
data class BackupIngredient(
    val quantity: String = "",
    val unit: String = "",
    val name: String = "",
)

data class ExportData(
    val json: String,
    /** Zip entry name -> photo file path on this device. */
    val photos: Map<String, String>,
    val recipeCount: Int,
)

data class ImportResult(val imported: Int, val skipped: Int)

class BackupService(private val repository: RecipeRepository) {

    /** All recipes, or only the one with [recipeId] (for sharing a single recipe). */
    suspend fun export(recipeId: Long? = null): ExportData {
        val recipes = if (recipeId == null) repository.getAllRecipes() else listOfNotNull(repository.getRecipe(recipeId))
        val photos = mutableMapOf<String, String>()
        val items = recipes.mapIndexed { index, recipe ->
            val photoEntry = recipe.photoPath?.let { path ->
                "photos/${index + 1}.jpg".also { photos[it] = path }
            }
            BackupRecipe(
                title = recipe.title,
                favorite = recipe.isFavorite && recipeId == null, // a shared recipe isn't the other person's favorite
                ingredients = recipe.ingredients.map { BackupIngredient(it.quantity, it.unit, it.name) },
                steps = recipe.steps,
                extraInfo = recipe.notes,
                tags = recipe.tags,
                photo = photoEntry,
                // A shared recipe is new for the person who receives it.
                createdAt = recipe.createdAt.takeIf { it > 0 && recipeId == null },
                servings = recipe.servings,
                minutes = recipe.totalMinutes,
                vegetarian = recipe.vegetarian,
                rating = recipe.myRating.takeIf { recipeId == null },
                difficulty = recipe.difficulty,
                collections = if (recipeId == null) recipe.collections.map { it.name } else emptyList(),
            )
        }
        if (recipeId == null) repository.setBackupMark(items.size)
        return ExportData(json.encodeToString(BackupFile.serializer(), BackupFile(recipes = items)), photos, items.size)
    }

    /** Called once the file is saved or handed to another app, so a failed backup doesn't count. */
    suspend fun backedUp() = repository.setLastBackup(Clock.System.now().toEpochMilliseconds())

    /**
     * Adds the recipes from [jsonText]. Recipes whose title was already in the cookbook are
     * skipped, so importing the same file twice doesn't create duplicates. Two recipes with the
     * same title inside one file are both added: a backup must give back everything it holds.
     * [importPhoto] turns a zip entry name into a saved photo path (or null).
     * Throws if the file isn't a valid backup.
     */
    suspend fun import(jsonText: String, importPhoto: suspend (String) -> String?): ImportResult {
        val backup = parse(jsonText)
        val existing = repository.getAllTitles().map { it.trim().lowercase() }.toSet()
        var imported = 0
        var skipped = 0
        for (item in backup.recipes) {
            val title = item.title.trim()
            if (title.isEmpty() || title.lowercase() in existing) {
                skipped++
                continue
            }
            val photoPath = item.photo?.let { importPhoto(it) }
            val newId = repository.saveRecipe(
                RecipeDraft(
                    id = 0,
                    title = title,
                    photoPath = photoPath,
                    ingredients = item.ingredients.map { Ingredient(it.quantity, it.unit, it.name) },
                    steps = item.steps,
                    notes = item.extraInfo,
                    tags = item.tags,
                    isFavorite = item.favorite,
                    createdAt = item.createdAt,
                    servings = item.servings,
                    totalMinutes = item.minutes,
                    vegetarian = item.vegetarian,
                    difficulty = item.difficulty,
                    myRating = item.rating,
                ),
            )
            if (item.collections.isNotEmpty()) repository.addToCollections(newId, item.collections)
            imported++
        }
        // Restoring a backup: those recipes are already safe in that file.
        if (backup.recipes.size > 1) repository.setBackupMark(repository.recipeCount())
        return ImportResult(imported, skipped)
    }

    /**
     * Saves a recipe a friend shared. Returns false (and removes [photoPath]) when you already
     * have a recipe with that title.
     */
    suspend fun importShared(
        title: String,
        ingredients: List<Ingredient>,
        steps: List<String>,
        notes: String,
        tags: List<String>,
        photoPath: String?,
        servings: Int? = null,
        totalMinutes: Int? = null,
        vegetarian: Boolean = false,
        difficulty: Int? = null,
    ): Boolean {
        val clean = title.trim()
        if (clean.isEmpty() || repository.getAllTitles().any { it.trim().equals(clean, ignoreCase = true) }) {
            photoPath?.let { repository.deletePhoto(it) }
            return false
        }
        repository.saveRecipe(
            RecipeDraft(
                0, clean, photoPath, ingredients, steps, notes, tags,
                servings = servings, totalMinutes = totalMinutes, vegetarian = vegetarian, difficulty = difficulty,
            ),
        )
        return true
    }

    /** Removes photos that were downloaded for a preview but not used. */
    suspend fun discardPhotos(paths: List<String>) = paths.forEach { repository.deletePhoto(it) }

    /** Saves recipes read from web pages or HTML files, skipping titles that already exist. */
    suspend fun importParsed(recipes: List<ParsedRecipe>): ImportResult {
        val existing = repository.getAllTitles().map { it.trim().lowercase() }.toMutableSet()
        var imported = 0
        var skipped = 0
        for (recipe in recipes) {
            val title = recipe.title.trim()
            if (title.isEmpty() || !existing.add(title.lowercase())) {
                recipe.photoPath?.let { repository.deletePhoto(it) }
                skipped++
                continue
            }
            repository.saveRecipe(
                RecipeDraft(
                    id = 0,
                    title = title,
                    photoPath = recipe.photoPath,
                    ingredients = recipe.ingredients.map(IngredientParser::parseLine),
                    steps = recipe.steps,
                    notes = recipe.notes,
                    tags = emptyList(),
                    servings = recipe.servings,
                    totalMinutes = recipe.totalMinutes,
                ),
            )
            imported++
        }
        return ImportResult(imported, skipped)
    }

    companion object {
        const val FORMAT = "seppes-cookbook"

        val json = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun parse(jsonText: String): BackupFile {
            val backup = json.decodeFromString(BackupFile.serializer(), jsonText)
            require(backup.format == FORMAT) { "Not a cookbook backup" }
            return backup
        }
    }
}
