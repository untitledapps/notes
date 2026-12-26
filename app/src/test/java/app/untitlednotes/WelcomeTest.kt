package app.untitlednotes

import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.data.AppSettings
import app.untitlednotes.ui.TOUR_SEEN
import io.github.untitledapps.kit.tour.Tour
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import javax.imageio.ImageIO

/** From the first screen to "Take a quick tour?", whose card its logo lands in. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class WelcomeTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val store get() = ApplicationProvider.getApplicationContext<UntitledApp>().store
    private lateinit var before: AppSettings

    @Before fun fresh() {
        startTestJobs(ApplicationProvider.getApplicationContext())
        before = store.settings
        store.updateSettings { AppSettings() }
        Tour.step = null
    }

    @After fun putBack() { Tour.step = null; store.updateSettings { before }; store.flush() }

    private fun shown(text: String) = compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty()
    private fun tap(text: String) = compose.onNode(hasText(text) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
    private fun leaveFirstScreen() { tap("Continue anyway"); compose.waitForIdle() }

    @Test fun theFirstScreenGivesWayToTheQuestion() {
        ActivityScenario.launch(MainActivity::class.java).use {
            leaveFirstScreen()
            assertTrue(!shown("Continue anyway"))
            assertTrue(store.settings.onboarded)
            tap("Let’s go")
            compose.waitForIdle()
            assertEquals(0, Tour.step)
            assertTrue(TOUR_SEEN in store.settings.seenHints)
            assertTrue(!shown("Take a quick tour?"))
        }
    }

    /** A tap beside it or Back would lose the tour for good: only its buttons answer. */
    @Test fun onlyNoThanksDeclinesTheTour() {
        ActivityScenario.launch(MainActivity::class.java).use {
            leaveFirstScreen()
            compose.onRoot().performTouchInput { click(Offset(width / 2f, height - 20f)) }
            compose.waitForIdle()
            assertTrue("a tap beside it", shown("Take a quick tour?"))
            Espresso.pressBack()
            compose.waitForIdle()
            assertTrue("Back", shown("Take a quick tour?"))
            assertTrue(TOUR_SEEN !in store.settings.seenHints)
            tap("No thanks")
            compose.waitForIdle()
            assertNull(Tour.step)
            assertTrue(TOUR_SEEN in store.settings.seenHints)
            assertTrue(!shown("Take a quick tour?"))
        }
    }

    @Test fun onlySkipEndsTheTour() {
        ActivityScenario.launch(MainActivity::class.java).use {
            leaveFirstScreen()
            tap("Let’s go")
            compose.waitForIdle()
            compose.onRoot().performTouchInput { click(Offset(width / 2f, 20f)) }
            Espresso.pressBack()
            compose.waitForIdle()
            assertEquals(0, Tour.step)
            tap("Skip")
            compose.waitForIdle()
            assertNull(Tour.step)
        }
    }

    @Test fun aRotationOnTheWayKeepsTheQuestion() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            compose.waitForIdle()
            compose.mainClock.autoAdvance = false
            tap("Continue anyway")
            compose.mainClock.advanceTimeBy(300)
            scenario.recreate()
            compose.mainClock.autoAdvance = true
            compose.waitForIdle()
            assertTrue(!shown("Continue anyway"))
            assertTrue(shown("Take a quick tour?"))
        }
    }

    /** Every frame of the way: once gone, the first screen never shows again. */
    @Test fun theFirstScreenDoesNotFlashBack() {
        RuntimeEnvironment.setQualifiers("+w411dp-h914dp-notnight-mdpi")
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitForIdle()
            val file = File.createTempFile("frame", ".png")
            // On the big button, left of its text.
            val button = compose.onNode(hasText("Continue anyway") and hasClickAction()).fetchSemanticsNode().boundsInRoot
            fun color(): Int {
                compose.onRoot().captureRoboImage(file.path, RoborazziOptions(taskType = RoborazziTaskType.Record))
                return ImageIO.read(file).getRGB((button.left + 40).toInt(), button.center.y.toInt())
            }
            val shownColor = color()
            compose.mainClock.autoAdvance = false
            tap("Continue anyway")
            val there = List(90) { compose.mainClock.advanceTimeByFrame(); color() == shownColor }
            assertTrue("it left", !there.last())
            assertEquals("frames where it came back", emptyList<Int>(), there.indices.drop(1).filter { there[it] && !there[it - 1] })
            assertTrue(shown("Take a quick tour?"))
        }
    }
}
