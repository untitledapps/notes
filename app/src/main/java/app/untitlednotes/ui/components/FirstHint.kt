package app.untitlednotes.ui.components

import androidx.compose.runtime.compositionLocalOf
import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.untitlednotes.data.AppViewModel
import io.github.untitledapps.kit.tour.Tour
import kotlinx.coroutines.delay

/** False for a tab off screen, or behind "What's new": its hints wait to be seen. */
val LocalHintsVisible = compositionLocalOf { true }

/** The one-time hints, under their keys in [app.untitlednotes.data.AppSettings.seenHints]. */
object Hints {
    const val BELL_HOLD = "bell-hold"
    const val NOTE_LOCK = "note-lock"
    const val TASK_STEPS = "task-steps"
    const val GROCERY_QUANTITY = "grocery-quantity"
    const val NOTE_HOLD = "note-hold"
    val ALL = setOf(BELL_HOLD, NOTE_LOCK, TASK_STEPS, GROCERY_QUANTITY, NOTE_HOLD)
}

/**
 * A little bubble on [content], the first time [show] is true: a word on something the tour
 * doesn't cover. Seen once, it never shows again; a tap anywhere puts it away. Never during the tour.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirstHint(
    vm: AppViewModel,
    key: String,
    text: String,
    modifier: Modifier = Modifier,
    show: Boolean = true,
    above: Boolean = true,
    content: @Composable () -> Unit,
) {
    val state = rememberTooltipState(isPersistent = true)
    // Read once: marking it seen must not take the bubble away while it shows.
    val unseen = remember { key !in vm.settings.seenHints }
    val due = show && unseen && Tour.step == null && LocalHintsVisible.current
    LaunchedEffect(due) {
        if (!due) return@LaunchedEffect
        // Once the screen has settled, so the bubble isn't missed in the motion.
        delay(700)
        vm.updateSettings { it.copy(seenHints = it.seenHints + key) }
        state.show()
    }
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
            if (above) TooltipAnchorPosition.Above else TooltipAnchorPosition.Below, 6.dp,
        ),
        tooltip = { PlainTooltip(caretShape = TooltipDefaults.caretShape(), maxWidth = 260.dp) { Text(text) } },
        state = state,
        modifier = modifier,
        // The bubble never takes the focus (or the keyboard) from what is being typed.
        focusable = false,
        // Only shown from here: a long press on what it points at keeps its own meaning.
        enableUserInput = false,
    ) { content() }
}
