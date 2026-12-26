package app.untitlednotes.data

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

/** Whether this opening of the app shows "What's new", per the user's setting. */
object WhatsNew {
    fun shouldShow(s: AppSettings, version: String): Boolean = s.onboarded && when (s.whatsNew) {
        WhatsNewMode.AfterUpdate -> s.lastSeenVersion != version
        WhatsNewMode.Never -> false
    }
}
