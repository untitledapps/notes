package app.untitlednotes.system

import app.untitlednotes.R
import android.widget.Toast
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import app.untitlednotes.ShareActivity

/** Sends text to another app through Android's share sheet (this app itself left out). */
object ShareOut {
    fun text(context: Context, subject: String, text: String) {
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, text)
            .apply { if (subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, subject) }
        val chooser = Intent.createChooser(send, null)
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, ShareActivity::class.java)))
        if (context !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        // Android refuses to hand over a text of several hundred pages.
        runCatching { context.startActivity(chooser) }
            .onFailure { Toast.makeText(context, R.string.share_too_long, Toast.LENGTH_LONG).show() }
    }
}
