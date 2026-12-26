package app.untitlednotes.ui.components

import kotlinx.serialization.builtins.nullable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.ui.semantics.heading
import io.github.untitledapps.kit.components.ColorPart
import io.github.untitledapps.kit.components.SheetCard
import io.github.untitledapps.kit.components.KitSheet
import androidx.compose.ui.semantics.customActions

import androidx.compose.ui.semantics.CustomAccessibilityAction

import androidx.compose.ui.state.ToggleableState

import androidx.compose.ui.semantics.toggleableState

import androidx.compose.ui.semantics.contentDescription

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.untitlednotes.R
import app.untitlednotes.data.orderTags
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.zIndex
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.key
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.emoji2.emojipicker.EmojiPickerView
import app.untitlednotes.data.AppStore
import app.untitlednotes.data.Label
import io.github.untitledapps.kit.theme.Accent
import io.github.untitledapps.kit.theme.colors

/** Normalizes a typed label: trimmed, no leading "#", single spaces. */
fun cleanTag(raw: String): String = raw.trim().removePrefix("#").trim().replace(spaces, " ")

private val spaces = Regex("""\s+""")

/**
 * A label as a rounded pill: its emoji (or a dot in its color) and its name,
 * on the label's color. [large] is used for the group headers of the lists.
 */
@Composable
fun LabelPill(label: Label, modifier: Modifier = Modifier, large: Boolean = false, selected: Boolean = true, showHidden: Boolean = false, plain: Boolean = false) {
    val c = label.accent.colors()
    val container = if (label.accent.isNone) MaterialTheme.colorScheme.surfaceContainerHighest else c.container
    val content = if (label.accent.isNone) MaterialTheme.colorScheme.onSurface else c.onContainer
    Row(
        modifier
            .clip(CircleShape)
            .background(if (selected) container else container.copy(alpha = 0.35f))
            .then(if (selected) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape))
            .padding(horizontal = if (large) 12.dp else 9.dp, vertical = if (large) 6.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (plain) {
            // No dot: a group that isn't a label ("Other").
        } else if (label.emoji.isNotEmpty()) {
            Text(label.emoji, style = if (large) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium)
        } else {
            Box(Modifier.size(if (large) 9.dp else 7.dp).clip(CircleShape).background(if (label.accent.isNone) MaterialTheme.colorScheme.outline else c.strong))
        }
        if (!plain) Spacer(Modifier.width(if (large) 7.dp else 5.dp))
        Text(
            label.name,
            style = if (large) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
            color = content.copy(alpha = if (selected) 1f else 0.78f),
        )
        // Its tasks stay out of the pinned notification.
        if (showHidden && label.hideInNotification) {
            Spacer(Modifier.width(5.dp))
            Icon(
                Icons.Outlined.NotificationsOff, stringResource(R.string.hidden_from_notification),
                Modifier.size(if (large) 15.dp else 12.dp), tint = content.copy(alpha = 0.7f),
            )
        }
    }
}

/**
 * Read-only pills (cards and rows). [outline] rings each pill so it stays visible on a
 * background of the same color (a blue label on a blue note).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabelPills(labels: List<Label>, modifier: Modifier = Modifier, outline: Color? = null) {
    if (labels.isEmpty()) return
    val ring = if (outline != null) Modifier.border(1.dp, outline, CircleShape) else Modifier
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        labels.forEach { LabelPill(it, ring) }
    }
}

/** Group header of a list: the label as a larger pill. */
@Composable
fun LabelHeader(label: Label, modifier: Modifier = Modifier, showHidden: Boolean = false, plain: Boolean = false) {
    Row(modifier.fillMaxWidth().padding(start = 4.dp, top = 16.dp, bottom = 8.dp)) { LabelPill(label, large = true, showHidden = showHidden, plain = plain) }
}

/**
 * The labels of one item, with a "+ Label" pill that opens the label popup
 * (pick existing labels, create or edit one with a color and an emoji).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabelPicker(store: AppStore, tags: List<String>, onChange: (List<String>) -> Unit, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        orderTags(tags, store.allTags).forEach { name -> LabelPill(store.label(name), Modifier.clip(CircleShape).combinedClickable { open = true }) }
        Row(
            Modifier
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                .combinedClickable { open = true }
                .padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Add, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (open) LabelSheet(store, tags, onChange, onDismiss = { open = false })
}

/**
 * Pick labels for an item, and create / edit / delete labels. With [pick] off (Settings ›
 * Labels) it is only the form, opened on [start] (or a new label), and closes once done.
 * With [manage] on there is no item: a tap on a label opens it for editing.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun LabelSheet(
    store: AppStore,
    tags: List<String>,
    onChange: (List<String>) -> Unit,
    onDismiss: () -> Unit,
    pick: Boolean = true,
    start: Label? = null,
    manage: Boolean = false,
) {
    val haptic = rememberHaptics()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // The label being edited (null = creating a new one).
    var editing by rememberSaveable(stateSaver = jsonSaver(Label.serializer().nullable)) { mutableStateOf(start) }
    var name by rememberSaveable { mutableStateOf(start?.name ?: "") }
    var emoji by rememberSaveable { mutableStateOf(start?.emoji ?: "") }
    var accent by rememberSaveable(stateSaver = jsonSaver(Accent.serializer())) { mutableStateOf(start?.accent ?: Accent.None) }
    var pickEmoji by rememberSaveable { mutableStateOf(false) }
    // A label in use about to be deleted, waiting for confirmation.
    var deleting by rememberSaveable(stateSaver = jsonSaver(Label.serializer().nullable)) { mutableStateOf<Label?>(null) }
    // From Settings the sheet is only the form: it closes once saved, deleted or canceled.
    fun startNew() {
        if (!pick) return onDismiss()
        editing = null; name = ""; emoji = ""; accent = Accent.None
    }
    fun startEdit(l: Label) { editing = l; name = l.name; emoji = l.emoji; accent = l.accent }
    fun has(n: String) = tags.any { it.equals(n, ignoreCase = true) }
    // A label's gesture runs for as long as the sheet is open: it reads the item's labels as they
    // are now, not as they were when it started (a label just created and picked).
    val currentTags by rememberUpdatedState(tags)
    val currentOnChange by rememberUpdatedState(onChange)
    fun toggle(name: String) {
        val on = currentTags.any { it.equals(name, ignoreCase = true) }
        haptic(if (on) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
        currentOnChange(if (on) currentTags.filterNot { it.equals(name, ignoreCase = true) } else currentTags + name)
    }
    fun deleteNow(l: Label) {
        store.deleteLabel(l.name)
        onChange(tags.filterNot { it.equals(l.name, ignoreCase = true) })
        if (editing?.key == l.key) startNew()
    }
    // A label in use asks first (it comes off every note and task); an unused one just goes.
    fun removeLabel(l: Label) { if (store.labelUses(l.name) > 0) deleting = l else deleteNow(l) }

    // The label being dragged. Meanwhile the sheet itself can't be pulled: the end of a quick
    // drag would otherwise reach it and make it bounce.
    var dragKey by remember { mutableStateOf<String?>(null) }
    val formTitle = stringResource(if (editing == null) R.string.new_label else R.string.edit_label)
    KitSheet(
        onDismiss, Icons.AutoMirrored.Outlined.Label, if (pick) stringResource(R.string.labels) else formTitle,
        state = sheet, gestures = dragKey == null, accent = if (pick) Accent.None else accent,
    ) {
        if (!pick) {
            // Settings › Labels: the form only.
        } else if (store.labels.isEmpty()) {
            Text(stringResource(R.string.labels_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            // Hold a label and drag it over another to move it there: this order is the order
            // of the label groups in Notes and Tasks. Held without moving, it opens for editing.
            val bounds = remember { mutableStateMapOf<String, Rect>() }
            var dragOffset by remember { mutableStateOf(Offset.Zero) }
            // A label moved to another line can push the last one onto a new line, and the
            // sheet, anchored at the bottom, would jump: while dragging the rows keep at least
            // their height, and any change of height slides instead. Nothing is clipped, so
            // the held label and its shadow stay whole.
            var rowsHeight by remember { mutableIntStateOf(0) }
            var keptHeight by remember { mutableStateOf<Int?>(null) }
            val shownHeight = remember { Animatable(0f) }
            val heightSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
            LaunchedEffect(rowsHeight, keptHeight) {
                val target = maxOf(rowsHeight, keptHeight ?: 0).toFloat()
                if (shownHeight.value == 0f) shownHeight.snapTo(target) else shownHeight.animateTo(target, heightSpec)
            }
            // The hint shows until a label has been dragged once.
            val hinted = "labels" !in store.settings.seenHints
            LaunchedEffect(dragKey != null) {
                if (dragKey != null && hinted) store.updateSettings { it.copy(seenHints = it.seenHints + "labels") }
            }
            if (hinted) {
                Text(
                    stringResource(if (manage) R.string.labels_hint_manage else R.string.labels_hint),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FlowRow(
                Modifier
                    // Full width: only the height changes when labels move between lines.
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val rows = measurable.measure(constraints)
                        val height = shownHeight.value.roundToInt().takeIf { it > 0 } ?: rows.height
                        layout(rows.width, height) { rows.place(0, 0) }
                    }
                    .onSizeChanged { rowsHeight = it.height },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val moveUp = stringResource(R.string.move_up)
                val moveDown = stringResource(R.string.move_down)
                store.labels.forEach { l ->
                    key(l.key) {
                        val on = has(l.name)
                        val dragging = dragKey == l.key
                        val lift by animateFloatAsState(if (dragging) 1.1f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "lift")
                        Box(
                            Modifier
                                .zIndex(if (dragging) 1f else 0f)
                                .onGloballyPositioned { coords ->
                                    val now = coords.boundsInRoot()
                                    val before = bounds[l.key]
                                    // The held label moved to its new slot: keep it under the finger.
                                    if (dragKey == l.key && before != null) dragOffset -= now.topLeft - before.topLeft
                                    bounds[l.key] = now
                                }
                                .graphicsLayer {
                                    if (dragging) { translationX = dragOffset.x; translationY = dragOffset.y }
                                    scaleX = lift; scaleY = lift
                                    shadowElevation = (lift - 1f) * 80.dp.toPx()
                                    shape = CircleShape
                                }
                                // One gesture for all three: a tap picks the label; held, it opens for
                                // editing, or follows the finger if it moves. (Long press, then drag,
                                // with a separate click, let the release fall through as a tap.)
                                .pointerInput(l.key) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val held = awaitLongPressOrCancellation(down.id)
                                        if (held == null) {
                                            val up = currentEvent.changes.firstOrNull { it.id == down.id }
                                            if (up != null && up.changedToUp() && !up.isConsumed) {
                                                up.consume()
                                                if (manage) store.labels.firstOrNull { it.key == l.key }?.let(::startEdit) else toggle(l.name)
                                            }
                                            return@awaitEachGesture
                                        }
                                        haptic(HapticFeedbackType.LongPress)
                                        dragKey = l.key; dragOffset = Offset.Zero
                                        keptHeight = rowsHeight
                                        var moved = false
                                        val released = drag(held.id) { change ->
                                            dragOffset += change.positionChange()
                                            change.consume()
                                            if (dragOffset.getDistance() > viewConfiguration.touchSlop) moved = true
                                            val me = bounds[l.key] ?: return@drag
                                            val point = me.center + dragOffset
                                            bounds.entries.firstOrNull { it.key != l.key && it.value.contains(point) }?.let {
                                                haptic(HapticFeedbackType.SegmentTick)
                                                store.moveLabel(l.key, it.key)
                                            }
                                        }
                                        currentEvent.changes.forEach { it.consume() }
                                        if (released && !moved) store.labels.firstOrNull { it.key == l.key }?.let(::startEdit)
                                        dragKey = null; dragOffset = Offset.Zero
                                        keptHeight = null
                                    }
                                }
                                .semantics {
                                    role = if (manage) Role.Button else Role.Checkbox
                                    if (!manage) toggleableState = ToggleableState(on)
                                    onClick { if (manage) startEdit(l) else toggle(l.name); true }
                                    onLongClick { startEdit(l); true }
                                    // Without dragging (screen reader): one place before or after.
                                    val all = store.labels
                                    val i = all.indexOfFirst { it.key == l.key }
                                    customActions = listOfNotNull(
                                        all.getOrNull(i - 1)?.let { p -> CustomAccessibilityAction(moveUp) { store.moveLabel(l.key, p.key); true } },
                                        all.getOrNull(i + 1)?.let { n -> CustomAccessibilityAction(moveDown) { store.moveLabel(l.key, n.key); true } },
                                    )
                                }
                                .clip(CircleShape),
                        ) {
                            LabelPill(l, large = true, selected = on)
                        }
                    }
                }
            }
        }
        if (pick) Text(formTitle, Modifier.padding(start = 8.dp, top = 8.dp).semantics { heading() }, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        val chooseEmoji = stringResource(R.string.choose_emoji)
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Emoji: tap to choose one from the phone's emojis (optional).
            Surface(
                onClick = { pickEmoji = true },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    // Read as "Choose an emoji" either way, with the chosen one.
                    if (emoji.isNotEmpty()) Text(emoji, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { contentDescription = "$chooseEmoji, $emoji" })
                    else Icon(Icons.Rounded.EmojiEmotions, stringResource(R.string.choose_emoji), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(12.dp))
            OutlinedTextField(
                name, { name = it },
                label = { Text(stringResource(R.string.name)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        if (emoji.isNotEmpty()) {
            TextButton(onClick = { emoji = "" }) { Text(stringResource(R.string.use_color_dot)) }
        }
        SheetCard { ColorPart(accent) { accent = it } }
        if (cleanTag(name).isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.preview) + "  ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LabelPill(Label(cleanTag(name), accent, emoji), large = true)
            }
        }
        // Save goes under Delete and Cancel when the three don't fit (small screen, large text).
        FlowRow(Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically) {
            editing?.let { l ->
                TextButton(
                    onClick = { removeLabel(l) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.delete)) }
                TextButton(onClick = ::startNew) { Text(stringResource(R.string.cancel)) }
            }
            Spacer(Modifier.weight(1f))
            Button(
                enabled = cleanTag(name).isNotEmpty(),
                onClick = {
                    haptic(HapticFeedbackType.Confirm)
                    // Left out of the notification or not: set in Settings › Tasks, kept as it was.
                    val kept = editing?.let { e -> store.labels.firstOrNull { it.key == e.key }?.hideInNotification } ?: false
                    val label = Label(cleanTag(name), accent, emoji, kept)
                    val previous = editing?.name
                    store.saveLabel(label, previous)
                    // A new label goes on the item right away; a renamed one is renamed on it.
                    onChange(
                        when {
                            previous == null -> if (has(label.name)) tags else tags + label.name
                            else -> tags.map { if (it.equals(previous, ignoreCase = true)) label.name else it }
                        },
                    )
                    startNew()
                },
            ) {
                Icon(Icons.Rounded.Check, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (editing == null) stringResource(R.string.create) else stringResource(R.string.save))
            }
        }
    }

    deleting?.let { l ->
        val uses = store.labelUses(l.name)
        AlertDialog(
            onDismissRequest = { deleting = null },
            icon = { Icon(Icons.Outlined.Delete, null) },
            title = { Text(stringResource(R.string.delete_label_title, l.name)) },
            text = { Text(pluralStringResource(R.plurals.delete_label_uses, uses, uses)) },
            confirmButton = {
                TextButton(onClick = { deleteNow(l); deleting = null }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (pickEmoji) {
        Dialog(onDismissRequest = { pickEmoji = false }) {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                AndroidView(
                    factory = { context ->
                        EmojiPickerView(context).apply {
                            setOnEmojiPickedListener { item ->
                                emoji = item.emoji
                                pickEmoji = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(420.dp).padding(8.dp),
                )
            }
        }
    }
}
