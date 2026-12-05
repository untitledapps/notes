package app.untitlednotes.widget

import android.app.PendingIntent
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
class WidgetActions : BroadcastReceiver() {
    companion object {
        const val CHECK_TASK = "check_task"
        const val CHECK_GROCERY = "check_grocery"
        const val TOGGLE_NOTE = "toggle_note"
        const val OPEN_TAB = "open_tab"
        const val OPEN_STORE = "open_store"
        const val OPEN_NOTE = "open_note"
        private const val OP = "op"
        private const val ID = "id"
        private const val INDEX = "index"

        /** The lists' click template: each line fills in what was tapped (so it must be mutable; it is explicit). */
        internal fun template(context: Context): PendingIntent = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, WidgetActions::class.java),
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
            CHECK_TASK -> change(context) { store ->
                store.completeTask(id)
                Sounds.play(Sounds.Effect.TaskDone)
            }
            CHECK_GROCERY -> change(context) { store ->
                store.setGroceryChecked(id, true)
                Sounds.play(Sounds.Effect.ItemCheck)
            }
            TOGGLE_NOTE -> if (index >= 0) change(context) { store ->
                store.updateNote(id) { n ->
                    val box = n.body.getOrNull(index)
                    if (box == ' ' || box == 'x' || box == 'X') {
                        Sounds.play(if (box == ' ') Sounds.Effect.TaskDone else Sounds.Effect.TaskUndone)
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
