package app.untitlednotes.system

import android.content.Context
import android.content.Intent
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * A secret of this install, put on every intent the app makes for itself (notifications,
 * widgets, shortcuts, the contract's OpenActivity). The main screen is open to every app,
 * so only an intent carrying it may open a note, a task or a store, start a new item or
 * mark a reminder seen; any other just opens the app.
 */
object LaunchKey {
    const val EXTRA = "launch_key"
    private const val PREFS = "launch"
    @Volatile private var cached: String? = null

    fun of(context: Context): String = cached ?: synchronized(this) {
        cached ?: run {
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.getString(EXTRA, null) ?: ByteArray(24).also(SecureRandom()::nextBytes)
                .joinToString("") { "%02x".format(it) }
                .also { prefs.edit().putString(EXTRA, it).commit() }
        }.also { cached = it }
    }

    fun trusted(context: Context, intent: Intent): Boolean {
        val given = intent.getStringExtra(EXTRA) ?: return false
        return MessageDigest.isEqual(given.toByteArray(), of(context).toByteArray())
    }
}

/** This intent may ask the main screen for a specific place (see [LaunchKey]). */
fun Intent.signed(context: Context): Intent = putExtra(LaunchKey.EXTRA, LaunchKey.of(context))
