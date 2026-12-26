package app.untitlednotes.ui.theme

import app.untitlednotes.data.AppSettings
import io.github.untitledapps.kit.theme.Look

/** The appearance settings, as the kit's theme takes them. */
fun AppSettings.look() = Look(themeMode, colorSource, seed, paletteStyle, contrast, pureBlack)

fun AppSettings.with(look: Look): AppSettings = copy(
    themeMode = look.themeMode, colorSource = look.colorSource, seed = look.seed,
    paletteStyle = look.paletteStyle, contrast = look.contrast, pureBlack = look.pureBlack,
)
