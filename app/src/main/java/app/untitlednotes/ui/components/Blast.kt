package app.untitlednotes.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import app.untitlednotes.R
import app.untitlednotes.system.Sounds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.pow
import kotlin.random.Random

/**
 * Deletion feedback, calm but full screen: the screen dims, a sheet carrying
 * what was deleted slides down into a slot and comes out the other side as
 * paper strips that fall and fade, like a shredder. A small bar then says what
 * happened and offers Undo for a few seconds.
 */
@Stable
class BlastState(private val scope: CoroutineScope, val resources: Resources) {
    internal class Event(val title: String, val sheetText: String, val onUndo: (() -> Unit)?, val papers: List<Color>, val ink: Color?, val action: String? = null)

    internal var event by mutableStateOf<Event?>(null)
    /** True while the shredder plays (it blocks touches); afterwards only the bar stays. */
    internal var shredding by mutableStateOf(false)
    internal val drop = Animatable(0f)
    internal val feed = Animatable(0f)
    internal val fade = Animatable(0f)
    internal val bar = Animatable(0f)
    private var job: Job? = null

    /** Plays the shredder (always centered) with [title] in the bar and [subtitle] on the sheet. */
    fun show(
        title: String,
        subtitle: String? = null,
        onUndo: (() -> Unit)? = null,
        /** Sheet color: the deleted item's own color. */
        paper: Color? = null,
        ink: Color? = null,
        /** Several items deleted at once: the sheet blends all their colors (diagonal gradient). */
        papers: List<Color> = emptyList(),
    ) {
        job?.cancel()
        event = Event(title, subtitle?.takeIf { it.isNotBlank() } ?: title, onUndo, papers.distinct().ifEmpty { listOfNotNull(paper) }, ink)
        shredding = true
        job = scope.launch {
            drop.snapTo(0f); feed.snapTo(0f); fade.snapTo(0f); bar.snapTo(0f)
            drop.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 170f))
            launch { delay(400); bar.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 400f)) }
            Sounds.play(Sounds.Effect.Shred)
            feed.animateTo(1f, tween(1750, easing = FeedEasing))
            fade.animateTo(1f, tween(420, easing = LinearEasing))
            shredding = false
            delay(2600)
            bar.animateTo(0f, tween(220))
            event = null
        }
    }

    /**
     * Only the bar, no shredder: a change that deletes nothing ("All unchecked"), with Undo; or
     * something to know, whose button is [action] and runs [onUndo].
     */
    fun notice(title: String, action: String? = null, onUndo: (() -> Unit)? = null) {
        job?.cancel()
        event = Event(title, title, onUndo, emptyList(), null, action)
        shredding = false
        job = scope.launch {
            bar.snapTo(0f)
            bar.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 400f))
            delay(if (action == null) 3000 else 8000) // nothing the user just did: time to notice it and read
            bar.animateTo(0f, tween(220))
            event = null
        }
    }

    /** [show] with a title from the app's strings. */
    fun show(
        @StringRes title: Int,
        subtitle: String? = null,
        onUndo: (() -> Unit)? = null,
        paper: Color? = null,
        ink: Color? = null,
        papers: List<Color> = emptyList(),
    ) = show(resources.getString(title), subtitle, onUndo, paper, ink, papers)

    fun dismiss() {
        job?.cancel()
        job = scope.launch {
            launch { bar.animateTo(0f, tween(200)) }
            fade.animateTo(1f, tween(200))
            shredding = false
            event = null
        }
    }
}

val LocalBlast = staticCompositionLocalOf<BlastState?> { null }

@Composable
fun rememberBlastState(): BlastState {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    return remember { BlastState(scope, resources) }
}

private class Strip(val fall: Float, val tilt: Float, val drift: Float)

@Composable
fun BlastHost(state: BlastState) {
    val event = state.event ?: return
    val haptic = rememberHaptics()
    if (state.shredding) BackHandler { state.dismiss() }

    // A soft motor rumble while the sheet goes through.
    LaunchedEffect(event) {
        delay(520)
        while (state.feed.value < 0.97f && state.shredding) {
            haptic(HapticFeedbackType.SegmentFrequentTick)
            delay(120)
        }
    }

    val scheme = MaterialTheme.colorScheme
    val papers = event.papers.ifEmpty { listOf(scheme.surfaceContainerHighest) }
    val ink = event.ink ?: scheme.onSurface
    val line = ink.copy(alpha = 0.28f)
    val slot = scheme.onSurface
    val scrim = scheme.scrim
    val measurer = rememberTextMeasurer()
    val titleStyle = MaterialTheme.typography.titleMedium.copy(color = ink)
    // The sheet's text is laid out once per width, not on each frame of the animation.
    val measured = remember(event) { HashMap<Int, TextLayoutResult>(1) }
    val strips = remember(event) {
        val r = Random(event.hashCode())
        List(9) { Strip(0.6f + r.nextFloat() * 0.8f, r.nextFloat() * 2f - 1f, r.nextFloat() * 2f - 1f) }
    }

    Box(Modifier.fillMaxSize()) {
        if (state.shredding) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(event) { detectTapGestures { state.dismiss() } },
            ) {
                val drop = state.drop.value
                val feed = state.feed.value
                val visible = 1f - state.fade.value
                drawRect(scrim.copy(alpha = 0.38f * drop.coerceIn(0f, 1f) * visible))

                val sheetW = minOf(size.width * 0.62f, 300.dp.toPx())
                val sheetH = sheetW * 0.7f
                val left = (size.width - sheetW) / 2f
                val slotY = size.height * 0.56f
                val top = lerp(-sheetH - 40.dp.toPx(), slotY - sheetH * 0.96f, drop) + feed * sheetH * 1.05f
                val textWidth = (sheetW - 40.dp.toPx()).toInt().coerceAtLeast(1)
                val text = measured.getOrPut(textWidth) {
                    measurer.measure(
                        event.sheetText, titleStyle, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        constraints = Constraints(maxWidth = textWidth),
                    )
                }

                fun DrawScope.sheet(alpha: Float) {
                    val pad = 20.dp.toPx()
                    val brush = if (papers.size == 1) SolidColor(papers[0])
                    else Brush.linearGradient(papers, start = Offset(left, top), end = Offset(left + sheetW, top + sheetH))
                    drawRoundRect(brush, Offset(left, top), Size(sheetW, sheetH), CornerRadius(18.dp.toPx()), alpha = alpha)
                    drawText(text, topLeft = Offset(left + pad, top + pad), alpha = alpha)
                    // A few ruled lines so it reads as a sheet of paper.
                    var y = top + pad + text.size.height + 16.dp.toPx()
                    val widths = listOf(0.85f, 0.7f, 0.78f, 0.5f)
                    for (w in widths) {
                        if (y > top + sheetH - pad) break
                        drawRoundRect(line.copy(alpha = line.alpha * alpha), Offset(left + pad, y), Size((sheetW - 2 * pad) * w, 6.dp.toPx()), CornerRadius(3.dp.toPx()))
                        y += 16.dp.toPx()
                    }
                }

                // Part of the sheet still above the slot: intact.
                clipRect(0f, 0f, size.width, slotY) { sheet(visible) }

                // Part that went through: cut into strips that tilt, drift and fall.
                val stripW = sheetW / strips.size
                strips.forEachIndexed { i, s ->
                    val x0 = left + i * stripW
                    val fall = feed.pow(1.8f) * 70.dp.toPx() * s.fall
                    val spread = (i - (strips.size - 1) / 2f) * feed * 3.dp.toPx() + s.drift * feed * 4.dp.toPx()
                    withTransform({
                        translate(spread, fall)
                        rotate(s.tilt * 7f * feed, Offset(x0 + stripW / 2, slotY))
                    }) {
                        clipRect(x0 + 1.dp.toPx(), slotY, x0 + stripW - 1.dp.toPx(), size.height) {
                            sheet(visible * (1f - feed.pow(2f) * 0.85f))
                        }
                    }
                }

                // The slot itself.
                val slotW = sheetW + 48.dp.toPx()
                val slotH = 8.dp.toPx()
                drawRoundRect(
                    slot.copy(alpha = 0.9f * drop.coerceIn(0f, 1f) * visible),
                    Offset((size.width - slotW) / 2f, slotY - slotH / 2f), Size(slotW, slotH), CornerRadius(slotH / 2f),
                )
            }
        }

        // What happened + Undo.
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = scheme.inverseSurface,
            contentColor = scheme.inverseOnSurface,
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, end = 16.dp, bottom = 96.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val b = state.bar.value
                    alpha = b.coerceIn(0f, 1f)
                    translationY = (1f - b) * 32.dp.toPx()
                },
        ) {
            // A longer button goes under the text, which keeps the whole width.
            if (event.action != null) Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 16.dp, bottom = 4.dp)) {
                Text(event.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(end = 12.dp).semantics { liveRegion = LiveRegionMode.Polite })
                TextButton(onClick = { event.onUndo?.invoke(); state.dismiss() }, Modifier.align(Alignment.End)) { Text(event.action, color = scheme.inversePrimary) }
            } else Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(event.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, maxLines = 2, overflow = TextOverflow.Ellipsis)
                event.onUndo?.let { undo ->
                    TextButton(onClick = { undo(); haptic(HapticFeedbackType.Confirm); state.dismiss() }) {
                        Text(stringResource(R.string.undo), color = scheme.inversePrimary)
                    }
                } ?: Box(Modifier.padding(vertical = 22.dp))
            }
        }
    }
}

/*
 * Compose's CubicBezierEasing can throw "has no solution" for a fraction a hair below 1
 * (0.99999994, float rounding), which crashed the app when a tab change hit the last frame
 * of the shredder. The ends are pinned and any failure falls back to the plain fraction.
 */
private val feedCurve = CubicBezierEasing(0.35f, 0f, 0.65f, 1f)
private val FeedEasing = Easing { x ->
    when {
        x <= 0f -> 0f
        x >= 0.9999f -> 1f
        else -> runCatching { feedCurve.transform(x) }.getOrDefault(x)
    }
}
