package app.untitlednotes.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.untitledapps.kit.settings.SettingsSections
import io.github.untitledapps.kit.settings.rememberSettingsSections
import io.github.untitledapps.kit.theme.Look
import io.github.untitledapps.kit.theme.UntitledTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A settings section whose first row stays at the top while the section scrolls. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PinnedRowTest {
    @get:Rule val compose = createComposeRule()

    private val state = LazyListState()
    private lateinit var sections: SettingsSections

    private fun row(name: String): @Composable () -> Unit = { Box(Modifier.fillMaxWidth().height(100.dp)) { Text(name) } }
    private fun rows(name: String) = Array(12) { row("$name $it") }

    private fun show(pinned: Boolean = true) {
        compose.setContent {
            UntitledTheme(Look()) {
                sections = rememberSettingsSections(emptyMap()).also { it.list = state }
                // Room at the end: any item can be scrolled to the top.
                LazyColumn(Modifier.height(500.dp), state, contentPadding = PaddingValues(bottom = 500.dp)) {
                    with(sections) {
                        section("One", *rows("one"), pinned = pinned)
                        section("Two", *rows("two"))
                        section("Three", *rows("three"))
                    }
                }
            }
        }
        compose.onNodeWithText("One").performClick()
        compose.waitForIdle()
    }

    private fun scrollTo(index: Int, offset: Int = 0) { compose.runOnIdle { runBlocking { state.scrollToItem(index, offset) } }; compose.waitForIdle() }
    private fun top(key: String) = compose.runOnIdle { state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }?.offset }
    private fun end() = compose.runOnIdle { state.layoutInfo.visibleItemsInfo.first { it.key == "end-One" }.offset }

    @Test fun theFirstRowStaysAtTheTopOfItsSection() {
        show()
        scrollTo(6)
        assertEquals(0, top("s-One-0"))
    }

    @Test fun withoutTheOptionItScrollsAway() {
        show(pinned = false)
        scrollTo(6)
        assertEquals(null, top("s-One-0"))
    }

    @Test fun itLeavesWithItsSection() {
        show()
        // The last row under it, half gone: the pinned row is pushed out with it.
        scrollTo(12, 50)
        val row = compose.runOnIdle { state.layoutInfo.visibleItemsInfo.first { it.key == "s-One-0" } }
        assertTrue("pushed out", row.offset < 0)
        assertEquals(end(), row.offset + row.size)
        scrollTo(14)
        val gone = compose.runOnIdle { state.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "s-One-0" } }
        assertTrue("nothing left over the next section", gone == null || gone.offset + gone.size <= 0)
        assertEquals(0, top("s-Two"))
    }

    /** Whether the pinned row's card covers the point [dp] in from both sides of its top left corner. */
    private fun covers(dp: Int): Boolean {
        val top = top("s-One-0")!!
        val px = with(compose.density) { dp.dp.roundToPx() }
        val shot = compose.onRoot().captureToImage().toPixelMap()
        return shot[px, top + px] == shot[shot.width / 2, top + px]
    }

    @Test fun itsTopCornersRoundWhileItIsHeld() {
        show()
        scrollTo(0)
        assertTrue("square in its place", covers(2))
        val header = compose.runOnIdle { state.layoutInfo.visibleItemsInfo.first { it.key == "s-One" }.size }
        // Held by 12 dp, half the way: neither square nor as round as the header.
        scrollTo(0, header + with(compose.density) { 12.dp.roundToPx() })
        assertTrue("already rounder", !covers(2))
        assertTrue("not all the way", covers(6))
        scrollTo(6)
        assertTrue("round while held", !covers(6))
        scrollTo(0)
        assertTrue("square again", covers(2))
    }

    /** Folding the pinned section above takes all its items away: the opened one must still be found. */
    @Test fun theNextSectionOpensInView() {
        for (title in listOf("Two", "Three")) {
            if (title == "Two") show() else { compose.runOnIdle { sections.openAndReveal("One") }; compose.waitForIdle() }
            scrollTo(13)
            compose.onNodeWithText(title).performClick()
            compose.waitForIdle()
            assertEquals(listOf(title), compose.runOnIdle { sections.open.toList() })
            val at = top("s-$title")
            assertTrue("$title's header near the top: $at", at != null && at in 0..60)
            assertTrue(compose.onAllNodes(hasText("one 0")).fetchSemanticsNodes().isEmpty())
        }
    }
}
