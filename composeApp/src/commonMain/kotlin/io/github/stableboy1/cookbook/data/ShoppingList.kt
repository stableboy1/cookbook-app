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
)

object ShoppingList {

    /** Units that can be added up, in a base unit: grams and millilitres. */
    private val base = mapOf("gr" to ("gr" to 1.0), "kg" to ("gr" to 1000.0), "ml" to ("ml" to 1.0), "cl" to ("ml" to 10.0), "dl" to ("ml" to 100.0), "l" to ("ml" to 1000.0))

    /** "Eggs" and "egg", "Uien" and "ui" are not merged; only same words, any case or accents, a final "s" ignored. */
    private fun nameKey(name: String): String =
        TextSearch.normalize(name).trim().replace(Regex("\\s+"), " ").removeSuffix("s")

    /**
     * Groups equal ingredients (same name, units that add up) and sums their amounts:
     * 200 gr + 0,5 kg flour = 700 gr. Amounts that aren't plain numbers are listed ("2 + a pinch").
     * [unitLabel] shows a unit in the app language.
     */
    fun combine(items: List<ShoppingItemEntity>, unitLabel: (String) -> String = { it }): List<ShoppingLine> {
        val groups = LinkedHashMap<String, MutableList<ShoppingItemEntity>>()
        for (item in items) {
            val dim = base[item.unit]?.first ?: item.unit
            groups.getOrPut(nameKey(item.name) + "|" + dim) { mutableListOf() }.add(item)
        }
        return groups.map { (key, rows) ->
            ShoppingLine(
                key = key,
                amount = amountOf(rows, unitLabel),
                name = rows.first().name,
                ids = rows.map { it.id },
                checked = rows.all { it.checked },
                recipes = rows.mapNotNull { it.recipeTitle }.distinct(),
            )
        }.sortedWith(compareBy({ it.checked }, { it.recipes.isNotEmpty() })) // typed-in items on top
    }

    private fun amountOf(rows: List<ShoppingItemEntity>, unitLabel: (String) -> String): String {
        val unit = rows.first().unit
        val values = rows.map { r -> QuantityScaler.values(r.quantity)?.takeIf { it.size == 1 }?.first() }
        val baseUnit = base[unit]
        if (rows.size > 1 && values.all { it != null } && rows.all { (base[it.unit]?.first ?: it.unit) == (baseUnit?.first ?: unit) }) {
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
