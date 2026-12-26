package app.untitlednotes.widget

import io.github.untitledapps.kit.sound.KitSound

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.untitlednotes.app
import app.untitlednotes.markdown.Markdown
import app.untitlednotes.system.Sounds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import app.untitlednotes.data.AppStore

/**
 * Taps on the widgets that change something (a check box), or open the app from a list line. All are
 * broadcasts: a widget tap that starts an activity is animated by the launcher like an app
 * opening (the widget lifts), even when nothing opens.
 */
/** The widget's sound for an item put in the cart: the last one of its store fills the cart. */
internal fun checkSound(leftBefore: Int, leftAfter: Int) = when {
    leftAfter >= leftBefore -> null // nothing checked now (already done, or gone)
    leftAfter == 0 -> KitSound.Checkout
    else -> KitSound.ItemCheck
}

class WidgetActions : BroadcastReceiver() {
    companion object {
        const val CHECK_TASK = "check_task"
        const val CHECK_GROCERY = "check_grocery"
        const val TOGGLE_NOTE = "toggle_note"
        const val OPEN_TAB = "open_tab"
        const val OPEN_STORE = "open_store"
        const val OPEN_NOTE = "open_note"
        private const val PINNED = "pinned"
        private const val CONTENT = "content"
        private const val OP = "op"
        private const val ID = "id"
        private const val INDEX = "index"

        /** The lists' click template: each line fills in what was tapped (so it must be mutable; it is explicit). */
        internal fun template(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, WidgetActions::class.java),
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        /**
         * Sent by the system once a widget asked for from the app is on the home screen: it fills in
         * the widget's id (so it must be mutable; it is explicit). One per [type].
         */
        internal fun pinned(context: Context, type: WidgetType): PendingIntent = PendingIntent.getBroadcast(
            context, 1 + type.ordinal,
            Intent(context, WidgetActions::class.java).putExtra(OP, PINNED).putExtra(CONTENT, type.key),
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        internal fun fillIn(op: String, id: Long, index: Int = -1): Intent =
            Intent().putExtra(OP, op).putExtra(ID, id).putExtra(INDEX, index)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(ID, -1L)
        val index = intent.getIntExtra(INDEX, -1)
        when (intent.getStringExtra(OP)) {
            // The widget's click lets this broadcast start the app, like a direct tap.
            OPEN_TAB -> context.startActivity(tabIntent(context, id.toInt()))
            OPEN_STORE -> context.startActivity(storeIntent(context, id))
            OPEN_NOTE -> context.startActivity(noteIntent(context, id))
            PINNED -> {
                val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                val type = WidgetType.ofKey(intent.getStringExtra(CONTENT))
                if (type != null && Widgets.owns(context, widgetId)) work(context) {
                    WidgetSettingsStore.save(context, widgetId, WidgetSettingsStore.load(context, widgetId).copy(content = type.key))
                    Widgets.update(context, widgetId)
                    withContext(Dispatchers.Main) { Widgets.pinned++ }
                }
            }
            CHECK_TASK -> change(context) { store ->
                // A second tap before the widget redrew: already done, no sound.
                if (store.tasks.any { it.id == id && !it.done }) Sounds.play(KitSound.TaskDone)
                store.completeTask(id)
            }
            CHECK_GROCERY -> change(context) { store ->
                val shop = store.grocery(id)?.storeId
                fun left() = store.groceries.count { it.storeId == shop && !it.checked }
                val before = left()
                store.setGroceryChecked(id, true)
                checkSound(before, left())?.let { Sounds.play(it) }
            }
            TOGGLE_NOTE -> if (index >= 0) change(context) { store ->
                store.updateNote(id) { n ->
                    // Locked since the widget last drew it: not changed from outside the app.
                    if (n.locked) return@updateNote n
                    // The widget may show an older text: only a real box at that place changes.
                    if (Markdown.isBox(n.body, index)) {
                        Sounds.play(if (n.body[index] == ' ') KitSound.TaskDone else KitSound.TaskUndone)
                        n.copy(body = Markdown.toggleAt(n.body, index))
                    } else n
                }
            }
        }
    }

    /** Changes the data on the main thread, then saves and redraws everything that shows it. */
    private fun change(context: Context, block: (AppStore) -> Unit) = work(context) {
        val app = context.app
        withContext(Dispatchers.Main) { block(app.store) }
        app.commit()
    }

    private fun work(context: Context, block: suspend () -> Unit) {
        val pending = goAsync()
        context.app.store.scope.launch {
            try { block() } finally { pending.finish() }
        }
    }
}
