package io.github.stableboy1.cookbook.data

/** Translated words used in a shared recipe. */
data class ShareLabels(
    val ingredients: String,
    val steps: String,
    val extraInfo: String,
    val footer: String,
    /** Display name per stored unit, e.g. "tbsp" -> "el" in Dutch. */
    val units: Map<String, String> = emptyMap(),
)

/**
 * A recipe as plain text for WhatsApp, Messenger or mail. Plain on purpose: WhatsApp's
 * *bold* shows up as asterisks in Messenger and mail.
 */
object RecipeShareText {
    fun build(recipe: Recipe, labels: ShareLabels, includeExtraInfo: Boolean): String = buildString {
        append(recipe.title.trim())
        if (recipe.tags.isNotEmpty()) append('\n').append(recipe.tags.joinToString(" · "))

        if (recipe.ingredients.isNotEmpty()) {
            append("\n\n").append(labels.ingredients)
            recipe.ingredients.forEach { ingredient ->
                val unit = labels.units[ingredient.unit] ?: ingredient.unit
                val line = listOf(ingredient.quantity, unit, ingredient.name)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
                if (line.isNotEmpty()) append("\n• ").append(line)
            }
        }

        if (recipe.steps.isNotEmpty()) {
            append("\n\n").append(labels.steps)
            recipe.steps.forEachIndexed { index, step -> append('\n').append(index + 1).append(". ").append(step.trim()) }
        }

        if (includeExtraInfo && recipe.notes.isNotBlank()) {
            append("\n\n").append(labels.extraInfo).append('\n').append(recipe.notes.trim())
        }

        append("\n\n").append(labels.footer)
    }
}
