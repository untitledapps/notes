package app.untitlednotes

import android.view.WindowManager
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowChoreographer
import org.robolectric.util.ReflectionHelpers
import java.time.Duration

/**
 * The page has to follow the finger during back. A window that asks to follow it by itself gets
 * no progress at all on ColorOS 17: the app's window must not ask.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class BackProgressTest {
    @Test fun theSystemSendsTheProgressToTheApp() {
        // The app's animations never end: with frames running free, the launch would wait for ever.
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        startTestJobs(ApplicationProvider.getApplicationContext())
        ActivityScenario.launch(MainActivity::class.java).use { screen ->
            screen.onActivity { activity ->
                val shown: WindowManager.LayoutParams =
                    ReflectionHelpers.getField(activity.window.decorView.parent, "mWindowAttributes")
                val flags: Int = ReflectionHelpers.getField(shown, "privateFlags")
                assertEquals(0, flags and FOLLOWS_BY_ITSELF)
            }
        }
    }

    /** WindowManager.LayoutParams.PRIVATE_FLAG_APP_PROGRESS_GENERATION_ALLOWED, hidden. */
    private companion object { const val FOLLOWS_BY_ITSELF = 0x80 }
}
