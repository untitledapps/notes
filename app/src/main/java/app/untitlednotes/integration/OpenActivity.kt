package app.untitlednotes.integration

import app.untitlednotes.system.signed

import android.app.Activity
import android.content.ContentUris
import android.content.Intent
import android.os.Bundle
import app.untitlednotes.MainActivity
import app.untitlednotes.app
import app.untitlednotes.system.Notifications
import io.github.untitledapps.contract.NotesContract

/**
 * Opens an item for another Untitled app (NotesContract.openIntent): a note in the editor, a
 * task's card, a grocery's store. No screen of its own; guarded by the same permission as the data.
 */
class OpenActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uri = intent.data
        val id = uri?.let { runCatching { ContentUris.parseId(it) }.getOrNull() } ?: -1L
        val open = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).signed(this)
        // A new note, task or grocery item, on the app's own screen.
        if (intent.action == Intent.ACTION_INSERT && uri?.authority == NotesContract.authority(packageName)) {
            when (uri.pathSegments.firstOrNull()) {
                NotesContract.PATH_NOTES -> 0
                NotesContract.PATH_TASKS -> 1
                NotesContract.PATH_GROCERIES -> 2
                else -> null
            }?.let { tab -> open.putExtra(Notifications.EXTRA_TAB, tab).putExtra(Notifications.EXTRA_ADD, tab) }
        } else if (uri?.authority == NotesContract.authority(packageName) && id >= 0) {
            when (uri.pathSegments.firstOrNull()) {
                NotesContract.PATH_NOTES -> open.putExtra(Notifications.EXTRA_NOTE, id)
                NotesContract.PATH_TASKS -> open.putExtra(Notifications.EXTRA_TASK, id)
                NotesContract.PATH_GROCERIES -> app.store.grocery(id)?.let { open.putExtra(Notifications.EXTRA_STORE, it.storeId) }
            }
        }
        startActivity(open)
        finish()
    }
}
