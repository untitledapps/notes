package app.untitlednotes.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteVersionsTest {
    private val hour = 3_600_000L
    private val old = Note(1, "Trip", "- [ ] Socks\n- [ ] Charger", updatedAt = 0)

    @Test fun `an edit after a pause keeps the note as it was`() {
        assertTrue(NoteVersions.keeps(old, "Trip", "- [ ] Socks", hour))
        assertTrue(NoteVersions.keeps(old, "Holidays", old.body, hour))
    }

    @Test fun `no version while typing, for checked boxes, for a blank note, or for no change`() {
        assertFalse(NoteVersions.keeps(old, "Trip", "- [ ] Socks", NoteVersions.IDLE_MS - 1))
        assertFalse(NoteVersions.keeps(old, "Trip", "- [x] Socks\n- [ ] Charger", hour))
        assertFalse(NoteVersions.keeps(Note(2, "", " ", updatedAt = 0), "A", "", hour))
        assertFalse(NoteVersions.keeps(old, old.title, old.body, hour))
        // A box checked along with a real change still keeps one.
        assertTrue(NoteVersions.keeps(old, "Trip", "- [x] Socks\n- [ ] Charger\n- [ ] Hat", hour))
    }

    @Test fun `newest first, no twin of the newest, at most 30`() {
        var versions = emptyList<NoteVersion>()
        repeat(40) { versions = NoteVersions.add(versions, Note(1, "T", "v$it", updatedAt = it.toLong())) }
        assertEquals(NoteVersions.MAX, versions.size)
        assertEquals("v39", versions.first().body)
        assertEquals("v10", versions.last().body)
        assertEquals(versions, NoteVersions.add(versions, Note(1, "T", "v39", updatedAt = 99)))
    }

    @Test fun `the lines a version has and the note no longer has`() {
        val v = NoteVersion("Links", "Read later\nhttps://example.com/a\n\nhttps://example.com/b\nRead later", 0)
        // One "Read later" is still there, the other is gone; blank lines never count.
        assertEquals(setOf(1, 4), NoteVersions.removedLines(v, "Read later\n  https://example.com/b"))
    }

    @Test fun `an older version is found by its title or text`() {
        val h = NoteHistory(1, listOf(NoteVersion("Old title", "Crème brûlée", 0)))
        assertTrue(NoteVersions.match(h, "creme"))
        assertTrue(NoteVersions.match(h, "old"))
        assertFalse(NoteVersions.match(h, "tart"))
        assertFalse(NoteVersions.match(null, "creme"))
    }
}
