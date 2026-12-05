package app.untitlednotes.markdown

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    private fun v(text: String, start: Int, end: Int = start) = TextFieldValue(text, TextRange(start, end))

    @Test fun `bold wraps the selection then unwraps it`() {
        val once = Format.apply(v("hello world", 6, 11), FormatAction.Bold)
        assertEquals("hello **world**", once.text)
        assertEquals(TextRange(8, 13), once.selection)
        assertEquals("hello world", Format.apply(once, FormatAction.Bold).text)
    }

    @Test fun `bold with no selection puts the cursor between markers`() {
        val r = Format.apply(v("ab", 1), FormatAction.Bold)
        assertEquals("a****b", r.text)
        assertEquals(TextRange(3), r.selection)
    }

    @Test fun `heading cycles through levels then back to text`() {
        var r = v("Title", 0)
        r = Format.apply(r, FormatAction.Heading); assertEquals("# Title", r.text)
        r = Format.apply(r, FormatAction.Heading); assertEquals("## Title", r.text)
        r = Format.apply(r, FormatAction.Heading); assertEquals("### Title", r.text)
        r = Format.apply(r, FormatAction.Heading); assertEquals("Title", r.text)
    }

    @Test fun `checklist applies to every selected line and toggles off`() {
        val on = Format.apply(v("a\nb", 0, 3), FormatAction.Checkbox)
        assertEquals("- [ ] a\n- [ ] b", on.text)
        assertEquals("a\nb", Format.apply(on.copy(selection = TextRange(0, on.text.length)), FormatAction.Checkbox).text)
    }

    @Test fun `numbered list numbers each line`() {
        assertEquals("1. a\n2. b", Format.apply(v("a\nb", 0, 3), FormatAction.Numbered).text)
    }

    @Test fun `bullet replaces another list marker`() {
        assertEquals("- a", Format.apply(v("1. a", 2), FormatAction.Bullet).text)
    }
}
