package app.untitlednotes

import app.untitlednotes.ui.components.Hints
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.data.WhatsNewMode
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The everyday gestures, done on the real screens: write a note, add a task and check it off.
 * Runs on a phone or an emulator: ./gradlew connectedDebugAndroidTest
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class EverydayTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val store = ApplicationProvider.getApplicationContext<UntitledApp>().store
    private lateinit var scenario: ActivityScenario<MainActivity>

    /** Names no earlier run used, so each test finds only what it made. */
    private val stamp = System.currentTimeMillis().toString().takeLast(6)

    @Before
    fun open() {
        // Past the welcome screen, no "What's new", every tab shown.
        store.updateSettings {
            it.copy(onboarded = true, whatsNew = WhatsNewMode.Never, notesOn = true, tasksOn = true, groceriesOn = true, seenHints = it.seenHints + "tour" + "updates" + Hints.ALL, tourStep = null)
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun close() = scenario.close()

    private fun tab(name: String) = compose.onNode(hasText(name) and hasClickAction()).performClick()

    @Test
    fun writeANote() {
        val title = "Test note $stamp"
        tab("Notes")
        compose.onNode(hasContentDescription("New note") and hasClickAction()).performClick()
        // The title is the editor's first field.
        compose.waitUntilAtLeastOneExists(hasSetTextAction())
        compose.onAllNodes(hasSetTextAction()).onFirst().performTextInput(title)
        compose.onNode(hasContentDescription("Back") and hasClickAction()).performClick()

        compose.waitUntilAtLeastOneExists(hasText(title), 5_000)
        assertTrue(store.notes.any { it.title == title })
    }

    @Test
    fun addATaskAndCheckItOff() {
        val name = "Test task $stamp"
        tab("Tasks")
        compose.onNode(hasContentDescription("New task") and hasClickAction()).performClick()
        // The form opens with its first field focused.
        compose.waitUntilAtLeastOneExists(hasSetTextAction() and isFocused())
        compose.onNode(hasSetTextAction() and isFocused()).apply {
            performTextInput(name)
            // The keyboard's Enter key adds it (the buttons can be under the keyboard).
            performImeAction()
        }

        // The round check is named after its task.
        val check = hasContentDescription(name) and hasClickAction()
        compose.waitUntilAtLeastOneExists(check, 5_000)
        compose.onNode(check).performClick()

        compose.waitUntil(5_000) { store.tasks.single { it.text == name }.done }
    }
}
