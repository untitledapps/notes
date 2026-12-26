package app.untitlednotes

import io.github.untitledapps.kit.sound.Sounds as KitSounds

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import android.app.Application
import android.content.Context
import androidx.compose.runtime.snapshots.Snapshot
import app.untitlednotes.widget.WidgetType
import app.untitlednotes.widget.Widgets
import app.untitlednotes.data.AppStore
import app.untitlednotes.system.Geofences
import app.untitlednotes.system.Notifications
import app.untitlednotes.system.Reminders
import app.untitlednotes.system.Shortcuts
import app.untitlednotes.system.Sounds
import app.untitlednotes.system.AutoBackup
import app.untitlednotes.integration.DataProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class UntitledApp : Application() {
    /** Loaded on first use (the activity, a widget, an alarm or a notification button). */
    val store: AppStore by lazy {
        AppStore(this).also { s ->
            s.onTasksChanged = { syncTasks() }
            s.onGroceriesChanged = { syncGroceries() }
            s.onNotesChanged = { syncNotes() }
            s.onLookChanged = { runCatching { Widgets.updateAll(this) } }
            s.onDataChanged = { kind -> DataProvider.notifyChanged(this, kind) }
            // Posted, not immediate: run in place it would read [store] again before this lazy has a value.
            s.scope.launch(Dispatchers.Main) { syncTasks(); syncGroceries(); syncNotes() }
            AutoBackup.schedule(this, s.settings.autoBackupFolder != null)
        }
    }

    /** The installed version ("0.12.1"), shown in What's new and About. */
    val versionName: String by lazy {
        runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull().orEmpty()
    }

    /** When the app last left the screen; null until it has been shown once in this process. */
    private var backgroundSince: Long? = null

    fun wentToBackground(now: Long) { backgroundSince = now }

    /**
     * True when coming to the foreground counts as "opening the app": first time
     * in this process, or after being away a while. A rotation or a quick trip
     * to another app is not an opening.
     */
    fun isNewOpening(now: Long): Boolean {
        val since = backgroundSince
        backgroundSince = Long.MAX_VALUE // in the foreground: no new opening until it leaves again
        return since == null || (since != Long.MAX_VALUE && now - since >= AWAY_FOR_NEW_OPENING_MS)
    }

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        KitSounds.init(this, Sounds.Effect.entries)
        KitSounds.enabled = { store.settings.sounds }
    }

    /** Alarms, the ongoing notification and the tasks widget follow the task list. */
    suspend fun syncTasks() {
        Reminders.sync(this, if (store.settings.tasksOn) store.tasks.toList() else emptyList(), store.settings.preciseReminders)
        Notifications.updateOngoing(this, store)
        runCatching { Widgets.update(this, WidgetType.Tasks) }
        syncPlaces()
    }

    suspend fun syncNotes() {
        Shortcuts.update(this, store.settings) // also runs when a module is turned on or off
        runCatching { Widgets.update(this, WidgetType.Note) }
        syncPlaces()
    }

    suspend fun syncGroceries() {
        runCatching { Widgets.update(this, WidgetType.Groceries) }
        syncPlaces()
    }

    /** Location reminders follow the tasks, notes and stores ([force] after a reboot or an update). */
    fun syncPlaces(force: Boolean = false) {
        Geofences.sync(this, store.watchedPlaces(), force)
    }

    /**
     * For changes made outside the UI (widgets, notification buttons, alarms):
     * save now and refresh everything that shows the data.
     */
    suspend fun commit() {
        Snapshot.sendApplyNotifications()
        runCatching { store.pendingSave()() } // a full disk: tried again with the next change
        syncTasks()
        syncGroceries()
        syncNotes()
    }
}

val Context.app: UntitledApp get() = applicationContext as UntitledApp

/** Away from the app at least this long = opening it again. */
private const val AWAY_FOR_NEW_OPENING_MS = 30 * 60 * 1000L
