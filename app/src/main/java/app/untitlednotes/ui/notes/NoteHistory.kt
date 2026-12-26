package app.untitlednotes.ui.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.itemsIndexed
import io.github.untitledapps.kit.components.sheetShape
import io.github.untitledapps.kit.components.SheetGap
import io.github.untitledapps.kit.components.SheetHead
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.untitlednotes.R
import app.untitlednotes.data.Note
import app.untitlednotes.data.NoteVersion
import app.untitlednotes.data.NoteVersions

/**
 * "2 hours ago", "Yesterday", "Dec 3", or "Just now" under a minute. In a sentence, a word
 * starts lowercase ("Edited yesterday"); a date keeps its month as it is ("Edited Dec 3").
 */
@Composable
internal fun agoLabel(at: Long, inSentence: Boolean = false, now: Long = System.currentTimeMillis()): String {
    val text = if (now - at < DateUtils.MINUTE_IN_MILLIS) stringResource(R.string.just_now)
    else DateUtils.getRelativeTimeSpanString(at, now, DateUtils.MINUTE_IN_MILLIS).toString()
    return when {
        inSentence && text.none { it.isDigit() } -> text.replaceFirstChar { it.lowercase() }
        !inSentence -> text.replaceFirstChar { it.titlecase() }
        else -> text
    }
}

/** The end of a note: when it was last changed, and its earlier versions when it has some. */
@Composable
internal fun NoteEditedFooter(note: Note, versions: Int, tint: Color, onHistory: () -> Unit, modifier: Modifier = Modifier) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    // Two lines when one is too short (a small screen, large text).
    FlowRow(modifier.fillMaxWidth().heightIn(min = 48.dp), verticalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.note_edited, agoLabel(note.updatedAt, inSentence = true)), style = MaterialTheme.typography.bodySmall, color = muted)
        if (versions > 0) {
            Text(" · ", style = MaterialTheme.typography.bodySmall, color = muted)
            Row(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onHistory)
                    .padding(horizontal = 6.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.History, null, Modifier.size(16.dp), tint = tint)
                Spacer(Modifier.width(4.dp))
                Text(pluralStringResource(R.plurals.history_count, versions, versions), style = MaterialTheme.typography.labelLarge, color = tint)
            }
        }
    }
}

/**
 * A note's earlier versions, newest first. Opening one shows it whole, the lines the note no
 * longer has highlighted, with "Restore".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteHistorySheet(versions: List<NoteVersion>, current: String, tint: Color, onDismiss: () -> Unit, onRestore: (NoteVersion) -> Unit) {
    var openAt by rememberSaveable { mutableStateOf<Long?>(null) }
    val open = versions.firstOrNull { it.at == openAt }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        BackHandler(enabled = open != null) { openAt = null }
        AnimatedContent(open, label = "version") { v ->
            if (v == null) Column(Modifier.padding(bottom = 24.dp)) {
                SheetHead(Icons.Rounded.History, stringResource(R.string.note_history), Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp))
                LazyColumn(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(SheetGap)) {
                    itemsIndexed(versions, key = { _, v -> v.at }) { i, version ->
                        val gone = remember(version, current) { NoteVersions.removedLines(version, current).size }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(sheetShape(i, versions.size))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable(role = Role.Button) { openAt = version.at }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                        ) {
                            Text(agoLabel(version.at), style = MaterialTheme.typography.titleSmall)
                            val preview = version.title.ifBlank { version.body.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty() }
                            if (preview.isNotBlank()) Text(
                                preview, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            if (gone > 0) Text(
                                pluralStringResource(R.plurals.version_lines_gone, gone, gone),
                                style = MaterialTheme.typography.bodySmall, color = tint,
                            )
                        }
                    }
                }
            } else VersionView(v, current, tint, onBack = { openAt = null }, onRestore = { onRestore(v) })
        }
    }
}

@Composable
private fun VersionView(version: NoteVersion, current: String, tint: Color, onBack: () -> Unit, onRestore: () -> Unit) {
    val removed = remember(version, current) { NoteVersions.removedLines(version, current) }
    val removedLabel = stringResource(R.string.version_line_gone)
    Column(Modifier.padding(bottom = 24.dp)) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) }
            Text(agoLabel(version.at), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Button(onClick = onRestore, modifier = Modifier.padding(end = 16.dp)) {
                Icon(Icons.Rounded.Restore, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.version_restore))
            }
        }
        if (removed.isNotEmpty()) Text(
            stringResource(R.string.version_removed_hint), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        )
        LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (version.title.isNotBlank()) item {
                Text(version.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp))
            }
            items(version.body.lines().withIndex().toList()) { (i, line) ->
                val gone = i in removed
                Text(
                    line.ifEmpty { " " },
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (gone) tint.copy(alpha = 0.16f) else Color.Transparent, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .then(if (gone) Modifier.semantics { stateDescription = removedLabel } else Modifier),
                )
            }
        }
    }
}
