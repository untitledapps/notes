package app.untitlednotes.ui.groceries

import androidx.compose.material.icons.outlined.WrongLocation
import androidx.compose.material.icons.outlined.Place
import app.untitlednotes.ui.settings.NavRow

import app.untitlednotes.ui.places.PlacePicker

import app.untitlednotes.data.PlaceTrigger

import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.untitlednotes.R
import app.untitlednotes.data.AppViewModel
import app.untitlednotes.data.Aisle
import app.untitlednotes.ui.components.AccentPicker
import app.untitlednotes.ui.components.AccentDot
import androidx.compose.material3.ModalBottomSheet
import app.untitlednotes.ui.components.ConfirmDeleteButton
import app.untitlednotes.ui.components.SectionHeader
import app.untitlednotes.ui.components.dragHandle
import app.untitlednotes.ui.components.rememberReorderState
import app.untitlednotes.ui.components.reorderable
import app.untitlednotes.ui.components.segmentShape
import app.untitlednotes.ui.settings.SettingsPage
import app.untitlednotes.ui.settings.SwitchRow
import app.untitlednotes.ui.theme.swatch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.DisposableEffect

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoresScreen(vm: AppViewModel, onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val list = rememberLazyListState()
    val reorder = rememberReorderState(list, canMove = { it is Long }, onMove = vm::moveStore)
    var creating by remember { mutableStateOf(false) }

    // The hint shows on the first visit only.
    val hinted = remember { "stores" !in vm.settings.seenHints }
    DisposableEffect(Unit) {
        onDispose { if (hinted) vm.updateSettings { it.copy(seenHints = it.seenHints + "stores") } }
    }
    SettingsPage(
        stringResource(R.string.stores_and_aisles), onBack, state = list,
        floating = {
            ExtendedFloatingActionButton(
                onClick = { creating = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text(stringResource(R.string.new_store)) },
            )
        },
    ) {
        if (hinted) item(key = "hint") {
            Text(
                stringResource(R.string.stores_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 16.dp),
            )
        }
        itemsIndexed(vm.stores, key = { _, s -> s.id }) { i, store ->
            Surface(
                shape = segmentShape(i, vm.stores.size),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.reorderable(this, reorder, store.id).fillMaxWidth().padding(bottom = 2.dp),
            ) {
                Row(
                    Modifier.clickable { onOpen(store.id) }.padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(48.dp).dragHandle(reorder, store.id), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DragHandle, stringResource(R.string.reorder), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Box(Modifier.size(14.dp).clip(CircleShape).background(store.accent.swatch()))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        // Its reminder by place: a pin by the name, as on notes and tasks.
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(store.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f, fill = false))
                            store.place?.let { p ->
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    if (p.trigger == PlaceTrigger.Arrive) Icons.Outlined.Place else Icons.Outlined.WrongLocation,
                                    stringResource(if (p.trigger == PlaceTrigger.Arrive) R.string.place_arriving else R.string.place_leaving, p.name),
                                    Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Text(
                            if (!store.usesAisles) stringResource(R.string.simple_list) else pluralStringResource(R.plurals.aisles_count, store.aisles.size, store.aisles.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    // Made, it opens right away on its settings: aisles are the next thing to set.
    if (creating) {
        ModalBottomSheet(onDismissRequest = { creating = false }) {
            NewStoreForm(vm, Modifier.imePadding()) { id ->
                creating = false
                onOpen(id)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreEditorScreen(vm: AppViewModel, storeId: Long, onBack: () -> Unit) {
    val store = vm.store(storeId) ?: return
    val list = rememberLazyListState()
    val reorder = rememberReorderState(
        list,
        canMove = { it is Long },
        onMove = { a, b -> vm.moveAisle(storeId, a, b) },
    )
    var name by remember(storeId) { mutableStateOf(store.name) }
    var newAisle by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<Aisle?>(null) }
    var coloring by remember { mutableStateOf<Long?>(null) }
    var pickPlace by remember { mutableStateOf(false) }
    if (pickPlace) {
        PlacePicker(vm, store.place, onDismiss = { pickPlace = false }, everyVisitByDefault = true) { p ->
            pickPlace = false
            vm.updateStore(storeId) { it.copy(place = p) }
        }
    }

    SettingsPage(store.name.ifBlank { stringResource(R.string.store) }, onBack, state = list) {
        item(key = "name") {
            OutlinedTextField(
                name,
                { name = it; vm.updateStore(storeId) { s -> s.copy(name = it) } },
                label = { Text(stringResource(R.string.name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
        item(key = "color-h") { SectionHeader(stringResource(R.string.color)) }
        item(key = "color") {
            AccentPicker(store.accent, { a -> vm.updateStore(storeId) { it.copy(accent = a) } }, Modifier.padding(horizontal = 4.dp))
        }
        item(key = "place-h") { SectionHeader(stringResource(R.string.place)) }
        item(key = "place") {
            Surface(shape = segmentShape(0, 1), color = MaterialTheme.colorScheme.surfaceContainer) {
                NavRow(
                    store.place?.let { stringResource(if (it.trigger == PlaceTrigger.Arrive) R.string.place_arriving else R.string.place_leaving, it.name) }
                        ?: stringResource(R.string.store_place),
                    stringResource(R.string.store_place_sub),
                ) { pickPlace = true }
            }
        }
        item(key = "aisles-h") { SectionHeader(stringResource(R.string.aisles)) }
        item(key = "aisles-switch") {
            Surface(shape = segmentShape(0, 1), color = MaterialTheme.colorScheme.surfaceContainer) {
                SwitchRow(
                    stringResource(R.string.sort_by_aisle),
                    stringResource(R.string.sort_by_aisle_desc),
                    checked = store.aislesEnabled,
                ) { v -> vm.updateStore(storeId) { it.copy(aislesEnabled = v) } }
            }
        }
        if (store.aislesEnabled) {
            item(key = "aisles-gap") { Spacer(Modifier.size(12.dp)) }
            itemsIndexed(store.aisles, key = { _, a -> a.id }) { i, aisle ->
                Surface(
                    shape = segmentShape(i, store.aisles.size),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.reorderable(this, reorder, aisle.id).fillMaxWidth().padding(bottom = 2.dp),
                ) {
                    Row(Modifier.padding(start = 4.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).dragHandle(reorder, aisle.id), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.DragHandle, stringResource(R.string.reorder), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AccentDot(aisle.accent) { coloring = aisle.id }
                        Text(
                            aisle.name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f).clickable { renaming = aisle }.padding(vertical = 16.dp),
                        )
                        IconButton(onClick = { vm.deleteAisle(storeId, aisle.id) }) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.delete_aisle), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item(key = "aisle-add") {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(newAisle, { newAisle = it }, Modifier.weight(1f), placeholder = { Text(stringResource(R.string.new_aisle)) }, singleLine = true)
                    IconButton(onClick = { vm.addAisle(storeId, newAisle); newAisle = "" }, enabled = newAisle.isNotBlank()) {
                        Icon(Icons.Rounded.Add, stringResource(R.string.add_aisle))
                    }
                }
            }
        }
        item(key = "danger") {
            Row(Modifier.fillMaxWidth().padding(top = 32.dp), horizontalArrangement = Arrangement.Center) {
                ConfirmDeleteButton(
                    label = stringResource(R.string.delete_store),
                    armedLabel = stringResource(R.string.delete_store_armed),
                    onConfirm = { onBack(); vm.deleteStore(storeId) },
                )
            }
        }
    }

    coloring?.let { aisleId ->
        val aisle = store.aisles.firstOrNull { it.id == aisleId }
        if (aisle == null) coloring = null else ModalBottomSheet(onDismissRequest = { coloring = null }) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp)) {
                Text(stringResource(R.string.aisle_color, aisle.name), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 16.dp))
                AccentPicker(aisle.accent, { vm.setAisleAccent(storeId, aisleId, it) })
            }
        }
    }

    renaming?.let { aisle ->
        NameDialog(stringResource(R.string.rename_aisle), aisle.name, onDismiss = { renaming = null }) {
            vm.renameAisle(storeId, aisle.id, it)
            renaming = null
        }
    }
}

@Composable
internal fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(text, { text = it }, singleLine = true, placeholder = { Text(stringResource(R.string.name)) }) },
        confirmButton = { TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
