package io.github.stableboy1.cookbook.data

import kotlinx.serialization.Serializable

/**
 * The add/edit screen as it was, saved while typing. If Android closes the app (for example
 * while the camera is open), the recipe comes back instead of being lost.
 */
@Serializable
data class EditDraft(
    /** 0 = a new recipe. */
    val recipeId: Long = 0,
    val title: String = "",
    val photoPath: String? = null,
    val ingredients: List<DraftIngredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val notes: String = "",
    val tags: List<String> = emptyList(),
    val servings: String = "",
    val minutes: String = "",
    val vegetarian: Boolean = false,
    val difficulty: Int? = null,
    val freeText: Boolean = false,
    val step: Int = 0,
)

@Serializable
data class DraftIngredient(val quantity: String = "", val unit: String = "", val name: String = "")
