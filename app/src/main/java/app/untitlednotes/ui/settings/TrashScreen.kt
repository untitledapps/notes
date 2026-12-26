package app.untitlednotes.ui.settings

import io.github.untitledapps.kit.components.ConfirmDeleteIconButton
import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.untitlednotes.R
import app.untitlednotes.ui.notes.headline
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.untitlednotes.data.AppViewModel
import io.github.untitledapps.kit.components.ConfirmDeleteButton
import io.github.untitledapps.kit.components.EmptyState
import io.github.untitledapps.kit.components.rememberHaptics
import io.github.untitledapps.kit.theme.Accent
import io.github.untitledapps.kit.theme.swatch

private fun daysLeft(deletedAt: Long, keep: Int): Int {
    val left = keep - ((System.currentTimeMillis() - deletedAt) / 86_400_000L).toInt()
    return left.coerceAtLeast(0)
}

@Composable
private fun leftLabel(deletedAt: Long, keep: Int) = when (val d = daysLeft(deletedAt, keep)) {
    0 -> stringResource(R.string.deleted_today)
    else -> pluralStringResource(R.plurals.days_left, d, d)
}

/** Deleted notes and tasks, kept as long as the Trash setting says: restore or delete for good. */
@Composable
fun TrashScreen(vm: AppViewModel, onBack: () -> Unit) {
    val haptic = rememberHaptics()
    val notesTitle = stringResource(R.string.tab_notes)
    val tasksTitle = stringResource(R.string.tab_tasks)
    SettingsPage(stringResource(R.string.trash), onBack) {
        item(key = "intro") {
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, end = 0.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.kept_for, daysLabel(vm.settings.trashDays, inSentence = true)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (vm.trashCount > 0) {
                    ConfirmDeleteButton(
                        label = stringResource(R.string.trash_empty),
                        armedLabel = stringResource(R.string.delete_all),
                        onConfirm = vm::emptyTrash,
                        requireConfirm = true,
                    )
                }
            }
        }
        if (vm.trashCount == 0) {
            item(key = "empty") { EmptyState(Icons.Outlined.DeleteOutline, stringResource(R.string.trash_is_empty)) }
        }
        if (vm.trashedNotes.isNotEmpty()) {
            settingsGroup(
                notesTitle,
                *vm.trashedNotes.map { t ->
                    @Composable {
                        TrashRow(
                            title = t.note.headline(),
                            subtitle = leftLabel(t.deletedAt, vm.settings.trashDays),
                            accent = t.note.accent,
                            onRestore = { haptic(HapticFeedbackType.Confirm); vm.restoreNote(t.note) },
                            onDelete = { haptic(HapticFeedbackType.Reject); vm.deleteNoteForever(t.note.id) },
                        )
                    }
                }.toTypedArray(),
            )
        }
        if (vm.trashedTasks.isNotEmpty()) {
            settingsGroup(
                tasksTitle,
                *vm.trashedTasks.map { t ->
                    @Composable {
                        TrashRow(
                            title = t.task.text,
                            subtitle = listOfNotNull(t.task.detail.ifBlank { null }, leftLabel(t.deletedAt, vm.settings.trashDays)).joinToString(" · "),
                            accent = t.task.accent,
                            onRestore = { haptic(HapticFeedbackType.Confirm); vm.restoreTasks(listOf(t.task)) },
                            onDelete = { haptic(HapticFeedbackType.Reject); vm.deleteTaskForever(t.task.id) },
                        )
                    }
                }.toTypedArray(),
            )
        }
    }
}

@Composable
private fun TrashRow(title: String, subtitle: String, accent: Accent, onRestore: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(10.dp).clip(CircleShape)
                .background(if (accent.isNone) MaterialTheme.colorScheme.outline else accent.swatch()),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title.ifBlank { stringResource(R.string.untitled) }, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        IconButton(onClick = onRestore) { Icon(Icons.Outlined.RestoreFromTrash, stringResource(R.string.restore), tint = MaterialTheme.colorScheme.primary) }
        // Nothing brings it back, and "Restore" is right next to it: a second tap is asked.
        ConfirmDeleteIconButton(onDelete, contentDescription = stringResource(R.string.delete_for_good))
    }
}
