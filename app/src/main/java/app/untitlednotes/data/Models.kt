package app.untitlednotes.data

import android.content.res.Resources
import androidx.annotation.StringRes
import app.untitlednotes.R
import app.untitlednotes.ui.theme.Accent
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.LocalDateTime

/*
 * Everything here is @Serializable: the same JSON is used for the local
 * database rows and for the export file, so adding a field with a default
 * value never breaks older data.
 */

@Serializable
data class Note(
    val id: Long,
    val title: String,
    val body: String,
    val accent: Accent = Accent.None,
    /** Favorite notes are listed first, under a star. Stored as "pinned" (its earlier name). */
    @kotlinx.serialization.SerialName("pinned")
    val favorite: Boolean = false,
    /** Labels; the list groups notes by their first one. */
    val tags: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    /** Shows its title only until unlocked with the fingerprint or the phone's PIN (see NoteLock). */
    val locked: Boolean = false,
    /** Shows the note when arriving at (or leaving) a place. */
    val place: PlaceReminder? = null,
) {
    val isBlank: Boolean get() = title.isBlank() && body.isBlank()
}

@Serializable
data class TaskItem(
    val id: Long,
    val text: String,
    val detail: String = "",
    val accent: Accent = Accent.None,
    val done: Boolean = false,
    @Serializable(with = LocalDateTimeSerializer::class)
    val reminder: LocalDateTime? = null,
    /** Position in the active list. Kept while completed, so un-completing restores it. */
    val order: Long = 0,
    val completedAt: Long? = null,
    /** Labels; the list groups tasks by their first one. */
    val tags: List<String> = emptyList(),
    /** Comes back after being checked off (needs a [reminder]); see [Repeat]. */
    val repeat: Repeat? = null,
    /** A small checklist inside the task. Checking them all doesn't complete it. */
    val steps: List<Step> = emptyList(),
    /** Rings when arriving at (or leaving) a place, with or without a time [reminder]. */
    val place: PlaceReminder? = null,
)

/** A step of a task. Ids are only unique within their task. */
@Serializable
data class Step(val id: Long, val text: String, val done: Boolean = false)

/** "2/5": its steps done out of all, as the widget and the notification show them. */
fun TaskItem.stepsCount(): String = "${steps.count { it.done }}/${steps.size}"

/** The task with a new step at the end. */
/** Its reminder has passed and it is still to do: shown in red in the app, the widget and the notification. */
fun TaskItem.isLate(now: LocalDateTime = LocalDateTime.now()): Boolean = !done && reminder?.isBefore(now) == true

/** "Mon 7 Dec, 20:33": a reminder in the list, the widget and the notification. */
val ReminderFormat: java.time.format.DateTimeFormatter = java.time.format.DateTimeFormatter.ofPattern("EEE d MMM, HH:mm")

fun TaskItem.withStep(text: String): TaskItem =
    copy(steps = steps + Step((steps.maxOfOrNull { it.id } ?: 0) + 1, text.trim()))

fun TaskItem.updateStep(id: Long, transform: (Step) -> Step): TaskItem =
    copy(steps = steps.map { if (it.id == id) transform(it) else it })

@Serializable
data class Aisle(val id: Long, val name: String, val accent: Accent = Accent.None)

@Serializable
data class Store(
    val id: Long,
    val name: String,
    val accent: Accent = Accent.None,
    /** When false the store is a simple list, even if aisles are defined. */
    val aislesEnabled: Boolean = false,
    /** Ordered as walked through the shop. */
    val aisles: List<Aisle> = emptyList(),
    /** Where the shop is: arriving there shows the list (when something is left to buy). */
    val place: PlaceReminder? = null,
) {
    val usesAisles: Boolean get() = aislesEnabled && aisles.isNotEmpty()
}

@Serializable
data class GroceryItem(
    val id: Long,
    val storeId: Long,
    val name: String,
    val quantity: String = "",
    val aisleId: Long? = null,
    val checked: Boolean = false,
    /** When it went in the cart: the cart lists the latest first. */
    val checkedAt: Long = 0,
)

/**
 * A label shared by notes and tasks. Items store label names; this gives each
 * name its color and an optional emoji shown instead of the dot.
 */
@Serializable
data class Label(
    val name: String,
    val accent: Accent = Accent.None,
    val emoji: String = "",
    /** Its tasks stay out of the pinned notification (daily vitamins and the like). */
    val hideInNotification: Boolean = false,
) {
    val key: String get() = name.lowercase()
}

/** A note in the trash, with when it was deleted (purged after 30 days). */
@Serializable
data class TrashedNote(val note: Note, val deletedAt: Long)

@Serializable
data class TrashedTask(val task: TaskItem, val deletedAt: Long)

/** "1 task left", "3 tasks left": the count shown in the app, widgets and notification. */
fun Resources.tasksLeft(count: Int): String = getQuantityString(R.plurals.tasks_left, count, count)

fun Resources.itemsToBuy(count: Int): String = getQuantityString(R.plurals.items_to_buy, count, count)

fun Resources.notesCount(count: Int): String = getQuantityString(R.plurals.notes_count, count, count)

object LocalDateTimeSerializer : KSerializer<LocalDateTime> {
    override val descriptor = PrimitiveSerialDescriptor("LocalDateTime", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalDateTime) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): LocalDateTime = LocalDateTime.parse(decoder.decodeString())
}

// region Settings

@Serializable
enum class ThemeMode(@StringRes val label: Int) { System(R.string.theme_system), Light(R.string.theme_light), Dark(R.string.theme_dark) }

@Serializable
enum class NoteSort(@StringRes val label: Int) { Updated(R.string.sort_updated), Created(R.string.sort_created), Title(R.string.sort_title) }

/** Where the app palette comes from. */
@Serializable
enum class ColorSource(@StringRes val label: Int) {
    /** Exactly like the system (Material You). */
    System(R.string.colors_wallpaper),
    /** The wallpaper's color with a palette style. */
    WallpaperStyled(R.string.colors_styled),
    /** A color picked in the app, with a palette style. */
    Custom(R.string.colors_custom),
    /** The standard Material palette. */
    Baseline(R.string.colors_material),
}

/** Palette styles from Material Color Utilities (the same ones Android uses). */
@Serializable
enum class PaletteChoice(@StringRes val label: Int) {
    TonalSpot(R.string.palette_tonal_spot), Vibrant(R.string.palette_vibrant), Expressive(R.string.palette_expressive), Neutral(R.string.palette_neutral),
    Monochrome(R.string.palette_monochrome), Fidelity(R.string.palette_fidelity), Content(R.string.palette_content), Rainbow(R.string.palette_rainbow), FruitSalad(R.string.palette_fruit_salad),
}

@Serializable
enum class ContrastChoice(@StringRes val label: Int, val level: Double) { Standard(R.string.contrast_standard, 0.0), Medium(R.string.contrast_medium, 0.5), High(R.string.contrast_high, 1.0) }

/** When the "What's new" sheet opens by itself. */
@Serializable
/* A stored value that no longer exists (the old "Every launch") falls back to the default. */
enum class WhatsNewMode(@StringRes val label: Int) { AfterUpdate(R.string.whats_new_after_updates), Never(R.string.whats_new_never) }

@Serializable
data class AppSettings(
    // Appearance
    val themeMode: ThemeMode = ThemeMode.System,
    val colorSource: ColorSource = ColorSource.System,
    val paletteStyle: PaletteChoice = PaletteChoice.TonalSpot,
    val contrast: ContrastChoice = ContrastChoice.Standard,
    val seed: Accent = Accent.Purple,
    val pureBlack: Boolean = false,
    // Modules: tabs, widgets and settings shown. At least one stays on; the data of a
    // module turned off is kept, everything comes back when it is turned on again.
    val notesOn: Boolean = true,
    val tasksOn: Boolean = true,
    val groceriesOn: Boolean = true,
    // General
    val startTab: Int = 0,
    val hideNavOnScroll: Boolean = true,
    val haptics: Boolean = true,
    /** Quiet UI sounds (task done, item checked, shredder), at the phone's volume. Silent in vibrate / silent mode. */
    val sounds: Boolean = true,
    // Notes
    val noteColumns: Int = 2,
    val noteSort: NoteSort = NoteSort.Updated,
    val notePreviewLines: Int = 9,
    val defaultNoteAccent: Accent = Accent.None,
    val noteToolbar: Boolean = true,
    /** The note editor's actions (favorite, formatting, lock, place, color) shown, else folded behind an arrow. */
    val noteActions: Boolean = false,
    // Tasks
    /** Tasks without a label under the label groups (true) or above them. */
    val unlabeledTasksLast: Boolean = true,
    val defaultTaskAccent: Accent = Accent.None,
    /** Ongoing notification listing the tasks to do. */
    val persistentNotification: Boolean = false,
    /** Tasks without a label in that notification (labels have their own say, see [Label]). */
    val unlabeledInNotification: Boolean = true,
    /** Reminders set as alarm clocks: never held back by the system, but an alarm icon shows. */
    val preciseReminders: Boolean = false,
    // Groceries
    val keepScreenOnInGroceries: Boolean = false,
    /** An item put in the cart goes in the cart in every store that has it. */
    val cartEverywhere: Boolean = false,
    // Data
    /** Folder (SAF tree URI) for the daily automatic backup, null = off. */
    val autoBackupFolder: String? = null,
    val lastBackupAt: Long? = null,
    /** Days a deleted note or task stays in the trash. */
    val trashDays: Int = 30,
    val whatsNew: WhatsNewMode = WhatsNewMode.AfterUpdate,
    // Internal
    val onboarded: Boolean = false,
    /** One-time hints already seen ("labels", "stores"): they don't show again. */
    val seenHints: Set<String> = emptySet(),
    /** Last version whose "What's new" was seen (for "After updates"). */
    val lastSeenVersion: String? = null,
    /** The tour's step while it runs, so it picks up there if the app was closed meanwhile. */
    val tourStep: Int? = null,
    /** The sample task the tour made for its swipe, removed when the tour ends. */
    val tourDemo: Long? = null,
    /** Ask GitHub at each launch whether a newer version is out. */
    val checkUpdates: Boolean = false,
    /** "A newer version may be out" waits until then ("Later"). */
    val updateReminderAt: Long? = null,
)
// endregion

/** The settings without the app's own bookkeeping: what reminders, notifications and widgets show. */
fun AppSettings.shownPart(): AppSettings = copy(seenHints = emptySet(), lastSeenVersion = null, lastBackupAt = null, tourStep = null, tourDemo = null, checkUpdates = false, updateReminderAt = null)

/** Whether the module of a tab is on (0 Notes, 1 Tasks, 2 Groceries). */
fun AppSettings.moduleOn(tab: Int): Boolean = when (tab) {
    0 -> notesOn
    1 -> tasksOn
    else -> groceriesOn
}

val AppSettings.modulesOn: Int get() = listOf(notesOn, tasksOn, groceriesOn).count { it }
