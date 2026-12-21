package io.github.stableboy1.cookbook.timer

/** A cooking time found in a step, e.g. "20 min" at [range] in the text. */
data class StepTime(val range: IntRange, val seconds: Int)

/**
 * Finds times like "20 min", "1 h 30 min", "1½ hours", "10-12 minutes", "5 minuten", "1 uur",
 * "30 sec", and spoken ones like "een half uurtje" or "3 kwartier". A range ("10-12 min") starts a timer for the shortest time, so you can check early.
 */
object StepTimes {
    private const val NUMBER = """(\d+(?:[.,]\d+)?|\d*½|\d*¼|\d*¾)"""
    private const val HOURS = """(?:hours?|hrs?|h|uur|uurtjes?|uren|u)"""
    private const val MINUTES = """(?:minutes?|minuten|minuut|minuutjes?|mins?|min|m)"""
    private const val SECONDS = """(?:seconds?|seconden|secs?|sec|s)"""
    private val pattern = Regex(
        """(?<![\w.,½¼¾])$NUMBER(?:\s*(?:-|–|to|tot)\s*$NUMBER)?\s*($HOURS|$MINUTES|$SECONDS)\b""" +
            """(?:\s*(?:and\s+|en\s+)?$NUMBER\s*($MINUTES)\b)?""",
        RegexOption.IGNORE_CASE,
    )
    private const val QUARTER = 15 * 60

    /** Times written in words, longest first. The number of quarters ("3 kwartier") is group 1. */
    private val spoken = listOf(
        Regex("""(?<!\w)(?:anderhalf\s+uur(?:tje)?|(?:an|one)\s+hour\s+and\s+a\s+half)\b""", RegexOption.IGNORE_CASE) to 6 * QUARTER,
        Regex("""(?<!\w)(?:een\s+)?half\s?uur(?:tje)?\b""", RegexOption.IGNORE_CASE) to 2 * QUARTER,
        Regex("""(?<!\w)half\s+(?:an\s+)?hour\b""", RegexOption.IGNORE_CASE) to 2 * QUARTER,
        Regex("""(?<![\w.,])(?:(\d|drie|een)\s+)?kwartier(?:tje)?\b""", RegexOption.IGNORE_CASE) to QUARTER,
        Regex("""(?<!\w)(?:a\s+)?quarter\s+of\s+an\s+hour\b""", RegexOption.IGNORE_CASE) to QUARTER,
        Regex("""(?<!\w)(?:een\s+uur(?:tje)?|(?:an|one)\s+hour)\b""", RegexOption.IGNORE_CASE) to 4 * QUARTER,
        Regex("""(?<!\w)(?:een\s+minuut(?:je)?|(?:a|one)\s+minute)\b""", RegexOption.IGNORE_CASE) to 60,
    )
    private const val MAX_SECONDS = 24 * 3600

    fun find(text: String): List<StepTime> {
        val found = numbered(text).toMutableList()
        spoken.forEach { (regex, seconds) ->
            regex.findAll(text).forEach { m ->
                val times = when (val count = m.groupValues.getOrElse(1) { "" }.lowercase()) {
                    "", "een" -> 1
                    "drie" -> 3
                    else -> count.toIntOrNull() ?: 1
                }
                val overlaps = found.any { it.range.first <= m.range.last && m.range.first <= it.range.last }
                if (times > 0 && !overlaps) found += StepTime(m.range, seconds * times)
            }
        }
        return found.sortedBy { it.range.first }
    }

    private fun numbered(text: String): List<StepTime> = pattern.findAll(text).mapNotNull { m ->
        val amount = number(m.groupValues[1]) ?: return@mapNotNull null
        val unit = m.groupValues[3].lowercase()
        val unitSeconds = when {
            unit.matches(Regex(HOURS)) -> 3600
            unit.matches(Regex(MINUTES)) -> 60
            else -> 1
        }
        var seconds = amount * unitSeconds
        // "1 h 30 min"
        if (unitSeconds == 3600 && m.groupValues[4].isNotEmpty()) seconds += (number(m.groupValues[4]) ?: 0.0) * 60
        val total = seconds.toInt()
        if (total in 1..MAX_SECONDS) StepTime(m.range, total) else null
    }.toList()

    private fun number(text: String): Double? {
        if (text.isEmpty()) return null
        val fraction = when (text.last()) {
            '½' -> 0.5
            '¼' -> 0.25
            '¾' -> 0.75
            else -> null
        }
        if (fraction != null) return (text.dropLast(1).toIntOrNull() ?: 0) + fraction
        return text.replace(',', '.').toDoubleOrNull()
    }

    /** "1:05:00" or "05:00". */
    fun format(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        fun two(n: Long) = n.toString().padStart(2, '0')
        return if (h > 0) "$h:${two(m)}:${two(sec)}" else "${two(m)}:${two(sec)}"
    }
}
