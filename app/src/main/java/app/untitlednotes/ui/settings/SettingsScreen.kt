package app.untitlednotes.ui.settings

import io.github.untitledapps.kit.components.SheetIcon
import io.github.untitledapps.kit.components.SheetRow
import io.github.untitledapps.kit.components.SheetCard
import io.github.untitledapps.kit.components.KitSheet
import io.github.untitledapps.kit.components.ColorSheet
import app.untitlednotes.widget.Widgets
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.untitledapps.kit.settings.AboutCard
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import io.github.untitledapps.kit.sound.KitSound

import app.untitlednotes.ui.theme.look
import app.untitlednotes.ui.theme.with

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import androidx.compose.material.icons.rounded.Update
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.core.net.toUri
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import app.untitlednotes.ui.notes.headline
import app.untitlednotes.app
import io.github.untitledapps.kit.components.rememberHaptics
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
import io.github.untitledapps.kit.components.ARMED_MS
import io.github.untitledapps.kit.components.armedShake
import app.untitlednotes.data.modulesOn
import app.untitlednotes.data.moduleOn
import android.content.Intent
import androidx.compose.runtime.rememberCoroutineScope
import app.untitlednotes.system.NotesBackups
import io.github.untitledapps.kit.backup.rememberBackupRows
import app.untitlednotes.system.Sounds
import kotlinx.coroutines.launch
import app.untitlednotes.widget.widgetNote
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Add
import android.os.Build
import androidx.compose.material.icons.outlined.Widgets
import app.untitlednotes.data.WhatsNewMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import app.untitlednotes.data.NoteSort
import app.untitlednotes.system.Geofences
import app.untitlednotes.system.Reliability
import io.github.untitledapps.kit.components.AccentDot
import androidx.compose.material3.Surface
import android.appwidget.AppWidgetManager
import android.content.Context
import android.net.Uri
import androidx.compose.ui.res.painterResource
import app.untitlednotes.R
import app.untitlednotes.system.NotesUpdates
import app.untitlednotes.system.updateChoices
import app.untitlednotes.system.with
import io.github.untitledapps.kit.updates.updateRows
import app.untitlednotes.data.AppStore
import app.untitlednotes.widget.WidgetConfigActivity
import app.untitlednotes.widget.WidgetSettingsStore
import app.untitlednotes.widget.WidgetType

private enum class AccentTarget(@StringRes val title: Int) { Note(R.string.color_default_note), Task(R.string.color_default_task) }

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
    var picking by rememberSaveable { mutableStateOf<AccentTarget?>(null) }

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

    // One just asked for from here: its content may be saved after this screen is back.
    LaunchedEffect(Widgets.pinned) { if (Widgets.pinned > 0) widgets = placedWidgets(context, vm) }

    val backupRows = rememberBackupRows(remember { NotesBackups(context.app) })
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
        section(appearanceTitle, *appearanceRows(s.look()) { look -> set { it.with(look) } })
        section(
            generalTitle,
            { ChoiceRow(stringResource(R.string.open_on), listOf(0, 1, 2).filter { s.moduleOn(it) }, s.startTab, { stringResource(listOf(R.string.tab_notes, R.string.tab_tasks, R.string.tab_groceries)[it]) }) { v -> set { it.copy(startTab = v) } } },
            { SwitchRow(stringResource(R.string.hide_nav_on_scroll), checked = s.hideNavOnScroll) { v -> set { it.copy(hideNavOnScroll = v) } } },
            { SwitchRow(stringResource(R.string.haptic_feedback), checked = s.haptics) { v -> set { it.copy(haptics = v) } } },
            { SwitchRow(stringResource(R.string.sound_effects), checked = s.sounds) { v -> set { it.copy(sounds = v) }; if (v) Sounds.play(KitSound.TaskDone) } },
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
            { ModuleRow(tasksTitle, s.tasksOn, last) { v -> set { it.copy(tasksOn = v) } } },
            *offWhen(!s.tasksOn,
            { ChoiceRow(stringResource(R.string.unlabeled_tasks_place), listOf(false, true), s.unlabeledTasksLast, { stringResource(if (it) R.string.unlabeled_last else R.string.unlabeled_first) }) { v -> set { it.copy(unlabeledTasksLast = v) } } },
            { SettingRow(stringResource(AccentTarget.Task.title), onClick = { picking = AccentTarget.Task }) { AccentDot(s.defaultTaskAccent) { picking = AccentTarget.Task } } },
            { SwitchRow(stringResource(R.string.steps_open), checked = s.stepsOpen) { v -> set { it.copy(stepsOpen = v) } } },
            { SwitchRow(stringResource(R.string.pin_tasks), checked = s.persistentNotification, enabled = notificationsOk, help = stringResource(R.string.pin_tasks_help)) { v -> set { it.copy(persistentNotification = v) } } },
            *if (s.persistentNotification) arrayOf<@Composable () -> Unit>({ NotificationLabelsRow(vm) }) else emptyArray(),
            { SwitchRow(stringResource(R.string.precise_reminders), checked = s.preciseReminders, help = stringResource(R.string.precise_reminders_help)) { v -> set { it.copy(preciseReminders = v) } } },
            ),
        )
        section(
            groceriesTitle,
            { ModuleRow(groceriesTitle, s.groceriesOn, last) { v -> set { it.copy(groceriesOn = v) } } },
            *offWhen(!s.groceriesOn,
            { SwitchRow(stringResource(R.string.keep_screen_on), checked = s.keepScreenOnInGroceries) { v -> set { it.copy(keepScreenOnInGroceries = v) } } },
            { SwitchRow(stringResource(R.string.check_off_everywhere), checked = s.cartEverywhere, help = stringResource(R.string.check_off_everywhere_help)) { v -> set { it.copy(cartEverywhere = v) } } },
            { NavRow(stringResource(R.string.stores_and_aisles), icon = Icons.Outlined.Storefront, onClick = onStores) },
            ),
        )
        section(widgetsTitle, *widgetRows(context, vm, widgets).toTypedArray())
        section(
            dataTitle,
            *backupRows,
            { TrashDurationRow(s.trashDays, vm::purgedBy) { v -> set { it.copy(trashDays = v) } } },
            { NavRow(stringResource(R.string.trash), icon = Icons.Outlined.DeleteOutline, onClick = onTrash) },
        )
        // Staying up to date without a store: Obtainium is the advice, checking at launch the option.
        section(
            updatesTitle,
            *updateRows(NotesUpdates, s.updateChoices) { c -> set { it.with(c) } },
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
                    val version = context.app.versionName.ifEmpty { "?" }
                    AboutCard(
                        logo = painterResource(R.drawable.ic_launcher_foreground),
                        name = stringResource(R.string.app_name),
                        tagline = stringResource(R.string.tagline),
                        version = version,
                        repoUrl = GITHUB_URL,
                        onReportBug = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, bugReportUri(version))) } },
                        onWhatsNew = onWhatsNew,
                        onLicenses = onLicenses,
                        onEgg = onEgg,
                    )
                }
            }
        }
    } }

    picking?.let { target ->
        val current = when (target) { AccentTarget.Note -> s.defaultNoteAccent; AccentTarget.Task -> s.defaultTaskAccent }
        ColorSheet(stringResource(target.title), current, onDismiss = { picking = null }) { a ->
            set {
                when (target) {
                    AccentTarget.Note -> it.copy(defaultNoteAccent = a)
                    AccentTarget.Task -> it.copy(defaultTaskAccent = a)
                }
            }
        }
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
            if (!notificationsOk) FixRow(stringResource(R.string.notifications), stringResource(io.github.untitledapps.kit.R.string.kit_allow), onNotifications)
            if (!batteryOk) FixRow(stringResource(R.string.battery), stringResource(R.string.battery_fix), onBattery)
            // Location reminders need "Allow all the time".
            if (!locationOk) FixRow(stringResource(R.string.location), stringResource(io.github.untitledapps.kit.R.string.kit_allow), onLocation)
        }
    }
}

/** A setting to fix: its name, then the button that opens the right screen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FixRow(title: String, action: String, onClick: () -> Unit) {
    HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.surface)
    // Large text on a small screen: the button goes under the name, which stays whole.
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(end = 12.dp))
        Button(onClick = onClick) { Text(action) }
    }
}

/** Where the code lives. */
private val GITHUB_URL = NotesUpdates.repoUrl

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

@Composable
internal fun daysLabel(days: Int, inSentence: Boolean = false): String {
    val label = when (days) {
        365 -> stringResource(R.string.duration_year)
        180 -> stringResource(R.string.duration_6_months)
        else -> pluralStringResource(R.plurals.days, days, days)
    }
    // "1 Year" starts a text; in the middle of a sentence it takes no capital ("older than 1 year").
    return if (inSentence) label.lowercase() else label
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
    var confirm by rememberSaveable { mutableStateOf<Pair<Int, Int>?>(null) }
    // On the duration being asked about, if the screen turned meanwhile.
    var index by remember(days) { mutableIntStateOf(choices.indexOf(confirm?.first ?: days).takeIf { it >= 0 } ?: choices.indexOf(30)) }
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
                Text(pluralStringResource(R.plurals.trash_older, lost, lost, daysLabel(chosen, inSentence = true)))
            },
            confirmButton = { TextButton(onClick = { confirm = null; onCommit(chosen) }) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = back) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** The icons of the app's tabs. */
private val WidgetType.icon: ImageVector
    get() = when (this) {
        WidgetType.Tasks -> Icons.Outlined.TaskAlt
        WidgetType.Groceries -> Icons.Outlined.ShoppingCart
        WidgetType.Note -> Icons.Outlined.EditNote
    }

private class PlacedWidget(val id: Int, val title: String, val icon: ImageVector)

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
        PlacedWidget(id, title, type.icon)
    }
}

/**
 * One row per widget on the home screen, opening its settings (some launchers have no
 * "reconfigure" in the long-press menu), then a button that asks the launcher to add one.
 */
private fun widgetRows(context: Context, store: AppStore, widgets: List<PlacedWidget>): List<@Composable () -> Unit> {
    val placed = widgets.map { w ->
        @Composable {
            NavRow(w.title, icon = w.icon) {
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
    val add = @Composable { AddWidgetRow(WidgetType.entries.filter { it.isOn(store) }) { Widgets.pin(context, it) } }
    return placed + add
}

/** "Add a widget": asks what it shows among [types] (the sections in use) before the launcher does its part. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddWidgetRow(types: List<WidgetType>, onPick: (WidgetType) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    NavRow(stringResource(R.string.add_widget), icon = Icons.Rounded.Add) {
        if (types.size > 1) choosing = true else onPick(types.firstOrNull() ?: WidgetType.Tasks)
    }
    if (choosing) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        KitSheet(onDismiss = { choosing = false }, Icons.Outlined.Widgets, stringResource(R.string.add_widget), state = sheet) {
            SheetCard {
                types.forEach { type ->
                    SheetRow(stringResource(type.title), lead = { SheetIcon(type.icon) }, onClick = {
                        // The sheet leaves first: the launcher's question opens over a still page.
                        if (sheet.targetValue != SheetValue.Hidden) scope.launch { sheet.hide() }.invokeOnCompletion {
                            if (it == null) { choosing = false; onPick(type) }
                        }
                    })
                }
            }
        }
    }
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
                    // Tasks turned off: still read with its state, not changed (from a screen reader either).
                    .toggleable(shown, enabled = LocalSettingsEnabled.current, role = Role.Checkbox) {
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
 * The main switch of a module, first in its section; off, the rows under it are greyed.
 * The last module on can't be turned off: the row shakes, the phone
 * buzzes, a short "nope" plays and a message says why for a few seconds.
 */
@Composable
private fun ModuleRow(module: String, checked: Boolean, last: () -> Boolean, onChange: (Boolean) -> Unit) {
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
            stringResource(R.string.show_module, module),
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
