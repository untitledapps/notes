package app.untitlednotes.ui

import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import io.github.untitledapps.kit.components.LocalPageOnTop
import androidx.compose.ui.test.onAllNodesWithText
import androidx.activity.compose.BackHandler
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.untitledapps.kit.components.PageHost
import io.github.untitledapps.kit.components.PredictiveBackPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * A page slides in over the one under it. Back shows that one while the page follows the finger;
 * let go, it pops once; cancelled, nothing changes. The page's own back stays out.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class PageHostTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()
    private val stack = mutableStateListOf("A", "B")
    private var ownBack = false
    private var pops = 0

    private fun show() = compose.setContent {
        PageHost(stack, onBack = { pops++; stack.removeAt(stack.lastIndex) }) { page ->
            if (page == "B") PredictiveBackPage({ ownBack = true }) { m -> Text("Page B", m) } else Text("Page A")
        }
    }

    private fun swipe(progress: Float) = compose.runOnIdle {
        val back = compose.activity.onBackPressedDispatcher
        back.dispatchOnBackStarted(BackEventCompat(5f, 1000f, 0f, BackEventCompat.EDGE_LEFT))
        back.dispatchOnBackProgressed(BackEventCompat(300f, 1100f, progress, BackEventCompat.EDGE_LEFT))
    }

    @Test fun theSwipeShowsThePageUnderItThenPopsOnce() {
        show()
        compose.onNodeWithText("Page A").assertDoesNotExist()
        swipe(0.5f)
        compose.onNodeWithText("Page A").assertExists()
        compose.onNodeWithText("Page B").assertExists()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("Page B").assertDoesNotExist()
        assertEquals(listOf("A"), stack.toList())
        assertEquals(1, pops)
        assertFalse("the page's own back stays quiet", ownBack)
    }

    @Test fun aCancelledSwipeChangesNothing() {
        show()
        swipe(0.6f)
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.dispatchOnBackCancelled() }
        compose.waitForIdle()
        compose.onNodeWithText("Page A").assertDoesNotExist()
        compose.onNodeWithText("Page B").assertExists()
        assertEquals(listOf("A", "B"), stack.toList())
        assertEquals(0, pops)
    }

    @Test fun theBackButtonWithNoSwipeStillGoesBack() {
        show()
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertEquals(listOf("A"), stack.toList())
        compose.onNodeWithText("Page A").assertExists()
    }

    /** Where page [name] is drawn, its scaling included. */
    private fun left(name: String) = compose.onNodeWithText(name).fetchSemanticsNode().positionInRoot.x

    /** A swipe [ms] after B opens moves both pages, B over A, and still goes back. */
    private fun swipeWhileOpening(ms: Long) {
        stack.removeAt(1)
        compose.setContent {
            PageHost(stack, onBack = { pops++; stack.removeAt(stack.lastIndex) }, transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(600)) }) { page ->
                Box(Modifier.fillMaxSize().background(if (page == "A") Color.Red else Color.Blue)) { Text("Page $page") }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        // The clock is stopped: tell Compose about the change by hand.
        compose.runOnUiThread { stack.add("B"); Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeBy(ms)
        val back = compose.activity.onBackPressedDispatcher
        compose.runOnUiThread { back.dispatchOnBackStarted(BackEventCompat(5f, 1000f, 0f, BackEventCompat.EDGE_LEFT)) }
        for (p in listOf(0.2f, 0.4f, 0.6f)) {
            compose.mainClock.advanceTimeBy(48)
            compose.runOnUiThread { back.dispatchOnBackProgressed(BackEventCompat(600f * p, 1000f, p, BackEventCompat.EDGE_LEFT)) }
        }
        compose.mainClock.advanceTimeBy(100)
        assertTrue("B follows the finger, $ms ms in", left("Page B") > 5f)
        val m = compose.onRoot().captureToImage().toPixelMap()
        assertEquals("B is over A, $ms ms in", Color.Blue, m[m.width / 2, m.height / 2])
        compose.runOnUiThread { back.onBackPressed() }
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(listOf("A"), stack.toList())
        assertEquals(1, pops)
        compose.onNodeWithText("Page A").assertExists()
        compose.onNodeWithText("Page B").assertDoesNotExist()
        assertEquals("A is back in place", 0f, left("Page A"), 0.5f)
    }

    @Test fun aSwipeRightAfterOpeningMovesThePages() = swipeWhileOpening(50)

    @Test fun aSwipeWhileOpeningMovesThePages() = swipeWhileOpening(300)

    @Test fun aSecondSwipeDuringTheFirstOnesEndGoesBackTwice() {
        stack.add("C")
        show()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val back = compose.activity.onBackPressedDispatcher
        repeat(2) {
            compose.runOnUiThread { back.dispatchOnBackStarted(BackEventCompat(5f, 1000f, 0f, BackEventCompat.EDGE_LEFT)) }
            compose.mainClock.advanceTimeBy(32)
            compose.runOnUiThread { back.dispatchOnBackProgressed(BackEventCompat(300f, 1000f, 0.5f, BackEventCompat.EDGE_LEFT)) }
            compose.mainClock.advanceTimeBy(32)
            compose.runOnUiThread { back.onBackPressed() }
            compose.mainClock.advanceTimeBy(100)
        }
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(listOf("A"), stack.toList())
        compose.onNodeWithText("Page A").assertExists()
        assertEquals(0f, left("Page A"), 0.5f)
    }

    /** The page under it is there from the first moments, whatever frame the swipe starts on. */
    @Test fun thePageUnderItAlwaysShows() {
        stack.removeAt(1)
        show()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val back = compose.activity.onBackPressedDispatcher
        val missing = mutableListOf<Int>()
        for (ms in 0..160 step 8) {
            compose.runOnUiThread { stack.add("B"); Snapshot.sendApplyNotifications() }
            compose.mainClock.advanceTimeBy(ms.toLong(), ignoreFrameDuration = true)
            if (!back.hasEnabledCallbacks()) { compose.mainClock.advanceTimeByFrame() }
            compose.runOnUiThread { back.dispatchOnBackStarted(BackEventCompat(5f, 1000f, 0f, BackEventCompat.EDGE_LEFT)) }
            repeat(3) {
                compose.runOnUiThread { back.dispatchOnBackProgressed(BackEventCompat(300f, 1000f, 0.5f, BackEventCompat.EDGE_LEFT)) }
                compose.mainClock.advanceTimeBy(100)
            }
            if (compose.onAllNodesWithText("Page A").fetchSemanticsNodes(false).isEmpty() || left("Page B") <= 5f) missing += ms
            compose.runOnUiThread { back.onBackPressed() }
            compose.mainClock.advanceTimeBy(2_000)
            assertEquals("after $ms ms", listOf("A"), stack.toList())
        }
        assertEquals("A missing or B still, by start time (ms)", emptyList<Int>(), missing)
    }

    /** The page under keeps its own back handler (tabs…) while B opens: it must not take B's back. */
    @Test fun backWhileOpeningIsTheOpenedPagesNotTheOneUnder() {
        stack.removeAt(1)
        var tabs = 0
        compose.setContent {
            PageHost(stack, onBack = { pops++; stack.removeAt(stack.lastIndex) }, transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(600)) }) { page ->
                if (page == "A") BackHandler(enabled = LocalPageOnTop.current) { tabs++ }
                Text("Page $page")
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { stack.add("B"); Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeBy(100)
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(0, tabs)
        assertEquals(listOf("A"), stack.toList())
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.mainClock.advanceTimeBy(100)
        assertEquals("alone, A has its own back again", 1, tabs)
    }

    private fun ev(p: Float) = BackEventCompat(600f * p, 1000f, p, BackEventCompat.EDGE_LEFT)
    private var taps = mutableListOf<String>()

    /** Three colored pages, B over A and C over B, with the clock stopped. */
    private fun three() {
        stack.add("C")
        val colors = mapOf("A" to Color.Red, "B" to Color.Green, "C" to Color.Blue, "D" to Color.Yellow)
        compose.setContent {
            PageHost(stack, onBack = { pops++; stack.removeAt(stack.lastIndex) }) { page ->
                Box(Modifier.fillMaxSize().background(colors.getValue(page)).pointerInput(Unit) { detectTapGestures { taps += page } }) { Text("Page $page") }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
    }

    private fun drag() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.dispatchOnBackStarted(ev(0f)) }
        compose.mainClock.advanceTimeBy(64)
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.dispatchOnBackProgressed(ev(0.6f)) }
        compose.mainClock.advanceTimeBy(100)
    }

    private fun letGo(ms: Long) {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.mainClock.advanceTimeBy(ms)
    }

    private fun center() = compose.onRoot().captureToImage().toPixelMap().let { it[it.width / 2, it.height / 2] }

    @Test fun theSecondBackInARowKeepsThePageLeavingOnTop() {
        three()
        drag(); letGo(2_000)
        drag()
        assertEquals("B, leaving, is over A", Color.Green, center())
        letGo(2_000)
        assertEquals(Color.Red, center())
        assertEquals(listOf("A"), stack.toList())
    }

    @Test fun aPageOpenedWhileAnotherLeavesStays() {
        three()
        drag(); letGo(100)
        compose.runOnUiThread { stack.add("D"); Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(listOf("A", "B", "D"), stack.toList())
        assertEquals(1, pops)
        assertEquals(Color.Yellow, center())
    }

    @Test fun aTapGoesToThePageSeenNotToTheOneThatLeft() {
        three()
        drag(); letGo(250)
        compose.onRoot().performTouchInput { click(center) }
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(listOf("B"), taps)
    }

    /** Seen, not only there: a page still fading out when the swipe starts must come back whole. */
    @Test fun thePageUnderItIsSeenEvenWhenItWasFadingOut() {
        stack.removeAt(1)
        compose.setContent {
            PageHost(
                stack, onBack = { pops++; stack.removeAt(stack.lastIndex) },
                transitionSpec = { (slideInHorizontally(tween(350)) { it / 4 } + fadeIn(tween(350))) togetherWith (slideOutHorizontally(tween(350)) { -it / 4 } + fadeOut(tween(350))) },
            ) { page -> Box(Modifier.fillMaxSize().background(if (page == "A") Color.Red else Color.Blue)) }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val unseen = mutableListOf<Int>()
        for (ms in listOf(16, 32, 48, 80, 160, 320, 480)) {
            compose.runOnUiThread { stack.add("B"); Snapshot.sendApplyNotifications() }
            compose.mainClock.advanceTimeBy(ms.toLong())
            drag()
            compose.mainClock.advanceTimeBy(300)
            // Left of the page leaving: the other one, red under its scrim.
            val edge = compose.onRoot().captureToImage().toPixelMap().let { it[it.width / 10, it.height / 2] }
            if (edge.red < 0.1f || edge.green > 0.05f || edge.blue > 0.05f) unseen += ms
            letGo(2_000)
            assertEquals(listOf("A"), stack.toList())
        }
        assertEquals("page under not seen, by start time (ms)", emptyList<Int>(), unseen)
    }

    /** With the clock stopped, the red page A and the blue B that opens over it. */
    private fun opening(ms: Long) {
        stack.removeAt(1)
        compose.setContent {
            PageHost(stack, onBack = { pops++; stack.removeAt(stack.lastIndex) }) { page ->
                Box(Modifier.fillMaxSize().background(if (page == "A") Color.Red else Color.Blue)) { Text("Page $page") }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { stack.add("B"); Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeBy(ms)
    }

    private fun pixel(x: Float) = compose.onRoot().captureToImage().toPixelMap().let { it[(it.width * x).toInt(), it.height / 2] }
    private val width get() = compose.onRoot().fetchSemanticsNode().size.width.toFloat()

    @Test fun aPageOpensFromTheRightOverTheOne() {
        opening(130)
        val x = left("Page B")
        assertTrue("on its way in: $x", x > 5f && x < width)
        assertTrue("A is still seen under it", pixel(0.1f).red > 0.3f)
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(0f, left("Page B"), 0.5f)
        assertEquals(Color.Blue, pixel(0.1f))
        compose.onNodeWithText("Page A").assertDoesNotExist()
    }

    /** Building the page is slow on a phone: the move must not run meanwhile, or its start is lost. */
    @Test fun theMoveWaitsForThePageToBeDrawn() {
        opening(0)
        var frames = 0
        while (compose.onAllNodesWithText("Page B").fetchSemanticsNodes(false).isEmpty() && frames++ < 10) compose.mainClock.advanceTimeByFrame()
        assertEquals("built out of sight", width, left("Page B"), 0.5f)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("still there on the next frame", width, left("Page B"), 0.5f)
        compose.mainClock.advanceTimeBy(100)
        assertTrue("then on its way", left("Page B") < width * 0.9f)
    }

    @Test fun thePageStaysUnderTheFinger() {
        opening(2_000)
        val back = compose.activity.onBackPressedDispatcher
        fun at(x: Float) = BackEventCompat(x, 900f, 0.1f, BackEventCompat.EDGE_LEFT)
        compose.runOnUiThread { back.dispatchOnBackStarted(at(20f)) }
        for (x in listOf(20f, 120f, 320f, 220f)) {
            compose.mainClock.advanceTimeBy(48)
            compose.runOnUiThread { back.dispatchOnBackProgressed(at(x)) }
            compose.mainClock.advanceTimeBy(48)
            assertEquals(x - 20f, left("Page B"), 1f)
        }
        // Still while the finger is.
        compose.mainClock.advanceTimeBy(500)
        assertEquals(200f, left("Page B"), 1f)
        compose.runOnUiThread { back.dispatchOnBackCancelled() }
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(0f, left("Page B"), 0.5f)
        assertEquals(listOf("A", "B"), stack.toList())
    }

    /** Taken on its way in, the page stays where it is: it does not jump into place first. */
    @Test fun aSwipeWhileOpeningTakesThePageWhereItIs() {
        opening(130)
        compose.runOnUiThread {
            compose.activity.onBackPressedDispatcher.dispatchOnBackStarted(ev(0f))
            compose.activity.onBackPressedDispatcher.dispatchOnBackProgressed(ev(0.01f))
        }
        compose.mainClock.advanceTimeBy(48)
        val x = left("Page B")
        assertTrue("on its way in: $x", x > width * 0.1f)
        compose.mainClock.advanceTimeBy(500)
        assertEquals("held there", x, left("Page B"), 1f)
        letGo(2_000)
        assertEquals(listOf("A"), stack.toList())
        assertEquals(Color.Red, pixel(0.5f))
    }

    /** The back arrow of a page: it leaves by the right, as with the gesture. */
    @Test fun leavingByTheArrowSlidesOut() {
        opening(2_000)
        compose.runOnUiThread { stack.removeAt(1); Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeBy(130)
        assertTrue(left("Page B") > 5f)
        assertTrue("A is under it", pixel(0.05f).red > 0.3f)
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(Color.Red, pixel(0.5f))
        assertEquals(0f, left("Page A"), 0.5f)
        compose.onNodeWithText("Page B").assertDoesNotExist()
    }
}
