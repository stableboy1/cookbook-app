package io.github.stableboy1.cookbook.social

import io.github.stableboy1.cookbook.data.Recipe
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.platform.shareJpeg
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map

/** A cookbook recipe in the shape friends receive it. */
fun Recipe.toPostRecipe() = PostRecipe(
    ingredients = ingredients.map { PostIngredient(it.quantity, it.unit, it.name) },
    steps = steps,
    notes = notes,
    tags = tags,
    servings = servings,
    minutes = totalMinutes,
    vegetarian = vegetarian,
    difficulty = difficulty,
)

/** Keeps the online copy of your cookbook up to date while "Friends can see my recipes" is on. */
class RecipeSharing(private val social: SocialService, private val repository: RecipeRepository) {

    /** Runs for as long as the app is open; syncs a few seconds after each change. */
    @OptIn(FlowPreview::class)
    suspend fun run() {
        val sharing = social.account.map { (it as? Account.SignedIn)?.profile?.shareRecipes == true }.distinctUntilChanged()
        combine(sharing, repository.observeChanges()) { on, change -> if (on) change else null }
            .filterNotNull()
            .debounce(3_000)
            .collectLatest { runCatching { sync() } }
    }

    suspend fun sync() {
        social.syncMyRecipes(
            repository.sharingDevice(),
            repository.getAllRecipes().map { recipe ->
                RecipeUpload(
                    localId = recipe.id,
                    updatedAt = recipe.updatedAt,
                    title = recipe.title,
                    recipe = recipe.toPostRecipe(),
                    photo = { recipe.photoPath?.let { shareJpeg(it) } },
                )
            },
        )
    }
}
