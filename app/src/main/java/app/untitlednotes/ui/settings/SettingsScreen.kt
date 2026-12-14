package app.untitlednotes.ui.settings

import androidx.compose.material.icons.rounded.Update
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.untitlednotes.data.MAX_BACKUP_BYTES
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.core.net.toUri
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.outlined.PowerSettingsNew
import app.untitlednotes.ui.notes.headline
import app.untitlednotes.ui.theme.wallpaperColor
import app.untitlednotes.ui.theme.seedColor
import app.untitlednotes.app
import androidx.compose.animation.core.spring
import app.untitlednotes.ui.components.rememberHaptics
import kotlinx.coroutines.delay
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Switch
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import app.untitlednotes.ui.components.ARMED_MS
import app.untitlednotes.ui.components.armedShake
import app.untitlednotes.data.modulesOn
import app.untitlednotes.data.moduleOn
import android.content.Intent
import android.widget.Toast
import androidx.compose.material.icons.automirrored.outlined.VolumeDown
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.runtime.rememberCoroutineScope
import app.untitlednotes.system.AutoBackup
import app.untitlednotes.system.Sounds
import kotlinx.coroutines.launch
import app.untitlednotes.widget.widgetNote
import kotlin.math.roundToInt
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import android.os.Build
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Campaign
import app.untitlednotes.data.WhatsNewMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.TextFormat
import androidx.compose.material.icons.outlined.Tonality
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.VerticalAlignTop
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.key
import app.untitlednotes.data.Label
import app.untitlednotes.ui.components.LabelPill
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.untitlednotes.data.AppSettings
import app.untitlednotes.data.AppViewModel
import app.untitlednotes.data.ColorSource
import app.untitlednotes.data.ContrastChoice
import app.untitlednotes.data.NoteSort
import app.untitlednotes.data.PaletteChoice
import app.untitlednotes.data.ThemeMode
import app.untitlednotes.system.Geofences
import app.untitlednotes.system.Reliability
import app.untitlednotes.ui.components.AccentDot
import app.untitlednotes.ui.components.AccentPicker
import app.untitlednotes.ui.theme.Accent
import app.untitlednotes.ui.theme.LocalIsDark
import app.untitlednotes.ui.theme.swatch
import app.untitlednotes.ui.theme.toKolor
import com.materialkolor.material3.rememberDynamicColorScheme
import java.time.LocalDate
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.Image
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import app.untitlednotes.R
import app.untitlednotes.system.Updates
import app.untitlednotes.data.AppStore
import app.untitlednotes.ui.theme.appColorScheme
import app.untitlednotes.widget.UntitledWidgetReceiver
import app.untitlednotes.widget.WidgetConfigActivity
import app.untitlednotes.widget.WidgetSettingsStore
import app.untitlednotes.widget.WidgetType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class AccentTarget(@StringRes val title: Int) { Note(R.string.color_default_note), Task(R.string.color_default_task), Seed(R.string.color_app) }

/** Asks Settings to open on a section (set just before going there). */
object SettingsJump {
    var tasks by mutableStateOf(false)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit, onStores: () -> Unit, onLicenses: () -> Unit, onTrash: () -> Unit, onWhatsNew: () -> Unit, onEgg: () -> Unit = {}) {
    val s = vm.settings
    val context = LocalContext.current
    val resources = LocalResources.current
    fun set(transform: (AppSettings) -> AppSettings) = vm.updateSettings(transform)
    var picking by remember { mutableStateOf<AccentTarget?>(null) }
    var pendingImport by remember { mutableStateOf<String?>(null) }

    // Reliability status, refreshed when coming back from system settings.
    var batteryOk by remember { mutableStateOf(Reliability.batteryUnrestricted(context)) }
    var notificationsOk by remember { mutableStateOf(Reliability.notificationsAllowed(context)) }
    // Only matters once a location reminder exists.
    var locationOk by remember { mutableStateOf(true) }
    val placesUsed = vm.watchedPlaces().isNotEmpty()
    // Widgets on the home screen, refreshed when coming back (one may have been added).
    var widgets by remember { mutableStateOf(emptyList<PlacedWidget>()) }
    val widgetScope = rememberCoroutineScope()
    LifecycleResumeEffect(Unit) {
        widgetScope.launch { widgets = placedWidgets(context, vm) }
        batteryOk = Reliability.batteryUnrestricted(context)
        notificationsOk = Reliability.notificationsAllowed(context)
        locationOk = Geofences.canWatchInBackground(context)
        onPauseOrDispose { }
    }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)!!.bufferedWriter().use { it.write(vm.exportJson()) }
            }.onSuccess { Toast.makeText(context, resources.getString(R.string.backup_saved), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, resources.getString(R.string.backup_not_saved), Toast.LENGTH_LONG).show() }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingImport = runCatching {
                context.contentResolver.openInputStream(uri)!!.use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        require(out.size() <= MAX_BACKUP_BYTES) { "Too large" }
                    }
                    out.toByteArray().decodeToString()
                }
            }.getOrNull()
            if (pendingImport == null) Toast.makeText(context, resources.getString(R.string.not_a_backup), Toast.LENGTH_LONG).show()
        }
    }
    val scope = rememberCoroutineScope()
    // Automatic backup: pick a folder, keep access to it, back up right away.
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
            set { it.copy(autoBackupFolder = uri.toString()) }
            AutoBackup.schedule(context, true)
            scope.launch { runCatching { AutoBackup.runNow(context) } }
        }
    }
    val styled = s.colorSource == ColorSource.WallpaperStyled || s.colorSource == ColorSource.Custom
    val appearance = buildList<@Composable () -> Unit> {
        add { ChoiceRow(stringResource(R.string.theme), ThemeMode.entries, s.themeMode, { stringResource(it.label) }) { v -> set { it.copy(themeMode = v) } } }
        add { ColorSourceRow(s) { v -> set { it.copy(colorSource = v) } } }
        if (s.colorSource == ColorSource.Custom) {
            add { SettingRow(stringResource(AccentTarget.Seed.title), onClick = { picking = AccentTarget.Seed }) { AccentDot(s.seed) { picking = AccentTarget.Seed } } }
        }
        if (styled) {
            add { PaletteRow(s) { v -> set { it.copy(paletteStyle = v) } } }
            add { ChoiceRow(stringResource(R.string.contrast), ContrastChoice.entries, s.contrast, { stringResource(it.label) }) { v -> set { it.copy(contrast = v) } } }
        }
        add { SwitchRow(stringResource(R.string.pure_black), checked = s.pureBlack) { v -> set { it.copy(pureBlack = v) } } }
    }

    val appearanceTitle = stringResource(R.string.section_appearance)
    val generalTitle = stringResource(R.string.section_general)
    val notesTitle = stringResource(R.string.tab_notes)
    val tasksTitle = stringResource(R.string.tab_tasks)
    val groceriesTitle = stringResource(R.string.tab_groceries)
    val widgetsTitle = stringResource(R.string.section_widgets)
    val dataTitle = stringResource(R.string.section_data)
    val updatesTitle = stringResource(R.string.section_updates)
    val sections = rememberSettingsSections(
        mapOf(
            appearanceTitle to Icons.Outlined.Palette,
            generalTitle to Icons.Outlined.Tune,
            notesTitle to Icons.Outlined.EditNote,
            tasksTitle to Icons.Outlined.TaskAlt,
            groceriesTitle to Icons.Outlined.ShoppingCart,
            widgetsTitle to Icons.Outlined.Widgets,
            dataTitle to Icons.Outlined.Storage,
            updatesTitle to Icons.Outlined.Update,
        ),
    )

    val list = rememberLazyListState()
    sections.list = list
    // Long press on the Tasks bell: straight to the Tasks section.
    LaunchedEffect(Unit) {
        if (SettingsJump.tasks) {
            SettingsJump.tasks = false
            sections.openAndReveal(tasksTitle)
        }
    }
    SettingsPage(stringResource(R.string.tab_settings), onBack, state = list) { with(sections) {
        // Reminders may be late or missing: a card says so at the top. Nothing when all is fine.
        val locationShownOk = locationOk || !placesUsed
        if (!notificationsOk || !batteryOk || !locationShownOk) item(key = "reliability") {
            ReliabilityCard(
                notificationsOk, batteryOk, locationShownOk,
                onNotifications = { Reliability.openNotificationSettings(context) },
                onBattery = { Reliability.openBattery(context) },
                onLocation = { Reliability.openAppSettings(context) },
                modifier = Modifier.animateItem(),
            )
        }
        section(appearanceTitle, *appearance.toTypedArray())
        section(
            generalTitle,
            { ChoiceRow(stringResource(R.string.open_on), listOf(0, 1, 2).filter { s.moduleOn(it) }, s.startTab, { stringResource(listOf(R.string.tab_notes, R.string.tab_tasks, R.string.tab_groceries)[it]) }) { v -> set { it.copy(startTab = v) } } },
            { SwitchRow(stringResource(R.string.hide_nav_on_scroll), checked = s.hideNavOnScroll) { v -> set { it.copy(hideNavOnScroll = v) } } },
            { SwitchRow(stringResource(R.string.haptic_feedback), checked = s.haptics) { v -> set { it.copy(haptics = v) } } },
            { SwitchRow(stringResource(R.string.sound_effects), checked = s.sounds) { v -> set { it.copy(sounds = v) }; if (v) Sounds.play(Sounds.Effect.TaskDone) } },
        )
        // Each module section starts with its main switch; when it is off, the rest is greyed.
        // Read when tapped (not when drawn): two switches tapped together see each other's change.
        val last = { vm.settings.modulesOn == 1 }
        section(
            notesTitle,
            { ModuleRow(notesTitle, s.notesOn, last) { v -> set { it.copy(notesOn = v) } } },
            *offWhen(!s.notesOn,
            { ChoiceRow(stringResource(R.string.layout), listOf(1, 2), s.noteColumns, { stringResource(if (it == 1) R.string.layout_list else R.string.layout_grid) }) { v -> set { it.copy(noteColumns = v) } } },
            { ChoiceRow(stringResource(R.string.sort_by), NoteSort.entries, s.noteSort, { stringResource(it.label) }) { v -> set { it.copy(noteSort = v) } } },
            { ChoiceRow(stringResource(R.string.preview_length), listOf(4, 9, 16), s.notePreviewLines, { stringResource(when (it) { 4 -> R.string.length_short; 9 -> R.string.length_medium; else -> R.string.length_long }) }) { v -> set { it.copy(notePreviewLines = v) } } },
            { SwitchRow(stringResource(R.string.formatting_bar), checked = s.noteToolbar) { v -> set { it.copy(noteToolbar = v) } } },
            { SettingRow(stringResource(AccentTarget.Note.title), onClick = { picking = AccentTarget.Note }) { AccentDot(s.defaultNoteAccent) { picking = AccentTarget.Note } } },
            ),
        )
        section(
            tasksTitle,
            { ModuleRow(tasksTitle, s.tasksOn, last, silencesReminders = true) { v -> set { it.copy(tasksOn = v) } } },
            *offWhen(!s.tasksOn,
            { ChoiceRow(stringResource(R.string.unlabeled_tasks_place), listOf(false, true), s.unlabeledTasksLast, { stringResource(if (it) R.string.at_bottom else R.string.at_top) }, help = stringResource(R.string.unlabeled_tasks_place_help)) { v -> set { it.copy(unlabeledTasksLast = v) } } },
            { SettingRow(stringResource(AccentTarget.Task.title), onClick = { picking = AccentTarget.Task }) { AccentDot(s.defaultTaskAccent) { picking = AccentTarget.Task } } },
            { SwitchRow(stringResource(R.string.pin_tasks), checked = s.persistentNotification, enabled = notificationsOk, help = stringResource(R.string.pin_tasks_help)) { v -> set { it.copy(persistentNotification = v) } } },
            *if (s.persistentNotification) arrayOf<@Composable () -> Unit>({ NotificationLabelsRow(vm) }) else emptyArray(),
            { SwitchRow(stringResource(R.string.precise_reminders), checked = s.preciseReminders, help = stringResource(R.string.precise_reminders_help)) { v -> set { it.copy(preciseReminders = v) } } },
            ),
        )
        section(
            groceriesTitle,
            { ModuleRow(groceriesTitle, s.groceriesOn, last) { v -> set { it.copy(groceriesOn = v) } } },
            *offWhen(!s.groceriesOn,
            { NavRow(stringResource(R.string.stores_and_aisles), onClick = onStores) },
            { SwitchRow(stringResource(R.string.keep_screen_on), checked = s.keepScreenOnInGroceries) { v -> set { it.copy(keepScreenOnInGroceries = v) } } },
            { SwitchRow(stringResource(R.string.check_off_everywhere), checked = s.cartEverywhere, help = stringResource(R.string.check_off_everywhere_help)) { v -> set { it.copy(cartEverywhere = v) } } },
            ),
        )
        section(widgetsTitle, *widgetRows(context, widgets).toTypedArray())
        section(
            dataTitle,
            {
                SwitchRow(
                    stringResource(R.string.auto_backup),
                    if (s.autoBackupFolder == null) stringResource(R.string.auto_backup_off, AutoBackup.KEEP)
                    else stringResource(R.string.auto_backup_on, folderLabel(s.autoBackupFolder) ?: stringResource(R.string.the_folder), s.lastBackupAt?.let { backupDate(it) } ?: stringResource(R.string.not_yet)), s.autoBackupFolder != null,
                    help = stringResource(R.string.auto_backup_help, AutoBackup.KEEP),
                ) { on ->
                    if (on) pickFolder.launch(null) else {
                        set { it.copy(autoBackupFolder = null) }
                        AutoBackup.schedule(context, false)
                    }
                }
            },
            *if (s.autoBackupFolder != null) arrayOf<@Composable () -> Unit>({
                NavRow(stringResource(R.string.back_up_now)) {
                    scope.launch {
                        runCatching { AutoBackup.runNow(context) }
                            .onSuccess { Toast.makeText(context, resources.getString(R.string.backup_saved_as, it), Toast.LENGTH_SHORT).show() }
                            .onFailure { Toast.makeText(context, resources.getString(R.string.backup_failed), Toast.LENGTH_LONG).show() }
                    }
                }
            }) else emptyArray(),
            { NavRow(stringResource(R.string.export_everything)) { export.launch("untitled-notes-${LocalDate.now()}.json") } },
            { NavRow(stringResource(R.string.import_backup)) { import.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) } },
            { NavRow(stringResource(R.string.trash), if (vm.trashCount == 0) stringResource(R.string.trash_empty) else pluralStringResource(R.plurals.trash_items, vm.trashCount, vm.trashCount), onClick = onTrash) },
            { TrashDurationRow(s.trashDays, vm::purgedBy) { v -> set { it.copy(trashDays = v) } } },
        )
        // Staying up to date without a store: Obtainium is the advice, checking at launch the option.
        section(
            updatesTitle,
            { NavRow(stringResource(R.string.updates_obtainium), stringResource(R.string.updates_text)) { Updates.addToObtainium(context) } },
            {
                SwitchRow(stringResource(R.string.updates_check), stringResource(R.string.updates_check_sub), s.checkUpdates) { v ->
                    set { it.copy(checkUpdates = v, seenHints = it.seenHints + Updates.ASKED) }
                }
            },
            { NavRow(stringResource(R.string.updates_latest)) { Updates.open(context, "${Updates.GITHUB_URL}/releases/latest") } },
            { ChoiceRow(stringResource(R.string.show_whats_new), WhatsNewMode.entries, s.whatsNew, { stringResource(it.label) }) { v -> set { it.copy(whatsNew = v) } } },
        )
        // About: always shown, at the very bottom.
        item(key = "about") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.animateItem().fillMaxWidth().padding(top = 24.dp),
            ) {
                Column {
                    AboutCard(context.app.versionName.ifEmpty { "?" }, onEgg, onWhatsNew, onLicenses)
                }
            }
        }
    } }

    pendingImport?.let { json ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text(stringResource(R.string.replace_everything)) },
            text = { Text(stringResource(R.string.replace_everything_text)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    runCatching { vm.importJson(json) }
                        .onSuccess { Toast.makeText(context, resources.getString(R.string.imported, it), Toast.LENGTH_LONG).show() }
                        .onFailure { Toast.makeText(context, resources.getString(R.string.not_a_backup), Toast.LENGTH_LONG).show() }
                }) { Text(stringResource(R.string.replace)) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    picking?.let { target ->
        ModalBottomSheet(onDismissRequest = { picking = null }) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp)) {
                Text(stringResource(target.title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 16.dp))
                val current = when (target) { AccentTarget.Note -> s.defaultNoteAccent; AccentTarget.Task -> s.defaultTaskAccent; AccentTarget.Seed -> s.seed }
                AccentPicker(current, { a: Accent ->
                    set {
                        when (target) {
                            AccentTarget.Note -> it.copy(defaultNoteAccent = a)
                            AccentTarget.Task -> it.copy(defaultTaskAccent = a)
                            AccentTarget.Seed -> it.copy(seed = if (a.isNone) Accent.Purple else a)
                        }
                    }
                })
            }
        }
    }
}

/** Where the colors come from: one chip per source, showing the palette it gives. */
@Composable
private fun ColorSourceRow(s: AppSettings, onSelect: (ColorSource) -> Unit) {
    val context = LocalContext.current
    val dark = LocalIsDark.current
    val haptic = rememberHaptics()
    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        HelpTitle(
            stringResource(R.string.colors),
            stringResource(R.string.colors_help),
            Modifier.padding(horizontal = 20.dp),
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ColorSource.entries.forEach { source ->
                val scheme = remember(source, s.seed, s.paletteStyle, s.contrast, dark) {
                    appColorScheme(context, s.copy(colorSource = source, pureBlack = false), dark)
                }
                SwatchChip(scheme, stringResource(source.label), source == s.colorSource) {
                    haptic(HapticFeedbackType.SegmentTick)
                    onSelect(source)
                }
            }
        }
    }
}

/** A chip showing a palette (three dots) and its name; outlined in the primary color when chosen. */
@Composable
private fun SwatchChip(scheme: ColorScheme, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .border(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .background(scheme.surfaceContainer)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
            listOf(scheme.primary, scheme.secondary, scheme.tertiary).forEach {
                Box(Modifier.size(22.dp).clip(CircleShape).background(it).border(1.5.dp, scheme.surfaceContainer, CircleShape))
            }
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurface, modifier = Modifier.padding(top = 8.dp))
    }
}

/** Notifications blocked or battery restricted: reminders may be missing or late. Each fix is one tap. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReliabilityCard(
    notificationsOk: Boolean,
    batteryOk: Boolean,
    locationOk: Boolean,
    onNotifications: () -> Unit,
    onBattery: () -> Unit,
    onLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val toCheck = listOf(notificationsOk, batteryOk, locationOk).count { !it }
    // Neutral like the sections below it: only the bell says something is wrong. One line per
    // setting to fix, each with its own button; a line goes away once its setting is right.
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainer,
        modifier = modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
    ) {
        Column {
            Row(Modifier.padding(start = 16.dp, end = 20.dp, top = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).background(colors.errorContainer, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.NotificationsActive, null, Modifier.size(22.dp), tint = colors.onErrorContainer)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(stringResource(R.string.reminders_late), style = MaterialTheme.typography.titleMedium)
                    Text(
                        pluralStringResource(R.plurals.settings_to_check, toCheck, toCheck),
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                    )
                }
            }
            if (!notificationsOk) FixRow(stringResource(R.string.notifications), stringResource(R.string.allow), onNotifications)
            if (!batteryOk) FixRow(stringResource(R.string.battery), stringResource(R.string.battery_fix), onBattery)
            // Location reminders need "Allow all the time".
            if (!locationOk) FixRow(stringResource(R.string.location), stringResource(R.string.allow), onLocation)
        }
    }
}

/** A setting to fix: its name, then the button that opens the right screen. */
@Composable
private fun FixRow(title: String, action: String, onClick: () -> Unit) {
    HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.surface)
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Button(onClick = onClick) { Text(action) }
    }
}

/** Palette styles shown as small swatches generated from the current seed. */
@Composable
private fun PaletteRow(s: AppSettings, onSelect: (PaletteChoice) -> Unit) {
    val context = LocalContext.current
    val seed = remember(s.colorSource, s.seed) {
        s.seedColor(if (s.colorSource == ColorSource.WallpaperStyled) wallpaperColor(context) else null)
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        Text(stringResource(R.string.style), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 20.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PaletteChoice.entries.forEach { p -> PaletteChip(seed, p, p == s.paletteStyle) { onSelect(p) } }
        }
    }
}

@Composable
private fun PaletteChip(seed: Color, choice: PaletteChoice, selected: Boolean, onClick: () -> Unit) {
    val scheme = rememberDynamicColorScheme(seedColor = seed, isDark = LocalIsDark.current, style = choice.toKolor())
    SwatchChip(scheme, stringResource(choice.label), selected, onClick)
}

/** Where the code lives. */
private const val GITHUB_URL = Updates.GITHUB_URL

/**
 * About, centered: the logo (tap it five times in a row for the hidden screen: each tap bumps
 * it a little more, with a rising note), the name, a line on what the app is, the version and
 * the author, then the GitHub button and What's new / Licenses.
 */
@Composable
private fun AboutCard(version: String, onEgg: () -> Unit, onWhatsNew: () -> Unit, onLicenses: () -> Unit) {
    val context = LocalContext.current
    val haptic = rememberHaptics()
    val bump = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    var taps by remember { mutableIntStateOf(0) }
    var lastTap by remember { mutableLongStateOf(0L) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painterResource(R.drawable.ic_launcher_foreground), null,
            Modifier
                // A hidden toy: screen readers skip it.
                .clearAndSetSemantics {}
                .size(96.dp)
                .clip(CircleShape)
                .clickable(interactionSource = null, indication = null) {
                    val now = System.currentTimeMillis()
                    taps = if (now - lastTap < 1500) taps + 1 else 1
                    lastTap = now
                    if (taps >= 5) {
                        taps = 0
                        haptic(HapticFeedbackType.Confirm)
                        onEgg()
                    } else {
                        haptic(HapticFeedbackType.SegmentTick)
                        if (taps > 1) Sounds.play(Sounds.Effect.Chime, 0.8f + taps * 0.15f)
                        scope.launch {
                            bump.snapTo(1f + taps * 0.08f)
                            bump.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = 400f))
                        }
                    }
                }
                .graphicsLayer { scaleX = bump.value; scaleY = bump.value; rotationZ = (bump.value - 1f) * 40f },
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
        )
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.tagline),
            style = MaterialTheme.typography.bodyMedium, color = muted, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
        Text(stringResource(R.string.version, version), style = MaterialTheme.typography.labelMedium, color = muted, modifier = Modifier.padding(top = 12.dp))
        Text(stringResource(R.string.made_by), style = MaterialTheme.typography.labelMedium, color = muted, modifier = Modifier.padding(top = 2.dp))
        Text(stringResource(R.string.ai_note), style = MaterialTheme.typography.labelSmall, color = muted.copy(alpha = 0.7f), modifier = Modifier.padding(top = 2.dp))
        Button(
            onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, GITHUB_URL.toUri())) } },
            modifier = Modifier.padding(top = 20.dp),
        ) {
            Icon(painterResource(R.drawable.ic_github), null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.star_on_github))
        }
        // Side by side, or one under the other when a narrow screen or large text has no room:
        // a button's label never breaks mid-word.
        FlowRow(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(onClick = onWhatsNew) { Text(stringResource(R.string.whats_new), maxLines = 1, softWrap = false) }
            OutlinedButton(onClick = onLicenses) { Text(stringResource(R.string.licenses), maxLines = 1, softWrap = false) }
        }
        TextButton(
            onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, bugReportUri(version))) } },
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Icon(Icons.Rounded.BugReport, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.report_bug))
        }
    }
}

/**
 * GitHub's bug form with the app version and the phone already filled in. The browser sends it:
 * the app itself still has no Internet access.
 */
private fun bugReportUri(version: String): Uri {
    val maker = Build.MANUFACTURER.replaceFirstChar(Char::uppercase)
    val phone = if (Build.MODEL.startsWith(Build.MANUFACTURER, ignoreCase = true)) Build.MODEL else "$maker ${Build.MODEL}"
    return "$GITHUB_URL/issues/new".toUri().buildUpon()
        .appendQueryParameter("template", "bug.yml")
        .appendQueryParameter("version", version)
        .appendQueryParameter("device", "$phone, Android ${Build.VERSION.RELEASE}")
        .build()
}

/** The backup folder as the user knows it ("Documents/Backups"), from its tree URI; null if unknown. */
private fun folderLabel(uri: String?): String? = runCatching {
    DocumentsContract.getTreeDocumentId(Uri.parse(uri)).substringAfter(':').ifBlank { null }
}.getOrNull()

private fun backupDate(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("d MMM, HH:mm"))

@Composable
internal fun daysLabel(days: Int) = when (days) {
    365 -> stringResource(R.string.duration_year)
    180 -> stringResource(R.string.duration_6_months)
    else -> pluralStringResource(R.plurals.days, days, days)
}

/**
 * Slider over the trash duration stops. The new value is applied (and the
 * trash purged) only when the finger lifts, so sliding past "1 day" on the way
 * never deletes anything by accident. A shorter duration that would delete
 * items now asks first.
 */
@Composable
private fun TrashDurationRow(days: Int, purgedBy: (Int) -> Int, onCommit: (Int) -> Unit) {
    val choices = AppStore.TRASH_CHOICES
    var index by remember(days) { mutableIntStateOf(choices.indexOf(days).takeIf { it >= 0 } ?: choices.indexOf(30)) }
    var confirm by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    SliderRow(
        stringResource(R.string.keep_deleted),
        value = index.toFloat(),
        help = stringResource(R.string.keep_deleted_help),
        range = 0f..(choices.size - 1).toFloat(),
        steps = choices.size - 2,
        label = { daysLabel(choices[it.roundToInt().coerceIn(choices.indices)]) },
        onRelease = {
            val chosen = choices[index]
            val lost = if (chosen < days) purgedBy(chosen) else 0
            if (lost > 0) confirm = chosen to lost else onCommit(chosen)
        },
    ) { index = it.roundToInt().coerceIn(choices.indices) }

    confirm?.let { (chosen, lost) ->
        val back = { confirm = null; index = choices.indexOf(days).takeIf { it >= 0 } ?: choices.indexOf(30) }
        AlertDialog(
            onDismissRequest = back,
            icon = { Icon(Icons.Outlined.DeleteOutline, null) },
            title = { Text(pluralStringResource(R.plurals.delete_items_title, lost, lost)) },
            text = {
                Text(pluralStringResource(R.plurals.trash_older, lost, lost, daysLabel(chosen)))
            },
            confirmButton = { TextButton(onClick = { confirm = null; onCommit(chosen) }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = back) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private class PlacedWidget(val id: Int, val title: String)

/** The app's widgets on the home screens, named by what each one shows. */
private suspend fun placedWidgets(context: Context, vm: AppViewModel): List<PlacedWidget> {
    val counts = HashMap<WidgetType, Int>()
    return WidgetType.allIds(context).map { id ->
        val settings = WidgetSettingsStore.load(context, id)
        val type = WidgetType.of(context, id, settings)
        val number = (counts[type] ?: 0) + 1
        counts[type] = number
        val title = when (type) {
            WidgetType.Tasks, WidgetType.Groceries -> context.getString(R.string.widget_named, context.getString(type.title)) + if (number > 1) " $number" else ""
            // A note widget is named by its note.
            WidgetType.Note -> context.getString(R.string.widget_note) + (vm.widgetNote(settings.noteId)?.headline()?.ifBlank { null }?.let { " · $it" } ?: "")
        }
        PlacedWidget(id, title)
    }
}

/**
 * One row per widget on the home screen, opening its settings (some launchers have no
 * "reconfigure" in the long-press menu), then a button that asks the launcher to add one.
 */
private fun widgetRows(context: Context, widgets: List<PlacedWidget>): List<@Composable () -> Unit> {
    val placed = widgets.map { w ->
        @Composable {
            NavRow(w.title) {
                runCatching {
                    context.startActivity(
                        Intent(context, WidgetConfigActivity::class.java)
                            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, w.id),
                    )
                }
            }
        }
    }
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) {
        return placed.ifEmpty { listOf { SettingRow(stringResource(R.string.no_widget), stringResource(R.string.no_widget_help)) } }
    }
    val add = @Composable {
        NavRow(stringResource(R.string.add_widget)) {
            runCatching { manager.requestPinAppWidget(ComponentName(context, UntitledWidgetReceiver::class.java), null, null) }
        }
    }
    return placed + add
}

/**
 * What the pinned notification lists: "No label" and each label, as pills to tick. Unticked,
 * their tasks stay in the app and leave the notification (the label sheet has the same switch).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationLabelsRow(vm: AppViewModel) {
    val haptic = rememberHaptics()
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
        HelpTitle(stringResource(R.string.in_notification), stringResource(R.string.in_notification_help))
        FlowRow(
            Modifier.padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            @Composable
            fun Pill(label: Label, shown: Boolean, plain: Boolean = false, onToggle: () -> Unit) = LabelPill(
                label,
                Modifier
                    .clip(CircleShape)
                    .toggleable(shown, role = Role.Checkbox) {
                        haptic(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                        onToggle()
                    },
                large = true, selected = shown, plain = plain,
            )
            val unlabeled = vm.settings.unlabeledInNotification
            Pill(Label(stringResource(R.string.no_label)), unlabeled, plain = true) {
                vm.updateSettings { it.copy(unlabeledInNotification = !unlabeled) }
            }
            vm.labels.forEach { l ->
                key(l.key) { Pill(l, !l.hideInNotification) { vm.saveLabel(l.copy(hideInNotification = !l.hideInNotification)) } }
            }
        }
    }
}

/** The rows of a module section, greyed and not usable while the module is [off]. */
private fun offWhen(off: Boolean, vararg rows: @Composable () -> Unit): Array<@Composable () -> Unit> =
    rows.map { row -> @Composable { DisabledWhen(off) { row() } } }.toTypedArray()

/**
 * The main switch of a module, first in its section; off, a short line says what that means.
 * The last module on can't be turned off: the row shakes, the phone
 * buzzes, a short "nope" plays and a message says why for a few seconds.
 */
@Composable
private fun ModuleRow(module: String, checked: Boolean, last: () -> Boolean, silencesReminders: Boolean = false, onChange: (Boolean) -> Unit) {
    val haptic = rememberHaptics()
    val shake = remember { Animatable(0f) }
    var refused by remember { mutableIntStateOf(0) }
    var why by remember { mutableStateOf(false) }
    LaunchedEffect(refused) {
        if (refused == 0) return@LaunchedEffect
        why = true
        launch { shake.animateTo(0f, armedShake()) }
        delay(ARMED_MS.toLong())
        why = false
    }
    fun set(v: Boolean) {
        if (!v && last()) {
            haptic(HapticFeedbackType.Reject)
            Sounds.play(Sounds.Effect.Denied)
            refused++
        } else {
            haptic(if (v) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            onChange(v)
        }
    }
    val error = MaterialTheme.colorScheme.error
    Column(Modifier.graphicsLayer { translationX = shake.value.dp.toPx() }) {
        SettingRow(
            stringResource(R.string.use_module, module),
            when {
                checked -> null
                silencesReminders -> stringResource(R.string.module_off_tasks)
                else -> stringResource(R.string.module_off)
            },
            onClick = { set(!checked) },
            checked = checked,
        ) {
            Switch(
                checked = checked,
                onCheckedChange = null,
                thumbContent = if (why) {
                    { Icon(Icons.Rounded.Lock, null, Modifier.size(SwitchDefaults.IconSize)) }
                } else null,
                colors = if (why) SwitchDefaults.colors(checkedTrackColor = error, checkedIconColor = error) else SwitchDefaults.colors(),
            )
        }
        AnimatedVisibility(
            why,
            enter = expandVertically(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(),
            exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(),
        ) {
            Row(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ErrorOutline, null, Modifier.size(18.dp), tint = error)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.module_last), style = MaterialTheme.typography.labelLarge, color = error)
            }
        }
    }
}
