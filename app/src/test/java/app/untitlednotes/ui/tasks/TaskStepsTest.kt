package app.untitlednotes.ui.tasks

import app.untitlednotes.startTestJobs
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.MainActivity
import app.untitlednotes.UntitledApp
import app.untitlednotes.data.Step
import app.untitlednotes.data.WhatsNewMode
import app.untitlednotes.screens.Samples
import app.untitlednotes.system.Sounds
import app.untitlednotes.ui.components.Hints
import io.github.untitledapps.kit.sound.KitSound
import io.github.untitledapps.kit.sound.SoundEffect
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A task's steps: shown open by the setting, checked with the task sounds, added one after the other with "+". */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class TaskStepsTest {
    @get:Rule
    val compose = createEmptyComposeRule()
    private val heard = mutableListOf<SoundEffect>()
    private val store get() = ApplicationProvider.getApplicationContext<UntitledApp>().store

    private fun open(stepsOpen: Boolean): Long {
        startTestJobs(ApplicationProvider.getApplicationContext())
        store.updateSettings {
            it.copy(onboarded = true, whatsNew = WhatsNewMode.Never, startTab = 1, stepsOpen = stepsOpen, seenHints = it.seenHints + "tour" + "updates" + Hints.ALL, tourStep = null, updateReminderAt = Long.MAX_VALUE)
        }
        Samples.fill(store)
        store.addTask("Pack the bag", "", io.github.untitledapps.kit.theme.Accent(), null)
        val id = store.tasks.first { it.text == "Pack the bag" }.id
        store.updateTask(id) { it.copy(steps = listOf(Step(1, "Socks"))) }
        Sounds.heard = { heard += it }
        return id
    }

    @After fun quiet() { Sounds.heard = null }

    @Test fun theSettingShowsStepsAndCheckingOnePlaysTheTaskSounds() {
        val id = open(stepsOpen = true)
        ActivityScenario.launch(MainActivity::class.java).use {
            // Open without touching the arrow.
            compose.waitUntilAtLeastOneExists(hasText("Socks"), 5_000)
            compose.onNode(hasText("Socks") and hasClickAction()).performClick()
            compose.waitForIdle()
            assertEquals(true, store.tasks.first { it.id == id }.steps.single().done)
            compose.onNode(hasText("Socks") and hasClickAction()).performClick()
            compose.waitForIdle()
            assertEquals(listOf(KitSound.TaskDone, KitSound.TaskUndone), heard)
        }
    }

    @Test fun stepsStayFoldedWithoutTheSetting() {
        open(stepsOpen = false)
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntilAtLeastOneExists(hasText("Pack the bag"), 5_000)
            compose.waitForIdle()
            assertEquals(0, compose.onAllNodes(hasText("Socks")).fetchSemanticsNodes().size)
        }
    }

    @Test fun plusAddsTheStepAndStaysOnTheLine() {
        val id = open(stepsOpen = false)
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntilAtLeastOneExists(hasText("Pack the bag"), 5_000)
            compose.onAllNodes(hasText("Pack the bag") and hasClickAction()).onFirst().performClick()
            compose.waitUntilAtLeastOneExists(hasContentDescription("Add a step"), 5_000)
            val line = hasSetTextAction() and hasText("Add a step")
            compose.onNode(line).performClick()
            compose.onNode(hasSetTextAction() and isFocused()).performTextInput("Charger")
            compose.onNode(hasContentDescription("Add a step") and hasClickAction()).performClick()
            compose.waitForIdle()
            compose.onNode(hasSetTextAction() and isFocused()).assertIsFocused().performTextInput("Hat")
            compose.onNode(hasContentDescription("Add a step") and hasClickAction()).performClick()
            compose.waitForIdle()
            assertEquals(listOf("Socks", "Charger", "Hat"), store.tasks.first { it.id == id }.steps.map { it.text })
        }
    }
}
