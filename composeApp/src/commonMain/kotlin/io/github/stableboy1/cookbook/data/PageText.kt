package io.github.stableboy1.cookbook.data

import io.github.stableboy1.cookbook.platform.TextBlock

/**
 * Turns the text read from cookbook pages into plain lines for [CaptionParser]:
 * - columns in reading order: two facing pages in one photo are read left, then right
 *   (also a side column with ingredients next to the steps);
 * - lines that wrap inside a paragraph are joined again ("Heat the oven and" + "bake…"),
 *   while list lines (ingredients, numbered steps) stay separate.
 */
object PageText {

    private val listStart = Regex("""^(?:[-*•·–▪]|\d|[½¼¾⅓⅔]|(?:step|stap)\s*\d)""", RegexOption.IGNORE_CASE)
    /** A new numbered step or bullet ("2. Add…", "Stap 3", "• …"), not "20 minutes" wrapping onto a new line. */
    private val newItem = Regex("""^(?:[-*•·–▪]|\d{1,2}\s*[.)]\s|\d{1,2}\s+\p{Lu}|[Ss]te[pa]\s*\d|STE[PA]\s*\d)""")

    /** All [pages] (one list of blocks per photo) as one text, in order. */
    fun join(pages: List<List<TextBlock>>): String =
        pages.joinToString("\n\n") { blocks -> ordered(blocks).joinToString("\n\n") { paragraph(it) } }.trim()

    /** Blocks in reading order: column by column (split where nothing crosses), top to bottom. */
    fun ordered(blocks: List<TextBlock>): List<TextBlock> {
        val real = blocks.filter { b -> b.lines.any { it.text.isNotBlank() } }
        if (real.size < 2) return real
        val split = columnSplit(real) ?: return paragraphs(real.sortedWith(compareBy({ it.top }, { it.left })))
        val (left, right) = real.partition { (it.left + it.right) / 2 < split }
        return ordered(left) + ordered(right)
    }

    /**
     * Blocks of one column that follow right under each other (less than about a line apart) become one
     * paragraph again: some readers return every line on its own.
     */
    private fun paragraphs(column: List<TextBlock>): List<TextBlock> {
        val out = mutableListOf<TextBlock>()
        for (block in column) {
            val last = out.lastOrNull()
            val lineHeight = last?.let { (it.bottom - it.top) / it.lines.size.coerceAtLeast(1) } ?: 0f
            if (last != null && block.top - last.bottom < lineHeight * 0.9f && block.left < last.right && block.right > last.left) {
                out[out.lastIndex] = TextBlock(
                    last.lines + block.lines,
                    minOf(last.left, block.left), last.top, maxOf(last.right, block.right), maxOf(last.bottom, block.bottom),
                )
            } else {
                out.add(block)
            }
        }
        return out
    }

    /** An x position between columns: no block crosses it and there is text on both sides. */
    private fun columnSplit(blocks: List<TextBlock>): Float? {
        val minX = blocks.minOf { it.left }
        val maxX = blocks.maxOf { it.right }
        val width = maxX - minX
        if (width <= 0f) return null
        // The free gaps between blocks, from left to right.
        val spans = blocks.map { it.left to it.right }.sortedBy { it.first }
        var reach = spans.first().second
        var best: Float? = null
        var bestGap = 0f
        for ((l, r) in spans.drop(1)) {
            if (l > reach) {
                val gap = l - reach
                val mid = (l + reach) / 2
                // Only a real column gap: not at the very edge of the text.
                if (gap > bestGap && mid - minX > width * 0.15f && maxX - mid > width * 0.15f) {
                    best = mid
                    bestGap = gap
                }
            }
            reach = maxOf(reach, r)
        }
        // Small gaps between words that were read as separate blocks don't count.
        return best?.takeIf { bestGap >= width * 0.015f }
    }

    /** A block's lines, with wrapped lines joined back into one. */
    fun paragraph(block: TextBlock): String {
        val lines = block.lines.map { it.copy(text = it.text.trim()) }.filter { it.text.isNotEmpty() }
        if (lines.isEmpty()) return ""
        val widest = lines.maxOf { it.right - it.left }
        // Mostly lines starting with an amount or a bullet: a list (ingredients), every line its own item.
        if (lines.count { listStart.containsMatchIn(it.text) } * 2 > lines.size) {
            return lines.joinToString("\n") { it.text }
        }
        val out = mutableListOf<StringBuilder>()
        var previous: io.github.stableboy1.cookbook.platform.TextLine? = null
        for (line in lines) {
            val last = out.lastOrNull()
            val prev = previous
            val continues = last != null && prev != null &&
                !newItem.containsMatchIn(line.text) &&
                // The previous line ran (nearly) to the full width and didn't end a sentence or heading.
                prev.right - prev.left >= widest * 0.75f && prev.text.length >= 25 &&
                prev.text.last() !in ".!?:"
            if (continues && last != null) {
                if (last.endsWith("-") && line.text.first().isLowerCase()) last.setLength(last.length - 1) else last.append(' ')
                last.append(line.text)
            } else {
                out.add(StringBuilder(line.text))
            }
            previous = line
        }
        return out.joinToString("\n")
    }
}
