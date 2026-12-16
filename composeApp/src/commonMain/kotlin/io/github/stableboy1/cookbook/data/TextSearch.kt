package io.github.stableboy1.cookbook.data

/** Search and sort without caring about case or accents: "creme" finds "Crème brûlée". */
object TextSearch {

    private val plain: Map<Char, String> = buildMap {
        fun map(chars: String, to: String) = chars.forEach { put(it, to) }
        map("àáâãäåāăą", "a")
        map("çćčĉċ", "c")
        map("ďđ", "d")
        map("èéêëēĕėęě", "e")
        map("ĝğġģ", "g")
        map("ìíîïĩīĭįı", "i")
        map("ñńņňŉ", "n")
        map("òóôõöøōŏő", "o")
        map("ŕŗř", "r")
        map("śŝşšș", "s")
        map("ţťțŧ", "t")
        map("ùúûüũūŭůűų", "u")
        map("ýÿŷ", "y")
        map("źżž", "z")
        put('æ', "ae")
        put('œ', "oe")
        put('ß', "ss")
        put('ł', "l")
    }

    /** Lowercase, without accents. */
    fun normalize(text: String): String {
        val lower = text.lowercase()
        if (lower.all { it.code < 128 }) return lower
        val out = StringBuilder(lower.length)
        for (c in lower) out.append(plain[c] ?: c)
        return out.toString()
    }

    /** True when [text] contains every word of [query] (any order, case and accents ignored). */
    fun matches(text: String, query: String): Boolean {
        val words = normalize(query).split(' ', '\t', '\n').filter { it.isNotEmpty() }
        if (words.isEmpty()) return true
        val haystack = normalize(text)
        return words.all { it in haystack }
    }
}
