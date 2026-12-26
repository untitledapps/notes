package app.untitlednotes

import org.junit.Assert.assertTrue
import app.untitlednotes.system.NoteLock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.untitlednotes.data.AppStore
import io.github.untitledapps.kit.theme.Accent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Saving writes only the rows that changed: what is read back from the database must still be
 * the whole list, exactly. Runs on a phone or an emulator: ./gradlew connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class StorageTest {
    private val app = ApplicationProvider.getApplicationContext<UntitledApp>()
    private val store = app.store
    private val stamp = System.currentTimeMillis().toString().takeLast(6)

    private fun onMain(block: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(block)

    @After
    fun clean() {
        onMain { store.tasks.removeAll { stamp in it.text } }
        store.flush()
    }

    @Test
    fun changedRowsOnlyStillReadBackWhole() {
        onMain { repeat(4) { store.addTask("Keep $stamp $it", "", Accent.None, null) } }
        store.flush()
        // One edited, one removed from the middle, one added on top: rows shift and the list shrinks.
        onMain {
            store.updateTask(store.tasks.first { it.text == "Keep $stamp 1" }.id) { it.copy(text = "Edited $stamp") }
            store.tasks.removeAll { it.text == "Keep $stamp 2" }
            store.addTask("New $stamp", "", Accent.None, null)
        }
        store.flush()
        onMain { store.tasks.removeAll { it.text == "Keep $stamp 0" } }
        store.flush()

        val readBack = AppStore(app)
        assertEquals(store.tasks.toList(), readBack.tasks.toList())
        assertEquals(store.notes.toList(), readBack.notes.toList())
    }

    @Test
    fun importingLocksEveryNoteAgain() {
        var before = ""
        var withLocked = ""
        var id = 0L
        onMain {
            before = store.exportJson()
            id = store.newNote()
            store.updateNote(id) { it.copy(title = "Secret $stamp", body = "PIN", locked = true) }
            withLocked = store.exportJson()
        }
        try {
            // Unlocked now; a backup brings a locked note with that id back: it asks again.
            NoteLock.keepOpen(id)
            onMain { store.restore(store.readBackup(withLocked)) }
            onMain { assertTrue(NoteLock.hides(store.note(id)!!)) }
        } finally {
            onMain { store.restore(store.readBackup(before)) }
            store.flush()
        }
    }
}
