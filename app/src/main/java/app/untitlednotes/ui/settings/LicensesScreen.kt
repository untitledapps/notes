package app.untitlednotes.ui.settings

import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import app.untitlednotes.R

private const val APACHE = "https://www.apache.org/licenses/LICENSE-2.0"
private const val MIT = "https://opensource.org/license/mit"

private class Library(val name: String, val author: String, val license: String, val url: String)

/** Open source libraries shipped in the app. Update when adding a dependency. */
private val libraries = listOf(
    Library("Jetpack Compose", "Google / AOSP", "Apache 2.0", APACHE),
    Library("Material 3 & Material Icons", "Google / AOSP", "Apache 2.0", APACHE),
    Library("AndroidX Activity, Lifecycle, Core", "Google / AOSP", "Apache 2.0", APACHE),
    Library("Room (SQLite)", "Google / AOSP", "Apache 2.0", APACHE),
    Library("DataStore", "Google / AOSP", "Apache 2.0", APACHE),
    Library("WorkManager & Emoji Picker", "Google / AOSP", "Apache 2.0", APACHE),
    Library("Material Color Utilities", "Google", "Apache 2.0", APACHE),
    Library("MaterialKolor", "Jordon de Hoog", "MIT", MIT),
    Library("Kotlin, Coroutines, Serialization", "JetBrains", "Apache 2.0", APACHE),
    Library("Octicons (GitHub mark)", "GitHub", "MIT", MIT),
)

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val librariesTitle = stringResource(R.string.libraries)
    SettingsPage(stringResource(R.string.open_source_licenses), onBack) {
        item(key = "intro") {
            Text(
                stringResource(R.string.licenses_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 12.dp),
            )
        }
        settingsGroup(
            librariesTitle,
            *libraries.map { lib ->
                @Composable {
                    NavRow(lib.name, "${lib.author} · ${lib.license}") {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, lib.url.toUri())) }
                    }
                }
            }.toTypedArray(),
        )
    }
}
