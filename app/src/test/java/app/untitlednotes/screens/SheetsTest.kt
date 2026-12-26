package app.untitlednotes.screens

import app.untitlednotes.startTestJobs
import android.appwidget.AppWidgetManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.MainActivity
import app.untitlednotes.UntitledApp
import app.untitlednotes.data.AppSettings
import app.untitlednotes.data.Label
import app.untitlednotes.data.NoteHistory
import app.untitlednotes.data.NoteVersion
import app.untitlednotes.data.WhatsNewMode
import app.untitlednotes.ui.components.Hints
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import io.github.untitledapps.kit.theme.Accent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The bottom sheets over their screens, on a normal phone in the dark, then on a small one with
 * large text in the light. Compared like the main screens (see [ScreensTest]).
 */
@OptIn(ExperimentalTestApi::class, ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class SheetsTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private var small = false
    private val store get() = ApplicationProvider.getApplicationContext<UntitledApp>().store

    private fun open(small: Boolean, block: () -> Unit) {
        this.small = small
        RuntimeEnvironment.setQualifiers(if (small) "+w320dp-h640dp-notnight-xhdpi" else "+w411dp-h891dp-night-xhdpi")
        RuntimeEnvironment.setFontScale(if (small) 1.3f else 1f)
        val app = ApplicationProvider.getApplicationContext<UntitledApp>()
        startTestJobs(app)
        shadowOf(AppWidgetManager.getInstance(app)).setRequestPinAppWidgetSupported(true)
        store.updateSettings { // from the defaults: another test may have left its own
            AppSettings().copy(
                onboarded = true, whatsNew = WhatsNewMode.Never, notesOn = true, tasksOn = true, groceriesOn = true, persistentNotification = true,
                seenHints = setOf("tour", "updates") + Hints.ALL, tourStep = null, updateReminderAt = Long.MAX_VALUE,
            )
        }
        Samples.fill(store)
        store.labels.clear()
        store.labels += listOf(Label("Home", Accent.presets[2], "🏡"), Label("Work", Accent.presets[5]), Label("Trip", Accent.presets[7], "✈️"))
        ActivityScenario.launch(MainActivity::class.java).use { block() }
    }

    private fun shoot(name: String) {
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/sheet_${name}_${if (small) "small" else "normal"}.png")
    }

    private fun tap(what: SemanticsMatcher) {
        compose.waitUntilAtLeastOneExists(what, 5_000)
        // Not a touch: its ripple would be caught at a different moment on each run.
        compose.onAllNodes(what).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun button(text: String) = hasText(text) and hasClickAction()

    private fun scrollTo(text: String) {
        compose.onAllNodes(hasScrollToNodeAction()).onLast().performScrollToNode(hasText(text))
        compose.waitForIdle()
    }

    /** Settings with [title] unfolded (the tabs have the same names, but can be selected). */
    private fun section(title: String) {
        tap(button("Settings"))
        scrollTo(title)
        tap(button(title) and !SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))
    }

    private fun bell(small: Boolean) = open(small) {
        tap(button("Tasks"))
        compose.onAllNodes(hasContentDescription("notification", substring = true, ignoreCase = true)).onFirst().performSemanticsAction(SemanticsActions.OnLongClick)
        shoot("notification")
        compose.onNode(button("Manage labels")).performScrollTo()
        tap(button("Manage labels"))
        // Nothing to pick here: a tap opens the label for editing, and the hint says so.
        compose.onNode(hasText("Tap to edit · Drag to sort")).assertExists()
        val home = hasAnyDescendant(hasText("Home")) and SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick)
        compose.onAllNodes(home, useUnmergedTree = true).onLast().performSemanticsAction(SemanticsActions.OnLongClick)
        shoot("label")
    }

    private fun settings(small: Boolean) = open(small) {
        section("Widgets")
        scrollTo("Add a widget")
        tap(button("Add a widget"))
        shoot("widget")
    }

    private fun color(small: Boolean) = open(small) {
        section("Tasks")
        scrollTo("Default task color")
        tap(button("Default task color"))
        shoot("color")
    }

    private fun history(small: Boolean) = open(small) {
        val note = store.notes.first { it.title.startsWith("Ideas") }
        val hour = 3_600_000L
        val now = System.currentTimeMillis()
        store.noteHistories.clear()
        store.noteHistories += NoteHistory(
            note.id,
            listOf(
                NoteVersion(note.title, note.body + "\nBring the blue blanket", now - 2 * hour),
                NoteVersion(note.title, "Picnic by the lake if it’s sunny.", now - 3 * hour),
                NoteVersion("Weekend", "Picnic?", now - 5 * hour),
            ),
        )
        tap(button("Notes"))
        tap(hasText("Ideas for the week", substring = true) and hasClickAction())
        tap(hasText("History", substring = true) and hasClickAction())
        shoot("history")
    }

    @Test fun bellNormal() = bell(small = false)
    @Test fun bellSmall() = bell(small = true)
    @Test fun widgetNormal() = settings(small = false)
    @Test fun widgetSmall() = settings(small = true)
    @Test fun colorNormal() = color(small = false)
    @Test fun colorSmall() = color(small = true)
    @Test fun historyNormal() = history(small = false)
    @Test fun historySmall() = history(small = true)
}
