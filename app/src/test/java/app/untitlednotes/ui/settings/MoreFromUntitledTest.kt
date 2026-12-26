package app.untitlednotes.ui.settings

import kotlin.math.abs
import org.junit.Assert.assertTrue
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.untitledapps.kit.family.MoreFromUntitled
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** About's "More from Untitled": the Launcher's row glows and leads to GitHub until it is installed, then it opens it. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class MoreFromUntitledTest {
    @get:Rule
    val compose = createComposeRule()
    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Test fun theLauncherCardLeadsToGitHubUntilItIsInstalled() {
        compose.setContent { MoreFromUntitled() }
        compose.onNodeWithText("More from Untitled").assertIsDisplayed()
        compose.onNodeWithText("Type, find, open.").assertIsDisplayed()
        compose.onNodeWithText("GitHub").performClick()
        val sent = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, sent.action)
        assertEquals("https://github.com/untitledapps/launcher", sent.dataString)
    }

    /** How far the row's pixels are from their resting look, at each of [at] ms after it shows. */
    private fun glowAt(vararg at: Long): List<Boolean> {
        compose.mainClock.autoAdvance = false
        compose.setContent { MoreFromUntitled() }
        var now = 0L
        fun shot() = compose.onNodeWithText("Untitled Launcher").captureToImage().toPixelMap().let { m -> List(m.width * m.height) { m[it % m.width, it / m.width] } }
        val shots = at.map { t -> compose.mainClock.advanceTimeBy(t - now); now = t; shot() }
        compose.mainClock.advanceTimeBy(10_000)
        val rest = shot()
        return shots.map { it != rest }
    }

    @Test fun theRowGlowsAFewSecondsThenFadesAway() {
        assertEquals(listOf(true, true, false), glowAt(1_000, 3_000, 6_000))
    }

    @Test fun anInstalledAppNeverGlows() {
        installLauncher()
        assertEquals(listOf(false, false, false), glowAt(50, 1_000, 3_000))
    }

    @Test fun theColorAndTheLineFadeToTheRight() {
        installLauncher()
        var isDark by mutableStateOf(true)
        compose.setContent { MaterialTheme(if (isDark) darkColorScheme() else lightColorScheme()) { Surface { MoreFromUntitled() } } }
        for (dark in listOf(true, false)) {
            compose.runOnIdle { isDark = dark }
            compose.waitForIdle()
            val m = compose.onNodeWithText("Untitled Launcher").captureToImage().toPixelMap()
            fun far(a: Color, b: Color) = abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue)
            val y = m.height / 2
            val bare = m[m.width * 95 / 100, m.height - 5]
            assertTrue("color on the left, dark=$dark", far(m[5, y], bare) > 0.1f)
            assertTrue("a line all round, stronger on the left, dark=$dark", far(m[0, y], bare) > far(m[m.width - 1, y], bare) && far(m[m.width - 1, y], bare) > 0.05f)
        }
    }

    @Test fun anInstalledLauncherOpens() {
        installLauncher()
        compose.setContent { MoreFromUntitled() }
        compose.onNodeWithText("Already installed").performClick()
        assertEquals("io.github.untitledapps.launcher", shadowOf(app).nextStartedActivity.component?.packageName)
    }

    private fun installLauncher() {
        val pm = shadowOf(app.packageManager)
        val main = ComponentName("io.github.untitledapps.launcher", "app.untitledlauncher.MainActivity")
        pm.installPackage(PackageInfo().apply { packageName = main.packageName })
        pm.addActivityIfNotPresent(main)
        pm.addIntentFilterForActivity(main, IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) })
    }
}
