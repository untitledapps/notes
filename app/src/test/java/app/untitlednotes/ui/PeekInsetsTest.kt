package app.untitlednotes.ui

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.ui.components.PeekHost
import app.untitlednotes.ui.components.PeekState
import app.untitlednotes.ui.components.rememberPeekState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A card opened over the list stays clear of what the system puts on the sides of a turned screen. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [26, 37], qualifiers = "w800dp-h360dp-land-mdpi")
class PeekInsetsTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var peek: PeekState

    /** The card's left and right margins once the system takes [left] and [right] px of the [type]. */
    private fun margins(type: Int, left: Int, right: Int): Pair<Int, Int> {
        compose.runOnUiThread {
            val insets = WindowInsetsCompat.Builder().setInsets(type, Insets.of(left, 0, right, 0)).build()
            // Straight to the content: the test window would keep the bars for itself.
            ViewCompat.dispatchApplyWindowInsets(compose.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0), insets)
        }
        compose.waitForIdle()
        val card = compose.onNodeWithTag("card").fetchSemanticsNode().boundsInRoot
        val width = compose.onRoot().fetchSemanticsNode().boundsInRoot.width
        return card.left.toInt() to (width - card.right).toInt()
    }

    private fun open() {
        compose.setContent { peek = rememberPeekState(); PeekHost(peek) }
        compose.runOnIdle { peek.open("a", Color.Red, 20.dp) { Box(Modifier.testTag("card").fillMaxWidth().height(100.dp)) } }
        compose.waitForIdle() // it listens to the insets once drawn
    }

    @Test fun itLeavesTheButtonsOnTheSideFree() {
        open()
        assertEquals(16 to 16 + 48, margins(WindowInsetsCompat.Type.navigationBars(), 0, 48))
    }

    @Test fun onEitherSide() {
        open()
        assertEquals(16 + 48 to 16, margins(WindowInsetsCompat.Type.navigationBars(), 48, 0))
    }

    /** The camera on one side, the buttons on the other. Screens have cutouts from Android 9. */
    @Test @Config(sdk = [37]) fun itLeavesTheCameraFree() {
        open()
        assertEquals(16 + 40 to 16, margins(WindowInsetsCompat.Type.displayCutout(), 40, 0))
    }

    @Test fun withNothingOnTheSidesItKeepsItsMargins() {
        open()
        assertEquals(16 to 16, margins(WindowInsetsCompat.Type.navigationBars(), 0, 0))
    }
}
