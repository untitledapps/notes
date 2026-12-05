package app.untitlednotes.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Elastic edge: pulling sideways where there is nothing more (before the first
 * tab, past the last store, on a settings page) makes the content follow the
 * finger a little, with growing resistance, then spring back with a bounce.
 *
 * As a [NestedScrollConnection] it takes what a pager could not scroll; with
 * [pullBounce] it works on content that does not scroll sideways at all.
 */
@Stable
class EdgeBounce(
    private val scope: CoroutineScope,
    /** May the content be pulled to the right (finger moving right)? */
    private val canPullRight: () -> Boolean = { false },
    /** May the content be pulled to the left (finger moving left)? */
    private val canPullLeft: () -> Boolean = { false },
) : NestedScrollConnection {
    val offset = Animatable(0f)

    /** Applies a sideways finger move; returns how much of it was used. */
    fun pull(dx: Float): Float {
        val allowed = (dx > 0f && (canPullRight() || offset.value > 0f)) || (dx < 0f && (canPullLeft() || offset.value < 0f))
        if (!allowed) return 0f
        val pulled = (offset.value + dx * RESISTANCE).coerceIn(-MAX_PULL, MAX_PULL)
        scope.launch { offset.snapTo(pulled) }
        return dx
    }

    /** Springs back to rest with a bounce. */
    fun release() {
        if (offset.value != 0f) scope.launch { offset.animateTo(0f, spring(dampingRatio = 0.38f, stiffness = 380f)) }
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        if (source == NestedScrollSource.UserInput && available.x != 0f) Offset(pull(available.x), 0f) else Offset.Zero

    override suspend fun onPreFling(available: Velocity): Velocity {
        release()
        return Velocity.Zero
    }

    private companion object {
        const val RESISTANCE = 0.35f
        const val MAX_PULL = 220f
    }
}

@Composable
fun rememberEdgeBounce(canPullRight: () -> Boolean = { false }, canPullLeft: () -> Boolean = { false }): EdgeBounce {
    val scope = rememberCoroutineScope()
    return remember { EdgeBounce(scope, canPullRight, canPullLeft) }
}

/** For content that does not scroll sideways: drags it with the elastic edge. */
@Composable
fun Modifier.pullBounce(bounce: EdgeBounce): Modifier = draggable(
    rememberDraggableState { bounce.pull(it) },
    Orientation.Horizontal,
    onDragStopped = { bounce.release() },
)

/** Moves the content by the current pull ([factor] < 1 for things that should move less). */
fun Modifier.followBounce(bounce: EdgeBounce, factor: Float = 1f): Modifier =
    graphicsLayer { translationX = bounce.offset.value * factor }
