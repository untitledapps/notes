package app.untitlednotes

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.untitlednotes.data.SharedText
import app.untitlednotes.data.Store
import app.untitlednotes.ui.theme.UntitledTheme
import kotlinx.coroutines.launch

/**
 * "Share › Untitled Notes" from any app: a small sheet over that app to keep the text as a
 * note, a task or grocery items. Saved at once; the other app stays where it was.
 */
class ShareActivity : ComponentActivity() {
    private val store by lazy { app.store }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val shared = SharedText(
            intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty(),
            intent.getStringExtra(Intent.EXTRA_SUBJECT),
        )
        if (intent.action != Intent.ACTION_SEND || shared.isEmpty) {
            Toast.makeText(this, R.string.share_nothing, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setContent {
            UntitledTheme(store.settings) {
                ShareSheet(shared, onDismiss = ::finish)
            }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun ShareSheet(shared: SharedText, onDismiss: () -> Unit) {
        val s = store.settings
        val stores = store.stores.toList()
        var pickingStore by remember { mutableStateOf(false) }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .navigationBarsPadding()
                    .clickable(remember { MutableInteractionSource() }, indication = null) { }, // taps inside never close
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        stringResource(if (pickingStore) R.string.share_which_store else R.string.share_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    val (title, body) = shared.asNote()
                    Text(
                        listOf(title, body).filter { it.isNotEmpty() }.joinToString("\n"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (pickingStore) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            stores.forEach { st -> FilledTonalButton(onClick = { addGroceries(shared, st) }) { Text(st.name) } }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (s.notesOn) Choice(Icons.Rounded.EditNote, stringResource(R.string.tab_notes), Modifier.weight(1f)) { addNote(shared) }
                            if (s.tasksOn) Choice(Icons.Rounded.TaskAlt, stringResource(R.string.tab_tasks), Modifier.weight(1f)) { addTask(shared) }
                            if (s.groceriesOn && stores.isNotEmpty()) Choice(Icons.Rounded.ShoppingCart, stringResource(R.string.tab_groceries), Modifier.weight(1f)) {
                                if (stores.size == 1) addGroceries(shared, stores.single()) else pickingStore = true
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    }
                }
            }
        }
    }

    @Composable
    private fun Choice(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
        FilledTonalButton(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, Modifier.size(24.dp))
                Spacer(Modifier.height(6.dp))
                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    private fun addNote(shared: SharedText) {
        val (title, body) = shared.asNote()
        val id = store.newNote()
        store.updateNote(id) { it.copy(title = title, body = body) }
        done(getString(R.string.share_note_added))
    }

    private fun addTask(shared: SharedText) {
        val (text, detail) = shared.asTask()
        store.addTask(text, detail, store.settings.defaultTaskAccent, reminder = null)
        done(getString(R.string.share_task_added))
    }

    private fun addGroceries(shared: SharedText, st: Store) {
        val items = shared.asGroceries()
        items.forEach { store.addGrocery(st.id, it, "", null) }
        done(resources.getQuantityString(R.plurals.share_items_added, items.size, items.size, st.name))
    }

    /** Saved and shown everywhere (widgets, notification) before the sheet goes. */
    private fun done(message: String) {
        val app = app
        store.scope.launch { app.commit() }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        finish()
    }
}
