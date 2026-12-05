package app.untitlednotes.ui.groceries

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
import androidx.compose.ui.unit.dp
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
        "Stores & aisles", onBack, state = list,
        floating = {
            ExtendedFloatingActionButton(
                onClick = { creating = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("New store") },
            )
        },
    ) {
        if (hinted) item(key = "hint") {
            Text(
                "Drag to reorder. Aisles sort your list in shop order.",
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
                        Icon(Icons.Rounded.DragHandle, "Reorder", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Box(Modifier.size(14.dp).clip(CircleShape).background(store.accent.swatch()))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(store.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (!store.usesAisles) "Simple list" else if (store.aisles.size == 1) "1 aisle" else "${store.aisles.size} aisles",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (creating) {
        NameDialog("New store", "", onDismiss = { creating = false }) { name ->
            creating = false
            onOpen(vm.addStore(name))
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

    SettingsPage(store.name.ifBlank { "Store" }, onBack, state = list) {
        item(key = "name") {
            OutlinedTextField(
                name,
                { name = it; vm.updateStore(storeId) { s -> s.copy(name = it) } },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
        item(key = "color-h") { SectionHeader("Color") }
        item(key = "color") {
            AccentPicker(store.accent, { a -> vm.updateStore(storeId) { it.copy(accent = a) } }, Modifier.padding(horizontal = 4.dp))
        }
        item(key = "aisles-h") { SectionHeader("Aisles") }
        item(key = "aisles-switch") {
            Surface(shape = segmentShape(0, 1), color = MaterialTheme.colorScheme.surfaceContainer) {
                SwitchRow(
                    "Sort by aisle",
                    "Group the list by aisle, in the order below",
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
                            Icon(Icons.Rounded.DragHandle, "Reorder", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AccentDot(aisle.accent) { coloring = aisle.id }
                        Text(
                            aisle.name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f).clickable { renaming = aisle }.padding(vertical = 16.dp),
                        )
                        IconButton(onClick = { vm.deleteAisle(storeId, aisle.id) }) {
                            Icon(Icons.Rounded.Close, "Delete aisle", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item(key = "aisle-add") {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(newAisle, { newAisle = it }, Modifier.weight(1f), placeholder = { Text("New aisle") }, singleLine = true)
                    IconButton(onClick = { vm.addAisle(storeId, newAisle); newAisle = "" }, enabled = newAisle.isNotBlank()) {
                        Icon(Icons.Rounded.Add, "Add aisle")
                    }
                }
            }
        }
        item(key = "danger") {
            Row(Modifier.fillMaxWidth().padding(top = 32.dp), horizontalArrangement = Arrangement.Center) {
                ConfirmDeleteButton(
                    label = "Delete store",
                    armedLabel = "Tap again: its list goes too",
                    onConfirm = { onBack(); vm.deleteStore(storeId) },
                )
            }
        }
    }

    coloring?.let { aisleId ->
        val aisle = store.aisles.firstOrNull { it.id == aisleId }
        if (aisle == null) coloring = null else ModalBottomSheet(onDismissRequest = { coloring = null }) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp)) {
                Text("${aisle.name} color", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 16.dp))
                AccentPicker(aisle.accent, { vm.setAisleAccent(storeId, aisleId, it) })
            }
        }
    }

    renaming?.let { aisle ->
        NameDialog("Rename aisle", aisle.name, onDismiss = { renaming = null }) {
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
        text = { OutlinedTextField(text, { text = it }, singleLine = true, placeholder = { Text("Name") }) },
        confirmButton = { TextButton(onClick = { onConfirm(text) }, enabled = text.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
