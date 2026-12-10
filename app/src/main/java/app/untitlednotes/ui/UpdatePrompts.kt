package app.untitlednotes.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.untitlednotes.R
import app.untitlednotes.app
import app.untitlednotes.data.AppViewModel
import app.untitlednotes.system.Updates

/**
 * Staying up to date, one dialog at a time, once the tour is settled:
 * - "Stay up to date?", once: check at each launch, or Obtainium (the advice), or neither;
 * - with checking on, "Version x is out" when GitHub has a newer one;
 * - with checking off, a month after this version was installed, "A newer version may be out",
 *   then again a month after each "Later". Not with Obtainium installed: it does the watching.
 */
@Composable
fun UpdatePrompts(vm: AppViewModel) {
    val context = LocalContext.current
    val settings = vm.settings
    val version = context.app.versionName
    LaunchedEffect(settings.checkUpdates) { if (settings.checkUpdates) Updates.check(version) }
    var closed by rememberSaveable { mutableStateOf(false) }
    if (closed) return
    val reminderDue = remember(settings.checkUpdates, settings.updateReminderAt) {
        Updates.reminderDue(context, settings, System.currentTimeMillis())
    }
    val asked = { checking: Boolean ->
        vm.updateSettings { it.copy(checkUpdates = checking || it.checkUpdates, seenHints = it.seenHints + Updates.ASKED) }
    }
    val found = Updates.found
    when {
        found != null && settings.checkUpdates -> UpdateDialog(
            title = stringResource(R.string.update_found_title, found.version),
            text = stringResource(R.string.update_found_text),
            confirm = stringResource(R.string.update_download) to { Updates.open(context, found.download); closed = true },
            dismiss = stringResource(R.string.update_later) to { closed = true },
            extra = { ObtainiumButton { closed = true } },
        )
        Updates.ASKED !in settings.seenHints -> UpdateDialog(
            title = stringResource(R.string.update_ask_title),
            text = stringResource(R.string.update_ask_text),
            confirm = stringResource(R.string.updates_check) to { asked(true) },
            dismiss = stringResource(R.string.update_no_thanks) to { asked(false) },
            extra = { ObtainiumButton { asked(false) } },
        )
        reminderDue -> UpdateDialog(
            title = stringResource(R.string.update_old_title),
            text = stringResource(R.string.update_old_text),
            confirm = stringResource(R.string.updates_check) to { asked(true) },
            dismiss = stringResource(R.string.update_later) to {
                vm.updateSettings { it.copy(updateReminderAt = System.currentTimeMillis() + Updates.MONTH) }
                closed = true
            },
            extra = {
                ObtainiumButton { closed = true }
                TextButton(onClick = { Updates.open(context, "${Updates.GITHUB_URL}/releases/latest") }) {
                    Text(stringResource(R.string.updates_latest))
                }
            },
        )
    }
}

@Composable
private fun ObtainiumButton(then: () -> Unit) {
    val context = LocalContext.current
    OutlinedButton(onClick = { Updates.addToObtainium(context); then() }) { Text(stringResource(R.string.updates_obtainium)) }
}

@Composable
private fun UpdateDialog(
    title: String,
    text: String,
    confirm: Pair<String, () -> Unit>,
    dismiss: Pair<String, () -> Unit>,
    extra: @Composable () -> Unit,
) = AlertDialog(
    onDismissRequest = dismiss.second,
    icon = { Icon(Icons.Rounded.Update, null) },
    title = { Text(title) },
    text = {
        Column {
            Text(text)
            Column(Modifier.padding(top = 12.dp)) { extra() }
        }
    },
    confirmButton = { Button(onClick = confirm.second) { Text(confirm.first) } },
    dismissButton = { TextButton(onClick = dismiss.second) { Text(dismiss.first) } },
)
