package app.untitlednotes.ui.notes

import app.untitlednotes.startTestJobs
import app.untitlednotes.data.AppStore
import app.untitlednotes.data.NoteHistory
import app.untitlednotes.data.NoteVersion
import app.untitlednotes.data.NoteVersions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.MainActivity
import app.untitlednotes.UntitledApp
import app.untitlednotes.data.WhatsNewMode
import app.untitlednotes.screens.Samples
import app.untitlednotes.ui.components.Hints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A note keeps what it said before an edit made after a pause: found, read and put back. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class NoteHistoryTest {
    @get:Rule
    val compose = createEmptyComposeRule()
    private val store get() = ApplicationProvider.getApplicationContext<UntitledApp>().store

    /** "Links" with a link, edited 2 hours later: the link is gone, the old text is a version. */
    private fun edited(locked: Boolean = false): Long {
        startTestJobs(ApplicationProvider.getApplicationContext())
        store.updateSettings {
            it.copy(onboarded = true, whatsNew = WhatsNewMode.Never, startTab = 0, seenHints = it.seenHints + "tour" + "updates" + Hints.ALL, tourStep = null, updateReminderAt = Long.MAX_VALUE)
        }
        Samples.fill(store)
        store.noteHistories.clear()
        val id = store.newNote()
        store.updateNote(id) { it.copy(title = "Links", body = "Read later\nhttps://example.com/recipe", locked = locked) }
        val i = store.notes.indexOfFirst { it.id == id }
        store.notes[i] = store.notes[i].copy(updatedAt = System.currentTimeMillis() - 2 * 3_600_000L)
        store.updateNote(id) { it.copy(body = "Read later") }
        store.updateNote(id) { it.copy(body = "Read later, soon") } // still typing: no second version
        return id
    }

    @Test fun anEditAfterAPauseKeepsOneVersionThatSurvivesTheTrashAndBackups() {
        val id = edited()
        assertEquals(listOf("Read later\nhttps://example.com/recipe"), store.versionsOf(id).map { it.body })
        val backup = store.exportJson()
        store.deleteNote(id)
        assertEquals(1, store.versionsOf(id).size) // in the trash: kept
        store.deleteNoteForever(id)
        assertEquals(0, store.versionsOf(id).size) // gone for good: gone too
        store.restore(store.readBackup(backup))
        assertEquals(1, store.versionsOf(id).size)
    }

    @Test fun placingTheCursorIsNotAnEditSoTheNextKeystrokeStillKeepsAVersion() {
        val id = edited()
        store.noteHistories.clear()
        val i = store.notes.indexOfFirst { it.id == id }
        val pausedAt = System.currentTimeMillis() - 30 * 60_000L
        store.notes[i] = store.notes[i].copy(updatedAt = pausedAt)
        // A tap in the text moves the cursor: the editor hands the same text back.
        store.updateNote(id) { it.copy(body = it.body) }
        assertEquals(pausedAt, store.note(id)!!.updatedAt)
        store.updateNote(id) { it.copy(body = it.body + "!") }
        assertEquals(listOf("Read later, soon"), store.versionsOf(id).map { it.body })
    }

    @Test fun theEditorShowsTheVersionAndRestoresIt() {
        val id = edited()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntilAtLeastOneExists(hasText("Links") and hasClickAction(), 5_000)
            compose.onAllNodes(hasText("Links") and hasClickAction()).onFirst().performClick()
            compose.waitUntilAtLeastOneExists(hasText("History (1)"), 5_000)
            compose.onNode(hasText("History (1)") and hasClickAction()).performClick()
            compose.waitUntilAtLeastOneExists(hasText("2 lines the note no longer has"), 5_000)
            // The version's line in the sheet (the title field is the other "Links").
            compose.onNode(hasText("2 lines the note no longer has"), useUnmergedTree = true).performClick()
            compose.waitUntilAtLeastOneExists(hasText("https://example.com/recipe"), 5_000)
            compose.onNode(hasText("Restore") and hasClickAction()).performClick()
            compose.waitForIdle()
            assertEquals("Read later\nhttps://example.com/recipe", store.note(id)!!.body)
            // What the restore replaced is a version in turn.
            assertEquals("Read later, soon", store.versionsOf(id).first().body)
        }
    }

    @Test fun searchFindsAnOlderVersionButNotInALockedNote() {
        val id = edited()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntilAtLeastOneExists(hasSetTextAction(), 5_000)
            compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput("example.com")
            compose.waitUntilAtLeastOneExists(hasText("In an older version"), 5_000)
            assertTrue(compose.onAllNodes(hasText("Links", substring = true)).fetchSemanticsNodes().isNotEmpty())
            store.updateNote(id) { it.copy(locked = true) }
            compose.waitForIdle()
            assertEquals(0, compose.onAllNodes(hasText("In an older version")).fetchSemanticsNodes().size)
        }
    }

    @Test fun aRestoredNoteEditedLaterHasNoTwoVersionsWithTheSameTime() {
        val id = edited()
        store.restoreVersion(id, store.versionsOf(id).first())
        // Ten minutes later: move everything back in time together.
        val ago = 20 * 60_000L
        val i = store.notes.indexOfFirst { it.id == id }
        val restoredAt = store.notes[i].updatedAt
        store.notes[i] = store.notes[i].copy(updatedAt = restoredAt - ago)
        val h = store.noteHistories.indexOfFirst { it.noteId == id }
        store.noteHistories[h] = store.noteHistories[h].copy(versions = store.noteHistories[h].versions.map { it.copy(at = it.at - ago) })
        store.updateNote(id) { it.copy(body = "Something else") }
        val times = store.versionsOf(id).map { it.at }
        assertEquals(3, times.size)
        assertEquals("newest first, each its own time", times.distinct().sortedDescending(), times)
    }

    @Test fun versionsSavedWithTheSameTimeAreToldApart() {
        val v = NoteVersions.distinctTimes(listOf(NoteVersion("", "c", 5), NoteVersion("", "b", 5), NoteVersion("", "a", 1)))
        assertEquals(listOf("c", "b", "a"), v.map { it.body })
        assertEquals(listOf(6L, 5L, 1L), v.map { it.at })
    }

    @Test fun aBoxCheckedJustBeforeAnEditDoesNotLoseTheVersion() {
        val id = store.newNote()
        store.updateNote(id) { it.copy(title = "List", body = "- [ ] Socks\nLong paragraph") }
        val i = store.notes.indexOfFirst { it.id == id }
        val old = System.currentTimeMillis() - 30 * 60_000L
        store.notes[i] = store.notes[i].copy(updatedAt = old)
        store.updateNote(id) { it.copy(body = "- [x] Socks\nLong paragraph") }
        store.updateNote(id) { it.copy(favorite = true) }
        store.updateNote(id) { it.copy(body = "- [x] Socks") }
        assertEquals(listOf("- [x] Socks\nLong paragraph"), store.versionsOf(id).map { it.body })
    }

    /** The trash emptied at launch moves the rows on disk: the others must not be written over. */
    @Test fun aHistorySurvivesTheTrashEmptiedAtLaunch() {
        val ids = List(3) { store.newNote() }
        store.noteHistories.clear()
        ids.take(2).forEach { store.noteHistories.add(NoteHistory(it, listOf(NoteVersion("", "old $it", 1)))) }
        store.deleteNote(store.note(ids[0])!!.also { n -> store.updateNote(n.id) { it.copy(title = "Old") } }.id)
        store.trashedNotes[0] = store.trashedNotes[0].copy(deletedAt = 0)
        store.flush()
        val second = AppStore(ApplicationProvider.getApplicationContext())
        assertEquals(listOf(ids[1]), second.noteHistories.map { it.noteId })
        second.noteHistories.add(NoteHistory(ids[2], listOf(NoteVersion("", "old", 1))))
        second.flush()
        val third = AppStore(ApplicationProvider.getApplicationContext())
        assertEquals(listOf(ids[1], ids[2]), third.noteHistories.map { it.noteId })
    }

    @Test fun aNoteDeletedWhileOpenGoesBackToTheList() {
        val id = edited()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntilAtLeastOneExists(hasText("Links") and hasClickAction(), 5_000)
            compose.onAllNodes(hasText("Links") and hasClickAction()).onFirst().performClick()
            compose.waitUntilAtLeastOneExists(hasText("History (1)"), 5_000)
            compose.runOnIdle { store.deleteNote(id, toTrash = false) }
            compose.waitUntilAtLeastOneExists(hasText("Ideas for the week", substring = true) and hasClickAction(), 5_000)
        }
    }
}
