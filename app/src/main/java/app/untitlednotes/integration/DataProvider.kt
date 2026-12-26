package app.untitlednotes.integration

import kotlinx.coroutines.runBlocking
import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.pm.PackageInfoCompat
import app.untitlednotes.app
import app.untitlednotes.data.AppSettings
import app.untitlednotes.data.AppStore
import io.github.untitledapps.kit.theme.Accent
import app.untitlednotes.data.FoundItem
import app.untitlednotes.data.ItemSearch
import app.untitlednotes.data.PlaceReminder
import app.untitlednotes.data.PlaceTrigger
import app.untitlednotes.data.Quantity
import app.untitlednotes.data.WATCH_NOTE
import app.untitlednotes.data.WATCH_STORE
import app.untitlednotes.data.WATCH_TASK
import app.untitlednotes.system.Geofences
import app.untitlednotes.data.isLate
import java.time.LocalDateTime
import java.time.ZoneId
import app.untitlednotes.data.SharedText
import io.github.untitledapps.kit.theme.swatch
import io.github.untitledapps.contract.NotesContract
import io.github.untitledapps.contract.NotesContract.Items
import io.github.untitledapps.contract.NotesContract.Theme
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.FutureTask

/**
 * Notes, tasks and groceries for the other Untitled apps (see NotesContract): search, latest
 * items, a quick note or task, a task checked off, the app's colors. Guarded by a signature
 * permission (manifest): only apps signed with the same key get in.
 */
class DataProvider : ContentProvider() {
    private val authority by lazy { NotesContract.authority(context!!.packageName) }
    private val matcher by lazy {
        UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(authority, NotesContract.PATH_SEARCH, SEARCH)
            addURI(authority, NotesContract.PATH_RECENT, RECENT)
            addURI(authority, NotesContract.PATH_NOTES, NOTES)
            addURI(authority, "${NotesContract.PATH_NOTES}/#", NOTE)
            addURI(authority, NotesContract.PATH_TASKS, TASKS)
            addURI(authority, "${NotesContract.PATH_TASKS}/#", TASK)
            addURI(authority, NotesContract.PATH_GROCERIES, GROCERIES)
            addURI(authority, "${NotesContract.PATH_GROCERIES}/#", GROCERY)
            addURI(authority, NotesContract.PATH_SUMMARY, SUMMARY)
            addURI(authority, NotesContract.PATH_STORES, STORES)
            addURI(authority, NotesContract.PATH_THEME, THEME)
            addURI(authority, NotesContract.PATH_INFO, INFO)
        }
    }

    // The store loads on first use, like for a widget.
    override fun onCreate(): Boolean = true

    private val store: AppStore get() = context!!.app.store

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor? {
        val match = matcher.match(uri)
        val cursor = when (match) {
            SEARCH, RECENT -> onMain {
                val s = store
                val here = Geofences.insideKeys(context!!)
                val types = types(uri, s.settings)
                val q = uri.getQueryParameter(NotesContract.PARAM_QUERY).orEmpty()
                val found = if (match == SEARCH) {
                    ItemSearch.search(q, limit(uri, 20), types, s.notes.toList(), s.tasks.toList(), s.stores.toList(), s.groceries.toList())
                } else {
                    ItemSearch.recent(limit(uri, 5), types, s.notes.toList(), s.shownTasks, s.stores.toList(), s.groceries.toList())
                }
                MatrixCursor(Items.ALL, found.size).apply {
                    found.forEachIndexed { i, f ->
                        addRow(arrayOf<Any?>(i, f.id, f.type, f.title, f.snippet, f.updatedAt, f.done?.let { if (it) 1 else 0 }, f.listName, if (f.locked) 1 else 0, *details(s, f, here)))
                    }
                }
            }
            THEME -> onMain {
                val s = store.settings
                MatrixCursor(Theme.ALL, 1).apply {
                    addRow(arrayOf<Any?>(s.themeMode.key(), s.colorSource.key(), s.seed.swatch().toArgb(), s.paletteStyle.key(), s.contrast.level, if (s.pureBlack) 1 else 0))
                }
            }
            INFO -> {
                val app = context!!.app
                MatrixCursor(NotesContract.Info.ALL, 1).apply {
                    val code = runCatching { PackageInfoCompat.getLongVersionCode(app.packageManager.getPackageInfo(app.packageName, 0)) }.getOrDefault(0L)
                    val s = onMain { store.settings }
                    addRow(arrayOf<Any?>(NotesContract.VERSION, app.versionName, code, s.notesOn.bit(), s.tasksOn.bit(), s.groceriesOn.bit()))
                }
            }
            SUMMARY -> onMain {
                val s = store
                val st = s.settings
                val now = LocalDateTime.now()
                val todo = if (st.tasksOn) s.tasks.filter { !it.done } else emptyList()
                MatrixCursor(NotesContract.Summary.ALL, 1).apply {
                    addRow(arrayOf<Any?>(
                        todo.count { it.isLate(now) },
                        todo.count { t -> t.reminder?.let { !it.isBefore(now) && it.toLocalDate() == now.toLocalDate() } == true },
                        todo.size,
                        if (st.groceriesOn) s.groceries.count { !it.checked && s.store(it.storeId) != null } else 0,
                        if (st.notesOn) s.notes.size else 0,
                        st.sounds.bit(),
                    ))
                }
            }
            STORES -> onMain {
                val s = store
                val here = Geofences.insideKeys(context!!)
                val shown = if (s.settings.groceriesOn) s.stores.toList() else emptyList()
                MatrixCursor(NotesContract.Stores.ALL, shown.size).apply {
                    shown.forEachIndexed { i, st ->
                        addRow(arrayOf<Any?>(i, st.id, st.name, color(st.accent), s.groceriesOf(st.id).count { !it.checked }, st.place?.name, trigger(st.place), (st.place != null && "$WATCH_STORE:${st.id}" in here).bit()))
                    }
                }
            }
            else -> return null
        }
        cursor.setNotificationUri(context!!.contentResolver, NotesContract.contentUri(context!!.packageName))
        return cursor
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        var fresh = true
        val text = values?.getAsString(NotesContract.Insert.TEXT)?.trim().orEmpty()
        val title = values?.getAsString(NotesContract.Insert.TITLE)?.trim().orEmpty()
        val id = when (matcher.match(uri)) {
            NOTES -> onMain {
                if ((text.isEmpty() && title.isEmpty()) || !store.settings.notesOn) return@onMain null
                val (t, body) = SharedText(text, title.takeIf { it.isNotEmpty() }).asNote()
                store.newNote().also { id -> store.updateNote(id) { it.copy(title = t, body = body) } }
            }
            TASKS -> onMain {
                if (text.isEmpty() || !store.settings.tasksOn) return@onMain null
                store.addTypedTask(text, dayFirst = Locale.getDefault().country != "US")
                store.tasks.lastOrNull()?.id
            }
            GROCERIES -> onMain {
                val s = store
                if (text.isEmpty() || !s.settings.groceriesOn) return@onMain null
                val storeId = values?.getAsLong(NotesContract.Insert.STORE_ID)?.takeIf { s.store(it) != null }
                    ?: s.stores.firstOrNull()?.id ?: return@onMain null
                val quantity = values?.getAsString(NotesContract.Insert.QUANTITY)?.trim().orEmpty()
                val before = s.groceries.map { it.id }.toSet()
                s.addGrocery(storeId, text, quantity, null)
                // A new line, or the line already there whose quantity grew (that one can't be undone).
                s.groceries.firstOrNull { it.id !in before }?.id
                    ?: s.groceries.firstOrNull { it.storeId == storeId && !it.checked && it.name.trim().equals(Quantity.parse(text).name, ignoreCase = true) }?.id
                        .also { fresh = false }
            }
            else -> throw IllegalArgumentException("Can't insert into $uri")
        } ?: return null
        saved()
        val item = ContentUris.withAppendedId(uri, id)
        // A line that grew holds more than this insert now: no taking it back.
        synchronized(inserted) {
            val now = SystemClock.elapsedRealtime()
            inserted.values.removeAll { now - it > NotesContract.UNDO_WINDOW_MS }
            if (fresh) inserted[item.toString()] = now else inserted.remove(item.toString())
        }
        return item
    }

    /** Items inserted here a moment ago (their URI → when), the only ones [delete] takes back. */
    private val inserted = HashMap<String, Long>()

    /** A task's [Items.DONE] set to 1 or 0 (a repeating task moves on to its next date instead); no value toggles it. */
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int {
        val match = matcher.match(uri)
        if (match != TASK && match != GROCERY) throw IllegalArgumentException("Can't update $uri")
        val id = ContentUris.parseId(uri)
        val done = values?.getAsInteger(Items.DONE)?.let { it != 0 }
        val changed = onMain {
            // A section turned off is out of reach, as for queries and inserts.
            if (match == TASK && !store.settings.tasksOn || match == GROCERY && !store.settings.groceriesOn) return@onMain 0
            if (match == TASK) {
                val task = store.tasks.firstOrNull { it.id == id } ?: return@onMain 0
                if (done == null || done != task.done) store.toggleTask(id)
            } else {
                val item = store.grocery(id) ?: return@onMain 0
                store.setGroceryChecked(id, done ?: !item.checked)
            }
            1
        }
        if (changed > 0) saved()
        return changed
    }

    /**
     * Undo of an insert (NotesContract.UNDO_WINDOW_MS): only an item inserted here, through the
     * very URI that came back, a moment ago. Notes and tasks go to the trash. Anything else: 0.
     */
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int {
        val match = matcher.match(uri)
        if (match != NOTE && match != TASK && match != GROCERY) return 0
        val at = synchronized(inserted) { inserted.remove(uri.toString()) } ?: return 0
        if (SystemClock.elapsedRealtime() - at > NotesContract.UNDO_WINDOW_MS) return 0
        val id = ContentUris.parseId(uri)
        val removed = onMain {
            val s = store
            when (match) {
                NOTE -> s.deleteNote(id) != null
                TASK -> s.deleteTask(id).isNotEmpty()
                else -> (s.grocery(id) != null).also { if (it) s.deleteGrocery(id) }
            }
        }
        if (!removed) return 0
        saved()
        return 1
    }

    override fun getType(uri: Uri): String? = when (matcher.match(uri)) {
        SEARCH, RECENT, NOTES, TASKS, GROCERIES, STORES -> "vnd.android.cursor.dir/vnd.$authority.item"
        NOTE, TASK, GROCERY, THEME, INFO, SUMMARY -> "vnd.android.cursor.item/vnd.$authority.item"
        else -> null
    }

    /**
     * Written before the other app gets its answer (Android can stop this one right after), then
     * shown everywhere (widgets, notification), as after a widget action.
     */
    private fun saved() {
        val app = context!!.app
        val save = onMain { app.store.pendingSave() }
        runCatching { runBlocking { save() } }
        Handler(Looper.getMainLooper()).post { app.store.scope.launch { app.commit() } }
    }

    private fun color(a: Accent) = if (a.isNone) null else a.swatch().toArgb()
    private fun trigger(p: PlaceReminder?) = p?.let { if (it.trigger == PlaceTrigger.Arrive) NotesContract.PLACE_ARRIVE else NotesContract.PLACE_LEAVE }
    private fun Boolean.bit() = if (this) 1 else 0

    /** The newer columns of a row (color to place), in [Items.ALL] order, from the item itself. */
    private fun details(s: AppStore, f: FoundItem, here: Set<String>): Array<Any?> {
        val zone = ZoneId.systemDefault()
        // The place's columns, name to "here"; the key is its geofence's ("task:42").
        fun place(p: PlaceReminder?, key: String): List<Any?> = listOf(
            p?.name, trigger(p), p?.lat, p?.lon, p?.radius, (p?.everyVisit == true).bit(), (p != null && key in here).bit(),
        )
        return when (f.type) {
            NotesContract.TYPE_NOTE -> s.note(f.id)?.let { n ->
                listOf<Any?>(color(n.accent), n.favorite.bit(), null, 0, 0, 0) + place(n.place, "$WATCH_NOTE:${n.id}")
            }
            NotesContract.TYPE_TASK -> s.tasks.firstOrNull { it.id == f.id }?.let { t ->
                listOf<Any?>(
                    color(t.accent), 0, t.reminder?.atZone(zone)?.toInstant()?.toEpochMilli(), (t.repeat != null).bit(),
                    t.steps.count { it.done }, t.steps.size,
                ) + place(t.place, "$WATCH_TASK:${t.id}")
            }
            else -> s.groceries.firstOrNull { it.id == f.id }?.let { g -> s.store(g.storeId) }?.let { st ->
                listOf<Any?>(color(st.accent), 0, null, 0, 0, 0) + place(st.place, "$WATCH_STORE:${st.id}")
            }
        }.let { it ?: (listOf<Any?>(null, 0, null, 0, 0, 0) + place(null, "")) }.toTypedArray()
    }

    private fun types(uri: Uri, s: AppSettings): Set<String> {
        val on = buildSet {
            if (s.notesOn) add(NotesContract.TYPE_NOTE)
            if (s.tasksOn) add(NotesContract.TYPE_TASK)
            if (s.groceriesOn) add(NotesContract.TYPE_GROCERY)
        }
        val asked = uri.getQueryParameter(NotesContract.PARAM_TYPES)?.split(',')?.map { it.trim() }?.toSet() ?: return on
        return on intersect asked
    }

    private fun limit(uri: Uri, default: Int): Int =
        (uri.getQueryParameter(NotesContract.PARAM_LIMIT)?.toIntOrNull() ?: default).coerceIn(1, 100)

    companion object {
        private const val SEARCH = 1
        private const val RECENT = 2
        private const val NOTES = 3
        private const val NOTE = 4
        private const val TASKS = 5
        private const val TASK = 6
        private const val GROCERY = 7
        private const val THEME = 8
        private const val INFO = 9
        private const val GROCERIES = 10
        private const val SUMMARY = 11
        private const val STORES = 12

        /** "TonalSpot" → "tonal_spot", as the contract spells them. */
        private fun Enum<*>.key(): String = name.replace(Regex("(?<=[a-z])(?=[A-Z])"), "_").lowercase()

        /** The store lives on the main thread, like the UI that changes it. */
        private fun <T> onMain(block: () -> T): T {
            if (Looper.myLooper() == Looper.getMainLooper()) return block()
            val task = FutureTask(block)
            Handler(Looper.getMainLooper()).post(task)
            return task.get()
        }

        /** Tells the observers of the provider that [kind] of data changed (called once it is saved). */
        fun notifyChanged(context: Context, kind: String) {
            // Earlier versions of notes are never shared: nothing for other apps to refresh.
            if (kind == AppStore.KIND_NOTE_HISTORY) return
            val path = when (kind) {
                AppStore.KIND_NOTE -> NotesContract.PATH_NOTES
                AppStore.KIND_TASK -> NotesContract.PATH_TASKS
                AppStore.KIND_STORE, AppStore.KIND_GROCERY -> NotesContract.PATH_GROCERIES
                AppStore.KIND_SETTINGS -> NotesContract.PATH_THEME
                else -> null // labels and the like: everything
            }
            val base = NotesContract.contentUri(context.packageName)
            fun notify(uri: Uri) { runCatching { context.contentResolver.notifyChange(uri, null) } }
            notify(if (path == null) base else base.buildUpon().appendPath(path).build())
            // The summary says which sections count and whether the sounds are on.
            if (kind == AppStore.KIND_SETTINGS) notify(base.buildUpon().appendPath(NotesContract.PATH_SUMMARY).build())
        }
    }
}
