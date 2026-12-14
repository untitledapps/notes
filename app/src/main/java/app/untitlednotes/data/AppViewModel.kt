package app.untitlednotes.data

import android.content.Context
import app.untitlednotes.R
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.untitlednotes.ui.theme.Accent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDateTime
import java.util.concurrent.atomic.AtomicLong

/** Screens still say `vm`: the store plays the view model role for the whole app. */
typealias AppViewModel = AppStore

private val Context.settingsStore by preferencesDataStore("settings")
private val SETTINGS = stringPreferencesKey("settings_json")

val AppJson = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }

/** The export file. `version` lets future versions read old backups. */
@Serializable
data class Backup(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val settings: AppSettings,
    val notes: List<Note>,
    val tasks: List<TaskItem>,
    val stores: List<Store>,
    val groceries: List<GroceryItem>,
    val trashedNotes: List<TrashedNote> = emptyList(),
    val trashedTasks: List<TrashedTask> = emptyList(),
    val labels: List<Label> = emptyList(),
    val places: List<SavedPlace> = emptyList(),
)

/** Largest backup file read for import: far above any real backup, small enough not to run out of memory. */
const val MAX_BACKUP_BYTES = 20 * 1024 * 1024

/**
 * A backup file comes from outside the app and may be damaged or edited by hand. Values the
 * app could never produce are fixed here, so a bad file cannot crash the app on every launch:
 * duplicate ids (lists key their rows by id), colors outside the color wheel, settings outside
 * their choices, grocery items pointing to a missing store or aisle.
 */
fun Backup.sanitized(): Backup {
    fun Accent.safe(): Accent =
        if (hue.isNaN() || hue < 0f) Accent.None
        else Accent(hue % 360f, if (vivid.isNaN()) 1f else vivid.coerceIn(0.15f, 1f))

    val noteIds = HashSet<Long>()
    val cleanNotes = notes.filter { noteIds.add(it.id) }.map { it.copy(accent = it.accent.safe()) }
    val cleanTrashedNotes = trashedNotes.filter { noteIds.add(it.note.id) }.map { it.copy(note = it.note.copy(accent = it.note.accent.safe())) }
    val taskIds = HashSet<Long>()
    val cleanTasks = tasks.filter { taskIds.add(it.id) }.map { it.copy(accent = it.accent.safe()) }
    val cleanTrashedTasks = trashedTasks.filter { taskIds.add(it.task.id) }.map { it.copy(task = it.task.copy(accent = it.task.accent.safe())) }
    val cleanStores = stores.distinctBy { it.id }.map { st ->
        st.copy(accent = st.accent.safe(), aisles = st.aisles.distinctBy { it.id }.map { it.copy(accent = it.accent.safe()) })
    }
    val aislesByStore = cleanStores.associate { st -> st.id to st.aisles.map { it.id }.toSet() }
    val cleanGroceries = groceries.distinctBy { it.id }
        .filter { it.storeId in aislesByStore }
        .map { g -> if (g.aisleId != null && g.aisleId !in aislesByStore.getValue(g.storeId)) g.copy(aisleId = null) else g }
    val st = settings
    return copy(
        settings = st.copy(
            seed = st.seed.safe().takeUnless { it.isNone } ?: Accent.Purple,
            defaultNoteAccent = st.defaultNoteAccent.safe(),
            defaultTaskAccent = st.defaultTaskAccent.safe(),
            startTab = st.startTab.takeIf { it in 0..2 } ?: 0,
            noteColumns = st.noteColumns.takeIf { it in 1..2 } ?: 2,
            notePreviewLines = st.notePreviewLines.takeIf { it in setOf(4, 9, 16) } ?: 9,
            trashDays = st.trashDays.takeIf { it in AppStore.TRASH_CHOICES } ?: 30,
        ),
        notes = cleanNotes, tasks = cleanTasks, stores = cleanStores, groceries = cleanGroceries,
        trashedNotes = cleanTrashedNotes, trashedTasks = cleanTrashedTasks,
        labels = labels.distinctBy { it.key }.map { it.copy(accent = it.accent.safe()) },
        places = places.distinctBy { it.id }.filter { it.lat in -90.0..90.0 && it.lon in -180.0..180.0 }
            .map { it.copy(radius = it.radius.coerceIn(PlaceReminder.MIN_RADIUS, PlaceReminder.MAX_RADIUS)) },
    )
}

/**
 * The single source of truth, shared by the UI, widgets and notifications.
 * State lives in memory (Compose snapshot lists, instant UI) and every change
 * is written to the database shortly after, in the background.
 */
class AppStore(private val context: Context) {
    private val db = AppDatabase.open(context)
    private val io = Mutex()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ids = AtomicLong(1000)
    private fun nextId() = ids.incrementAndGet()

    /** Called after each persisted change (reminders, notification, widgets). */
    var onTasksChanged: (suspend () -> Unit)? = null
    var onGroceriesChanged: (suspend () -> Unit)? = null
    var onNotesChanged: (suspend () -> Unit)? = null
    /** The app's colors or theme changed (the widgets use them). */
    var onLookChanged: (suspend () -> Unit)? = null
    /** A list ([KIND_NOTE]…) or the settings ([KIND_SETTINGS]) was just saved: other apps reading the data refresh. */
    var onDataChanged: ((kind: String) -> Unit)? = null

    // region Settings
    var settings by mutableStateOf(AppSettings())
        private set

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val before = settings.trashDays
        val next = transform(settings)
        if (next.modulesOn == 0) return // at least one module stays on
        settings = next
        if (settings.trashDays != before) purgeTrash()
    }
    // endregion

    val notes = mutableStateListOf<Note>()
    val tasks = mutableStateListOf<TaskItem>()
    val stores = mutableStateListOf<Store>()
    val groceries = mutableStateListOf<GroceryItem>()

    /** Trash: deleted notes and tasks, kept [AppSettings.trashDays] days. */
    val trashedNotes = mutableStateListOf<TrashedNote>()
    val trashedTasks = mutableStateListOf<TrashedTask>()

    /** Labels with their color and emoji (items refer to them by name). */
    val labels = mutableStateListOf<Label>()

    /** Places kept for location reminders (Home, Work…). */
    val places = mutableStateListOf<SavedPlace>()

    // region Persistence
    private suspend fun load() {
        settings = context.settingsStore.data.first()[SETTINGS]
            ?.let { runCatching { AppJson.decodeFromString(AppSettings.serializer(), it) }.getOrNull() }
            ?: AppSettings()
        // Settings saved with every module off (an older bug) get them back.
        if (settings.modulesOn == 0) settings = settings.copy(notesOn = true, tasksOn = true, groceriesOn = true)
        val dao = db.items()
        val n = dao.all(NOTE).decode(Note.serializer())
        val t = dao.all(TASK).decode(TaskItem.serializer())
        val s = dao.all(STORE).decode(Store.serializer())
        val g = dao.all(GROCERY).decode(GroceryItem.serializer())
        val seeded = n.isEmpty() && t.isEmpty() && s.isEmpty() && g.isEmpty() && !settings.onboarded
        if (seeded) {
            seed()
        } else {
            notes.addAll(n); tasks.addAll(t); groceries.addAll(g)
            trashedNotes.addAll(dao.all(TRASH_NOTE).decode(TrashedNote.serializer()))
            trashedTasks.addAll(dao.all(TRASH_TASK).decode(TrashedTask.serializer()))
            purgeTrash()
            labels.addAll(dao.all(LABEL).decode(Label.serializer()))
            places.addAll(dao.all(PLACE).decode(SavedPlace.serializer()))
            registerMissingLabels()
            // Early builds seeded two sample stores (ids 100 and 101): drop them unless they hold items.
            stores.addAll(s.filterNot { st -> st.id in setOf(100L, 101L) && g.none { it.storeId == st.id } })
        }
        ids.set(maxOf(1000, maxId()))
        // What is on disk now: nothing to write until it changes. The welcome note isn't on disk
        // yet: written at once (else it was gone at the next launch, unless edited).
        if (seeded) persisted.forEach { it.save() } else persisted.forEach { it.markWritten() }
        writtenSettings = settings
    }

    /** The highest id in use (notes, tasks, stores, aisles, items): new ids start above it. */
    private fun maxId(): Long = sequenceOf(
        notes.asSequence().map { it.id },
        tasks.asSequence().map { it.id },
        stores.asSequence().map { it.id },
        stores.asSequence().flatMap { st -> st.aisles.asSequence().map { it.id } },
        groceries.asSequence().map { it.id },
        trashedNotes.asSequence().map { it.note.id },
        trashedTasks.asSequence().map { it.task.id },
        places.asSequence().map { it.id },
    ).flatten().maxOrNull() ?: 0

    private fun <T> List<ItemRow>.decode(serializer: KSerializer<T>): List<T> =
        mapNotNull { runCatching { AppJson.decodeFromString(serializer, it.json) }.getOrNull() }

    /**
     * A list saved in the database as rows of [kind]. Each change is written shortly after
     * (debounced); [flush] writes at once. A list equal to the last one written is skipped.
     */
    private inner class Persisted<T>(
        val kind: String,
        val list: List<T>,
        val serializer: KSerializer<T>,
        /** Widgets, shortcuts, reminders: refreshed once the list has been still that long. */
        val settle: Long = 0,
        val after: (suspend () -> Unit)? = null,
    ) {
        private var refresh: Job? = null
        private var written: List<T>? = null

        fun markWritten() { written = list.toList() }

        suspend fun save(items: List<T> = list.toList()) {
            val before = written
            if (items == before) return
            withContext(Dispatchers.IO) {
                // A row's id only has to be unique in its list: its position is. Only the rows
                // that changed are encoded and written: typing in one note rewrites that note,
                // not all of them.
                fun row(i: Int) = ItemRow(kind, i.toLong(), i, AppJson.encodeToString(serializer, items[i]))
                io.withLock {
                    if (before == null) db.items().replace(kind, items.indices.map(::row))
                    else db.items().patch(kind, items.indices.filter { before.getOrNull(it) != items[it] }.map(::row), items.size)
                }
            }
            // Only once on disk: a failed write is tried again with the next change or flush.
            written = items
        }

        @OptIn(FlowPreview::class)
        fun watch() = scope.launch {
            snapshotFlow { list.toList() }.drop(1).debounce(350).collect { items ->
                save(items)
                onDataChanged?.invoke(kind)
                val then = after ?: return@collect
                refresh?.cancel()
                refresh = scope.launch { delay(settle); then() }
            }
        }
    }

    private val persisted = listOf(
        // Typing in a note saves it often; its widget and shortcuts wait for a pause.
        Persisted(NOTE, notes, Note.serializer(), settle = 1_500) { onNotesChanged?.invoke() },
        Persisted(TASK, tasks, TaskItem.serializer()) { onTasksChanged?.invoke() },
        Persisted(STORE, stores, Store.serializer()) { onGroceriesChanged?.invoke() },
        Persisted(GROCERY, groceries, GroceryItem.serializer()) { onGroceriesChanged?.invoke() },
        Persisted(TRASH_NOTE, trashedNotes, TrashedNote.serializer()),
        Persisted(TRASH_TASK, trashedTasks, TrashedTask.serializer()),
        // Labels order the tasks (notification, widget) and color the notes widget.
        Persisted(LABEL, labels, Label.serializer()) { onTasksChanged?.invoke(); onNotesChanged?.invoke() },
        Persisted(PLACE, places, SavedPlace.serializer()),
    )

    private var writtenSettings: AppSettings? = null

    // After the lists and [persisted] above: Kotlin runs initializers in the order they're written.
    init {
        runBlocking(Dispatchers.IO) { load() }
        observe()
    }

    @OptIn(FlowPreview::class)
    private fun observe() {
        persisted.forEach { it.watch() }
        scope.launch {
            var modules = Triple(settings.notesOn, settings.tasksOn, settings.groceriesOn)
            fun look(s: AppSettings) = listOf(s.colorSource, s.seed, s.paletteStyle, s.contrast, s.pureBlack)
            var lookBefore = look(settings)
            var shown = settings.shownPart()
            // What other apps read from the settings: sections on, theme and colors.
            fun shared(s: AppSettings) = listOf(s.notesOn, s.tasksOn, s.groceriesOn, s.themeMode) + look(s)
            var sharedBefore = shared(settings)
            snapshotFlow { settings }.drop(1).debounce(200).collect { s ->
                writeSettings(s)
                // Notification options live in settings; the app's own bookkeeping (hints seen,
                // the tour's step, last backup…) changes nothing in reminders or widgets.
                val nowShown = s.shownPart()
                if (nowShown != shown) {
                    shown = nowShown
                    onTasksChanged?.invoke()
                }
                val now = Triple(s.notesOn, s.tasksOn, s.groceriesOn)
                if (now != modules) {
                    modules = now
                    onNotesChanged?.invoke()
                    onGroceriesChanged?.invoke()
                }
                if (shared(s) != sharedBefore) {
                    sharedBefore = shared(s)
                    onDataChanged?.invoke(KIND_SETTINGS)
                }
                if (look(s) != lookBefore) {
                    lookBefore = look(s)
                    onLookChanged?.invoke()
                }
            }
        }
    }

    private suspend fun writeSettings(s: AppSettings) {
        if (s == writtenSettings) return
        withContext(Dispatchers.IO) {
            context.settingsStore.edit { it[SETTINGS] = AppJson.encodeToString(AppSettings.serializer(), s) }
        }
        writtenSettings = s
    }

    /** Writes what changed right now (app going to background, a widget or notification action). */
    fun flush() {
        val snapshots = persisted.map { it to it.list.toList() }
        val st = settings
        runBlocking {
            snapshots.forEach { (p, items) -> @Suppress("UNCHECKED_CAST") (p as Persisted<Any?>).save(items as List<Any?>) }
            writeSettings(st)
        }
    }

    fun exportJson(): String = AppJson.encodeToString(
        Backup.serializer(),
        Backup(
            settings = settings, notes = notes.toList(), tasks = tasks.toList(), stores = stores.toList(), groceries = groceries.toList(),
            trashedNotes = trashedNotes.toList(), trashedTasks = trashedTasks.toList(), labels = labels.toList(),
            places = places.toList(),
        ),
    )

    /** Replaces everything with the backup. Returns a short summary, or throws if the file is not a backup. */
    fun importJson(json: String): String {
        val b = AppJson.decodeFromString(Backup.serializer(), json).sanitized()
        notes.clear(); notes.addAll(b.notes)
        tasks.clear(); tasks.addAll(b.tasks)
        stores.clear(); stores.addAll(b.stores)
        groceries.clear(); groceries.addAll(b.groceries)
        trashedNotes.clear(); trashedNotes.addAll(b.trashedNotes)
        trashedTasks.clear(); trashedTasks.addAll(b.trashedTasks)
        labels.clear(); labels.addAll(b.labels)
        places.clear(); places.addAll(b.places)
        registerMissingLabels()
        // The backup folder belongs to this phone (a permission Android gave here), not to the file.
        settings = b.settings.copy(onboarded = true, autoBackupFolder = settings.autoBackupFolder, lastBackupAt = settings.lastBackupAt)
        if (settings.modulesOn == 0) settings = settings.copy(notesOn = true, tasksOn = true, groceriesOn = true)
        ids.set(maxOf(ids.get(), maxId()))
        val res = context.resources
        return listOf(
            res.getQuantityString(R.plurals.count_notes, b.notes.size, b.notes.size),
            res.getQuantityString(R.plurals.count_tasks, b.tasks.size, b.tasks.size),
            res.getQuantityString(R.plurals.count_stores, b.stores.size, b.stores.size),
            res.getQuantityString(R.plurals.count_items, b.groceries.size, b.groceries.size),
        ).joinToString(", ")
    }

    /** First launch: only a welcome note. Stores are all created by the user. */
    private fun seed() {
        notes += Note(
            1, context.getString(R.string.welcome_title), context.getString(R.string.welcome_body),
            accent = Accent.Purple, favorite = true,
        )
    }
    // endregion

    // region Notes
    fun note(id: Long): Note? = notes.firstOrNull { it.id == id }

    fun newNote(): Long {
        val id = nextId()
        notes.add(0, Note(id, "", "", accent = settings.defaultNoteAccent))
        return id
    }

    fun updateNote(id: Long, transform: (Note) -> Note) {
        val i = notes.indexOfFirst { it.id == id }
        if (i >= 0) notes[i] = transform(notes[i]).copy(updatedAt = System.currentTimeMillis())
    }

    /** A note's location reminder: not an edit, its place in the list stays. */
    fun setNotePlace(id: Long, place: PlaceReminder?) {
        val i = notes.indexOfFirst { it.id == id }
        if (i >= 0) notes[i] = notes[i].copy(place = place)
    }

    /** Moves a note to the trash (blank notes are simply dropped, or when [toTrash] is false). */
    fun deleteNote(id: Long, toTrash: Boolean = true): Note? {
        val n = note(id) ?: return null
        notes.remove(n)
        if (toTrash && !n.isBlank) trashedNotes.add(0, TrashedNote(n, System.currentTimeMillis()))
        return n
    }

    /** Undo or restore from the trash. */
    fun restoreNote(note: Note) {
        trashedNotes.removeAll { it.note.id == note.id }
        if (note(note.id) == null) notes.add(note)
    }
    // endregion

    // region Tasks
    // Cached: recomputed only when a task changes, not on every read.
    val activeTasks: List<TaskItem> by derivedStateOf { tasks.filterNot { it.done }.sortedBy { it.order } }
    val completedTasks: List<TaskItem> by derivedStateOf { tasks.filter { it.done }.sortedByDescending { it.completedAt } }

    /** Label names in the user's order (notes and tasks share them). */
    val allTags: List<String> by derivedStateOf { labels.map { it.name } }

    /**
     * The tasks to do in the order the Tasks screen shows them: by label in the user's label
     * order, the unlabeled ones under them or above (a setting). The notification and the widget list them the same way.
     */
    val shownTasks: List<TaskItem> by derivedStateOf { groupByFirstTag(activeTasks, allTags, untaggedLast = settings.unlabeledTasksLast) { it.tags }.flatMap { it.second } }

    /** [shownTasks] without those left out of the notification: by label, or for having none. */
    val notificationTasks: List<TaskItem> by derivedStateOf {
        val hidden = labels.filter { it.hideInNotification }.map { it.key }.toSet()
        val unlabeled = settings.unlabeledInNotification
        if (hidden.isEmpty() && unlabeled) shownTasks
        else shownTasks.filter { t -> if (t.tags.isEmpty()) unlabeled else t.tags.none { it.lowercase() in hidden } }
    }

    /** A task typed in one line ("Call Paul tomorrow 6pm"): the date it holds becomes its reminder. */
    fun addTypedTask(typed: String, dayFirst: Boolean) {
        val parsed = QuickDate.parse(typed, LocalDateTime.now(), dayFirst)
        if (parsed.at != null && parsed.text.isNotBlank()) addTask(parsed.text, "", settings.defaultTaskAccent, parsed.at)
        else addTask(typed, "", settings.defaultTaskAccent, null)
    }

    fun addTask(text: String, detail: String, accent: Accent, reminder: LocalDateTime?, tags: List<String> = emptyList(), repeat: Repeat? = null, place: PlaceReminder? = null) {
        // On top of its group: right where it was just typed.
        val order = (tasks.minOfOrNull { it.order } ?: 0) - 1
        tasks.add(TaskItem(nextId(), text.trim(), detail.trim(), accent, reminder = reminder, order = order, tags = tags, repeat = repeat?.takeIf { reminder != null }, place = place))
    }

    /**
     * Completing keeps `order`, so un-completing puts the task back where it was. A repeating
     * task isn't completed: it moves on to its next date.
     */
    fun toggleTask(id: Long) {
        val i = tasks.indexOfFirst { it.id == id }
        if (i < 0) return
        val t = tasks[i]
        tasks[i] = if (t.done) t.copy(done = false, completedAt = null) else complete(t)
    }

    /** Marks a task done (from a notification or a widget); a task already done stays as it is. */
    fun completeTask(id: Long) = updateTask(id) { if (it.done) it else complete(it) }

    private fun complete(t: TaskItem): TaskItem = t.advanced() ?: t.copy(done = true, completedAt = System.currentTimeMillis())

    fun updateTask(id: Long, transform: (TaskItem) -> TaskItem) {
        val i = tasks.indexOfFirst { it.id == id }
        if (i >= 0) tasks[i] = transform(tasks[i])
    }

    /**
     * Drag to reorder: moves [fromKey] to [toKey]'s place among the tasks to do.
     * The same set of order values is reused, so completed tasks keep their slot.
     */
    fun moveTask(fromKey: Any, toKey: Any) {
        val list = activeTasks.toMutableList()
        val from = list.indexOfFirst { it.id == fromKey }
        val to = list.indexOfFirst { it.id == toKey }
        if (from < 0 || to < 0) return
        val orders = list.map { it.order }.sorted()
        list.add(to, list.removeAt(from))
        list.forEachIndexed { i, t -> if (t.order != orders[i]) updateTask(t.id) { it.copy(order = orders[i]) } }
    }

    fun deleteTask(id: Long): List<TaskItem> = trash(tasks.filter { it.id == id })

    fun clearCompletedTasks(): List<TaskItem> = trash(tasks.filter { it.done })

    private fun trash(removed: List<TaskItem>): List<TaskItem> {
        tasks.removeAll(removed)
        val now = System.currentTimeMillis()
        trashedTasks.addAll(0, removed.map { TrashedTask(it, now) })
        return removed
    }

    /** Undo or restore from the trash: tasks come back with their order intact. */
    fun restoreTasks(items: List<TaskItem>) {
        val ids = items.map { it.id }.toSet()
        trashedTasks.removeAll { it.task.id in ids }
        tasks.addAll(items.filter { t -> tasks.none { it.id == t.id } })
    }
    // endregion

    // region Labels

    /** The labels of an item, in the user's label order. */
    fun labelsOf(tags: List<String>): List<Label> = orderTags(tags, allTags).map(::label)

    /** The label for [name] (case-insensitive); a plain one if it has no entry yet. */
    fun label(name: String): Label = labels.firstOrNull { it.key == name.lowercase() } ?: Label(name)

    /**
     * Creates or edits a label. Renaming it ([previous] = old name) renames it on
     * every note and task that has it.
     */
    fun saveLabel(label: Label, previous: String? = null) {
        val clean = label.copy(name = label.name.trim())
        if (clean.name.isEmpty()) return
        val oldKey = (previous ?: clean.name).lowercase()
        val i = labels.indexOfFirst { it.key == oldKey }
        if (i >= 0) labels[i] = clean else labels.add(clean)
        if (previous != null && previous.lowercase() != clean.key) {
            fun rename(tags: List<String>) = tags.map { if (it.lowercase() == oldKey) clean.name else it }.distinctBy { it.lowercase() }
            notes.replaceAll { n -> if (n.tags.any { it.lowercase() == oldKey }) n.copy(tags = rename(n.tags)) else n }
            tasks.replaceAll { t -> if (t.tags.any { it.lowercase() == oldKey }) t.copy(tags = rename(t.tags)) else t }
        }
    }

    /** How many notes and tasks carry the label. */
    fun labelUses(name: String): Int {
        val key = name.lowercase()
        return notes.count { n -> n.tags.any { it.lowercase() == key } } + tasks.count { t -> t.tags.any { it.lowercase() == key } }
    }

    /** Removes a label everywhere. */
    fun deleteLabel(name: String) {
        val key = name.lowercase()
        labels.removeAll { it.key == key }
        notes.replaceAll { n -> if (n.tags.any { it.lowercase() == key }) n.copy(tags = n.tags.filterNot { it.lowercase() == key }) else n }
        tasks.replaceAll { t -> if (t.tags.any { it.lowercase() == key }) t.copy(tags = t.tags.filterNot { it.lowercase() == key }) else t }
    }

    /** Labels typed before the registry existed get an entry (no color, no emoji). */
    private fun registerMissingLabels() {
        val known = labels.map { it.key }.toMutableSet()
        (notes.flatMap { it.tags } + tasks.flatMap { it.tags }).forEach { name ->
            if (known.add(name.lowercase())) labels.add(Label(name))
        }
    }
    // endregion

    // region Trash
    val trashCount: Int get() = trashedNotes.size + trashedTasks.size

    fun deleteNoteForever(id: Long) { trashedNotes.removeAll { it.note.id == id } }

    fun deleteTaskForever(id: Long) { trashedTasks.removeAll { it.task.id == id } }

    /** How many trashed items a trash duration of [days] would delete right away. */
    fun purgedBy(days: Int): Int {
        val limit = System.currentTimeMillis() - days * 86_400_000L
        return trashedNotes.count { it.deletedAt <= limit } + trashedTasks.count { it.deletedAt <= limit }
    }

    /** Drops what has been in the trash longer than the chosen retention. */
    fun purgeTrash() {
        val limit = System.currentTimeMillis() - settings.trashDays * 86_400_000L
        trashedNotes.removeAll { it.deletedAt <= limit }
        trashedTasks.removeAll { it.deletedAt <= limit }
    }

    fun emptyTrash() {
        trashedNotes.clear()
        trashedTasks.clear()
    }
    // endregion

    // region Groceries
    fun store(id: Long): Store? = stores.firstOrNull { it.id == id }

    // Grouped once per change, not filtered again by every tab, list and widget that reads it.
    private val groceriesByStore: Map<Long, List<GroceryItem>> by derivedStateOf { groceries.groupBy { it.storeId } }

    /** The items of a store (to buy and in the cart), in the order they were added. */
    fun groceriesOf(storeId: Long): List<GroceryItem> = groceriesByStore[storeId].orEmpty()

    fun addStore(name: String): Long {
        val id = nextId()
        stores.add(Store(id, name.trim().ifEmpty { context.getString(R.string.new_store) }, Accent.presets.drop(1).random()))
        return id
    }

    fun updateStore(id: Long, transform: (Store) -> Store) {
        val i = stores.indexOfFirst { it.id == id }
        if (i >= 0) stores[i] = transform(stores[i])
    }

    fun deleteStore(id: Long) {
        stores.removeAll { it.id == id }
        groceries.removeAll { it.storeId == id }
    }

    fun moveLabel(fromKey: Any, toKey: Any) {
        val from = labels.indexOfFirst { it.key == fromKey }
        val to = labels.indexOfFirst { it.key == toKey }
        if (from >= 0 && to >= 0) labels.add(to, labels.removeAt(from))
    }

    fun moveStore(fromKey: Any, toKey: Any) {
        val from = stores.indexOfFirst { it.id == fromKey }
        val to = stores.indexOfFirst { it.id == toKey }
        if (from >= 0 && to >= 0) stores.add(to, stores.removeAt(from))
    }

    fun addAisle(storeId: Long, name: String) {
        if (name.isBlank()) return
        updateStore(storeId) {
            val used = it.aisles.map { a -> a.accent }.toSet()
            val accent = Accent.presets.drop(1).firstOrNull { a -> a !in used } ?: Accent.presets.drop(1).random()
            it.copy(aisles = it.aisles + Aisle(nextId(), name.trim(), accent), aislesEnabled = true)
        }
    }

    fun renameAisle(storeId: Long, aisleId: Long, name: String) {
        updateStore(storeId) { s -> s.copy(aisles = s.aisles.map { if (it.id == aisleId) it.copy(name = name.trim()) else it }) }
    }

    fun setAisleAccent(storeId: Long, aisleId: Long, accent: Accent) {
        updateStore(storeId) { s -> s.copy(aisles = s.aisles.map { if (it.id == aisleId) it.copy(accent = accent) else it }) }
    }

    fun deleteAisle(storeId: Long, aisleId: Long) {
        updateStore(storeId) { s -> s.copy(aisles = s.aisles.filterNot { it.id == aisleId }) }
        groceries.replaceAll { if (it.aisleId == aisleId) it.copy(aisleId = null) else it }
    }

    fun moveAisle(storeId: Long, fromKey: Any, toKey: Any) {
        updateStore(storeId) { s ->
            val list = s.aisles.toMutableList()
            val from = list.indexOfFirst { it.id == fromKey }
            val to = list.indexOfFirst { it.id == toKey }
            if (from >= 0 && to >= 0) list.add(to, list.removeAt(from))
            s.copy(aisles = list)
        }
    }

    /** Every name ever typed, remembering its aisle per store, for autocomplete. */
    fun suggestions(storeId: Long, query: String): List<GroceryItem> {
        if (query.isBlank()) return emptyList()
        val q = query.trim().lowercase()
        return groceries
            .filter { it.storeId == storeId && it.name.lowercase().startsWith(q) && it.name.lowercase() != q }
            .distinctBy { it.name.lowercase() }
            .take(4)
    }

    /**
     * A quantity typed with the name ("2 kg pommes") is taken out of it. An item already on
     * the list (not in the cart) gets the quantities added up instead of a second line.
     */
    fun addGrocery(storeId: Long, name: String, quantity: String, aisleId: Long?) {
        val typed = Quantity.parse(name)
        val n = typed.name
        val q = quantity.trim().ifEmpty { typed.quantity }
        if (n.isEmpty()) return
        val i = groceries.indexOfFirst { it.storeId == storeId && !it.checked && it.name.trim().equals(n, ignoreCase = true) }
        if (i >= 0) Quantity.merge(groceries[i].quantity, q)?.let { groceries[i] = groceries[i].copy(quantity = it); return }
        groceries.add(GroceryItem(nextId(), storeId, n, q, aisleId))
    }

    fun toggleGrocery(id: Long) {
        val item = grocery(id) ?: return
        setGroceryChecked(id, !item.checked)
    }

    /**
     * Puts an item in the cart or takes it out. With "Check off everywhere" on, the
     * items with the same name in the other stores follow.
     */
    fun setGroceryChecked(id: Long, checked: Boolean) {
        val item = grocery(id) ?: return
        val name = item.name.trim().lowercase()
        val now = System.currentTimeMillis()
        for (i in groceries.indices) {
            val g = groceries[i]
            val same = g.id == id || (settings.cartEverywhere && g.name.trim().lowercase() == name)
            if (same && g.checked != checked) groceries[i] = g.copy(checked = checked, checkedAt = if (checked) now else 0)
        }
    }

    fun grocery(id: Long): GroceryItem? = groceries.firstOrNull { it.id == id }

    fun updateGrocery(id: Long, transform: (GroceryItem) -> GroceryItem) {
        val i = groceries.indexOfFirst { it.id == id }
        if (i >= 0) groceries[i] = transform(groceries[i])
    }

    fun deleteGrocery(id: Long) {
        groceries.removeAll { it.id == id }
    }

    /** Removes the items in the cart of a store; returns them (for Undo). */
    fun clearChecked(storeId: Long): List<GroceryItem> {
        val removed = groceries.filter { it.storeId == storeId && it.checked }
        groceries.removeAll { it.storeId == storeId && it.checked }
        return removed
    }

    fun restoreGroceries(items: List<GroceryItem>) {
        groceries.addAll(items.filter { item -> groceries.none { it.id == item.id } })
    }
    // endregion

    // region Places
    fun savePlace(place: SavedPlace): Long {
        val id = if (place.id == 0L) nextId() else place.id
        val saved = place.copy(id = id, name = place.name.trim())
        val i = places.indexOfFirst { it.id == id }
        if (i >= 0) places[i] = saved else places += saved
        // Reminders picked from this place follow it.
        fun PlaceReminder?.follow() = this?.takeIf { it.placeId == id }?.following(saved) ?: this
        tasks.forEachIndexed { j, t -> t.place.follow().let { if (it != t.place) tasks[j] = t.copy(place = it) } }
        notes.forEachIndexed { j, n -> n.place.follow().let { if (it != n.place) notes[j] = n.copy(place = it) } }
        stores.forEachIndexed { j, st -> st.place.follow().let { if (it != st.place) stores[j] = st.copy(place = it) } }
        return id
    }

    /** How many notes, tasks and stores have a reminder picked from this saved place. */
    fun placeUses(id: Long): Int =
        notes.count { it.place?.placeId == id } + tasks.count { it.place?.placeId == id } + stores.count { it.place?.placeId == id }

    /**
     * With [removeReminders], the reminders picked from it go too. Otherwise they keep their own
     * copy of the point: they still ring, only the link goes.
     */
    fun deletePlace(id: Long, removeReminders: Boolean = false) {
        places.removeAll { it.id == id }
        fun PlaceReminder?.unlink(): PlaceReminder? = when {
            this?.placeId != id -> this
            removeReminders -> null
            else -> copy(placeId = null)
        }
        tasks.forEachIndexed { j, t -> t.place.unlink().let { if (it != t.place) tasks[j] = t.copy(place = it) } }
        notes.forEachIndexed { j, n -> n.place.unlink().let { if (it != n.place) notes[j] = n.copy(place = it) } }
        stores.forEachIndexed { j, st -> st.place.unlink().let { if (it != st.place) stores[j] = st.copy(place = it) } }
    }

    /** Every place a reminder watches now. */
    fun watchedPlaces(): List<WatchedPlace> = watchedPlaces(settings, notes.toList(), tasks.toList(), stores.toList())
    // endregion

    companion object {
        /** Stops of the trash duration slider, in days. */
        val TRASH_CHOICES = listOf(1, 3, 7, 14, 30, 60, 90, 180, 365)

        private const val NOTE = "note"
        private const val TASK = "task"
        private const val STORE = "store"
        private const val GROCERY = "grocery"
        const val KIND_NOTE = NOTE
        const val KIND_TASK = TASK
        const val KIND_STORE = STORE
        const val KIND_GROCERY = GROCERY
        const val KIND_SETTINGS = "settings"
        private const val TRASH_NOTE = "trash_note"
        private const val TRASH_TASK = "trash_task"
        private const val LABEL = "label"
        private const val PLACE = "place"
    }
}
