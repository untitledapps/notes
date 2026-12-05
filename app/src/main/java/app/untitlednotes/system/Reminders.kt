package app.untitlednotes.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.untitlednotes.app
import app.untitlednotes.data.TaskItem
import androidx.core.content.edit
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

/** Exact one-off alarms for task reminders, kept in sync with the task list. */
object Reminders {
    private const val PREFS = "alarms"

    fun sync(context: Context, tasks: List<TaskItem>) {
        val am = context.getSystemService(AlarmManager::class.java)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previous = prefs.getStringSet("ids", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }.toSet()
        val now = System.currentTimeMillis()
        val wanted = tasks
            .filter { !it.done && it.reminder != null }
            .associate { it.id to it.reminder!!.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }
            .filterValues { it > now }
        for (id in previous - wanted.keys) am.cancel(intent(context, id))
        for ((id, at) in wanted) {
            if (am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(context, id))
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(context, id))
        }
        prefs.edit { putStringSet("ids", wanted.keys.map { it.toString() }.toSet()) }
        // A finished task should not keep its reminder notification around.
        tasks.filter { it.done }.forEach { Notifications.cancelReminder(context, it.id) }
    }

    private fun intent(context: Context, id: Long): PendingIntent = PendingIntent.getBroadcast(
        context, id.toInt(),
        Intent(context, ReminderReceiver::class.java).putExtra(TaskActionReceiver.EXTRA_ID, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(TaskActionReceiver.EXTRA_ID, -1)
        val task = context.app.store.tasks.firstOrNull { it.id == id && !it.done } ?: return
        Notifications.showReminder(context, task)
    }
}

/** "Done" and "In 1 hour" buttons on notifications. */
class TaskActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, -1)
        val app = context.app
        val pending = goAsync()
        app.store.scope.launch {
            try {
                when (intent.action) {
                    DONE -> app.store.completeTask(id)
                    SNOOZE -> app.store.updateTask(id) { it.copy(reminder = LocalDateTime.now().plusHours(1).withSecond(0).withNano(0)) }
                }
                if (intent.action == DONE) Sounds.play(Sounds.Effect.TaskDone)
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
            try { app.syncTasks(); app.syncGroceries(); app.syncNotes() } finally { pending.finish() }
        }
    }
}

private val RESCHEDULE_ON = setOf(
    Intent.ACTION_BOOT_COMPLETED,
    Intent.ACTION_MY_PACKAGE_REPLACED,
    Intent.ACTION_TIME_CHANGED,
    Intent.ACTION_TIMEZONE_CHANGED,
)
