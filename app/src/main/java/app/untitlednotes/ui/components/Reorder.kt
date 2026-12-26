package app.untitlednotes.ui.components

import app.untitlednotes.R

import androidx.compose.ui.res.stringResource

import androidx.compose.ui.semantics.semantics

import androidx.compose.ui.semantics.customActions

import androidx.compose.ui.semantics.CustomAccessibilityAction

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.RoundedCornerShape

/** Drag-to-reorder for items of a LazyColumn, driven by a drag handle. */
@Stable
class ReorderState(
    private val list: LazyListState,
    private val scope: CoroutineScope,
    private val canMove: (Any) -> Boolean,
    private val onMove: (from: Any, to: Any) -> Unit,
    private val haptic: (HapticFeedbackType) -> Unit,
) {
    var dragging by mutableStateOf<Any?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set
    private val settle = Animatable(0f)
    private var settling: Job? = null

    fun start(key: Any) {
        // A new drag right after the last one: the old row's settle must not end this drag.
        settling?.cancel()
        dragging = key
        offset = 0f
        haptic(HapticFeedbackType.GestureThresholdActivate)
    }

    fun drag(dy: Float) {
        val key = dragging ?: return
        offset += dy
        val items = list.layoutInfo.visibleItemsInfo
        val current = items.firstOrNull { it.key == key } ?: return
        val top = current.offset + offset
        val bottom = top + current.size
        val target = items.firstOrNull {
            it.key != key && canMove(it.key) && if (offset > 0) {
                it.index > current.index && bottom > it.offset + it.size / 2
            } else {
                it.index < current.index && top < it.offset + it.size / 2
            }
        } ?: return
        onMove(key, target.key)
        // The item now sits in the target's slot: compensate so it stays under the finger.
        offset += if (offset > 0) -target.size.toFloat() else target.size.toFloat()
        haptic(HapticFeedbackType.SegmentFrequentTick)
    }

    /** Labels of the screen reader's "Move up" / "Move down" actions (set when remembered). */
    internal var upLabel = ""
    internal var downLabel = ""

    /** One step up (-1) or down (1), past items that can't move: a screen reader's way to reorder. */
    fun moveBy(key: Any, step: Int): Boolean {
        val items = list.layoutInfo.visibleItemsInfo
        val current = items.firstOrNull { it.key == key } ?: return false
        val target = (if (step < 0) items.filter { it.index < current.index }.asReversed() else items.filter { it.index > current.index })
            .firstOrNull { canMove(it.key) } ?: return false
        onMove(key, target.key)
        haptic(HapticFeedbackType.SegmentTick)
        return true
    }

    /** The screen reader's "Move up" / "Move down": put them on the node it focuses for that item. */
    fun actions(key: Any) = listOf(
        CustomAccessibilityAction(upLabel) { moveBy(key, -1) },
        CustomAccessibilityAction(downLabel) { moveBy(key, 1) },
    )

    fun end() {
        val start = offset
        settling = scope.launch {
            settle.snapTo(start)
            settle.animateTo(0f) { offset = value }
            dragging = null
        }
        haptic(HapticFeedbackType.GestureEnd)
    }
}

@Composable
fun rememberReorderState(
    list: LazyListState,
    canMove: (Any) -> Boolean,
    onMove: (from: Any, to: Any) -> Unit,
): ReorderState {
    val scope = rememberCoroutineScope()
    val haptic by rememberUpdatedState(rememberHaptics())
    val move by rememberUpdatedState(onMove)
    val can by rememberUpdatedState(canMove)
    val up = stringResource(R.string.move_up)
    val down = stringResource(R.string.move_down)
    return remember(list) { ReorderState(list, scope, { can(it) }, { a, b -> move(a, b) }, { haptic(it) }) }
        .apply { upLabel = up; downLabel = down }
}

/** Applies the lifted look to the dragged row and normal placement animation to the others. */
@Composable
fun Modifier.reorderable(scope: LazyItemScope, state: ReorderState, key: Any): Modifier =
    if (state.dragging == key) {
        zIndex(1f).graphicsLayer {
            translationY = state.offset
            scaleX = 1.03f; scaleY = 1.03f
            shadowElevation = 12.dp.toPx()
            shape = RoundedCornerShape(16.dp)
        }
    } else {
        with(scope) { this@reorderable.animateItem() }
    }

/** Put this on the drag handle icon of a row. */
fun Modifier.dragHandle(state: ReorderState, key: Any): Modifier = semantics(mergeDescendants = true) { customActions = state.actions(key) }.pointerInput(key) {
    detectDragGestures(
        onDragStart = { state.start(key) },
        onDragEnd = { state.end() },
        onDragCancel = { state.end() },
    ) { change, amount ->
        change.consume()
        state.drag(amount.y)
    }
}

/** Whole-row variant: long-press the row, then drag it (no handle needed). Its clickable part takes [ReorderState.actions]. */
fun Modifier.longPressDrag(state: ReorderState, key: Any): Modifier = pointerInput(key) {
    detectDragGesturesAfterLongPress(
        onDragStart = { state.start(key) },
        onDragEnd = { state.end() },
        onDragCancel = { state.end() },
    ) { change, amount ->
        change.consume()
        state.drag(amount.y)
    }
}
