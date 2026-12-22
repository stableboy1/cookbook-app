package io.github.stableboy1.cookbook.data

import io.github.stableboy1.cookbook.platform.PhotoStorage
import io.github.stableboy1.cookbook.platform.resolvePhoto
import io.github.stableboy1.cookbook.platform.storedPhoto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import io.github.stableboy1.cookbook.social.SharedIds
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.ExperimentalTime
import kotlin.time.TimeMark
import kotlin.time.TimeSource

data class Ingredient(val quantity: String, val unit: String, val name: String)

data class Tag(val id: Long, val name: String)

data class RecipeSummary(
    val id: Long,
    val title: String,
    val photoPath: String?,
    val isFavorite: Boolean,
    val tags: List<String>,
    val vegetarian: Boolean = false,
    val myRating: Int? = null,
    val difficulty: Int? = null,
    val totalMinutes: Int? = null,
)

data class RecipeCollection(val id: Long, val name: String, val recipeCount: Int = 0)

/** Everything Home can filter on. Empty = all recipes. */
data class RecipeFilter(
    val query: String = "",
    val favoritesOnly: Boolean = false,
    val tagIds: Set<Long> = emptySet(),
    val vegetarianOnly: Boolean = false,
    /** 0 = any rating, else at least this many stars. */
    val minRating: Int = 0,
    /** Empty = any difficulty, else one of these (1 easy, 2 medium, 3 hard). */
    val difficulties: Set<Int> = emptySet(),
    val collectionId: Long? = null,
    /** 0 = any time; 15, 30 or 60 = at most that many minutes; -1 = longer than an hour. */
    val maxTime: Int = 0,
) {
    /** How many filters are on, apart from the search text and the collection. */
    val count: Int get() = listOf(favoritesOnly, vegetarianOnly, minRating > 0, maxTime != 0).count { it } +
        tagIds.size + difficulties.size
}

/** A recipe planned on a calendar day ([day] = days since 1970-01-01). */
data class PlannedMeal(
    val id: Long,
    val day: Int,
    val recipeId: Long,
    val title: String,
    val photoPath: String?,
    val vegetarian: Boolean,
    val totalMinutes: Int? = null,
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
    val vegetarian: Boolean = false,
    val myRating: Int? = null,
    val difficulty: Int? = null,
    val collections: List<RecipeCollection> = emptyList(),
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
    val vegetarian: Boolean = false,
    val difficulty: Int? = null,
    /** Only for new recipes (a restored backup); the recipe page sets it otherwise. */
    val myRating: Int? = null,
)

/** Home layout. GRID3 = 3 small photos per row (older versions read it as GRID). */
enum class ViewMode { GRID, GRID3, LIST }

/** Light, dark, or follow the phone's setting (the default). */
enum class ThemeMode { LIGHT, DARK, SYSTEM }

/** App languages. English is the default. */
enum class AppLanguage(val code: String) { ENGLISH("en"), DUTCH("nl") }

/** Home screen order. Favorites first is the default. */
enum class RecipeSort { FAVORITES_FIRST, NEWEST_FIRST, A_TO_Z, BEST_RATED, QUICKEST }

class RecipeRepository(
    private val dao: RecipeDao,
    private val photoStorage: PhotoStorage,
) {
    /**
     * Recipes matching [query] that have all [tagIds] (and are favorites, if [favoritesOnly]).
     * The query is looked up in the title, ingredients, steps, extra info and tags, ignoring
     * accents; titles sort the same way ("Éclair" next to "Eclair", not after Z).
     */
    fun observeRecipes(filter: RecipeFilter, sort: RecipeSort): Flow<List<RecipeSummary>> {
        val tagIds = filter.tagIds
        val rows = dao.observeRecipes("", filter.favoritesOnly, tagIds.toList(), tagIds.size, 2)
        val searched = if (filter.query.isBlank()) {
            rows
        } else {
            combine(rows, dao.observeSearchText()) { list, texts ->
                val found = texts.filter { TextSearch.matches(it.text, filter.query) }.mapTo(HashSet()) { it.id }
                list.filter { it.recipe.id in found }
            }
        }
        val inCollection = filter.collectionId?.let { cid ->
            combine(searched, dao.observeCollectionRefs()) { list, refs ->
                val ids = refs.filter { it.collectionId == cid }.mapTo(HashSet()) { it.recipeId }
                list.filter { it.recipe.id in ids }
            }
        } ?: searched
        return inCollection.map { list ->
            val byTitle = compareBy<RecipeWithTags> { TextSearch.normalize(it.recipe.title) }
            list.filter { row ->
                val r = row.recipe
                (!filter.vegetarianOnly || r.vegetarian) &&
                    (filter.minRating == 0 || (r.myRating ?: 0) >= filter.minRating) &&
                    (filter.difficulties.isEmpty() || r.difficulty in filter.difficulties) &&
                    when {
                        filter.maxTime > 0 -> r.totalMinutes != null && r.totalMinutes <= filter.maxTime
                        filter.maxTime < 0 -> r.totalMinutes != null && r.totalMinutes > 60
                        else -> true
                    }
            }.sortedWith(
                when (sort) {
                    RecipeSort.FAVORITES_FIRST -> compareByDescending<RecipeWithTags> { it.recipe.isFavorite }.then(byTitle)
                    RecipeSort.NEWEST_FIRST -> compareByDescending<RecipeWithTags> { it.recipe.createdAt }.then(byTitle)
                    RecipeSort.A_TO_Z -> byTitle
                    RecipeSort.BEST_RATED -> compareByDescending<RecipeWithTags> { it.recipe.myRating ?: 0 }.then(byTitle)
                    RecipeSort.QUICKEST -> compareBy<RecipeWithTags> { it.recipe.totalMinutes ?: Int.MAX_VALUE }.then(byTitle)
                },
            ).map { it.toSummary() }
        }
    }

    private fun RecipeWithTags.toSummary() = RecipeSummary(
        id = recipe.id,
        title = recipe.title,
        photoPath = photoStorage.resolvePhoto(recipe.photoPath),
        isFavorite = recipe.isFavorite,
        tags = tags.map { it.name }.sortedBy { TextSearch.normalize(it) },
        vegetarian = recipe.vegetarian,
        myRating = recipe.myRating,
        difficulty = recipe.difficulty,
        totalMinutes = recipe.totalMinutes,
    )

    /** The recipe opened most recently, for "Continue with" on Home. */
    /** The recipe opened last, unless "Continue with" was closed after that (then it's back once another recipe opens). */
    fun observeLastOpened(): Flow<RecipeSummary?> =
        combine(dao.observeLastOpened(), dao.observeSetting(KEY_CONTINUE_CLOSED)) { r, closed ->
            val closedAt = closed?.toLongOrNull() ?: 0L
            r?.takeIf { (it.lastOpenedAt ?: 0L) > closedAt }
                ?.let { RecipeSummary(it.id, it.title, photoStorage.resolvePhoto(it.photoPath), it.isFavorite, emptyList(), it.vegetarian) }
        }

    @OptIn(ExperimentalTime::class)
    suspend fun closeContinue() = dao.putSetting(SettingEntity(KEY_CONTINUE_CLOSED, Clock.System.now().toEpochMilliseconds().toString()))

    @OptIn(ExperimentalTime::class)
    suspend fun markOpened(id: Long) = dao.setLastOpened(id, Clock.System.now().toEpochMilliseconds())

    suspend fun setRating(id: Long, rating: Int?) = dao.setRating(id, rating?.takeIf { it in 1..5 })

    suspend fun setVegetarian(id: Long, on: Boolean) = dao.setVegetarian(id, on)

    // ---- Collections ----

    fun observeCollections(): Flow<List<RecipeCollection>> =
        dao.observeCollections().map { list -> list.map { RecipeCollection(it.id, it.name, it.recipeCount) } }

    /** Creates the collection (or finds one with that name) and returns its id; null for a blank name. */
    @OptIn(ExperimentalTime::class)
    suspend fun createCollection(name: String): Long? {
        val clean = name.trim().replace(Regex("\\s+"), " ").takeIf { it.isNotEmpty() } ?: return null
        return dao.findCollection(clean)?.id
            ?: dao.insertCollection(CollectionEntity(name = clean, createdAt = Clock.System.now().toEpochMilliseconds()))
    }

    /** Renames; false when another collection already has that name. */
    suspend fun renameCollection(id: Long, name: String): Boolean {
        val clean = name.trim().replace(Regex("\\s+"), " ").takeIf { it.isNotEmpty() } ?: return false
        val other = dao.findCollection(clean)
        if (other != null && other.id != id) return false
        dao.renameCollection(id, clean)
        return true
    }

    suspend fun deleteCollection(id: Long) = dao.deleteCollection(id)

    suspend fun setInCollection(recipeId: Long, collectionId: Long, inIt: Boolean) {
        if (inIt) dao.insertCollectionRefs(listOf(RecipeCollectionCrossRef(recipeId, collectionId)))
        else dao.deleteCollectionRef(recipeId, collectionId)
    }

    suspend fun addToCollections(recipeId: Long, names: List<String>) {
        for (name in names) createCollection(name)?.let { setInCollection(recipeId, it, true) }
    }

    // ---- Calendar ----

    fun observePlanned(fromDay: Int, toDay: Int): Flow<List<PlannedMeal>> = dao.observePlanned(fromDay, toDay).map { rows ->
        rows.map { PlannedMeal(it.id, it.day, it.recipeId, it.title, photoStorage.resolvePhoto(it.photoPath), it.vegetarian, it.totalMinutes) }
    }

    suspend fun plan(recipeId: Long, day: Int) {
        dao.insertPlanned(PlannedMealEntity(day = day, recipeId = recipeId))
    }

    suspend fun unplan(mealId: Long) = dao.deletePlanned(mealId)

    suspend fun movePlanned(mealId: Long, day: Int) = dao.movePlanned(mealId, day)

    suspend fun swapPlanned(a: PlannedMeal, b: PlannedMeal) = dao.swapPlanned(a.id, a.day, b.id, b.day)

    /** A week menu: the recipes on [firstDay], the day after, and so on. */
    suspend fun planDays(recipeIds: List<Long>, firstDay: Int) =
        dao.insertPlannedAll(recipeIds.mapIndexed { i, id -> PlannedMealEntity(day = firstDay + i, recipeId = id) })

    fun observeRecipe(id: Long): Flow<Recipe?> = dao.observeRecipe(id).map { it?.toRecipe() }

    private var ahead: Pair<Recipe, TimeMark>? = null

    /** Reads a recipe that is probably about to be opened. */
    suspend fun readAhead(id: Long) {
        ahead = getRecipe(id)?.let { it to TimeSource.Monotonic.markNow() }
    }

    /** The recipe from [readAhead], only if it was read just now. */
    fun takeReadAhead(id: Long): Recipe? =
        ahead?.takeIf { (recipe, read) -> recipe.id == id && read.elapsedNow() < 2.seconds }?.first.also { ahead = null }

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
                vegetarian = draft.vegetarian,
                difficulty = draft.difficulty?.takeIf { it in 1..3 },
                myRating = draft.myRating?.takeIf { it in 1..5 },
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

    /** Swaps a recipe's photo (from the recipe page); the old file is removed. */
    suspend fun replacePhoto(id: Long, newPath: String) {
        val old = photoStorage.resolvePhoto(dao.getRecipeRow(id)?.photoPath)
        dao.setPhotoPath(id, photoStorage.storedPhoto(newPath))
        if (old != null && old != newPath) photoStorage.delete(old)
    }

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
        // The photo of an unsaved recipe stays too.
        getDraft()?.photoPath?.let { keep += it.substringAfterLast('/') }
        photoStorage.cleanUp(keep)
    }

    // ---- Shopping list ----

    fun observeShopping(): Flow<List<ShoppingItemEntity>> = dao.observeShopping()

    /** Adds a recipe's ingredients (scaled by [scale]); free-text lines are split into amount and name. */
    @OptIn(ExperimentalTime::class)
    suspend fun addToShopping(recipeId: Long, scale: Double = 1.0) {
        val recipe = getRecipe(recipeId) ?: return
        val now = Clock.System.now().toEpochMilliseconds()
        val metric = observeShoppingMetric().first()
        dao.insertShopping(recipe.ingredients.filter { it.name.isNotBlank() }.map { original ->
            val parsed = if (original.quantity.isBlank() && original.unit.isBlank()) IngredientParser.parseLine(original.name) else original
            // Converted amounts are already scaled (cups only ever become ml).
            val converted = if (metric) UnitConverter.convert(parsed, scale) else null
            val i = converted ?: parsed
            ShoppingItemEntity(
                quantity = if (converted != null) i.quantity else QuantityScaler.scale(i.quantity, scale),
                unit = i.unit,
                name = i.name,
                recipeId = recipe.id,
                recipeTitle = recipe.title,
                createdAt = now,
            )
        })
    }

    /** A typed line ("2 l milk"). */
    @OptIn(ExperimentalTime::class)
    suspend fun addShoppingText(text: String) {
        val line = text.trim().takeIf { it.isNotEmpty() } ?: return
        val i = IngredientParser.parseLine(line)
        dao.insertShopping(listOf(ShoppingItemEntity(quantity = i.quantity, unit = i.unit, name = i.name, createdAt = Clock.System.now().toEpochMilliseconds())))
    }

    /**
     * A line corrected by hand: its items become one typed line ("3 onions"). It stays with
     * the first recipe it was for, so removing that recipe still removes it.
     */
    @OptIn(ExperimentalTime::class)
    suspend fun replaceShopping(old: List<ShoppingItemEntity>, text: String) {
        val line = text.trim().takeIf { it.isNotEmpty() } ?: return
        val i = IngredientParser.parseLine(line)
        val first = old.firstOrNull()
        dao.deleteShopping(old.map { it.id })
        dao.insertShopping(listOf(ShoppingItemEntity(
            quantity = i.quantity, unit = i.unit, name = i.name,
            recipeId = first?.recipeId, recipeTitle = first?.recipeTitle,
            checked = first?.checked ?: false,
            createdAt = first?.createdAt ?: Clock.System.now().toEpochMilliseconds(),
        )))
    }

    suspend fun setShoppingChecked(ids: List<Long>, checked: Boolean) = dao.setShoppingChecked(ids, checked)

    suspend fun deleteShopping(ids: List<Long>) = dao.deleteShopping(ids)

    /** Undo: puts removed items back as they were. */
    suspend fun restoreShopping(items: List<ShoppingItemEntity>) = dao.insertShopping(items)

    suspend fun removeRecipeFromShopping(recipeId: Long) = dao.deleteShoppingOfRecipe(recipeId)

    suspend fun clearCheckedShopping() = dao.deleteCheckedShopping()

    suspend fun clearShopping() = dao.deleteAllShopping()

    // ---- Unsaved draft of the add/edit screen ----

    private val draftJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    fun observeDraft(): Flow<EditDraft?> = dao.observeSetting(KEY_EDIT_DRAFT).map { value ->
        value?.takeIf { it.isNotBlank() }?.let { runCatching { draftJson.decodeFromString(EditDraft.serializer(), it) }.getOrNull() }
    }

    suspend fun getDraft(): EditDraft? = observeDraft().first()

    suspend fun saveDraft(draft: EditDraft) =
        dao.putSetting(SettingEntity(KEY_EDIT_DRAFT, draftJson.encodeToString(EditDraft.serializer(), draft)))

    suspend fun clearDraft() = dao.putSetting(SettingEntity(KEY_EDIT_DRAFT, ""))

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

    /** Kitchen timer: the alarm sound is off by default, vibration on. */
    fun observeTimerSound(): Flow<Boolean> = dao.observeSetting(KEY_TIMER_SOUND).map { it == "true" }

    suspend fun setTimerSound(on: Boolean) = dao.putSetting(SettingEntity(KEY_TIMER_SOUND, on.toString()))

    fun observeTimerVibrate(): Flow<Boolean> = dao.observeSetting(KEY_TIMER_VIBRATE).map { it != "false" }

    suspend fun setTimerVibrate(on: Boolean) = dao.putSetting(SettingEntity(KEY_TIMER_VIBRATE, on.toString()))

    /** Push notifications on this device (off until turned on in Settings). */
    fun observePushEnabled(): Flow<Boolean> = dao.observeSetting(KEY_PUSH).map { it == "true" }

    suspend fun setPushEnabled(on: Boolean) = dao.putSetting(SettingEntity(KEY_PUSH, on.toString()))

    /** Shopping list: American amounts (cups, oz, lb) become metric when added. On by default. */
    /** Text size on the recipe page (and cooking mode): "small", "normal" (default) or "large". */
    fun observeRecipeTextSize(): Flow<String> = dao.observeSetting(KEY_RECIPE_TEXT_SIZE).map { it ?: "normal" }

    suspend fun setRecipeTextSize(size: String) = dao.putSetting(SettingEntity(KEY_RECIPE_TEXT_SIZE, size))

    fun observeShoppingMetric(): Flow<Boolean> = dao.observeSetting(KEY_SHOPPING_METRIC).map { it != "false" }

    suspend fun setShoppingMetric(on: Boolean) = dao.putSetting(SettingEntity(KEY_SHOPPING_METRIC, on.toString()))

    /** "Plan" on a recipe: show a week (default) or a month. */
    fun observePlanPickerWeek(): Flow<Boolean> = dao.observeSetting(KEY_PLAN_PICKER_WEEK).map { it != "false" }

    suspend fun setPlanPickerWeek(on: Boolean) = dao.putSetting(SettingEntity(KEY_PLAN_PICKER_WEEK, on.toString()))

    fun observeLanguage(): Flow<AppLanguage> = dao.observeSetting(KEY_LANGUAGE).map { value ->
        AppLanguage.entries.firstOrNull { it.code == value } ?: AppLanguage.ENGLISH
    }

    suspend fun setLanguage(language: AppLanguage) = dao.putSetting(SettingEntity(KEY_LANGUAGE, language.code))

    /** When you last looked at the Feed (ms), for the "new posts" dot. */
    fun observeFeedSeen(): Flow<Long> = dao.observeSetting(KEY_FEED_SEEN).map { it?.toLongOrNull() ?: 0L }

    suspend fun setFeedSeen(millis: Long) = dao.putSetting(SettingEntity(KEY_FEED_SEEN, millis.toString()))

    /**
     * The newest message or recipe you have seen in each chat (friend id to ms), for the unread
     * numbers. "*" is where counting started. Null the first time: everything so far counts as seen.
     */
    fun observeChatsSeen(): Flow<Map<String, Long>?> = dao.observeSetting(KEY_CHATS_SEEN).map { saved ->
        saved?.split(';')?.mapNotNull { part ->
            part.substringAfter('=', "").toLongOrNull()?.let { part.substringBefore('=') to it }
        }?.toMap()
    }

    suspend fun setChatsSeen(seen: Map<String, Long>) =
        dao.putSetting(SettingEntity(KEY_CHATS_SEEN, seen.entries.joinToString(";") { "${it.key}=${it.value}" }))

    /** The welcome tour shows once, in a new (empty) cookbook; null until known. */
    fun observeShowWelcome(): Flow<Boolean> =
        combine(dao.observeSetting(KEY_WELCOME_SEEN), dao.observeRecipeCount()) { seen, count -> seen == null && count == 0 }

    suspend fun setWelcomeSeen() = dao.putSetting(SettingEntity(KEY_WELCOME_SEEN, "true"))

    /** The newest "What's new" note this cookbook has seen (0 = none yet); null while new (welcome tour pending). */
    fun observeWhatsNewSeen(): Flow<Int?> =
        combine(dao.observeSetting(KEY_WHATS_NEW), observeShowWelcome()) { seen, welcome ->
            if (welcome) null else seen?.toIntOrNull() ?: 0
        }

    /** The email of a new account still waiting for its confirmation mail ("" = none), so the code screen survives a restart. */
    fun observePendingSignUpEmail(): Flow<String> = dao.observeSetting(KEY_PENDING_SIGN_UP).map { it.orEmpty() }

    suspend fun setPendingSignUpEmail(email: String) = dao.putSetting(SettingEntity(KEY_PENDING_SIGN_UP, email))

    /** This device's number among your devices that share recipes: random, made once (see SharedIds). */
    suspend fun sharingDevice(): Long =
        dao.observeSetting(KEY_SHARING_DEVICE).first()?.toLongOrNull()?.takeIf { it in 1..SharedIds.MAX_DEVICE }
            ?: Random.nextLong(1, SharedIds.MAX_DEVICE + 1).also { dao.putSetting(SettingEntity(KEY_SHARING_DEVICE, it.toString())) }

    /** The update pop-up's "Later": which build, and when (millis); (0, 0) when never. */
    suspend fun updateSnooze(): Pair<Int, Long> {
        val v = dao.observeSetting(KEY_UPDATE_SNOOZE).first().orEmpty()
        return (v.substringBefore(':').toIntOrNull() ?: 0) to (v.substringAfter(':', "").toLongOrNull() ?: 0L)
    }

    suspend fun setUpdateSnooze(build: Int, at: Long) = dao.putSetting(SettingEntity(KEY_UPDATE_SNOOZE, "$build:$at"))

    /** Aisles moved by hand on this device: item name key (see [ShoppingList.nameKey]) → aisle. */
    fun observeAisleMoves(): Flow<Map<String, Aisle>> = dao.observeSetting(KEY_AISLE_MOVES).map { parseAisles(it) }

    suspend fun setAisleMove(nameKey: String, aisle: Aisle) {
        val moves = parseAisles(dao.observeSetting(KEY_AISLE_MOVES).first()) + (nameKey to aisle)
        dao.putSetting(SettingEntity(KEY_AISLE_MOVES, formatAisles(moves)))
    }

    /** Aisles agreed on by Yummi users (downloaded now and then). */
    fun observeSharedAisles(): Flow<Map<String, Aisle>> = dao.observeSetting(KEY_AISLE_SHARED).map { parseAisles(it) }

    /** When the shared aisles were last downloaded (millis), 0 = never. */
    suspend fun sharedAislesAt(): Long = dao.observeSetting(KEY_AISLE_SHARED_AT).first()?.toLongOrNull() ?: 0L

    suspend fun setSharedAisles(aisles: Map<String, Aisle>, at: Long) {
        dao.putSetting(SettingEntity(KEY_AISLE_SHARED, formatAisles(aisles)))
        dao.putSetting(SettingEntity(KEY_AISLE_SHARED_AT, at.toString()))
    }

    private fun parseAisles(text: String?): Map<String, Aisle> =
        text.orEmpty().lineSequence().mapNotNull { line ->
            val key = line.substringBefore('\t')
            val aisle = runCatching { Aisle.valueOf(line.substringAfter('\t', "")) }.getOrNull()
            if (key.isBlank() || aisle == null) null else key to aisle
        }.toMap()

    private fun formatAisles(map: Map<String, Aisle>): String =
        map.entries.joinToString("\n") { (k, a) -> k.replace('\t', ' ').replace('\n', ' ') + "\t" + a.name }

    suspend fun setWhatsNewSeen(id: Int) = dao.putSetting(SettingEntity(KEY_WHATS_NEW, id.toString()))

    /** How often a recipe was cooked to the end in cooking mode (kept with the settings, no schema change). */
    fun observeTimesCooked(recipeId: Long): Flow<Int> =
        dao.observeSetting(KEY_COOKED_PREFIX + recipeId).map { it?.toIntOrNull() ?: 0 }

    suspend fun addTimeCooked(recipeId: Long): Int {
        val now = (dao.observeSetting(KEY_COOKED_PREFIX + recipeId).first()?.toIntOrNull() ?: 0) + 1
        dao.putSetting(SettingEntity(KEY_COOKED_PREFIX + recipeId, now.toString()))
        return now
    }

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

    /** When a backup was last saved or sent from this device (ms), or null if never (or before this was kept). */
    fun observeLastBackup(): Flow<Long?> = dao.observeSetting(KEY_LAST_BACKUP).map { it?.toLongOrNull() }

    suspend fun setLastBackup(millis: Long) = dao.putSetting(SettingEntity(KEY_LAST_BACKUP, millis.toString()))

    /** The first time: count from the recipes already there, so a new install isn't nagged at once. */
    suspend fun ensureBackupMark() {
        if (dao.observeSetting(KEY_BACKUP_MARK).first() == null) setBackupMark(recipeCount())
    }

    /** Emits whenever a recipe is added, changed or deleted. */
    fun observeChanges(): Flow<Pair<Int, Long>> =
        combine(dao.observeRecipeCount(), dao.observeLastUpdate()) { count, last -> count to last }

    fun observeRecipeCount(): Flow<Int> = dao.observeRecipeCount()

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
        vegetarian = recipe.vegetarian,
        myRating = recipe.myRating,
        difficulty = recipe.difficulty,
        collections = collections.map { RecipeCollection(it.id, it.name) }.sortedBy { TextSearch.normalize(it.name) },
    )

    companion object {
        private const val KEY_VIEW_MODE = "view_mode"
        private const val KEY_SORT = "sort"
        private const val KEY_DARK_MODE = "dark_mode" // milestone 2, replaced by KEY_THEME
        private const val KEY_THEME = "theme"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_TIMER_SOUND = "timer_sound"
        private const val KEY_EDIT_DRAFT = "edit_draft"
        private const val KEY_TIMER_VIBRATE = "timer_vibrate"
        private const val KEY_PUSH = "push_notifications"
        private const val KEY_PLAN_PICKER_WEEK = "plan_picker_week"
        private const val KEY_SHOPPING_METRIC = "shopping_metric"
        private const val KEY_PENDING_SIGN_UP = "pending_sign_up_email"
        private const val KEY_SHARING_DEVICE = "sharing_device"
        private const val KEY_UPDATE_SNOOZE = "update_snooze"
        private const val KEY_AISLE_MOVES = "aisle_moves"
        private const val KEY_AISLE_SHARED = "aisle_shared"
        private const val KEY_AISLE_SHARED_AT = "aisle_shared_at"
        private const val KEY_RECIPE_TEXT_SIZE = "recipe_text_size"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_FEED_SEEN = "feed_seen"
        private const val KEY_CHATS_SEEN = "chats_seen"
        private const val KEY_WELCOME_SEEN = "welcome_seen"
        private const val KEY_WHATS_NEW = "whats_new_seen"
        private const val KEY_COOKED_PREFIX = "cooked_"
        private const val KEY_CONTINUE_CLOSED = "continue_closed"
        private const val KEY_BACKUP_MARK = "backup_mark"
        private const val KEY_LAST_BACKUP = "last_backup"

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
