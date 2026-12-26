package app.untitlednotes.widget

import app.untitlednotes.system.signed

import app.untitlednotes.ui.theme.look

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import app.untitlednotes.data.stepsCount
import app.untitlednotes.data.isLate
import app.untitlednotes.data.ReminderFormat
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import androidx.core.widget.RemoteViewsCompat
import android.content.res.Resources
import android.content.res.Configuration
import android.os.Build
import android.text.SpannableString
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.StringRes
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri
import androidx.core.os.BundleCompat
import app.untitlednotes.MainActivity
import app.untitlednotes.R
import app.untitlednotes.app
import app.untitlednotes.data.AppSettings
import app.untitlednotes.data.AppStore
import app.untitlednotes.data.GroceryItem
import app.untitlednotes.data.Note
import app.untitlednotes.data.Store
import app.untitlednotes.data.TaskItem
import app.untitlednotes.markdown.Markdown
import app.untitlednotes.markdown.NoteLine
import app.untitlednotes.system.Notifications
import io.github.untitledapps.kit.theme.Accent
import io.github.untitledapps.kit.theme.AccentColors
import io.github.untitledapps.kit.theme.appColorScheme
import io.github.untitledapps.kit.theme.colorsFor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import io.github.untitledapps.kit.theme.swatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import android.view.Gravity

/*
 * The home screen widget, as plain Android RemoteViews: Tasks, Groceries (every store, one under
 * the other) or one Note, chosen in its settings. A header (title, count, +, progress) over the
 * list, which scrolls; too short for a list, only the header.
 *
 * Taps that change something (check a task) are broadcasts to WidgetActions, never activities:
 * the launcher animates an activity start from a widget like an app opening.
 * Colors are the app's own (Settings › Look), for the day and the night.
 */

internal enum class WidgetType(val key: String, @StringRes val title: Int, val tab: Int) {
    Tasks("tasks", R.string.tab_tasks, 1), Groceries("groceries", R.string.tab_groceries, 2), Note("note", R.string.widget_notes, 0);

    fun isOn(store: AppStore) = when (this) {
        Tasks -> store.settings.tasksOn
        Groceries -> store.settings.groceriesOn
        Note -> store.settings.notesOn
    }

    companion object {
        /** The widget, then the older kinds (hidden from the picker; placed ones keep working). */
        val receivers: List<Class<out AppWidgetProvider>> = listOf(
            UntitledWidgetReceiver::class.java,
            TasksWidgetReceiver::class.java, TasksPillWidgetReceiver::class.java,
            GroceriesWidgetReceiver::class.java, GroceriesPillWidgetReceiver::class.java,
            NotesWidgetReceiver::class.java, NotesPillWidgetReceiver::class.java,
        )

        fun ofKey(key: String?): WidgetType? = entries.firstOrNull { it.key == key }

        /** What a widget shows: its setting, else what its older kind showed, else Tasks. */
        fun of(context: Context, widgetId: Int, settings: WidgetSettings): WidgetType {
            ofKey(settings.content)?.let { return it }
            val provider = AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetId)?.provider?.className.orEmpty()
            return when {
                provider.contains("Groceries") -> Groceries
                provider.contains("Notes") -> Note
                else -> Tasks
            }
        }

        /** Every widget of the app on the home screens. */
        fun allIds(context: Context): List<Int> {
            val manager = AppWidgetManager.getInstance(context)
            return receivers.flatMap { manager.getAppWidgetIds(ComponentName(context, it)).toList() }
        }
    }
}

// region Opening the app

/*
 * Every "open" intent gets its own data URI: Android identifies a PendingIntent by its intent
 * without the extras, so without it all widgets would share one and open the same place.
 */
private fun open(context: Context, path: String) = Intent(context, MainActivity::class.java).signed(context)
    .setData("untitled://$path".toUri())
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

internal fun tabIntent(context: Context, tab: Int): Intent = open(context, "open/tab/$tab").putExtra(Notifications.EXTRA_TAB, tab)

internal fun storeIntent(context: Context, storeId: Long): Intent = open(context, "open/store/$storeId").putExtra(Notifications.EXTRA_STORE, storeId)

internal fun noteIntent(context: Context, noteId: Long): Intent = open(context, "open/note/$noteId").putExtra(Notifications.EXTRA_NOTE, noteId)

/** "+": the app opens on [tab], its add form ready. */
private fun addIntent(context: Context, tab: Int): Intent =
    open(context, "add/$tab").putExtra(Notifications.EXTRA_TAB, tab).putExtra(Notifications.EXTRA_ADD, tab)

private fun Intent.activity(context: Context): PendingIntent =
    PendingIntent.getActivity(context, 0, this, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
// endregion

// region What the widgets show

/** What is left to buy in [shop], in aisle order. */
internal fun AppStore.widgetGroceries(shop: Store): List<GroceryItem> {
    val list = groceriesOf(shop.id).filterNot { it.checked }
    if (!shop.usesAisles) return list
    return list.sortedBy { item -> shop.aisles.indexOfFirst { it.id == item.aisleId }.let { if (it < 0) Int.MAX_VALUE else it } }
}

internal fun AppStore.widgetNote(noteId: Long?): Note? =
    notes.firstOrNull { it.id == noteId } ?: notes.firstOrNull { it.favorite } ?: notes.firstOrNull()
// endregion

// region Updating

internal object Widgets {
    /** Goes up when a widget asked for from the app has its content: the settings list it again. */
    var pinned by mutableIntStateOf(0)

    /** Asks the launcher to add a widget showing [type]. */
    fun pin(context: Context, type: WidgetType) {
        runCatching {
            AppWidgetManager.getInstance(context).requestPinAppWidget(
                ComponentName(context, UntitledWidgetReceiver::class.java), null, WidgetActions.pinned(context, type),
            )
        }
    }

    /** One of the app's own widgets: other apps can send its receivers any id. */
    fun owns(context: Context, widgetId: Int): Boolean =
        AppWidgetManager.getInstance(context).getAppWidgetInfo(widgetId)?.provider?.packageName == context.packageName

    /** Redraws every widget showing [type] (its data changed). */
    suspend fun update(context: Context, type: WidgetType) {
        WidgetType.allIds(context).forEach { id ->
            val settings = WidgetSettingsStore.load(context, id)
            if (WidgetType.of(context, id, settings) == type) draw(context, id, type, settings)
        }
    }

    /** Redraws every widget (the app's colors changed). */
    suspend fun updateAll(context: Context) = WidgetType.allIds(context).forEach { update(context, it) }

    suspend fun update(context: Context, widgetId: Int) {
        val settings = WidgetSettingsStore.load(context, widgetId)
        draw(context, widgetId, WidgetType.of(context, widgetId, settings), settings)
    }

    private suspend fun draw(context: Context, widgetId: Int, type: WidgetType, settings: WidgetSettings) {
        val manager = AppWidgetManager.getInstance(context)
        withContext(Dispatchers.Main) {
            val store = context.app.store
            val sizes = sizes(manager.getAppWidgetOptions(widgetId))
            drawing = widgetId
            // One layout per size exists from Android 12: before, the launcher's own size.
            val views = if (sizes.size == 1 || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) render(context, type, settings, store, sizes[0])
            else RemoteViews(sizes.associateWith { render(context, type, settings, store, it) })
            runCatching { manager.updateAppWidget(widgetId, views) }
        }
    }

    /** The sizes the launcher may show the widget at (portrait and landscape), in dp. */
    private fun sizes(options: Bundle): List<SizeF> {
        val sizes = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) null else BundleCompat.getParcelableArrayList(options, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
        if (!sizes.isNullOrEmpty()) return sizes.distinct().take(16)
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 180)
        return listOf(SizeF(width.toFloat(), height.toFloat()))
    }
}

open class UntitledWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        inBackground(context) { ids.filter { Widgets.owns(context, it) }.forEach { Widgets.update(context, it) } }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        inBackground(context) { if (Widgets.owns(context, id)) Widgets.update(context, id) }

    // The receiver is exported (the launcher needs it): a widget still on the home screen keeps
    // its settings even if another app sends a fake "deleted" broadcast.
    override fun onDeleted(context: Context, ids: IntArray) {
        val manager = AppWidgetManager.getInstance(context)
        inBackground(context) { WidgetSettingsStore.delete(context, ids.filter { manager.getAppWidgetInfo(it) == null }) }
    }

    private fun inBackground(context: Context, block: suspend () -> Unit) {
        val pending = goAsync()
        context.app.store.scope.launch {
            try { block() } finally { pending.finish() }
        }
    }
}

/** The widget. */
class UntitledWidgetReceiver : UntitledWidget()

// Older kinds, kept so the widgets already placed keep working.
class TasksWidgetReceiver : UntitledWidget()
class TasksPillWidgetReceiver : UntitledWidget()
class GroceriesWidgetReceiver : UntitledWidget()
class GroceriesPillWidgetReceiver : UntitledWidget()
class NotesWidgetReceiver : UntitledWidget()
class NotesPillWidgetReceiver : UntitledWidget()
// endregion

// region Style

/** A color for the day and for the night (the same twice with a fixed light or dark theme). */
internal class DayNight(val day: Int, val night: Int)

/** The background: the plain surface, the app's color, or a store / note color. */
private sealed interface Tint {
    data object None : Tint
    data object App : Tint
    data class Of(val accent: Accent) : Tint
}

/**
 * The app's day and night color schemes, built once for a burst of redraws: each widget is
 * drawn at several sizes, and a change redraws them all. Kept two seconds, so a new wallpaper
 * or look is picked up on the next change.
 */
private object Schemes {
    private var key: AppSettings? = null
    private var at = 0L
    private var cached: Pair<ColorScheme, ColorScheme>? = null

    @Synchronized
    fun of(context: Context, app: AppSettings): Pair<ColorScheme, ColorScheme> {
        val now = System.currentTimeMillis()
        cached?.let { if (key == app && now - at < 2_000) return it }
        return (appColorScheme(context, app.look(), dark = false) to appColorScheme(context, app.look(), dark = true)).also {
            key = app; at = now; cached = it
        }
    }
}

private class Style(context: Context, app: AppSettings, private val settings: WidgetSettings, private val tint: Tint) {
    private val schemes = Schemes.of(context, app)
    private val light = schemes.first
    private val dark = schemes.second
    private val accentLight: AccentColors? = (tint as? Tint.Of)?.accent?.colorsFor(dark = false)
    private val accentDark: AccentColors? = (tint as? Tint.Of)?.accent?.colorsFor(dark = true)
    private val scale = when (settings.textSize) { "small" -> 0.88f; "large" -> 1.15f; else -> 1f }

    val opacity = (settings.opacity * 255).roundToInt()
    val showHeader = settings.showHeader
    fun sp(value: Float) = value * scale

    private fun pick(
        none: (ColorScheme) -> Color,
        app: (ColorScheme) -> Color = none,
        accent: (AccentColors, ColorScheme) -> Color = { _, c -> none(c) },
    ): DayNight {
        fun one(scheme: ColorScheme, colors: AccentColors?) = when (tint) {
            Tint.None -> none(scheme)
            Tint.App -> app(scheme)
            is Tint.Of -> accent(colors!!, scheme)
        }.toArgb()
        val day = one(light, accentLight)
        val night = one(dark, accentDark)
        return when (settings.theme) {
            "light" -> DayNight(day, day)
            "dark" -> DayNight(night, night)
            else -> DayNight(day, night)
        }
    }

    val background = pick({ it.surfaceContainer }, { it.primaryContainer }, { a, _ -> a.container })
    val text = pick({ it.onSurface }, { it.onPrimaryContainer }, { a, _ -> a.onContainer })
    val strong = pick({ it.primary }, { it.primary }, { a, _ -> a.strong })
    val muted = pick({ it.onSurfaceVariant }, { it.onPrimaryContainer.copy(alpha = 0.72f) }, { a, _ -> a.onContainer.copy(alpha = 0.72f) })
    // Tonal colors are made opaque over the background: a translucent color filter shows white.
    /** Empty part of the progress bar. */
    val track = pick(
        { it.surfaceContainerHighest },
        { it.onPrimaryContainer.copy(alpha = 0.14f).compositeOver(it.primaryContainer) },
        { a, _ -> a.onContainer.copy(alpha = 0.14f).compositeOver(a.container) },
    )
    /** The count's pill. */
    val pill = pick(
        { it.secondaryContainer },
        { it.onPrimaryContainer.copy(alpha = 0.14f).compositeOver(it.primaryContainer) },
        { a, _ -> a.onContainer.copy(alpha = 0.14f).compositeOver(a.container) },
    )
    /** A late task's reminder line. */
    val error = pick({ it.error })
    val onPill = pick({ it.onSecondaryContainer }, { it.onPrimaryContainer }, { a, _ -> a.onContainer })
    /** The + button. */
    val button = pick({ it.primary }, { it.primary }, { a, _ -> a.strong })
    val onButton = pick({ it.onPrimary }, { it.onPrimary }, { a, _ -> a.container })
}

private fun Accent.fixed(): DayNight = swatch().toArgb().let { DayNight(it, it) }

/** An accent color for the day and the night (a label's pill). */
private fun Accent.pair(pick: (AccentColors) -> Color) = DayNight(pick(colorsFor(dark = false)!!).toArgb(), pick(colorsFor(dark = true)!!).toArgb())

/** A label at the end of a line, in its pill. */
private class LabelPill(val text: String, val background: DayNight, val content: DayNight)

/** The widget being drawn (draw() runs one widget at a time, on the main thread). */
private var drawing = AppWidgetManager.INVALID_APPWIDGET_ID

/** Before Android 12 a widget can't switch colors with the system theme: the current one's. */
private val nightNow: Boolean
    get() = Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

private fun RemoteViews.color(view: Int, method: String, colors: DayNight) =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setColorInt(view, method, colors.day, colors.night)
    else setInt(view, method, if (nightNow) colors.night else colors.day)

/** A tint list (progress bar, check box): Android 12+ only; before, the view keeps its own colors. */
private fun RemoteViews.tint(view: Int, method: String, colors: DayNight) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        setColorStateList(view, method, ColorStateList.valueOf(colors.day), ColorStateList.valueOf(colors.night))
    }
}

private fun RemoteViews.show(view: Int, visible: Boolean = true) = setViewVisibility(view, if (visible) View.VISIBLE else View.GONE)

private fun RemoteViews.text(view: Int, text: CharSequence, size: Float, colors: DayNight) {
    show(view)
    setTextViewText(view, text)
    setTextViewTextSize(view, TypedValue.COMPLEX_UNIT_SP, size)
    color(view, "setTextColor", colors)
}
// endregion

// region Rendering

/** Two cells wide (or about): the title keeps its room, task labels are left out. */
private fun isNarrow(size: SizeF) = size.width < 260f

/** Shorter than this (one row of the home screen), the widget shows its header only. */
private fun isCompact(size: SizeF) = size.height < 110f

private fun render(context: Context, type: WidgetType, settings: WidgetSettings, store: AppStore, size: SizeF): RemoteViews {
    if (!type.isOn(store)) {
        val s = Style(context, store.settings, settings, Tint.None)
        return frame(
            context, s, tabIntent(context, type.tab).activity(context), Header(context.getString(type.title)), emptyList(),
            context.getString(R.string.widget_module_off, context.getString(type.title)), size,
        )
    }
    return when (type) {
        WidgetType.Tasks -> tasks(context, settings, store, size)
        WidgetType.Groceries -> groceries(context, settings, store, size)
        WidgetType.Note -> note(context, settings, store, size)
    }
}

private fun tasks(context: Context, settings: WidgetSettings, store: AppStore, size: SizeF): RemoteViews {
    val s = Style(context, store.settings, settings, if (settings.tinted == true) Tint.App else Tint.None)
    val tasks = store.shownTasks
    val done = store.completedTasks.size
    val details = settings.showNotes && size.height >= 200f
    val openRow = WidgetActions.fillIn(WidgetActions.OPEN_TAB, WidgetType.Tasks.tab.toLong())
    return frame(
        context, s, tabIntent(context, WidgetType.Tasks.tab).activity(context),
        Header(
            context.getString(R.string.tab_tasks),
            count = if (tasks.isEmpty()) null else context.resources.getQuantityString(R.plurals.widget_left, tasks.size, tasks.size),
            shortCount = tasks.size.takeIf { it > 0 }?.toString(),
            progress = (tasks.size + done).takeIf { it > 0 }?.let { done.toFloat() / it },
            add = addIntent(context, WidgetType.Tasks.tab).activity(context),
        ),
        tasks.map { it.id to taskRow(context, s, store, it, details, settings.showLabels, isNarrow(size), openRow) },
        empty = if (done > 0) context.getString(R.string.all_done) else context.getString(R.string.nothing_to_do),
        size = size,
    )
}

/**
 * A task: its check in the task's color, its labels at the end (the first one, "+2" for more).
 * In a [narrow] widget the task's text keeps the room: no label, a smaller text.
 */
private fun taskRow(context: Context, s: Style, store: AppStore, t: TaskItem, details: Boolean, showLabels: Boolean, narrow: Boolean, open: Intent): RemoteViews {
    val labels = store.labelsOf(t.tags)
    val first = labels.firstOrNull()
    val late = t.isLate()
    return row(
        context, s, t.text, open,
        size = if (narrow) 13.5f else 15f,
        // Late: its reminder line in red, even when the notes aren't shown.
        detail = if (late) context.getString(R.string.overdue, t.reminder!!.format(ReminderFormat)) else if (details) t.detail else null,
        detailColor = if (late) s.error else if (t.accent.isNone) s.muted else t.accent.fixed(),
        check = if (t.accent.isNone) s.strong else t.accent.fixed(),
        onCheck = WidgetActions.fillIn(WidgetActions.CHECK_TASK, t.id),
        // Its steps, "2/5", like in the app: checked there, the widget only counts them.
        trailing = t.steps.takeIf { it.isNotEmpty() }?.let { t.stepsCount() },
        label = first?.takeIf { showLabels && !narrow }?.let { l ->
            val more = if (labels.size > 1) " +${labels.size - 1}" else ""
            val text = listOf(l.emoji, l.name).filter { it.isNotBlank() }.joinToString(" ") + more
            // In its pill, like in the app: the label's container color, or the neutral tone.
            if (l.accent.isNone) LabelPill(text, s.pill, s.onPill)
            else LabelPill(text, l.accent.pair { it.container }, l.accent.pair { it.onContainer })
        },
    )
}

/** Every store with something to buy, one under the other, each under its name. */
private fun groceries(context: Context, settings: WidgetSettings, store: AppStore, size: SizeF): RemoteViews {
    val s = Style(context, store.settings, settings, if (settings.tinted == true) Tint.App else Tint.None)
    val shops = store.stores.map { it to store.widgetGroceries(it) }.filter { it.second.isNotEmpty() }
    val left = shops.sumOf { it.second.size }
    val total = store.groceries.size
    val details = size.height >= 200f
    val rows = ArrayList<Pair<Long, RemoteViews>>()
    for ((shop, items) in shops) {
        val openShop = WidgetActions.fillIn(WidgetActions.OPEN_STORE, shop.id)
        // A store's title row; ids below zero never meet an item's.
        if (store.stores.size > 1) rows += -1L - shop.id to storeRow(context, s, shop, items.size, openShop)
        items.forEach { g ->
            val aisle = if (details) shop.aisles.firstOrNull { it.id == g.aisleId } else null
            val accent = aisle?.accent ?: Accent.None
            rows += g.id to row(
                context, s, g.name, openShop,
                detail = aisle?.name,
                detailColor = if (accent.isNone) s.muted else accent.fixed(),
                check = if (accent.isNone) shop.accent.takeUnless { it.isNone }?.fixed() ?: s.strong else accent.fixed(),
                onCheck = WidgetActions.fillIn(WidgetActions.CHECK_GROCERY, g.id),
                trailing = g.quantity.ifBlank { null },
            )
        }
    }
    return frame(
        context, s, tabIntent(context, WidgetType.Groceries.tab).activity(context),
        Header(
            context.getString(R.string.tab_groceries),
            count = if (left == 0) null else context.resources.getQuantityString(R.plurals.widget_to_buy, left, left),
            shortCount = left.takeIf { it > 0 }?.toString(),
            progress = total.takeIf { it > 0 }?.let { (total - left).toFloat() / it },
            add = if (store.stores.isEmpty()) null else addIntent(context, WidgetType.Groceries.tab).activity(context),
        ),
        rows,
        empty = when {
            store.stores.isEmpty() -> context.getString(R.string.create_store_in_app)
            total > 0 -> context.getString(R.string.everything_in_cart)
            else -> context.getString(R.string.nothing_to_buy)
        },
        size = size,
    )
}

private fun note(context: Context, settings: WidgetSettings, store: AppStore, size: SizeF): RemoteViews {
    val note = store.widgetNote(settings.noteId)
    // Background: plain, the note's own color (like in the app) or the app's.
    val tint = when {
        settings.tinted != true -> Tint.None
        settings.tintColor == "app" -> Tint.App
        else -> note?.accent?.takeUnless { it.isNone }?.let { Tint.Of(it) } ?: Tint.None
    }
    val s = Style(context, store.settings, settings, tint)
    val add = addIntent(context, WidgetType.Note.tab).activity(context)
    if (note == null) {
        return frame(context, s, tabIntent(context, WidgetType.Note.tab).activity(context), Header(context.getString(R.string.tab_notes), add = add), emptyList(), context.getString(R.string.no_notes), size)
    }
    // Empty checklist lines are left out; several blank lines show as one gap.
    // The body as stored (not trimmed): a checkbox's position must match the note's text, or a
    // tap on it would toggle another character.
    // A locked note stays hidden on the home screen: its title only.
    val lines = Markdown.lines(if (note.locked) context.getString(R.string.note_locked_widget) else note.body)
        .filterNot { it is NoteLine.Check && it.text.isBlank() }
    val checks = lines.filterIsInstance<NoteLine.Check>()
    val openRow = WidgetActions.fillIn(WidgetActions.OPEN_NOTE, note.id)
    var lastBlank = true
    val rows = ArrayList<Pair<Long, RemoteViews>>()
    lines.forEachIndexed { i, line ->
        val blank = line is NoteLine.Text && line.text.isBlank()
        if (blank && lastBlank) return@forEachIndexed
        lastBlank = blank
        rows += i.toLong() to noteRow(context, s, note.id, line, openRow)
    }
    if (lastBlank && rows.isNotEmpty()) rows.removeAt(rows.lastIndex) // no gap at the end
    return frame(
        context, s, noteIntent(context, note.id).activity(context),
        Header(
            note.title.ifBlank { context.getString(if (note.locked) R.string.note_locked else R.string.widget_notes) },
            star = note.favorite,
            count = if (checks.isEmpty()) null else "${checks.count { it.checked }}/${checks.size}",
            progress = if (checks.isEmpty()) null else checks.count { it.checked }.toFloat() / checks.size,
            add = add,
        ),
        rows,
        empty = context.getString(R.string.empty_note),
        size = size,
    )
}

private class Header(
    val title: String,
    /** In a tonal pill at the end of the title line. */
    val count: String? = null,
    /** The count in a narrow widget (just the number); else [count]. */
    val shortCount: String? = count,
    val progress: Float? = null,
    /** A color dot before the title. */
    val dot: Int? = null,
    val star: Boolean = false,
    /** "+": opens the app ready to add. */
    val add: PendingIntent? = null,
)

/** The widget: [header] over the [rows], which scroll; [empty] when there are none. */
private fun frame(
    context: Context,
    s: Style,
    open: PendingIntent,
    header: Header,
    rows: List<Pair<Long, RemoteViews>>,
    empty: String,
    size: SizeF,
): RemoteViews = RemoteViews(context.packageName, R.layout.widget_frame).apply {
    val compact = isCompact(size)
    // Narrow (two cells), the title keeps its room: the count is just the number, no +.
    val narrow = isNarrow(size)
    setOnClickPendingIntent(R.id.root, open)
    color(R.id.bg, "setColorFilter", s.background)
    setInt(R.id.bg, "setImageAlpha", s.opacity)

    // The launcher applies an update onto the views it already shows: every part that can be
    // hidden is set each time, or what an earlier update showed (a count, the list) stays.
    // Too short for a list, the header shows anyway.
    val showHeader = s.showHeader || compact
    val count = if (narrow) header.shortCount else header.count
    val add = header.add.takeUnless { narrow }
    show(R.id.header, showHeader)
    show(R.id.header_dot, showHeader && header.dot != null)
    show(R.id.star, showHeader && header.star)
    show(R.id.count_box, showHeader && count != null)
    show(R.id.add, showHeader && add != null)
    show(R.id.bar, showHeader && header.progress != null)
    // One row high, the list would only show a sliver of its first line: the header, centered.
    // Taller, the list takes all the room left under the header.
    show(R.id.body, !compact)
    setInt(R.id.content, "setGravity", if (compact) Gravity.CENTER_VERTICAL else Gravity.TOP)
    if (showHeader) {
        text(R.id.title, header.title, s.sp(17f), s.text)
        if (header.dot != null) setInt(R.id.header_dot, "setColorFilter", header.dot)
        if (header.star) color(R.id.star, "setColorFilter", s.strong)
        if (count != null) {
            text(R.id.count, count, s.sp(12f), s.onPill)
            color(R.id.count_bg, "setColorFilter", s.pill)
        }
        if (add != null) {
            color(R.id.add_bg, "setColorFilter", s.button)
            color(R.id.add_icon, "setColorFilter", s.onButton)
            setOnClickPendingIntent(R.id.add, add)
        }
        if (header.progress != null) {
            setProgressBar(R.id.bar, 1000, (header.progress.coerceIn(0f, 1f) * 1000).roundToInt(), false)
            tint(R.id.bar, "setProgressTintList", s.strong)
            tint(R.id.bar, "setProgressBackgroundTintList", s.track)
        }
    }
    // RemoteViewsCompat: the platform's own list on Android 12+, a small service before.
    val items = RemoteViewsCompat.RemoteCollectionItems.Builder()
        .setHasStableIds(true)
        .setViewTypeCount(2)
        .apply { rows.forEach { (id, row) -> addItem(id, row) } }
        .build()
    RemoteViewsCompat.setRemoteAdapter(context, this, drawing, R.id.list, items)
    setPendingIntentTemplate(R.id.list, WidgetActions.template(context))
    text(R.id.empty_text, empty, s.sp(14f), s.muted)
    color(R.id.empty_icon, "setColorFilter", s.strong)
    setEmptyView(R.id.list, R.id.empty)
}

/** One line of a list (layout widget_list_row): round check, marker, text and detail, trailing. */
private fun row(
    context: Context,
    s: Style,
    text: CharSequence,
    open: Intent,
    size: Float = 15f,
    color: DayNight = s.text,
    maxLines: Int = 1,
    detail: String? = null,
    detailColor: DayNight = s.muted,
    marker: String? = null,
    check: DayNight? = null,
    checked: Boolean = false,
    onCheck: Intent? = null,
    trailing: String? = null,
    trailingColor: DayNight = s.muted,
    label: LabelPill? = null,
): RemoteViews = RemoteViews(context.packageName, R.layout.widget_list_row).apply {
    setOnClickFillInIntent(R.id.row, open)
    // The list reuses its rows: every optional part is set, or what one line showed stays on
    // the line drawn next in its place.
    show(R.id.marker, marker != null)
    show(R.id.check, check != null)
    show(R.id.detail, !detail.isNullOrBlank())
    show(R.id.trailing, trailing != null)
    show(R.id.label_box, label != null)
    if (label != null) {
        text(R.id.label, label.text, s.sp(11f), label.content)
        color(R.id.label_bg, "setColorFilter", label.background)
    }
    text(R.id.text, text, s.sp(size), color)
    setInt(R.id.text, "setMaxLines", maxLines)
    if (marker != null) text(R.id.marker, marker, s.sp(size), s.strong)
    if (check != null) {
        // A real check box: the system animates it the moment it is tapped, then the
        // broadcast changes the data and the list follows.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            setCompoundButtonChecked(R.id.check, checked)
            tint(R.id.check, "setButtonTintList", check)
            if (onCheck != null) setOnCheckedChangeResponse(R.id.check, RemoteViews.RemoteResponse.fromFillInIntent(onCheck))
        } else {
            // Android 8-11: a picture of the check (layout/widget_list_row), tapped like a button.
            setImageViewResource(R.id.check, if (checked) R.drawable.widget_check_on else R.drawable.widget_check_off)
            color(R.id.check, "setColorFilter", check)
            if (onCheck != null) setOnClickFillInIntent(R.id.check, onCheck)
        }
        // Named after its line: the system adds whether it is checked.
        setContentDescription(R.id.check, text)
    }
    if (!detail.isNullOrBlank()) text(R.id.detail, detail, s.sp(12f), detailColor)
    if (trailing != null) text(R.id.trailing, trailing, s.sp(13f), trailingColor)
}

/** Groceries: a store's name and how many items are left there, above them. */
private fun storeRow(context: Context, s: Style, shop: Store, left: Int, open: Intent) =
    RemoteViews(context.packageName, R.layout.widget_store_row).apply {
        setOnClickFillInIntent(R.id.row, open)
        color(R.id.dot, "setColorFilter", shop.accent.takeUnless { it.isNone }?.fixed() ?: s.strong)
        text(R.id.text, shop.name, s.sp(13f), s.strong)
        text(R.id.trailing, "$left", s.sp(12f), s.muted)
    }

private fun spanned(text: String, span: Any) = SpannableString(text).apply { setSpan(span, 0, length, 0) }

/** A line of the note, as in the editor: headings, live checkboxes, bullets, numbers, quotes. */
private fun noteRow(context: Context, s: Style, noteId: Long, line: NoteLine, open: Intent): RemoteViews = when (line) {
    is NoteLine.Heading -> row(context, s, spanned(line.text, TypefaceSpan("sans-serif-medium")), open, size = if (line.level == 1) 16f else 15f, maxLines = 2)
    is NoteLine.Check -> row(
        context, s, if (line.checked) spanned(line.text, StrikethroughSpan()) else line.text, open,
        size = 14f,
        color = if (line.checked) s.muted else s.text,
        maxLines = 2,
        check = s.strong,
        checked = line.checked,
        onCheck = WidgetActions.fillIn(WidgetActions.TOGGLE_NOTE, noteId, line.source),
    )
    is NoteLine.Bullet -> row(context, s, line.text, open, size = 14f, maxLines = 6, marker = "•")
    is NoteLine.Numbered -> row(context, s, line.text, open, size = 14f, maxLines = 6, marker = line.number)
    is NoteLine.Quote -> row(context, s, spanned(line.text, StyleSpan(Typeface.ITALIC)), open, size = 14f, maxLines = 6, marker = "▍")
    is NoteLine.Text -> if (line.text.isBlank()) row(context, s, " ", open, size = 6f)
    else row(context, s, line.text, open, size = 14f, maxLines = 12)
}
// endregion
