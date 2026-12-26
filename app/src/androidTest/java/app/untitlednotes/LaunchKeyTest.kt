package app.untitlednotes

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.system.LaunchKey
import app.untitlednotes.system.Notifications
import app.untitlednotes.system.Reminders
import app.untitlednotes.system.signed
import org.junit.After
import org.junit.Before
import androidx.test.platform.app.InstrumentationRegistry
import io.github.untitledapps.kit.theme.Accent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The main screen is open to every app: only the app's own intents choose what it does. */
@RunWith(AndroidJUnit4::class)
class LaunchKeyTest {
    private val app = ApplicationProvider.getApplicationContext<UntitledApp>()
    private var id = -1L
    private fun onMain(block: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(block)

    @Before fun task() = onMain {
        // A real task (a showing reminder of a deleted one is dropped at launch).
        app.store.addTask("Launch key ${System.nanoTime()}", "", Accent.None, null)
        id = app.store.tasks.last().id
    }

    @After fun cleanUp() {
        Reminders.showing(app, id, false)
        // Written now: the run may end before the delayed save, leaving the task in the database.
        onMain { app.store.tasks.removeAll { it.id == id }; app.store.flush() }
    }

    private fun launch(intent: Intent) = ActivityScenario.launch<MainActivity>(intent).use { }

    @Test fun anotherAppCantClearAReminderShowingButTheAppItselfCan() {
        Reminders.showing(app, id, true)
        val asked = Intent(app, MainActivity::class.java).putExtra(Notifications.EXTRA_SEEN, id)

        // From outside (no key): ignored, the reminder still comes back after a restart.
        launch(Intent(asked))
        assertTrue(id in Reminders.showingIds(app))

        // A wrong key: same.
        launch(Intent(asked).putExtra(LaunchKey.EXTRA, "guess"))
        assertTrue(id in Reminders.showingIds(app))

        // The app's own notification: taken.
        launch(Intent(asked).signed(app))
        assertFalse(id in Reminders.showingIds(app))
    }
}
