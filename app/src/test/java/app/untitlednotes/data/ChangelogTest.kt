package app.untitlednotes.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ChangelogTest {
    private val sample = """
        # Changelog

        Intro text that is ignored.

        ## 0.4.0 (not installed yet)
        - First change.
        - Second change that is long
          and continues here.

        ## 0.3.2
        - Older fix.
    """.trimIndent()

    @Test fun `versions and changes are read in order`() {
        val r = Changelog.parse(sample)
        assertEquals(listOf("0.4.0", "0.3.2"), r.map { it.version })
        assertEquals(listOf("First change.", "Second change that is long and continues here."), r[0].changes)
        assertEquals(listOf("Older fix."), r[1].changes)
    }

    @Test fun `the real changelog parses`() {
        val file = java.io.File("../CHANGELOG.md").takeIf { it.exists() } ?: java.io.File("CHANGELOG.md")
        val r = Changelog.parse(file.readText())
        assert(r.isNotEmpty() && r.all { it.changes.isNotEmpty() }) { "Every release needs at least one change" }
    }
}
