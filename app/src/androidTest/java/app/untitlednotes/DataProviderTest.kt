package app.untitlednotes

import android.content.ComponentName
import android.content.ContentValues
import android.content.pm.PermissionInfo
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.compose.runtime.snapshots.Snapshot
import android.os.Handler
import android.os.HandlerThread
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.untitlednotes.data.PlaceReminder
import app.untitlednotes.data.PlaceTrigger
import app.untitlednotes.data.Step
import app.untitlednotes.integration.DataProvider
import io.github.untitledapps.kit.theme.Accent
import app.untitlednotes.integration.OpenActivity
import io.github.untitledapps.contract.NotesContract
import io.github.untitledapps.contract.NotesContract.Items
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * The data other Untitled apps read (NotesContract): only for apps signed with the same key,
 * search, quick note and task, task checked off, change notifications.
 */
@RunWith(AndroidJUnit4::class)
class DataProviderTest {
    private val app = ApplicationProvider.getApplicationContext<UntitledApp>()
    private val store = app.store
    private val pkg = app.packageName
    private val resolver = app.contentResolver
    private val stamp = "zq" + System.currentTimeMillis().toString().takeLast(6)
    private val permission = if (pkg.endsWith(".debug")) NotesContract.PERMISSION_DEBUG else NotesContract.PERMISSION

    private fun onMain(block: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(block)

    @After
    fun clean() {
        onMain {
            store.notes.removeAll { stamp in it.title || stamp in it.body }
            store.tasks.removeAll { stamp in it.text }
        }
        store.flush()
    }

    private fun rows(uri: Uri): List<Map<String, String?>> = resolver.query(uri, null, null, null, null)!!.use { c ->
        buildList {
            while (c.moveToNext()) add(c.columnNames.associateWith { col ->
                val i = c.getColumnIndexOrThrow(col)
                if (c.isNull(i)) null else c.getString(i)
            })
        }
    }

    @Test
    fun onlySameKeyAppsGetIn() {
        val pm = app.packageManager
        // Another Untitled app installed first may own the permission, and Android then hides it
        // from this one: its level can only be checked when it is visible.
        val info = runCatching { pm.getPermissionInfo(permission, 0) }.getOrNull()
        if (info != null) assertEquals(PermissionInfo.PROTECTION_SIGNATURE, info.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE)
        val provider = pm.getProviderInfo(ComponentName(app, DataProvider::class.java), 0)
        assertEquals(NotesContract.authority(pkg), provider.authority)
        assertEquals(permission, provider.readPermission)
        assertEquals(permission, provider.writePermission)
        assertEquals(permission, pm.getActivityInfo(ComponentName(app, OpenActivity::class.java), 0).permission)
        assertEquals(NotesContract.OPEN_ACTIVITY, OpenActivity::class.java.name)
        // Another app (here the shell) is turned away; its error goes to stderr (Android 12+ to read it).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val (stdout, stdin, stderr) = InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommandRwe("content query --uri ${NotesContract.recentUri(pkg = pkg)}")
            stdin.close()
            fun read(fd: ParcelFileDescriptor) = ParcelFileDescriptor.AutoCloseInputStream(fd).bufferedReader().readText()
            val out = read(stdout) + read(stderr)
            assertTrue(out, "Permission Denial" in out || "SecurityException" in out)
            assertTrue(out, "Row:" !in out)
        }
    }

    @Test
    fun quickNoteIsFoundIgnoringAccents() {
        val uri = resolver.insert(NotesContract.contentUri(pkg).buildUpon().appendPath(NotesContract.PATH_NOTES).build(), ContentValues().apply {
            put(NotesContract.Insert.TEXT, "Crème brûlée $stamp")
        })!!
        val id = uri.lastPathSegment!!.toLong()
        assertEquals("Crème brûlée $stamp", store.note(id)?.body)
        val found = rows(NotesContract.searchUri("creme BRULEE $stamp", pkg = pkg)).single()
        assertEquals(id.toString(), found[Items.ITEM_ID])
        assertEquals(NotesContract.TYPE_NOTE, found[Items.TYPE])
        assertEquals("Crème brûlée $stamp", found[Items.TITLE])
        assertNull(found[Items.DONE])
    }

    @Test
    fun lockedNoteShowsItsTitleOnly() {
        var id = 0L
        onMain {
            id = store.newNote()
            store.updateNote(id) { it.copy(title = "Vault $stamp", body = "hidden$stamp", locked = true) }
        }
        assertTrue(rows(NotesContract.searchUri("hidden$stamp", pkg = pkg)).isEmpty())
        val row = rows(NotesContract.searchUri("vault $stamp", pkg = pkg)).single()
        assertEquals("1", row[Items.LOCKED])
        assertNull(row[Items.SNIPPET])
    }

    @Test
    fun quickTaskThenCheckedOffAndBack() {
        val uri = resolver.insert(NotesContract.contentUri(pkg).buildUpon().appendPath(NotesContract.PATH_TASKS).build(), ContentValues().apply {
            put(NotesContract.Insert.TEXT, "Water plants $stamp")
        })!!
        val id = uri.lastPathSegment!!.toLong()
        val task = store.tasks.first { it.id == id }
        assertEquals("Water plants $stamp", task.text)
        assertEquals("0", rows(NotesContract.searchUri("plants $stamp", pkg = pkg)).single()[Items.DONE])

        val item = NotesContract.itemUri(NotesContract.TYPE_TASK, id, pkg)
        assertEquals(1, resolver.update(item, ContentValues().apply { put(Items.DONE, 1) }, null, null))
        assertTrue(store.tasks.first { it.id == id }.done)
        assertEquals(1, resolver.update(item, ContentValues().apply { put(Items.DONE, 1) }, null, null))
        assertTrue(store.tasks.first { it.id == id }.done) // already done: stays done
        assertEquals(1, resolver.update(item, null, null, null)) // no value: toggles
        assertTrue(!store.tasks.first { it.id == id }.done)
        assertEquals(0, resolver.update(NotesContract.itemUri(NotesContract.TYPE_TASK, 987_654_321, pkg), null, null, null))
    }

    @Test
    fun observersHearAboutChanges() {
        val heard = CountDownLatch(1)
        val thread = HandlerThread("observer").apply { start() }
        val observer = object : ContentObserver(Handler(thread.looper)) {
            override fun onChange(selfChange: Boolean, uri: Uri?) { heard.countDown() }
        }
        resolver.registerContentObserver(NotesContract.contentUri(pkg), true, observer)
        try {
            onMain {
                store.addTask("Heard $stamp", "", app.store.settings.defaultTaskAccent, null)
                Snapshot.sendApplyNotifications() // what a frame of the app does; no screen here
            }
            assertTrue(heard.await(5, TimeUnit.SECONDS))
        } finally {
            resolver.unregisterContentObserver(observer)
            thread.quitSafely()
        }
    }

    @Test
    fun themeAndOpeningAreThere() {
        val theme = rows(NotesContract.contentUri(pkg).buildUpon().appendPath(NotesContract.PATH_THEME).build()).single()
        assertNotNull(theme[NotesContract.Theme.SEED_COLOR])
        assertTrue(theme[NotesContract.Theme.MODE] in setOf("system", "light", "dark"))
        assertTrue(theme[NotesContract.Theme.PALETTE_STYLE]!!.matches(Regex("[a-z_]+")))
        assertNotNull(app.packageManager.resolveActivity(NotesContract.openIntent(NotesContract.TYPE_NOTE, 1, pkg), 0))
    }

    @Test
    fun versionIsReadable() {
        assertEquals(NotesContract.VERSION, NotesContract.installedVersion(resolver, pkg))
        val info = rows(NotesContract.contentUri(pkg).buildUpon().appendPath(NotesContract.PATH_INFO).build()).single()
        assertEquals(app.versionName, info[NotesContract.Info.APP_VERSION])
        // Unknown parameters and types are ignored, not refused.
        val odd = NotesContract.searchUri(stamp, pkg = pkg).buildUpon()
            .appendQueryParameter("future", "1").appendQueryParameter(NotesContract.PARAM_TYPES, "note,someday").build()
        assertNotNull(resolver.query(odd, null, null, null, null)?.use { it.count })
    }

    @Test
    fun taskRowsCarryReminderStepsAndPlace() {
        val at = java.time.LocalDateTime.now().plusDays(1).withSecond(0).withNano(0)
        onMain {
            store.addTask("Pick up $stamp", "", Accent.None, at, place = PlaceReminder("Bakery", 48.85, 2.35, trigger = PlaceTrigger.Leave))
            val id = store.tasks.last().id
            store.updateTask(id) { it.copy(steps = listOf(Step(1, "a", done = true), Step(2, "b"))) }
        }
        val row = rows(NotesContract.searchUri(stamp, pkg = pkg)).single { it[Items.TYPE] == NotesContract.TYPE_TASK }
        assertEquals(at.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli().toString(), row[Items.REMINDER_AT])
        assertEquals("1", row[Items.STEPS_DONE])
        assertEquals("2", row[Items.STEPS_TOTAL])
        assertEquals("Bakery", row[Items.PLACE_NAME])
        assertEquals(NotesContract.PLACE_LEAVE, row[Items.PLACE_TRIGGER])
        assertEquals(48.85, row[Items.PLACE_LAT]!!.toDouble(), 1e-9)
        assertEquals("200", row[Items.PLACE_RADIUS])
        assertEquals("0", row[Items.PLACE_EVERY_VISIT])
        assertEquals("0", row[Items.PLACE_HERE])
        // Inside its circle, as the geofences last saw it.
        val prefs = app.getSharedPreferences("places", android.content.Context.MODE_PRIVATE)
        val saved = prefs.getStringSet("set", emptySet())!!.toSet()
        val id = row[Items.ITEM_ID]
        try {
            prefs.edit().putStringSet("set", saved + "task:$id|48.850000,2.350000,200|1").commit()
            assertEquals("1", rows(NotesContract.searchUri(stamp, pkg = pkg)).single { it[Items.TYPE] == NotesContract.TYPE_TASK }[Items.PLACE_HERE])
        } finally {
            prefs.edit().putStringSet("set", saved).commit()
        }
    }

    @Test
    fun anInsertCanBeTakenBackOnceAndOnlyThat() {
        val uri = { p: String -> path(p) }
        // A task and a note just inserted: taken back once, into the trash.
        val task = resolver.insert(uri(NotesContract.PATH_TASKS), ContentValues().apply { put(NotesContract.Insert.TEXT, "Undo me $stamp") })!!
        val note = resolver.insert(uri(NotesContract.PATH_NOTES), ContentValues().apply { put(NotesContract.Insert.TEXT, "Undo note $stamp") })!!
        assertEquals(1, resolver.delete(task, null, null))
        assertEquals(1, resolver.delete(note, null, null))
        assertEquals(0, resolver.delete(task, null, null))
        val taskId = android.content.ContentUris.parseId(task)
        val noteId = android.content.ContentUris.parseId(note)
        onMain {
            assertTrue(store.tasks.none { it.id == taskId })
            assertTrue(store.trashedTasks.any { it.task.id == taskId })
            assertTrue(store.note(noteId) == null)
            assertTrue(store.trashedNotes.any { it.note.id == noteId })
            store.deleteTaskForever(taskId); store.deleteNoteForever(noteId)
        }
        // An item made in the app itself is never deleted from outside.
        var own = 0L
        onMain { own = store.newNote(); store.updateNote(own) { it.copy(title = "Mine $stamp") } }
        assertEquals(0, resolver.delete(NotesContract.itemUri(NotesContract.TYPE_NOTE, own, pkg), null, null))
        onMain { assertNotNull(store.note(own)); store.deleteNote(own, toTrash = false) }
        // A grocery: a new line can be taken back; a quantity added to a line already there can't.
        var storeId = 0L
        onMain { storeId = store.addStore("Undo shop $stamp") }
        try {
            val values = { ContentValues().apply { put(NotesContract.Insert.TEXT, "pears $stamp"); put(NotesContract.Insert.STORE_ID, storeId) } }
            val first = resolver.insert(uri(NotesContract.PATH_GROCERIES), values())!!
            val again = resolver.insert(uri(NotesContract.PATH_GROCERIES), values())!!
            assertEquals(first, again)
            assertEquals(0, resolver.delete(again, null, null))
            onMain { assertNotNull(store.grocery(android.content.ContentUris.parseId(first))) }
        } finally {
            onMain { store.deleteStore(storeId) }
        }
        var other = 0L
        onMain { other = store.addStore("Undo shop 2 $stamp") }
        try {
            val line = resolver.insert(uri(NotesContract.PATH_GROCERIES), ContentValues().apply { put(NotesContract.Insert.TEXT, "figs $stamp"); put(NotesContract.Insert.STORE_ID, other) })!!
            assertEquals(1, resolver.delete(line, null, null))
            onMain { assertTrue(store.grocery(android.content.ContentUris.parseId(line)) == null) }
        } finally {
            onMain { store.deleteStore(other) }
        }
    }

    private fun path(p: String) = NotesContract.contentUri(pkg).buildUpon().appendPath(p).build()

    @Test
    fun groceriesAddedCheckedAndCounted() {
        var storeId = 0L
        onMain { storeId = store.addStore("Shop $stamp") }
        try {
            val before = rows(path(NotesContract.PATH_SUMMARY)).single()[NotesContract.Summary.GROCERIES_LEFT]!!.toInt()
            val added = resolver.insert(path(NotesContract.PATH_GROCERIES), ContentValues().apply {
                put(NotesContract.Insert.TEXT, "2 kg apples $stamp")
                put(NotesContract.Insert.STORE_ID, storeId)
            })!!
            val shop = rows(path(NotesContract.PATH_STORES)).single { it[NotesContract.Stores.STORE_ID] == storeId.toString() }
            assertEquals("1", shop[NotesContract.Stores.ITEMS_LEFT])
            assertEquals(before + 1, rows(path(NotesContract.PATH_SUMMARY)).single()[NotesContract.Summary.GROCERIES_LEFT]!!.toInt())
            val id = android.content.ContentUris.parseId(added)
            onMain { assertEquals("2 kg", store.grocery(id)!!.quantity) }
            // Into the cart, and out again.
            assertEquals(1, resolver.update(added, ContentValues().apply { put(Items.DONE, 1) }, null, null))
            onMain { assertTrue(store.grocery(id)!!.checked) }
            assertEquals(1, resolver.update(added, ContentValues().apply { put(Items.DONE, 0) }, null, null))
            onMain { assertTrue(!store.grocery(id)!!.checked) }
        } finally {
            onMain { store.deleteStore(storeId) }
        }
    }

    @Test
    fun sectionsOnAndSummary() {
        val info = rows(path(NotesContract.PATH_INFO)).single()
        assertEquals("1", info[NotesContract.Info.TASKS_ON])
        val late = rows(path(NotesContract.PATH_SUMMARY)).single()[NotesContract.Summary.TASKS_LATE]!!.toInt()
        onMain { store.addTask("Late $stamp", "", Accent.None, java.time.LocalDateTime.now().minusHours(1)) }
        assertEquals(late + 1, rows(path(NotesContract.PATH_SUMMARY)).single()[NotesContract.Summary.TASKS_LATE]!!.toInt())
    }

    @Test
    fun newScreensOpen() {
        for (type in listOf(NotesContract.TYPE_NOTE, NotesContract.TYPE_TASK, NotesContract.TYPE_GROCERY)) {
            assertNotNull(app.packageManager.resolveActivity(NotesContract.newIntent(type, pkg), 0))
        }
    }

    @Test
    fun aSectionTurnedOffCantBeChangedFromOutside() {
        val uri = resolver.insert(path(NotesContract.PATH_TASKS), ContentValues().apply { put(NotesContract.Insert.TEXT, "Off $stamp") })!!
        val id = android.content.ContentUris.parseId(uri)
        onMain { store.updateSettings { it.copy(tasksOn = false) } }
        try {
            assertEquals(0, resolver.update(uri, ContentValues().apply { put(NotesContract.Items.DONE, 1) }, null, null))
            onMain { assertTrue(!store.tasks.single { it.id == id }.done) }
        } finally {
            onMain { store.updateSettings { it.copy(tasksOn = true) }; store.tasks.removeAll { it.id == id } }
        }
        // Same for groceries.
        var shop = 0L
        onMain { shop = store.addStore("Off shop $stamp") }
        val item = resolver.insert(path(NotesContract.PATH_GROCERIES), ContentValues().apply {
            put(NotesContract.Insert.TEXT, "Off item $stamp"); put(NotesContract.Insert.STORE_ID, shop)
        })!!
        onMain { store.updateSettings { it.copy(groceriesOn = false) } }
        try {
            assertEquals(0, resolver.update(item, ContentValues().apply { put(NotesContract.Items.DONE, 1) }, null, null))
            onMain { assertTrue(store.grocery(android.content.ContentUris.parseId(item))?.checked == false) }
        } finally {
            onMain { store.updateSettings { it.copy(groceriesOn = true) }; store.deleteStore(shop) }
        }
    }
}
