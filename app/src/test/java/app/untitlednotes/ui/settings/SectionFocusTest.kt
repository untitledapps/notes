package app.untitlednotes.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.untitledapps.kit.settings.rememberSettingsSections
import io.github.untitledapps.kit.theme.Look
import io.github.untitledapps.kit.theme.UntitledTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Where a settings section opened from low on the screen ends up. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37], qualifiers = "mdpi")
class SectionFocusTest {
    @get:Rule val compose = createComposeRule()

    private val state = LazyListState()

    /** Opens a section of [count] rows whose header is at the bottom of the list: its rows are off screen. */
    private fun openLow(count: Int, pinned: Boolean = false) {
        val rows = Array<@Composable () -> Unit>(count) { { Box(Modifier.fillMaxWidth().height(60.dp)) { Text("row $it") } } }
        compose.setContent {
            UntitledTheme(Look()) {
                val sections = rememberSettingsSections(emptyMap()).also { it.list = state }
                LazyColumn(Modifier.height(500.dp), state) {
                    item { Box(Modifier.height(400.dp)) }
                    with(sections) { section("Low", *rows, pinned = pinned) }
                    item { Box(Modifier.height(1000.dp)) }
                }
            }
        }
        compose.onNodeWithText("Low").performClick()
        compose.waitForIdle()
    }

    /** The room above and below the card. */
    private fun room(): Pair<Int, Int> = compose.runOnIdle {
        val card = state.layoutInfo.visibleItemsInfo.filter { (it.key as? String)?.startsWith("s-Low") == true }
        card.first().offset to state.layoutInfo.viewportEndOffset - card.last().let { it.offset + it.size }
    }

    @Test fun aShortSectionIsCentered() {
        openLow(3)
        val (above, below) = room()
        assertTrue("$above above, $below below", above > 50 && above - below in -2..2)
    }

    @Test fun aShortPinnedSectionIsCentered() {
        openLow(3, pinned = true)
        val (above, below) = room()
        assertTrue("$above above, $below below", above > 50 && above - below in -2..2)
    }

    @Test fun aSectionTooTallStartsNearTheTop() {
        openLow(12)
        assertEquals(8, room().first)
    }
}
