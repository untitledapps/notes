package app.untitlednotes.data

/**
 * A store's list, as plain text for another app ("Share"): the store's name, then what is left
 * to buy, by aisle when it walks them. Pure, so it can be tested; [SharedText.asGroceries] reads
 * it back (the name and the aisles are lines without a "- ", so they are left out).
 */
object GroceryShare {
    /** Null when there is nothing left to buy. [otherAisle] names the items with no aisle. */
    fun text(store: Store, groceries: List<GroceryItem>, otherAisle: String): String? {
        val toBuy = groceries.filter { it.storeId == store.id && !it.checked }
        if (toBuy.isEmpty()) return null
        fun lines(items: List<GroceryItem>) = items.joinToString("\n") { item ->
            "- " + listOf(item.quantity.trim(), item.name.trim()).filter { it.isNotEmpty() }.joinToString(" ")
        }
        val parts = mutableListOf(store.name.trim())
        if (store.usesAisles) {
            val byAisle = toBuy.groupBy { it.aisleId }
            store.aisles.forEach { aisle -> byAisle[aisle.id]?.let { parts += aisle.name.trim() + "\n" + lines(it) } }
            toBuy.filter { item -> store.aisles.none { it.id == item.aisleId } }
                .takeIf { it.isNotEmpty() }?.let { parts += otherAisle + "\n" + lines(it) }
        } else {
            parts += lines(toBuy)
        }
        return parts.joinToString("\n\n")
    }
}

/** A note as plain text for another app: its title on the first line (a messaging app drops the subject), then its text. */
object NoteShare {
    fun text(note: Note): String = listOf(note.title.trim(), note.body.trim()).filter { it.isNotEmpty() }.joinToString("\n\n")
}
