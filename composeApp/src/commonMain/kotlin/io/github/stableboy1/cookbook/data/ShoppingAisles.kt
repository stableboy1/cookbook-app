package io.github.stableboy1.cookbook.data

/** Where an item is in the shop, in the order the list shows them. */
enum class Aisle { PRODUCE, MEAT_FISH, DAIRY, BAKERY, PANTRY, FROZEN, DRINKS, OTHER }

/**
 * Guesses the aisle of a shopping item from its name, with a word list ([ShoppingWords], English
 * and Dutch). No server and no AI. In order:
 * 1. Words that say how it's sold win ("frozen peas", "chicken stock", "olijfolie").
 * 2. Otherwise the best match: a known phrase ("white wine"), then a whole word ("onions" = onion),
 *    then a Dutch compound by its last part ("geitenkaas" → kaas), then by its first part
 *    ("kippenpoten" → kippen). Longer words beat shorter ones ("butternut" beats "butter").
 * Items moved by hand (on this phone, or by enough Yummi users) are looked up before all this,
 * in [ShoppingList.combine].
 */
object ShoppingAisles {

    private class Word(val text: String, val phrase: Boolean)

    private fun parse(list: String): List<Word> =
        list.split(',').map { clean(it) }.filter { it.isNotEmpty() }.distinct().map { Word(it, ' ' in it) }

    private val soldAs: List<Pair<Aisle, List<Word>>> by lazy { ShoppingWords.SOLD_AS.map { (a, l) -> a to parse(l) } }
    private val words: List<Pair<Aisle, List<Word>>> by lazy { ShoppingWords.WORDS.map { (a, l) -> a to parse(l) } }

    /** Lowercase, no accents, no notes in brackets or after a comma, only letters and digits. */
    internal fun clean(name: String): String =
        TextSearch.normalize(name).replace(Regex("\\([^)]*\\)"), " ").substringBefore(",")
            .replace(Regex("[^a-z0-9' ]"), " ").replace("'", "").replace(Regex("\\s+"), " ").trim()

    /** A word and its likely singular forms: onions → onion, tomatoes → tomato, uien → ui, berries → berry. */
    private fun forms(token: String): Set<String> = buildSet {
        add(token)
        if (token.length > 3) {
            if (token.endsWith("s")) add(token.dropLast(1))
            if (token.endsWith("es")) add(token.dropLast(2))
            if (token.endsWith("ies")) add(token.dropLast(3) + "y")
            if (token.endsWith("en")) add(token.dropLast(2))
            if (token.endsWith("jes")) add(token.dropLast(3))
            if (token.endsWith("je")) add(token.dropLast(2))
        } else if (token.length == 3 && token.endsWith("s")) {
            add(token.dropLast(1))
        }
    }

    /** How well [word] fits: 0 = not; higher tiers are surer, and longer words beat shorter ones. */
    private fun score(word: Word, text: String, singular: String, tokens: List<Set<String>>, minCompound: Int): Int {
        val len = word.text.length
        if (word.phrase) {
            return if (" ${word.text} " in " $text " || " ${word.text} " in " $singular ") 4000 + len else 0
        }
        if (tokens.any { word.text in it }) return 3000 + len
        if (len < minCompound) return 0
        if (tokens.any { forms -> forms.any { it.length > len + 1 && it.endsWith(word.text) } }) return 2000 + len
        if (tokens.any { forms -> forms.any { it.length > len + 1 && it.startsWith(word.text) } }) return 1000 + len
        // (Only the main word list matches by the first part; how it's sold only counts at the end: "aardbeienjam".)
        return 0
    }

    private fun best(list: List<Pair<Aisle, List<Word>>>, text: String, compoundPrefix: Boolean): Aisle? {
        val raw = text.split(' ')
        val tokens = raw.map { forms(it) }
        val singular = raw.joinToString(" ") { t -> forms(t).minByOrNull { it.length } ?: t }
        var best: Aisle? = null
        var top = 0
        for ((aisle, ws) in list) {
            for (w in ws) {
                var s = score(w, text, singular, tokens, minCompound = if (compoundPrefix) 4 else 3)
                if (!compoundPrefix && s in 1000 until 2000) s = 0
                if (s > top) {
                    top = s
                    best = aisle
                }
            }
        }
        return best
    }

    fun of(name: String): Aisle {
        val found = match(clean(name))
        if (found != null) return found
        // "cantherellen (of andere champignons)": unknown word, but the part in brackets helps.
        val inBrackets = Regex("\\(([^)]*)\\)").findAll(name).map { it.groupValues[1] }.joinToString(" ")
        return match(clean(inBrackets)) ?: Aisle.OTHER
    }

    private fun match(text: String): Aisle? {
        if (text.isEmpty()) return null
        best(soldAs, text, compoundPrefix = false)?.let { return it }
        return best(words, text, compoundPrefix = true)
    }
}
