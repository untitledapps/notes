package app.untitlednotes.ui.tasks

import androidx.compose.foundation.layout.wrapContentWidth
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
import app.untitlednotes.data.tasksLeft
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
                    "Tasks",
                    subtitle = if (active.isEmpty() && done.isEmpty()) "No tasks yet" else if (active.isEmpty()) "Nothing left to do" else tasksLeft(active.size),
                    progress = (active.size + done.size).takeIf { it > 0 }?.let { done.size.toFloat() / it },
                ) {
                    NotificationToggle(vm)
                }
            }
            item(key = "quick-add", contentType = "quick-add") { QuickAdd(vm, Modifier.padding(bottom = 4.dp).onGloballyPositioned { quickBounds = it.boundsInRoot() }) }
            if (vm.tasks.isEmpty()) {
                item(key = "empty") {
                    EmptyState(Icons.Outlined.TaskAlt, "All clear")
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
                            Text("Completed · ${done.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        ConfirmDeleteButton(
                            label = "Clear",
                            armedLabel = "Tap again to delete",
                            onConfirm = {
                                val removed = vm.clearCompletedTasks()
                                blast?.show(
                                    if (removed.size == 1) "1 task moved to trash" else "${removed.size} tasks moved to trash",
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
            "New task",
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
    // Show the check + strike first, then move the row once the animation reads well.
    var shownDone by remember(task.id, task.done) { mutableStateOf(task.done) }
    var pending by remember(task.id, task.done) { mutableStateOf(false) }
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
        Row(
            Modifier
                // Tap the row to see / edit it; the circle completes it.
                .clickable { openPeek("task-${task.id}", c.container, 20.dp) { TaskPeek(vm, task.id) } }
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CheckCircle(shownDone, c.strong, { toggle() }, Modifier.onGloballyPositioned { checkCenter = it.boundsInRoot().center })
            Column(Modifier.weight(1f).padding(vertical = 6.dp).graphicsLayer { alpha = contentAlpha }) {
                StrikeText(task.text, shownDone, MaterialTheme.typography.bodyLarge, lineColor = c.onContainer.copy(alpha = 0.7f))
                if (task.detail.isNotBlank()) {
                    Text(task.detail, style = MaterialTheme.typography.labelLarge, color = c.strong)
                }
                // Its other labels (the first one is the group header).
                LabelPills(vm.labelsOf(task.tags).drop(1), Modifier.padding(top = 4.dp))
                task.reminder?.let {
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Alarm, null, Modifier.size(14.dp), tint = c.strong)
                        Spacer(Modifier.width(4.dp))
                        Text(it.format(reminderFormat), style = MaterialTheme.typography.labelMedium, color = c.onContainer.copy(alpha = 0.75f))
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
            vm.updateTask(id) { it.copy(reminder = at) }
        }
    }

    Surface(color = c.container, contentColor = c.onContainer) {
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 20.dp, top = 12.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CheckCircle(task.done, c.strong, {
                    Sounds.play(if (task.done) Sounds.Effect.TaskUndone else Sounds.Effect.TaskDone)
                    vm.toggleTask(id)
                })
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
                            if (detail.isEmpty()) Text("Add a short note", style = MaterialTheme.typography.labelLarge, color = c.onContainer.copy(alpha = 0.45f))
                            inner()
                        },
                    )
                }
            }
            Column(Modifier.padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                LabelPicker(vm, task.tags, { t -> vm.updateTask(id) { it.copy(tags = t) } })
                AccentPicker(task.accent, { a -> vm.updateTask(id) { it.copy(accent = a) } })
                ReminderChips(
                    task.reminder,
                    onChange = { at -> vm.updateTask(id) { it.copy(reminder = at) } },
                    onPick = { pickReminder = true },
                    colors = FilterChipDefaults.filterChipColors(
                        labelColor = c.onContainer, iconColor = c.onContainer,
                        selectedContainerColor = c.strong, selectedLabelColor = c.container, selectedLeadingIconColor = c.container,
                    ),
                )
            }
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                ConfirmDeleteButton(
                    label = "Delete",
                    armedLabel = "Tap again",
                    requireConfirm = false,
                    onConfirm = {
                        val removed = vm.deleteTask(id)
                        peek.close(deleted = true)
                        blast?.show("Moved to trash", removed.firstOrNull()?.text, onUndo = { vm.restoreTasks(removed) }, paper = c.container, ink = c.onContainer)
                    },
                )
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { haptic(HapticFeedbackType.Confirm); peek.close() },
                    colors = ButtonDefaults.buttonColors(containerColor = c.strong, contentColor = c.container),
                ) { Text("Done") }
            }
        }
    }
}

/**
 * The reminder choices of a task: a few presets (those still ahead today), and "Pick…" for any
 * day and time, which shows the chosen one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderChips(
    reminder: LocalDateTime?,
    onChange: (LocalDateTime?) -> Unit,
    onPick: () -> Unit,
    colors: SelectableChipColors = FilterChipDefaults.filterChipColors(),
) {
    val now = LocalDateTime.now()
    val presets = ReminderPreset.entries.map { it to it.at() }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // "This evening" after 7 pm would be a reminder that never rings: left out.
        presets.filter { (_, at) -> at.isAfter(now) || at == reminder }.forEach { (p, at) ->
            val selected = reminder == at
            FilterChip(
                selected = selected,
                onClick = { onChange(if (selected) null else at) },
                label = { Text(p.label) },
                // Always an icon (same width selected or not): no jump when toggling.
                leadingIcon = { Icon(if (selected) Icons.Rounded.Check else Icons.Outlined.Alarm, null, Modifier.size(18.dp)) },
                colors = colors,
            )
        }
        val custom = reminder != null && presets.none { it.second == reminder }
        FilterChip(
            selected = custom,
            onClick = onPick,
            label = { Text(if (custom && reminder != null) reminder.format(reminderFormat) else "Pick…") },
            leadingIcon = { Icon(Icons.Outlined.Event, null, Modifier.size(18.dp)) },
            colors = colors,
        )
    }
}

private enum class ReminderPreset(val label: String, val at: () -> LocalDateTime) {
    Evening("This evening", { LocalDate.now().atTime(LocalTime.of(19, 0)) }),
    Tomorrow("Tomorrow 9:00", { LocalDate.now().plusDays(1).atTime(LocalTime.of(9, 0)) }),
    NextWeek("Next week", { LocalDate.now().plusWeeks(1).atTime(LocalTime.of(9, 0)) }),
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
    var tags by remember { mutableStateOf(emptyList<String>()) }
    var pickReminder by remember { mutableStateOf(false) }
    if (pickReminder) {
        ReminderPicker(reminder, onDismiss = { pickReminder = false }) { reminder = it; pickReminder = false }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val preview = accent.colors()

    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("New task", style = MaterialTheme.typography.titleLarge, color = if (accent.isNone) MaterialTheme.colorScheme.onSurface else preview.strong)
            OutlinedTextField(
                text, { text = it }, Modifier.fillMaxWidth().focusRequester(focus),
                placeholder = { Text("What do you need to do?") }, singleLine = true,
            )
            OutlinedTextField(
                detail, { detail = it }, Modifier.fillMaxWidth(),
                placeholder = { Text("Short note (optional)") }, singleLine = true,
            )
            Text("Color", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AccentPicker(accent, { accent = it })
            Text("Labels", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LabelPicker(store, tags, { tags = it })
            Text("Reminder", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ReminderChips(reminder, onChange = { reminder = it }, onPick = { pickReminder = true })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onClose) { Text("Cancel") }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        haptic(HapticFeedbackType.Confirm)
                        store.addTask(text, detail, accent, reminder, tags)
                        onClose()
                    },
                    enabled = text.isNotBlank(),
                ) { Text("Add task") }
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
            confirmButton = { TextButton(onClick = { step = 1 }, enabled = dateState.selectedDateMillis != null) { Text("Next") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        ) { DatePicker(dateState) }
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Time") },
            text = { TimePicker(timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val millis = dateState.selectedDateMillis ?: return@TextButton
                    val day = LocalDate.ofEpochDay(millis / 86_400_000L)
                    onPick(day.atTime(timeState.hour, timeState.minute))
                }) { Text("Set reminder") }
            },
            dismissButton = { TextButton(onClick = { step = 0 }) { Text("Back") } },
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
            .semantics { stateDescription = if (on) "On" else "Off" },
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
                    if (isOn) "Hide task notification" else "Show tasks in notifications",
                    Modifier.size(24.dp),
                )
            }
            if (open) {
                Spacer(Modifier.width(8.dp))
                Text(
                    if (on) "Pinned to notifications" else "Notification off",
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
    fun add() {
        if (text.isBlank()) return
        haptic(HapticFeedbackType.Confirm)
        vm.addTask(text, "", vm.settings.defaultTaskAccent, null)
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
                    if (text.isEmpty()) Text("Quick task…", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    inner()
                },
            )
            AnimatedVisibility(
                text.isNotBlank(),
                enter = popIn(),
                exit = popOut(),
            ) {
                FilledIconButton(onClick = ::add) { Icon(Icons.Rounded.Add, "Add task") }
            }
        }
    }
}

