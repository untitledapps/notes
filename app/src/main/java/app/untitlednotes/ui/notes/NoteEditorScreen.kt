package app.untitlednotes.ui.notes

import androidx.compose.runtime.saveable.rememberSaveable
import io.github.untitledapps.kit.components.ColorSheet
import app.untitlednotes.data.cut
import androidx.compose.ui.semantics.semantics

import androidx.compose.ui.semantics.customActions

import androidx.compose.ui.semantics.CustomAccessibilityAction

import androidx.compose.foundation.layout.FlowRow

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.material3.AssistChip

import androidx.compose.material.icons.outlined.Place

import app.untitlednotes.ui.places.PlacePicker

import app.untitlednotes.data.PlaceTrigger

import app.untitlednotes.ui.components.FirstHint
import app.untitlednotes.ui.components.Hints
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.ui.platform.LocalUriHandler
import app.untitlednotes.markdown.Links
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Button
import androidx.compose.ui.text.style.TextAlign
import app.untitlednotes.data.Note
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Lock
import app.untitlednotes.system.NoteLock
import androidx.compose.ui.res.stringResource
import app.untitlednotes.R
import app.untitlednotes.ui.components.FavoriteStar
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.TextFormat
import androidx.compose.material3.Surface
import app.untitlednotes.markdown.Format
import app.untitlednotes.markdown.FormatAction
import io.github.untitledapps.kit.components.ConfirmDeleteIconButton
import app.untitlednotes.ui.components.LocalBlast
import app.untitlednotes.ui.components.LabelPicker
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import app.untitlednotes.data.AppViewModel
import app.untitlednotes.markdown.Markdown
import app.untitlednotes.markdown.MarkdownColors
import app.untitlednotes.markdown.MarkdownTransformation
import io.github.untitledapps.kit.components.AccentDot
import io.github.untitledapps.kit.components.PredictiveBackPage
import io.github.untitledapps.kit.components.rememberHaptics
import io.github.untitledapps.kit.components.sharedContainer
import io.github.untitledapps.kit.components.sharedText
import io.github.untitledapps.kit.theme.colors
import androidx.compose.ui.graphics.Color

/**
 * The editor keeps the regular light/dark background for comfortable reading;
 * the note color lives in the title, markers, checkboxes, cursor and selection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(vm: AppViewModel, noteId: Long, sharedKey: String, onBack: () -> Unit) {
    val note = vm.note(noteId) ?: return
    if (NoteLock.hides(note)) {
        LockedNote(note, sharedKey, onBack)
        return
    }
    LaunchedEffect(noteId) { vm.noteOpened(noteId) }
    val haptic = rememberHaptics()
    val scheme = MaterialTheme.colorScheme
    val accent = note.accent
    val c = accent.colors()
    val tint = if (accent.isNone) scheme.onSurface else c.strong

    var title by remember { mutableStateOf(TextFieldValue(note.title)) }
    var body by remember { mutableStateOf(TextFieldValue(note.body)) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var showColors by rememberSaveable { mutableStateOf(false) }
    var pickPlace by rememberSaveable { mutableStateOf(false) }
    if (pickPlace) {
        PlacePicker(vm, note.place, onDismiss = { pickPlace = false }) { p ->
            pickPlace = false
            vm.setNotePlace(noteId, p)
        }
    }
    val showToolbar = vm.settings.noteToolbar
    val blast = LocalBlast.current

    val md = MarkdownColors(
        text = scheme.onSurface,
        accent = if (accent.isNone) scheme.primary else c.strong,
        muted = scheme.onSurface.copy(alpha = 0.4f),
        codeBackground = if (accent.isNone) scheme.surfaceContainerHigh else c.container,
        onAccent = scheme.surface,
    )
    // The line being edited shows its inline markers (**, *, `…`) so they can be changed.
    val cursorLine = remember(body.text, body.selection.start) {
        val t = body.text
        val at = body.selection.start.coerceIn(0, t.length)
        val ls = t.lastIndexOf('\n', at - 1) + 1
        val le = t.indexOf('\n', at).let { if (it < 0) t.length else it }
        ls..le
    }
    val rendered = remember(body.text, cursorLine, md) { Markdown.render(body.text, md, revealLine = cursorLine) }
    val currentRendered by rememberUpdatedState(rendered)
    val res = LocalContext.current.resources
    val selection = TextSelectionColors(handleColor = md.accent, backgroundColor = md.accent.copy(alpha = 0.3f))

    // Where the last touch on the text went down, to correct a tap past the end of a line.
    var lastTap by remember { mutableStateOf<Offset?>(null) }

    /**
     * A list, checklist or quote line ends with a zero-width stand-in for its line break (see
     * Markdown.render). A tap past the end of such a line lands after it, which shows at the
     * start of the next line: the cursor goes back to the end of the line that was touched.
     */
    fun fixTapAtLineEnd(v: TextFieldValue): TextFieldValue {
        val tap = lastTap ?: return v
        lastTap = null
        val l = layout ?: return v
        if (v.text != body.text || !v.selection.collapsed || v.selection == body.selection) return v
        val r = currentRendered
        val shown = r.mapping.originalToTransformed(v.selection.start)
        val touched = l.getLineForVerticalPosition(tap.y)
        if (l.getLineForOffset(shown) <= touched) return v
        val end = l.getLineEnd(touched)
        if (end == 0 || r.text.text.getOrNull(end - 1) != Markdown.LINE_BREAK) return v
        return v.copy(selection = TextRange(r.mapping.transformedToOriginal(end - 1)))
    }

    fun setBody(v: TextFieldValue) {
        body = v
        vm.updateNote(noteId) { it.copy(body = v.text) }
    }

    // Changed from outside while open here (a box on the widget): shown, not written over.
    LaunchedEffect(note.title, note.body) {
        val now = vm.note(noteId) ?: return@LaunchedEffect
        fun TextFieldValue.at(text: String) = TextFieldValue(text, TextRange(this.selection.start.coerceAtMost(text.length)))
        if (now.title != title.text) title = title.at(now.title)
        if (now.body != body.text) body = body.at(now.body)
    }

    var showHistory by rememberSaveable { mutableStateOf(false) }
    if (showHistory) NoteHistorySheet(vm.versionsOf(noteId), body.text, tint, onDismiss = { showHistory = false }) { v ->
        showHistory = false
        vm.restoreVersion(noteId, v)
        title = TextFieldValue(v.title)
        body = TextFieldValue(v.body)
        blast?.notice(res.getString(R.string.version_restored))
    }

    PredictiveBackPage(onBack) { pageModifier ->
      // Narrow screens: the unfolded actions get a line of their own, under the bar.
      val wide = LocalConfiguration.current.screenWidthDp >= 400
      val extras: @Composable () -> Unit = {
                        IconToggleButton(
                            checked = note.favorite,
                            onCheckedChange = {
                                haptic(HapticFeedbackType.ToggleOn)
                                vm.updateNote(noteId) { n -> n.copy(favorite = it) }
                            },
                        ) {
                            FavoriteStar(note.favorite, color = md.accent, offColor = scheme.onSurfaceVariant)
                        }
                        IconToggleButton(
                            checked = showToolbar,
                            onCheckedChange = {
                                haptic(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                                vm.updateSettings { st -> st.copy(noteToolbar = it) }
                            },
                        ) {
                            Icon(Icons.Rounded.TextFormat, stringResource(R.string.formatting_bar), tint = if (showToolbar) md.accent else scheme.onSurfaceVariant)
                        }
                        val context = LocalContext.current
                        FirstHint(vm, Hints.NOTE_LOCK, stringResource(R.string.hint_note_lock), show = !note.locked, above = false) {
                        IconToggleButton(
                            checked = note.locked,
                            onCheckedChange = { lock ->
                                if (lock && !NoteLock.available(context)) {
                                    Toast.makeText(context, R.string.lock_needs_screen_lock, Toast.LENGTH_LONG).show()
                                    return@IconToggleButton
                                }
                                haptic(if (lock) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                                if (lock) NoteLock.keepOpen(noteId) // locked from now on, but still open here
                                vm.updateNote(noteId) { n -> n.copy(locked = lock) }
                            },
                        ) {
                            Icon(
                                if (note.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                stringResource(if (note.locked) R.string.remove_lock else R.string.lock_note),
                                tint = if (note.locked) md.accent else scheme.onSurfaceVariant,
                            )
                        }
                        }
                        IconButton(onClick = { haptic(HapticFeedbackType.ContextClick); pickPlace = true }) {
                            Icon(Icons.Outlined.Place, stringResource(R.string.place_reminder), tint = if (note.place != null) md.accent else scheme.onSurfaceVariant)
                        }
                        AccentDot(accent) { showColors = true }
      }
      Box(pageModifier.sharedContainer(sharedKey, NoteCardShape)) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = scheme.surface,
            topBar = {
              Column {
                TopAppBar(
                    title = {},
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
                    actions = {
                      // Folded by default: the arrow shows the rest; the trash always stays. The choice is kept.
                      val open = vm.settings.noteActions
                      if (wide) AnimatedVisibility(open, enter = fadeIn() + expandHorizontally(expandFrom = Alignment.End), exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.End)) {
                          Row(verticalAlignment = Alignment.CenterVertically) { extras() }
                      }
                        IconButton(onClick = {
                            haptic(HapticFeedbackType.ContextClick)
                            vm.updateSettings { st -> st.copy(noteActions = !open) }
                        }) {
                            // Wide: the actions come in from the left. Narrow: they drop down below.
                            val turn by animateFloatAsState(if (wide) (if (open) 180f else 0f) else (if (open) 90f else -90f), label = "fold")
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                stringResource(if (open) R.string.hide_actions else R.string.show_actions),
                                Modifier.graphicsLayer { rotationZ = turn },
                                tint = scheme.onSurfaceVariant,
                            )
                        }
                        ConfirmDeleteIconButton(requireConfirm = false, onConfirm = {
                            val removed = vm.deleteNote(noteId)
                            onBack()
                            if (removed != null) blast?.noteTrashed(removed, vm, c)
                        })
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.surface, scrolledContainerColor = scheme.surface),
                )
                if (!wide) AnimatedVisibility(vm.settings.noteActions, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) { extras() }
                }
              }
            },
        ) { padding ->
            CompositionLocalProvider(LocalTextSelectionColors provides selection) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                ) {
                    BasicTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            vm.updateNote(noteId) { n -> n.copy(title = it.text) }
                        },
                        textStyle = MaterialTheme.typography.headlineMedium.copy(color = tint),
                        cursorBrush = SolidColor(md.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 12.dp)
                            .sharedText("note-title-$noteId"),
                        decorationBox = { inner ->
                            if (title.text.isEmpty()) {
                                Text(stringResource(R.string.title), style = MaterialTheme.typography.headlineMedium, color = tint.copy(alpha = 0.62f))
                            }
                            inner()
                        },
                    )
                    // Folded actions still show what is on: favorite, lock (a tap unfolds them), place.
                    val folded = !vm.settings.noteActions
                    if (folded && (note.favorite || note.locked)) FlowRow(Modifier.padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val unfold = { vm.updateSettings { st -> st.copy(noteActions = true) } }
                        if (note.favorite) AssistChip(
                            onClick = unfold,
                            label = { Text(stringResource(R.string.favorite)) },
                            leadingIcon = { Icon(Icons.Rounded.Star, null, Modifier.size(18.dp), tint = md.accent) },
                        )
                        if (note.locked) AssistChip(
                            onClick = unfold,
                            label = { Text(stringResource(R.string.note_locked)) },
                            leadingIcon = { Icon(Icons.Rounded.Lock, null, Modifier.size(18.dp), tint = md.accent) },
                        )
                    }
                    note.place?.let { p ->
                        AssistChip(
                            onClick = { pickPlace = true },
                            label = { Text(stringResource(if (p.trigger == PlaceTrigger.Arrive) R.string.place_arriving else R.string.place_leaving, p.name), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(Icons.Outlined.Place, null, Modifier.size(18.dp), tint = md.accent) },
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                    LabelPicker(vm, note.tags, { t -> vm.updateNote(noteId) { it.copy(tags = t) } }, Modifier.padding(bottom = 12.dp))
                    BasicTextField(
                        value = body,
                        onValueChange = { raw ->
                            val new = fixTapAtLineEnd(raw)
                            val smart = Markdown.smartBackspace(body.text, new.text, new.selection.start)
                                ?: Markdown.continueList(body.text, new.text, new.selection.start)
                            setBody(if (smart != null) TextFieldValue(smart.first, TextRange(smart.second)) else new)
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
                        cursorBrush = SolidColor(md.accent),
                        visualTransformation = remember(rendered) { MarkdownTransformation(rendered) { Markdown.render(it, md) } },
                        onTextLayout = { layout = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp)
                            .drawWithContent {
                                drawContent()
                                with(Markdown) { drawDecorations(layout, rendered, md) }
                            }
                            // A screen reader can't tap a drawn checkbox: each one is an action of the field.
                            .semantics {
                                customActions = rendered.boxes.map { b ->
                                    val line = Markdown.checkLabel(body.text, b.source).cut(40)
                                    CustomAccessibilityAction(res.getString(if (b.checked) R.string.uncheck_item else R.string.check_item, line)) {
                                        setBody(body.copy(text = Markdown.toggleAt(body.text, b.source))); true
                                    }
                                }
                            }
                            // Tapping a drawn checkbox toggles it instead of moving the cursor.
                            .pointerInput(Unit) {
                                val slop = 10.dp.toPx()
                                awaitEachGesture {
                                    val down = awaitFirstDown(pass = PointerEventPass.Initial)
                                    lastTap = down.position
                                    val l = layout ?: return@awaitEachGesture
                                    val r = currentRendered
                                    val box = r.boxes.firstOrNull { b ->
                                        Markdown.boxRect(l, b)?.inflate(slop)?.contains(down.position) == true
                                    }?.source ?: return@awaitEachGesture
                                    down.consume()
                                    val up = waitForUpOrCancellation(PointerEventPass.Initial) ?: return@awaitEachGesture
                                    up.consume()
                                    haptic(HapticFeedbackType.ToggleOn)
                                    setBody(body.copy(text = Markdown.toggleAt(body.text, box)))
                                }
                            },
                        decorationBox = { inner ->
                            if (body.text.isEmpty()) {
                                Text(
                                    stringResource(R.string.note_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = scheme.onSurface.copy(alpha = 0.62f),
                                )
                            }
                            inner()
                        },
                    )
                    NoteEditedFooter(note, vm.versionsOf(noteId).size, tint, onHistory = { showHistory = true })
                    Spacer(Modifier.height(136.dp))
                }
            }
        }

        // Formatting bar: floats above the keyboard, inserts markdown at the cursor.
        AnimatedVisibility(
            showToolbar,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .padding(12.dp),
        ) {
            MarkdownToolbar(md.accent) { action -> setBody(Format.apply(body, action)) }
        }

        // The cursor on a link: a tap here opens it (a tap in the text only moves the cursor, to edit it).
        val linkHere = remember(body.text, body.selection) {
            if (body.selection.collapsed) Links.at(body.text, body.selection.start) else null
        }
        var lastLink by remember { mutableStateOf("") }
        if (linkHere != null) lastLink = linkHere
        val uriHandler = LocalUriHandler.current
        AnimatedVisibility(
            linkHere != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                .padding(bottom = if (showToolbar) 84.dp else 16.dp),
        ) {
            Surface(
                onClick = { haptic(HapticFeedbackType.Confirm); runCatching { uriHandler.openUri(lastLink) } },
                shape = CircleShape,
                color = scheme.secondaryContainer,
                contentColor = scheme.onSecondaryContainer,
                shadowElevation = 3.dp,
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.open_link, Links.display(lastLink)), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
        }
      }
    }

    if (showColors) ColorSheet(stringResource(R.string.note_color), accent, onDismiss = { showColors = false }) { a -> vm.updateNote(noteId) { it.copy(accent = a) } }
}

@Composable
private fun MarkdownToolbar(accent: Color, onAction: (FormatAction) -> Unit) {
    val haptic = rememberHaptics()
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 4.dp,
    ) {
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FormatAction.entries.forEachIndexed { i, a ->
                if (i == 4 || i == 8) {
                    Box(Modifier.padding(horizontal = 4.dp).size(1.dp, 24.dp).background(MaterialTheme.colorScheme.outlineVariant))
                }
                IconButton(onClick = { haptic(HapticFeedbackType.SegmentTick); onAction(a) }) {
                    Icon(a.icon, stringResource(a.label), tint = if (i < 4) accent else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** A locked note, before the fingerprint or PIN: its title, and the way in. Asks at once. */
@Composable
private fun LockedNote(note: Note, sharedKey: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    fun ask() = NoteLock.unlock(context, note) { }
    LaunchedEffect(note.id) { ask() }
    PredictiveBackPage(onBack) { pageModifier ->
        Box(pageModifier.sharedContainer(sharedKey, NoteCardShape)) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = scheme.surface,
                topBar = {
                    TopAppBar(
                        title = {},
                        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.surface),
                    )
                },
            ) { padding ->
                Column(
                    Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.Lock, null, Modifier.size(48.dp), tint = scheme.primary)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        note.title.ifBlank { stringResource(R.string.note_locked) },
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = ::ask) { Text(stringResource(R.string.unlock)) }
                }
            }
        }
    }
}
