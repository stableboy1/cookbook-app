package io.github.stableboy1.cookbook.data

import kotlin.math.roundToLong

/**
 * Turns American and imperial amounts into metric, but only where the answer is exact:
 * volume stays volume (cups, fluid ounces, pints → ml/l) and weight stays weight
 * (ounces, pounds → gr/kg). A cup of flour is never turned into grams, because that
 * depends on the ingredient. Spoons (tbsp, tsp) are already metric in this app.
 */
object UnitConverter {

    enum class Kind { VOLUME, WEIGHT }

    /** A unit we can convert, with its size in ml or gr. */
    data class Known(val key: String, val kind: Kind, val metric: Double)

    /** US customary sizes (the ones American recipe sites use). */
    val knownUnits = listOf(
        Known("cup", Kind.VOLUME, 236.588),
        Known("fl oz", Kind.VOLUME, 29.5735),
        Known("pint", Kind.VOLUME, 473.176),
        Known("quart", Kind.VOLUME, 946.353),
        Known("gallon", Kind.VOLUME, 3785.41),
        Known("oz", Kind.WEIGHT, 28.3495),
        Known("lb", Kind.WEIGHT, 453.592),
        // A stick of butter is defined as ¼ lb.
        Known("stick", Kind.WEIGHT, 113.398),
    )

    private val spellings = mapOf(
        "cup" to "cup", "cups" to "cup", "c" to "cup",
        "fl oz" to "fl oz", "fl. oz" to "fl oz", "fl. oz." to "fl oz", "fluid ounce" to "fl oz", "fluid ounces" to "fl oz",
        "pint" to "pint", "pints" to "pint", "pt" to "pint",
        "quart" to "quart", "quarts" to "quart", "qt" to "quart",
        "gallon" to "gallon", "gallons" to "gallon", "gal" to "gallon",
        "oz" to "oz", "oz." to "oz", "ounce" to "oz", "ounces" to "oz",
        "lb" to "lb", "lb." to "lb", "lbs" to "lb", "lbs." to "lb", "pound" to "lb", "pounds" to "lb",
        "stick" to "stick", "sticks" to "stick",
    )

    /** Longest first, so "fl oz" wins over "oz". */
    private val leadingUnit = Regex(
        "^(" + spellings.keys.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) } + """)(?:\s+of)?\s+(.+)$""",
        RegexOption.IGNORE_CASE,
    )

    fun unitOf(word: String): Known? = spellings[word.trim().lowercase()]?.let { key -> knownUnits.first { it.key == key } }

    /** [amount] of [unit] in metric, rounded the way a cook would measure it ("240 ml", "1,5 kg"). */
    fun toMetric(amount: Double, unit: Known, comma: Boolean = false, precise: Boolean = false): Pair<String, String> {
        val value = amount * unit.metric
        val big = value >= 1000
        val shown = if (big) value / 1000 else value
        val text = if (big) {
            val r = (shown * 100).roundToLong() / 100.0
            if (r == r.roundToLong().toDouble()) r.roundToLong().toString() else r.toString().trimEnd('0')
        } else if (precise) {
            if (value < 10) ((value * 10).roundToLong() / 10.0).toString().removeSuffix(".0") else value.roundToLong().toString()
        } else {
            roundForCooking(value).toString()
        }
        val metricUnit = when (unit.kind) {
            Kind.VOLUME -> if (big) "l" else "ml"
            Kind.WEIGHT -> if (big) "kg" else "gr"
        }
        return (if (comma) text.replace('.', ',') else text) to metricUnit
    }

    /** Small amounts to the unit, middling to 5, large to 10. */
    private fun roundForCooking(value: Double): Long = when {
        value < 20 -> value.roundToLong().coerceAtLeast(1)
        value < 250 -> (value / 5).roundToLong() * 5
        else -> (value / 10).roundToLong() * 10
    }

    /**
     * The ingredient in metric, or null when there's nothing to convert. Works on the
     * unit field ("2" "cup" "milk") and on free text ("8 oz cream cheese").
     */
    fun convert(ingredient: Ingredient, scale: Double = 1.0): Ingredient? {
        var quantity = ingredient.quantity
        var unitWord = ingredient.unit
        var name = ingredient.name
        if (quantity.isBlank() && unitWord.isBlank()) {
            val parsed = IngredientParser.parseLine(name)
            quantity = parsed.quantity
            unitWord = parsed.unit
            name = parsed.name
        }
        if (unitWord.isBlank()) {
            // "8 oz cream cheese": the unit is the first word of the name.
            val m = leadingUnit.matchEntire(name) ?: return null
            unitWord = m.groupValues[1]
            name = m.groupValues[2]
        }
        val unit = unitOf(unitWord) ?: return null
        // "stick" is only a measure for butter.
        if (unit.key == "stick" && !name.contains("butter", ignoreCase = true) && !name.contains("boter", ignoreCase = true)) return null
        val values = QuantityScaler.values(quantity) ?: return null
        val comma = ',' in quantity
        val parts = values.map { toMetric(it * scale, unit, comma) }
        val amount = parts.joinToString("-") { it.first }
        return Ingredient(amount, parts.first().second, name)
    }

    /** "350°F", "15 fahrenheit", "400 degrees F": clearly Fahrenheit, any temperature. */
    private val fahrenheit = Regex("""(-?\d{1,3})\s*(?:[°º]\s*F|degrees?\s*(?:F|fahrenheit)|fahrenheit)\b""", RegexOption.IGNORE_CASE)

    /** A bare "350 F": only oven temperatures (90 and up), so "2 F" stays alone. */
    private val bareF = Regex("""(\d{2,3})\s*F\b(?=[\s.,;)]|$)""")

    private fun celsius(f: Int): Long {
        val c = (f - 32) * 5.0 / 9
        // Oven temperatures round to 5 like the dials; others to whole degrees.
        return if (f >= 90) (c / 5).roundToLong() * 5 else c.roundToLong()
    }

    /** "Bake at 350°F" → "Bake at 350°F (175 °C)"; "15 fahrenheit" → "15 fahrenheit (-9 °C)". */
    fun addCelsius(text: String): String {
        val explicit = fahrenheit.replace(text) { m -> "${m.value} (${celsius(m.groupValues[1].toInt())} °C)" }
        return bareF.replace(explicit) { m ->
            val f = m.groupValues[1].toInt()
            if (f < 90) m.value else "${m.value} (${celsius(f)} °C)"
        }
    }

    fun hasFahrenheit(text: String): Boolean =
        fahrenheit.containsMatchIn(text) || bareF.findAll(text).any { it.groupValues[1].toInt() >= 90 }
}
