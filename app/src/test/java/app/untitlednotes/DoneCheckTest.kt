package app.untitlednotes

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.untitledapps.kit.components.DoneCheck
import io.github.untitledapps.kit.theme.Accent
import io.github.untitledapps.kit.theme.Look
import io.github.untitledapps.kit.theme.UntitledTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The check of a finished store comes in spinning, and ends upright. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37], qualifiers = "w320dp-h640dp-mdpi")
class DoneCheckTest {
    @get:Rule val compose = createComposeRule()

    @Test fun itSpinsIn() {
        var done by mutableStateOf(false)
        compose.setContent {
            UntitledTheme(Look()) {
                Row(Modifier.height(60.dp), verticalAlignment = Alignment.CenterVertically) { DoneCheck(done, Accent.None, "Done") }
            }
        }
        compose.mainClock.autoAdvance = false
        done = true
        // Turned, a square takes more height than it has.
        val heights = List(60) {
            compose.mainClock.advanceTimeByFrame()
            compose.onAllNodes(hasContentDescription("Done"), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.boundsInRoot?.height ?: 0f
        }
        assertTrue("tallest: ${heights.max()}", heights.max() > 15.5f)
        assertEquals(13f, heights.last(), 0.6f)
    }
}
