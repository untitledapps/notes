package app.untitlednotes.data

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

    @Test fun `numbers that aren't list markers stay`() {
        assertEquals(listOf("6 eggs", "2.5 kg potatoes"), SharedText("6 eggs\n2.5 kg potatoes").asGroceries())
    }

    @Test fun `blank text is empty`() {
        assertTrue(SharedText("   ").isEmpty)
    }
}
