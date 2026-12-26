package app.untitlednotes.ui.settings

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import io.github.untitledapps.kit.settings.APACHE_LICENSE
import io.github.untitledapps.kit.settings.Library
import io.github.untitledapps.kit.settings.MIT_LICENSE

/** Open source libraries shipped in the app, for the licenses screen. Update when adding a dependency. */
val notesLibraries = listOf(
    Library("Jetpack Compose", "Google / AOSP", "Apache 2.0", APACHE_LICENSE),
    Library("Material 3 & Material Icons", "Google / AOSP", "Apache 2.0", APACHE_LICENSE),
    Library("AndroidX Activity, Lifecycle, Core", "Google / AOSP", "Apache 2.0", APACHE_LICENSE),
    Library("Room (SQLite)", "Google / AOSP", "Apache 2.0", APACHE_LICENSE),
    Library("DataStore", "Google / AOSP", "Apache 2.0", APACHE_LICENSE),
    Library("WorkManager & Emoji Picker", "Google / AOSP", "Apache 2.0", APACHE_LICENSE),
    Library("Material Color Utilities", "Google", "Apache 2.0", APACHE_LICENSE),
    Library("MaterialKolor", "Jordon de Hoog", "MIT", MIT_LICENSE),
    Library("Tabler Icons", "Paweł Kuna", "MIT", MIT_LICENSE),
    Library("Kotlin, Coroutines, Serialization", "JetBrains", "Apache 2.0", APACHE_LICENSE),
    Library("MapLibre Native", "MapLibre contributors", "BSD 2-Clause", "https://github.com/maplibre/maplibre-native/blob/main/LICENSE.md"),
)
