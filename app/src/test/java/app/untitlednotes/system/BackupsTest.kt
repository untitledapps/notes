package app.untitlednotes.system

import io.github.untitledapps.kit.backup.folderJustLost
import app.untitlednotes.data.Note
import android.app.KeyguardManager
import android.app.Activity
import app.untitlednotes.startTestJobs
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import app.untitlednotes.UntitledApp
import app.untitlednotes.data.AppJson
import app.untitlednotes.data.Backup
import app.untitlednotes.data.TaskItem
import io.github.untitledapps.kit.backup.backUpNow
import io.github.untitledapps.kit.backup.rememberBackupRows
import io.github.untitledapps.kit.theme.Look
import io.github.untitledapps.kit.theme.UntitledTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast
import java.io.File
import java.io.FileNotFoundException
import java.time.LocalDate

/** Backups: the daily files of the folder, and what an import accepts. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class BackupsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val app: UntitledApp = ApplicationProvider.getApplicationContext()
    private val dir = File(app.cacheDir, "backups").apply { deleteRecursively(); mkdirs() }
    private val backups by lazy { NotesBackups(app) }
    private val tree = DocumentsContract.buildTreeDocumentUri(AUTHORITY, "root").toString()
    private val today = "untitled-notes-auto-${LocalDate.now()}.json"

    @Before fun folder() {
        // The job itself is run by hand below.
        startTestJobs(app)
        FolderProvider.dir = dir; FolderProvider.full = false; FolderProvider.writes = 0
        app.getSharedPreferences("kit_backups", 0).edit().clear().commit()
        Robolectric.buildContentProvider(FolderProvider::class.java).create(ProviderInfo().apply { authority = AUTHORITY })
        // Straight in the settings: choosing it would also start the daily job.
        app.store.updateSettings { it.copy(autoBackupFolder = tree) }
    }

    /** Saved at once: the next class must not open on a lost folder. */
    @After fun off() { backups.chooseFolder(null); app.store.flush(); dir.deleteRecursively() }

    private fun names() = dir.list()!!.sorted()
    private fun day(ago: Long) = "untitled-notes-auto-${LocalDate.now().minusDays(ago)}.json"

    /** The files are written on another thread, the rest follows on the main one. */
    private fun waitFor(condition: () -> Boolean) = compose.waitUntil(10_000) { shadowOf(Looper.getMainLooper()).idle(); condition() }

    /** Runs on the main thread like the app, waiting for the files. */
    private fun backUp(): Result<String> {
        var done: Result<String>? = null
        CoroutineScope(Dispatchers.Main).launch { done = runCatching { backups.backUpNow(app) } }
        waitFor { done != null }
        return done!!
    }

    @Test fun onlyTheAppsOwnNamesAreReplaced() {
        // A copy the user renamed, and the doubles Android 8 and 9 leave.
        val mine = "untitled-notes-auto-${LocalDate.now()}-before.json"
        File(dir, mine).writeText("mine")
        listOf("$today (1)", "${day(1)} (1)").forEach { File(dir, it).writeText("old") }
        backUp().getOrThrow()
        assertEquals(listOf(today, mine, "${day(1)} (1)").sorted(), names())
    }

    @Test fun theLastSevenDaysAreKept() {
        (1L..9L).forEach { File(dir, day(it)).writeText("old") }
        // Another app's backups and the user's own files, in the same folder.
        val others = listOf("untitled-launcher-auto-2020-01-01.json", "untitled-notes-2020-01-01.json", "photo.jpg")
        others.forEach { File(dir, it).writeText("mine") }
        assertEquals(today, backUp().getOrThrow())
        assertEquals((listOf(today) + (1L..6L).map(::day) + others).sorted(), names())
        assertNotNull(backups.read(File(dir, today).readText()))
        assertNotNull(backups.lastAt)
    }

    @Test fun aSecondBackupOfTheDayReplacesTheFirst() {
        backUp().getOrThrow()
        File(dir, today).writeText("earlier today")
        backUp().getOrThrow()
        assertEquals(listOf(today), names())
        assertNotNull(backups.read(File(dir, today).readText()))
    }

    @Test fun aFailedBackupKeepsTheEarlierOnes() {
        File(dir, today).writeText("earlier today"); File(dir, day(1)).writeText("yesterday")
        FolderProvider.full = true
        assertTrue(backUp().isFailure)
        assertTrue("it did try to write", FolderProvider.writes > 0)
        assertEquals(listOf(day(1), today).sorted(), names())
        assertEquals("earlier today", File(dir, today).readText())
    }

    /** The class name is saved on every phone with its daily job. */
    @Test fun theDailyJobKeepsItsName() {
        assertEquals("app.untitlednotes.system.BackupWorker", BackupWorker::class.java.name)
        backups.chooseFolder(tree)
        assertEquals(1, WorkManager.getInstance(app).getWorkInfosForUniqueWork("auto-backup").get().count { !it.state.isFinished })
        var result: ListenableWorker.Result? = null
        CoroutineScope(Dispatchers.Main).launch { result = TestListenableWorkerBuilder<BackupWorker>(app).build().doWork() }
        waitFor { result != null }
        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(listOf(today), names())
        backups.chooseFolder(null)
        assertEquals(0, WorkManager.getInstance(app).getWorkInfosForUniqueWork("auto-backup").get().count { !it.state.isFinished })
    }

    /** Opens the import on [text], as if picked in Android's file picker. */
    private fun import(text: String) {
        val file = File(dir, "picked.json").apply { writeText(text) }
        val picker = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) {
                    dispatchResult(requestCode, DocumentsContract.buildDocumentUriUsingTree(DocumentsContract.buildTreeDocumentUri(AUTHORITY, "root"), "root/${file.name}"))
                }
            }
        }
        turning.setContent {
            UntitledTheme(Look()) {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides picker) { Column { rememberBackupRows(backups).forEach { it() } } }
            }
        }
        compose.onNodeWithText("Import a backup").performClick()
    }

    private val turning by lazy { androidx.compose.ui.test.junit4.StateRestorationTester(compose) }

    /** The phone turned on the question: still asked, and its yes still replaces. */
    @Test fun theQuestionOfAnImportSurvivesAScreenTurn() {
        val before = app.store.exportJson()
        try {
            import(AppJson.encodeToString(Backup.serializer(), AppJson.decodeFromString(Backup.serializer(), before).copy(tasks = listOf(TaskItem(7, "From the backup")))))
            waitFor { shown }
            turning.emulateSavedInstanceStateRestore()
            waitFor { shown }
            compose.onNodeWithText("Replace").performClick()
            compose.waitForIdle()
            assertEquals(listOf("From the backup"), app.store.tasks.map { it.text })
            assertTrue("asked once", !shown)
        } finally { app.store.restore(app.store.readBackup(before)) }
    }

    private val shown get() = compose.onAllNodes(androidx.compose.ui.test.hasText("Replace everything?")).fetchSemanticsNodes().isNotEmpty()

    @Test fun anImportAsksThenReplaces() {
        val before = app.store.exportJson()
        try {
            val one = AppJson.decodeFromString(Backup.serializer(), before).copy(tasks = listOf(TaskItem(7, "From the backup")))
            import(AppJson.encodeToString(Backup.serializer(), one))
            waitFor { shown }
            assertTrue("nothing before the yes", app.store.tasks.none { it.text == "From the backup" })
            compose.onNodeWithText("Replace").performClick()
            compose.waitForIdle()
            assertEquals(listOf("From the backup"), app.store.tasks.map { it.text })
            assertNotNull("this phone's folder stays", backups.folder)
        } finally { app.store.restore(app.store.readBackup(before)) }
    }

    @Test fun anotherFileIsRefusedBeforeAsking() {
        import("""{"app":"untitled-launcher","version":1,"settings":{}}""")
        waitFor { ShadowToast.getTextOfLatestToast() != null }
        assertEquals("This file is not an Untitled Notes backup", ShadowToast.getTextOfLatestToast())
        assertTrue(!shown)
    }

    /** What the rows launched: the folder picker (null) or the export's file name. */
    private val launched = mutableListOf<Any?>()

    private fun showRows() {
        val recorder = object : ActivityResultRegistryOwner {
            override val activityResultRegistry = object : ActivityResultRegistry() {
                override fun <I, O> onLaunch(requestCode: Int, contract: ActivityResultContract<I, O>, input: I, options: ActivityOptionsCompat?) { launched += input }
            }
        }
        compose.setContent {
            UntitledTheme(Look()) {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides recorder) { Column { rememberBackupRows(backups).forEach { it() } } }
            }
        }
    }

    private fun isShown(text: String) = compose.onAllNodes(androidx.compose.ui.test.hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

    @Test fun aLostFolderIsSaidInTheRowsAndCanBeReplaced() {
        showRows()
        compose.waitForIdle()
        assertTrue(!isShown("Backup folder not found"))
        dir.deleteRecursively()
        compose.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
        waitFor { isShown("Backup folder not found") }
        assertTrue(!isShown("last:"))
        compose.onNodeWithText("Back up now").performClick()
        waitFor { launched.isNotEmpty() }
        assertEquals(listOf<Any?>(null), launched)
    }

    @Test fun aLostFolderIsSaidOnceUntilItIsBack() {
        fun justLost(): Boolean {
            var lost: Boolean? = null
            CoroutineScope(Dispatchers.Main).launch { lost = backups.folderJustLost(app) }
            waitFor { lost != null }
            return lost!!
        }
        assertEquals(false, justLost())
        dir.deleteRecursively()
        assertEquals(listOf(true, false), List(2) { justLost() })
        dir.mkdirs()
        assertEquals(false, justLost())
        dir.deleteRecursively()
        assertEquals(true, justLost())
        app.store.updateSettings { it.copy(autoBackupFolder = null) }
        assertEquals("turned off: nothing is lost", false, justLost())
    }

    /** Android 10: the question goes through [UnlockActivity], which can be answered here. */
    @Config(sdk = [29])
    @Test fun exportingLockedNotesAsksFirst() = asksForLockedNotes("Export everything")

    /** The daily file holds them too: a folder of one's choosing must not be a way around. */
    @Config(sdk = [29])
    @Test fun choosingTheFolderAsksFirstWithLockedNotes() {
        app.store.updateSettings { it.copy(autoBackupFolder = null) }
        asksForLockedNotes("Automatic backup")
    }

    /** [row] opens its picker at once without a locked note; with one, only after a yes. */
    private fun asksForLockedNotes(row: String) {
        shadowOf(app.getSystemService(KeyguardManager::class.java)).setIsDeviceSecure(true)
        val before = app.store.notes.toList()
        try {
            app.store.notes.clear()
            app.store.notes += Note(1, "Open", "x")
            showRows()
            // The row itself: its middle may be the "?" of its help.
            fun tap() { compose.onNodeWithText(row).performSemanticsAction(SemanticsActions.OnClick); shadowOf(Looper.getMainLooper()).idle(); compose.waitForIdle() }
            tap()
            assertEquals("no locked note: nothing asked", 1, launched.size)

            app.store.notes += Note(2, "Secret", "y", locked = true)
            for ((answer, launches) in listOf(Activity.RESULT_CANCELED to 1, Activity.RESULT_OK to 2)) {
                tap()
                val ask = shadowOf(compose.activity).nextStartedActivity
                assertEquals(UnlockActivity::class.java.name, ask.component!!.className)
                assertEquals("not before the answer", 1, launched.size)
                val screen = Robolectric.buildActivity(UnlockActivity::class.java, ask).create().get()
                shadowOf(screen).receiveResult(shadowOf(screen).nextStartedActivityForResult.intent, answer, null)
                compose.waitForIdle()
                assertEquals(launches, launched.size)
            }
        } finally { app.store.notes.clear(); app.store.notes += before }
    }

    private companion object { const val AUTHORITY = "test.folder" }
}

/**
 * A folder as Android's file picker gives them, over [dir]: what DocumentsContract asks of a
 * provider. Not a DocumentsProvider: Robolectric queries those in a way they refuse.
 */
class FolderProvider : ContentProvider() {
    private fun file(uri: Uri) = File(dir, DocumentsContract.getDocumentId(uri).removePrefix("root/"))

    override fun onCreate() = true

    // Like a DocumentsProvider: no answer about a folder that isn't there.
    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? =
        if (!dir.exists()) null else MatrixCursor(arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME)).apply {
            if (uri.lastPathSegment != "children") addRow(arrayOf<Any?>("root", "Backups"))
            else dir.listFiles()!!.forEach { addRow(arrayOf<Any?>("root/${it.name}", it.name)) }
        }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val uri = extras!!.getParcelable("uri", Uri::class.java)!!
        val name = extras.getString(Document.COLUMN_DISPLAY_NAME)
        val now = when (method) {
            // A taken name gets a number, as on a phone.
            "android:createDocument" -> generateSequence(0) { it + 1 }
                .map { File(dir, if (it == 0) name!! else "${name!!.removeSuffix(".json")} ($it).json") }
                .first { !it.exists() }.also { it.createNewFile() }
            "android:renameDocument" -> File(dir, name!!).also { check(file(uri).renameTo(it)) }
            "android:deleteDocument" -> file(uri).also { check(it.delete()) }
            else -> error(method)
        }
        return Bundle().apply { putParcelable("uri", DocumentsContract.buildDocumentUriUsingTree(uri, "root/${now.name}")) }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if ('w' in mode) { writes++; if (full) throw FileNotFoundException("No space left") }
        return ParcelFileDescriptor.open(file(uri), ParcelFileDescriptor.parseMode(mode))
    }

    override fun getType(uri: Uri) = "application/json"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?) = 0
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0

    companion object { lateinit var dir: File; var full = false; var writes = 0 }
}
