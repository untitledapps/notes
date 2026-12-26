package app.untitlednotes.system

import app.untitlednotes.data.AppSettings
import io.github.untitledapps.kit.updates.AppUpdates
import io.github.untitledapps.kit.updates.UpdateChoices

/** Where Notes and its new versions live. The checks, the dialogs and the settings rows are the kit's. */
val NotesUpdates = AppUpdates("https://github.com/untitledapps/notes")

/** In [AppSettings.seenHints] once the user answered "Stay up to date?". */
private const val ASKED = "updates"

val AppSettings.updateChoices: UpdateChoices
    get() = UpdateChoices(checking = checkUpdates, asked = ASKED in seenHints, remindAt = updateReminderAt)

fun AppSettings.with(choices: UpdateChoices): AppSettings = copy(
    checkUpdates = choices.checking,
    seenHints = if (choices.asked) seenHints + ASKED else seenHints,
    updateReminderAt = choices.remindAt,
)
