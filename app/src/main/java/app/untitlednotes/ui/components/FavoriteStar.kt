package app.untitlednotes.ui.components

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import app.untitlednotes.R
import io.github.untitledapps.kit.components.IconSwap

/**
 * The favorite star: outlined in the usual icon color when off, filled in the note's
 * [color] when on, with the shared icon swap.
 */
@Composable
fun FavoriteStar(favorite: Boolean, color: Color, offColor: Color, modifier: Modifier = Modifier) {
    IconSwap(favorite, modifier) { on ->
        Icon(
            if (on) Icons.Rounded.Star else Icons.Rounded.StarOutline,
            if (on) stringResource(R.string.remove_favorite) else stringResource(R.string.add_favorite),
            tint = if (on) color else offColor,
        )
    }
}
