package app.untitlednotes.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import app.untitlednotes.R
import kotlinx.coroutines.coroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.Stable
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.KeyframesSpec
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.foundation.clickable
import kotlinx.coroutines.launch
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * True while the page holding this content is the one on screen. The home tabs
 * are all composed ahead of time; this lets each one play its entrance only
 * when it actually appears.
 */
val LocalPageVisible = compositionLocalOf { true }

/**
 * Items slide up, grow slightly and fade in one after another the first time
 * their page appears. Only the first items animate (scrolling later stays
 * instant), and an item that started never gets cut mid-way.
 */
@Composable
fun Modifier.enterStagger(index: Int, enabled: Boolean = true): Modifier {
    // Decided once, when the item first appears: later changes never cut an animation.
    val animate = remember { enabled && index <= MAX_STAGGERED }
    if (!animate) return this
    val progress = remember { Animatable(0f) }
    val visible = LocalPageVisible.current
    val distance = with(LocalDensity.current) { 44.dp.toPx() }
    LaunchedEffect(visible) {
        if (visible && progress.value < 1f) {
            delay(60L + index * 45L)
            progress.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 230f))
        }
    }
    return graphicsLayer {
        alpha = progress.value.coerceIn(0f, 1f)
        translationY = (1f - progress.value) * distance
        val s = 0.96f + 0.04f * progress.value
        scaleX = s; scaleY = s
    }
}

private const val MAX_STAGGERED = 12

/**
 * Whether items composed now should play the entrance: true until a little
 * after the page first becomes visible, then false (new rows appear as is).
 */
@Composable
fun rememberEntrance(): Boolean {
    val visible = LocalPageVisible.current
    // Saved with the screen: coming back from Settings or a note does not replay it.
    var active by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(visible) {
        if (visible && active) { delay(1400); active = false }
    }
    return active
}

/** Text whose strike-through line is drawn progressively across every line. */
@Composable
fun StrikeText(
    text: String,
    struck: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    lineColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) = StrikeText(AnnotatedString(text), struck, style, modifier, color, lineColor)

/** [StrikeText] for text with tappable links. */
@Composable
fun StrikeText(
    text: AnnotatedString,
    struck: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    lineColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val progress by animateFloatAsState(
        if (struck) 1f else 0f,
        tween(if (struck) 380 else 220),
        label = "strike",
    )
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text,
        style = style,
        color = color,
        onTextLayout = { layout = it },
        modifier = modifier.drawWithContent {
            drawContent()
            val l = layout ?: return@drawWithContent
            if (progress <= 0f) return@drawWithContent
            val widths = (0 until l.lineCount).map { l.getLineRight(it) - l.getLineLeft(it) }
            var remaining = widths.sum() * progress
            for (i in 0 until l.lineCount) {
                if (remaining <= 0f) break
                val w = minOf(remaining, widths[i])
                val y = (l.getLineTop(i) + l.getLineBottom(i)) / 2f
                val x = l.getLineLeft(i)
                drawLine(lineColor, Offset(x, y), Offset(x + w, y), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                remaining -= w
            }
        },
    )
}

/** Calm, centered empty state with a gently floating icon. */
@Composable
fun EmptyState(icon: ImageVector, title: String, modifier: Modifier = Modifier, body: String? = null) {
    val t = rememberInfiniteTransition(label = "float")
    val y by t.animateFloat(-4f, 4f, infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "y")
    val r by t.animateFloat(-3f, 3f, infiniteRepeatable(tween(3100), RepeatMode.Reverse), label = "r")
    // On a short screen (or with a large font) it gets smaller, so the bottom button never covers it.
    val height = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val short = height < 720.dp
    // A very short screen (small phone, large text): just the words, the picture would push them under the button.
    val tiny = height < 600.dp
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = if (short) 16.dp else 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!tiny) Box(
            Modifier
                .graphicsLayer { translationY = y.dp.toPx(); rotationZ = r }
                .size(if (short) 72.dp else 96.dp)
                .clip(RoundedCornerShape(if (short) 24.dp else 32.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(if (short) 34.dp else 44.dp))
        }
        Text(title, style = if (short) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = if (tiny) 0.dp else if (short) 16.dp else 24.dp), textAlign = TextAlign.Center)
        if (body != null) Text(
            // Balanced lines: no word left alone on the last one.
            body, style = MaterialTheme.typography.bodyMedium.copy(lineBreak = LineBreak.Heading), color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp), textAlign = TextAlign.Center,
        )
    }
}

/**
 * The two taps of a delete button: the first arms it (a buzz, a shake, a 3 s countdown),
 * a second one within that time confirms. Without [requireConfirm], one tap confirms.
 */
@Stable
class TwoStep internal constructor(
    private val requireConfirm: () -> Boolean,
    private val onConfirm: () -> Unit,
    private val haptic: (HapticFeedbackType) -> Unit,
) {
    var armed by mutableStateOf(false)
        private set
    /** 1 → 0 while armed. */
    val countdown = Animatable(1f)
    val shake = Animatable(0f)

    fun tap() {
        if (armed || !requireConfirm()) {
            haptic(HapticFeedbackType.Confirm)
            armed = false
            onConfirm()
        } else {
            haptic(HapticFeedbackType.Reject)
            armed = true
        }
    }

    internal suspend fun runArmed() = coroutineScope {
        launch { shake.animateTo(0f, armedShake()) }
        countdown.snapTo(1f)
        countdown.animateTo(0f, tween(ARMED_MS, easing = LinearEasing))
        armed = false
    }
}

@Composable
fun rememberTwoStep(requireConfirm: Boolean, onConfirm: () -> Unit): TwoStep {
    val haptic by rememberUpdatedState(rememberHaptics())
    val confirm by rememberUpdatedState(requireConfirm)
    val action by rememberUpdatedState(onConfirm)
    val step = remember { TwoStep({ confirm }, { action() }, { haptic(it) }) }
    LaunchedEffect(step.armed) { if (step.armed) step.runArmed() }
    return step
}

/**
 * Destructive button that needs two taps. First tap: the pill grows, turns red,
 * shakes and shows a draining countdown. Second tap within 3 s confirms.
 */
@Composable
fun ConfirmDeleteButton(
    label: String,
    armedLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    requireConfirm: Boolean = true,
) {
    val step = rememberTwoStep(requireConfirm, onConfirm)
    val armed = step.armed
    val countdown = step.countdown
    val shake = step.shake

    val container by animateColorAsState(
        if (armed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "container",
    )
    val content by animateColorAsState(
        if (armed) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSecondaryContainer,
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "content",
    )
    val trackColor = content.copy(alpha = 0.25f)

    Surface(
        onClick = step::tap,
        shape = CircleShape,
        color = container,
        contentColor = content,
        modifier = modifier.graphicsLayer { translationX = shake.value.dp.toPx() },
    ) {
        Row(
            Modifier
                .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec())
                .drawBehind {
                    if (armed) {
                        // Countdown bar draining at the bottom of the pill.
                        val h = 3.dp.toPx()
                        drawRect(trackColor, Offset(0f, size.height - h), Size(size.width * countdown.value, h))
                    }
                }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconSwap(armed) { isArmed ->
                Icon(if (isArmed) Icons.Rounded.DeleteForever else Icons.Rounded.DeleteSweep, null, Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            AnimatedContent(
                armed,
                transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut() },
                label = "label",
            ) { isArmed ->
                Text(if (isArmed) armedLabel else label, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * Wraps a full page so the system back gesture shrinks and rounds it while the
 * user drags (Android predictive back), then calls [onBack].
 */
@Composable
fun PredictiveBackPage(onBack: () -> Unit, modifier: Modifier = Modifier, content: @Composable (Modifier) -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    var edgeLeft by remember { mutableStateOf(true) }
    PredictiveBackHandler { events ->
        try {
            events.collect { progress = it.progress; edgeLeft = it.swipeEdge == 0 }
            onBack()
        } catch (e: CancellationException) {
            progress = 0f
            throw e
        }
    }
    content(
        modifier.graphicsLayer {
            val s = 1f - 0.1f * progress
            scaleX = s; scaleY = s
            translationX = (if (edgeLeft) 1 else -1) * 24.dp.toPx() * progress
            transformOrigin = TransformOrigin(if (edgeLeft) 1f else 0f, 0.5f)
            shape = RoundedCornerShape((40 * progress).dp)
            clip = progress > 0f
        },
    )
}

/** Small "pop" when [trigger] becomes true (used for nav bar icons). */
@Composable
fun Modifier.popOn(trigger: Boolean): Modifier {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        if (trigger) {
            scale.snapTo(0.7f)
            scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
        }
    }
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

/**
 * Icon-sized two-step delete: the first tap turns it into a red disc that
 * shakes, with a ring draining for 3 s; a second tap within that time deletes.
 */
@Composable
fun ConfirmDeleteIconButton(onConfirm: () -> Unit, modifier: Modifier = Modifier, requireConfirm: Boolean = true, contentDescription: String = stringResource(R.string.delete)) {
    val step = rememberTwoStep(requireConfirm, onConfirm)
    val armed = step.armed
    val ring = step.countdown
    val shake = step.shake
    val disc by animateFloatAsState(if (armed) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "disc")
    val error = MaterialTheme.colorScheme.error
    val onError = MaterialTheme.colorScheme.onError
    val idle = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier
            .size(48.dp)
            .graphicsLayer { translationX = shake.value.dp.toPx() }
            .clip(CircleShape)
            .clickable(onClick = step::tap)
            .drawBehind {
                val r = size.minDimension / 2f - 4.dp.toPx()
                if (disc > 0f) drawCircle(error, r * disc)
                if (armed) {
                    val inset = 3.dp.toPx()
                    drawArc(
                        onError.copy(alpha = 0.85f), -90f, 360f * ring.value, false,
                        topLeft = Offset(center.x - r + inset, center.y - r + inset),
                        size = Size((r - inset) * 2, (r - inset) * 2),
                        style = Stroke(2.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        IconSwap(armed) { isArmed ->
            Icon(
                if (isArmed) Icons.Rounded.DeleteForever else Icons.Outlined.DeleteOutline,
                contentDescription,
                tint = if (isArmed) onError else idle,
                modifier = Modifier.size(if (isArmed) 20.dp else 24.dp),
            )
        }
    }
}

/**
 * Snappier page swipes: a page changes after ~10% of a drag (the default is 50%)
 * or a short flick, so a swipe is not cancelled and sent back halfway.
 */
@Composable
fun eagerPagerFling(state: PagerState) =
    PagerDefaults.flingBehavior(
        state = state,
        snapPositionalThreshold = 0.1f,
        snapAnimationSpec = spring(dampingRatio = 0.9f, stiffness = 420f),
    )

// region Shared motion: every element that does the same thing moves the same way.

/** How long a two-step button (Clear, delete, the bell's message) stays armed / open. */
const val ARMED_MS = 3000

/** The wiggle of a button that just changed state (Clear, delete, bell). */
fun armedShake(): KeyframesSpec<Float> = keyframes {
    durationMillis = 360
    -6f at 50; 6f at 110; -4f at 170; 3f at 230; -1f at 290; 0f at 360
}

/** Icon swap used everywhere (bell, delete, star, Clear): the new icon pops in where the old one shrinks away. */
@Composable
fun <T> IconSwap(target: T, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedContent(
        target,
        modifier,
        transitionSpec = {
            (scaleIn(spatial, initialScale = 0.4f) + fadeIn(effects)) togetherWith
                (scaleOut(effects, targetScale = 0.4f) + fadeOut(effects))
        },
        label = "iconSwap",
    ) { content(it) }
}

/** Same pop as [IconSwap], for something appearing on its own (AnimatedVisibility). */
@Composable
fun popIn(): EnterTransition =
    scaleIn(MaterialTheme.motionScheme.fastSpatialSpec(), initialScale = 0.4f) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec())

@Composable
fun popOut(): ExitTransition =
    scaleOut(MaterialTheme.motionScheme.fastEffectsSpec(), targetScale = 0.4f) + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())

/**
 * The favorite star: outlined in the usual icon color when off, filled in the note's
 * [color] when on, with the shared icon swap.
 */
@Composable
fun FavoriteStar(favorite: Boolean, color: Color, offColor: Color, modifier: Modifier = Modifier) {
    IconSwap(favorite, modifier) { on ->
        Icon(
            if (on) Icons.Rounded.Star else Icons.Rounded.StarOutline,
            if (on) stringResource(R.string.remove_favorite) else stringResource(R.string.add_favorite),
            tint = if (on) color else offColor,
        )
    }
}

// endregion
