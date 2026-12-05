package app.untitlednotes.data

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
)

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
data class Label(val name: String, val accent: Accent = Accent.None, val emoji: String = "") {
    val key: String get() = name.lowercase()
}

/** A note in the trash, with when it was deleted (purged after 30 days). */
@Serializable
data class TrashedNote(val note: Note, val deletedAt: Long)

@Serializable
data class TrashedTask(val task: TaskItem, val deletedAt: Long)

/** "1 task left", "3 tasks left": the count shown in the app, widgets and notification. */
fun tasksLeft(count: Int): String = if (count == 1) "1 Task left" else "$count Tasks left"

fun itemsToBuy(count: Int): String = if (count == 1) "1 Item to buy" else "$count Items to buy"

fun notesCount(count: Int): String = if (count == 1) "1 Note" else "$count Notes"

object LocalDateTimeSerializer : KSerializer<LocalDateTime> {
    override val descriptor = PrimitiveSerialDescriptor("LocalDateTime", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalDateTime) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): LocalDateTime = LocalDateTime.parse(decoder.decodeString())
}

// region Settings

@Serializable
enum class ThemeMode(val label: String) { System("System"), Light("Light"), Dark("Dark") }

@Serializable
enum class NoteSort(val label: String) { Updated("Last edited"), Created("Created"), Title("Title") }

/** Where the app palette comes from. */
@Serializable
enum class ColorSource(val label: String) {
    /** Exactly like the system (Material You). */
    System("Wallpaper"),
    /** The wallpaper's color with a palette style. */
    WallpaperStyled("Styled"),
    /** A color picked in the app, with a palette style. */
    Custom("Custom"),
    /** The standard Material palette. */
    Baseline("Material"),
}

/** Palette styles from Material Color Utilities (the same ones Android uses). */
@Serializable
enum class PaletteChoice(val label: String) {
    TonalSpot("Tonal spot"), Vibrant("Vibrant"), Expressive("Expressive"), Neutral("Neutral"),
    Monochrome("Monochrome"), Fidelity("Fidelity"), Content("Content"), Rainbow("Rainbow"), FruitSalad("Fruit salad"),
}

@Serializable
enum class ContrastChoice(val label: String, val level: Double) { Standard("Standard", 0.0), Medium("Medium", 0.5), High("High", 1.0) }

/** When the "What's new" sheet opens by itself. */
@Serializable
/* A stored value that no longer exists (the old "Every launch") falls back to the default. */
enum class WhatsNewMode(val label: String) { AfterUpdate("After updates"), Never("Never") }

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
    // Tasks
    val newTasksOnTop: Boolean = true,
    val defaultTaskAccent: Accent = Accent.None,
    /** Ongoing notification listing the tasks to do. */
    val persistentNotification: Boolean = false,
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
)
// endregion

/** Whether the module of a tab is on (0 Notes, 1 Tasks, 2 Groceries). */
fun AppSettings.moduleOn(tab: Int): Boolean = when (tab) {
    0 -> notesOn
    1 -> tasksOn
    else -> groceriesOn
}

val AppSettings.modulesOn: Int get() = listOf(notesOn, tasksOn, groceriesOn).count { it }
