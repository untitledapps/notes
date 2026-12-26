package app.untitlednotes.ui.notes

import app.untitlednotes.startTestJobs
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.MainActivity
import app.untitlednotes.UntitledApp
import app.untitlednotes.data.WhatsNewMode
import app.untitlednotes.screens.Samples
import app.untitlednotes.ui.components.Hints
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** "Duplicate" closes the peek and the copy's card glows, so you see where it went. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class DuplicateHaloTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test fun theCopyGlows() {
        startTestJobs(ApplicationProvider.getApplicationContext())
        val store = ApplicationProvider.getApplicationContext<UntitledApp>().store
        store.updateSettings {
            it.copy(onboarded = true, whatsNew = WhatsNewMode.Never, notesOn = true, seenHints = it.seenHints + "tour" + "updates" + Hints.ALL, tourStep = null, updateReminderAt = Long.MAX_VALUE)
        }
        Samples.fill(store)
        ActivityScenario.launch(MainActivity::class.java).use {
            val card = hasText("Ideas for the week", substring = true) and hasClickAction()
            compose.waitUntilAtLeastOneExists(card, 5_000)
            compose.waitForIdle()
            fun shot() = compose.onAllNodes(card).onFirst().captureToImage().toPixelMap().let { m -> IntArray(m.width * m.height) { m[it % m.width, it / m.width].hashCode() } }
            val before = shot()
            compose.mainClock.autoAdvance = false
            compose.runOnIdle { NoteFlash.id = store.notes.first { it.title.startsWith("Ideas for the week") }.id }
            // Past the wait for the peek to close, near the top of the first pulse.
            compose.mainClock.advanceTimeBy(700)
            assertNotEquals("no halo on the card", before.toList(), shot().toList())
        }
    }
}
