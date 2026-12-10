package app.untitlednotes.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import app.untitlednotes.data.AppSettings
import app.untitlednotes.data.ThemeMode
import app.untitlednotes.data.ColorSource
import app.untitlednotes.data.PaletteChoice
import androidx.compose.runtime.remember
import com.materialkolor.PaletteStyle
import com.materialkolor.material3.dynamicColorScheme
import com.materialkolor.material3.rememberDynamicColorScheme
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import androidx.compose.ui.graphics.lerp

/** True when the app is currently drawn dark (follows the user's theme setting). */
val LocalIsDark = staticCompositionLocalOf { false }

/**
 * App theme: Material 3 Expressive. Dynamic color (Material You) by default,
 * so the palette follows the wallpaper like the rest of the system.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UntitledTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = when (settings.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val wallpaperSeed = remember(context, settings.colorSource) {
        if (settings.colorSource == ColorSource.WallpaperStyled) wallpaperColor(context) else null
    }
    var scheme = when (settings.colorSource) {
        ColorSource.System -> systemColorScheme(context, settings, dark)
        ColorSource.Baseline -> if (dark) darkColorScheme() else lightColorScheme()
        ColorSource.WallpaperStyled, ColorSource.Custom -> {
            rememberDynamicColorScheme(
                seedColor = settings.seedColor(wallpaperSeed),
                isDark = dark,
                isAmoled = false,
                style = settings.paletteStyle.toKolor(),
                contrastLevel = settings.contrast.level,
            )
        }
    }
    if (dark && settings.pureBlack) scheme = scheme.pureBlack()

    CompositionLocalProvider(LocalIsDark provides dark) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}

private fun ColorScheme.pureBlack() = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0B0B0C),
    surfaceContainer = Color(0xFF121214),
    surfaceContainerHigh = Color(0xFF1A1A1D),
    surfaceContainerHighest = Color(0xFF232327),
)

/**
 * User-selected accent for notes, tasks and stores. Stored as a hue plus a
 * vividness so every color produces harmonious light AND dark tones.
 */
@Immutable
@kotlinx.serialization.Serializable
data class Accent(val hue: Float = -1f, val vivid: Float = 1f) {
    val isNone: Boolean get() = hue < 0f
    val isPreset: Boolean get() = this in presets

    companion object {
        val None = Accent()
        val Red = Accent(4f)
        val Orange = Accent(26f)
        val Yellow = Accent(46f)
        val Green = Accent(135f)
        val Teal = Accent(175f)
        val Blue = Accent(212f)
        val Purple = Accent(268f)
        val Pink = Accent(328f)

        /** Base palette shown before the custom picker. */
        val presets = listOf(None, Red, Orange, Yellow, Green, Teal, Blue, Purple, Pink)
    }
}

@Immutable
data class AccentColors(
    /** Background of a card / row. */
    val container: Color,
    /** Text on [container]. */
    val onContainer: Color,
    /** Saturated tone for checkmarks, labels, swatches and accents on neutral surfaces. */
    val strong: Color,
)

/** Color of the swatch itself, independent of the theme. */
fun Accent.swatch(): Color = Color.hsl(hue.coerceAtLeast(0f), 0.70f * vivid, 0.55f)

/** Light-to-deep shades of this color (confetti); [fallback] shades for "no color". */
fun Accent.shades(fallback: Color): List<Color> =
    if (isNone) listOf(0.55f, 0.3f, 0f, -0.2f, -0.35f).map { f ->
        if (f >= 0f) lerp(fallback, Color.White, f) else lerp(fallback, Color.Black, -f)
    }
    else listOf(0.82f, 0.72f, 0.6f, 0.5f, 0.4f).map { l -> Color.hsl(hue, (0.75f * vivid).coerceIn(0f, 1f), l) }

@Composable
fun Accent.colors(): AccentColors {
    val scheme = MaterialTheme.colorScheme
    return colorsFor(LocalIsDark.current) ?: AccentColors(scheme.surfaceContainerHigh, scheme.onSurface, scheme.primary)
}

/** The accent's tones for a light or dark surface; null for "no color" (use the theme's). Also used by widgets. */
fun Accent.colorsFor(dark: Boolean): AccentColors? {
    if (isNone) return null
    val s = vivid.coerceIn(0f, 1f)
    return if (dark) {
        AccentColors(
            container = Color.hsl(hue, 0.30f * s, 0.21f),
            onContainer = Color.hsl(hue, 0.55f * s, 0.92f),
            strong = Color.hsl(hue, 0.78f * s, 0.74f),
        )
    } else {
        AccentColors(
            container = Color.hsl(hue, 0.78f * s, 0.91f),
            onContainer = Color.hsl(hue, 0.55f * s, 0.16f),
            strong = Color.hsl(hue, 0.64f * s, 0.42f),
        )
    }
}

/**
 * The app's colors outside Compose (the widgets), built like [UntitledTheme] does: system,
 * baseline, wallpaper or custom seed, palette style, contrast, pure black.
 */
fun appColorScheme(context: Context, settings: AppSettings, dark: Boolean): ColorScheme {
    var scheme = when (settings.colorSource) {
        ColorSource.System -> systemColorScheme(context, settings, dark)
        ColorSource.Baseline -> if (dark) darkColorScheme() else lightColorScheme()
        ColorSource.WallpaperStyled, ColorSource.Custom -> dynamicColorScheme(
            seedColor = settings.seedColor(if (settings.colorSource == ColorSource.WallpaperStyled) wallpaperColor(context) else null),
            isDark = dark,
            isAmoled = false,
            style = settings.paletteStyle.toKolor(),
            contrastLevel = settings.contrast.level,
        )
    }
    if (dark && settings.pureBlack) scheme = scheme.pureBlack()
    return scheme
}

/**
 * The system's Material You colors. They exist from Android 12: before, the app's own color
 * (the custom seed) stands in.
 */
internal fun systemColorScheme(context: Context, settings: AppSettings, dark: Boolean): ColorScheme =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        dynamicColorScheme(
            seedColor = settings.seed.swatch(),
            isDark = dark,
            isAmoled = false,
            style = settings.paletteStyle.toKolor(),
            contrastLevel = settings.contrast.level,
        )
    }

/** The color a styled palette grows from: the custom one, or the wallpaper's (custom if unknown). */
internal fun AppSettings.seedColor(wallpaper: Color?): Color =
    if (colorSource == ColorSource.Custom) seed.swatch() else wallpaper ?: seed.swatch()

/** The wallpaper's main color, as the system extracts it (no permission needed). */
internal fun wallpaperColor(context: Context): Color? =
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) null
    else runCatching {
        WallpaperManager.getInstance(context)
            .getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
            ?.primaryColor?.toArgb()?.let { Color(it) }
    }.getOrNull()

internal fun PaletteChoice.toKolor(): PaletteStyle = when (this) {
    PaletteChoice.TonalSpot -> PaletteStyle.TonalSpot
    PaletteChoice.Vibrant -> PaletteStyle.Vibrant
    PaletteChoice.Expressive -> PaletteStyle.Expressive
    PaletteChoice.Neutral -> PaletteStyle.Neutral
    PaletteChoice.Monochrome -> PaletteStyle.Monochrome
    PaletteChoice.Fidelity -> PaletteStyle.Fidelity
    PaletteChoice.Content -> PaletteStyle.Content
    PaletteChoice.Rainbow -> PaletteStyle.Rainbow
    PaletteChoice.FruitSalad -> PaletteStyle.FruitSalad
}
