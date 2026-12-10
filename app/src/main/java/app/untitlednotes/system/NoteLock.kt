package app.untitlednotes.system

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

    fun keepOpen(id: Long) { unlocked += id }

    /** The app left the screen: every locked note locks again. */
    fun relock() { if (!asking) unlocked.clear() }

    /** The phone has a fingerprint, face or screen lock to ask for. */
    fun available(context: Context): Boolean =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
        else context.getSystemService(BiometricManager::class.java)
            ?.canAuthenticate(BIOMETRIC_STRONG or DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS

    fun unlock(context: Context, note: Note, onDone: (Boolean) -> Unit) {
        // No screen lock any more (removed since): nothing to check against, and the note must not stay out of reach.
        if (!available(context)) { unlocked += note.id; onDone(true); return }
        asking = true
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            // Android 8-10: the system's screen lock check, through a see-through activity.
            UnlockActivity.start(context, note.title) { ok ->
                asking = false
                if (ok) unlocked += note.id
                onDone(ok)
            }
            return
        }
        val prompt = BiometricPrompt.Builder(context)
            .setTitle(context.getString(R.string.unlock_note))
            .apply { if (note.title.isNotBlank()) setSubtitle(note.title) }
            .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
            .build()
        prompt.authenticate(CancellationSignal(), context.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                asking = false
                unlocked += note.id
                onDone(true)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                asking = false
                onDone(false)
            }
        })
    }
}
