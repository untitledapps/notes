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
        - Tasks
          - Steps inside a task.
          - Dates typed in a quick
            task.

        ## 0.3.2
        - Older fix.
    """.trimIndent()

    @Test fun `versions and changes are read in order`() {
        val r = Changelog.parse(sample)
        assertEquals(listOf("0.4.0", "0.3.2"), r.map { it.version })
        assertEquals(
            listOf(
                Release.Item("First change."),
                Release.Item("Second change that is long and continues here."),
                Release.Item("Tasks", listOf("Steps inside a task.", "Dates typed in a quick task.")),
            ),
            r[0].changes,
        )
        assertEquals(listOf(Release.Item("Older fix.")), r[1].changes)
    }

    @Test fun `the real changelog parses`() {
        val file = java.io.File("../CHANGELOG.md").takeIf { it.exists() } ?: java.io.File("CHANGELOG.md")
        val r = Changelog.parse(file.readText())
        assert(r.isNotEmpty() && r.all { it.changes.isNotEmpty() }) { "Every release needs at least one change" }
    }
}
