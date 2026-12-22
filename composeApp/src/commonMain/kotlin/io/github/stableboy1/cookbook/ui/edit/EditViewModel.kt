package io.github.stableboy1.cookbook.ui.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.data.Ingredient
import io.github.stableboy1.cookbook.data.IngredientParser
import io.github.stableboy1.cookbook.data.RecipeDraft
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.data.TagSuggester
import io.github.stableboy1.cookbook.data.CaptionParser
import io.github.stableboy1.cookbook.platform.downloadPhoto
import io.github.stableboy1.cookbook.platform.fetchVideoCaption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import io.github.stableboy1.cookbook.data.EditDraft
import io.github.stableboy1.cookbook.data.DraftIngredient
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class IngredientRow(val key: Long, val quantity: String = "", val unit: String = "", val name: String = "")

data class StepRow(val key: Long, val text: String = "")

enum class VideoStatus { NONE, READING, FILLED, CAPTION_ONLY, NOT_FOUND }

class EditViewModel(
    private val repository: RecipeRepository,
    private val recipeId: Long,
    initialStep: Int = 0,
) : ViewModel() {

    val isNew = recipeId == 0L

    var loading by mutableStateOf(!isNew)
        private set
    var missing by mutableStateOf(false)
        private set
    var step by mutableIntStateOf(initialStep.coerceIn(0, LAST_STEP))
        private set
    var title by mutableStateOf("")
        private set
    var titleError by mutableStateOf(false)
        private set
    var photoPath by mutableStateOf<String?>(null)
        private set
    var tagInput by mutableStateOf("")
        private set
    var notes by mutableStateOf("")
        private set
    var servings by mutableStateOf("")
        private set
    var minutes by mutableStateOf("")
        private set
    var vegetarian by mutableStateOf(false)
        private set
    /** null = not set, 1 easy, 2 medium, 3 hard. */
    var difficulty by mutableStateOf<Int?>(null)
        private set

    /** Ingredients typed as one line each ("2 cloves of garlic, crushed") instead of amount/unit/name. */
    var freeTextIngredients by mutableStateOf(false)
        private set
    var hasChanges by mutableStateOf(false)
        private set
    var saving by mutableStateOf(false)
        private set

    /** Saved: the Save button shows a tick for a moment before the screen closes. */
    var justSaved by mutableStateOf(false)
        private set

    /** Key of a newly added row that should get keyboard focus. */
    var focusRowKey by mutableStateOf<Long?>(null)
        private set

    val ingredients = mutableStateListOf<IngredientRow>()
    val steps = mutableStateListOf<StepRow>()
    val tags = mutableStateListOf<String>()

    val knownTags: StateFlow<List<String>> =
        repository.observeAllTagNames().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Your other recipes' words and tags, for tag suggestions (read once). */
    private var cookbookForTags by mutableStateOf<List<TagSuggester.Known>>(emptyList())

    /** Tags that fit this recipe, from your own cookbook (see [TagSuggester]). */
    val suggestedTags: List<String>
        get() = TagSuggester.suggest(title, ingredients.map { it.name }, tags, cookbookForTags)

    private var nextKey = 1L
    private var originalPhoto: String? = null
    private val newPhotos = mutableListOf<String>()
    private var saved = false

    /** True when unsaved changes from last time were brought back (the screen says so once). */
    var restoredDraft by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            cookbookForTags = runCatching {
                repository.getAllRecipes().filter { it.id != recipeId && it.tags.isNotEmpty() }.map(TagSuggester::known)
            }.getOrDefault(emptyList())
        }
        if (isNew) {
            addEmptyRows()
            val start = prefill
            prefill = null
            viewModelScope.launch {
                restoreDraft()
                // A video shared from TikTok/Instagram/YouTube: keep the link, fill in from its caption.
                start?.let { fillFrom(it) }
            }
        } else {
            viewModelScope.launch {
                val recipe = repository.getRecipe(recipeId)
                if (recipe == null) {
                    missing = true
                } else {
                    title = recipe.title
                    photoPath = recipe.photoPath
                    originalPhoto = recipe.photoPath
                    ingredients.addAll(recipe.ingredients.map { IngredientRow(newKey(), it.quantity, it.unit, it.name) })
                    steps.addAll(recipe.steps.map { StepRow(newKey(), it) })
                    tags.addAll(recipe.tags)
                    notes = recipe.notes
                    servings = recipe.servings?.toString().orEmpty()
                    minutes = recipe.totalMinutes?.toString().orEmpty()
                    vegetarian = recipe.vegetarian
                    difficulty = recipe.difficulty
                    freeTextIngredients = recipe.ingredients.isNotEmpty() &&
                        recipe.ingredients.all { it.quantity.isBlank() && it.unit.isBlank() }
                    addEmptyRows()
                    restoreDraft()
                }
                loading = false
            }
        }
    }

    /** Fills in what's still empty from a video or scanned cookbook pages. */
    private suspend fun fillFrom(start: Prefill) {
        if (start.link.isNotBlank()) {
            // Keep the link, fill in from the video's caption.
            startFromVideo(start)
        } else {
            // Fill in from the pages' text; the page can be the photo.
            if (start.scanText.isNotBlank()) applyCaption(start.scanText)
            start.scanPhoto?.let { photo -> if (photoPath == null) setPhoto(photo) }
        }
    }

    /** "From a link" on this page turned out to be a video. */
    fun fillFromVideo(link: String) {
        viewModelScope.launch { fillFrom(Prefill(link, "")) }
    }

    /** Back from "Scan a page": fill in this page from what was read. */
    fun takeScan() {
        val scan = scanned ?: return
        scanned = null
        viewModelScope.launch { fillFrom(scan) }
    }

    private fun newKey() = nextKey++

    private fun addEmptyRows() {
        if (ingredients.isEmpty()) ingredients.add(IngredientRow(newKey()))
        if (steps.isEmpty()) steps.add(StepRow(newKey()))
    }

    private var draftJob: Job? = null

    private fun changed() {
        hasChanges = true
        // Saved a moment after typing stops, so nothing is lost if Android closes the app.
        draftJob?.cancel()
        draftJob = viewModelScope.launch {
            delay(700)
            if (!saved) repository.saveDraft(toDraft())
        }
    }

    private fun toDraft() = EditDraft(
        recipeId = recipeId,
        title = title,
        photoPath = photoPath,
        ingredients = ingredients.filter { it.quantity.isNotBlank() || it.name.isNotBlank() }
            .map { DraftIngredient(it.quantity, it.unit, it.name) },
        steps = steps.map { it.text }.filter { it.isNotBlank() },
        notes = notes,
        tags = tags.toList(),
        servings = servings,
        minutes = minutes,
        vegetarian = vegetarian,
        difficulty = difficulty,
        freeText = freeTextIngredients,
        step = step,
    )

    /** Brings back the unsaved draft of this same recipe (or of a new one), if there is one. */
    private suspend fun restoreDraft() {
        val d = repository.getDraft() ?: return
        if (d.recipeId != recipeId) return
        title = d.title
        if (d.photoPath != null && d.photoPath != photoPath) {
            photoPath = d.photoPath
            if (d.photoPath != originalPhoto) newPhotos.add(d.photoPath)
        }
        ingredients.clear()
        ingredients.addAll(d.ingredients.map { IngredientRow(newKey(), it.quantity, it.unit, it.name) })
        steps.clear()
        steps.addAll(d.steps.map { StepRow(newKey(), it) })
        tags.clear()
        tags.addAll(d.tags)
        notes = d.notes
        servings = d.servings
        minutes = d.minutes
        vegetarian = d.vegetarian
        difficulty = d.difficulty
        freeTextIngredients = d.freeText
        step = d.step.coerceIn(0, LAST_STEP)
        addEmptyRows()
        hasChanges = true
        restoredDraft = true
    }

    fun draftNoticeShown() {
        restoredDraft = false
    }

    fun goToStep(index: Int) {
        step = index.coerceIn(0, LAST_STEP)
    }

    fun updateTitle(value: String) {
        title = value
        if (value.isNotBlank()) titleError = false
        changed()
    }

    /** The photo being framed (pan and zoom), or null. */
    var adjustingPhoto by mutableStateOf<String?>(null)
        private set

    /** A new photo: use it, and let the user frame it right away. */
    fun onPhotoPicked(path: String) {
        setPhoto(path)
        adjustingPhoto = path
    }

    fun adjustPhoto() {
        adjustingPhoto = photoPath
    }

    /** [croppedPath] is the framed copy, or null to keep the photo as it is. */
    fun onPhotoAdjusted(croppedPath: String?) {
        adjustingPhoto = null
        if (croppedPath != null) setPhoto(croppedPath)
    }

    private fun setPhoto(path: String) {
        newPhotos.add(path)
        val previous = photoPath
        photoPath = path
        if (previous != null && previous != originalPhoto) deleteFile(previous)
        changed()
    }

    fun removePhoto() {
        val previous = photoPath ?: return
        photoPath = null
        if (previous != originalPhoto) deleteFile(previous)
        changed()
    }

    fun updateIngredient(row: IngredientRow) {
        val index = ingredients.indexOfFirst { it.key == row.key }
        if (index >= 0) {
            ingredients[index] = row
            changed()
        }
    }

    fun updateFreeTextIngredients(enabled: Boolean) {
        if (enabled == freeTextIngredients) return
        if (enabled) {
            // "200" "gr" "flour" -> "200 gr flour"
            for (i in ingredients.indices) {
                val row = ingredients[i]
                val line = listOf(row.quantity, row.unit, row.name).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
                ingredients[i] = row.copy(quantity = "", unit = "", name = line)
            }
        }
        // Back to amount/unit/name: the text stays in the name field.
        freeTextIngredients = enabled
        changed()
    }

    fun updateVegetarian(value: Boolean) {
        vegetarian = value
        changed()
    }

    /** Tapping the chosen level again clears it. */
    fun updateDifficulty(level: Int) {
        difficulty = if (difficulty == level) null else level
        changed()
    }

    fun updateServings(value: String) {
        servings = value.filter { it.isDigit() }.take(3)
        changed()
    }

    fun updateMinutes(value: String) {
        minutes = value.filter { it.isDigit() }.take(4)
        changed()
    }

    fun updateNotes(value: String) {
        notes = value
        changed()
    }

    /** Adds an empty row at the end, or right after the row [afterKey] (in between two filled rows). */
    fun addIngredient(afterKey: Long? = null) {
        val row = IngredientRow(newKey())
        val index = ingredients.indexOfFirst { it.key == afterKey }
        if (index >= 0) ingredients.add(index + 1, row) else ingredients.add(row)
        focusRowKey = row.key
    }

    /** Adds a pasted list (one ingredient per line), replacing empty rows. */
    fun pasteIngredients(text: String) {
        val parsed = IngredientParser.parse(text, structured = !freeTextIngredients)
        if (parsed.isEmpty()) return
        ingredients.removeAll { it.quantity.isBlank() && it.unit.isBlank() && it.name.isBlank() }
        ingredients.addAll(parsed.map { IngredientRow(newKey(), it.quantity, it.unit, it.name) })
        changed()
    }

    /** Text with line breaks pasted into one row's field: split it into one row per line. */
    fun pasteIntoRow(key: Long, text: String) {
        val index = ingredients.indexOfFirst { it.key == key }
        if (index < 0) return
        val row = ingredients[index]
        val parsed = if (freeTextIngredients) {
            IngredientParser.parse(text, structured = false)
        } else {
            // The first line belongs to this row's own amount and unit.
            IngredientParser.lines(text).mapIndexed { i, line ->
                if (i == 0 && (row.quantity.isNotBlank() || row.unit.isNotBlank())) {
                    Ingredient(row.quantity, row.unit, line)
                } else {
                    IngredientParser.parseLine(line)
                }
            }
        }
        ingredients.removeAt(index)
        ingredients.addAll(index, parsed.map { IngredientRow(newKey(), it.quantity, it.unit, it.name) })
        if (ingredients.isEmpty()) ingredients.add(IngredientRow(newKey()))
        changed()
    }

    /** The video this new recipe comes from, or null. */
    var videoLink by mutableStateOf<String?>(null)
        private set
    var videoStatus by mutableStateOf(VideoStatus.NONE)
        private set

    /** The video's cover picture (a link): downloaded only when the user taps "Use video cover". */
    var videoCover by mutableStateOf<String?>(null)
        private set
    var coverLoading by mutableStateOf(false)
        private set
    var coverFailed by mutableStateOf(false)
        private set

    private suspend fun startFromVideo(start: Prefill) {
        videoLink = start.link
        if (start.link !in notes) notes = if (notes.isBlank()) start.link else notes + "\n\n" + start.link
        if (start.sharedText.isNotBlank()) applyCaption(start.sharedText)
        videoStatus = VideoStatus.READING
        val info = fetchVideoCaption(start.link)
        if (info != null && info.caption.isNotBlank()) applyCaption(info.caption)
        videoCover = info?.coverUrl
        videoStatus = when {
            ingredients.any { it.name.isNotBlank() } || steps.any { it.text.isNotBlank() } -> VideoStatus.FILLED
            info != null && info.caption.isNotBlank() -> VideoStatus.CAPTION_ONLY
            else -> VideoStatus.NOT_FOUND
        }
        changed()
    }

    /**
     * Fills in the recipe from a video caption (read from the video, or pasted). Only empty
     * fields are filled, so nothing typed is overwritten; the rest of the text goes to extra info.
     */
    fun applyCaption(text: String) {
        val parsed = CaptionParser.parse(text)
        if (title.isBlank() && parsed.title.isNotBlank()) title = parsed.title
        if (parsed.ingredients.isNotEmpty() && ingredients.all { it.quantity.isBlank() && it.name.isBlank() }) {
            ingredients.clear()
            ingredients.addAll(
                parsed.ingredients.map {
                    if (freeTextIngredients) {
                        IngredientRow(newKey(), name = listOf(it.quantity, it.unit, it.name).filter(String::isNotBlank).joinToString(" "))
                    } else {
                        IngredientRow(newKey(), it.quantity, it.unit, it.name)
                    }
                },
            )
        }
        if (parsed.steps.isNotEmpty() && steps.all { it.text.isBlank() }) {
            steps.clear()
            steps.addAll(parsed.steps.map { StepRow(newKey(), it) })
        }
        if (parsed.notes.isNotBlank() && parsed.notes !in notes) {
            notes = if (notes.isBlank()) parsed.notes else notes + "\n\n" + parsed.notes
        }
        if (videoStatus == VideoStatus.NOT_FOUND || videoStatus == VideoStatus.CAPTION_ONLY) {
            if (ingredients.any { it.name.isNotBlank() } || steps.any { it.text.isNotBlank() }) videoStatus = VideoStatus.FILLED
        }
        changed()
    }

    /** Downloads the video's cover and uses it as the photo (only on tap). */
    fun useVideoCover() {
        val url = videoCover ?: return
        if (coverLoading) return
        coverLoading = true
        coverFailed = false
        viewModelScope.launch {
            val path = try {
                downloadPhoto(url)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            coverLoading = false
            if (path != null) {
                videoCover = null
                setPhoto(path)
            } else {
                coverFailed = true
            }
        }
    }

    /** Moves a row one place up ([delta] -1) or down (+1). */
    fun moveIngredient(key: Long, delta: Int) {
        val from = ingredients.indexOfFirst { it.key == key }
        val to = from + delta
        if (from < 0 || to !in ingredients.indices) return
        ingredients.add(to, ingredients.removeAt(from))
        changed()
    }

    fun moveStep(key: Long, delta: Int) {
        val from = steps.indexOfFirst { it.key == key }
        val to = from + delta
        if (from < 0 || to !in steps.indices) return
        steps.add(to, steps.removeAt(from))
        changed()
    }

    fun removeIngredient(key: Long) {
        ingredients.removeAll { it.key == key }
        if (ingredients.isEmpty()) ingredients.add(IngredientRow(newKey()))
        changed()
    }

    fun updateStep(row: StepRow) {
        val index = steps.indexOfFirst { it.key == row.key }
        if (index >= 0) {
            steps[index] = row
            changed()
        }
    }

    /** Adds an empty step at the end, or right after the step [afterKey] (in between two filled steps). */
    fun addStep(afterKey: Long? = null) {
        val row = StepRow(newKey())
        val index = steps.indexOfFirst { it.key == afterKey }
        if (index >= 0) steps.add(index + 1, row) else steps.add(row)
        focusRowKey = row.key
    }

    fun removeStep(key: Long) {
        steps.removeAll { it.key == key }
        if (steps.isEmpty()) steps.add(StepRow(newKey()))
        changed()
    }

    fun requestFocus(key: Long) {
        focusRowKey = key
    }

    fun onFocusHandled() {
        focusRowKey = null
    }

    fun updateTagInput(value: String) {
        // A typed comma also completes a tag.
        if (value.contains(',')) {
            value.split(',').dropLast(1).forEach { addTag(it) }
            tagInput = value.substringAfterLast(',')
        } else {
            tagInput = value
        }
    }

    fun addTag(name: String) {
        val clean = name.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) return
        if (tags.none { it.equals(clean, ignoreCase = true) }) {
            // Reuse the spelling of an existing tag ("dinner" -> "Dinner").
            val existing = knownTags.value.firstOrNull { it.equals(clean, ignoreCase = true) }
            tags.add(existing ?: clean)
            changed()
        }
        if (tagInput.trim().equals(clean, ignoreCase = true)) tagInput = ""
    }

    fun removeTag(name: String) {
        tags.remove(name)
        changed()
    }

    fun save(onSaved: (Long) -> Unit, onError: () -> Unit) {
        if (saving || loading) return
        if (title.isBlank()) {
            titleError = true
            step = 0
            return
        }
        // A tag still being typed counts too.
        if (tagInput.isNotBlank()) addTag(tagInput)
        saving = true
        viewModelScope.launch {
            try {
                val id = repository.saveRecipe(
                    RecipeDraft(
                        id = recipeId,
                        title = title,
                        photoPath = photoPath,
                        ingredients = ingredients.map { Ingredient(it.quantity, it.unit, it.name) },
                        steps = steps.map { it.text },
                        notes = notes,
                        tags = tags.toList(),
                        servings = servings.toIntOrNull(),
                        totalMinutes = minutes.toIntOrNull(),
                        vegetarian = vegetarian,
                        difficulty = difficulty,
                    ),
                )
                saved = true
                draftJob?.cancel()
                repository.clearDraft()
                newPhotos.filter { it != photoPath }.forEach { repository.deletePhoto(it) }
                originalPhoto?.let { if (it != photoPath) repository.deletePhoto(it) }
                justSaved = true
                delay(SAVED_TICK_MS)
                onSaved(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                saving = false
                onError()
            }
        }
    }

    private fun deleteFile(path: String) {
        newPhotos.remove(path)
        viewModelScope.launch { repository.deletePhoto(path) }
    }

    @OptIn(DelicateCoroutinesApi::class)
    override fun onCleared() {
        // Left the screen (saved, or changes thrown away): the draft is no longer needed.
        draftJob?.cancel()
        GlobalScope.launch { repository.clearDraft() }
        // Closed without saving: remove photos taken for this unsaved edit.
        if (!saved) {
            val leftovers = newPhotos.filter { it != originalPhoto }
            if (leftovers.isNotEmpty()) {
                GlobalScope.launch { leftovers.forEach { repository.deletePhoto(it) } }
            }
        }
    }

    /** A video ([link] + [sharedText]) or scanned cookbook pages ([scanText] + [scanPhoto]). */
    data class Prefill(val link: String, val sharedText: String, val scanText: String = "", val scanPhoto: String? = null)

    companion object {
        /** A video for the next new recipe: its link and any text shared with it. */
        var prefill: Prefill? = null

        /** Scanned cookbook pages for the New recipe page that is open underneath. */
        var scanned: Prefill? = null

        const val SAVED_TICK_MS = 550L
        const val LAST_STEP = 4

        /** Quick choices in the unit dropdown (metric first). */
        val UNITS = listOf("gr", "kg", "ml", "cl", "dl", "l", "tbsp", "tsp", "cup", "pinch", "piece")
    }
}
