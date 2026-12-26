package app.untitlednotes.data

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import io.github.untitledapps.contract.NotesContract

/** A row of the data provider (see NotesContract.Items). Pure, so it can be tested. */
data class FoundItem(
    val id: Long,
    val type: String,
    val title: String,
    val snippet: String?,
    val updatedAt: Long?,
    val done: Boolean?,
    val listName: String?,
    val locked: Boolean = false,
)

/** What other Untitled apps find in the app: notes, tasks and groceries, searched alike. */
object ItemSearch {
    private const val SNIPPET_MAX = 140

    /**
     * Items matching [query] (case and accents ignored), best first: title starting with it,
     * a word of the title starting with it, title containing it, then the rest of the item.
     * A locked note matches on its title only and shows no snippet.
     */
    fun search(
        query: String,
        limit: Int,
        types: Set<String>,
        notes: List<Note>,
        tasks: List<TaskItem>,
        stores: List<Store>,
        groceries: List<GroceryItem>,
    ): List<FoundItem> {
        val key = query.trim().searchKey()
        if (key.isEmpty()) return emptyList()
        val found = ArrayList<Pair<Int, FoundItem>>()
        fun rank(title: String, rest: List<String>): Int? {
            val t = title.searchKey()
            return when {
                t.startsWith(key) -> 0
                Regex("""\W""").split(t).any { it.startsWith(key) } -> 1
                key in t -> 2
                rest.any { key in it.searchKey() } -> 3
                else -> null
            }
        }
        if (NotesContract.TYPE_NOTE in types) notes.forEach { n ->
            val r = rank(n.shownTitle(), if (n.locked) emptyList() else listOf(n.body)) ?: return@forEach
            found += r to n.found(key.takeIf { r == 3 })
        }
        if (NotesContract.TYPE_TASK in types) tasks.forEach { t ->
            val r = rank(t.text, listOf(t.detail) + t.steps.map { it.text }) ?: return@forEach
            found += r to t.found()
        }
        if (NotesContract.TYPE_GROCERY in types) {
            val storeNames = stores.associate { it.id to it.name }
            groceries.forEach { g ->
                val r = rank(g.name, emptyList()) ?: return@forEach
                found += r to g.found(storeNames[g.storeId])
            }
        }
        return found
            .sortedWith(compareBy<Pair<Int, FoundItem>> { it.first }.thenBy { it.second.done == true }.thenByDescending { it.second.updatedAt ?: 0 })
            .take(limit)
            .map { it.second }
    }

    /** The latest of each type, [limit] of each: notes last edited, tasks to do in the app's order, groceries to buy. */
    fun recent(
        limit: Int,
        types: Set<String>,
        notes: List<Note>,
        shownTasks: List<TaskItem>,
        stores: List<Store>,
        groceries: List<GroceryItem>,
    ): List<FoundItem> = buildList {
        if (NotesContract.TYPE_NOTE in types) notes.sortedByDescending { it.updatedAt }.take(limit).forEach { add(it.found(null)) }
        if (NotesContract.TYPE_TASK in types) shownTasks.take(limit).forEach { add(it.found()) }
        if (NotesContract.TYPE_GROCERY in types) {
            val order = stores.withIndex().associate { it.value.id to it.index }
            val storeNames = stores.associate { it.id to it.name }
            groceries.filter { !it.checked && it.storeId in order }.sortedBy { order[it.storeId] }.take(limit)
                .forEach { add(it.found(storeNames[it.storeId])) }
        }
    }

    /** Its title; untitled, its first line (none for a locked note). */
    private fun Note.shownTitle(): String = when {
        title.isNotBlank() -> title.trim()
        locked -> ""
        else -> body.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }?.let(::plain).orEmpty()
    }

    private fun Note.found(key: String?): FoundItem {
        val lines = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val shownTitle = shownTitle()
        val snippet = if (locked) null else {
            val rest = if (title.isBlank()) lines.drop(1) else lines
            val line = key?.let { k -> rest.firstOrNull { k in it.searchKey() } } ?: rest.firstOrNull()
            line?.let { plain(it).take(SNIPPET_MAX) }?.takeIf { it.isNotEmpty() }
        }
        return FoundItem(id, NotesContract.TYPE_NOTE, shownTitle.take(SNIPPET_MAX), snippet, updatedAt, null, tags.firstOrNull(), locked)
    }

    private fun TaskItem.found() =
        FoundItem(id, NotesContract.TYPE_TASK, text, detail.trim().takeIf { it.isNotEmpty() }?.take(SNIPPET_MAX), completedAt, done, tags.firstOrNull())

    private fun GroceryItem.found(store: String?) =
        FoundItem(id, NotesContract.TYPE_GROCERY, name, quantity.trim().takeIf { it.isNotEmpty() }, checkedAt.takeIf { it > 0 }, checked, store)

    private val MARKUP = Regex("""^(?:#{1,6}\s+|[-*+]\s+\[[ xX]]\s+|[-*+>]\s+|\d+[.)]\s+)""")

    /** A Markdown line without its heading, list or checkbox marker, nor bold/italic stars. */
    internal fun plain(line: String): String = line.trim().replace(MARKUP, "").replace(Regex("""\*\*|__|~~"""), "").trim()
}
