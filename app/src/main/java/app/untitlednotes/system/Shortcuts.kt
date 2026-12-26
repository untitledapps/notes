package app.untitlednotes.system

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import androidx.core.net.toUri
import app.untitlednotes.MainActivity
import app.untitlednotes.R
import app.untitlednotes.data.AppSettings

/**
 * Long-press the app icon: "New note", "New task", "Add item", one per module turned on.
 * They open the app on that tab with its add form ready, like a widget's "+".
 */
object Shortcuts {
    /** What the current shortcuts were made for (modules and language): unchanged, nothing to do. */
    @Volatile private var made: String? = null

    fun update(context: Context, settings: AppSettings) {
        val locale = context.resources.configuration.locales[0]
        val key = "${settings.notesOn}${settings.tasksOn}${settings.groceriesOn}$locale"
        if (key == made) return
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return
        val wanted = listOfNotNull(
            Triple(IDS.getValue(TAB_NOTES), TAB_NOTES, R.string.new_note to R.drawable.ic_shortcut_note).takeIf { settings.notesOn },
            Triple(IDS.getValue(TAB_TASKS), TAB_TASKS, R.string.new_task to R.drawable.ic_shortcut_task).takeIf { settings.tasksOn },
            Triple(IDS.getValue(TAB_GROCERIES), TAB_GROCERIES, R.string.add_item to R.drawable.ic_shortcut_grocery).takeIf { settings.groceriesOn },
        ).mapIndexed { rank, (id, tab, look) ->
            val (label, icon) = look
            ShortcutInfo.Builder(context, id)
                .setShortLabel(context.getString(label))
                .setIcon(Icon.createWithResource(context, icon))
                .setIntent(
                    Intent(Intent.ACTION_VIEW, "$PREFIX$tab".toUri(), context, MainActivity::class.java).signed(context)
                        .putExtra(Notifications.EXTRA_TAB, tab)
                        .putExtra(Notifications.EXTRA_ADD, tab),
                )
                .setRank(rank)
                .build()
        }
        // Shortcuts pinned to the home screen keep the intent they were pinned with: refresh them too
        // (an older version's intent has no launch key and would only open the app).
        // False: too many changes from the background, tried again when the app is opened.
        if (runCatching { sm.setDynamicShortcuts(wanted) && sm.updateShortcuts(wanted) }.getOrDefault(false)) made = key
    }

    /**
     * The app was opened from one of these shortcuts: the launcher learns which ones are used
     * and can suggest them (in the app suggestions, for example).
     */
    fun used(context: Context, intent: Intent) {
        val tab = intent.data?.takeIf { it.toString().startsWith(PREFIX) }?.lastPathSegment?.toIntOrNull() ?: return
        val id = IDS[tab] ?: return
        runCatching { context.getSystemService(ShortcutManager::class.java)?.reportShortcutUsed(id) }
    }

    private const val TAB_NOTES = 0
    private const val TAB_TASKS = 1
    private const val TAB_GROCERIES = 2
    private const val PREFIX = "untitled://shortcut/add/"
    private val IDS = mapOf(TAB_NOTES to "new_note", TAB_TASKS to "new_task", TAB_GROCERIES to "add_item")
}
