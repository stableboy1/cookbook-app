package io.github.stableboy1.cookbook.data

/** Where an item is in the shop, in the order the list shows them. */
enum class Aisle { PRODUCE, MEAT_FISH, DAIRY, BAKERY, PANTRY, FROZEN, DRINKS, OTHER }

/**
 * Guesses the aisle of a shopping item from English and Dutch words. No server, no AI:
 * a word list. Words that say how it's sold ("frozen", "powder", "stock") win first,
 * then the longest matching word ("butternut" beats "butter", "bloemkool" beats "bloem").
 */
object ShoppingAisles {

    /** Words that decide the aisle whatever else the name says ("chicken stock", "frozen peas"). */
    private val overrides: List<Pair<String, Aisle>> = buildList {
        listOf("frozen", "diepvries", "bevroren", "ice cream", "roomijs").forEach { add(it to Aisle.FROZEN) }
        listOf(
            "stock", "broth", "bouillon", "fond", "paste", "puree", "powder", "poeder", "dried", "gedroogd",
            "canned", "tinned", "in blik", "sauce", "saus", "ketchup", "mayonnaise", "mayo", "mustard", "mosterd",
            "vinegar", "azijn", "coconut milk", "kokosmelk", "peanut butter", "pindakaas", "olive oil", "olijfolie",
        ).forEach { add(it to Aisle.PANTRY) }
    }

    /** Short words only count as a whole word ("ui" is not in "fruit", "ei" is not in "prei"). */
    private val wholeWords = setOf("ui", "ei", "sla", "kip", "vis", "lam", "ham", "rum", "tea", "thee", "wrap", "water", "room", "sap", "kool", "munt", "ijs", "egg", "port", "oil", "olie", "bun", "lime", "mint", "dill", "peas", "pea", "corn", "mais", "pear", "peer", "rice", "salt", "fond", "gin", "cod", "jam", "beet", "soy")

    private val words: Map<Aisle, List<String>> = mapOf(
        Aisle.PRODUCE to listOf(
            "onion", "ui", "uien", "sjalot", "shallot", "spring onion", "lente-ui", "scallion", "garlic", "knoflook",
            "tomato", "tomaat", "tomaten", "potato", "aardappel", "sweet potato", "zoete aardappel", "carrot", "wortel",
            "bell pepper", "red pepper", "green pepper", "yellow pepper", "paprika", "chili", "chilli", "jalapeno",
            "lettuce", "sla", "rucola", "arugula", "spinach", "spinazie", "kale", "boerenkool", "cucumber", "komkommer",
            "zucchini", "courgette", "aubergine", "eggplant", "broccoli", "cauliflower", "bloemkool", "cabbage", "kool",
            "spitskool", "leek", "prei", "celery", "selder", "mushroom", "champignon", "lemon", "citroen", "lime", "limoen",
            "apple", "appel", "banana", "banaan", "orange", "sinaasappel", "berry", "berries", "bessen", "strawberr",
            "aardbei", "framboos", "frambozen", "raspberr", "blueberr", "blauwe bes", "avocado", "ginger", "gember",
            "basil", "basilicum", "parsley", "peterselie", "coriander", "koriander", "cilantro", "mint", "munt", "dill",
            "dille", "thyme", "tijm", "rosemary", "rozemarijn", "bieslook", "chives", "peas", "pea", "erwt", "green bean",
            "sperzieboon", "boontjes", "corn", "mais", "pumpkin", "pompoen", "squash", "butternut", "fruit", "mango",
            "pear", "peer", "grape", "druif", "druiven", "radish", "radijs", "beet", "biet", "asparagus", "asperge",
            "fennel", "venkel", "salad", "kiwi", "pineapple", "ananas", "melon", "meloen", "peach", "perzik", "witloof",
            "endive", "tauge", "bean sprout", "pak choi", "paksoi",
        ),
        Aisle.MEAT_FISH to listOf(
            "chicken", "kip", "kipfilet", "kippen", "beef", "rund", "pork", "varken", "bacon", "spek", "ham", "mince",
            "minced", "gehakt", "sausage", "worst", "lamb", "lam", "turkey", "kalkoen", "steak", "biefstuk", "filet",
            "fish", "vis", "salmon", "zalm", "tuna", "tonijn", "shrimp", "prawn", "garnaal", "garnalen", "cod",
            "kabeljauw", "mussel", "mossel", "chorizo", "salami", "pancetta", "prosciutto", "duck", "eend", "veal",
            "kalf", "ribs", "spareribs", "schnitzel", "burger", "meat", "vlees", "lardons", "spekblokjes",
        ),
        Aisle.DAIRY to listOf(
            "milk", "melk", "butter", "boter", "cream", "room", "slagroom", "kookroom", "cheese", "kaas", "yoghurt",
            "yogurt", "egg", "eggs", "ei", "eieren", "mozzarella", "parmesan", "parmezaan", "parmigiano", "feta",
            "ricotta", "mascarpone", "creme fraiche", "kwark", "skyr", "cheddar", "gouda", "burrata", "halloumi",
        ),
        Aisle.BAKERY to listOf(
            "bread", "brood", "broodje", "bun", "baguette", "tortilla", "wrap", "pita", "croissant", "ciabatta",
            "bagel", "naan", "sandwich", "focaccia", "pistolet",
        ),
        Aisle.PANTRY to listOf(
            "flour", "bloem", "meel", "sugar", "suiker", "salt", "zout", "pepper", "peper", "rice", "rijst", "pasta",
            "spaghetti", "noodle", "noedel", "penne", "macaroni", "lasagne", "tagliatelle", "oats", "havermout",
            "lentil", "linzen", "chickpea", "kikkererwt", "bean", "bonen", "nuts", "noot", "noten", "almond",
            "amandel", "walnut", "cashew", "pecan", "pistache", "chocolate", "chocola", "cacao", "cocoa", "yeast",
            "gist", "baking soda", "bakpoeder", "vanilla", "vanille", "cinnamon", "kaneel", "cumin", "komijn",
            "curry", "spice", "kruiden", "oregano", "nutmeg", "nootmuskaat", "couscous", "quinoa", "bulgur",
            "cornstarch", "maizena", "breadcrumb", "paneermeel", "raisin", "rozijn", "honey", "honing", "syrup",
            "siroop", "jam", "confituur", "soy", "soja", "oil", "olie", "seed", "zaad", "zaden", "sesam", "tahini",
            "coconut", "kokos", "gelatine", "pesto", "olive", "olijf", "capers", "kappertjes", "crackers", "cereal",
        ),
        Aisle.FROZEN to listOf("ijs", "ice cube", "ijsblokjes"),
        Aisle.DRINKS to listOf(
            "water", "wine", "wijn", "beer", "bier", "juice", "sap", "appelsap", "sinaasappelsap", "coffee", "koffie",
            "tea", "thee", "cola", "soda", "rum", "port", "lemonade", "limonade", "prosecco", "champagne",
            "cognac", "brandy", "whisky", "vodka", "gin", "cider", "tonic",
        ),
    )

    fun of(name: String): Aisle {
        val text = " " + TextSearch.normalize(name).replace(Regex("[^a-z0-9\\- ]"), " ").replace(Regex("\\s+"), " ").trim() + " "
        if (text.isBlank()) return Aisle.OTHER
        val tokens = text.trim().split(" ").flatMap { listOf(it, it.removeSuffix("s"), it.removeSuffix("es")) }.toSet()
        fun hits(word: String) = if (word in wholeWords) word in tokens else text.contains(word)
        overrides.firstOrNull { hits(it.first) }?.let { return it.second }
        var best: Aisle = Aisle.OTHER
        var length = 0
        for ((aisle, list) in words) {
            for (word in list) {
                if (word.length > length && hits(word)) {
                    best = aisle
                    length = word.length
                }
            }
        }
        return best
    }
}
