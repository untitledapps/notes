package app.untitlednotes.ui.notes

import androidx.compose.material.icons.outlined.Place

import app.untitlednotes.ui.tourTarget
import app.untitlednotes.ui.Tour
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
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import app.untitlednotes.ui.theme.AccentColors
import app.untitlednotes.ui.components.BlastState
import app.untitlednotes.markdown.MarkdownColors
import app.untitlednotes.ui.components.BigTitle
import app.untitlednotes.ui.components.EmptyState
import app.untitlednotes.ui.components.LocalBottomChrome
import app.untitlednotes.ui.components.SectionHeader
import app.untitlednotes.ui.components.LocalBlast
import app.untitlednotes.ui.components.LocalPeek
import app.untitlednotes.ui.components.AccentPicker
import app.untitlednotes.ui.components.ConfirmDeleteButton
import app.untitlednotes.ui.components.peekSource
import app.untitlednotes.ui.components.rememberHaptics
import app.untitlednotes.ui.components.rememberPeekOpener
import app.untitlednotes.ui.components.statusBarTop
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.TextLayoutResult
import app.untitlednotes.ui.components.enterStagger
import app.untitlednotes.ui.components.fabLift
import app.untitlednotes.ui.components.pressScale
import app.untitlednotes.ui.components.rememberEntrance
import app.untitlednotes.ui.components.sharedContainer
import app.untitlednotes.ui.components.sharedText
import app.untitlednotes.ui.theme.colors
import app.untitlednotes.data.matches

val NoteCardShape = RoundedCornerShape(24.dp)

@Composable
fun NotesScreen(vm: AppViewModel, onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val settings = vm.settings
    val grid = rememberLazyStaggeredGridState()
    val expandedFab by remember { derivedStateOf { grid.firstVisibleItemIndex == 0 } }
    var query by rememberSaveable { mutableStateOf("") }
    val entrance = rememberEntrance()

    // Filtered + sorted once per change of notes, search or sort (not on every recomposition).
    val sections by remember {
        derivedStateOf {
            val visible = vm.notes
                .filter { query.isBlank() || matches(it.title, query) || (!it.locked && matches(it.body, query)) }
                .let { list ->
                    when (vm.settings.noteSort) {
                        NoteSort.Updated -> list.sortedByDescending { it.updatedAt }
                        NoteSort.Created -> list.sortedByDescending { it.createdAt }
                        // The first characters are enough to sort: no lowercasing whole bodies.
                        NoteSort.Title -> list.sortedBy { it.title.ifBlank { it.body }.take(64).lowercase() }
                    }
                }
            visible.partition { it.favorite }
        }
    }
    val (favorites, others) = sections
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
            if (favorites.isNotEmpty()) {
                item(key = "h-favorites", span = StaggeredGridItemSpan.FullLine) { SectionHeader(stringResource(R.string.favorites), Modifier.animateItem(), icon = Icons.Rounded.Star) }
                itemsIndexed(favorites, key = { _, n -> n.id }, contentType = { _, _ -> "note" }) { i, n ->
                    NoteCard(n, settings.notePreviewLines, vm, { onOpen(n.id) }, Modifier.animateItem().enterStagger(i + 1, entrance))
                }
            }
            // The rest, grouped by label with a header per label.
            val groups = groupByFirstTag(others, vm.allTags) { it.tags }
            var start = 1 + favorites.size
            groups.forEach { (tag, notes) ->
                if (tag != null) {
                    item(key = "h-${tag.lowercase()}", span = StaggeredGridItemSpan.FullLine) { LabelHeader(vm.label(tag), Modifier.animateItem()) }
                } else if (favorites.isNotEmpty() || groups.size > 1) {
                    item(key = "h-others", span = StaggeredGridItemSpan.FullLine) { SectionHeader(stringResource(R.string.others), Modifier.animateItem()) }
                }
                val offset = start
                itemsIndexed(notes, key = { _, n -> n.id }, contentType = { _, _ -> "note" }) { i, n ->
                    NoteCard(n, settings.notePreviewLines, vm, { onOpen(n.id) }, Modifier.animateItem().enterStagger(i + offset, entrance))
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
                .tourTarget(Tour.NOTES_ADD)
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
private fun NoteCard(note: Note, previewLines: Int, vm: AppViewModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = note.accent.colors()
    val interaction = remember { MutableInteractionSource() }
    val openPeek = rememberPeekOpener()
    // Expressive shape morph: corners round out while the card is pressed.
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(if (pressed) 40.dp else 24.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "corner")
    val hidden = NoteLock.hides(note)
    Card(
        shape = RoundedCornerShape(corner),
        colors = CardDefaults.cardColors(containerColor = c.container, contentColor = c.onContainer),
        modifier = modifier
            .peekSource("note-${note.id}")
            .pressScale(interaction)
            .sharedContainer("note-${note.id}", NoteCardShape),
    ) {
        Column(
            Modifier
                .combinedClickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    onClick = onClick,
                    // A locked note shows nothing more on a long press: it opens (and asks to unlock).
                    onLongClick = { if (hidden) onClick() else openPeek("note-${note.id}", c.container, 24.dp) { NotePeek(vm, note.id, onClick) } },
                )
                .padding(16.dp),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                if (note.title.isNotBlank() || hidden) {
                    Text(
                        note.title.ifBlank { stringResource(R.string.note_locked) }, style = MaterialTheme.typography.titleMedium,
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
            if (note.body.isNotBlank() && !hidden) {
                val gap = if (note.title.isNotBlank() || labels.isNotEmpty()) 6.dp else 0.dp
                NoteBodyPreview(note, previewLines, Modifier.padding(top = gap))
            }
        }
    }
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
        Markdown.render(shown, md, Markdown.CardHeadings)
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        rendered.text,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layout = it },
        modifier = modifier.drawWithContent {
            drawContent()
            with(Markdown) { drawDecorations(layout, rendered, md) }
        },
    )
}

/** Long-press card for a note: rename, recolor, pin, delete or open. */
@Composable
private fun NotePeek(vm: AppViewModel, id: Long, onOpen: () -> Unit) {
    val peek = LocalPeek.current ?: return
    val blast = LocalBlast.current
    val haptic = rememberHaptics()
    val note = vm.note(id) ?: return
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
                        if (title.isEmpty()) Text(stringResource(R.string.title), style = MaterialTheme.typography.headlineSmall, color = c.onContainer.copy(alpha = 0.4f))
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
            LabelPicker(vm, note.tags, { t -> vm.updateNote(id) { it.copy(tags = t) } })
            AccentPicker(note.accent, { a -> vm.updateNote(id) { it.copy(accent = a) } })
        }, actions = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ConfirmDeleteButton(
                    label = stringResource(R.string.delete),
                    armedLabel = stringResource(R.string.tap_again),
                    requireConfirm = false,
                    onConfirm = {
                        val removed = vm.deleteNote(id)
                        peek.close(deleted = true)
                        if (removed != null) blast?.noteTrashed(removed, vm, c)
                    },
                )
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { peek.close(); onOpen() },
                    colors = ButtonDefaults.buttonColors(containerColor = c.strong, contentColor = c.container),
                ) { Text(stringResource(R.string.open)) }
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
