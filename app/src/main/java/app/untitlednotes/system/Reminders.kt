package app.untitlednotes.system

import io.github.untitledapps.kit.sound.KitSound

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.untitlednotes.app
import app.untitlednotes.data.TaskItem
import androidx.core.content.edit
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/** Exact one-off alarms for task reminders, kept in sync with the task list. */
object Reminders {
    private const val PREFS = "alarms"

    // Synchronized: an alarm can go off while the list is being synced.
    @Synchronized
    fun sync(context: Context, tasks: List<TaskItem>, alarmClock: Boolean = false) {
        val am = context.getSystemService(AlarmManager::class.java)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val pending = pending(prefs)
        val previous = pending.keys + prefs.getStringSet("ids", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }
        val now = System.currentTimeMillis()
        val reminders = tasks
            .filter { !it.done && it.reminder != null }
            .associate { it.id to it.reminder!!.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
        val upcoming = reminders.filterValues { it > now }
        // Due but not rung yet: the system may deliver an alarm late (ColorOS holds them back a
        // minute or so while the screen is off). Dropping it now would lose the reminder; set
        // again, it rings at once.
        val late = reminders.filter { (id, at) -> at <= now && now - at < LATE_GRACE && pending[id] == at }
        val wanted = upcoming + late
        for (id in previous - wanted.keys) am.cancel(intent(context, id))
        for ((id, at) in wanted) {
            val pi = intent(context, id)
            when {
                // An alarm clock is never held back (ColorOS delays exact alarms by minutes, screen off).
                alarmClock && am.exactAllowed() -> am.setAlarmClock(AlarmManager.AlarmClockInfo(at, Notifications.openTasks(context)), pi)
                am.exactAllowed() -> am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                else -> am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        }
        prefs.edit {
            remove("ids") // before 1.1: ids only
            putStringSet(PENDING, wanted.map { (id, at) -> "$id:$at" }.toSet())
        }
        // A finished task should not keep its reminder notification around, nor one that is due
        // later (a repeating task checked off, or a reminder moved): it will ring again then.
        tasks.filter { it.done }.forEach { Notifications.cancelReminder(context, it.id) }
        upcoming.keys.forEach { Notifications.cancelReminder(context, it) }
        // Nor one whose task was deleted: its Done and +1 h buttons would do nothing.
        val known = tasks.mapTo(HashSet()) { it.id }
        showingIds(context).filter { it !in known }.forEach { Notifications.cancelReminder(context, it) }
    }

    /** The alarm of [id] went off: no longer waiting to ring. */
    @Synchronized
    fun rang(context: Context, id: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit { putStringSet(PENDING, pending(prefs).filterKeys { it != id }.map { (i, at) -> "$i:$at" }.toSet()) }
    }

    /**
     * Reminders showing in the notification shade. An app update or a restart wipes the app's
     * notifications: these are put back (silently) after it, until done, snoozed or swiped away.
     */
    @Synchronized
    fun showing(context: Context, id: Long, on: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ids = prefs.getStringSet(SHOWING, emptySet()).orEmpty()
        val now = if (on) ids + id.toString() else ids - id.toString()
        if (now != ids) prefs.edit { putStringSet(SHOWING, now) }
    }

    /** The tasks whose reminder is in the notification shade. */
    fun showingIds(context: Context): Set<Long> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getStringSet(SHOWING, emptySet()).orEmpty()
            .mapNotNullTo(HashSet()) { it.toLongOrNull() }

    /** Shows again the reminders an update or a restart took away. */
    fun restore(context: Context, tasks: List<TaskItem>) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = LocalDateTime.now()
        prefs.getStringSet(SHOWING, emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.forEach { id ->
            val task = tasks.firstOrNull { it.id == id && !it.done && it.reminder?.isAfter(now) == false }
            if (task != null) Notifications.showReminder(context, task, quiet = true) else showing(context, id, false)
        }
    }

    /** Alarms set and not rung yet: task id to time. */
    private fun pending(prefs: android.content.SharedPreferences): Map<Long, Long> =
        prefs.getStringSet(PENDING, emptySet()).orEmpty().mapNotNull { e ->
            val (id, at) = e.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
            (id.toLongOrNull() ?: return@mapNotNull null) to (at.toLongOrNull() ?: return@mapNotNull null)
        }.toMap()

    private const val PENDING = "pending"
    private const val SHOWING = "showing"
    private const val LATE_GRACE = 24 * 60 * 60 * 1000L

    private fun intent(context: Context, id: Long): PendingIntent = PendingIntent.getBroadcast(
        context, id.toInt(),
        Intent(context, ReminderReceiver::class.java).putExtra(TaskActionReceiver.EXTRA_ID, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(TaskActionReceiver.EXTRA_ID, -1)
        Reminders.rang(context, id)
        val store = context.app.store
        val task = store.tasks.firstOrNull { it.id == id && !it.done } ?: return
        Notifications.showReminder(context, task)
        // Its time has come: the task list in the notification and the widget shows it late.
        val pending = goAsync()
        store.scope.launch {
            try { store.onTasksChanged?.invoke() } finally { pending.finish() }
        }
    }
}

/** "Done" and "In 1 hour" on reminders; "Add task" and "Unpin" on the task list. */
class TaskActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, -1)
        // Swiped away: it stays away, even after an update or a restart.
        if (intent.action == DISMISSED) { Reminders.showing(context, id, false); return }
        val app = context.app
        val pending = goAsync()
        app.store.scope.launch {
            try {
                when (intent.action) {
                    DONE -> app.store.completeTask(id)
                    // Typed in the notification; the dates read like in the quick task.
                    ADD -> RemoteInput.getResultsFromIntent(intent)?.getCharSequence(EXTRA_TEXT)?.toString()?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?.let { app.store.addTypedTask(it, dayFirst = Locale.getDefault().country != "US") }
                    UNPIN -> app.store.updateSettings { it.copy(persistentNotification = false) }
                    SNOOZE -> app.store.updateTask(id) { it.copy(reminder = LocalDateTime.now().plusHours(1).withSecond(0).withNano(0)) }
                }
                if (intent.action == DONE) Sounds.play(KitSound.TaskDone)
                if (intent.action == DONE || intent.action == SNOOZE) Notifications.cancelReminder(context, id)
                app.commit()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val DONE = "app.untitlednotes.DONE"
        const val SNOOZE = "app.untitlednotes.SNOOZE"
        const val ADD = "app.untitlednotes.ADD"
        const val UNPIN = "app.untitlednotes.UNPIN"
        const val DISMISSED = "app.untitlednotes.DISMISSED"
        const val EXTRA_TEXT = "text"
        const val EXTRA_ID = "id"
    }
}

/** Alarms are lost on reboot, update or clock change: schedule them again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Only the system events declared in the manifest reschedule the alarms.
        if (intent.action !in RESCHEDULE_ON) return
        val app = context.app
        val pending = goAsync()
        app.store.scope.launch {
            // After an app update the widgets redraw with the new version.
            try {
                app.syncTasks(); app.syncGroceries(); app.syncNotes()
                // Proximity alerts are gone too after a reboot or an update.
                if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) app.syncPlaces(force = true)
                // The update or the restart took the reminders that were showing: put them back.
                Reminders.restore(context, app.store.tasks.toList())
            } finally { pending.finish() }
        }
    }
}

private val RESCHEDULE_ON = setOf(
    Intent.ACTION_BOOT_COMPLETED,
    Intent.ACTION_MY_PACKAGE_REPLACED,
    Intent.ACTION_TIME_CHANGED,
    Intent.ACTION_TIMEZONE_CHANGED,
)

/** Before Android 12, exact alarms need no permission. */
private fun AlarmManager.exactAllowed(): Boolean =
    android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S || canScheduleExactAlarms()
