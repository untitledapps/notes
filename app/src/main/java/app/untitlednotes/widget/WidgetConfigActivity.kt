package app.untitlednotes.widget

import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.ui.res.stringResource
import app.untitlednotes.R
import app.untitlednotes.ui.settings.SettingRow
import app.untitlednotes.ui.settings.SwitchRow
import app.untitlednotes.ui.settings.ChoiceRow
import app.untitlednotes.ui.settings.settingsGroup
import app.untitlednotes.ui.settings.SettingsPage
import app.untitlednotes.ui.notes.headline
import androidx.compose.ui.text.style.TextOverflow
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import app.untitlednotes.ui.settings.SliderRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import app.untitlednotes.ui.theme.swatch
import androidx.compose.ui.layout.layout
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.untitlednotes.app
import app.untitlednotes.ui.theme.UntitledTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.math.roundToInt

/**
 * Settings of one widget: what it shows (Tasks, Groceries or a Note, and its options), then
 * its look (theme, opacity, text size, header, tint). Opened when the widget is added, from
 * Settings › Widgets, or by the launcher's "reconfigure".
 */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        // Leaving without saving keeps the widget with its current settings.
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
        // Exported for the launcher: another app could open it with any id. Only our own widgets.
        val ours = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)?.provider?.packageName == packageName
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID || !ours) { finish(); return }

        val current = runBlocking { WidgetSettingsStore.load(this@WidgetConfigActivity, widgetId) }
        val shown = WidgetType.of(this, widgetId, current)
        val store = app.store
        setContent {
            UntitledTheme(store.settings) {
                val scope = rememberCoroutineScope()
                var content by remember { mutableStateOf(shown) }
                var theme by remember { mutableStateOf(current.theme) }
                var opacity by remember { mutableFloatStateOf(current.opacity) }
                var textSize by remember { mutableStateOf(current.textSize) }
                var showHeader by remember { mutableStateOf(current.showHeader) }
                var tinted by remember { mutableStateOf(current.tinted ?: false) }
                var tintColor by remember { mutableStateOf(current.tintColor) }
                var showNotes by remember { mutableStateOf(current.showNotes) }
                var showLabels by remember { mutableStateOf(current.showLabels) }
                var noteId by remember { mutableLongStateOf(current.noteId ?: store.widgetNote(null)?.id ?: -1L) }

                fun save() = scope.launch {
                    WidgetSettingsStore.save(
                        this@WidgetConfigActivity, widgetId,
                        WidgetSettings(
                            content = content.key,
                            theme = theme, opacity = opacity, textSize = textSize, showHeader = showHeader,
                            tinted = tinted, tintColor = tintColor, showNotes = showNotes, showLabels = showLabels,
                            noteId = noteId.takeIf { it >= 0 },
                        ),
                    )
                    Widgets.update(this@WidgetConfigActivity, widgetId)
                    finish()
                }

                // Same page, cards and rows as the app's settings.
                val contentTitle = stringResource(R.string.widget_content)
                val lookTitle = stringResource(R.string.widget_look)
                SettingsPage(
                    stringResource(R.string.widget), onBack = ::finish,
                    floating = {
                        ExtendedFloatingActionButton(
                            onClick = { save() },
                            icon = { Icon(Icons.Rounded.Check, null) },
                            text = { Text(stringResource(R.string.save)) },
                        )
                    },
                ) {
                    // What it shows, then the options of that content.
                    settingsGroup(
                        contentTitle,
                        *buildList<@Composable () -> Unit> {
                            add {
                                ChoiceRow(stringResource(R.string.widget_shows), WidgetType.entries, content, { stringResource(it.title) }) { content = it }
                            }
                            if (!content.isOn(store)) add {
                                SettingRow(stringResource(R.string.module_is_off, stringResource(content.title)), stringResource(R.string.module_is_off_help))
                            }
                            when (content) {
                                WidgetType.Tasks -> {
                                    add { SwitchRow(stringResource(R.string.show_labels), checked = showLabels) { showLabels = it } }
                                    add { SwitchRow(stringResource(R.string.show_task_notes), checked = showNotes) { showNotes = it } }
                                }
                                WidgetType.Groceries -> {}
                                WidgetType.Note -> if (store.notes.isNotEmpty()) add {
                                    Choices(
                                        store.notes.sortedByDescending { it.favorite }.map { n -> n.id to n.headline().ifBlank { stringResource(R.string.untitled) } },
                                        noteId,
                                        favorites = store.notes.filter { it.favorite }.map { it.id }.toSet(),
                                    ) { noteId = it }
                                }
                            }
                        }.toTypedArray(),
                    )
                    settingsGroup(
                        lookTitle,
                        { ChoiceRow(stringResource(R.string.theme), listOf("system", "light", "dark"), theme, { stringResource(when (it) { "light" -> R.string.theme_light; "dark" -> R.string.theme_dark; else -> R.string.theme_system }) }) { theme = it } },
                        {
                            SliderRow(
                                stringResource(R.string.background_opacity),
                                value = opacity,
                                range = 0.3f..1f,
                                steps = 6,
                                label = { "${(it * 100).roundToInt()}%" },
                            ) { opacity = it }
                        },
                        { ChoiceRow(stringResource(R.string.text_size), listOf("small", "normal", "large"), textSize, { stringResource(when (it) { "small" -> R.string.text_small; "large" -> R.string.text_large; else -> R.string.text_normal }) }) { textSize = it } },
                        { SwitchRow(stringResource(R.string.widget_header), checked = showHeader) { showHeader = it } },
                        {
                            // Plain, or tinted in the app's color (a note can also take its own),
                            // each choice with a dot of its color.
                            val scheme = MaterialTheme.colorScheme
                            val noteAccent = store.notes.firstOrNull { it.id == noteId }?.accent
                            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
                                Text(stringResource(R.string.background), style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.height(12.dp))
                                val bgPlain = stringResource(R.string.bg_plain)
                                val bgNote = stringResource(R.string.bg_note)
                                val bgApp = stringResource(R.string.bg_app)
                                BackgroundSegments(
                                    buildList {
                                        add(Triple("none", bgPlain, scheme.surfaceContainerHigh))
                                        if (content == WidgetType.Note) add(Triple("note", bgNote, noteAccent?.takeUnless { it.isNone }?.swatch() ?: scheme.surfaceContainerHigh))
                                        add(Triple("app", bgApp, scheme.primaryContainer))
                                    },
                                    when {
                                        !tinted -> "none"
                                        content == WidgetType.Note -> tintColor
                                        else -> "app"
                                    },
                                ) {
                                    tinted = it != "none"
                                    if (it != "none") tintColor = it
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

/** Background choices, each with a dot of its color. */
@Composable
private fun BackgroundSegments(options: List<Triple<String, String, Color>>, selected: String, onSelect: (String) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { i, (key, label, color) ->
            SegmentedButton(
                selected = selected == key,
                onClick = { onSelect(key) },
                shape = SegmentedButtonDefaults.itemShape(i, options.size),
                icon = {
                    Box(
                        Modifier.size(16.dp).clip(CircleShape).background(color)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                },
            ) { Text(label) }
        }
    }
}

@Composable
private fun Choices(options: List<Pair<Long, String>>, selected: Long, favorites: Set<Long> = emptySet(), onSelect: (Long) -> Unit) {
    Column(Modifier.padding(vertical = 8.dp)) {
        options.forEach { (id, label) ->
            Row(
                Modifier.fillMaxWidth().selectable(selected == id, role = Role.RadioButton) { onSelect(id) }.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected == id, onClick = null)
                Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp).weight(1f))
                if (id in favorites) Icon(Icons.Rounded.Star, stringResource(R.string.favorite), Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

