package app.untitlednotes.data

import io.github.untitledapps.kit.whatsnew.*

import io.github.untitledapps.kit.theme.*

import org.junit.Assert.assertEquals
import org.junit.Test

class LabelsTest {
    private data class Item(val name: String, val tags: List<String> = emptyList())

    @Test fun `unlabeled first, then labels alphabetically, order kept inside`() {
        val items = listOf(Item("a", listOf("work")), Item("b"), Item("c", listOf("home", "work")), Item("d", listOf("work")), Item("e"))
        val groups = groupByFirstTag(items) { it.tags }
        assertEquals(listOf(null, "home", "work"), groups.map { it.first })
        assertEquals(listOf("b", "e"), groups[0].second.map { it.name })
        assertEquals(listOf("a", "d"), groups[2].second.map { it.name })
    }

    @Test fun `groups follow the user's label order, unknown labels last`() {
        val items = listOf(Item("a", listOf("home")), Item("b", listOf("Work")), Item("c", listOf("zen")), Item("d", listOf("art")), Item("e"))
        val groups = groupByFirstTag(items, order = listOf("work", "Home")) { it.tags }
        assertEquals(listOf(null, "Work", "home", "art", "zen"), groups.map { it.first })
    }

    @Test fun `tasks put the unlabeled ones last`() {
        val items = listOf(Item("a"), Item("b", listOf("home")), Item("c"))
        val groups = groupByFirstTag(items, untaggedLast = true) { it.tags }
        assertEquals(listOf("home", null), groups.map { it.first })
        assertEquals(listOf("a", "c"), groups[1].second.map { it.name })
    }

    @Test fun `an item with several labels goes under the one ordered first`() {
        val items = listOf(Item("a", listOf("home", "work")))
        val groups = groupByFirstTag(items, order = listOf("work", "home")) { it.tags }
        assertEquals(listOf("work"), groups.map { it.first })
        assertEquals(listOf("work", "home", "zen"), orderTags(listOf("zen", "home", "work"), listOf("work", "home")))
    }

    @Test fun `labels differing only by case are one group`() {
        val groups = groupByFirstTag(listOf(Item("a", listOf("Work")), Item("b", listOf("work")))) { it.tags }
        assertEquals(1, groups.size)
        assertEquals(2, groups[0].second.size)
    }

    @Test fun `old notes stored as pinned load as favorites`() {
        val note = AppJson.decodeFromString(Note.serializer(), """{"id":1,"title":"t","body":"b","pinned":true}""")
        assertEquals(true, note.favorite)
        assertEquals(emptyList<String>(), note.tags)
    }
}
