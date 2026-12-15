package io.github.stableboy1.cookbook.data

/** Turns a pasted list (one ingredient per line) into ingredients. */
object IngredientParser {

    private val bullet = Regex("""^\s*(?:[-*•·–]|\d+[.)])\s+""")
    private val quantity = """\d+(?:[.,/]\d+)?(?:\s*-\s*\d+(?:[.,/]\d+)?)?|\d+\s+\d/\d|[½¼¾⅓⅔]"""
    private val structured = Regex("""^($quantity)\s*([A-Za-z]+)\.?(?:\s+(.*))?$""")
    private val quantityOnly = Regex("""^($quantity)\s+(.+)$""")

    /** Spellings people use, mapped to the units in the dropdown. */
    private val units = mapOf(
        "g" to "gr", "gr" to "gr", "gram" to "gr", "grams" to "gr",
        "kg" to "kg", "kilo" to "kg", "kilos" to "kg",
        "ml" to "ml", "l" to "l", "liter" to "l", "litre" to "l",
        "tbsp" to "tbsp", "el" to "tbsp", "tsp" to "tsp", "tl" to "tsp",
    )

    /** Non-empty lines, without bullets or numbering. */
    fun lines(text: String): List<String> =
        text.lines().map { it.replace(bullet, "").trim() }.filter { it.isNotEmpty() }

    /**
     * With [structured] false every line is kept as written. Otherwise "200 gr flour" becomes
     * amount 200, unit gr, name flour, and "2 eggs" becomes amount 2, name eggs.
     */
    fun parse(text: String, structured: Boolean): List<Ingredient> =
        lines(text).map { line -> if (structured) parseLine(line) else Ingredient("", "", line) }

    fun parseLine(line: String): Ingredient {
        structured.matchEntire(line)?.let { m ->
            val unit = units[m.groupValues[2].lowercase()]
            val rest = m.groupValues[3].trim()
            if (unit != null && rest.isNotEmpty()) return Ingredient(m.groupValues[1].trim(), unit, rest)
        }
        quantityOnly.matchEntire(line)?.let { m ->
            return Ingredient(m.groupValues[1].trim(), "", m.groupValues[2].trim())
        }
        return Ingredient("", "", line)
    }
}
