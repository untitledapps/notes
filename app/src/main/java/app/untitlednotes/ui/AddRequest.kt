package app.untitlednotes.ui

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The "+" of a widget: the tab (0 notes, 1 tasks, 2 groceries) whose add form opens once the
 * app shows it. The screen that opens it sets it back to null, last: it is the key of the
 * effect doing the work, so clearing it earlier would cancel that effect mid-way.
 */
object AddRequest {
    var tab by mutableStateOf<Int?>(null)
}

/** A task to show in its card once the Tasks tab is up (another Untitled app opened it). Cleared by TasksScreen. */
object OpenRequest {
    var task by mutableStateOf<Long?>(null)
}
