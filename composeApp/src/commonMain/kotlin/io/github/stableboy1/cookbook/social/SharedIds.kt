package io.github.stableboy1.cookbook.social

/**
 * Numbers of the recipes you share online ("Friends can see my recipes"). Every phone or iPad numbers
 * its own recipes 1, 2, 3…, so two devices on one account would overwrite and delete each other's
 * copies. The server number is therefore: device number * 2^32 + the recipe's number on that device.
 * Copies from app versions before build 157 have no device (0).
 */
object SharedIds {
    /** Keeps server numbers below 2^53, exact in every kind of JSON. */
    const val MAX_DEVICE = (1L shl 20) - 1
    private const val SHIFT = 32

    data class Copy(val serverId: Long, val updatedAt: Long, val title: String)

    fun serverId(device: Long, localId: Long): Long = (device shl SHIFT) + localId

    fun deviceOf(serverId: Long): Long = serverId shr SHIFT

    private fun localOf(serverId: Long): Long = serverId and ((1L shl SHIFT) - 1)

    /** A title as the server keeps it. */
    fun title(title: String): String = title.trim().take(200).ifEmpty { "?" }

    private fun key(title: String): String = title(title).lowercase()

    /**
     * The server numbers this [device] should remove:
     * - its own copies of recipes that are gone here, and the same recipe (by title) copied by your
     *   other devices: a device that still has it puts it back;
     * - old copies without a device that this device made itself (it uploads them under its own number).
     */
    fun plan(device: Long, recipes: List<RecipeUpload>, server: List<Copy>): Set<Long> {
        val here = recipes.associateBy { it.localId }
        val titlesHere = recipes.map { key(it.title) }.toSet()
        val goneHere = server.filter { deviceOf(it.serverId) == device && localOf(it.serverId) !in here }
        val goneTitles = goneHere.map { key(it.title) }.toSet() - titlesHere
        return buildSet {
            goneHere.forEach { add(it.serverId) }
            for (copy in server) {
                if (deviceOf(copy.serverId) == device) continue
                if (key(copy.title) in goneTitles) add(copy.serverId)
                val mine = here[copy.serverId]
                if (deviceOf(copy.serverId) == 0L && mine != null && (mine.updatedAt == copy.updatedAt || key(mine.title) == key(copy.title))) {
                    add(copy.serverId)
                }
            }
        }
    }

    /** The same recipe on two of a friend's devices shows once (the newest); two on one device both stay. */
    fun <T> withoutDoubles(rows: List<T>, id: (T) -> Long, title: (T) -> String, updatedAt: (T) -> Long): List<T> =
        rows.groupBy { key(title(it)) }.values.flatMap { same ->
            val newest = same.maxBy(updatedAt)
            same.filter { deviceOf(id(it)) == deviceOf(id(newest)) }
        }
}
