package app.untitlednotes.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.R
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/** The picture home screens show for the widget before it is placed. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WidgetPreviewTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun theWidgetGivesAPreview() {
        val parser = context.resources.getXml(R.xml.untitled_widget)
        while (parser.name != "appwidget-provider") parser.next()
        val preview = parser.getAttributeResourceValue("http://schemas.android.com/apk/res/android", "previewImage", 0)
        assertEquals(R.drawable.widget_preview, preview)
    }

    @Test
    fun oneForEachLanguageAndTheme() {
        val files = listOf(Locale.ENGLISH, Locale.FRENCH).flatMap { locale ->
            listOf(Configuration.UI_MODE_NIGHT_NO, Configuration.UI_MODE_NIGHT_YES).map { night ->
                val config = Configuration(context.resources.configuration).apply {
                    setLocale(locale)
                    uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
                }
                val bitmap = BitmapFactory.decodeResource(context.createConfigurationContext(config).resources, R.drawable.widget_preview)
                IntArray(bitmap.width * bitmap.height).also { bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height) }.contentHashCode()
            }
        }
        assertEquals(4, files.toSet().size)
    }
}
