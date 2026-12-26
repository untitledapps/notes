package app.untitlednotes.markdown

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownTest {
    private val c = MarkdownColors(Color.Black, Color.Blue, Color.Gray, Color.LightGray)
    private fun shown(text: String, reveal: IntRange? = null) = Markdown.render(text, c, revealLine = reveal).text.text

    @Test fun `inline markers are hidden`() {
        assertEquals("bold italic strike code", shown("**bold** *italic* ~~strike~~ `code`"))
    }

    @Test fun `markers stay visible on the line being edited`() {
        assertEquals("**bold**", shown("**bold**", reveal = 0..8))
    }

    @Test fun `heading marker is hidden`() {
        assertEquals("Title", shown("# Title"))
    }

    @Test fun `a link written as code stays as written`() {
        assertEquals("[docs](https://example.com)", shown("`[docs](https://example.com)`"))
    }

    @Test fun `links show only their label`() {
        assertEquals("see Google", shown("see [Google](https://google.com)"))
    }

    @Test fun `checkboxes are found with their state and raw position`() {
        val text = "- [ ] one\n- [x] two"
        val r = Markdown.render(text, c)
        assertEquals(2, r.boxes.size)
        assertFalse(r.boxes[0].checked)
        assertTrue(r.boxes[1].checked)
        assertEquals(' ', text[r.boxes[0].source])
        assertEquals('x', text[r.boxes[1].source])
    }

    @Test fun `list lines do not create empty lines`() {
        // Paragraph styles break lines themselves: the raw "\n" must not stay as a line break.
        val r = Markdown.render("- a\n- b", c)
        assertFalse(r.text.text.contains('\n'))
        assertEquals("•  a\n•  b", Markdown.plain("- a\n- b"))
    }

    @Test fun `offset mapping stays in range and in order`() {
        val samples = listOf(
            "", "plain", "# H\n**b** and *i*\n- [ ] task\n- item\n1. num\n> quote\n`c` [l](u)",
            "**unclosed\n- \n> \n#nospace\n- [x] done ~~gone~~",
        )
        for (text in samples) {
            val r = Markdown.render(text, c)
            val out = r.text.text.length
            var last = 0
            for (i in 0..text.length) {
                val t = r.mapping.originalToTransformed(i)
                assertTrue("o2t($i) out of range in \"$text\"", t in 0..out)
                assertTrue("o2t not monotonic at $i in \"$text\"", t >= last)
                last = t
            }
            for (t in 0..out) {
                assertTrue("t2o($t) out of range", r.mapping.transformedToOriginal(t) in 0..text.length)
            }
        }
    }

    @Test fun `toggling a checkbox flips only that box`() {
        val text = "- [ ] a\n- [ ] b"
        val box = Markdown.render(text, c).boxes[1].source
        assertEquals("- [ ] a\n- [x] b", Markdown.toggleAt(text, box))
    }

    @Test fun `backspace on a hidden bullet removes the whole marker`() {
        val old = "- item"
        // Deleting the space after "-" (index 1).
        val result = Markdown.smartBackspace(old, "-item", 1)
        assertNotNull(result)
        assertEquals("item" to 0, result)
    }

    @Test fun `backspace in normal text is left alone`() {
        assertNull(Markdown.smartBackspace("hello", "helo", 3))
    }

    @Test fun `enter continues a list and ends it on an empty item`() {
        assertEquals("- [ ] a\n- [ ] " to 14, Markdown.continueList("- [ ] a", "- [ ] a\n", 8))
        assertEquals("1. a\n2. " to 8, Markdown.continueList("1. a", "1. a\n", 5))
        // Enter on an empty bullet ends the list.
        assertEquals("- a\n" to 4, Markdown.continueList("- a\n- ", "- a\n- \n", 7))
    }


    @Test fun `plain text of a checklist starts with its words`() {
        // The drawn box is only spaces there: a title made from it has no stray mark before the text.
        assertEquals("Buy milk", Markdown.plain("- [ ] Buy milk").trim())
        // A blank checklist line stays blank, so the next line names the note.
        assertTrue(Markdown.plain("- [ ] ").isBlank())
    }

    @Test fun `a checkbox is named by its own line only`() {
        val text = "- [ ] Milk\n- [x] **Bread**\n- [ ] Eggs"
        val boxes = Markdown.lines(text).filterIsInstance<NoteLine.Check>().map { it.source }
        assertEquals(listOf("Milk", "Bread", "Eggs"), boxes.map { Markdown.checkLabel(text, it) })
    }

    @Test fun `a stale index toggles nothing`() {
        // The widget showed an older text: the index now falls in plain words.
        val text = "Fix the box tonight\n- [ ] Milk"
        assertEquals(text, Markdown.toggleAt(text, 7))
        assertEquals(text, Markdown.toggleAt(text, 99))
        assertEquals("Fix the box tonight\n- [x] Milk", Markdown.toggleAt(text, text.indexOf('[') + 1))
    }

    @Test fun `uncheck all changes only the boxes`() {
        val text = "Trip\n- [x] Socks\n- [ ] Hat\n  * [X] Charger\nDone [x] here\n- [x]no space, not a box"
        assertEquals("Trip\n- [ ] Socks\n- [ ] Hat\n  * [ ] Charger\nDone [x] here\n- [x]no space, not a box", Markdown.uncheckAll(text))
    }

    @Test fun `a card shows links without opening them`() {
        val text = "See https://example.com and [docs](https://example.org)"
        assertEquals(2, Markdown.render(text, c).text.getLinkAnnotations(0, 200).size)
        // In a card a tap opens the note: no link to hit by mistake.
        assertTrue(Markdown.render(text, c, tappableLinks = false).text.getLinkAnnotations(0, 200).isEmpty())
    }

    @Test fun `a style around an address keeps both, marks hidden`() {
        assertEquals("https://example.com", shown("**https://example.com**"))
        assertEquals("https://example.com", shown("~~https://example.com~~"))
        assertEquals("https://example.com", shown("`https://example.com`"))
    }

    @Test fun `brackets with words after them are not a link`() {
        assertEquals("[TODO](later this week)", shown("[TODO](later this week)"))
    }
}
