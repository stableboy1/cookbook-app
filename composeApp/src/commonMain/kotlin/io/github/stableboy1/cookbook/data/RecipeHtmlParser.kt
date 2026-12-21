package io.github.stableboy1.cookbook.data

import io.github.stableboy1.cookbook.platform.isAllowedLink

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** A recipe read from a web page or another app's HTML export, before it's saved. */
data class ParsedRecipe(
    val title: String,
    val ingredients: List<String>,
    val steps: List<String>,
    val notes: String,
    /** Photos the page offers (https links), best first. Nothing is downloaded unless you choose to. */
    val imageUrls: List<String> = emptyList(),
    /** A photo already downloaded and saved for this recipe. */
    val photoPath: String? = null,
    /** From the page's recipeYield ("4 servings" → 4), if it has one. */
    val servings: Int? = null,
    /** From totalTime (or prep + cook time), in minutes. */
    val totalMinutes: Int? = null,
)

/**
 * Reads recipes from HTML. Text only: nothing in the page is run or downloaded.
 *
 * 1. JSON-LD (`<script type="application/ld+json">` with a schema.org Recipe): what most
 *    recipe websites include for search engines.
 * 2. Microdata (`itemprop="recipeIngredient"` and friends): used by many recipe apps'
 *    HTML exports.
 * 3. A simple guess: the page title plus the lists under "Ingredients" and "Instructions".
 */
object RecipeHtmlParser {
    private const val MAX_TEXT = 2_000
    private const val MAX_ITEMS = 200
    private const val MAX_IMAGES = 6

    private val json = Json { isLenient = true; ignoreUnknownKeys = true }

    /** [sourceUrl] (for links) is noted in the recipe's extra info. */
    fun parse(html: String, sourceUrl: String? = null): List<ParsedRecipe> {
        val found = fromJsonLd(html).ifEmpty { fromMicrodata(html) }.ifEmpty { listOfNotNull(fromHeadings(html)) }
        // Page-wide pictures (og:image and large <img>s) only help when the page is one recipe.
        val pageImages = if (found.size == 1) pageImages(html) else emptyList()
        return found
            .map { recipe ->
                val images = (recipe.imageUrls + pageImages)
                    .mapNotNull { absoluteImageUrl(it, sourceUrl) }
                    .distinct()
                    .take(MAX_IMAGES)
                val withImages = recipe.copy(imageUrls = images)
                if (sourceUrl == null) withImages else withImages.copy(notes = listOf(recipe.notes, sourceUrl).filter { it.isNotBlank() }.joinToString("\n"))
            }
            .filter { it.title.isNotBlank() && (it.ingredients.isNotEmpty() || it.steps.isNotEmpty()) }
            .distinctBy { it.title.lowercase() }
    }

    // ---- 1. JSON-LD ----

    private val jsonLdScript = Regex(
        """<script[^>]*type\s*=\s*["']?application/ld\+json["']?[^>]*>(.*?)</script>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private fun fromJsonLd(html: String): List<ParsedRecipe> =
        jsonLdScript.findAll(html).flatMap { match ->
            val element = runCatching { json.parseToJsonElement(match.groupValues[1].trim()) }.getOrNull()
            if (element == null) emptySequence() else recipeObjects(element).mapNotNull(::fromJsonRecipe)
        }.toList()

    /** Every object with @type Recipe, also inside @graph lists or nested arrays. */
    private fun recipeObjects(element: JsonElement): Sequence<JsonObject> = when (element) {
        is JsonArray -> element.asSequence().flatMap(::recipeObjects)
        is JsonObject -> {
            val type = element["@type"]
            val isRecipe = when (type) {
                is JsonPrimitive -> type.contentOrNull.equals("Recipe", ignoreCase = true)
                is JsonArray -> type.any { (it as? JsonPrimitive)?.contentOrNull.equals("Recipe", ignoreCase = true) }
                else -> false
            }
            val inGraph = element["@graph"]?.let(::recipeObjects) ?: emptySequence()
            if (isRecipe) sequenceOf(element) + inGraph else inGraph
        }
        else -> emptySequence()
    }

    private fun fromJsonRecipe(obj: JsonObject): ParsedRecipe? {
        val title = obj.text("name") ?: return null
        val ingredients = (obj["recipeIngredient"] ?: obj["ingredients"])?.let(::texts).orEmpty()
        val steps = obj["recipeInstructions"]?.let(::instructions).orEmpty()
        val notes = listOfNotNull(
            obj.text("recipeYield")?.let { "🍽 $it" },
            obj.text("totalTime")?.let(::duration)?.let { "⏱ $it" },
        ).joinToString("   ")
        val images = obj["image"]?.let(::imageLinks).orEmpty()
        val minutes = minutesOf(obj.text("totalTime"))
            ?: sumMinutes(minutesOf(obj.text("prepTime")), minutesOf(obj.text("cookTime")))
        return ParsedRecipe(
            clean(title), limit(ingredients), limit(steps), notes, imageUrls = images,
            servings = servingsOf(obj.text("recipeYield")), totalMinutes = minutes,
        )
    }

    /** schema.org image: a link, a list of links, or ImageObjects with a url. */
    private fun imageLinks(element: JsonElement): List<String> = when (element) {
        is JsonPrimitive -> listOfNotNull(element.contentOrNull)
        is JsonArray -> element.flatMap(::imageLinks)
        is JsonObject -> listOfNotNull(((element["url"] ?: element["contentUrl"]) as? JsonPrimitive)?.contentOrNull)
    }

    private fun JsonObject.text(key: String): String? = when (val value = get(key)) {
        is JsonPrimitive -> value.contentOrNull
        is JsonArray -> (value.firstOrNull() as? JsonPrimitive)?.contentOrNull
        else -> null
    }?.let(::clean)?.takeIf { it.isNotEmpty() }

    private fun texts(element: JsonElement): List<String> = when (element) {
        is JsonPrimitive -> listOfNotNull(element.contentOrNull)
        is JsonArray -> element.flatMap(::texts)
        is JsonObject -> listOfNotNull((element["text"] as? JsonPrimitive)?.contentOrNull ?: (element["name"] as? JsonPrimitive)?.contentOrNull)
    }.map(::clean).filter { it.isNotEmpty() }

    /** A text, a list of texts, HowToStep objects, or HowToSection objects with steps inside. */
    private fun instructions(element: JsonElement): List<String> = when (element) {
        is JsonPrimitive -> element.contentOrNull?.let(::splitSteps).orEmpty()
        is JsonArray -> element.flatMap(::instructions)
        is JsonObject -> {
            val items = element["itemListElement"]
            if (items != null) {
                instructions(items)
            } else {
                listOfNotNull((element["text"] as? JsonPrimitive)?.contentOrNull ?: (element["name"] as? JsonPrimitive)?.contentOrNull)
                    .flatMap(::splitSteps)
            }
        }
    }

    /** "4 servings", "Serves 4-6" or "4" → 4 (1 to 99), else null. */
    internal fun servingsOf(text: String?): Int? =
        text?.let { Regex("""\d{1,2}""").find(it)?.value?.toIntOrNull() }?.takeIf { it in 1..99 }

    /** ISO 8601 duration (PT1H30M, P0DT2H) → minutes (1 to 5999), else null. */
    internal fun minutesOf(text: String?): Int? {
        val match = Regex("""^P(?:(\d+)D)?T?(?:(\d+)H)?(?:(\d+)M)?""").find(text?.trim()?.uppercase() ?: return null) ?: return null
        val days = match.groupValues[1].toIntOrNull() ?: 0
        val hours = match.groupValues[2].toIntOrNull() ?: 0
        val minutes = match.groupValues[3].toIntOrNull() ?: 0
        return (days * 1440 + hours * 60 + minutes).takeIf { it in 1..5999 }
    }

    private fun sumMinutes(a: Int?, b: Int?): Int? = if (a == null && b == null) null else (a ?: 0) + (b ?: 0)

    /** ISO 8601 durations like PT1H30M become "1 h 30 min". */
    private fun duration(value: String): String {
        val match = Regex("""^P(?:\d+D)?T?(?:(\d+)H)?(?:(\d+)M)?""").find(value.uppercase()) ?: return value
        val hours = match.groupValues[1].toIntOrNull() ?: 0
        val minutes = match.groupValues[2].toIntOrNull() ?: 0
        if (hours == 0 && minutes == 0) return value
        return listOfNotNull(hours.takeIf { it > 0 }?.let { "$it h" }, minutes.takeIf { it > 0 }?.let { "$it min" }).joinToString(" ")
    }

    // ---- 2. Microdata ----

    private val tag = Regex("""<(/?)([a-zA-Z][a-zA-Z0-9]*)([^>]*?)(/?)>""")
    private val voidTags = setOf("meta", "link", "img", "br", "hr", "input", "source", "wbr", "area", "base", "col", "embed", "param", "track")

    private class Element(val name: String, val attrs: String, val start: Int, var innerStart: Int, var end: Int = -1)

    /** All elements with their position, matched up open/close (tolerant of sloppy HTML). */
    private fun elements(html: String): List<Element> {
        val result = mutableListOf<Element>()
        val stack = ArrayDeque<Element>()
        for (m in tag.findAll(html)) {
            val name = m.groupValues[2].lowercase()
            if (m.groupValues[1] == "/") {
                val index = stack.indexOfLast { it.name == name }
                if (index >= 0) {
                    while (stack.size > index + 1) stack.removeLast().end = m.range.first
                    stack.removeLast().end = m.range.first
                }
            } else {
                val element = Element(name, m.groupValues[3], m.range.first, m.range.last + 1)
                result += element
                if (name in voidTags || m.groupValues[4] == "/") element.end = element.innerStart else stack.addLast(element)
            }
        }
        stack.forEach { it.end = html.length }
        return result
    }

    private fun attr(attrs: String, name: String): String? =
        Regex("""(?:^|\s)$name\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""", RegexOption.IGNORE_CASE).find(attrs)
            ?.let { it.groupValues[1].ifEmpty { it.groupValues[2] }.ifEmpty { it.groupValues[3] } }

    private fun fromMicrodata(html: String): List<ParsedRecipe> {
        val all = elements(html)
        val scopes = all.filter { attr(it.attrs, "itemtype")?.contains("Recipe", ignoreCase = true) == true }
        return scopes.mapNotNull { scope ->
            val inside = all.filter { it.start > scope.start && it.start < scope.end }
            fun props(vararg names: String) = inside.filter { el ->
                attr(el.attrs, "itemprop")?.split(' ')?.any { it in names } == true
            }
            fun value(el: Element) = attr(el.attrs, "content") ?: html.substring(el.innerStart, el.end)

            val title = props("name").firstOrNull()?.let { clean(value(it)) }?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val ingredients = props("recipeIngredient", "ingredients").flatMap { splitLines(value(it)) }
            val steps = props("recipeInstructions").flatMap { splitSteps(value(it)) }
            val notes = listOfNotNull(
                props("recipeYield").firstOrNull()?.let { clean(value(it)) }?.takeIf { it.isNotEmpty() }?.let { "🍽 $it" },
                props("totalTime").firstOrNull()?.let { duration(clean(value(it))) }?.takeIf { it.isNotEmpty() }?.let { "⏱ $it" },
            ).joinToString("   ")
            val images = props("image").mapNotNull { attr(it.attrs, "src") ?: attr(it.attrs, "content") ?: attr(it.attrs, "href") }
            fun first(name: String) = props(name).firstOrNull()?.let { clean(value(it)) }
            ParsedRecipe(
                title, limit(ingredients), limit(steps), notes, imageUrls = images,
                servings = servingsOf(first("recipeYield")),
                totalMinutes = minutesOf(first("totalTime"))
                    ?: sumMinutes(minutesOf(first("prepTime")), minutesOf(first("cookTime"))),
            )
        }
    }

    // ---- Pictures ----

    private val skipImage = Regex("""logo|icon|avatar|sprite|badge|pixel|spinner|placeholder|\.svg|\.gif""", RegexOption.IGNORE_CASE)

    /** The page's share picture (og:image / twitter:image), then photos in the page itself. */
    private fun pageImages(html: String): List<String> {
        val all = elements(html)
        val meta = all.filter { it.name == "meta" }.mapNotNull { el ->
            val key = (attr(el.attrs, "property") ?: attr(el.attrs, "name"))?.lowercase()
            if (key == "og:image" || key == "og:image:url" || key == "twitter:image") attr(el.attrs, "content") else null
        }
        val imgs = all.filter { it.name == "img" }.mapNotNull { el ->
            val width = attr(el.attrs, "width")?.toIntOrNull()
            if (width != null && width < 200) return@mapNotNull null
            (attr(el.attrs, "data-src") ?: attr(el.attrs, "src"))?.takeIf { !it.startsWith("data:") }
        }
        return (meta + imgs).filterNot { skipImage.containsMatchIn(it) }
    }

    /** An https link to a picture, made absolute against the page address. */
    internal fun absoluteImageUrl(raw: String, base: String?): String? {
        val link = decode(raw.trim())
        if (link.isEmpty() || link.length > 2_000) return null
        val absolute = when {
            link.startsWith("https://", ignoreCase = true) -> link
            link.startsWith("http://", ignoreCase = true) -> "https://" + link.substring(7)
            link.startsWith("//") -> "https:$link"
            base == null -> return null
            link.startsWith("/") -> Regex("""^https://[^/?#]+""", RegexOption.IGNORE_CASE).find(base)?.value?.plus(link) ?: return null
            else -> {
                val page = base.substringBefore('#').substringBefore('?')
                val folder = if (page.count { it == '/' } <= 2) page else page.substringBeforeLast('/')
                "$folder/$link"
            }
        }
        return absolute.takeIf { isAllowedLink(it) && ' ' !in it }
    }

    // ---- 3. Headings ----

    private val ingredientHeading = Regex("""ingredi|ingrediënt|zutaten""", RegexOption.IGNORE_CASE)
    private val stepsHeading = Regex("""instruction|direction|method|preparation|steps|bereiding|werkwijze|zubereitung""", RegexOption.IGNORE_CASE)

    private fun fromHeadings(html: String): ParsedRecipe? {
        val all = elements(html)
        val title = (all.firstOrNull { it.name == "h1" } ?: all.firstOrNull { it.name == "title" })
            ?.let { clean(html.substring(it.innerStart, it.end)) }
            ?.takeIf { it.isNotEmpty() } ?: return null
        val headings = all.filter { it.name.matches(Regex("h[1-6]|strong|b|p")) }
        fun listAfter(pattern: Regex): List<String> {
            val heading = headings.firstOrNull { pattern.containsMatchIn(clean(html.substring(it.innerStart, it.end)).take(40)) }
                ?: return emptyList()
            val list = all.firstOrNull { (it.name == "ul" || it.name == "ol") && it.start > heading.end } ?: return emptyList()
            return all.filter { it.name == "li" && it.start > list.start && it.start < list.end }
                .map { clean(html.substring(it.innerStart, it.end)) }
                .filter { it.isNotEmpty() }
        }
        return ParsedRecipe(title, limit(listAfter(ingredientHeading)), limit(listAfter(stepsHeading)), "")
    }

    // ---- Text helpers ----

    private val blockBreak = Regex("""<\s*(br|/p|/li|/div|/h[1-6]|/tr)\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val anyTag = Regex("""<[^>]*>""")
    private val scriptOrStyle = Regex("""<(script|style)\b.*?</\1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    /** Lines of text in an HTML fragment (paragraphs, list items, line breaks). */
    private fun splitLines(fragment: String): List<String> =
        decode(fragment.replace(scriptOrStyle, " ").replace(blockBreak, "\n").replace(anyTag, " "))
            .lines()
            .map { it.replace(Regex("""\s+"""), " ").trim().take(MAX_TEXT) }
            .filter { it.isNotEmpty() }

    /** Steps: one per line, without "1." or "Step 1:" numbering. */
    private fun splitSteps(fragment: String): List<String> =
        splitLines(fragment)
            .map { it.replace(Regex("""^(?:step\s*\d+[:.)]?|stap\s*\d+[:.)]?|\d+[.)])\s*""", RegexOption.IGNORE_CASE), "").trim() }
            .filter { it.isNotEmpty() }

    /** One line of plain text from an HTML fragment. */
    fun clean(fragment: String): String =
        decode(fragment.replace(scriptOrStyle, " ").replace(anyTag, " ")).replace(Regex("""\s+"""), " ").trim().take(MAX_TEXT)

    private val entity = Regex("""&(#x[0-9a-fA-F]+|#\d+|[a-zA-Z][a-zA-Z0-9]*);""")
    private val named = mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ",
        "frac12" to "½", "frac14" to "¼", "frac34" to "¾", "deg" to "°", "eacute" to "é", "euml" to "ë",
        "iuml" to "ï", "egrave" to "è", "ndash" to "–", "mdash" to "—", "rsquo" to "’", "lsquo" to "‘",
        "rdquo" to "”", "ldquo" to "“", "hellip" to "…", "times" to "×",
    )

    internal fun decode(text: String): String = entity.replace(text) { m ->
        val code = m.groupValues[1]
        when {
            code.startsWith("#x") -> code.drop(2).toIntOrNull(16)?.let(::codePoint)
            code.startsWith("#") -> code.drop(1).toIntOrNull()?.let(::codePoint)
            else -> named[code]
        } ?: m.value
    }

    private fun codePoint(cp: Int): String? = when {
        cp in 0..0xFFFF -> cp.toChar().toString()
        cp in 0x10000..0x10FFFF -> {
            val v = cp - 0x10000
            charArrayOf((0xD800 + (v shr 10)).toChar(), (0xDC00 + (v and 0x3FF)).toChar()).concatToString()
        }
        else -> null
    }

    private fun limit(items: List<String>) = items.take(MAX_ITEMS)
}
