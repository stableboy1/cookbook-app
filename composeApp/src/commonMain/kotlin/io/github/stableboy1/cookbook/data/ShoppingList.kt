package io.github.stableboy1.cookbook.data

/** A line as the shopping list shows it: equal ingredients from several recipes added up. */
data class ShoppingLine(
    val key: String,
    val amount: String,
    val name: String,
    val ids: List<Long>,
    val checked: Boolean,
    /** The recipes it's for (empty for typed-in items). */
    val recipes: List<String>,
    /** Where it is in the shop, guessed from the name. */
    val aisle: Aisle = Aisle.OTHER,
)

object ShoppingList {

    /** Units that can be added up, in a base unit: grams and millilitres. */
    private val base = mapOf("gr" to ("gr" to 1.0), "kg" to ("gr" to 1000.0), "ml" to ("ml" to 1.0), "cl" to ("ml" to 10.0), "dl" to ("ml" to 100.0), "l" to ("ml" to 1000.0))

    /**
     * Same words, any case or accents, plural "s"/"es" ignored, and without notes in brackets or
     * after a comma: "2 onions" and "1 onion, chopped" are one line. "Uien" and "ui" are not merged.
     */
    fun nameKey(name: String): String {
        val plain = TextSearch.normalize(name).replace(Regex("\\([^)]*\\)"), " ").substringBefore(",")
        return plain.trim().replace(Regex("\\s+"), " ").let { if (it.endsWith("oes")) it.removeSuffix("es") else it.removeSuffix("s") }
    }

    /** What an amount counts: grams, millilitres, or for "piece" and no unit, the same thing. */
    private fun dimension(unit: String): String = base[unit]?.first ?: if (unit == "piece") "" else unit

    /**
     * Groups equal ingredients (same name, units that add up) and sums their amounts:
     * 200 gr + 0,5 kg flour = 700 gr. Amounts that aren't plain numbers are listed ("2 + a pinch").
     * [unitLabel] shows a unit in the app language.
     */
    fun combine(
        items: List<ShoppingItemEntity>,
        unitLabel: (String) -> String = { it },
        aisleOf: (String) -> Aisle = ShoppingAisles::of,
    ): List<ShoppingLine> {
        val groups = LinkedHashMap<String, MutableList<ShoppingItemEntity>>()
        for (original in items) {
            // Recipes that write "avocado's 2" count along with "2 avocado's".
            val item = if (original.quantity.isBlank() && original.unit.isBlank()) {
                IngredientParser.amountAtEnd(original.name)?.let { original.copy(quantity = it.quantity, unit = it.unit, name = it.name) } ?: original
            } else original
            val dim = dimension(item.unit)
            groups.getOrPut(nameKey(item.name) + "|" + dim) { mutableListOf() }.add(item)
        }
        return groups.map { (key, rows) ->
            ShoppingLine(
                key = key,
                amount = amountOf(rows, unitLabel),
                // The plainest name: "onions" rather than "onion, chopped".
                name = rows.map { it.name }.filter { ',' !in it && '(' !in it }.maxByOrNull { it.length } ?: rows.first().name,
                ids = rows.map { it.id },
                checked = rows.all { it.checked },
                recipes = rows.mapNotNull { it.recipeTitle }.distinct(),
                aisle = aisleOf(rows.first().name),
            )
        }.sortedWith(compareBy({ it.checked }, { it.recipes.isNotEmpty() })) // typed-in items on top
    }

    private fun amountOf(rows: List<ShoppingItemEntity>, unitLabel: (String) -> String): String {
        // "2 onions" + "1 piece onion" = "3 onions": a mix of "piece" and no unit shows no unit.
        val unit = rows.map { it.unit }.distinct().singleOrNull() ?: if (rows.all { it.unit == "piece" || it.unit.isBlank() }) "" else rows.first().unit
        val values = rows.map { r -> QuantityScaler.values(r.quantity)?.takeIf { it.size == 1 }?.first() }
        val baseUnit = base[unit]
        if (rows.size > 1 && values.all { it != null } && rows.all { dimension(it.unit) == dimension(unit) }) {
            if (baseUnit != null) {
                val total = rows.zip(values).sumOf { (r, v) -> v!! * base.getValue(r.unit).second }
                val (shown, u) = when {
                    baseUnit.first == "gr" && total >= 1000 -> total / 1000 to "kg"
                    baseUnit.first == "ml" && total >= 1000 -> total / 1000 to "l"
                    else -> total to baseUnit.first
                }
                return listOf(QuantityScaler.format(shown), unitLabel(u)).joinToString(" ")
            }
            val total = values.sumOf { it!! }
            return listOf(QuantityScaler.format(total), unitLabel(unit)).filter { it.isNotBlank() }.joinToString(" ")
        }
        return rows.map { r -> listOf(r.quantity, unitLabel(r.unit)).filter { it.isNotBlank() }.joinToString(" ") }
            .filter { it.isNotBlank() }.distinct().joinToString(" + ")
    }
}
