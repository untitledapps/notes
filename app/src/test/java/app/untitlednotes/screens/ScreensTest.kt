package app.untitlednotes.screens

import app.untitlednotes.startTestJobs
import android.os.Build
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.MainActivity
import app.untitlednotes.UntitledApp
import app.untitlednotes.data.AppSettings
import app.untitlednotes.data.WhatsNewMode
import app.untitlednotes.ui.components.Hints
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * The main screens on a small phone with large text (font 1.3), light and dark, on Android 8 and 17.
 * testDebugUnitTest compares them with app/src/test/screenshots (gradle.properties turns it on); after a wanted
 * change: ./gradlew testDebugUnitTest -Proborazzi.test.verify=false -Proborazzi.test.record=true
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [26, 37])
class ScreensTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private fun open(dark: Boolean): ActivityScenario<MainActivity> {
        RuntimeEnvironment.setFontScale(1.3f)
        // Robolectric runs no app startup initializers: the test WorkManager stands in (auto backup).
        startTestJobs(ApplicationProvider.getApplicationContext())
        if (dark) RuntimeEnvironment.setQualifiers("+night")
        val store = ApplicationProvider.getApplicationContext<UntitledApp>().store
        store.updateSettings { // from the defaults: another test may have left its own
            AppSettings().copy(onboarded = true, whatsNew = WhatsNewMode.Never, notesOn = true, tasksOn = true, groceriesOn = true, seenHints = setOf("tour", "updates") + Hints.ALL, tourStep = null, updateReminderAt = Long.MAX_VALUE)
        }
        Samples.fill(store)
        return ActivityScenario.launch(MainActivity::class.java)
    }

    private fun shoot(name: String, dark: Boolean) {
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/${name}_${if (dark) "dark" else "light"}_${Build.VERSION.SDK_INT}.png")
    }

    private fun tab(name: String) = compose.onNode(hasText(name) and hasClickAction()).performClick()

    private fun tabs(dark: Boolean) = open(dark).use {
        tab("Notes"); shoot("notes", dark)
        val note = hasText("Ideas for the week", substring = true) and hasClickAction()
        compose.waitUntilAtLeastOneExists(note, 5_000)
        compose.onAllNodes(note).onFirst().performClick(); shoot("note_editor", dark)
        compose.onNode(hasContentDescription("Back") and hasClickAction()).performClick()
        tab("Tasks"); shoot("tasks", dark)
        tab("Groceries"); shoot("groceries", dark)
        tab("Settings"); shoot("settings", dark)
    }

    @Test fun tabsLight() = tabs(dark = false)

    @Test fun tabsDark() = tabs(dark = true)
}
