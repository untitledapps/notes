package app.untitlednotes

import androidx.compose.runtime.LaunchedEffect
import app.untitlednotes.system.LaunchKey

import app.untitlednotes.ui.theme.look

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import app.untitlednotes.system.NoteLock
import app.untitlednotes.ui.AddRequest
import app.untitlednotes.ui.OpenRequest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.untitlednotes.system.Notifications
import app.untitlednotes.system.Reminders
import app.untitlednotes.system.Shortcuts
import app.untitlednotes.data.WhatsNew
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.untitledapps.kit.components.receiveBackProgress
import app.untitlednotes.ui.App
import io.github.untitledapps.kit.theme.UntitledTheme

class MainActivity : ComponentActivity() {
    private val store by lazy { app.store }
    /** Tab asked by a notification (opened on Tasks), consumed by the UI. */
    private var requestedTab by mutableStateOf<Int?>(null)
    /** Note asked by the notes widget, opened in the editor by the UI. */
    private var requestedNote by mutableStateOf<Long?>(null)
    /** Store asked by the groceries widget. */
    private var requestedStore by mutableStateOf<Long?>(null)
    /** Set when this opening of the app should show "What's new". */
    private var whatsNewRequested by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Only a fresh launch from the notification; never replayed when Android recreates the screen.
        if (savedInstanceState == null) readRequests(intent)
        clearRequests(intent)
        setContent {
            // An unlocked note isn't shown among the recent apps (Android 13 and up).
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hide = NoteLock.anyOpen
                LaunchedEffect(hide) { setRecentsScreenshotEnabled(!hide) }
            }
            UntitledTheme(store.settings.look(), haptics = store.settings.haptics) {
                App(
                    store, requestedTab, onTabHandled = { requestedTab = null },
                    requestedNote = requestedNote, onNoteHandled = { requestedNote = null },
                    requestedStore = requestedStore, onStoreHandled = { requestedStore = null },
                    showWhatsNew = whatsNewRequested, onWhatsNewShown = { whatsNewRequested = false },
                )
            }
        }
        // Before Android 9, a view that lets go of the focus hands it to the first focusable one:
        // the quick task field would light up (and keep its glow turning) after a tap elsewhere.
        // The content frame takes that focus instead; a tap still focuses a field as usual.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            findViewById<ViewGroup>(android.R.id.content).apply {
                isFocusableInTouchMode = true
                descendantFocusability = ViewGroup.FOCUS_BEFORE_DESCENDANTS
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        receiveBackProgress()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readRequests(intent)
        clearRequests(intent)
        setIntent(intent)
    }

    private fun readRequests(intent: Intent) {
        // Only the app's own intents choose where it opens: any app can start this screen.
        if (!LaunchKey.trusted(this, intent)) return
        Shortcuts.used(this, intent)
        intent.getIntExtra(Notifications.EXTRA_TAB, -1).takeIf { it >= 0 }?.let { requestedTab = it }
        intent.getLongExtra(Notifications.EXTRA_NOTE, -1).takeIf { it >= 0 }?.let { requestedNote = it }
        intent.getLongExtra(Notifications.EXTRA_STORE, -1).takeIf { it >= 0 }?.let { requestedStore = it }
        intent.getLongExtra(Notifications.EXTRA_TASK, -1).takeIf { it >= 0 }?.let { requestedTab = 1; OpenRequest.task = it }
        intent.getIntExtra(Notifications.EXTRA_ADD, -1).takeIf { it >= 0 }?.let { AddRequest.tab = it }
        intent.getLongExtra(Notifications.EXTRA_SEEN, -1).takeIf { it >= 0 }?.let { Reminders.showing(this, it, false) }
    }

    private fun clearRequests(intent: Intent) {
        intent.removeExtra(Notifications.EXTRA_TAB)
        intent.removeExtra(Notifications.EXTRA_NOTE)
        intent.removeExtra(Notifications.EXTRA_STORE)
        intent.removeExtra(Notifications.EXTRA_TASK)
        intent.removeExtra(Notifications.EXTRA_ADD)
        intent.removeExtra(Notifications.EXTRA_SEEN)
        intent.removeExtra(LaunchKey.EXTRA)
    }

    override fun onStart() {
        super.onStart()
        // Shortcut labels follow the app's language, which can change while the app is away.
        Shortcuts.update(this, store.settings)
        if (app.isNewOpening(System.currentTimeMillis()) && WhatsNew.shouldShow(store.settings, app.versionName)) {
            whatsNewRequested = true
        }
    }

    override fun onStop() {
        super.onStop()
        app.wentToBackground(System.currentTimeMillis())
        // Turning the phone is not leaving.
        if (!isChangingConfigurations) NoteLock.relock()
        // Never lose the last keystrokes when the app goes to the background. (A full disk: tried
        // again with the next change.)
        runCatching { store.flush() }
    }
}
