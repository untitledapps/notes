package app.untitlednotes

import android.app.NotificationManager
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.data.AppSettings
import app.untitlednotes.data.Note
import app.untitlednotes.data.ReminderFormat
import app.untitlednotes.data.TaskItem
import app.untitlednotes.data.WhatsNewMode
import app.untitlednotes.ui.components.Hints
import io.github.untitledapps.kit.components.ConfirmDeleteButton
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.util.Locale

/** Erased notes, screen turns, and words that must stay whole on a small screen with the largest text. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class ScreenReportTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val store get() = ApplicationProvider.getApplicationContext<UntitledApp>().store
    private lateinit var before: AppSettings
    private val locale = Locale.getDefault()

    @Before fun quiet() {
        startTestJobs(ApplicationProvider.getApplicationContext())
        before = store.settings
        store.updateSettings { AppSettings(onboarded = true, whatsNew = WhatsNewMode.Never, updateReminderAt = Long.MAX_VALUE, seenHints = setOf("tour", "updates") + Hints.ALL) }
        store.notes.clear(); store.tasks.clear(); store.trashedNotes.clear(); store.noteHistories.clear()
    }

    @After fun putBack() { Locale.setDefault(locale); store.updateSettings { before }; store.flush() }

    private fun tap(what: SemanticsMatcher) {
        compose.waitUntilAtLeastOneExists(what, 5_000)
        compose.onAllNodes(what).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    /** Erases the field a letter at a time, like the keyboard's key held down. */
    private fun erase(text: String) = text.indices.forEach { i ->
        compose.onNode(hasSetTextAction() and hasText(text.dropLast(i))).performTextReplacement(text.dropLast(i + 1))
        compose.waitForIdle()
    }

    @Test fun aNoteJustWrittenThenErasedGoesToTheTrash() {
        val now = System.currentTimeMillis()
        store.notes += Note(1, "EraseMe", "Body", createdAt = now, updatedAt = now)
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(hasText("EraseMe") and hasClickAction())
            erase("EraseMe"); erase("Body")
            tap(hasContentDescription("Back") and hasClickAction())
            assertEquals(listOf("EraseMe" to "Body"), store.trashedNotes.map { it.note.title to it.note.body })
            assertTrue(store.notes.isEmpty())
        }
    }

    @Test fun whatWasAddedSinceIsWhatTheTrashKeeps() {
        val old = System.currentTimeMillis() - 3_600_000
        store.notes += Note(1, "Title", "old", createdAt = old, updatedAt = old)
        store.noteOpened(1)
        store.updateNote(1) { it.copy(body = "") }
        store.updateNote(1) { it.copy(title = "") }
        store.deleteNote(1)
        assertEquals("Title" to "old", store.trashedNotes.single().note.let { it.title to it.body })
    }

    @Test fun aRotationKeepsTheTasksPlaceOpen() {
        store.updateSettings { it.copy(startTab = 1) }
        store.tasks += TaskItem(7, "Buy bread")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            tap(hasText("Buy bread") and hasClickAction())
            tap(hasText("Place") and hasClickAction())
            compose.onNode(hasSetTextAction() and hasText("Name")).performTextReplacement("Bakery")
            scenario.recreate()
            compose.waitUntilAtLeastOneExists(hasSetTextAction() and hasText("Bakery"), 5_000)
        }
    }

    @Test fun aRotationKeepsTheTaskBeingWritten() {
        store.updateSettings { it.copy(startTab = 1) }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            tap(hasContentDescription("New task") or hasText("New task") and hasClickAction())
            compose.onNode(hasSetTextAction() and hasText("What do you need to do?")).performTextReplacement("Half a thought")
            scenario.recreate()
            compose.waitUntilAtLeastOneExists(hasSetTextAction() and hasText("Half a thought"), 5_000)
        }
    }

    private fun texts(node: SemanticsNode): List<TextLayoutResult> {
        val out = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(out)
        return out
    }

    /** [text] on one line, none of it cut. */
    private fun assertWhole(text: String) {
        val found = compose.onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().flatMap(::texts)
        assertTrue("$text is on screen", found.isNotEmpty())
        found.forEach {
            assertEquals("$text: lines", 1, it.lineCount)
            // Shrunk text: its line must fit what it was given, whatever its width (no wrap: cut in silence).
            assertTrue("$text is cut: ${it.getLineRight(0)} in ${it.size.width}", it.getLineRight(0) <= it.size.width + 1)
        }
    }

    private fun largestText() {
        RuntimeEnvironment.setQualifiers("+fr-w320dp-h568dp-xhdpi")
        RuntimeEnvironment.setFontScale(2f)
    }

    @Test fun theTabsStayWholeWithTheLargestText() {
        largestText()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitForIdle()
            listOf("Tâches", "Courses", "Réglages").forEach(::assertWhole)
        }
    }

    @Test fun openStaysWholeWithTheLargestText() {
        largestText()
        store.notes += Note(1, "Liste", "lait")
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onAllNodes(hasText("Liste") and hasClickAction()).onFirst().performTouchInput { longClick() }
            compose.waitForIdle()
            assertWhole("Ouvrir")
        }
    }

    @Test fun theSettingToFixStaysWholeWithTheLargestText() {
        largestText()
        shadowOf(ApplicationProvider.getApplicationContext<UntitledApp>().getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(hasText("Réglages") and hasClickAction())
            listOf("Notifications", "Batterie").forEach(::assertWhole)
        }
    }

    @Test fun datesFollowTheLanguageAtOnce() {
        val at = LocalDateTime.of(2026, 12, 26, 10, 0)
        Locale.setDefault(Locale.ENGLISH)
        assertEquals("Sat 26 Dec, 10:00", at.format(ReminderFormat))
        Locale.setDefault(Locale.FRENCH)
        assertEquals("sam. 26 déc., 10:00", at.format(ReminderFormat))
    }
}

/** With the phone's animations removed. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class NoAnimationTest {
    @get:Rule val compose = createComposeRule(object : MotionDurationScale { override val scaleFactor = 0f })

    @Test fun aDeleteButtonStillWaitsForItsSecondTap() {
        var deleted = 0
        compose.setContent { ConfirmDeleteButton("Delete", "Tap again", { deleted++ }) }
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Tap again").performClick()
        assertEquals(1, deleted)
        compose.waitForIdle()
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(4_000)
        compose.waitForIdle()
        compose.onNodeWithText("Delete").assertExists()
        assertEquals("too late: asked again", 1, deleted)
    }
}
