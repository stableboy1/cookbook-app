package io.github.stableboy1.cookbook.data

/**
 * Suggests tags for a recipe from your own cookbook: a tag whose name appears in the title or
 * ingredients ("Pasta" for "Pasta carbonara"), and tags your other recipes with the same words
 * have ("Italian" when your other pasta dishes are Italian). Nothing leaves the phone.
 */
object TagSuggester {
    /** A recipe's words and tags, as the suggester sees them. */
    data class Known(val words: Set<String>, val tags: List<String>)

    fun known(recipe: Recipe): Known = Known(words(recipe.title, recipe.ingredients.map { it.name }), recipe.tags)

    /** Lowercase words of 3+ letters, without accents and common filler words. */
    fun words(title: String, ingredients: List<String>): Set<String> =
        (listOf(title) + ingredients).flatMap { TextSearch.normalize(it).split(Regex("[^a-z0-9]+")) }
            .filter { it.length >= 3 && it !in filler }
            .map { it.removeSuffix("s").ifEmpty { it } }
            .toSet()

    fun suggest(
        title: String,
        ingredients: List<String>,
        chosen: List<String>,
        cookbook: List<Known>,
        max: Int = 6,
    ): List<String> {
        val mine = words(title, ingredients)
        if (mine.isEmpty()) return emptyList()
        val taken = chosen.map { TextSearch.normalize(it) }.toSet()
        val score = mutableMapOf<String, Double>()
        val names = mutableMapOf<String, String>()
        for (recipe in cookbook) {
            for (tag in recipe.tags) {
                val key = TextSearch.normalize(tag)
                if (key in taken) continue
                names.getOrPut(key) { tag }
                // The tag's own name is in this recipe.
                val tagWords = words(tag, emptyList())
                if (tagWords.isNotEmpty() && tagWords.all { it in mine }) score[key] = (score[key] ?: 0.0) + 3.0
            }
            val shared = recipe.words.count { it in mine }
            if (shared == 0) continue
            for (tag in recipe.tags) {
                val key = TextSearch.normalize(tag)
                if (key in taken) continue
                score[key] = (score[key] ?: 0.0) + shared.toDouble() / recipe.words.size.coerceAtLeast(1) * 2 + 0.5 * shared
            }
        }
        return score.entries.filter { it.value >= 0.75 }
            .sortedByDescending { it.value }
            .take(max)
            .mapNotNull { names[it.key] }
    }

    private val filler = setOf(
        "and", "with", "the", "for", "met", "van", "een", "het", "voor", "uit", "aan", "naar", "zonder",
        "gram", "grams", "tbsp", "tsp", "cup", "cups", "pinch", "snuf", "bit", "some", "wat", "beetje",
        "salt", "zout", "pepper", "peper", "oil", "olie", "water", "fresh", "verse", "vers",
    )
}
