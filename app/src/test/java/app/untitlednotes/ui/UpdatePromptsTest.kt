package app.untitlednotes.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.untitledapps.kit.theme.Look
import io.github.untitledapps.kit.theme.UntitledTheme
import io.github.untitledapps.kit.updates.AppUpdates
import io.github.untitledapps.kit.updates.UpdateChoices
import io.github.untitledapps.kit.updates.UpdatePrompts
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.IOException

/** The kit's update messages: what each answer saves, and how often GitHub is asked. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class UpdatePromptsTest {
    @get:Rule val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private var asked = 0
    private var online = true
    private val updates = AppUpdates("https://github.com/untitledapps/notes") {
        asked++
        if (!online) throw IOException("offline")
        AppUpdates.Release("1.5.0", "https://example.com/notes.apk")
    }
    private var choices by mutableStateOf(UpdateChoices(checking = false, asked = false))

    private fun show(start: UpdateChoices) {
        choices = start
        compose.setContent { UntitledTheme(Look()) { Box(Modifier.fillMaxSize()) { UpdatePrompts(updates, "1.4.0", choices) { choices = it } } } }
    }

    private fun wait(text: String) = compose.waitUntil(5_000) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    private fun gone(text: String) = compose.waitUntil(5_000) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty() }

    @Test fun agreeingTurnsTheChecksOnAndAsksAtOnce() {
        show(UpdateChoices(checking = false, asked = false))
        assertEquals(0, asked)
        compose.onNodeWithText("Check for updates").performClick()
        assertEquals(UpdateChoices(checking = true, asked = true), choices)
        wait("Update 1.5.0 is out")
    }

    @Test fun noThanksIsNotAskedAgain() {
        show(UpdateChoices(checking = false, asked = false))
        compose.onNodeWithText("No thanks").performClick()
        assertEquals(UpdateChoices(checking = false, asked = true), choices)
        assertEquals(0, asked)
    }

    /** It's asked once: neither Back nor a tap beside it counts as an answer (a dialog treats both alike). */
    @Test fun backIsNotAnAnswer() {
        show(UpdateChoices(checking = false, asked = false))
        androidx.test.espresso.Espresso.pressBack()
        compose.waitForIdle()
        assertEquals(UpdateChoices(checking = false, asked = false), choices)
        compose.onNodeWithText("Stay up to date?").assertExists()
    }

    @Test fun nothingOnceAnswered() {
        show(UpdateChoices(checking = false, asked = true, remindAt = Long.MAX_VALUE))
        compose.waitForIdle()
        compose.onNodeWithText("Stay up to date?").assertDoesNotExist()
        compose.onNodeWithText("An update may be out").assertDoesNotExist()
    }

    @Test fun anUpdateIsSentAwayWithASwipe() {
        show(UpdateChoices(checking = true, asked = true))
        wait("Update 1.5.0 is out")
        compose.waitForIdle()
        compose.onNodeWithText("Your data is kept").performTouchInput { swipeUp(startY = bottom, endY = bottom - 400f) }
        gone("Update 1.5.0 is out")
        assertNull(updates.found)
        assertEquals(UpdateChoices(checking = true, asked = true), choices)
    }

    @Test fun theReminderSentAwayWaitsAMonth() {
        show(UpdateChoices(checking = false, asked = true))
        wait("An update may be out")
        compose.waitForIdle()
        compose.onNodeWithText("Your version is over a month old").performTouchInput { swipeUp(startY = bottom, endY = bottom - 400f) }
        gone("An update may be out")
        assertTrue(choices.remindAt!! > System.currentTimeMillis() + 29L * DAY)
        assertEquals(0, asked)
    }

    @Test fun theReminderTurnsTheChecksOn() {
        show(UpdateChoices(checking = false, asked = true))
        wait("An update may be out")
        compose.waitForIdle()
        compose.onNodeWithText("Check for updates").performClick()
        assertTrue(choices.checking)
        wait("Update 1.5.0 is out")
    }

    @Test fun gitHubIsAskedOnceADay() = runBlocking {
        val noon = 20_000 * DAY + DAY / 2
        updates.check(context, "1.4.0", noon)
        assertNotNull(updates.found)
        updates.dismiss()
        updates.check(context, "1.4.0", noon + 60_000)
        assertNull(updates.found)
        assertEquals(1, asked)
        updates.check(context, "1.4.0", noon + DAY)
        assertNotNull(updates.found)
        assertEquals(2, asked)
        updates.check(context, "1.5.0", noon + 2 * DAY)
        assertNull("already installed", updates.found)
    }

    @Test fun offlineItTriesAgainAnHourLater() = runBlocking {
        val noon = 20_000 * DAY + DAY / 2
        online = false
        updates.check(context, "1.4.0", noon)
        updates.check(context, "1.4.0", noon + 60_000)
        assertEquals(1, asked)
        online = true
        updates.check(context, "1.4.0", noon + DAY / 24 + 1)
        assertEquals(2, asked)
        assertNotNull(updates.found)
    }

    private companion object { const val DAY = 24L * 60 * 60 * 1000 }
}
