package app.untitlednotes.widget

import app.untitlednotes.startTestJobs
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.UntitledApp
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** A widget's settings are a screen of their own: Android plays the back between it and the one under. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class WidgetConfigBackTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test fun backIsLeftToAndroid() {
        val app = ApplicationProvider.getApplicationContext<UntitledApp>()
        startTestJobs(app)
        val info = AppWidgetProviderInfo().apply { provider = ComponentName(app, TasksWidgetReceiver::class.java) }
        shadowOf(AppWidgetManager.getInstance(app)).addBoundWidget(5, info)
        val intent = Intent(app, WidgetConfigActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 5)
        ActivityScenario.launch<WidgetConfigActivity>(intent).use { scenario ->
            compose.onNodeWithContentDescription("Back").assertExists()
            scenario.onActivity { assertFalse("the page takes the back itself", it.onBackPressedDispatcher.hasEnabledCallbacks()) }
        }
    }
}
