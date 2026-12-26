package app.untitlednotes.system

import io.github.untitledapps.kit.theme.Accent

import app.untitlednotes.data.itemsToBuy

import app.untitlednotes.data.Store

import app.untitlednotes.data.Note

import app.untitlednotes.data.PlaceTrigger

import app.untitlednotes.data.PlaceReminder

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ContentResolver
import android.content.Context
import android.os.Build
import android.content.Intent
import android.media.AudioAttributes
import android.view.View
import android.content.res.ColorStateList
import app.untitlednotes.data.stepsCount
import app.untitlednotes.data.isLate
import android.widget.RemoteViews
import android.net.Uri
import androidx.compose.ui.graphics.toArgb
import app.untitlednotes.MainActivity
import app.untitlednotes.R
import app.untitlednotes.data.AppStore
import app.untitlednotes.data.TaskItem
import io.github.untitledapps.kit.theme.swatch
import app.untitlednotes.data.tasksLeft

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
    /** The reminder tapped to open the app. */
    const val EXTRA_SEEN = "seen"
    /** Opens a note in the editor (the notes widget). */
    const val EXTRA_NOTE = "note"
    /** Opens Groceries on this store (the groceries widget). */
    const val EXTRA_STORE = "store"
    /** Opens a task's card on the Tasks tab (another Untitled app, see OpenActivity). */
    const val EXTRA_TASK = "task"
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
        Intent(context, MainActivity::class.java).signed(context)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_TAB, TAB_TASKS),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** A reminder tapped: the Tasks tab, and the reminder is seen (it won't come back after an update). */
    private fun openReminder(context: Context, taskId: Long): PendingIntent = PendingIntent.getActivity(
        context, reminderId(taskId),
        Intent(context, MainActivity::class.java).signed(context)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(EXTRA_TAB, TAB_TASKS)
            .putExtra(EXTRA_SEEN, taskId),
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

    /** [quiet]: shown again after an update or a restart, without ringing a second time. */
    fun showReminder(context: Context, task: TaskItem, quiet: Boolean = false) {
        if (!allowed(context)) return
        val n = Notification.Builder(context, REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_untitled)
            .setContentTitle(task.text)
            .setContentText(task.detail.ifBlank { null })
            .apply { if (!task.accent.isNone) setColor(task.accent.swatch().toArgb()) }
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(openReminder(context, task.id))
            .setAutoCancel(true)
            // Shown again quietly: a group that never alerts (what "silent" does under the hood).
            .apply { if (quiet) setGroup("quiet-${task.id}").setGroupAlertBehavior(Notification.GROUP_ALERT_SUMMARY) }
            .setDeleteIntent(taskAction(context, TaskActionReceiver.DISMISSED, task.id))
            .addAction(action(context, TaskActionReceiver.DONE, task.id, context.getString(R.string.task_done)))
            .addAction(action(context, TaskActionReceiver.SNOOZE, task.id, context.getString(R.string.snooze_1_hour)))
            .build()
        context.getSystemService(NotificationManager::class.java).notify(reminderId(task.id), n)
        Reminders.showing(context, task.id, true)
    }

    // region Location reminders

    /** "Arriving · Home" or "Leaving · Work": the line that says why it rang. */
    private fun placeLine(context: Context, place: PlaceReminder) = context.getString(
        if (place.trigger == PlaceTrigger.Arrive) R.string.place_arriving else R.string.place_leaving, place.name,
    )

    private fun placeBuilder(context: Context, title: String, text: String, accent: Accent, open: PendingIntent) =
        Notification.Builder(context, REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_untitled)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .apply { if (!accent.isNone) setColor(accent.swatch().toArgb()) }
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)

    fun showPlaceTask(context: Context, task: TaskItem, place: PlaceReminder) {
        if (!allowed(context)) return
        val text = listOf(placeLine(context, place), task.detail).filter { it.isNotBlank() }.joinToString("\n")
        val n = placeBuilder(context, task.text, text, task.accent, openReminder(context, task.id))
            .addAction(action(context, TaskActionReceiver.DONE, task.id, context.getString(R.string.task_done)))
            .build()
        context.getSystemService(NotificationManager::class.java).notify(reminderId(task.id), n)
    }

    fun showPlaceNote(context: Context, note: Note, place: PlaceReminder) {
        if (!allowed(context)) return
        // A locked note shows its title only, like everywhere else.
        val preview = if (note.locked) "" else note.body.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.take(3).joinToString("\n")
        val text = listOf(placeLine(context, place), preview).filter { it.isNotBlank() }.joinToString("\n")
        val open = PendingIntent.getActivity(
            context, (note.id % 1_000_000).toInt() + 3_000_000,
            Intent(context, MainActivity::class.java).signed(context)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_NOTE, note.id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val title = placeNoteTitle(note).ifBlank { context.getString(if (note.locked) R.string.note_locked else R.string.untitled) }
        context.getSystemService(NotificationManager::class.java)
            .notify(placeNoteId(note.id), placeBuilder(context, title, text, note.accent, open).build())
    }

    fun showPlaceStore(context: Context, store: Store, left: List<String>, place: PlaceReminder) {
        if (!allowed(context)) return
        val text = placeLine(context, place) + "\n" + context.resources.itemsToBuy(left.size) + " · " + left.take(6).joinToString(", ")
        val open = PendingIntent.getActivity(
            context, (store.id % 1_000_000).toInt() + 4_000_000,
            Intent(context, MainActivity::class.java).signed(context)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_STORE, store.id),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        context.getSystemService(NotificationManager::class.java)
            .notify(40_000 + (store.id % 1_000_000).toInt(), placeBuilder(context, store.name, text, store.accent, open).build())
    }
    // endregion

    fun cancelReminder(context: Context, taskId: Long) {
        Reminders.showing(context, taskId, false)
        context.getSystemService(NotificationManager::class.java).cancel(reminderId(taskId))
    }

    /** The location reminder of a note just locked or deleted: it shows the start of its text. */
    fun cancelPlaceNote(context: Context, noteId: Long) =
        context.getSystemService(NotificationManager::class.java).cancel(placeNoteId(noteId))

    private fun placeNoteId(noteId: Long) = 30_000 + (noteId % 1_000_000).toInt()

    private fun reminderId(taskId: Long) = 10_000 + (taskId % 1_000_000).toInt()

    // region Persistent task notification

    /** Tasks shown expanded, two per line; collapsed, the first line only. */
    private const val MAX_TASKS = 8

    /**
     * The persistent task list, in the order of the Tasks screen: a grid of two columns, each
     * task with its check (in the task's color) that completes it right from here. Under it,
     * "Add task" types a new one in place (dates read like in the quick task) and "Unpin" turns
     * the notification off.
     */
    fun updateOngoing(context: Context, store: AppStore) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val active = store.notificationTasks
        if (!store.settings.tasksOn || !store.settings.persistentNotification || active.isEmpty() || !allowed(context)) {
            nm.cancel(ONGOING_ID)
            return
        }
        val summary = context.resources.tasksLeft(active.size)

        fun body(count: Int, lines: Int): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.notif_tasks)
            active.take(count).chunked(2).forEach { pair ->
                val line = RemoteViews(context.packageName, R.layout.notif_task_pair)
                line.addView(R.id.start, cell(context, pair[0], lines))
                pair.getOrNull(1)?.let { line.addView(R.id.end, cell(context, it, lines)) }
                v.addView(R.id.list, line)
            }
            val rest = active.size - count
            if (rest > 0) {
                v.setViewVisibility(R.id.more, View.VISIBLE)
                v.setTextViewText(R.id.more, context.resources.getQuantityString(R.plurals.more_tasks, rest, rest))
            }
            return v
        }

        val add = RemoteInput.Builder(TaskActionReceiver.EXTRA_TEXT).setLabel(context.getString(R.string.notif_add_hint)).build()
        val n = Notification.Builder(context, ONGOING)
            .setSmallIcon(R.drawable.ic_stat_untitled)
            .setContentTitle(summary)
            .setContentText(active.first().text)
            .setSubText(summary)
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(body(2, lines = 1))
            .setCustomBigContentView(body(MAX_TASKS, lines = 2))
            .addAction(
                Notification.Action.Builder(null, context.getString(R.string.notif_add), addTask(context))
                    .addRemoteInput(add)
                    .setAllowGeneratedReplies(false)
                    .build(),
            )
            .addAction(Notification.Action.Builder(null, context.getString(R.string.notif_unpin), taskAction(context, TaskActionReceiver.UNPIN, 0)).build())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setContentIntent(openTasks(context))
            .build()
        nm.notify(ONGOING_ID, n)
    }

    /** "Add task": mutable, so the system can put the typed text in it. */
    private fun addTask(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, TaskActionReceiver.ADD.hashCode(),
        Intent(context, TaskActionReceiver::class.java).setAction(TaskActionReceiver.ADD),
        PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** The check's gray before Android 12, readable on the light and the dark notification shade. */
    private const val NEUTRAL_CHECK = 0xFF8A8A8A.toInt()

    private fun cell(context: Context, t: TaskItem, lines: Int): RemoteViews {
        val r = RemoteViews(context.packageName, R.layout.notif_task_row)
        r.setTextViewText(R.id.text, t.text)
        r.setInt(R.id.text, "setMaxLines", lines)
        r.setViewVisibility(R.id.steps, if (t.steps.isEmpty()) View.GONE else View.VISIBLE)
        r.setTextViewText(R.id.steps, t.stepsCount())
        // Late: in red, like in the app (a red that reads on the light and the dark shade).
        val done = taskAction(context, TaskActionReceiver.DONE, t.id)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (t.isLate()) r.setColor(R.id.text, "setTextColor", R.color.overdue)
            // A real check box: the system plays its fill the moment it's tapped, then the task goes.
            if (t.accent.isNone) r.setColorStateListAttr(R.id.check, "setButtonTintList", android.R.attr.textColorSecondary)
            else r.setColorStateList(R.id.check, "setButtonTintList", ColorStateList.valueOf(t.accent.swatch().toArgb()))
            r.setOnCheckedChangeResponse(R.id.check, RemoteViews.RemoteResponse.fromPendingIntent(done))
        } else {
            // Android 8-11: a picture of the check (layout/notif_task_row), tapped like a button.
            if (t.isLate()) r.setTextColor(R.id.text, context.getColor(R.color.overdue))
            r.setInt(R.id.check, "setColorFilter", if (t.accent.isNone) NEUTRAL_CHECK else t.accent.swatch().toArgb())
            r.setOnClickPendingIntent(R.id.check, done)
        }
        r.setOnClickPendingIntent(R.id.row, openTasks(context))
        r.setContentDescription(R.id.check, context.getString(R.string.task_done_named, t.text))
        return r
    }
    // endregion
}

/** A note's title in its place notification: its first line if it has no title (not a locked one's). Blank: say so. */
internal fun placeNoteTitle(note: Note): String =
    note.title.ifBlank { if (note.locked) "" else note.body.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty() }
