package app.untitlednotes.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer

/** Container color of the + buttons, also used by the panels they grow into. */
val addFabColor: Color @Composable get() = MaterialTheme.colorScheme.primaryContainer

/**
 * The + button of every tab (Notes, Tasks, Groceries): same color, shape and size,
 * "+ label" folding into a plain + while the list is scrolled. [open] turns the + into
 * a × while the form it opened is showing.
 */
@Composable
fun AddFab(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    open: Boolean = false,
) {
    val rotation by animateFloatAsState(if (open) 45f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "fab")
    ExtendedFloatingActionButton(
        onClick = onClick,
        expanded = expanded,
        icon = { Icon(Icons.Rounded.Add, null, Modifier.graphicsLayer { rotationZ = rotation }) },
        text = { Text(label) },
        containerColor = addFabColor,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.large,
        modifier = modifier,
    )
}
