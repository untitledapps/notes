package app.untitlednotes.ui.tasks

import app.untitlednotes.data.withStep
import app.untitlednotes.data.updateStep
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.background
import androidx.compose.runtime.key
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Checklist
import app.untitlednotes.markdown.Links
import app.untitlednotes.data.QuickDate
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.material.icons.outlined.AlarmOff
import androidx.compose.foundation.BorderStroke
import java.time.format.TextStyle
import java.time.DayOfWeek
import app.untitlednotes.data.withReminder
import app.untitlednotes.data.RepeatUnit
import app.untitlednotes.data.Repeat
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Remove
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.untitlednotes.R
import app.untitlednotes.ui.components.popOut
import app.untitlednotes.ui.components.popIn
import app.untitlednotes.ui.components.ARMED_MS
import app.untitlednotes.ui.components.armedShake
import app.untitlednotes.ui.components.IconSwap
import app.untitlednotes.ui.components.AddFab
import app.untitlednotes.ui.components.addFabColor
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.SweepGradientShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.drop
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledIconButton
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.ui.platform.LocalContext
import app.untitlednotes.system.Reliability
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import java.time.ZoneOffset
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import app.untitlednotes.data.AppViewModel
import app.untitlednotes.data.TaskItem
import app.untitlednotes.system.Sounds
import app.untitlednotes.ui.components.AccentPicker
import app.untitlednotes.ui.components.BigTitle
import app.untitlednotes.ui.components.CheckCircle
import app.untitlednotes.ui.components.ConfirmDeleteButton
import app.untitlednotes.ui.components.EmptyState
import app.untitlednotes.ui.components.LocalBlast
import app.untitlednotes.ui.components.LocalBottomChrome
import app.untitlednotes.ui.components.LocalPeek
import app.untitlednotes.ui.components.StrikeText
import app.untitlednotes.ui.components.enterStagger
import app.untitlednotes.ui.components.fabLift
import app.untitlednotes.ui.components.peekSource
import app.untitlednotes.ui.components.rememberEntrance
import app.untitlednotes.ui.components.rememberHaptics
import app.untitlednotes.ui.components.rememberPeekOpener
import app.untitlednotes.ui.components.ReorderState
import app.untitlednotes.ui.components.ConfettiBurst
import app.untitlednotes.ui.components.SectionHeader
import app.untitlednotes.ui.components.LabelHeader
import app.untitlednotes.ui.components.LabelPicker
import app.untitlednotes.ui.components.LabelPills
import app.untitlednotes.data.AppStore
import app.untitlednotes.data.groupByFirstTag
import app.untitlednotes.ui.components.Burst
import app.untitlednotes.ui.theme.shades
import androidx.compose.ui.layout.positionInRoot
import app.untitlednotes.ui.theme.swatch
import androidx.compose.runtime.mutableIntStateOf
import app.untitlednotes.ui.components.longPressDrag
import app.untitlednotes.ui.components.rememberReorderState
import app.untitlednotes.ui.components.reorderable
import app.untitlednotes.ui.components.statusBarTop
import app.untitlednotes.ui.theme.Accent
import app.untitlednotes.ui.theme.colors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import android.graphics.Matrix
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import app.untitlednotes.ui.AddRequest
import app.untitlednotes.ui.components.LocalPageVisible

private val TaskShape = RoundedCornerShape(20.dp)
private const val FAB_KEY = "fab-new-task"

@Composable
fun TasksScreen(vm: AppViewModel) {
    val list = rememberLazyListState()
    // "+" on a Tasks widget: back to the top, where the quick field takes it (see QuickAdd).
    LaunchedEffect(AddRequest.tab) {
        if (AddRequest.tab == 1) list.animateScrollToItem(0)
    }
    val reorder = rememberReorderState(list, canMove = { key -> vm.activeTasks.any { it.id == key } }, onMove = vm::moveTask)
    var completedExpanded by rememberSaveable { mutableStateOf(true) }
    val entrance = rememberEntrance()
    val blast = LocalBlast.current
    val active = vm.activeTasks
    val done = vm.completedTasks
    // Confetti from the check box of every task completed, in shades of the task's color.
    var burst by remember { mutableStateOf<Burst?>(null) }
    var screenOrigin by remember { mutableStateOf(Offset.Zero) }
    val themeColor = MaterialTheme.colorScheme.primary
    val celebrate: (TaskItem, Offset) -> Unit = { task, at ->
        burst = Burst((burst?.id ?: 0) + 1, at - screenOrigin, task.accent.shades(themeColor))
    }
    val peek = LocalPeek.current
    val openPeek = rememberPeekOpener()
    val expandedFab by remember { derivedStateOf { list.firstVisibleItemIndex == 0 } }
    // Colors of the completed tasks, for the shredder sheet when they are cleared together.
    val doneColors = done.map { it.accent.colors() }

    val focus = LocalFocusManager.current
    var quickBounds by remember { mutableStateOf(Rect.Zero) }
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { screenOrigin = it.positionInRoot() }
            // The quick task field lets go of the keyboard on a tap on an empty spot,
            // or as soon as the list is scrolled or the page swiped.
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (quickBounds.contains(down.position + screenOrigin)) return@awaitEachGesture
                    val slop = viewConfiguration.touchSlop
                    while (true) {
                        val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (!change.isConsumed) focus.clearFocus() // nothing used the tap: empty spot
                            break
                        }
                        if ((change.position - down.position).getDistance() > slop) {
                            focus.clearFocus()
                            break
                        }
                    }
                }
            },
    ) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = list,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusBarTop(), bottom = LocalBottomChrome.current.listPadding + 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "title") {
                BigTitle(
                    stringResource(R.string.tab_tasks),
                    subtitle = if (active.isEmpty() && done.isEmpty()) stringResource(R.string.no_tasks) else if (active.isEmpty()) stringResource(R.string.nothing_left) else pluralStringResource(R.plurals.tasks_left, active.size, active.size),
                    progress = (active.size + done.size).takeIf { it > 0 }?.let { done.size.toFloat() / it },
                ) {
                    NotificationToggle(vm)
                }
            }
            item(key = "quick-add", contentType = "quick-add") { QuickAdd(vm, Modifier.padding(bottom = 4.dp).onGloballyPositioned { quickBounds = it.boundsInRoot() }) }
            if (vm.tasks.isEmpty()) {
                item(key = "empty") {
                    EmptyState(Icons.Outlined.TaskAlt, stringResource(R.string.all_clear))
                }
            }
            // Tasks to do, grouped by label: unlabeled first, then a header per label.
            var start = 0
            groupByFirstTag(active, vm.allTags) { it.tags }.forEach { (tag, tasks) ->
                if (tag != null) {
                    item(key = "h-${tag.lowercase()}", contentType = "label") {
                        LabelHeader(vm.label(tag), Modifier.animateItem())
                    }
                }
                val offset = start
                itemsIndexed(tasks, key = { _, t -> t.id }, contentType = { _, _ -> "task" }) { i, task ->
                    TaskRow(task, vm, Modifier.reorderable(this, reorder, task.id).enterStagger(i + offset, entrance), reorder, onComplete = { celebrate(task, it) })
                }
                start += tasks.size
            }
            if (done.isNotEmpty()) {
                item(key = "completed-header") {
                    val rotation by animateFloatAsState(
                        if (completedExpanded) 0f else -90f,
                        MaterialTheme.motionScheme.defaultSpatialSpec(), label = "chevron",
                    )
                    Row(
                        Modifier.animateItem().fillMaxWidth().padding(top = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { completedExpanded = !completedExpanded }
                                .padding(horizontal = 8.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.ExpandMore, null, Modifier.rotate(rotation), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.completed_count, done.size), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        ConfirmDeleteButton(
                            label = stringResource(R.string.clear),
                            armedLabel = stringResource(R.string.tap_again_to_delete),
                            onConfirm = {
                                val removed = vm.clearCompletedTasks()
                                blast?.show(
                                    blast.resources.getQuantityString(R.plurals.tasks_moved_to_trash, removed.size, removed.size),
                                    removed.joinToString(", ") { it.text },
                                    onUndo = { vm.restoreTasks(removed) },
                                    papers = doneColors.map { it.container },
                                    ink = doneColors.firstOrNull()?.onContainer,
                                )
                            },
                            requireConfirm = false,
                        )
                    }
                }
                if (completedExpanded) {
                    itemsIndexed(done, key = { _, t -> t.id }, contentType = { _, _ -> "task" }) { _, task -> TaskRow(task, vm, Modifier.animateItem()) }
                }
            }
        }

        ConfettiBurst(burst)

        // The + button grows into the new task form (container transform).
        val fabColor = addFabColor
        AddFab(
            stringResource(R.string.new_task),
            expanded = expandedFab,
            open = peek?.key == FAB_KEY,
            onClick = {
                openPeek(FAB_KEY, fabColor, 16.dp) {
                    AddTaskPanel(vm, onClose = { peek?.close() })
                }
            },
            modifier = Modifier.align(Alignment.BottomEnd).fabLift().padding(16.dp).peekSource(FAB_KEY),
        )
    }
}

private val reminderFormat = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm")

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskRow(
    task: TaskItem,
    vm: AppViewModel,
    modifier: Modifier = Modifier,
    reorder: ReorderState? = null,
    /** Called with the check box position (root coordinates) when the task gets completed. */
    onComplete: (Offset) -> Unit = {},
) {
    var checkCenter by remember { mutableStateOf(Offset.Zero) }
    val c = task.accent.colors()
    val openPeek = rememberPeekOpener()
    val haptic = rememberHaptics()
    var showSteps by rememberSaveable(task.id) { mutableStateOf(false) }
    // Show the check + strike first, then move the row once the animation reads well.
    // Keyed on the reminder too: a repeating task stays to do, due on its next date.
    var shownDone by remember(task.id, task.done, task.reminder) { mutableStateOf(task.done) }
    var pending by remember(task.id, task.done, task.reminder) { mutableStateOf(false) }
    val contentAlpha by animateFloatAsState(if (shownDone) 0.6f else 1f, label = "alpha")
    val toggle = {
        if (!pending) {
            pending = true
            if (!shownDone) {
                Sounds.play(Sounds.Effect.TaskDone)
                onComplete(checkCenter)
            } else {
                Sounds.play(Sounds.Effect.TaskUndone)
            }
            shownDone = !shownDone
            // In the store's scope: the change still happens if the row leaves the screen meanwhile.
            vm.scope.launch { delay(420); vm.toggleTask(task.id) }
        }
    }

    Surface(
        shape = TaskShape,
        color = c.container,
        contentColor = c.onContainer,
        modifier = modifier
            .peekSource("task-${task.id}")
            // Long-press and drag to reorder the tasks to do.
            .then(if (reorder != null) Modifier.longPressDrag(reorder, task.id) else Modifier),
    ) {
        Column {
            Row(
                Modifier
                    // Tap the row to see / edit it; the circle completes it.
                    .clickable { openPeek("task-${task.id}", c.container, 20.dp) { TaskPeek(vm, task.id) } }
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckCircle(shownDone, c.strong, { toggle() }, Modifier.onGloballyPositioned { checkCenter = it.boundsInRoot().center }, label = task.text)
                Column(Modifier.weight(1f).padding(vertical = 6.dp).graphicsLayer { alpha = contentAlpha }) {
                    StrikeText(remember(task.text, c.strong) { Links.linkify(task.text, c.strong) }, shownDone, MaterialTheme.typography.bodyLarge, lineColor = c.onContainer.copy(alpha = 0.7f))
                    if (task.detail.isNotBlank()) {
                        Text(remember(task.detail, c.strong) { Links.linkify(task.detail, c.strong) }, style = MaterialTheme.typography.labelLarge, color = c.strong)
                    }
                    // Its other labels (the first one is the group header).
                    LabelPills(vm.labelsOf(task.tags).drop(1), Modifier.padding(top = 4.dp))
                    val stepsDone = task.steps.count { it.done }
                    if (task.reminder != null || task.steps.isNotEmpty()) {
                        Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (task.steps.isNotEmpty()) {
                                val progress = stringResource(R.string.steps_done, stepsDone, task.steps.size)
                                Icon(Icons.Rounded.Checklist, null, Modifier.size(14.dp), tint = c.strong)
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "$stepsDone/${task.steps.size}",
                                    style = MaterialTheme.typography.labelMedium, color = c.onContainer.copy(alpha = 0.75f),
                                    modifier = Modifier.semantics { contentDescription = progress },
                                )
                                if (task.reminder != null) Spacer(Modifier.width(10.dp))
                            }
                            task.reminder?.let {
                                Icon(Icons.Rounded.Alarm, null, Modifier.size(14.dp), tint = c.strong)
                                Spacer(Modifier.width(4.dp))
                                Text(it.format(reminderFormat), style = MaterialTheme.typography.labelMedium, color = c.onContainer.copy(alpha = 0.75f))
                                task.repeat?.let { r ->
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Rounded.Repeat, stringResource(R.string.repeats, repeatLabel(r)), Modifier.size(14.dp), tint = c.strong)
                                }
                            }
                        }
                    }
                    if (task.steps.isNotEmpty()) {
                        val fraction by animateFloatAsState(stepsDone.toFloat() / task.steps.size, label = "steps")
                        AnimatedVisibility(!showSteps) {
                            Box(Modifier.padding(top = 8.dp).fillMaxWidth(0.6f).height(3.dp).clip(CircleShape).background(c.onContainer.copy(alpha = 0.15f))) {
                                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(c.strong))
                            }
                        }
                    }
                }
                if (task.steps.isNotEmpty()) {
                    val turn by animateFloatAsState(if (showSteps) 180f else 0f, label = "chevron")
                    IconButton(onClick = { haptic(HapticFeedbackType.SegmentTick); showSteps = !showSteps }) {
                        Icon(
                            Icons.Rounded.ExpandMore,
                            stringResource(if (showSteps) R.string.hide_steps else R.string.show_steps),
                            Modifier.rotate(turn), tint = c.onContainer.copy(alpha = 0.7f),
                        )
                    }
                }
            }
            // Unfolded: the steps check off right here, without opening the task.
            AnimatedVisibility(showSteps) {
                Column(Modifier.padding(start = 48.dp, end = 16.dp, bottom = 10.dp)) {
                    task.steps.forEach { s ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .toggleable(s.done, role = Role.Checkbox) { on ->
                                    haptic(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                                    vm.updateTask(task.id) { it.updateStep(s.id) { st -> st.copy(done = on) } }
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(if (s.done) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, null, Modifier.size(18.dp), tint = c.strong)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                s.text, style = MaterialTheme.typography.bodyMedium,
                                color = if (s.done) c.onContainer.copy(alpha = 0.55f) else c.onContainer,
                                textDecoration = if (s.done) TextDecoration.LineThrough else null,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Long-press card: edit everything about a task in place. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskPeek(vm: AppViewModel, id: Long) {
    val peek = LocalPeek.current ?: return
    val blast = LocalBlast.current
    val haptic = rememberHaptics()
    val task = vm.tasks.firstOrNull { it.id == id } ?: return
    val c = task.accent.colors()
    var text by remember { mutableStateOf(task.text) }
    var detail by remember { mutableStateOf(task.detail) }
    var pickReminder by remember { mutableStateOf(false) }
    if (pickReminder) {
        ReminderPicker(task.reminder, onDismiss = { pickReminder = false }) { at ->
            pickReminder = false
            vm.updateTask(id) { it.withReminder(at) }
        }
    }

    Surface(color = c.container, contentColor = c.onContainer) {
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 20.dp, top = 12.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CheckCircle(task.done, c.strong, {
                    Sounds.play(if (task.done) Sounds.Effect.TaskUndone else Sounds.Effect.TaskDone)
                    vm.toggleTask(id)
                }, label = task.text)
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    BasicTextField(
                        text, { text = it; vm.updateTask(id) { t -> t.copy(text = it) } },
                        textStyle = MaterialTheme.typography.titleLarge.copy(color = c.onContainer),
                        cursorBrush = SolidColor(c.strong),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    BasicTextField(
                        detail, { detail = it; vm.updateTask(id) { t -> t.copy(detail = it) } },
                        textStyle = MaterialTheme.typography.labelLarge.copy(color = c.strong),
                        cursorBrush = SolidColor(c.strong),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        decorationBox = { inner ->
                            if (detail.isEmpty()) Text(stringResource(R.string.add_short_note), style = MaterialTheme.typography.labelLarge, color = c.onContainer.copy(alpha = 0.45f))
                            inner()
                        },
                    )
                }
            }
            StepsEditor(task, c.strong, c.onContainer) { f -> vm.updateTask(id, f) }
            Column(Modifier.padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LabelPicker(vm, task.tags, { t -> vm.updateTask(id) { it.copy(tags = t) } })
                AccentPicker(task.accent, { a -> vm.updateTask(id) { it.copy(accent = a) } })
                ReminderChips(
                    task.reminder,
                    onChange = { at -> vm.updateTask(id) { it.withReminder(at) } },
                    onPick = { pickReminder = true },
                    repeat = task.repeat,
                    onRepeat = { r -> vm.updateTask(id) { it.copy(repeat = r) } },
                    colors = FilterChipDefaults.filterChipColors(
                        labelColor = c.onContainer, iconColor = c.onContainer,
                        selectedContainerColor = c.strong, selectedLabelColor = c.container, selectedLeadingIconColor = c.container,
                    ),
                )
            }
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                ConfirmDeleteButton(
                    label = stringResource(R.string.delete),
                    armedLabel = stringResource(R.string.tap_again),
                    requireConfirm = false,
                    onConfirm = {
                        val removed = vm.deleteTask(id)
                        peek.close(deleted = true)
                        blast?.show(R.string.moved_to_trash, removed.firstOrNull()?.text, onUndo = { vm.restoreTasks(removed) }, paper = c.container, ink = c.onContainer)
                    },
                )
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { haptic(HapticFeedbackType.Confirm); peek.close() },
                    colors = ButtonDefaults.buttonColors(containerColor = c.strong, contentColor = c.container),
                ) { Text(stringResource(R.string.done)) }
            }
        }
    }
}

/** The steps of a task in its card: check, rename, remove, and a line to add more. */
@Composable
private fun StepsEditor(task: TaskItem, strong: Color, ink: Color, update: ((TaskItem) -> TaskItem) -> Unit) {
    val haptic = rememberHaptics()
    Column {
        task.steps.forEach { s ->
            key(s.id) {
                var text by remember { mutableStateOf(s.text) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        haptic(if (s.done) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                        update { t -> t.updateStep(s.id) { it.copy(done = !it.done) } }
                    }) {
                        Icon(if (s.done) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, s.text, Modifier.size(20.dp), tint = strong)
                    }
                    BasicTextField(
                        text, { v -> text = v; update { t -> t.updateStep(s.id) { it.copy(text = v) } } },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = if (s.done) ink.copy(alpha = 0.55f) else ink,
                            textDecoration = if (s.done) TextDecoration.LineThrough else null,
                        ),
                        cursorBrush = SolidColor(strong),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { update { t -> t.copy(steps = t.steps.filter { it.id != s.id }) } }) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.remove_step), Modifier.size(18.dp), tint = ink.copy(alpha = 0.6f))
                    }
                }
            }
        }
        var new by remember { mutableStateOf("") }
        fun addStep() {
            if (new.isBlank()) return
            haptic(HapticFeedbackType.Confirm)
            update { it.withStep(new) }
            new = ""
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Add, null, Modifier.size(20.dp), tint = strong)
            }
            BasicTextField(
                new, { new = it },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = ink),
                cursorBrush = SolidColor(strong),
                singleLine = true,
                // Enter adds it and stays on the line, for the next one.
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { addStep() }),
                modifier = Modifier.weight(1f).onFocusChanged { if (!it.isFocused) addStep() },
                decorationBox = { inner ->
                    if (new.isEmpty()) Text(stringResource(R.string.add_step), style = MaterialTheme.typography.bodyLarge, color = ink.copy(alpha = 0.45f))
                    inner()
                },
            )
        }
    }
}

/**
 * The reminder choices of a task: a few presets (those still ahead today), and "Pick…" for any
 * day and time, which shows the chosen one. With a reminder set, "Repeat" makes it come back.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderChips(
    reminder: LocalDateTime?,
    onChange: (LocalDateTime?) -> Unit,
    onPick: () -> Unit,
    repeat: Repeat?,
    onRepeat: (Repeat?) -> Unit,
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors(),
) {
    var editRepeat by remember { mutableStateOf(false) }
    if (editRepeat && reminder != null) {
        RepeatDialog(repeat, reminder, onDismiss = { editRepeat = false }) { onRepeat(it); editRepeat = false }
    }
    val now = LocalDateTime.now()
    val presets = ReminderPreset.entries.map { it to it.at() }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // "This evening" after 7 pm would be a reminder that never rings: left out.
        presets.filter { (_, at) -> at.isAfter(now) || at == reminder }.forEach { (p, at) ->
            val selected = reminder == at
            FilterChip(
                selected = selected,
                onClick = { onChange(if (selected) null else at) },
                label = { Text(stringResource(p.label)) },
                // Always an icon (same width selected or not): no jump when toggling.
                leadingIcon = { Icon(if (selected) Icons.Rounded.Check else Icons.Outlined.Alarm, null, Modifier.size(18.dp)) },
                colors = colors,
            )
        }
        val custom = reminder != null && presets.none { it.second == reminder }
        FilterChip(
            selected = custom,
            onClick = onPick,
            label = { Text(if (custom && reminder != null) reminder.format(reminderFormat) else stringResource(R.string.pick)) },
            leadingIcon = { Icon(Icons.Outlined.Event, null, Modifier.size(18.dp)) },
            colors = colors,
        )
        if (reminder != null) {
            FilterChip(
                selected = repeat != null,
                onClick = { editRepeat = true },
                label = { Text(repeat?.let { repeatLabel(it) } ?: stringResource(R.string.repeat)) },
                leadingIcon = { Icon(Icons.Rounded.Repeat, null, Modifier.size(18.dp)) },
                colors = colors,
            )
        }
    }
}

/** "Every day", "Every 2 weeks · Mon, Thu"… */
@Composable
internal fun repeatLabel(r: Repeat): String {
    val n = r.every
    if (r.fromDone) {
        val plural = when (r.unit) {
            RepeatUnit.Day -> R.plurals.after_done_days
            RepeatUnit.Week -> R.plurals.after_done_weeks
            RepeatUnit.Month -> R.plurals.after_done_months
            RepeatUnit.Year -> R.plurals.after_done_years
        }
        return pluralStringResource(plural, n, n)
    }
    val base = when (r.unit) {
        RepeatUnit.Day -> if (n == 1) stringResource(R.string.every_day) else stringResource(R.string.every_n_days, n)
        RepeatUnit.Week -> if (n == 1) stringResource(R.string.every_week) else stringResource(R.string.every_n_weeks, n)
        RepeatUnit.Month -> if (n == 1) stringResource(R.string.every_month) else stringResource(R.string.every_n_months, n)
        RepeatUnit.Year -> if (n == 1) stringResource(R.string.every_year) else stringResource(R.string.every_n_years, n)
    }
    if (r.unit != RepeatUnit.Week || r.days.isEmpty()) return base
    val locale = LocalConfiguration.current.locales[0]
    return base + " · " + r.days.sorted().joinToString(", ") { DayOfWeek.of(it).getDisplayName(TextStyle.SHORT, locale) }
}

/**
 * How often a task comes back: never, or every N days, weeks (on chosen days), months or years.
 * Counted from [anchor], the reminder's date and time.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RepeatDialog(initial: Repeat?, anchor: LocalDateTime, onDismiss: () -> Unit, onSet: (Repeat?) -> Unit) {
    val haptic = rememberHaptics()
    var unit by remember { mutableStateOf(initial?.unit) }
    var every by remember { mutableIntStateOf(initial?.every ?: 1) }
    var days by remember { mutableStateOf(initial?.days?.ifEmpty { null } ?: setOf(anchor.dayOfWeek.value)) }
    var fromDone by remember { mutableStateOf(initial?.fromDone ?: false) }
    val locale = LocalConfiguration.current.locales[0]
    val choice = unit?.let { Repeat(it, every, if (it == RepeatUnit.Week && !fromDone) days else emptySet(), anchor, fromDone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Repeat, null) },
        title = { Text(stringResource(R.string.repeat)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        null to R.string.repeat_never,
                        RepeatUnit.Day to R.string.repeat_daily,
                        RepeatUnit.Week to R.string.repeat_weekly,
                        RepeatUnit.Month to R.string.repeat_monthly,
                        RepeatUnit.Year to R.string.repeat_yearly,
                    ).forEach { (u, label) ->
                        FilterChip(
                            selected = unit == u,
                            onClick = { haptic(HapticFeedbackType.SegmentTick); unit = u },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }
                if (choice != null) {
                    // Every N: the interval, with what it reads like.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { every-- }, enabled = every > 1) { Icon(Icons.Rounded.Remove, stringResource(R.string.less)) }
                        Text(
                            repeatLabel(choice.copy(days = emptySet())),
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { every++ }, enabled = every < 99) { Icon(Icons.Rounded.Add, stringResource(R.string.more)) }
                    }
                    // From the planned date (bins every Tuesday), or from when it's done (plants).
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(false to R.string.repeat_on_schedule, true to R.string.repeat_from_done).forEach { (v, label) ->
                            FilterChip(
                                selected = fromDone == v,
                                onClick = { haptic(HapticFeedbackType.SegmentTick); fromDone = v },
                                label = { Text(stringResource(label)) },
                            )
                        }
                    }
                    if (unit == RepeatUnit.Week && !fromDone) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            (1..7).forEach { d ->
                                val on = d in days
                                FilterChip(
                                    selected = on,
                                    // At least one day stays chosen.
                                    onClick = { if (!on || days.size > 1) days = if (on) days - d else days + d },
                                    label = { Text(DayOfWeek.of(d).getDisplayName(TextStyle.SHORT, locale)) },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSet(choice) }) { Text(stringResource(R.string.apply)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private enum class ReminderPreset(@StringRes val label: Int, val at: () -> LocalDateTime) {
    Evening(R.string.reminder_this_evening, { LocalDate.now().atTime(LocalTime.of(19, 0)) }),
    Tomorrow(R.string.reminder_tomorrow, { LocalDate.now().plusDays(1).atTime(LocalTime.of(9, 0)) }),
    NextWeek(R.string.reminder_next_week, { LocalDate.now().plusWeeks(1).atTime(LocalTime.of(9, 0)) }),
}

/** Full "new task" form, grown out of the + button (see the FAB in [TasksScreen]). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTaskPanel(store: AppStore, onClose: () -> Unit) {
    val defaultAccent = store.settings.defaultTaskAccent
    val haptic = rememberHaptics()
    var text by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var accent by remember { mutableStateOf(defaultAccent) }
    var reminder by remember { mutableStateOf<LocalDateTime?>(null) }
    var repeat by remember { mutableStateOf<Repeat?>(null) }
    // A repeat counts from the reminder, and goes with it.
    fun setReminder(at: LocalDateTime?) {
        reminder = at
        repeat = if (at == null) null else repeat?.copy(anchor = at)
    }
    var tags by remember { mutableStateOf(emptyList<String>()) }
    var pickReminder by remember { mutableStateOf(false) }
    if (pickReminder) {
        ReminderPicker(reminder, onDismiss = { pickReminder = false }) { setReminder(it); pickReminder = false }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val preview = accent.colors()

    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.new_task), style = MaterialTheme.typography.titleLarge, color = if (accent.isNone) MaterialTheme.colorScheme.onSurface else preview.strong)
            fun add() {
                if (text.isBlank()) return
                haptic(HapticFeedbackType.Confirm)
                store.addTask(text, detail, accent, reminder, tags, repeat)
                onClose()
            }
            OutlinedTextField(
                text, { text = it }, Modifier.fillMaxWidth().focusRequester(focus),
                placeholder = { Text(stringResource(R.string.new_task_placeholder)) }, singleLine = true,
                // The keyboard can hide the buttons below: its Enter key adds the task too.
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
            )
            OutlinedTextField(
                detail, { detail = it }, Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.short_note_optional)) }, singleLine = true,
            )
            Text(stringResource(R.string.color), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AccentPicker(accent, { accent = it })
            Text(stringResource(R.string.labels), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LabelPicker(store, tags, { tags = it })
            Text(stringResource(R.string.reminder), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ReminderChips(reminder, onChange = ::setReminder, onPick = { pickReminder = true }, repeat = repeat, onRepeat = { repeat = it })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onClose) { Text(stringResource(R.string.cancel)) }
                Spacer(Modifier.width(8.dp))
                Button(onClick = ::add, enabled = text.isNotBlank()) { Text(stringResource(R.string.add_task)) }
            }
        }
    }
}

/** Any day and time: a date picker, then a time picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderPicker(initial: LocalDateTime?, onDismiss: () -> Unit, onPick: (LocalDateTime) -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    val start = initial ?: LocalDate.now().plusDays(1).atTime(9, 0)
    val today = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val dateState = rememberDatePickerState(
        initialSelectedDateMillis = start.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= today
        },
    )
    val timeState = rememberTimePickerState(start.hour, start.minute, is24Hour = true)
    if (step == 0) {
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = { TextButton(onClick = { step = 1 }, enabled = dateState.selectedDateMillis != null) { Text(stringResource(R.string.next)) } },
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(dateState) }
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.time)) },
            text = { TimePicker(timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val millis = dateState.selectedDateMillis ?: return@TextButton
                    val day = LocalDate.ofEpochDay(millis / 86_400_000L)
                    onPick(day.atTime(timeState.hour, timeState.minute))
                }) { Text(stringResource(R.string.set_reminder)) }
            },
            dismissButton = { TextButton(onClick = { step = 0 }) { Text(stringResource(R.string.back)) } },
        )
    }
}

/**
 * Bell in the Tasks header: shows / hides the persistent task notification (asking for the
 * notification permission the first time if needed). Toggling it grows the button into a pill in the theme color
 * (like Clear in Completed): the icon swaps, the pill wiggles, says what happened and drains
 * a short bar, then folds back into the bell. Tapping the open pill flips it back.
 */
@Composable
private fun NotificationToggle(vm: AppViewModel) {
    val context = LocalContext.current
    val haptic = rememberHaptics()
    val on = vm.settings.persistentNotification
    // Bumped on every toggle: restarts the open / wiggle / countdown sequence.
    var shown by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(false) }
    val countdown = remember { Animatable(1f) }
    val shake = remember { Animatable(0f) }
    LaunchedEffect(shown) {
        if (shown == 0) return@LaunchedEffect
        open = true
        countdown.snapTo(1f)
        shake.animateTo(0f, armedShake())
        countdown.animateTo(0f, tween(ARMED_MS, easing = LinearEasing))
        open = false
    }
    fun set(v: Boolean) {
        haptic(if (v) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        vm.updateSettings { it.copy(persistentNotification = v) }
        shown++
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) set(true) else Reliability.openNotificationSettings(context)
    }
    val colors = MaterialTheme.colorScheme
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val container by animateColorAsState(
        when {
            open && on -> colors.primary
            open -> colors.secondaryContainer
            on -> colors.primaryContainer
            else -> Color.Transparent
        },
        effects, label = "bellContainer",
    )
    val content by animateColorAsState(
        when {
            open && on -> colors.onPrimary
            open -> colors.onSecondaryContainer
            on -> colors.onPrimaryContainer
            else -> colors.onSurfaceVariant
        },
        effects, label = "bellContent",
    )
    val track = content.copy(alpha = 0.3f)
    val stateText = stringResource(if (on) R.string.bell_on else R.string.bell_off)
    // The header keeps the bell's size: the open pill grows to the left over the title's free
    // space, so the count beside the title never wraps.
    Box(Modifier.size(48.dp), contentAlignment = Alignment.CenterEnd) {
    Surface(
        onClick = {
            val v = !on
            when {
                !v || Reliability.notificationsAllowed(context) -> set(v)
                Reliability.canAskForNotifications -> ask.launch(Reliability.NOTIFICATION_PERMISSION)
                else -> Reliability.openNotificationSettings(context)
            }
        },
        shape = CircleShape,
        color = container,
        contentColor = content,
        modifier = Modifier
            .wrapContentWidth(Alignment.End, unbounded = true)
            .graphicsLayer { translationX = shake.value.dp.toPx() }
            .semantics { stateDescription = stateText },
    ) {
        Row(
            Modifier
                .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec())
                .drawBehind {
                    if (open) {
                        val h = 3.dp.toPx()
                        drawRect(track, Offset(0f, size.height - h), Size(size.width * countdown.value, h))
                    }
                }
                .heightIn(min = 40.dp)
                .padding(horizontal = if (open) 14.dp else 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconSwap(on) { isOn ->
                Icon(
                    if (isOn) Icons.Rounded.NotificationsActive else Icons.Outlined.NotificationsNone,
                    if (isOn) stringResource(R.string.hide_task_notification) else stringResource(R.string.show_task_notification),
                    Modifier.size(24.dp),
                )
            }
            if (open) {
                Spacer(Modifier.width(8.dp))
                Text(
                    if (on) stringResource(R.string.pinned_to_notifications) else stringResource(R.string.notification_off),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
            }
        }
    }
    }
}

/**
 * Quick add: type and press Enter (or +) to add a task with the default color.
 * The field keeps focus so several tasks can be added in a row; the + button at
 * the bottom still opens the full form (note, color, reminder).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickAdd(vm: AppViewModel, modifier: Modifier = Modifier) {
    val haptic = rememberHaptics()
    var text by rememberSaveable { mutableStateOf("") }
    // "+" on a Tasks widget: the field takes the focus (and the keyboard opens).
    val requester = remember { FocusRequester() }
    // Waits for the Tasks page to be the one shown (the app may still be switching to it).
    val shown = LocalPageVisible.current
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(AddRequest.tab, shown) {
        if (AddRequest.tab == 1 && shown) {
            delay(450)
            requester.requestFocus()
            keyboard?.show()
            AddRequest.tab = null
        }
    }
    // A date in the text ("demain 18h", "friday 6pm") becomes the reminder; tapping the pill drops it.
    val locale = LocalConfiguration.current.locales[0]
    val parsed = remember(text) { QuickDate.parse(text, LocalDateTime.now(), dayFirst = locale.country != "US") }
    var dateDropped by remember(parsed.at) { mutableStateOf(false) }
    val reminder = parsed.at?.takeUnless { dateDropped }
    fun add() {
        if (text.isBlank()) return
        haptic(HapticFeedbackType.Confirm)
        if (reminder != null && parsed.text.isNotBlank()) vm.addTask(parsed.text, "", vm.settings.defaultTaskAccent, reminder)
        else vm.addTask(text, "", vm.settings.defaultTaskAccent, null)
        text = ""
    }
    // Focus lights the field up: a glow in the theme colors runs around its border.
    var focused by remember { mutableStateOf(false) }
    val glow by animateFloatAsState(if (focused) 1f else 0f, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "glow")
    val spin = remember { Animatable(0f) }
    LaunchedEffect(focused) {
        if (focused) while (true) {
            spin.animateTo(spin.value + 360f, tween(2800, easing = LinearEasing))
        }
    }
    // Closing the keyboard (back gesture) leaves the field too.
    val focus = LocalFocusManager.current
    val imeVisible by rememberUpdatedState(WindowInsets.isImeVisible)
    LaunchedEffect(Unit) {
        snapshotFlow { imeVisible }.drop(1).collect { if (!it) focus.clearFocus() }
    }
    val c = MaterialTheme.colorScheme
    val ring = listOf(c.primary, c.tertiary, c.secondary, c.primary.copy(alpha = 0.2f), c.primary)
    Surface(
        shape = CircleShape,
        color = lerp(c.surfaceContainerHigh, c.primaryContainer, glow * 0.3f),
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .drawWithCache {
                val mid = size.center
                val shader = SweepGradientShader(mid, ring)
                val brush = ShaderBrush(shader)
                val turn = Matrix()
                val radius = CornerRadius(size.height / 2)
                val thin = 2.dp.toPx()
                val wide = 7.dp.toPx()
                onDrawWithContent {
                    drawContent()
                    if (glow > 0f) {
                        turn.setRotate(spin.value, mid.x, mid.y)
                        shader.setLocalMatrix(turn)
                        // A soft halo under a crisp line, both following the turning colors.
                        drawRoundRect(brush, Offset(wide / 2, wide / 2), Size(size.width - wide, size.height - wide), radius, alpha = glow * 0.22f, style = Stroke(wide))
                        drawRoundRect(brush, Offset(thin / 2, thin / 2), Size(size.width - thin, size.height - thin), radius, alpha = glow, style = Stroke(thin))
                    }
                }
            },
    ) {
        Row(Modifier.padding(start = 20.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
                modifier = Modifier.weight(1f).focusRequester(requester).onFocusChanged { focused = it.isFocused },
                decorationBox = { inner ->
                    if (text.isEmpty()) Text(stringResource(R.string.quick_task), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    inner()
                },
            )
            parsed.at?.let { at ->
                val label = quickDateLabel(at, locale)
                val description = if (dateDropped) stringResource(R.string.quick_reminder_dropped, label) else stringResource(R.string.quick_reminder, label)
                Surface(
                    onClick = { haptic(HapticFeedbackType.SegmentTick); dateDropped = !dateDropped },
                    shape = CircleShape,
                    color = if (dateDropped) Color.Transparent else c.secondaryContainer,
                    contentColor = if (dateDropped) c.onSurfaceVariant else c.onSecondaryContainer,
                    border = if (dateDropped) BorderStroke(1.dp, c.outlineVariant) else null,
                    modifier = Modifier.padding(start = 6.dp).semantics { contentDescription = description },
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (dateDropped) Icons.Outlined.AlarmOff else Icons.Outlined.Alarm, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            textDecoration = if (dateDropped) TextDecoration.LineThrough else null,
                        )
                    }
                }
            }
            AnimatedVisibility(
                text.isNotBlank(),
                enter = popIn(),
                exit = popOut(),
            ) {
                FilledIconButton(onClick = ::add) { Icon(Icons.Rounded.Add, stringResource(R.string.add_task)) }
            }
        }
    }
}

/** "18:00" today, "Tue 18:00" this week, "24 Dec 9:00" later. */
private fun quickDateLabel(at: LocalDateTime, locale: java.util.Locale): String {
    val days = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), at.toLocalDate())
    val pattern = when {
        days == 0L -> "HH:mm"
        days < 7 -> "EEE HH:mm"
        else -> "d MMM HH:mm"
    }
    return at.format(java.time.format.DateTimeFormatter.ofPattern(pattern, locale))
}
