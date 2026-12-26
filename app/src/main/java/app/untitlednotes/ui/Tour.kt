package app.untitlednotes.ui

import io.github.untitledapps.kit.components.endless
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import app.untitlednotes.data.QuickDate
import app.untitlednotes.ui.tasks.quickDateLabel
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import app.untitlednotes.R
import io.github.untitledapps.kit.components.rememberHaptics
import io.github.untitledapps.kit.tour.TourGesture
import io.github.untitledapps.kit.tour.TourStep

/** What the tour lights up in Notes, each marked with [io.github.untitledapps.kit.tour.tourTarget]. */
object TourSpot {
    const val NAV = "nav"
    const val NOTES_ADD = "notes-add"
    const val QUICK_TASK = "quick-task"
    const val TASK_ROW = "task-row"
    const val BELL = "bell"
    fun tab(name: String) = "tab-$name"
}

/** Key in [app.untitlednotes.data.AppSettings.seenHints] once the tour has been offered. */
const val TOUR_SEEN = "tour"

/** A step and the tab it happens on ([module], null for any). */
class NotesTourStep(val module: Int?, target: String?, title: Int, body: Int, gesture: TourGesture? = null, content: (@Composable () -> Unit)? = null) :
    TourStep(target, title, body, gesture, content)

/** The steps, without those of the modules turned off, nor the widget one if the launcher can't pin ([onAddWidget] null). */
fun tourSteps(modules: List<Int>, settingsTab: String, onAddWidget: (() -> Unit)?): List<NotesTourStep> = listOfNotNull(
    NotesTourStep(null, TourSpot.NAV, R.string.tour_nav_title, R.string.tour_nav_body),
    NotesTourStep(0, TourSpot.NOTES_ADD, R.string.tour_note_title, R.string.tour_note_body),
    NotesTourStep(1, TourSpot.QUICK_TASK, R.string.tour_quick_title, R.string.tour_quick_body) { TypingDemo() },
    NotesTourStep(1, TourSpot.TASK_ROW, R.string.tour_swipe_title, R.string.tour_swipe_body, TourGesture.SwipeLeft),
    NotesTourStep(1, TourSpot.BELL, R.string.tour_bell_title, R.string.tour_bell_body),
    NotesTourStep(2, TourSpot.tab("Groceries"), R.string.tour_groceries_title, R.string.tour_groceries_body),
    onAddWidget?.let { NotesTourStep(null, null, R.string.tour_widget_title, R.string.tour_widget_body) { AddWidgetButton(it) } },
    NotesTourStep(null, settingsTab, R.string.tour_settings_title, R.string.tour_settings_body),
).filter { it.module == null || it.module in modules }

@Composable
private fun AddWidgetButton(onClick: () -> Unit) {
    val haptic = rememberHaptics()
    FilledTonalButton(onClick = { haptic(HapticFeedbackType.Confirm); onClick() }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.Widgets, null, Modifier.size(18.dp))
        Text(stringResource(R.string.tour_widget_add), Modifier.padding(start = 8.dp))
    }
}

/**
 * A quick task typed letter by letter, and the reminder it reads appearing beside it, again and
 * again: what typing a date in a task does, without having to guess.
 */
@Composable
private fun TypingDemo(modifier: Modifier = Modifier) {
    val phrase = stringResource(R.string.tour_quick_demo)
    val locale = LocalConfiguration.current.locales[0]
    var typed by remember { mutableIntStateOf(0) }
    LaunchedEffect(phrase) {
        endless { while (true) {
            typed = 0
            delay(600)
            while (typed < phrase.length) { delay(60); typed++ }
            delay(2600)
        } }
    }
    val text = phrase.take(typed)
    val at = remember(text) { QuickDate.parse(text, LocalDateTime.now(), dayFirst = locale.country != "US").at }
    val blink = rememberInfiniteTransition(label = "caret")
    val caret by blink.animateFloat(1f, 0f, infiniteRepeatable(tween(530, easing = LinearEasing), RepeatMode.Reverse), label = "caretAlpha")
    val c = MaterialTheme.colorScheme
    // The whole line stays readable: the reminder it reads shows under it.
    Column(modifier.fillMaxWidth().clearAndSetSemantics { }) {
        Surface(shape = RoundedCornerShape(16.dp), color = c.surfaceContainerHighest, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Box(Modifier.padding(start = 1.dp).size(2.dp, 20.dp).graphicsLayer { alpha = caret }.background(c.primary))
            }
        }
        // Its place is kept while it's hidden: the card never changes height (its buttons
        // would move under the finger).
        val pill by animateFloatAsState(if (at != null && typed == phrase.length) 1f else 0f, tween(240), label = "pill")
        Surface(
            shape = CircleShape, color = c.secondaryContainer, contentColor = c.onSecondaryContainer,
            modifier = Modifier.padding(top = 8.dp).graphicsLayer { alpha = pill; scaleX = 0.7f + 0.3f * pill; scaleY = 0.7f + 0.3f * pill; transformOrigin = TransformOrigin(0f, 0.5f) },
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Alarm, null, Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                // Never empty, so the pill keeps its size while hidden.
                Text(quickDateLabel(at ?: LocalDateTime.now().plusDays(1).withHour(18).withMinute(0), locale), style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}
