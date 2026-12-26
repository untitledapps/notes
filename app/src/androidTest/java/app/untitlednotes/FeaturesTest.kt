package app.untitlednotes

import app.untitlednotes.system.Reminders
import app.untitlednotes.data.RepeatUnit
import app.untitlednotes.data.Repeat
import app.untitlednotes.ui.components.Hints
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.longClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.untitledapps.kit.theme.Accent
import io.github.untitledapps.kit.tour.Tour
import app.untitlednotes.data.WhatsNewMode
import app.untitlednotes.data.withStep
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * The newer features on the real screens: links, steps, quantities, dates typed in a quick
 * task. Runs on a phone or an emulator: ./gradlew connectedDebugAndroidTest
 * Each test cleans up what it made.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class FeaturesTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val store = ApplicationProvider.getApplicationContext<UntitledApp>().store
    private lateinit var scenario: ActivityScenario<MainActivity>

    /** In every name this run makes, so each test finds only its own things. */
    private val stamp = System.currentTimeMillis().toString().takeLast(6)

    @Before
    fun open() {
        store.updateSettings {
            it.copy(onboarded = true, whatsNew = WhatsNewMode.Never, notesOn = true, tasksOn = true, groceriesOn = true, seenHints = it.seenHints + "tour" + "updates" + Hints.ALL, tourStep = null)
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun close() {
        scenario.close()
        compose.runOnUiThread {
            store.tasks.removeAll { stamp in it.text }
            store.notes.removeAll { stamp in it.title }
            val made = store.stores.filter { stamp in it.name }.map { it.id }.toSet()
            store.groceries.removeAll { it.storeId in made }
            store.stores.removeAll { it.id in made }
            // Written now: the run may end before the delayed save, leaving test data on the device.
            store.flush()
        }
    }

    private fun tab(name: String) = compose.onNode(hasText(name) and hasClickAction()).performClick()

    private fun task(text: String) = store.tasks.single { it.text == text }

    @Test
    fun quickTaskReadsTheDate() {
        tab("Tasks")
        compose.waitUntilAtLeastOneExists(hasText("Quick task…"))
        // A focused quick task has a glow running round it for as long as it's focused:
        // the screen never rests, so the animation clock is held still.
        compose.mainClock.autoAdvance = false
        compose.onNode(hasText("Quick task…")).performClick()
        compose.onNode(isFocused()).apply {
            performTextInput("Gym $stamp in 6 days at 16h30")
            // A frame, so the field reads the date before Enter.
            compose.mainClock.advanceTimeByFrame()
            performImeAction()
        }
        compose.waitUntil(5_000) { store.tasks.any { it.text == "Gym $stamp" } }
        assertEquals(LocalDate.now().plusDays(6).atTime(LocalTime.of(16, 30)), task("Gym $stamp").reminder)
    }

    @Test
    fun aRepeatTypedInAQuickTaskMakesARepeatingTask() {
        tab("Tasks")
        compose.waitUntilAtLeastOneExists(hasText("Quick task…"))
        compose.mainClock.autoAdvance = false
        compose.onNode(hasText("Quick task…")).performClick()
        compose.onNode(isFocused()).apply {
            performTextInput("Bins $stamp every Monday at 19h")
            compose.mainClock.advanceTimeByFrame()
            performImeAction()
        }
        compose.waitUntil(5_000) { store.tasks.any { it.text == "Bins $stamp" } }
        val t = task("Bins $stamp")
        assertEquals(java.time.DayOfWeek.MONDAY, t.reminder!!.dayOfWeek)
        assertEquals(LocalTime.of(19, 0), t.reminder!!.toLocalTime())
        assertEquals(RepeatUnit.Week, t.repeat!!.unit)
    }

    @Test
    fun aNotePeekUnchecksItsBoxesAndDuplicatesIt() {
        val title = "Pack $stamp"
        compose.runOnUiThread { store.updateNote(store.newNote()) { it.copy(title = title, body = "- [x] Socks\n- [ ] Hat") } }
        tab("Notes")
        compose.waitUntilAtLeastOneExists(hasText(title))
        compose.onNode(hasText(title, substring = true) and hasClickAction()).performTouchInput { longClick() }
        compose.waitUntilAtLeastOneExists(hasText("1/2 · Uncheck all"))
        compose.onNode(hasText("1/2 · Uncheck all")).performClick()
        compose.waitUntil(5_000) { store.notes.single { it.title == title }.body == "- [ ] Socks\n- [ ] Hat" }
        compose.onNode(hasContentDescription("Duplicate")).performClick()
        compose.waitUntil(5_000) { store.notes.count { it.title == title } == 2 }
        assertTrue(store.notes.filter { it.title == title }.all { it.body == "- [ ] Socks\n- [ ] Hat" })
    }

    @Test
    fun linksInATaskAreTappable() {
        val text = "Read https://example.com/$stamp"
        compose.runOnUiThread { store.addTask(text, "", Accent.None, null) }
        tab("Tasks")
        // The text itself, not the row it's merged into.
        val node = hasText(text, substring = true)
        compose.waitUntilAtLeastOneExists(node, 5_000)
        val shown = compose.onAllNodes(node, useUnmergedTree = true).onFirst().fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty()
        val links = shown.flatMap { it.getLinkAnnotations(0, it.length) }
        assertEquals(1, links.size)
    }

    @Test
    fun stepsCheckOffInTheListAndAddInTheCard() {
        val name = "Clean $stamp"
        compose.runOnUiThread {
            store.addTask(name, "", Accent.None, null)
            store.updateTask(task(name).id) { it.withStep("Kitchen $stamp").withStep("Bath $stamp") }
        }
        tab("Tasks")

        // Unfold it and check a step off, right in the list.
        val unfold = hasContentDescription("Show steps") and hasAnyAncestor(hasText(name, substring = true))
        compose.waitUntilAtLeastOneExists(unfold, 5_000)
        compose.onNode(unfold).performClick()
        compose.onNode(hasText("Kitchen $stamp") and hasClickAction()).performClick()
        compose.waitUntil(5_000) { task(name).steps.first().done }

        // Open the task and add one; Enter adds it.
        compose.onNode(hasText(name, substring = true) and hasClickAction() and hasAnyAncestor(hasText(name, substring = true)).not()).performClick()
        compose.waitUntilAtLeastOneExists(hasText("Add a step"), 5_000)
        compose.onNode(hasText("Add a step")).performClick()
        compose.onNode(isFocused()).apply {
            performTextInput("Bed $stamp")
            performImeAction()
        }
        compose.waitUntil(5_000) { task(name).steps.size == 3 }
        assertEquals(listOf("Kitchen $stamp", "Bath $stamp", "Bed $stamp"), task(name).steps.map { it.text })
    }

    @Test
    fun quantitiesTypedWithTheNameAddUp() {
        val shop = "Shop $stamp"
        compose.runOnUiThread { store.addStore(shop) }
        tab("Groceries")
        compose.waitUntilAtLeastOneExists(hasText(shop) and hasClickAction(), 5_000)
        compose.onNode(hasText(shop) and hasClickAction()).performClick()
        compose.onNode((hasText("Add item") or hasContentDescription("Add item")) and hasClickAction()).performClick()

        fun add(typed: String) {
            compose.waitUntilAtLeastOneExists(isFocused(), 5_000)
            compose.onNode(isFocused()).performTextInput(typed)
            compose.onNode(hasText("Add") and hasClickAction()).performClick()
            compose.waitForIdle()
        }
        add("2 kg pommes $stamp")
        add("Lait $stamp x3")
        add("lait $stamp")

        val id = store.stores.single { it.name == shop }.id
        compose.waitUntil(5_000) { store.groceries.count { it.storeId == id } == 2 }
        val items = store.groceries.filter { it.storeId == id }.associate { it.name to it.quantity }
        assertEquals(mapOf("Pommes $stamp" to "2 kg", "Lait $stamp" to "4"), items)
        assertTrue(store.groceries.none { it.storeId == id && it.name.contains("x3") })
    }

    /** The task's row: the clickable line that holds its text. */
    private fun row(name: String) = hasText(name, substring = true) and hasClickAction() and hasAnyAncestor(hasText(name, substring = true)).not()

    @Test
    fun swipingATaskLeftCompletesIt() {
        val name = "Swipe $stamp"
        compose.runOnUiThread { store.addTask(name, "", Accent.None, null) }
        tab("Tasks")
        compose.waitUntilAtLeastOneExists(row(name), 5_000)
        // Right edge to left edge: well past half the row.
        compose.onNode(row(name)).performTouchInput { swipeLeft() }
        compose.waitUntil(5_000) { task(name).done }
    }

    @Test
    fun aShortSwipeSpringsBack() {
        val name = "Almost $stamp"
        compose.runOnUiThread { store.addTask(name, "", Accent.None, null) }
        tab("Tasks")
        compose.waitUntilAtLeastOneExists(row(name), 5_000)
        // A quarter of the row, then let go: short of half, the task stays to do.
        compose.onNode(row(name)).performTouchInput { swipeLeft(startX = right - 10f, endX = right - 10f - width / 4f) }
        compose.waitForIdle()
        Thread.sleep(800)
        assertTrue(!task(name).done)
    }

    @Test
    fun aLateTaskSaysSo() {
        val name = "Late $stamp"
        val soon = LocalDateTime.now().withSecond(0).withNano(0).plusHours(1)
        compose.runOnUiThread {
            store.addTask(name, "", Accent.None, soon)
            store.addTask("Past $stamp", "", Accent.None, soon.minusHours(3))
        }
        tab("Tasks")
        compose.waitUntilAtLeastOneExists(row("Past $stamp"), 5_000)
        // Only the one whose time has passed reads "Overdue".
        compose.onNode(row("Past $stamp")).assert(hasText("Overdue", substring = true))
        compose.onNode(row(name)).assert(hasText("Overdue", substring = true).not())
    }

    @Test
    fun aLateTaskMovedLaterIsNoLongerLate() {
        val name = "Moved $stamp"
        val past = LocalDateTime.now().withSecond(0).withNano(0).minusHours(2)
        compose.runOnUiThread { store.addTask(name, "", Accent.None, past) }
        tab("Tasks")
        compose.waitUntilAtLeastOneExists(row(name), 5_000)
        compose.onNode(row(name)).assert(hasText("Overdue", substring = true))
        // What checking off a repeating task does: the reminder moves to its next date.
        compose.runOnUiThread {
            val id = store.tasks.first { it.text == name }.id
            store.updateTask(id) { it.copy(reminder = past.plusDays(1)) }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodes(row(name).and(hasText("Overdue", substring = true))).fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    fun theTourGoesOnWithARealFingerPress() {
        compose.runOnUiThread { Tour.step = 0 }
        compose.waitUntilAtLeastOneExists(hasText("Three spaces, one swipe"), 5_000)
        // A finger moves a little while it presses: the button must still take it.
        compose.onNode(hasText("Next") and hasClickAction()).performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(6f, 4f))
            up()
        }
        compose.waitUntilAtLeastOneExists(hasText("Got an idea?"), 5_000)
        compose.onNode(hasText("Skip") and hasClickAction()).performClick()
        compose.waitUntil(5_000) { Tour.step == null }
    }

    @Test
    fun deletingAPlaceInUseKeepsOrRemovesItsReminders() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val vm = ApplicationProvider.getApplicationContext<UntitledApp>().store
            fun withPlace(): Long {
                val id = vm.savePlace(app.untitlednotes.data.SavedPlace(0, "Gym", 48.85, 2.35))
                vm.addTask("Gym bag", "", io.github.untitledapps.kit.theme.Accent.None, null, place = vm.places.first { it.id == id }.let { app.untitlednotes.data.PlaceReminder(it.name, it.lat, it.lon, placeId = it.id) })
                return id
            }
            try {
                var id = withPlace()
                assertEquals(1, vm.placeUses(id))
                vm.deletePlace(id)
                assertEquals("Gym", vm.tasks.last().place?.name)
                vm.tasks.removeAll { it.text == "Gym bag" }
                id = withPlace()
                vm.deletePlace(id, removeReminders = true)
                assertEquals(null, vm.tasks.last().place)
            } finally {
                vm.tasks.removeAll { it.text == "Gym bag" }
            }
        }
    }

    @Test
    fun swipingARepeatingTaskBringsItBackForNextTime() {
        val name = "Weekly $stamp"
        // Far enough that its next date stays in the same part of the list.
        val at = LocalDateTime.now().plusDays(40).withSecond(0).withNano(0)
        compose.runOnUiThread { store.addTask(name, "", Accent.None, at, repeat = Repeat(RepeatUnit.Month, anchor = at)) }
        tab("Tasks")
        compose.waitUntilAtLeastOneExists(row(name), 5_000)
        compose.onNode(row(name)).performTouchInput { swipeLeft() }
        compose.waitUntil(5_000) { task(name).reminder != at }
        // Still to do, on its next date: the row is back in place, not left off screen.
        compose.waitUntil(5_000) { compose.onNode(row(name)).fetchSemanticsNode().boundsInRoot.left >= 0f }
        assertTrue(!task(name).done)
    }

    @Test
    fun deletingATaskTakesItsReminderNotificationAway() {
        val name = "Ring $stamp"
        compose.runOnUiThread { store.addTask(name, "", Accent.None, LocalDateTime.now().minusMinutes(5).withSecond(0).withNano(0)) }
        val t = task(name)
        val app = ApplicationProvider.getApplicationContext<UntitledApp>()
        // Its reminder rang and is in the shade (notifications may be off on the test phone:
        // the app's own list of what it shows is what counts).
        Reminders.showing(app, t.id, true)
        compose.runOnUiThread { store.deleteTask(t.id) }
        Reminders.sync(app, store.tasks.toList())
        assertTrue(t.id !in Reminders.showingIds(app))
        compose.runOnUiThread { store.deleteTaskForever(t.id) }
    }
}
