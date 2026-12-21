package io.github.stableboy1.cookbook.data

/** Turns a pasted list (one ingredient per line) into ingredients. */
object IngredientParser {

    private val bullet = Regex("""^\s*(?:[-*•·–]|\d+[.)])\s+""")
    // Longest forms first: "1 1/2" and "2½" before a plain number, so "1 1/2 onions" isn't read as 1 × "1/2 onions".
    private val number = """\d+\s+\d/\d|\d+\s?[½¼¾⅓⅔]|\d+(?:[.,/]\d+)?|[½¼¾⅓⅔]"""
    private val quantity = """(?:$number)(?:\s*(?:-|–|à)\s*(?:$number))?"""
    private val structured = Regex("""^($quantity)\s*([A-Za-z]+)\.?(?:\s+(.*))?$""")
    private val quantityOnly = Regex("""^($quantity)\s+(.+)$""")

    private val amountLast = Regex("""^(.*\p{L}.*?)\s+($quantity)\s*([A-Za-z]+)?\.?$""")

    /** Spellings people use, mapped to the units in the dropdown. */
    private val units = mapOf(
        "g" to "gr", "gr" to "gr", "gram" to "gr", "grams" to "gr",
        "kg" to "kg", "kilo" to "kg", "kilos" to "kg",
        "ml" to "ml", "l" to "l", "liter" to "l", "litre" to "l",
        "tbsp" to "tbsp", "el" to "tbsp", "tsp" to "tsp", "tl" to "tsp",
        "grammen" to "gr", "kilogram" to "kg", "milliliter" to "ml", "liters" to "l", "litres" to "l",
        "tablespoon" to "tbsp", "tablespoons" to "tbsp", "eetlepel" to "tbsp", "eetlepels" to "tbsp",
        "teaspoon" to "tsp", "teaspoons" to "tsp", "theelepel" to "tsp", "theelepels" to "tsp",
        "dl" to "dl", "deciliter" to "dl", "cl" to "cl", "centiliter" to "cl",
        "pc" to "piece", "pcs" to "piece", "piece" to "piece", "pieces" to "piece", "stuk" to "piece", "stuks" to "piece",
        "pinch" to "pinch", "pinches" to "pinch", "snufje" to "pinch", "snuifje" to "pinch",
        "cup" to "cup", "cups" to "cup", "kop" to "cup", "kopje" to "cup", "kopjes" to "cup",
    )

    /** The dropdown unit for a spelling like "ml", "gram" or "eetlepels", or null. */
    fun unitOf(word: String): String? = units[word.lowercase().trimEnd('.')] ?: extraUnits[word.lowercase().trimEnd('.')]

    /** Units that only matter for scaling ("200 oz"), not in the dropdown mapping. */
    private val extraUnits = mapOf("oz" to "oz", "lb" to "lb", "lbs" to "lb", "mg" to "mg")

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

    /**
     * "Avocado's 2" and "milk 200 ml": the amount after the name. Null when there is none, or when the
     * number belongs to the name ("flour 00", "bloem type 55").
     */
    fun amountAtEnd(line: String): Ingredient? {
        val m = amountLast.matchEntire(line.trim()) ?: return null
        val (name, amount, word) = m.destructured
        val unit = if (word.isEmpty()) "" else units[word.lowercase()] ?: return null
        if (unit.isEmpty() && (amount.startsWith("0") || (amount.toIntOrNull() ?: 0) > 24)) return null
        return Ingredient(amount.trim(), unit, name.trim().trimEnd(',', ':'))
    }
}
