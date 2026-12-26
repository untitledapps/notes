package app.untitlednotes.integration

import app.untitlednotes.startTestJobs
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.UntitledApp
import app.untitlednotes.data.AppStore
import io.github.untitledapps.contract.NotesContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Another app checking an item plays the sound itself: it has to know whether Notes' sounds are on. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class SummarySoundsTest {
    private val app: UntitledApp = ApplicationProvider.getApplicationContext()
    private val summary: Uri = NotesContract.contentUri(app.packageName).buildUpon().appendPath(NotesContract.PATH_SUMMARY).build()

    @Before fun work() { startTestJobs(app) }

    @Test fun theSummarySaysWhetherTheSoundsAreOn() {
        val before = app.store.settings
        try {
            for (on in listOf(true, false)) {
                app.store.updateSettings { it.copy(sounds = on) }
                app.contentResolver.query(summary, null, null, null, null)!!.use { c ->
                    assertTrue(c.moveToFirst())
                    assertEquals(if (on) 1 else 0, c.getInt(c.getColumnIndexOrThrow(NotesContract.Summary.SOUNDS)))
                }
            }
        } finally { app.store.updateSettings { before } }
    }

    @Test fun aChangedSettingRefreshesTheSummary() {
        DataProvider.notifyChanged(app, AppStore.KIND_SETTINGS)
        assertTrue(shadowOf(app.contentResolver).notifiedUris.any { it.uri == summary })
    }
}
