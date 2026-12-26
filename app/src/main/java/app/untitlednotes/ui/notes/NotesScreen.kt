package app.untitlednotes.ui.notes

import io.github.untitledapps.kit.theme.Accent
import io.github.untitledapps.kit.theme.colorsFor
import io.github.untitledapps.kit.theme.LocalIsDark
import app.untitlednotes.ui.components.ReopenPeek
import io.github.untitledapps.kit.settings.shrinkToFit
import io.github.untitledapps.kit.components.ConfirmDeleteIconButton
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import io.github.untitledapps.kit.sound.KitSound
import app.untitlednotes.data.NoteVersions
import androidx.compose.material.icons.rounded.History
import app.untitlednotes.data.NoteShare
import kotlinx.coroutines.flow.filter
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.border
import kotlinx.coroutines.delay
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import app.untitlednotes.ui.components.Hints
import app.untitlednotes.ui.components.FirstHint
import app.untitlednotes.markdown.NoteLine
import app.untitlednotes.system.Sounds
import app.untitlednotes.system.ShareOut
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.AssistChip
import androidx.compose.ui.text.style.Hyphens

import androidx.compose.material.icons.outlined.Place

import io.github.untitledapps.kit.tour.tourTarget
import app.untitlednotes.ui.TourSpot
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Lock
import app.untitlednotes.system.NoteLock
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.untitlednotes.R
import app.untitlednotes.ui.components.PanelColumn
import app.untitlednotes.ui.components.FavoriteStar
import app.untitlednotes.ui.components.AddFab
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.untitlednotes.data.AppViewModel
import app.untitlednotes.data.Note
import app.untitlednotes.data.NoteSort
import app.untitlednotes.data.groupByFirstTag
import app.untitlednotes.ui.components.LabelHeader
import app.untitlednotes.ui.components.LabelPicker
import app.untitlednotes.ui.components.LabelPills
import app.untitlednotes.markdown.Markdown
import io.github.untitledapps.kit.theme.AccentColors
import app.untitlednotes.ui.components.BlastState
import app.untitlednotes.markdown.MarkdownColors
import app.untitlednotes.ui.components.BigTitle
import io.github.untitledapps.kit.components.EmptyState
import app.untitlednotes.ui.components.LocalBottomChrome
import io.github.untitledapps.kit.components.SectionHeader
import app.untitlednotes.ui.components.LocalBlast
import app.untitlednotes.ui.components.LocalPeek
import io.github.untitledapps.kit.components.AccentPicker
import io.github.untitledapps.kit.components.ConfirmDeleteButton
import app.untitlednotes.ui.components.peekSource
import io.github.untitledapps.kit.components.rememberHaptics
import app.untitlednotes.ui.components.rememberPeekOpener
import app.untitlednotes.ui.components.statusBarTop
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.ripple
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.TextLayoutResult
import io.github.untitledapps.kit.components.enterStagger
import app.untitlednotes.ui.components.fabLift
import io.github.untitledapps.kit.components.pressScale
import io.github.untitledapps.kit.components.rememberEntrance
import io.github.untitledapps.kit.components.sharedContainer
import io.github.untitledapps.kit.components.sharedText
import io.github.untitledapps.kit.theme.colors
import app.untitlednotes.data.matches

val NoteCardShape = RoundedCornerShape(24.dp)

@Composable
fun NotesScreen(vm: AppViewModel, onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val settings = vm.settings
    val grid = rememberLazyStaggeredGridState()
    val expandedFab by remember { derivedStateOf { grid.firstVisibleItemIndex == 0 } }
    val dark = LocalIsDark.current
    val plain = Accent.None.colors().container
    ReopenPeek({ it.startsWith("note-") }) { state, key ->
        val note = key.removePrefix("note-").toLongOrNull()?.let(vm::note)
        if (note != null && !NoteLock.hides(note)) state.open(key, note.accent.colorsFor(dark)?.container ?: plain, 24.dp, noteCard(vm, note.id, onOpen))
    }
    var query by rememberSaveable { mutableStateOf("") }
    val entrance = rememberEntrance()

    // Filtered + sorted once per change of notes, search or sort (not on every recomposition).
    val sections by remember {
        derivedStateOf {
            // A locked note's text, now or earlier, is never searched.
            val history = if (query.isBlank()) emptyMap() else vm.noteHistories.associateBy { it.noteId }
            val older = HashSet<Long>()
            val visible = vm.notes
                .filter {
                    query.isBlank() || matches(it.title, query) || (!it.locked && matches(it.body, query)) ||
                        (!it.locked && NoteVersions.match(history[it.id], query) && older.add(it.id))
                }
                .let { list ->
                    when (vm.settings.noteSort) {
                        NoteSort.Updated -> list.sortedByDescending { it.updatedAt }
                        NoteSort.Created -> list.sortedByDescending { it.createdAt }
                        // The first characters are enough to sort: no lowercasing whole bodies.
                        NoteSort.Title -> list.sortedBy { (if (it.locked) it.title else it.title.ifBlank { it.body }).take(64).lowercase() }
                    }
                }
            visible.partition { it.favorite } to older
        }
    }
    val (favorites, others) = sections.first
    val inOlder = sections.second
    val visible = favorites + others

    Box(Modifier.fillMaxSize()) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(settings.noteColumns),
            state = grid,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusBarTop(), bottom = LocalBottomChrome.current.listPadding + 96.dp),
            verticalItemSpacing = 12.dp,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "title", span = StaggeredGridItemSpan.FullLine) {
                BigTitle(stringResource(R.string.tab_notes), subtitle = pluralStringResource(R.plurals.notes_count, vm.notes.size, vm.notes.size), pill = true)
            }
            item(key = "search", span = StaggeredGridItemSpan.FullLine) {
                SearchPill(query, { query = it }, Modifier.padding(bottom = 4.dp).enterStagger(0, entrance))
            }
            if (visible.isEmpty()) {
                item(key = "empty", span = StaggeredGridItemSpan.FullLine) {
                    if (query.isBlank()) {
                        EmptyState(Icons.Outlined.EditNote, stringResource(R.string.no_notes))
                    } else {
                        EmptyState(Icons.Rounded.Search, stringResource(R.string.nothing_found))
                    }
                }
            }
            // The rest, grouped by label with a header per label.
            val groups = groupByFirstTag(others, vm.allTags) { it.tags }
            // The first note on screen tells, once, what holding a note does.
            val hintId = (favorites + groups.flatMap { it.second }).firstOrNull { !NoteLock.hides(it) }?.id
            if (favorites.isNotEmpty()) {
                item(key = "favorites-header", span = StaggeredGridItemSpan.FullLine) { SectionHeader(stringResource(R.string.favorites), Modifier.animateItem(), icon = Icons.Rounded.Star) }
                itemsIndexed(favorites, key = { _, n -> n.id }, contentType = { _, _ -> "note" }) { i, n ->
                    NoteCard(n, settings.notePreviewLines, vm, onOpen, Modifier.animateItem().enterStagger(i + 1, entrance), hint = n.id == hintId, inOlder = n.id in inOlder)
                }
            }
            var start = 1 + favorites.size
            groups.forEach { (tag, notes) ->
                if (tag != null) {
                    item(key = "h-${tag.lowercase()}", span = StaggeredGridItemSpan.FullLine) { LabelHeader(vm.label(tag), Modifier.animateItem()) }
                } else if (favorites.isNotEmpty() || groups.size > 1) {
                    item(key = "others-header", span = StaggeredGridItemSpan.FullLine) { SectionHeader(stringResource(R.string.others), Modifier.animateItem()) }
                }
                val offset = start
                itemsIndexed(notes, key = { _, n -> n.id }, contentType = { _, _ -> "note" }) { i, n ->
                    NoteCard(n, settings.notePreviewLines, vm, onOpen, Modifier.animateItem().enterStagger(i + offset, entrance), hint = n.id == hintId, inOlder = n.id in inOlder)
                }
                start += notes.size
            }
        }

        AddFab(
            stringResource(R.string.new_note),
            onClick = onNew,
            expanded = expandedFab,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fabLift()
                .padding(16.dp)
                .tourTarget(TourSpot.NOTES_ADD)
                .sharedContainer("note-fab", MaterialTheme.shapes.large),
        )
    }
}

@Composable
private fun SearchPill(query: String, onQuery: (String) -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth().height(56.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(stringResource(R.string.search_notes), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    inner()
                },
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) { Icon(Icons.Rounded.Close, stringResource(R.string.clear_search)) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCard(note: Note, previewLines: Int, vm: AppViewModel, onOpen: (Long) -> Unit, modifier: Modifier = Modifier, hint: Boolean = false, inOlder: Boolean = false) {
    val onClick = { onOpen(note.id) }
    val c = note.accent.colors()
    val interaction = remember { MutableInteractionSource() }
    val openPeek = rememberPeekOpener()
    // Expressive shape morph: corners round out while the card is pressed.
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(if (pressed) 40.dp else 24.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "corner")
    val hidden = NoteLock.hides(note)
    // A copy just made: a halo in the note's color pulses twice around it.
    val halo = remember { Animatable(0f) }
    // Watched, not composed in an "if": clearing the flag must not take the animation away with it.
    LaunchedEffect(note.id) {
        snapshotFlow { NoteFlash.id }.filter { it == note.id }.collect {
            NoteFlash.id = null
            delay(300) // once the peek has closed
            repeat(2) {
                halo.animateTo(1f, tween(320))
                halo.animateTo(0f, tween(420))
            }
        }
    }
    FirstHint(vm, Hints.NOTE_HOLD, stringResource(R.string.hint_note_hold), modifier, show = hint && vm.notes.size >= 2) {
    Card(
        shape = RoundedCornerShape(corner),
        colors = CardDefaults.cardColors(containerColor = c.container, contentColor = c.onContainer),
        modifier = Modifier
            .peekSource("note-${note.id}")
            .pressScale(interaction)
            .sharedContainer("note-${note.id}", NoteCardShape)
            .graphicsLayer { val s = 1f + 0.04f * halo.value; scaleX = s; scaleY = s }
            .border(BorderStroke(4.dp * halo.value, c.strong.copy(alpha = halo.value)), RoundedCornerShape(corner)),
    ) {
        Column(
            Modifier
                .combinedClickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    onClick = onClick,
                    onLongClickLabel = if (hidden) null else stringResource(R.string.preview),
                    // A locked note shows nothing more on a long press: it opens (and asks to unlock).
                    onLongClick = { if (hidden) onClick() else openPeek("note-${note.id}", c.container, 24.dp, noteCard(vm, note.id, onOpen)) },
                )
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                if (note.title.isNotBlank() || hidden) {
                    Text(
                        // A word too long for a narrow card breaks with a hyphen ("Bienve-nue").
                        note.title.ifBlank { stringResource(R.string.note_locked) }, style = MaterialTheme.typography.titleMedium.copy(hyphens = Hyphens.Auto),
                        modifier = Modifier.weight(1f).sharedText("note-title-${note.id}"),
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (note.favorite) {
                    Icon(Icons.Rounded.Star, stringResource(R.string.favorite), tint = c.strong, modifier = Modifier.size(16.dp))
                }
                if (note.place != null) {
                    Icon(Icons.Outlined.Place, stringResource(R.string.place_reminder), tint = c.strong, modifier = Modifier.padding(start = 4.dp).size(16.dp))
                }
                if (note.locked) {
                    Icon(
                        if (hidden) Icons.Rounded.Lock else Icons.Rounded.LockOpen, stringResource(R.string.note_locked),
                        tint = c.strong, modifier = Modifier.padding(start = 4.dp).size(16.dp),
                    )
                }
            }
            // Labels right under the title, ringed so they show on a note of their own color.
            val labels = vm.labelsOf(note.tags)
            LabelPills(labels, Modifier.padding(top = 8.dp), outline = c.onContainer.copy(alpha = 0.2f))
            // Found only in what the note used to say: its History has it.
            if (inOlder) Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.History, null, Modifier.size(14.dp), tint = c.strong)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.in_older_version), style = MaterialTheme.typography.labelMedium, color = c.strong)
            }
            if (note.body.isNotBlank() && !hidden) {
                val gap = if (note.title.isNotBlank() || labels.isNotEmpty()) 6.dp else 0.dp
                NoteBodyPreview(note, previewLines, Modifier.padding(top = gap))
            }
        }
    }
    }
}

/** The note just made by "Duplicate": its card glows once when it shows up. */
internal object NoteFlash {
    var id by mutableStateOf<Long?>(null)
}

/** The note body rendered like a document: no markdown symbols, real checkboxes. */
@Composable
fun NoteBodyPreview(note: Note, maxLines: Int, modifier: Modifier = Modifier) {
    val c = note.accent.colors()
    val md = MarkdownColors(
        text = c.onContainer,
        accent = c.strong,
        muted = c.onContainer.copy(alpha = 0.5f),
        codeBackground = c.onContainer.copy(alpha = 0.08f),
        onAccent = c.container,
    )
    // Only the lines the card can show are rendered (each line takes at least one row):
    // a long note costs no more than a short one.
    val rendered = remember(note.body, md, maxLines) {
        val shown = note.body.trim().lineSequence().take(maxLines + 1).joinToString("\n")
        // Not tappable here: a tap on a card or a preview opens the note, never a link by mistake.
        Markdown.render(shown, md, Markdown.CardHeadings, tappableLinks = false)
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        rendered.text,
        // A long word in a narrow card breaks with a hyphen, not mid-word.
        style = MaterialTheme.typography.bodyMedium.copy(hyphens = Hyphens.Auto),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layout = it },
        modifier = modifier.drawWithContent {
            drawContent()
            with(Markdown) { drawDecorations(layout, rendered, md) }
        },
    )
}

// Made in one place: what it saves through a screen turn is tied to the code that made it.
private fun noteCard(vm: AppViewModel, id: Long, onOpen: (Long) -> Unit): @Composable () -> Unit = { NotePeek(vm, id, onOpen) }

/** Long-press card for a note: rename, recolor, pin, delete or open. */
@Composable
private fun NotePeek(vm: AppViewModel, id: Long, onOpenNote: (Long) -> Unit) {
    val onOpen = { onOpenNote(id) }
    val peek = LocalPeek.current ?: return
    val blast = LocalBlast.current
    val haptic = rememberHaptics()
    val note = vm.note(id)
    // Gone (Undo of a copy), or locked again while the peek stayed open (the app left the screen):
    // its text goes with it.
    if (note == null || NoteLock.hides(note)) { LaunchedEffect(Unit) { peek.close() }; return }
    val c = note.accent.colors()
    var title by remember { mutableStateOf(note.title) }

    Surface(color = c.container, contentColor = c.onContainer) {
        PanelColumn(Modifier.fillMaxWidth().padding(20.dp), 14.dp, content = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    title, { title = it; vm.updateNote(id) { n -> n.copy(title = it) } },
                    textStyle = MaterialTheme.typography.headlineSmall.copy(color = c.onContainer),
                    cursorBrush = SolidColor(c.strong),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (title.isEmpty()) Text(stringResource(R.string.title), style = MaterialTheme.typography.headlineSmall, color = c.onContainer.copy(alpha = 0.62f))
                        inner()
                    },
                )
                IconToggleButton(
                    checked = note.favorite,
                    onCheckedChange = { haptic(HapticFeedbackType.ToggleOn); vm.updateNote(id) { n -> n.copy(favorite = it) } },
                ) {
                    FavoriteStar(note.favorite, color = c.strong, offColor = c.onContainer.copy(alpha = 0.7f))
                }
            }
            if (note.body.isNotBlank()) {
                Surface(
                    onClick = { peek.close(); onOpen() },
                    shape = RoundedCornerShape(16.dp),
                    color = c.onContainer.copy(alpha = 0.06f),
                    contentColor = c.onContainer,
                ) {
                    NoteBodyPreview(note, 8, Modifier.fillMaxWidth().padding(14.dp))
                }
            }
            // A checklist used again (a packing list, a routine): every box unchecked at once, with Undo.
            val checks = remember(note.body) { Markdown.lines(note.body).filterIsInstance<NoteLine.Check>() }
            val checked = checks.count { it.checked }
            if (checked > 0) {
                val resources = LocalResources.current
                AssistChip(
                    onClick = {
                        val before = note.body
                        vm.updateNote(id) { it.copy(body = Markdown.uncheckAll(it.body)) }
                        haptic(HapticFeedbackType.ToggleOff)
                        Sounds.play(KitSound.TaskUndone)
                        blast?.notice(resources.getString(R.string.all_unchecked)) { vm.updateNote(id) { it.copy(body = before) } }
                    },
                    label = { Text(stringResource(R.string.uncheck_all, checked, checks.size)) },
                    leadingIcon = { Icon(Icons.Rounded.RemoveDone, null, Modifier.size(18.dp)) },
                    colors = AssistChipDefaults.assistChipColors(labelColor = c.onContainer, leadingIconContentColor = c.strong),
                    border = BorderStroke(1.dp, c.onContainer.copy(alpha = 0.3f)),
                )
            }
            LabelPicker(vm, note.tags, { t -> vm.updateNote(id) { it.copy(tags = t) } })
            AccentPicker(note.accent, { a -> vm.updateNote(id) { it.copy(accent = a) } })
        }, actions = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val delete = {
                    val removed = vm.deleteNote(id)
                    peek.close(deleted = true)
                    if (removed != null) blast?.noteTrashed(removed, vm, c)
                }
                // A small screen or large text: only the trash can, so "Open" keeps its room.
                val roomy = LocalConfiguration.current.screenWidthDp / LocalDensity.current.fontScale >= 400
                if (roomy) ConfirmDeleteButton(
                    label = stringResource(R.string.delete), armedLabel = stringResource(R.string.tap_again), requireConfirm = false, onConfirm = delete,
                ) else ConfirmDeleteIconButton(requireConfirm = false, onConfirm = delete)
                Spacer(Modifier.weight(1f))
                // The peek closes and the copy lights up in the list, with Undo.
                val resources = LocalResources.current
                IconButton(onClick = {
                    haptic(HapticFeedbackType.Confirm)
                    val copy = vm.duplicateNote(id) ?: return@IconButton
                    NoteFlash.id = copy
                    peek.close()
                    blast?.notice(resources.getString(R.string.note_duplicated)) { vm.deleteNote(copy, toTrash = false) }
                }) { Icon(Icons.Rounded.LibraryAdd, stringResource(R.string.duplicate), tint = c.onContainer) }
                if (!note.isBlank) {
                    val context = LocalContext.current
                    IconButton(onClick = { ShareOut.text(context, note.title, NoteShare.text(note)) }) {
                        Icon(Icons.Rounded.Share, stringResource(R.string.share), tint = c.onContainer)
                    }
                }
                Spacer(Modifier.width(4.dp))
                Button(
                    onClick = { peek.close(); onOpen() },
                    colors = ButtonDefaults.buttonColors(containerColor = c.strong, contentColor = c.container),
                ) { Text(stringResource(R.string.open), maxLines = 1, softWrap = false, autoSize = shrinkToFit()) }
            }
        })
    }
}

/**
 * The shredder for a note just deleted, in the note's colors, with Undo. A blank note is simply
 * dropped (it never goes to the trash), so it says nothing.
 */
fun BlastState.noteTrashed(note: Note, vm: AppViewModel, c: AccentColors) {
    if (note.isBlank) return
    show(
        R.string.moved_to_trash,
        note.headline(),
        onUndo = { vm.restoreNote(note) },
        paper = c.container,
        ink = c.onContainer,
    )
}

/** What names a note in a list: its title, or else its first line of text, without markup (nor the space of a drawn checkbox). */
fun Note.headline(): String =
    if (locked) title else title.ifBlank { Markdown.plain(body).lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty() }
