package app.untitlednotes.data

import io.github.untitledapps.kit.whatsnew.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.contract.NotesContract.TYPE_GROCERY
import io.github.untitledapps.contract.NotesContract.TYPE_NOTE
import io.github.untitledapps.contract.NotesContract.TYPE_TASK
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ItemSearchTest {
    private val all = setOf(TYPE_NOTE, TYPE_TASK, TYPE_GROCERY)
    private val notes = listOf(
        Note(1, "Recipes", "## Dessert\n- Crème brûlée\n- Tarte", updatedAt = 10),
        Note(2, "", "Call the plumber\nabout the crème", updatedAt = 30),
        Note(3, "Bank", "PIN 1234 crème", locked = true, updatedAt = 20),
        Note(4, "", "secret crème", locked = true, updatedAt = 40),
    )
    private val tasks = listOf(
        TaskItem(10, "Buy creme fraiche", detail = "for Sunday", tags = listOf("Home")),
        TaskItem(11, "Crème glacée", done = true, completedAt = 5),
    )
    private val stores = listOf(Store(20, "Market"))
    private val groceries = listOf(GroceryItem(21, 20, "Crème", quantity = "2"))

    private fun search(q: String, types: Set<String> = all, limit: Int = 20) =
        ItemSearch.search(q, limit, types, notes, tasks, stores, groceries)

    @Test
    fun ignoresCaseAndAccentsAndRanksTitlesFirst() {
        val found = search("CREME")
        // Titles starting with it (to do before done), then a word of the title, then bodies (latest first).
        assertEquals(listOf(21L, 11L, 10L, 2L, 1L), found.map { it.id })
        assertEquals(TYPE_GROCERY to "Market", found[0].type to found[0].listName)
        assertEquals("2", found[0].snippet)
        assertEquals(true, found[1].done)
        assertEquals("Home", found[2].listName)
    }

    @Test
    fun noteSnippetIsTheMatchingLineWithoutMarkdown() {
        val recipe = search("brulee").single()
        assertEquals("Recipes", recipe.title)
        assertEquals("Crème brûlée", recipe.snippet)
    }

    @Test
    fun untitledNoteUsesItsFirstLine() {
        val n = search("plumber").single()
        assertEquals("Call the plumber", n.title)
        assertEquals("about the crème", n.snippet)
    }

    @Test
    fun lockedNotesShowAndMatchTheirTitleOnly() {
        assertTrue(search("1234").isEmpty())
        assertTrue(search("secret").isEmpty())
        val bank = search("bank").single()
        assertTrue(bank.locked)
        assertNull(bank.snippet)
    }

    @Test
    fun typesAndLimitApply() {
        assertEquals(listOf(10L, 11L), search("creme", setOf(TYPE_TASK)).map { it.id }.sorted())
        assertEquals(2, search("creme", limit = 2).size)
        assertTrue(search("  ").isEmpty())
    }

    @Test
    fun recentListsLatestNotesThenTasksThenGroceries() {
        val r = ItemSearch.recent(2, all, notes, tasks.filterNot { it.done }, stores, groceries)
        assertEquals(listOf(4L, 2L, 10L, 21L), r.map { it.id })
        assertEquals("", r[0].title) // untitled locked note: nothing of it shows
        assertNull(r[0].snippet)
    }

    @Test
    fun plainDropsMarkers() {
        assertEquals("Milk", ItemSearch.plain("- [x] **Milk**"))
        assertEquals("Title", ItemSearch.plain("### Title"))
    }
}
