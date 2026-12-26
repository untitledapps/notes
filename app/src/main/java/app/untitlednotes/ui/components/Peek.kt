package app.untitlednotes.ui.components

import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.tween
import androidx.activity.compose.PredictiveBackHandler
import app.untitlednotes.R

import androidx.compose.ui.res.stringResource

import androidx.compose.ui.semantics.contentDescription

import androidx.compose.ui.semantics.onClick

import androidx.compose.ui.semantics.semantics

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import kotlinx.coroutines.CoroutineScope
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalDensity

/**
 * Long-press "peek": the pressed item grows out of the list into a card in the
 * middle of the screen (Material container transform) with editable details,
 * over a blurred, dimmed background. Closing shrinks it back into the item.
 */
@Stable
class PeekState(private val scope: CoroutineScope) {
    var key by mutableStateOf<Any?>(null)
        private set
    internal var content by mutableStateOf<(@Composable () -> Unit)?>(null)
    internal var color by mutableStateOf(Color.Transparent)
    internal var corner by mutableStateOf(20.dp)
    internal var origin by mutableStateOf(Rect.Zero)
    /** The item was deleted from inside the peek: fade away instead of returning. */
    internal var gone by mutableStateOf(false)
    /** Layout handles of peekable items; their bounds are only computed when a peek opens or closes. */
    internal val sources = HashMap<Any, LayoutCoordinates>()
    private fun boundsOf(key: Any?): Rect? = sources[key]?.takeIf { it.isAttached }?.let { Rect(it.positionInRoot(), it.size.toSize()) }
    val progress = Animatable(0f)
    /** How far a back gesture pulls the card back, 0 to 1. */
    internal val pull = Animatable(0f)

    fun open(key: Any, color: Color, corner: Dp, content: @Composable () -> Unit) {
        sources.values.removeAll { !it.isAttached } // items gone from the lists since
        this.key = key
        this.color = color
        this.corner = corner
        this.origin = boundsOf(key) ?: Rect.Zero
        this.gone = false
        this.content = content
        scope.launch {
            pull.snapTo(0f)
            progress.snapTo(0f)
            progress.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 340f))
        }
    }

    fun close(deleted: Boolean = false) {
        if (content == null) return
        gone = deleted
        boundsOf(key)?.let { origin = it }
        letGo()
        scope.launch {
            progress.animateTo(0f, spring(dampingRatio = 1f, stiffness = if (deleted) 600f else 420f))
            content = null
            key = null
        }
    }

    /** The finger is up: what the gesture pulled comes back. */
    internal fun letGo() { scope.launch { pull.animateTo(0f, tween(200)) } }
}

val LocalPeek = staticCompositionLocalOf<PeekState?> { null }

@Composable
fun rememberPeekState(): PeekState {
    val scope = rememberCoroutineScope()
    return remember { PeekState(scope) }
}

/**
 * The card open when the screen turns comes back: [reopen] opens it again from its key. For the
 * keys that are [mine] only, each screen knowing its own. What the card saves is tied to the code
 * that made its content: make it in the same place when it's first opened and here.
 */
@Composable
fun ReopenPeek(mine: (String) -> Boolean, reopen: (PeekState, String) -> Unit) {
    val peek = LocalPeek.current ?: return
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(peek) {
        val key = open
        if (key != null && peek.key == null) {
            withFrameNanos { } // the screen is laid out: the card knows where it comes from
            reopen(peek, key)
        }
        snapshotFlow { peek.key }.collect { k -> open = (k as? String)?.takeIf(mine) }
    }
}

/** Marks a list item that can be peeked: remembers where it is and hides it while it's lifted out. */
@Composable
fun Modifier.peekSource(key: Any): Modifier {
    val peek = LocalPeek.current ?: return this
    return this
        .onPlaced { peek.sources[key] = it }
        .graphicsLayer { alpha = if (peek.key == key && !peek.gone) 0f else 1f }
}

/** Opens a peek on long press with the right haptic. */
@Composable
fun rememberPeekOpener(): (key: Any, color: Color, corner: Dp, content: @Composable () -> Unit) -> Unit {
    val peek = LocalPeek.current
    val haptic = rememberHaptics()
    return remember(peek, haptic) {
        { key, color, corner, content ->
            haptic(HapticFeedbackType.LongPress)
            peek?.open(key, color, corner, content)
        }
    }
}

@Composable
fun PeekHost(state: PeekState) {
    val content = state.content ?: return
    // Back by gesture: the card shrinks a little under the finger, then returns to its item.
    PredictiveBackHandler { events ->
        try {
            events.collect { state.pull.snapTo(it.progress) }
        } catch (e: CancellationException) {
            state.letGo()
            throw e
        }
        state.close()
    }
    val density = LocalDensity.current
    val top = WindowInsets.statusBars.getTop(density)
    val bottom = maxOf(WindowInsets.navigationBars.getBottom(density), WindowInsets.ime.getBottom(density))
    // On a turned screen, the navigation buttons and the camera are on the sides.
    val sides = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
    val left = sides.getLeft(density, LocalLayoutDirection.current)
    val right = sides.getRight(density, LocalLayoutDirection.current)
    val margin = with(density) { 16.dp.toPx() }
    val endCorner = with(density) { 32.dp.toPx() }
    val startCorner = with(density) { state.corner.toPx() }
    var cardRect by remember { mutableStateOf(Rect.Zero) }
    val closeLabel = stringResource(R.string.close)

    Box(Modifier.fillMaxSize()) {
        // Scrim: tap outside to close.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = state.progress.value.coerceIn(0f, 1f) * (1f - 0.35f * state.pull.value) }
                .background(Color.Black.copy(alpha = 0.42f))
                .pointerInput(Unit) { detectTapGestures { state.close() } }
                // A screen reader closes it from here too.
                .semantics { contentDescription = closeLabel; onClick { state.close(); true } },
        )
        Layout(
            content = {
                Box(
                    Modifier
                        .graphicsLayer { alpha = contentAlpha(state.progress.value) }
                        .pointerInput(Unit) { detectTapGestures { } }, // taps inside never close
                ) { content() }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val pull = state.pull.value
                    if (pull <= 0f || size.minDimension <= 0f) return@graphicsLayer
                    val c = cardRect.center
                    transformOrigin = TransformOrigin(c.x / size.width, c.y / size.height)
                    scaleX = 1f - 0.12f * pull
                    scaleY = scaleX
                }
                .drawWithContent {
                    val p = state.progress.value
                    val r = cardRect
                    val radius = lerp(startCorner, endCorner, p.coerceIn(0f, 1f))
                    val path = Path().apply { addRoundRect(RoundRect(r, CornerRadius(radius))) }
                    clipPath(path) {
                        // The color it grows from, only until the content covers it: left under
                        // an opaque card, it showed as a thin line of the opposite color along
                        // the smoothed edges.
                        if (contentAlpha(p) < 1f) {
                            drawRect(if (state.gone) state.color.copy(alpha = state.color.alpha * p.coerceIn(0f, 1f)) else state.color, r.topLeft, r.size)
                        }
                        this@drawWithContent.drawContent()
                    }
                },
        ) { measurables, constraints ->
            val width = (constraints.maxWidth - left - right - 2 * margin.toInt()).coerceAtLeast(0)
            val maxH = (constraints.maxHeight - top - bottom - 2 * margin).toInt().coerceAtLeast(0)
            val placeable = measurables.first().measure(Constraints(minWidth = width, maxWidth = width, maxHeight = maxH))
            // On whole pixels, like the content placed in it: no sliver of background on an edge.
            val target = Rect(
                Offset(
                    left + margin.toInt().toFloat(),
                    // At most to the bottom edge, at least below the status bar (wins on a tiny window).
                    state.origin.top.coerceAtMost(constraints.maxHeight - bottom - margin - placeable.height).coerceAtLeast(top + margin).roundToInt().toFloat(),
                ),
                Size(width.toFloat(), placeable.height.toFloat()),
            )
            layout(constraints.maxWidth, constraints.maxHeight) {
                val p = state.progress.value
                val from = if (state.gone || state.origin == Rect.Zero) {
                    // Deleted (or unknown origin): shrink into the middle of the card.
                    val c = target.center
                    Rect(c - Offset(target.width * 0.4f, target.height * 0.4f), c + Offset(target.width * 0.4f, target.height * 0.4f))
                } else state.origin
                // The spring's bounce moves the card but never makes it bigger than its content:
                // past the end, the edges would show the color it grew from.
                val r = lerp(from, target, p.coerceAtMost(1f)).let { grown ->
                    val shift = if (p > 1f) (target.topLeft - from.topLeft) * (p - 1f) else Offset.Zero
                    grown.translate(shift)
                }
                val x = r.left.roundToInt()
                val y = r.top.roundToInt()
                // The clip follows the content's pixels exactly.
                cardRect = Rect(Offset(x.toFloat(), y.toFloat()), r.size)
                placeable.placeRelativeWithLayer(x, y) {
                    if (state.gone) alpha = p.coerceIn(0f, 1f)
                }
            }
        }
    }
}

/** The card's content fades in over the second part of the opening. */
private fun contentAlpha(progress: Float): Float = ((progress - 0.3f) / 0.6f).coerceIn(0f, 1f)

/**
 * The inside of a panel: [content] above, its buttons ([actions]) below. When the card is
 * taller than the room left (a small screen, a large font, the keyboard up), the content
 * scrolls and the buttons stay whole at the bottom, instead of being squeezed to nothing.
 */
@Composable
fun PanelColumn(
    modifier: Modifier,
    spacing: Dp,
    content: @Composable ColumnScope.() -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
        actions()
    }
}
