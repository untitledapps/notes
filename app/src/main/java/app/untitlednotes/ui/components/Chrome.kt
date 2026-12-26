package app.untitlednotes.ui.components

import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.TextAutoSize
import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.width
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.delay
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color

/**
 * Bottom navigation geometry shared with the tabs: lists reserve [listPadding]
 * so nothing hides behind the bar; FABs lift by [fabLift] which follows the
 * bar as it slides away on scroll.
 */
@Stable
class BottomChrome(val listPadding: Dp, private val lift: () -> Dp) {
    val fabLift: Dp get() = lift()
}

val LocalBottomChrome = staticCompositionLocalOf { BottomChrome(0.dp) { 0.dp } }

/** Moves a FAB so it rides above the (possibly hiding) navigation bar. */
@Composable
fun Modifier.fabLift(): Modifier {
    val chrome = LocalBottomChrome.current
    return graphicsLayer { translationY = -chrome.fabLift.toPx() }
}

/**
 * Fills the status bar area with the page color (plus a short fade) so
 * scrolled content never shows under the clock and icons. No title, no bar.
 */
@Composable
fun StatusBarScrim(modifier: Modifier = Modifier) {
    val surface = MaterialTheme.colorScheme.surface
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(surface))
        Box(
            Modifier.fillMaxWidth().height(12.dp)
                .background(Brush.verticalGradient(listOf(surface, surface.copy(alpha = 0f)))),
        )
    }
}

/** Top padding for lists so their first item starts below the status bar. */
@Composable
fun statusBarTop(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

/**
 * Big display title placed as the first list item, with the screen actions on
 * its right. It scrolls away with the content: nothing stays pinned on top.
 */
@Composable
fun BigTitle(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    /** Done / total (0…1): a wavy bar before the count, waving while something is left. */
    progress: Float? = null,
    /** The count in a tonal pill (Notes). */
    pill: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    // The actions sit beside the title only: the count below gets the full width, so
    // "1 Item to buy" stays on one line on a small screen or with a large font.
    Column(modifier.fillMaxWidth().padding(start = 8.dp, top = 12.dp, bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            // One line, never cut mid-word: with large text and a narrow screen, it shrinks to fit beside the buttons.
            val style = MaterialTheme.typography.displaySmall
            Text(
                title, style = style, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = style.fontSize),
            )
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onSurfaceVariant,
            ) { Row(content = actions) }
        }
        run {
            if (subtitle != null) {
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (progress != null) {
                        WavyCount(progress)
                        Spacer(Modifier.width(12.dp))
                    }
                    if (pill) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) { RollingText(subtitle, Modifier.padding(horizontal = 12.dp, vertical = 4.dp), color = MaterialTheme.colorScheme.onSecondaryContainer) }
                    } else {
                        RollingText(subtitle)
                    }
                }
            }
        }
    }
}

private val firstNumber = Regex("""\d+""")

/**
 * Text whose change rolls like a counter: "3 tasks left" -> "2 tasks left" slides down,
 * a bigger number slides up. Used for the counts under the big titles.
 */
@Composable
fun RollingText(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    AnimatedContent(
        text,
        transitionSpec = {
            val from = firstNumber.find(initialState)?.value?.toIntOrNull() ?: 0
            val to = firstNumber.find(targetState)?.value?.toIntOrNull() ?: 0
            val up = to >= from
            ((slideInVertically { if (up) it else -it } + fadeIn()) togetherWith
                (slideOutVertically { if (up) -it else it } + fadeOut()))
                .using(SizeTransform(clip = true))
        },
        modifier = modifier,
        label = "rolling",
    ) { value ->
        Text(value, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

private const val WAVE_MS = 1600L
private const val RESAMPLE_MS = 1000L

/**
 * Material 3 Expressive wavy bar for "done / total" under a title: it fills as things get
 * done, waving for a moment each time the count changes, then lies flat.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WavyCount(progress: Float) {
    val shown by animateFloatAsState(
        progress.coerceIn(0f, 1f),
        WavyProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "wavyCount",
    )
    // Waves only for a moment when the count changes, then lies flat.
    var first by remember { mutableStateOf(true) }
    var moving by remember { mutableStateOf(false) }
    LaunchedEffect(progress) {
        if (first) { first = false; return@LaunchedEffect }
        moving = true
        delay(WAVE_MS)
        moving = false
    }
    // Only 0 (flat) or 1 (wave): the indicator animates between them itself. It ignores a new
    // amplitude while that animation runs, so the final value is read again once it is over;
    // otherwise the bar can stay stuck waving.
    val target = rememberUpdatedState(if (moving && progress < 1f) 1f else 0f)
    val resample = remember { mutableIntStateOf(0) }
    LaunchedEffect(target.value) {
        delay(RESAMPLE_MS)
        resample.intValue++
    }
    // No dot at the end of the track, and no lone dot for the done part at 0: the round cap of
    // an empty bar stays drawn otherwise.
    val done = MaterialTheme.colorScheme.primary
    LinearWavyProgressIndicator(
        progress = { shown },
        color = if (shown > 0.005f) done else Color.Transparent,
        stopSize = 0.dp,
        amplitude = { resample.intValue; target.value },
        modifier = Modifier.width(112.dp),
    )
}
