package app.untitlednotes.data

import io.github.untitledapps.kit.whatsnew.Changelog

import org.junit.Test

/** The kit tests the parser; here, Notes' own changelog must read. */
class ChangelogTest {
    @Test fun `the real changelog parses`() {
        val file = java.io.File("../CHANGELOG.md").takeIf { it.exists() } ?: java.io.File("CHANGELOG.md")
        val r = Changelog.parse(file.readText())
        assert(r.isNotEmpty() && r.all { it.changes.isNotEmpty() }) { "Every release needs at least one change" }
    }
}
