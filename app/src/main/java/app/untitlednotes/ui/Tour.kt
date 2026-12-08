package app.untitlednotes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextOverflow
import app.untitlednotes.data.QuickDate
import app.untitlednotes.ui.tasks.quickDateLabel
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import app.untitlednotes.R
import app.untitlednotes.ui.components.glow
import app.untitlednotes.ui.components.glowColors
import app.untitlednotes.ui.components.rememberHaptics
import kotlin.math.roundToInt

/**
 * The guided tour: a few steps, each lighting up one thing on screen with a word on what it does.
 * Offered once after the first launch, replayed from Settings › About. [step] is the step shown
 * (null: no tour); [targets] are where the things to light up are, kept by [tourTarget].
 */
object Tour {
    var step by mutableStateOf<Int?>(null)
    val targets = mutableStateMapOf<String, Rect>()

    /** Key in [app.untitlednotes.data.AppSettings.seenHints] once the tour has been offered. */
    const val SEEN = "tour"

    const val NAV = "nav"
    const val NOTES_ADD = "notes-add"
    const val QUICK_TASK = "quick-task"
    const val TASK_ROW = "task-row"
    const val BELL = "bell"
    fun tab(name: String) = "tab-$name"
}

/** Marks this as something the tour can light up, under [key]; forgotten when it leaves the screen. */
fun Modifier.tourTarget(key: String): Modifier = this then TourTargetElement(key)

private data class TourTargetElement(val key: String) : ModifierNodeElement<TourTargetNode>() {
    override fun create() = TourTargetNode(key)
    override fun update(node: TourTargetNode) {
        if (node.key != key) { Tour.targets.remove(node.key); node.key = key }
    }
    override fun InspectorInfo.inspectableProperties() { name = "tourTarget"; properties["key"] = key }
}

private class TourTargetNode(var key: String) : Modifier.Node(), GlobalPositionAwareModifierNode {
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        Tour.targets[key] = coordinates.boundsInRoot()
    }
    override fun onDetach() { Tour.targets.remove(key) }
}

/** What a step adds to its card: a demo, a gesture to try, a button. */
enum class TourExtra { None, QuickDemo, Swipe, Widget }

/**
 * One step: the tab it happens on ([module], null for any), what it lights up ([target], null:
 * nothing, the card alone) and what it says.
 */
class TourStep(val module: Int?, val target: String?, @StringRes val title: Int, @StringRes val body: Int, val extra: TourExtra = TourExtra.None)

/** The steps, without those of the modules turned off (and the widget one if the launcher can't pin). */
fun tourSteps(modules: List<Int>, settingsTab: String, canPinWidget: Boolean): List<TourStep> = listOf(
    TourStep(null, Tour.NAV, R.string.tour_nav_title, R.string.tour_nav_body),
    TourStep(0, Tour.NOTES_ADD, R.string.tour_note_title, R.string.tour_note_body),
    TourStep(1, Tour.QUICK_TASK, R.string.tour_quick_title, R.string.tour_quick_body, TourExtra.QuickDemo),
    TourStep(1, Tour.TASK_ROW, R.string.tour_swipe_title, R.string.tour_swipe_body, TourExtra.Swipe),
    TourStep(1, Tour.BELL, R.string.tour_bell_title, R.string.tour_bell_body),
    TourStep(2, Tour.tab("Groceries"), R.string.tour_groceries_title, R.string.tour_groceries_body),
    TourStep(null, null, R.string.tour_widget_title, R.string.tour_widget_body, TourExtra.Widget),
    TourStep(null, settingsTab, R.string.tour_settings_title, R.string.tour_settings_body),
).filter { (it.module == null || it.module in modules) && (it.extra != TourExtra.Widget || canPinWidget) }

/** "Take the tour?", once after the first launch. Either answer is final: the tour stays in Settings. */
@Composable
fun TourInvite(onStart: () -> Unit, onDecline: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        icon = { Icon(Icons.Rounded.Explore, null) },
        title = { Text(stringResource(R.string.tour_invite_title)) },
        text = { Text(stringResource(R.string.tour_invite_body)) },
        confirmButton = { Button(onClick = onStart) { Text(stringResource(R.string.tour_start)) } },
        dismissButton = { TextButton(onClick = onDecline) { Text(stringResource(R.string.tour_decline)) } },
    )
}

/**
 * The screen dimmed but for a hole round the step's target, ringed by the app's glow, and a card
 * that says what it is. On the same page the hole glides from one target to the next; while the
 * tour changes page ([moving]) the hole and the card fade out, and come back on the new target
 * once the page has settled. Without a target on screen the card shows alone in the middle.
 * Taps on the dimmed screen do nothing, except in the hole of a step where a gesture is to be
 * tried ([TourExtra.Swipe]).
 */
@Composable
fun TourOverlay(
    steps: List<TourStep>,
    index: Int,
    moving: Boolean,
    onNext: () -> Unit,
    onEnd: () -> Unit,
    onAction: () -> Unit = {},
) {
    val step = steps[index]
    val density = LocalDensity.current
    val haptic = rememberHaptics()
    var origin by remember { mutableStateOf(Offset.Zero) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val pad = with(density) { 6.dp.toPx() }
    val bounds = step.target?.let { Tour.targets[it] }?.translate(-origin)
    // A target on a page off screen has empty bounds (clipped away): not on screen.
    val onScreen = bounds != null && area != IntSize.Zero && bounds.width > 1f && bounds.height > 1f &&
        bounds.top >= -1f && bounds.bottom <= area.height + 1f && bounds.left >= -1f && bounds.right <= area.width + 1f
    // A little room round the target, but never past the screen's edges (the bottom bar).
    val found = bounds?.inflate(pad)?.let { Rect(it.left.coerceAtLeast(0f), it.top.coerceAtLeast(0f), it.right.coerceAtMost(area.width.toFloat()), it.bottom.coerceAtMost(area.height.toFloat())) }
    // Where the step points. Once its card has shown, the hole and the card stay put for the
    // rest of the step: a task being swiped, a bell being tapped, never drag them along.
    val live = if (onScreen) found else null
    var locked by remember(index) { mutableStateOf<Rect?>(null) }
    val goal = locked ?: live
    val lit = goal != null && !moving

    // The hole: closes in on its target as it fades in; fades out in place (while the page
    // changes, or on a step that points at nothing). Hidden, it jumps to where it goes next;
    // shown, it glides there.
    val hole = animateFloatAsState(if (lit) 1f else 0f, if (lit) TourMotion.holeIn else TourMotion.out, label = "hole")
    val spot = remember { Animatable(Rect.Zero, Rect.VectorConverter) }
    val glide = MaterialTheme.motionScheme.slowSpatialSpec<Rect>()
    LaunchedEffect(goal, moving) {
        if (moving || goal == null) return@LaunchedEffect
        if (hole.value < 0.05f || spot.value.isEmpty) spot.snapTo(goal) else spot.animateTo(goal, glide)
    }
    val growPx = with(density) { 20.dp.toPx() }
    val shownSpot = if (lit) spot.value.inflate((1f - hole.value) * growPx) else spot.value
    val corner = with(density) { min(shownSpot.height.toDp() / 2, 24.dp) }

    // The card shows once the hole is where it goes. What it says and where it stands stay as
    // they are while it fades out, and change only once it's gone: it never grows, shrinks or
    // slides in sight, it comes back in its new place with its new words.
    val settled = !moving && (goal == null || spot.value == goal)
    var shownIndex by remember { mutableIntStateOf(index) }
    var shownGoal by remember { mutableStateOf(goal) }
    val upToDate = shownIndex == index && shownGoal == goal
    val visible = settled && upToDate
    val card by animateFloatAsState(if (visible) 1f else 0f, if (visible) TourMotion.cardIn else TourMotion.out, label = "card")
    val gone = card == 0f
    LaunchedEffect(settled, gone, index, goal) {
        if (settled && gone) { shownIndex = index; shownGoal = goal }
    }
    LaunchedEffect(card == 1f) { if (card == 1f && goal != null) locked = goal }
    val r = shownGoal
    val shownOnScreen = r != null
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fade.animateTo(1f, TourMotion.enter) }
    val turning = rememberInfiniteTransition(label = "tour")
    val spin by turning.animateFloat(0f, 360f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "spin")
    val scrim = MaterialTheme.colorScheme.scrim.copy(alpha = 0.62f)
    val colors = glowColors()
    BackHandler(onBack = onEnd)
    // A gesture to try: the hole lets the finger through.
    val tryIt = step.extra == TourExtra.Swipe && lit

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot(); area = it.size }
            .graphicsLayer { alpha = fade.value },
    ) {
        if (tryIt) {
            // Four blocks round the hole: the finger only reaches the app through it.
            val h = spot.value
            with(density) {
                Box(Modifier.fillMaxWidth().height(h.top.coerceAtLeast(0f).toDp()).blockTouches())
                Box(Modifier.offset { IntOffset(0, h.bottom.roundToInt()) }.fillMaxWidth().height((area.height - h.bottom).coerceAtLeast(0f).toDp()).blockTouches())
                Box(Modifier.offset { IntOffset(0, h.top.roundToInt()) }.size(h.left.coerceAtLeast(0f).toDp(), h.height.toDp()).blockTouches())
                Box(Modifier.offset { IntOffset(h.right.roundToInt(), h.top.roundToInt()) }.size((area.width - h.right).coerceAtLeast(0f).toDp(), h.height.toDp()).blockTouches())
            }
        } else {
            Box(Modifier.fillMaxSize().blockTouches())
        }
        Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
            drawRect(scrim)
            if (hole.value > 0.01f && !shownSpot.isEmpty) {
                // DstOut, not Clear: Clear ignores the alpha, so the hole popped instead of fading.
                drawRoundRect(Color.Black, shownSpot.topLeft, shownSpot.size, CornerRadius(corner.toPx()), alpha = hole.value, blendMode = BlendMode.DstOut)
            }
        }
        if (hole.value > 0.01f && !shownSpot.isEmpty) {
            with(density) {
                Box(
                    Modifier
                        .offset { IntOffset(shownSpot.left.roundToInt(), shownSpot.top.roundToInt()) }
                        .size(shownSpot.width.toDp(), shownSpot.height.toDp())
                        .graphicsLayer { alpha = hole.value }
                        .glow(colors, { 1f }, { spin }, corner = corner),
                ) {
                    if (tryIt) SwipeHint(shownSpot.width.toDp())
                }
            }
        }

        // The card goes under the target when it is in the top half, above it otherwise.
        val below = r == null || r.center.y < area.height / 2f
        // Never under the status bar or the gesture bar.
        val gap = 16.dp
        val topBar = with(density) { WindowInsets.statusBars.getTop(this).toDp() } + 8.dp
        val bottomBar = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() } + 8.dp
        val top = maxOf(with(density) { (r?.bottom ?: 0f).toDp() } + gap, topBar)
        val bottom = maxOf(with(density) { (area.height - (r?.top ?: 0f)).toDp() } + gap, bottomBar)
        val place = when {
            !shownOnScreen -> Modifier.align(Alignment.Center)
            below -> Modifier.align(Alignment.TopCenter).padding(top = top)
            else -> Modifier.align(Alignment.BottomCenter).padding(bottom = bottom)
        }
        val last = shownIndex == steps.lastIndex
        val paneTitle = stringResource(R.string.tour_step, shownIndex + 1, steps.size)
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = 8.dp,
            modifier = place
                .padding(horizontal = 16.dp)
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .graphicsLayer { alpha = card }
                // The last card glows: the tour is done.
                .then(if (last) Modifier.glow(colors, { card }, { spin }, corner = 28.dp) else Modifier)
                // Hidden between two steps: its buttons can't be hit by accident meanwhile.
                .then(if (card < 0.5f) Modifier.swallowTouches() else Modifier)
                .semantics { this.paneTitle = paneTitle },
        ) {
            run {
                val i = shownIndex.coerceIn(steps.indices)
                val s = steps[i]
                val end = i == steps.lastIndex
                // Read out by TalkBack as each step comes.
                Column(Modifier.padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 10.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                    Text(stringResource(s.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = 8.dp))
                    Text(
                        stringResource(s.body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, end = 8.dp),
                    )
                    if (s.extra == TourExtra.QuickDemo) TypingDemo(Modifier.padding(top = 12.dp, end = 8.dp))
                    if (s.extra == TourExtra.Widget) {
                        FilledTonalButton(
                            onClick = { haptic(HapticFeedbackType.Confirm); onAction() },
                            modifier = Modifier.padding(top = 12.dp, end = 8.dp).fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Widgets, null, Modifier.size(18.dp))
                            Text(stringResource(R.string.tour_widget_add), Modifier.padding(start = 8.dp))
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Dots(i, steps.size)
                        Spacer(Modifier.weight(1f))
                        if (!end) TextButton(onClick = onEnd) { Text(stringResource(R.string.tour_skip)) }
                        Button(onClick = {
                            haptic(if (end) HapticFeedbackType.Confirm else HapticFeedbackType.SegmentTick)
                            if (end) onEnd() else onNext()
                        }) { Text(stringResource(if (end) R.string.tour_done else R.string.tour_next)) }
                    }
                }
            }
        }
    }
}

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/**
 * Every timing of the tour, in one place. Anything leaving fades out quickly and in place;
 * anything arriving takes its time, decelerating; the page in between slides slower than a tap
 * on a tab, so the eye follows.
 */
private object TourMotion {
    /** Hole, card: out, quickly and without moving. */
    val out = tween<Float>(140, easing = LinearEasing)
    /** The hole closing in on its target. */
    val holeIn = tween<Float>(420, easing = EmphasizedDecelerate)
    /** The card, once the hole is in place. */
    val cardIn = tween<Float>(260, easing = EmphasizedDecelerate)
    /** The whole tour coming up over the app. */
    val enter = tween<Float>(300)
    /** The page change; the card has gone out first. */
    val page = tween<Float>(650, easing = EmphasizedDecelerate)
    const val PAGE_DELAY_MS = 160L
}

/** The page change of the tour, for the pager. */
val TourPageSpec get() = TourMotion.page
const val TOUR_PAGE_DELAY_MS = TourMotion.PAGE_DELAY_MS

/**
 * Takes every touch that lands here, so the app under it gets nothing. It consumes nothing
 * though: a finger always moves a little, and a consumed move cancels the card's buttons.
 */
private fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        do { val event = awaitPointerEvent() } while (event.changes.any { it.pressed })
    }
}

/** Takes every touch before what is inside gets it: the hidden card's buttons can't be pressed. */
private fun Modifier.swallowTouches(): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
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
        while (true) {
            typed = 0
            delay(600)
            while (typed < phrase.length) { delay(60); typed++ }
            delay(2600)
        }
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

/** Where the tour is: a dot per step, the current one stretched. */
@Composable
private fun Dots(current: Int, count: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val width by animateDpAsState(if (i == current) 18.dp else 6.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "dot")
            Box(
                Modifier
                    .size(width, 6.dp)
                    .clip(CircleShape)
                    .background(if (i == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            )
        }
    }
}

/** A finger sliding from right to left over the lit task, again and again: the swipe to check it off. */
@Composable
private fun SwipeHint(width: Dp) {
    val loop = rememberInfiniteTransition(label = "swipeHint")
    val travel = (width - 120.dp).coerceAtLeast(40.dp)
    val x by loop.animateFloat(
        0f, 1f,
        infiniteRepeatable(
            keyframes {
                durationMillis = 2200
                0f at 0
                0f at 300
                1f at 1300 using FastOutSlowInEasing
                1f at 2200
            },
            RepeatMode.Restart,
        ),
        label = "x",
    )
    val alpha by loop.animateFloat(
        0f, 0f,
        infiniteRepeatable(
            keyframes {
                durationMillis = 2200
                0f at 0
                1f at 300
                1f at 1300
                0f at 1700
                0f at 2200
            },
        ),
        label = "alpha",
    )
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        // Drawn only, never touched: a Surface would take the finger that lands on it, and the
        // task under it would not get the swipe.
        Box(
            Modifier
                .padding(end = 32.dp)
                .graphicsLayer {
                    translationX = -x * travel.toPx(); this.alpha = alpha
                    shadowElevation = 4.dp.toPx(); shape = CircleShape; clip = true
                }
                .size(40.dp)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.TouchApp, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
    }
}
