package app.untitlednotes.data

import io.github.untitledapps.kit.whatsnew.*

import io.github.untitledapps.kit.theme.*

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedTextTest {
    @Test fun `a page shared from the browser`() {
        val s = SharedText("https://example.com/recipe", "Lemon tart")
        assertEquals("Lemon tart" to "https://example.com/recipe", s.asNote())
        assertEquals("Lemon tart" to "https://example.com/recipe", s.asTask())
    }

    @Test fun `plain text, first line is the task, the rest its note`() {
        val s = SharedText("Call the plumber\nAsk about the boiler too")
        assertEquals("Call the plumber" to "Ask about the boiler too", s.asTask())
        assertEquals("" to "Call the plumber\nAsk about the boiler too", s.asNote())
    }

    @Test fun `a note shared from the app gets its title back`() {
        // What the app sends: the title, a blank line, the text. Messaging apps drop the subject.
        assertEquals("Trip" to "- [ ] Socks\n- [ ] Charger", SharedText("Trip\n\n- [ ] Socks\n- [ ] Charger").asNote())
        // Not a title: a list line, a link, a long sentence, or nothing after it.
        assertEquals("" to "- [ ] Socks\n\n- [ ] Hat", SharedText("- [ ] Socks\n\n- [ ] Hat").asNote())
        assertEquals("" to "https://example.com\n\nGood one", SharedText("https://example.com\n\nGood one").asNote())
        val long = "This first line is far too long to be a title, it reads like a sentence that goes on and on"
        assertEquals("" to "$long\n\nMore", SharedText("$long\n\nMore").asNote())
        // A subject, when the sending app keeps it, still wins.
        assertEquals("Holidays" to "Trip\n\n- [ ] Socks", SharedText("Trip\n\n- [ ] Socks", "Holidays").asNote())
    }

    @Test fun `a subject equal to the text isn't used as a title`() {
        assertEquals("" to "Buy stamps", SharedText("Buy stamps", "Buy stamps").asNote())
    }

    @Test fun `a very long line is cut for the task, kept whole in its note`() {
        val long = "a".repeat(300)
        val (task, detail) = SharedText(long).asTask()
        assertTrue(task.length <= 201)
        assertEquals(long, detail)
    }

    @Test fun `a list becomes one item per line, markers dropped`() {
        val s = SharedText("- Milk\n• Bread\n\n* [ ] Eggs\n- [x] Butter\n2. Apples\n  Cheese  ")
        assertEquals(listOf("Milk", "Bread", "Eggs", "Butter", "Apples", "Cheese"), s.asGroceries())
    }

    @Test fun `headings of a list are not items`() {
        val recipe = SharedText("Pancakes\n\nIngredients:\n- 250 g flour\n- 3 eggs\n\nTopping\n- Maple syrup\nLemon")
        assertEquals(listOf("250 g flour", "3 eggs", "Maple syrup", "Lemon"), recipe.asGroceries())
    }

    @Test fun `numbers that aren't list markers stay`() {
        assertEquals(listOf("6 eggs", "2.5 kg potatoes"), SharedText("6 eggs\n2.5 kg potatoes").asGroceries())
    }

    @Test fun `blank text is empty`() {
        assertTrue(SharedText("   ").isEmpty)
    }

    @Test fun `marks and phone numbers are not list markers`() {
        assertEquals(listOf("**Milk**", "+33 6 12 34 56 78", "Bread", "Eggs", "Tea"), SharedText("**Milk**\n+33 6 12 34 56 78").asGroceries() + SharedText("-Bread\n*Eggs\n+ Tea").asGroceries())
    }

    @Test fun `a subject alone is an item, an empty box is not`() {
        assertEquals(listOf("Milk"), SharedText("", "Milk").asGroceries())
        assertEquals(emptyList<String>(), SharedText("- [ ]").asGroceries())
    }

    @Test fun `an emoji on the limit is not cut in half`() {
        val item = SharedText("a".repeat(99) + "\uD83C\uDF4E and more").asGroceries().single()
        assertEquals("a".repeat(99), item)
        assertEquals("a".repeat(199) + "…", SharedText("a".repeat(199) + "\uD83C\uDF4E and more").asTask().first)
    }
}
