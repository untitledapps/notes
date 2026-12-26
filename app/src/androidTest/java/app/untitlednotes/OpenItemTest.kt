package app.untitlednotes

import android.content.Intent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import android.app.Activity
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.junit.Assert.assertEquals
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.untitlednotes.data.WhatsNewMode
import app.untitlednotes.ui.components.Hints
import io.github.untitledapps.kit.theme.Accent
import io.github.untitledapps.contract.NotesContract
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Another Untitled app opens an item (NotesContract.openIntent): it shows up, ready to edit. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class OpenItemTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<UntitledApp>()
    private val store = app.store
    private val stamp = System.currentTimeMillis().toString().takeLast(6)

    private fun onMain(block: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(block)

    @Before
    fun open() {
        store.updateSettings {
            it.copy(onboarded = true, whatsNew = WhatsNewMode.Never, notesOn = true, tasksOn = true, groceriesOn = true, startTab = 0, seenHints = it.seenHints + "tour" + "updates" + Hints.ALL, tourStep = null)
        }
    }

    /** Every MainActivity still alive (one only: the app keeps a single screen). */
    private fun screens(): List<Activity> {
        val all = mutableListOf<Activity>()
        onMain {
            val monitor = ActivityLifecycleMonitorRegistry.getInstance()
            listOf(Stage.RESUMED, Stage.STARTED, Stage.PAUSED, Stage.STOPPED, Stage.CREATED)
                .forEach { stage -> all += monitor.getActivitiesInStage(stage).filterIsInstance<MainActivity>() }
        }
        return all
    }

    @After
    fun close() {
        val open = screens()
        onMain { open.forEach { it.finish() } }
        onMain {
            store.notes.removeAll { stamp in it.title }
            store.tasks.removeAll { stamp in it.text }
        }
        store.flush()
    }

    private fun openFromOutside(type: String, id: Long) =
        app.startActivity(NotesContract.openIntent(type, id, app.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    @Test
    fun opensATaskCard() {
        var id = 0L
        onMain {
            store.addTask("Open me $stamp", "", Accent.None, null)
            id = store.tasks.last().id
        }
        openFromOutside(NotesContract.TYPE_TASK, id)
        // The card's field (rows aren't editable).
        compose.waitUntilAtLeastOneExists(hasSetTextAction() and hasText("Open me $stamp"), 5_000)
        assertEquals(1, screens().size)
    }

    @Test
    fun opensANote() {
        var id = 0L
        onMain {
            id = store.newNote()
            store.updateNote(id) { it.copy(title = "Opened $stamp", body = "Body") }
        }
        openFromOutside(NotesContract.TYPE_NOTE, id)
        compose.waitUntilAtLeastOneExists(hasSetTextAction() and hasText("Opened $stamp"), 5_000)
        // Again while the app is up: the same screen takes it.
        var other = 0L
        onMain {
            other = store.newNote()
            store.updateNote(other) { it.copy(title = "Second $stamp", body = "Body") }
        }
        openFromOutside(NotesContract.TYPE_NOTE, other)
        compose.waitUntilAtLeastOneExists(hasSetTextAction() and hasText("Second $stamp"), 5_000)
        assertEquals(1, screens().size)
    }
}
