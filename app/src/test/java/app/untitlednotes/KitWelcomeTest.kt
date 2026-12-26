package app.untitlednotes

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.untitledapps.kit.theme.Look
import io.github.untitledapps.kit.theme.ThemeMode
import io.github.untitledapps.kit.theme.UntitledTheme
import io.github.untitledapps.kit.tour.Tour
import io.github.untitledapps.kit.tour.TourGesture
import io.github.untitledapps.kit.tour.TourOverlay
import io.github.untitledapps.kit.tour.TourStep
import io.github.untitledapps.kit.tour.tourTarget
import io.github.untitledapps.kit.welcome.Welcome
import io.github.untitledapps.kit.welcome.WelcomeCard
import io.github.untitledapps.kit.welcome.WelcomeScreen
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The first screen and the tour as any app of the family may fill them, not only as Notes does. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37], qualifiers = "w320dp-h640dp-mdpi")
class KitWelcomeTest {
    @get:Rule val compose = createComposeRule()

    @After fun clear() { Tour.targets.clear(); Tour.step = null }

    /** Four cards with the largest text: everything can be reached, and each button does its own thing. */
    @Test fun fourCardsWithTheLargestTextScroll() {
        val done = mutableStateOf(setOf<Int>())
        var opened = 0
        lateinit var welcome: Welcome
        compose.setContent {
            welcome = remember { Welcome() }
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                UntitledTheme(Look()) {
                    WelcomeScreen(
                        welcome, R.drawable.ic_launcher_foreground, "Untitled", "Type, find, open.",
                        List(4) { i ->
                            WelcomeCard(Icons.Rounded.Check, "Card $i", if (i in done.value) "All set" else "Why card $i matters", i in done.value, "Do $i") { done.value += i }
                        },
                        later = "Later line", onContinue = { opened++ },
                    )
                }
            }
        }
        repeat(4) { compose.onNode(hasText("Do $it") and hasClickAction()).performScrollTo().assertIsDisplayed().performClick() }
        compose.waitForIdle()
        assertEquals(setOf(0, 1, 2, 3), done.value)
        assertEquals(4, compose.onAllNodes(hasText("All set")).fetchSemanticsNodes().size)
        compose.onNode(hasText("Later line")).performScrollTo().assertIsDisplayed()
        // The logo is off screen by now: leaving works all the same.
        compose.onNode(hasText("Get started") and hasClickAction()).performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(1, opened)
        assertTrue(welcome.leaving)
    }

    /** An app may show it straight on the wallpaper: a long name stays centered, and readable in dark. */
    @Test fun aLongNameIsCenteredAndReadableWithoutASurface() {
        var expected = Color.Unspecified
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                UntitledTheme(Look(themeMode = ThemeMode.Dark)) {
                    expected = MaterialTheme.colorScheme.onSurface
                    WelcomeScreen(remember { Welcome() }, R.drawable.ic_launcher_foreground, "Untitled Launcher", "Type, find, open.", emptyList(), later = "Later", onContinue = {})
                }
            }
        }
        val found = mutableListOf<TextLayoutResult>()
        compose.onNode(hasText("Untitled Launcher")).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(found) }
        val text = found.single()
        assertEquals(2, text.lineCount)
        assertEquals(expected, text.layoutInput.style.color)
        for (line in 0..1) assertEquals("line $line", text.size.width / 2f, (text.getLineLeft(line) + text.getLineRight(line)) / 2, 1.5f)
    }

    /** Whatever the gesture shown, the finger reaches the app through the hole, and only there. */
    @Test fun everyGestureReachesTheAppUnderIt() {
        var held by mutableIntStateOf(0)
        var gesture by mutableStateOf(TourGesture.SwipeLeft)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            UntitledTheme(Look()) {
                Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onLongPress = { held++ }) })
                    Box(Modifier.align(Alignment.TopCenter).size(200.dp, 120.dp).tourTarget("spot"))
                    TourOverlay(listOf(TourStep("spot", R.string.tour_bell_title, R.string.tour_bell_body, gesture)), 0, moving = false, onNext = {}, onEnd = {})
                }
            }
        }
        TourGesture.entries.forEachIndexed { i, g ->
            gesture = g
            compose.mainClock.advanceTimeBy(3_000)
            compose.onRoot().performTouchInput { longClick(Offset(width / 2f, 60f), 800) }
            compose.mainClock.advanceTimeBy(100)
            assertEquals("$g", i + 1, held)
            compose.onRoot().performTouchInput { longClick(Offset(10f, height - 10f), 800) }
            compose.mainClock.advanceTimeBy(100)
            assertEquals("$g, beside it", i + 1, held)
        }
    }
}
