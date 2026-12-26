package app.untitlednotes

import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasAnyDescendant
import android.app.Activity
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.data.Aisle
import app.untitlednotes.data.AppSettings
import app.untitlednotes.data.GroceryItem
import app.untitlednotes.data.Note
import app.untitlednotes.data.Store
import app.untitlednotes.data.TaskItem
import app.untitlednotes.data.WhatsNewMode
import app.untitlednotes.ui.components.Hints
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDateTime

/** Turning the phone keeps the window that is open, with what was typed or picked in it. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class ScreenTurnTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val store get() = ApplicationProvider.getApplicationContext<UntitledApp>().store
    private lateinit var before: AppSettings

    @Before fun quiet() {
        startTestJobs(ApplicationProvider.getApplicationContext())
        before = store.settings
        store.updateSettings { AppSettings(onboarded = true, whatsNew = WhatsNewMode.Never, updateReminderAt = Long.MAX_VALUE, seenHints = setOf("tour", "updates", "stores") + Hints.ALL) }
        clear()
    }

    @After fun putBack() { clear(); store.updateSettings { before }; store.flush() }

    private fun clear() { store.notes.clear(); store.tasks.clear(); store.stores.clear(); store.groceries.clear() }

    private fun on(tab: Int, block: (ActivityScenario<*>) -> Unit) {
        store.updateSettings { it.copy(startTab = tab) }
        ActivityScenario.launch(MainActivity::class.java).use(block)
    }

    private fun wait(what: SemanticsMatcher) = compose.waitUntilAtLeastOneExists(what, 5_000)

    private fun tap(what: SemanticsMatcher, last: Boolean = false) {
        wait(what and hasClickAction())
        compose.onAllNodes(what and hasClickAction()).let { if (last) it.onLast() else it.onFirst() }.performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    private fun type(label: String, text: String) {
        val field = hasSetTextAction() and hasText(label)
        wait(field)
        compose.onAllNodes(field).onLast().performTextReplacement(text)
        compose.waitForIdle()
    }

    private fun field(text: String) = hasSetTextAction() and hasText(text)
    private val selected = SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)

    @Test fun theItemBeingAdded() = on(2) {
        store.stores += Store(1, "Market")
        tap(hasText("Add item") or hasContentDescription("Add item"))
        type("Item", "Half an item")
        it.recreate()
        wait(field("Half an item"))
    }

    @Test fun theStoreBeingAdded() = on(2) {
        store.stores += Store(1, "Market")
        tap(hasContentDescription("New store"))
        type("Name", "Half a store")
        it.recreate()
        wait(field("Half a store"))
    }

    /** Made, the form of the store becomes the add form of its list: still that one after a turn. */
    @Test fun theFirstItemOfANewStore() = on(2) {
        tap(hasText("New store") or hasContentDescription("New store"), last = true)
        type("Name", "Bakery")
        tap(hasText("Create"))
        type("Item", "Half an item")
        it.recreate()
        wait(field("Half an item"))
    }

    @Test fun theItemOpen() = on(2) {
        store.stores += Store(1, "Market")
        store.groceries += GroceryItem(5, 1, "Flour")
        tap(hasText("Flour"))
        it.recreate()
        wait(field("Flour"))
    }

    @Test fun theNoteHeld() = on(0) {
        store.notes += Note(id = 3, title = "Held", body = "Text")
        wait(hasText("Held") and hasClickAction())
        compose.onAllNodes(hasText("Held") and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnLongClick)
        wait(field("Held"))
        it.recreate()
        wait(field("Held"))
    }

    @Test fun theLabelBeingMade() = on(1) {
        compose.waitForIdle()
        val bell = hasContentDescription("notification", substring = true, ignoreCase = true)
        compose.onAllNodes(bell).onFirst().performSemanticsAction(SemanticsActions.OnLongClick)
        tap(hasText("Manage labels"))
        type("Name", "Half a label")
        it.recreate()
        wait(field("Half a label"))
    }

    @Test fun theRepeatBeingSet() = on(1) {
        store.tasks += TaskItem(7, "Bins", reminder = LocalDateTime.now().plusDays(3))
        tap(hasText("Bins"))
        tap(hasText("Repeat"))
        tap(hasText("Weekly") or hasText("Week") or hasText("Every week"))
        it.recreate()
        wait((hasText("Weekly") or hasText("Week")) and selected)
    }

    @Test fun theStepBeingAdded() = on(1) {
        store.tasks += TaskItem(7, "Move out")
        tap(hasText("Move out"))
        type("Add a step", "Half a step")
        org.junit.Assert.assertTrue(store.tasks.single().steps.isEmpty())
        org.junit.Assert.assertEquals("", store.tasks.single().detail)
        it.recreate()
        wait(field("Half a step"))
        compose.waitForIdle()
        org.junit.Assert.assertEquals("once", 1, compose.onAllNodes(field("Half a step")).fetchSemanticsNodes().size)
    }

    private fun openStore() {
        store.stores += Store(1, "Market", aisles = listOf(Aisle(2, "Fruit")), aislesEnabled = true)
        tap(hasContentDescription("Manage stores"))
        tap(hasText("Market"), last = true)
    }

    @Test fun theAisleBeingRenamed() = on(2) {
        openStore()
        tap(hasText("Fruit"), last = true)
        type("Fruit", "Fruit and v")
        it.recreate()
        wait(field("Fruit and v"))
    }

    @Test fun theAisleBeingAdded() = on(2) {
        openStore()
        type("New aisle", "Half an aisle")
        it.recreate()
        wait(field("Half an aisle"))
    }

    @Test fun theCustomColor() = on(2) {
        openStore()
        // The row of colors: the last list in the page, itself a list.
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex) and hasAnyDescendant(hasContentDescription("Default", substring = true))).onLast()
            .performScrollToNode(hasContentDescription("Custom color"))
        tap(hasContentDescription("Custom color"))
        val hue = hasContentDescription("Hue")
        wait(hue)
        compose.onNode(hue).performSemanticsAction(SemanticsActions.SetProgress) { it(0.25f) }
        compose.waitForIdle()
        it.recreate()
        wait(hue)
        val now = compose.onNode(hue).fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current
        org.junit.Assert.assertEquals(0.25f, now, 0.001f)
    }

    @Test fun theStoreToShareWith() {
        store.stores += listOf(Store(1, "Market"), Store(2, "Bakery"))
        val share = Intent(ApplicationProvider.getApplicationContext(), ShareActivity::class.java).setAction(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, "Milk")
        ActivityScenario.launch<Activity>(share).use {
            tap(hasText("Groceries"))
            wait(hasText("Which store?"))
            it.recreate()
            wait(hasText("Which store?"))
        }
    }
}
