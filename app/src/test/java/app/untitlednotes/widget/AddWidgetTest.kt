package app.untitlednotes.widget

import app.untitlednotes.startTestJobs
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Intent
import android.os.Looper
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.UntitledApp
import app.untitlednotes.ui.settings.AddWidgetRow
import io.github.untitledapps.kit.theme.Look
import io.github.untitledapps.kit.theme.UntitledTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** "Add a widget" asks what it shows, and the widget comes with it. */
@RunWith(AndroidJUnit4::class)
class AddWidgetTest {
    @get:Rule
    val compose = createComposeRule()

    private val picked = mutableListOf<WidgetType>()

    private fun open(vararg types: WidgetType) {
        compose.setContent { UntitledTheme(Look()) { AddWidgetRow(types.toList()) { picked += it } } }
        compose.onNodeWithText("Add a widget").performClick()
        compose.waitForIdle()
    }

    @Test fun asksWhatItShows() {
        open(WidgetType.Tasks, WidgetType.Groceries)
        assertEquals(emptyList<WidgetType>(), picked)
        compose.onAllNodesWithText("Note").assertCountEquals(0)
        compose.onNodeWithText("Groceries").performClick()
        compose.waitForIdle()
        assertEquals(listOf(WidgetType.Groceries), picked)
        compose.onAllNodesWithText("Groceries").assertCountEquals(0)
    }

    @Test fun asksNothingWithOneSection() {
        open(WidgetType.Note)
        assertEquals(listOf(WidgetType.Note), picked)
    }

    /** The launcher's yes gives the widget's id: each one keeps what was asked for it. */
    @Test fun theWidgetComesWithItsContent() {
        val app = ApplicationProvider.getApplicationContext<UntitledApp>()
        startTestJobs(app)
        val info = AppWidgetProviderInfo().apply { provider = ComponentName(app, UntitledWidgetReceiver::class.java) }
        val asked = mapOf(41 to WidgetType.Groceries, 42 to WidgetType.Note)
        asked.keys.forEach { shadowOf(AppWidgetManager.getInstance(app)).addBoundWidget(it, info) }
        // Both asked before either is answered.
        val answers = asked.mapValues { WidgetActions.pinned(app, it.value) }
        answers.forEach { (id, answer) -> answer.send(app, Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)) }
        val end = System.currentTimeMillis() + 10_000
        while (Widgets.pinned < 2 && System.currentTimeMillis() < end) { shadowOf(Looper.getMainLooper()).idle(); Thread.sleep(10) }
        asked.forEach { (id, type) -> assertEquals(type.key, runBlocking { WidgetSettingsStore.load(app, id) }.content) }
    }
}
