package app.untitlednotes.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The code Android compiles ahead at install. [startup] is just the opening, up to the first
 * screen: that list also orders the app's code so it loads in one go. [journeys] adds what
 * someone does in the first seconds after: the notes, the tasks and the groceries, scrolled.
 */
@RunWith(AndroidJUnit4::class)
class StartupProfile {
    @get:Rule
    val rule = BaselineProfileRule()

    /** The release app's id (the profile is made on a release build). */
    private val app = InstrumentationRegistry.getArguments().getString("targetAppId") ?: "io.github.untitledapps.notes"

    @Test
    fun startup() = rule.collect(packageName = app, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        // The first run gets past the welcome screen, so the next ones open on the app itself.
        device.wait(Until.findObject(By.text("Continue anyway")), 2_000)?.click()
        device.wait(Until.findObject(By.text("No thanks")), 2_000)?.click()
        device.wait(Until.findObject(By.text("Notes")), 3_000)
    }

    @Test
    fun journeys() = rule.collect(packageName = app) {
        pressHome()
        startActivityAndWait()
        // A fresh install opens on the welcome screen first, then offers the tour.
        device.wait(Until.findObject(By.text("Continue anyway")), 3_000)?.click()
        device.wait(Until.findObject(By.text("No thanks")), 3_000)?.click()
        device.waitForIdle()
        for (tab in listOf("Tasks", "Groceries", "Notes", "Tasks")) {
            device.wait(Until.findObject(By.text(tab)), 3_000)?.click()
            device.waitForIdle()
            device.findObject(By.scrollable(true))?.apply {
                setGestureMargin(device.displayWidth / 5)
                fling(Direction.DOWN)
                fling(Direction.UP)
            }
            device.waitForIdle()
        }
    }
}
