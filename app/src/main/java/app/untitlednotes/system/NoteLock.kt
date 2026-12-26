package app.untitlednotes.system

import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import androidx.compose.runtime.mutableStateSetOf
import app.untitlednotes.R
import app.untitlednotes.data.Note

/**
 * Locked notes: hidden (body, search, widget) until unlocked with the fingerprint, or the
 * phone's PIN, pattern or password. A screen lock, not encryption: backups keep them readable.
 * Once unlocked, a note stays open until the app leaves the screen.
 */
object NoteLock {
    private val unlocked = mutableStateSetOf<Long>()

    /** True while the system asks for the fingerprint or PIN (that screen is not "leaving"). */
    @Volatile var asking = false
        private set

    /** Locked and not unlocked yet: show the title only. */
    fun hides(note: Note): Boolean = note.locked && note.id !in unlocked

    /** A locked note may be on screen. */
    val anyOpen: Boolean get() = unlocked.isNotEmpty()

    fun keepOpen(id: Long) { unlocked += id }

    /** Other notes behind the same ids (a backup restored): every one asks again. */
    fun forgetAll() { unlocked.clear() }

    /** The app left the screen while the system was asking: the notes lock once it is answered, unless it unlocked one. */
    @Volatile private var relockAsked = false

    /** The app left the screen: every locked note locks again. */
    fun relock() { if (asking) relockAsked = true else unlocked.clear() }

    /** The system's question is answered: a cancel (the app left meanwhile, say) relocks what [relock] skipped. */
    private fun answered(unlockedOne: Boolean) {
        asking = false
        if (relockAsked && !unlockedOne) unlocked.clear()
        relockAsked = false
    }

    /** The phone has a fingerprint, face or screen lock to ask for. */
    fun available(context: Context): Boolean =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
        else context.getSystemService(BiometricManager::class.java)
            ?.canAuthenticate(BIOMETRIC_STRONG or DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS

    fun unlock(context: Context, note: Note, onDone: (Boolean) -> Unit) {
        ask(context, context.getString(R.string.unlock_note), note.title, unlocks = true) { ok ->
            if (ok) unlocked += note.id
            onDone(ok)
        }
    }

    /** Asks before the text of locked notes goes into a file; true at once when there is none. */
    suspend fun allowsExport(context: Context, title: String, notes: List<Note>): Boolean =
        notes.none { it.locked } || suspendCancellableCoroutine { wait ->
            ask(context, title, "", unlocks = false) { ok -> if (wait.isActive) wait.resume(ok) }
        }

    /** The fingerprint or the phone's screen lock. [unlocks]: a yes opens a note, which then stays open. */
    private fun ask(context: Context, title: String, subtitle: String, unlocks: Boolean, onDone: (Boolean) -> Unit) {
        // No screen lock any more (removed since): nothing to check against, and the notes must not stay out of reach.
        if (!available(context)) return onDone(true)
        asking = true
        relockAsked = false
        fun done(ok: Boolean) { answered(ok && unlocks); onDone(ok) }
        // Android 8-10: the system's screen lock check, through a see-through activity.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return UnlockActivity.start(context, title, subtitle, ::done)
        val prompt = BiometricPrompt.Builder(context)
            .setTitle(title)
            .apply { if (subtitle.isNotBlank()) setSubtitle(subtitle) }
            .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
            .build()
        prompt.authenticate(CancellationSignal(), context.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = done(true)
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = done(false)
        })
    }
}
