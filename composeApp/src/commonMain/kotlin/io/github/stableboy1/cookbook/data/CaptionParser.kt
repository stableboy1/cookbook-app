package io.github.stableboy1.cookbook.data

/** What a video caption (TikTok, Instagram, YouTube Shorts) gives for a new recipe. */
data class ParsedCaption(
    val title: String,
    val ingredients: List<Ingredient>,
    val steps: List<String>,
    /** The rest of the caption (story, tips), without hashtags. */
    val notes: String,
)

/**
 * Reads a video caption written as a recipe. Headings like "Ingredients" and "Method" are used
 * when they are there; otherwise lines that start with an amount become ingredients and numbered
 * lines become steps. What doesn't fit stays as extra info, so nothing is lost.
 */
object CaptionParser {

    private enum class Part { NONE, INGREDIENTS, STEPS }

    private val ingredientsHeading = Regex(
        """^(?:ingredients?|ingrediënten|ingredienten|ingrédients|zutaten|you(?:'|’)?ll need|you need|what you need|nodig|benodigdheden|boodschappen)\b.*$""",
        RegexOption.IGNORE_CASE,
    )
    private val stepsHeading = Regex(
        """^(?:method|instructions?|directions?|steps?|how to make(?: it)?|preparation|recipe|recept|bereiding|werkwijze|instructies|zo maak je het|préparation|zubereitung)\b\s*[:：]?\s*$""",
        RegexOption.IGNORE_CASE,
    )
    private val numbered = Regex("""^(?:(?:step|stap)\s*\d+\s*[:.)\-–]?|\d+\s*[.)]|\d+\s*[-–]|[0-9]\uFE0F?\u20E3)\s*""", RegexOption.IGNORE_CASE)
    private val bullet = Regex("""^\s*(?:[-*•·–▪►✔✅]|\uFE0F|\uD83D\uDC49)+\s*""")
    private val hashtag = Regex("""(?<![\w&])#[\w\u00C0-\u024F]+""")
    private val mention = Regex("""(?<![\w])@[\w.]+""")
    private val amount = Regex("""^(?:\d|[½¼¾⅓⅔])""")

    fun parse(caption: String): ParsedCaption {
        val lines = caption.replace("\r", "").lines()
            .map { it.replace(hashtag, "").replace(Regex("""\s+"""), " ").trim() }
            .map { if (it.trim(' ', '.', ',', '|').isEmpty()) "" else it }

        val ingredients = mutableListOf<Ingredient>()
        val steps = mutableListOf<String>()
        val rest = mutableListOf<String>()
        var part = Part.NONE
        var sawHeading = false

        for (raw in lines) {
            if (raw.isBlank()) {
                if (part == Part.NONE && rest.lastOrNull()?.isNotEmpty() == true) rest.add("")
                continue
            }
            val plain = stripDecoration(raw)
            when {
                ingredientsHeading.matches(plain) -> {
                    part = Part.INGREDIENTS
                    sawHeading = true
                    // "Ingredients: 200 g flour, 2 eggs" on one line.
                    val inline = plain.substringAfter(':', "").trim()
                    if (inline.isNotEmpty()) inline.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                        .forEach { ingredients.add(IngredientParser.parseLine(it)) }
                }
                stepsHeading.matches(plain) -> {
                    part = Part.STEPS
                    sawHeading = true
                }
                part == Part.INGREDIENTS && numbered.containsMatchIn(plain) && !amount.containsMatchIn(plain.replace(numbered, "")) &&
                    plain.replace(numbered, "").length > 25 -> {
                    // A numbered sentence right after the list: the steps have started.
                    part = Part.STEPS
                    steps.add(plain.replace(numbered, "").trim())
                }
                part == Part.INGREDIENTS -> ingredients.add(IngredientParser.parseLine(plain.replace(bullet, "")))
                part == Part.STEPS -> steps.add(plain.replace(numbered, "").replace(bullet, "").trim())
                !sawHeading && numbered.containsMatchIn(plain) && plain.replace(numbered, "").length > 3 &&
                    !looksLikeIngredient(plain.replace(numbered, "")) -> steps.add(plain.replace(numbered, "").trim())
                !sawHeading && looksLikeIngredient(plain) -> ingredients.add(IngredientParser.parseLine(plain.replace(bullet, "")))
                else -> rest.add(raw)
            }
        }
        val restLines = rest.dropWhile { it.isBlank() }.dropLastWhile { it.isBlank() }
        val firstText = restLines.firstOrNull { it.isNotBlank() }
        val title = firstText?.let { titleFrom(it) }.orEmpty()
        val notes = restLines.let { if (title.isNotEmpty() && firstText != null && firstText.length <= 80) it.drop(it.indexOf(firstText) + 1) else it }
            .dropWhile { it.isBlank() }
            .joinToString("\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
        return ParsedCaption(
            title = title,
            ingredients = ingredients.filter { it.name.isNotBlank() || it.quantity.isNotBlank() }.take(60),
            steps = steps.filter { it.isNotBlank() }.take(60),
            notes = notes,
        )
    }

    /** "200 g flour", "2 eggs", "½ tsp salt" (an amount first, then a short name). */
    private fun looksLikeIngredient(line: String): Boolean {
        val text = line.replace(bullet, "")
        if (!amount.containsMatchIn(text) || text.length > 60) return false
        val parsed = IngredientParser.parseLine(text)
        // "3 minutes until golden" is not an ingredient.
        val time = Regex("""^\S+\s*(?:min|minutes?|minuten|hours?|uur|sec|seconds?|°)""", RegexOption.IGNORE_CASE)
        return parsed.quantity.isNotBlank() && !time.containsMatchIn(text)
    }

    /** Emoji and symbols around a heading or line ("🍝 Ingredients:" -> "Ingredients:"). */
    private fun stripDecoration(line: String): String =
        line.trim().trimStart { !it.isLetterOrDigit() && it !in "½¼¾⅓⅔-*•·–" }
            .trimEnd { !it.isLetterOrDigit() && it !in ".!?:)" }
            .trim()

    private fun titleFrom(line: String): String {
        val clean = line.replace(mention, "").trim().trimStart { !it.isLetterOrDigit() }.trimEnd { !it.isLetterOrDigit() && it !in "!?)" }
        // The first sentence, at most 80 characters.
        val sentence = clean.split(Regex("""(?<=[.!?])\s""")).first().trim()
        return (if (sentence.length in 3..80) sentence else clean.take(80)).trim()
    }
}
