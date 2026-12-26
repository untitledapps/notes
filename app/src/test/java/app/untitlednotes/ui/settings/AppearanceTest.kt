package app.untitlednotes.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.untitlednotes.data.AppSettings
import app.untitlednotes.ui.theme.look
import app.untitlednotes.ui.theme.with
import io.github.untitledapps.kit.settings.appearanceRows
import io.github.untitledapps.kit.theme.Accent
import io.github.untitledapps.kit.theme.ColorSource
import io.github.untitledapps.kit.theme.ContrastChoice
import io.github.untitledapps.kit.theme.Look
import io.github.untitledapps.kit.theme.PaletteChoice
import io.github.untitledapps.kit.theme.ThemeMode
import io.github.untitledapps.kit.theme.UntitledTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The kit's "Appearance" rows on Notes' settings. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [37])
class AppearanceTest {
    @get:Rule val compose = createComposeRule()

    private var settings by mutableStateOf(AppSettings())

    private fun show() = compose.setContent {
        UntitledTheme(Look()) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                appearanceRows(settings.look()) { look -> settings = settings.with(look) }.forEach { it() }
            }
        }
    }

    @Test fun everyChoiceIsSaved() {
        val look = Look(ThemeMode.Dark, ColorSource.Custom, Accent(120f, 0.8f), PaletteChoice.Vibrant, ContrastChoice.High, pureBlack = true)
        assertEquals(look, AppSettings().with(look).look())
        assertEquals("nothing else changes", AppSettings(sounds = false), AppSettings(sounds = false).with(look).with(AppSettings().look()))
    }

    @Test fun aCustomColorBringsItsOwnRows() {
        show()
        compose.onNodeWithText("App color").assertDoesNotExist()
        compose.onNodeWithText("Style").assertDoesNotExist()
        compose.onNodeWithText("Custom").performScrollTo().performClick()
        assertEquals(ColorSource.Custom, settings.colorSource)
        compose.onNodeWithText("Custom").assertIsSelected()
        compose.onNodeWithText("App color").assertExists()
        compose.onNodeWithText("Vibrant").performScrollTo().performClick()
        assertEquals(PaletteChoice.Vibrant, settings.paletteStyle)
        compose.onNodeWithText("Pure black").performScrollTo().performClick()
        assertEquals(true, settings.pureBlack)
    }
}
