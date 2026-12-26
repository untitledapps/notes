package app.untitlednotes.system

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle

/**
 * Android 8-10 only: asks for the phone's screen lock (PIN, pattern, password or fingerprint)
 * before a locked note opens or is exported. Android 11+ asks with the system's prompt, in [NoteLock].
 * See-through: the note list stays behind it.
 */
class UnlockActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return // turned while asking: the check is still open
        @Suppress("DEPRECATION") // the way to ask on Android 8-10
        val ask = getSystemService(KeyguardManager::class.java)?.createConfirmDeviceCredentialIntent(
            intent.getStringExtra(TITLE), intent.getStringExtra(SUBTITLE),
        )
        if (ask == null) finish(true)
        else runCatching { @Suppress("DEPRECATION") startActivityForResult(ask, ASK) }.onFailure { finish(false) }
    }

    override fun onDestroy() {
        // Gone without an answer (closed by the system): the note stays locked, and leaving
        // the app locks the others again.
        if (isFinishing && pending != null) {
            val done = pending
            pending = null
            done?.invoke(false)
        }
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == ASK) finish(resultCode == RESULT_OK)
    }

    private fun finish(ok: Boolean) {
        val done = pending
        pending = null
        finish()
        overridePendingTransition(0, 0)
        done?.invoke(ok)
    }

    companion object {
        private const val ASK = 1
        private const val TITLE = "title"
        private const val SUBTITLE = "subtitle"
        private var pending: ((Boolean) -> Unit)? = null

        fun start(context: Context, title: String, subtitle: String, onDone: (Boolean) -> Unit) {
            pending = onDone
            context.startActivity(
                Intent(context, UnlockActivity::class.java)
                    .putExtra(TITLE, title)
                    .putExtra(SUBTITLE, subtitle.ifBlank { null })
                    .addFlags(if (context is Activity) 0 else Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
