package app.untitlednotes.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.untitlednotes.R
import app.untitlednotes.data.Changelog
import app.untitlednotes.data.Release
import app.untitlednotes.ui.components.enterStagger
import kotlinx.coroutines.launch

/**
 * "What's new": the app logo and name, the changes of this version, older
 * versions on demand. [onNeverShow] turns off the automatic display.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewSheet(version: String, onDismiss: () -> Unit, onNeverShow: (() -> Unit)?) {
    val context = LocalContext.current
    val releases = remember { Changelog.load(context) }
    val current = releases.firstOrNull { it.version == version } ?: releases.firstOrNull()
    val older = releases.filter { it !== current }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var showOlder by remember { mutableStateOf(false) }
    fun close(then: () -> Unit) { scope.launch { sheet.hide() }.invokeOnCompletion { then() } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.size(64.dp)) {
                    Image(
                        painterResource(R.drawable.ic_launcher_foreground), null,
                        Modifier.size(64.dp),
                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        stringResource(R.string.whats_new_in, current?.version ?: version),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            current?.changes?.forEachIndexed { i, change -> Change(change, Modifier.enterStagger(i + 1)) }
                ?: Text(stringResource(R.string.no_notes_for_version), color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (older.isNotEmpty()) {
                val rotation by animateFloatAsState(if (showOlder) 180f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "older")
                Row(
                    Modifier
                        .padding(top = 16.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showOlder = !showOlder }
                        .padding(vertical = 10.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.earlier_versions), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Icon(Icons.Rounded.ExpandMore, null, Modifier.rotate(rotation))
                }
                AnimatedVisibility(showOlder) {
                    Column { older.forEach { OlderRelease(it) } }
                }
            }

            Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                if (onNeverShow != null) {
                    TextButton(onClick = { close { onNeverShow() } }) { Text(stringResource(R.string.dont_show_at_launch)) }
                    Spacer(Modifier.width(8.dp))
                }
                Button(onClick = { close(onDismiss) }) { Text(stringResource(R.string.got_it)) }
            }
        }
    }
}

@Composable
private fun Change(item: Release.Item, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp).size(6.dp)) {}
            Spacer(Modifier.width(12.dp))
            // A change with points under it is their heading: "Tasks", then what's new in them.
            Text(
                item.text,
                style = if (item.details.isEmpty()) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
        }
        item.details.forEach { detail ->
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, top = 2.dp, bottom = 2.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(top = 8.dp).size(4.dp)) {}
                Spacer(Modifier.width(10.dp))
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun OlderRelease(release: Release) {
    Column(Modifier.padding(top = 12.dp)) {
        Text(release.version, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        release.changes.forEach { Change(it) }
    }
}
