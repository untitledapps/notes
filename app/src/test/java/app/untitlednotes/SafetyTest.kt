package app.untitlednotes

import org.junit.After
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.cancelAndJoin
import io.github.untitledapps.kit.updates.AppUpdates
import app.untitlednotes.ui.settings.SettingsJump
import androidx.test.espresso.Espresso
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsActions
import android.content.ContentValues
import android.content.pm.ProviderInfo
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.data.AppJson
import app.untitlednotes.data.AppSettings
import app.untitlednotes.data.AppStore
import app.untitlednotes.data.Backup
import app.untitlednotes.data.GroceryItem
import app.untitlednotes.data.Note
import app.untitlednotes.data.NoteHistory
import app.untitlednotes.data.NoteVersion
import app.untitlednotes.data.Repeat
import app.untitlednotes.data.RepeatUnit
import app.untitlednotes.data.Store
import app.untitlednotes.data.TaskItem
import app.untitlednotes.data.WhatsNewMode
import app.untitlednotes.data.sanitized
import app.untitlednotes.integration.DataProvider
import app.untitlednotes.system.NoteLock
import app.untitlednotes.ui.components.Hints
import app.untitlednotes.widget.WidgetSettings
import app.untitlednotes.widget.WidgetSettingsStore
import io.github.untitledapps.contract.NotesContract
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDateTime

/** Nothing the user wrote is lost, and no file, name or full disk keeps the app from opening. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class SafetyTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<UntitledApp>()
    private val store get() = app.store

    private lateinit var before: AppSettings

    /** The settings outlive a test: the next class must find them as they were. */
    @After fun putBack() { store.updateSettings { before }; runCatching { store.flush() } }

    @Before fun quiet() {
        startTestJobs(app)
        before = store.settings
        store.updateSettings {
            it.copy(
                onboarded = true, whatsNew = WhatsNewMode.Never, startTab = 0, tourStep = null, updateReminderAt = Long.MAX_VALUE,
                seenHints = it.seenHints + "tour" + "updates" + Hints.ALL,
            )
        }
        store.notes.clear()
    }

    private fun backup(vararg notes: Note, tasks: List<TaskItem> = emptyList()) = Backup(
        settings = AppSettings(), notes = notes.toList(), tasks = tasks, stores = listOf(Store(3, "Shop")), groceries = listOf(GroceryItem(5, 3, "Bread")),
    )

    /** Any write of a grocery item fails, like on a full disk. */
    private fun breakTheDisk() = SQLiteDatabase.openDatabase(app.getDatabasePath("untitled.db").path, null, SQLiteDatabase.OPEN_READWRITE).use {
        it.execSQL("CREATE TRIGGER full BEFORE INSERT ON items WHEN NEW.kind = 'grocery' BEGIN SELECT RAISE(ABORT, 'full'); END")
    }

    @Test fun labelsNamedLikeTheHeadersOpen() {
        store.notes += listOf(Note(1, "a", "", favorite = true, tags = listOf("Favorites")), Note(2, "b", "", tags = listOf("Favorites")), Note(3, "c", "", tags = listOf("Others")), Note(4, "d", ""))
        store.tasks += listOf(TaskItem(5, "e", tags = listOf("Unlabeled")), TaskItem(6, "f"))
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitForIdle()
            assertTrue(compose.onAllNodes(hasText("Favorites")).fetchSemanticsNodes().size >= 2)
        }
    }

    @Test fun anEmptiedNoteGoesToTheTrashWithWhatItSaid() {
        store.notes += Note(1, "Recipe", "Eggs", updatedAt = 1, createdAt = 1)
        store.updateNote(1) { it.copy(body = "") }
        store.updateNote(1) { it.copy(title = "") }
        store.deleteNote(1)
        assertEquals("Recipe" to "Eggs", store.trashedNotes.single().note.let { it.title to it.body })
        assertEquals(1, store.versionsOf(1).size)
        // Never held anything: simply dropped.
        store.deleteNote(store.newNote())
        assertEquals(1, store.trashedNotes.size)
    }

    @Test fun impossibleDatesInABackupAreDropped() {
        val far = LocalDateTime.MAX
        val soon = LocalDateTime.of(2027, 1, 4, 9, 0)
        val clean = backup(
            Note(9, "n", ""),
            tasks = listOf(
                TaskItem(1, "days", reminder = soon, repeat = Repeat(RepeatUnit.Week, 0, setOf(0, 3, 9), soon)),
                TaskItem(2, "far", reminder = far, repeat = Repeat(RepeatUnit.Day, 1, anchor = soon)),
            ),
        ).copy(noteHistory = listOf(NoteHistory(9, List(3) { NoteVersion("v$it", "", Long.MAX_VALUE) }))).sanitized()
        assertEquals(setOf(3), clean.tasks[0].repeat!!.days)
        assertEquals(1, clean.tasks[0].repeat!!.every)
        assertNull(clean.tasks[1].reminder)
        assertNull(clean.tasks[1].repeat)
        assertEquals(3, clean.noteHistory.single().versions.map { it.at }.toSet().size)
    }

    @Test fun aBackupSaysWhichAppItIsFrom() {
        assertTrue(store.exportJson().contains("\"app\":\"untitled-notes\""))
        val other = AppJson.encodeToString(Backup.serializer(), backup()).replace("untitled-notes", "untitled-shows").let { if ("\"app\"" in it) it else it.replaceFirst("{", "{\"app\":\"untitled-shows\",") }
        assertTrue(runCatching { store.readBackup(other) }.isFailure)
    }

    @Test fun anImportThatCannotBeSavedChangesNothing() {
        store.notes += Note(1, "Mine", "")
        store.flush()
        breakTheDisk()
        assertTrue(runCatching { store.restore(backup(Note(2, "Theirs", ""))) }.isFailure)
        assertEquals(listOf("Mine"), store.notes.map { it.title })
        assertTrue(store.groceries.isEmpty())
        assertEquals(listOf("Mine"), AppStore(app).notes.map { it.title })
    }

    @Test fun leavingWithAFullDiskDoesNotCrash() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            breakTheDisk()
            store.stores += Store(3, "Shop"); store.groceries += GroceryItem(5, 3, "Bread")
            scenario.moveToState(Lifecycle.State.CREATED)
        }
    }

    @Test fun anotherAppsAddIsSavedBeforeItsAnswer() {
        store.updateSettings { it.copy(tasksOn = true) }
        val authority = NotesContract.contentUri(app.packageName).authority
        val provider = Robolectric.buildContentProvider(DataProvider::class.java).create(ProviderInfo().apply { this.authority = authority }).get()
        val uri = NotesContract.contentUri(app.packageName).buildUpon().appendPath(NotesContract.PATH_TASKS).build()
        assertNotNull(provider.insert(uri, ContentValues().apply { put(NotesContract.Insert.TEXT, "Call Sam") }))
        assertTrue(AppStore(app).tasks.any { it.text == "Call Sam" })
    }

    @Test fun boxesCheckedOnTheWidgetShowInTheOpenNote() {
        store.notes += Note(1, "List", "- [ ] milk")
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onAllNodes(hasText("List") and hasClickAction()).onFirst().performClick()
            compose.waitForIdle()
            compose.runOnIdle { store.updateNote(1) { it.copy(body = "- [x] milk and eggs") } }
            compose.waitForIdle()
            compose.onNode(hasSetTextAction() and hasText("milk and eggs", substring = true)).assertExists()
        }
    }

    @Test fun aRotationKeepsAnUnlockedNoteOpen() {
        store.notes += Note(1, "Secret", "x", locked = true)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            NoteLock.keepOpen(1)
            scenario.recreate()
            assertFalse(NoteLock.hides(store.note(1)!!))
            scenario.moveToState(Lifecycle.State.CREATED)
            assertTrue(NoteLock.hides(store.note(1)!!))
        }
    }

    @Test fun lockingANoteRedrawsItsWidgetAtOnce() {
        store.notes += Note(1, "Secret", "x")
        compose.waitForIdle()
        var redraws = 0
        store.onNotesChanged = { redraws++ }
        store.updateNote(1) { it.copy(locked = true) }
        assertEquals(1, redraws)
    }

    @Test fun aWidgetsSettingsCanBeReadAfterItsRemoval() = runBlocking {
        WidgetSettingsStore.save(app, 999, WidgetSettings(theme = "dark"))
        WidgetSettingsStore.delete(app, listOf(999))
        assertEquals("system", WidgetSettingsStore.load(app, 999).theme)
    }

    @Test fun openStaysInReachOnASmallScreen() {
        RuntimeEnvironment.setQualifiers("+fr-w320dp-h640dp-xhdpi")
        store.notes += Note(1, "Liste", "- [ ] lait")
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onAllNodes(hasText("Liste") and hasClickAction()).onFirst().performTouchInput { longClick() }
            compose.waitForIdle()
            compose.onNode(hasText("Ouvrir") and hasClickAction()).assertWidthIsAtLeast(80.dp).assertHeightIsAtLeast(36.dp)
        }
    }

    @Test fun groceriesWithoutAStoreLeaveTheSearch() {
        store.updateSettings { it.copy(startTab = 2, groceriesOn = true) }
        store.stores += Store(3, "Shop")
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.onNode(hasContentDescription("Search every store") and hasClickAction()).performClick()
            compose.waitForIdle()
            compose.runOnIdle { store.deleteStore(3) }
            compose.waitForIdle()
            compose.onAllNodes(hasContentDescription("New store") or hasText("New store")).onFirst().assertExists()
        }
    }

    private fun tap(what: SemanticsMatcher) {
        compose.waitUntilAtLeastOneExists(what, 5_000)
        compose.onAllNodes(what).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }

    @Test fun backFromAVersionGoesToTheList() {
        store.notes += Note(1, "Links", "now")
        store.noteHistories += NoteHistory(1, listOf(NoteVersion("Links", "before", 5_000)))
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(hasText("Links") and hasClickAction())
            tap(hasText("History", substring = true) and hasClickAction())
            tap(hasText("1 line", substring = true) and hasClickAction())
            compose.onNode(hasText("Restore")).assertExists()
            Espresso.pressBack()
            compose.waitForIdle()
            compose.onNode(hasText("Restore")).assertDoesNotExist()
            compose.onNode(hasText("1 line", substring = true)).assertExists()
        }
    }

    @Test fun hintsWaitForTheirTab() {
        store.notes += listOf(Note(1, "a", ""), Note(2, "b", ""))
        store.updateSettings { it.copy(startTab = 1, seenHints = it.seenHints - Hints.NOTE_HOLD) }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.mainClock.advanceTimeBy(3_000)
            compose.waitForIdle()
            assertFalse(Hints.NOTE_HOLD in store.settings.seenHints)
            tap(hasText("Notes") and hasClickAction())
            compose.mainClock.advanceTimeBy(3_000)
            compose.waitForIdle()
            assertTrue(Hints.NOTE_HOLD in store.settings.seenHints)
        }
    }

    @Test fun aPlaceBeingSetSurvivesARotation() {
        store.notes += Note(1, "Shop", "x")
        store.updateSettings { it.copy(noteActions = true) }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            tap(hasText("Shop") and hasClickAction())
            tap(hasContentDescription("Location reminder") and hasClickAction())
            compose.onNode(hasSetTextAction() and hasText("Name")).performTextInput("Bakery")
            scenario.recreate()
            compose.waitForIdle()
            compose.onNode(hasSetTextAction() and hasText("Bakery")).assertExists()
        }
    }

    @Test fun anUpdateFoundWhileTheScreenTurnsIsShown() {
        val updates = AppUpdates("https://github.com/a/b") { Thread.sleep(300); AppUpdates.Release("9.0", "") }
        runBlocking {
            val asking = launch { updates.check(app, "1.0") }
            delay(100)
            asking.cancelAndJoin()
        }
        assertEquals("9.0", updates.found?.version)
    }

    @Test fun theTaskSettingsComeIntoViewOnASmallScreen() {
        RuntimeEnvironment.setQualifiers("+w320dp-h400dp-xhdpi")
        store.updateSettings { it.copy(tasksOn = true) }
        ActivityScenario.launch(MainActivity::class.java).use {
            SettingsJump.tasks = true
            tap(hasText("Settings") and hasClickAction())
            compose.mainClock.advanceTimeBy(2_000)
            compose.waitForIdle()
            compose.onAllNodes(hasText("Default task color")).onFirst().assertExists()
        }
    }

    @Test fun storesAndTrashCloseTheirSettings() {
        store.updateSettings { it.copy(groceriesOn = true) }
        fun top(text: String) = compose.onNode(hasText(text)).fetchSemanticsNode().positionInRoot.y
        ActivityScenario.launch(MainActivity::class.java).use {
            tap(hasText("Settings") and hasClickAction())
            tap(hasText("Groceries") and hasClickAction() and !hasText("Settings"))
            assertTrue(top("Stores & aisles") > top("Check off in all stores"))
        }
    }

    @Test fun aLostBackupFolderIsSaidWhenTheAppOpens() {
        app.getSharedPreferences("kit_backups", 0).edit().clear().commit()
        store.updateSettings { it.copy(autoBackupFolder = "content://gone/tree/root") }
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitUntilAtLeastOneExists(hasText("Backup folder not found"), 5_000)
            compose.onNode(hasText("Choose folder") and hasClickAction()).assertExists()
        }
    }
}
