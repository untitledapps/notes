package app.untitlednotes.widget

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import kotlinx.coroutines.flow.first

/**
 * The settings of one widget, changed in WidgetConfigActivity.
 * Stored per widget in "appWidget-<id>", the file and keys the app's earlier (Glance) widgets
 * used, so widgets already on the home screen keep their settings.
 */
internal data class WidgetSettings(
    /** What it shows: "tasks", "groceries" or "note"; null = what its (older) widget kind showed. */
    val content: String? = null,
    /** "system", "light" or "dark". */
    val theme: String = "system",
    /** Background opacity, 0.3 … 1. */
    val opacity: Float = 1f,
    /** "small", "normal" or "large". */
    val textSize: String = "normal",
    val showHeader: Boolean = true,
    /** Background in the app / store / note color; null = the widget's default (only the note's is on). */
    val tinted: Boolean? = null,
    /** Note: the tint is the note's color ("note") or the app's ("app"). */
    val tintColor: String = "note",
    /** Tasks: show task notes when the widget is large. */
    val showNotes: Boolean = true,
    /** Tasks: a task's labels at the end of its line. */
    val showLabels: Boolean = true,
    /** Note: which note (null = first favorite, else first note). */
    val noteId: Long? = null,
)

internal object WidgetSettingsStore {
    private val Content = stringPreferencesKey("content")
    private val Theme = stringPreferencesKey("theme")
    private val Opacity = floatPreferencesKey("opacity")
    /** Older on/off setting, read as an opacity of 0.78. */
    private val Translucent = booleanPreferencesKey("translucent")
    private val TextSize = stringPreferencesKey("text_size")
    private val ShowHeader = booleanPreferencesKey("show_header")
    private val Tinted = booleanPreferencesKey("tinted")
    private val TintColor = stringPreferencesKey("tint_color")
    private val ShowNotes = booleanPreferencesKey("show_notes")
    private val ShowLabels = booleanPreferencesKey("show_labels")
    /** Older: the store a Groceries widget showed (all stores are listed now). */
    private val StoreId = longPreferencesKey("store_id")
    private val NoteId = longPreferencesKey("note_id")

    /** One DataStore per file and process (DataStore refuses two on the same file). */
    private val stores = HashMap<Int, DataStore<Preferences>>()

    private fun file(context: Context, id: Int) = context.applicationContext.preferencesDataStoreFile("appWidget-$id")

    private fun store(context: Context, id: Int): DataStore<Preferences> = synchronized(stores) {
        stores.getOrPut(id) { PreferenceDataStoreFactory.create(ReplaceFileCorruptionHandler { emptyPreferences() }) { file(context, id) } }
    }

    suspend fun load(context: Context, id: Int): WidgetSettings {
        val p = store(context, id).data.first()
        return WidgetSettings(
            content = p[Content],
            theme = p[Theme] ?: "system",
            opacity = (p[Opacity] ?: if (p[Translucent] == true) 0.78f else 1f).coerceIn(0.3f, 1f),
            textSize = p[TextSize] ?: "normal",
            showHeader = p[ShowHeader] ?: true,
            tinted = p[Tinted],
            tintColor = p[TintColor] ?: "note",
            showNotes = p[ShowNotes] ?: true,
            showLabels = p[ShowLabels] ?: true,
            noteId = p[NoteId],
        )
    }

    suspend fun save(context: Context, id: Int, s: WidgetSettings) {
        store(context, id).edit { p ->
            if (s.content != null) p[Content] = s.content else p.remove(Content)
            p[Theme] = s.theme
            p[Opacity] = s.opacity
            p[TextSize] = s.textSize
            p[ShowHeader] = s.showHeader
            p[ShowNotes] = s.showNotes
            p[ShowLabels] = s.showLabels
            if (s.tinted != null) p[Tinted] = s.tinted else p.remove(Tinted)
            p[TintColor] = s.tintColor
            p.remove(StoreId)
            if (s.noteId != null) p[NoteId] = s.noteId else p.remove(NoteId)
            p.remove(Translucent)
        }
    }

    /**
     * The widgets were removed from the home screen: forget their settings. A DataStore already
     * made stays, emptied: a redraw on its way may still read it.
     */
    suspend fun delete(context: Context, ids: List<Int>) = ids.forEach { id ->
        synchronized(stores) { stores[id] }?.edit { it.clear() }
        file(context, id).delete()
    }
}
