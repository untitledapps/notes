package app.untitlednotes.ui.components

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.untitlednotes.R
import app.untitlednotes.data.orderTags
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import app.untitlednotes.ui.theme.Accent
import app.untitlednotes.ui.theme.colors

/** Normalizes a typed label: trimmed, no leading "#", single spaces. */
fun cleanTag(raw: String): String = raw.trim().removePrefix("#").trim().replace(spaces, " ")

private val spaces = Regex("""\s+""")

/**
 * A label as a rounded pill: its emoji (or a dot in its color) and its name,
 * on the label's color. [large] is used for the group headers of the lists.
 */
@Composable
fun LabelPill(label: Label, modifier: Modifier = Modifier, large: Boolean = false, selected: Boolean = true) {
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
        if (label.emoji.isNotEmpty()) {
            Text(label.emoji, style = if (large) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium)
        } else {
            Box(Modifier.size(if (large) 9.dp else 7.dp).clip(CircleShape).background(if (label.accent.isNone) MaterialTheme.colorScheme.outline else c.strong))
        }
        Spacer(Modifier.width(if (large) 7.dp else 5.dp))
        Text(
            label.name,
            style = if (large) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
            color = content.copy(alpha = if (selected) 1f else 0.6f),
        )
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
fun LabelHeader(label: Label, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(start = 4.dp, top = 16.dp, bottom = 8.dp)) { LabelPill(label, large = true) }
}

/**
 * The labels of one item, with a "+ Label" pill that opens the label popup
 * (pick existing labels, create or edit one with a color and an emoji).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabelPicker(store: AppStore, tags: List<String>, onChange: (List<String>) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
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
) {
    val haptic = rememberHaptics()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // The label being edited (null = creating a new one).
    var editing by remember { mutableStateOf(start) }
    var name by remember { mutableStateOf(start?.name ?: "") }
    var emoji by remember { mutableStateOf(start?.emoji ?: "") }
    var accent by remember { mutableStateOf(start?.accent ?: Accent.None) }
    var pickEmoji by remember { mutableStateOf(false) }
    // A label in use about to be deleted, waiting for confirmation.
    var deleting by remember { mutableStateOf<Label?>(null) }
    // From Settings the sheet is only the form: it closes once saved, deleted or canceled.
    fun startNew() {
        if (!pick) return onDismiss()
        editing = null; name = ""; emoji = ""; accent = Accent.None
    }
    fun startEdit(l: Label) { editing = l; name = l.name; emoji = l.emoji; accent = l.accent }
    fun has(n: String) = tags.any { it.equals(n, ignoreCase = true) }
    fun deleteNow(l: Label) {
        store.deleteLabel(l.name)
        onChange(tags.filterNot { it.equals(l.name, ignoreCase = true) })
        if (editing?.key == l.key) startNew()
    }
    // A label in use asks first (it comes off every note and task); an unused one just goes.
    fun removeLabel(l: Label) { if (store.labelUses(l.name) > 0) deleting = l else deleteNow(l) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!pick) {
                // Settings › Labels: the form only.
            } else if (store.labels.isEmpty()) {
                Text(stringResource(R.string.labels), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.labels_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(stringResource(R.string.labels), style = MaterialTheme.typography.titleLarge)
                // Hold a label and drag it over another to move it there: this order is the order
                // of the label groups in Notes and Tasks. Held without moving, it opens for editing.
                val bounds = remember { mutableStateMapOf<String, Rect>() }
                var dragKey by remember { mutableStateOf<String?>(null) }
                var dragOffset by remember { mutableStateOf(Offset.Zero) }
                // The hint shows until a label has been dragged once.
                val hinted = "labels" !in store.settings.seenHints
                LaunchedEffect(dragKey != null) {
                    if (dragKey != null && hinted) store.updateSettings { it.copy(seenHints = it.seenHints + "labels") }
                }
                if (hinted) {
                    Text(
                        stringResource(R.string.labels_hint),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    .pointerInput(l.key) {
                                        var moved = false
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                haptic(HapticFeedbackType.LongPress)
                                                dragKey = l.key; dragOffset = Offset.Zero; moved = false
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                dragOffset += amount
                                                if (dragOffset.getDistance() > viewConfiguration.touchSlop) moved = true
                                                val me = bounds[l.key] ?: return@detectDragGesturesAfterLongPress
                                                val point = me.center + dragOffset
                                                bounds.entries.firstOrNull { it.key != l.key && it.value.contains(point) }?.let {
                                                    haptic(HapticFeedbackType.SegmentTick)
                                                    store.moveLabel(l.key, it.key)
                                                }
                                            },
                                            onDragEnd = {
                                                val label = store.labels.firstOrNull { it.key == l.key }
                                                if (label != null && !moved) startEdit(label)
                                                dragKey = null; dragOffset = Offset.Zero
                                            },
                                            onDragCancel = { dragKey = null; dragOffset = Offset.Zero },
                                        )
                                    }
                                    .clip(CircleShape)
                                    .clickable {
                                        haptic(if (on) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                                        onChange(if (on) tags.filterNot { it.equals(l.name, ignoreCase = true) } else tags + l.name)
                                    },
                            ) {
                                LabelPill(l, large = true, selected = on)
                            }
                        }
                    }
                }
            }
            if (pick) HorizontalDivider()
            Text(if (editing == null) stringResource(R.string.new_label) else stringResource(R.string.edit_label), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Emoji: tap to choose one from the phone's emojis (optional).
                Surface(
                    onClick = { pickEmoji = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (emoji.isNotEmpty()) Text(emoji, style = MaterialTheme.typography.headlineSmall)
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
                TextButton(onClick = { emoji = "" }, modifier = Modifier.height(32.dp)) { Text(stringResource(R.string.use_color_dot)) }
            }
            AccentPicker(accent, { accent = it })
            if (cleanTag(name).isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.preview) + "  ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LabelPill(Label(cleanTag(name), accent, emoji), large = true)
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
                        val label = Label(cleanTag(name), accent, emoji)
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
    }

    deleting?.let { l ->
        val uses = store.labelUses(l.name)
        AlertDialog(
            onDismissRequest = { deleting = null },
            icon = { Icon(Icons.Outlined.Delete, null) },
            title = { Text(stringResource(R.string.delete_label_title, l.name)) },
            text = { Text(pluralStringResource(R.plurals.delete_label_uses, uses, uses)) },
            confirmButton = {
                TextButton(onClick = { deleteNow(l); deleting = null }) { Text(stringResource(R.string.delete)) }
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
