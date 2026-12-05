package app.untitlednotes.markdown

import org.junit.Assert.assertEquals
import org.junit.Test

/** The note widget draws notes from these lines: types, clean text, toggle positions. */
class NoteLinesTest {
    @Test fun `each kind of line is recognized with its markup removed`() {
        val lines = Markdown.lines("# Title\n- [ ] **buy** milk\n- [x] done\n- item\n2. second\n> quote\nplain *text*")
        assertEquals(
            listOf(
                NoteLine.Heading(1, "Title"),
                NoteLine.Check(false, "buy milk", lines.filterIsInstance<NoteLine.Check>()[0].source),
                NoteLine.Check(true, "done", lines.filterIsInstance<NoteLine.Check>()[1].source),
                NoteLine.Bullet("item"),
                NoteLine.Numbered("2.", "second"),
                NoteLine.Quote("quote"),
                NoteLine.Text("plain text"),
            ),
            lines,
        )
    }

    @Test fun `check source points at the box so toggling works`() {
        val text = "intro\n- [ ] a\n- [x] b"
        val checks = Markdown.lines(text).filterIsInstance<NoteLine.Check>()
        assertEquals("intro\n- [x] a\n- [x] b", Markdown.toggleAt(text, checks[0].source))
        assertEquals("intro\n- [ ] a\n- [ ] b", Markdown.toggleAt(text, checks[1].source))
    }

    @Test fun `check source stays right when the note starts with blank lines or spaces`() {
        val text = "\n\n  - [ ] indented"
        val check = Markdown.lines(text).filterIsInstance<NoteLine.Check>().single()
        assertEquals(' ', text[check.source])
        assertEquals("\n\n  - [x] indented", Markdown.toggleAt(text, check.source))
    }
}
