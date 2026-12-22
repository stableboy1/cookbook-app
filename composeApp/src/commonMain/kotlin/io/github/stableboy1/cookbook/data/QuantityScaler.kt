package io.github.stableboy1.cookbook.data

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/**
 * Scales free-text amounts: "200" ×2 = "400", "1 1/2" ×2 = "3", "½" ×3 = "1½", "2-3" ×2 = "4-6".
 * Anything it can't read ("a pinch", "to taste") is returned as written.
 */
object QuantityScaler {

    private val vulgar = mapOf('½' to 0.5, '¼' to 0.25, '¾' to 0.75, '⅓' to 1.0 / 3, '⅔' to 2.0 / 3)
    private val number = Regex("""(\d+)\s+(\d+)/(\d+)|(\d+)\s?([½¼¾⅓⅔])|(\d+)/(\d+)|(\d+(?:[.,]\d+)?)|([½¼¾⅓⅔])""")
    private val separators = Regex("""^\s*(-|–|à|to|tot)\s*$""")

    fun scale(quantity: String, factor: Double): String {
        if (factor == 1.0 || quantity.isBlank()) return quantity
        val matches = number.findAll(quantity).toList()
        if (matches.isEmpty() || matches.size > 2) return quantity
        // Only amounts that are just numbers ("2", "1 1/2", "2-3"), so "2 large" stays readable,
        // or numbers followed by a unit typed in the same box ("200ml", "2-3 tbsp").
        if (quantity.substring(0, matches.first().range.first).isNotBlank()) return quantity
        if (matches.size == 2 &&
            !separators.matches(quantity.substring(matches[0].range.last + 1, matches[1].range.first))
        ) return quantity
        val tail = quantity.substring(matches.last().range.last + 1).trim()
        if (tail.isNotEmpty() && IngredientParser.unitOf(tail) == null) return quantity
        val comma = ',' in quantity
        val out = StringBuilder(quantity)
        for (m in matches.reversed()) {
            val value = valueOf(m) ?: return quantity
            out.setRange(m.range.first, m.range.last + 1, format(value * factor, comma))
        }
        return out.toString()
    }

    private val amountWithUnit = Regex("""(?<![\d.,/])(\d+(?:[.,]\d+)?)\s?([A-Za-z]+)\.?(?![A-Za-z])""")

    /**
     * Scales amounts written inside a free-text line, but only where a unit follows the number:
     * "Milk 200ml" ×2 = "Milk 400ml"; "bake at 180 degrees" stays as written.
     */
    fun scaleInText(text: String, factor: Double): String {
        if (factor == 1.0) return text
        return amountWithUnit.replace(text) { m ->
            if (IngredientParser.unitOf(m.groupValues[2]) == null) return@replace m.value
            val value = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return@replace m.value
            m.value.replaceFirst(m.groupValues[1], format(value * factor, ',' in m.groupValues[1]))
        }
    }

    /** The number(s) in an amount: "1 1/2" → [1.5], "2-3" → [2, 3]; null if it isn't just numbers. */
    fun values(quantity: String): List<Double>? {
        val matches = number.findAll(quantity).toList()
        if (matches.isEmpty() || matches.size > 2) return null
        var rest = quantity
        matches.reversed().forEach { rest = rest.removeRange(it.range) }
        val leftover = rest.trim()
        if (leftover.isNotEmpty() && !(matches.size == 2 && separators.matches(leftover))) return null
        return matches.map { valueOf(it) ?: return null }
    }

    private fun valueOf(m: MatchResult): Double? {
        val g = m.groupValues
        return when {
            g[1].isNotEmpty() -> g[1].toDouble() + g[2].toDouble() / g[3].toDouble().takeIf { it != 0.0 }!!
            g[4].isNotEmpty() -> g[4].toDouble() + vulgar.getValue(g[5][0])
            g[6].isNotEmpty() -> g[7].toDouble().takeIf { it != 0.0 }?.let { g[6].toDouble() / it }
            g[8].isNotEmpty() -> g[8].replace(',', '.').toDoubleOrNull()
            g[9].isNotEmpty() -> vulgar.getValue(g[9][0])
            else -> null
        }
    }

    private val halves = Regex("""(?<![\d.,/])(\d+)[.,](50?|25|75)(?![\d.,/])""")

    /** An amount as typed, with halves and quarters easier to read: "0.5" = "½", "1,25" = "1¼". */
    fun pretty(quantity: String): String = halves.replace(quantity) { m ->
        val fraction = when (m.groupValues[2]) { "25" -> "¼"; "75" -> "¾"; else -> "½" }
        (if (m.groupValues[1].toInt() == 0) "" else m.groupValues[1]) + fraction
    }

    /** Whole numbers stay whole; common fractions become ½ ¼ ¾ ⅓ ⅔; the rest gets one decimal. */
    fun format(value: Double, comma: Boolean = false): String {
        val whole = floor(value)
        val part = value - whole
        val prefix = if (whole == 0.0) "" else whole.roundToLong().toString()
        if (part < 0.02) return whole.roundToLong().toString()
        if (part > 0.98) return (whole + 1).roundToLong().toString()
        vulgar.entries.firstOrNull { abs(it.value - part) < 0.02 }?.let { return prefix + it.key }
        val rounded = if (value >= 10) value.roundToLong().toString() else ((value * 10).roundToLong() / 10.0).toString()
        return if (comma) rounded.replace('.', ',') else rounded
    }
}
