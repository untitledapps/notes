package app.untitlednotes.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.view.View
import android.widget.RemoteViews
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import app.untitlednotes.MainActivity
import app.untitlednotes.R
import app.untitlednotes.data.AppStore
import app.untitlednotes.data.TaskItem
import app.untitlednotes.ui.theme.swatch
import app.untitlednotes.data.tasksLeft
import app.untitlednotes.ui.theme.Accent

object Notifications {
    /**
     * A channel's sound can't change after creation, hence the versions. v2: the app's own reminder
     * sound. v3: the sound named by name (raw/reminder): its number changes from one build to the
     * next, and a channel left with an old number rings silently.
     */
    private const val REMINDERS = "reminders_v3"
    private const val ONGOING = "tasks_ongoing"
    private const val ONGOING_ID = 1
    const val EXTRA_TAB = "tab"
    /** Opens a note in the editor (the notes widget). */
    const val EXTRA_NOTE = "note"
    /** Opens Groceries on this store (the groceries widget). */
    const val EXTRA_STORE = "store"
    /** A widget's "+": the tab whose add form opens. */
    const val EXTRA_ADD = "add"
    private const val TAB_TASKS = 1

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        listOf("reminders", "reminders_v2").forEach { nm.deleteNotificationChannel(it) }
        val res = context.resources
        val sound = Uri.Builder()
            .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(context.packageName)
            .appendPath(res.getResourceTypeName(R.raw.reminder))
            .appendPath(res.getResourceEntryName(R.raw.reminder))
            .build()
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(REMINDERS, context.getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = context.getString(R.string.channel_reminders_desc)
                    setSound(
                        sound,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                },
                NotificationChannel(ONGOING, context.getString(R.string.channel_task_list), NotificationManager.IMPORTANCE_LOW).apply {
                    description = context.getString(R.string.channel_task_list_desc)
                    setShowBadge(false)
                },
            ),
        )
    }

    private fun allowed(context: Context) = Reliability.notificationsAllowed(context)

    /** Opens the app straight on the Tasks tab. */
    fun openTasks(context: Context): PendingIntent = PendingIntent.getActivity(
        context, TAB_TASKS,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_TAB, TAB_TASKS),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** "Done" or "In 1 hour" on a task, handled by [TaskActionReceiver]; one per task and action. */
    private fun taskAction(context: Context, action: String, taskId: Long): PendingIntent = PendingIntent.getBroadcast(
        context, (action.hashCode() * 31 + taskId).toInt(),
        Intent(context, TaskActionReceiver::class.java).setAction(action).putExtra(TaskActionReceiver.EXTRA_ID, taskId),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun action(context: Context, action: String, taskId: Long, label: String): Notification.Action =
        Notification.Action.Builder(null, label, taskAction(context, action, taskId)).build()

    fun showReminder(context: Context, task: TaskItem) {
        if (!allowed(context)) return
        val n = Notification.Builder(context, REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_untitled)
            .setContentTitle(task.text)
            .setContentText(task.detail.ifBlank { null })
            .apply { if (!task.accent.isNone) setColor(task.accent.swatch().toArgb()) }
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(openTasks(context))
            .setAutoCancel(true)
            .addAction(action(context, TaskActionReceiver.DONE, task.id, context.getString(R.string.task_done)))
            .addAction(action(context, TaskActionReceiver.SNOOZE, task.id, context.getString(R.string.snooze_1_hour)))
            .build()
        context.getSystemService(NotificationManager::class.java).notify(reminderId(task.id), n)
    }

    fun cancelReminder(context: Context, taskId: Long) =
        context.getSystemService(NotificationManager::class.java).cancel(reminderId(taskId))

    private fun reminderId(taskId: Long) = 10_000 + (taskId % 1_000_000).toInt()

    // region Persistent task notification

    /** Neutral gray for tasks without a color (never a made-up hue). */
    private const val NEUTRAL = 0xFF8E8E93.toInt()

    private fun Accent.notificationColor(): Int = if (isNone) NEUTRAL else swatch().toArgb()

    private const val MAX_ROWS = 6

    /**
     * The persistent task list, as a checkable list: each task is a
     * row with its color dot, its text, its note in the task color and a round
     * button that completes it right from the notification. Collapsed it shows
     * the first task; expanded up to six, then "+ N more".
     */
    fun updateOngoing(context: Context, store: AppStore) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val active = store.activeTasks
        if (!store.settings.tasksOn || !store.settings.persistentNotification || active.isEmpty() || !allowed(context)) {
            nm.cancel(ONGOING_ID)
            return
        }
        val summary = context.resources.tasksLeft(active.size)

        fun body(rows: Int): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.notif_tasks)
            active.take(rows).forEach { t -> v.addView(R.id.list, row(context, t)) }
            val rest = active.size - rows
            if (rest > 0) {
                v.setViewVisibility(R.id.more, View.VISIBLE)
                v.setTextViewText(R.id.more, context.resources.getQuantityString(R.plurals.more_tasks, rest, rest))
            }
            return v
        }

        val n = Notification.Builder(context, ONGOING)
            .setSmallIcon(R.drawable.ic_stat_untitled)
            .setContentTitle(summary)
            .setContentText(active.first().text)
            .setSubText(summary)
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(body(1))
            .setCustomBigContentView(body(MAX_ROWS))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setContentIntent(openTasks(context))
            .build()
        nm.notify(ONGOING_ID, n)
    }

    private fun row(context: Context, t: TaskItem): RemoteViews {
        val r = RemoteViews(context.packageName, R.layout.notif_task_row)
        r.setTextViewText(R.id.text, t.text)
        r.setImageViewBitmap(R.id.dot, NotificationArt.dot(t.accent.notificationColor()))
        if (t.detail.isNotBlank()) {
            r.setViewVisibility(R.id.note, View.VISIBLE)
            r.setTextViewText(R.id.note, t.detail)
            if (!t.accent.isNone) r.setTextColor(R.id.note, t.accent.swatch().toArgb())
        }
        r.setOnClickPendingIntent(R.id.row, openTasks(context))
        r.setOnClickPendingIntent(R.id.check, taskAction(context, TaskActionReceiver.DONE, t.id))
        r.setContentDescription(R.id.check, context.getString(R.string.task_done_named, t.text))
        return r
    }
    // endregion
}
