package app.untitlednotes.data

import io.github.untitledapps.kit.whatsnew.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.theme.Accent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

/** The export file and the database rows share this JSON: it must survive changes. */
class BackupTest {
    private val sample = Backup(
        settings = AppSettings(themeMode = ThemeMode.Dark, sounds = false, seed = Accent(120f, 0.8f)),
        notes = listOf(Note(1, "Title", "- [ ] body", Accent.Blue, favorite = true, createdAt = 10, updatedAt = 20)),
        tasks = listOf(TaskItem(2, "Task", "note", Accent.Red, reminder = LocalDateTime.of(2026, 12, 24, 18, 30), order = 3)),
        stores = listOf(Store(3, "Shop", Accent.Green, aislesEnabled = true, aisles = listOf(Aisle(4, "Bakery", Accent.Orange)))),
        groceries = listOf(GroceryItem(5, 3, "Bread", "×2", 4, checked = true)),
        trashedNotes = listOf(TrashedNote(Note(6, "Old", ""), deletedAt = 99)),
        trashedTasks = listOf(TrashedTask(TaskItem(7, "Gone"), deletedAt = 98)),
    )

    @Test fun `backup round trip keeps everything`() {
        val json = AppJson.encodeToString(Backup.serializer(), sample)
        val back = AppJson.decodeFromString(Backup.serializer(), json)
        assertEquals(sample, back)
    }

    @Test fun `old backups without newer fields still load`() {
        // A 0.2-era file: no trash, no backup folder, an unknown extra field and a removed one.
        val json = """
            {"version":1,"exportedAt":1,"settings":{"themeMode":"Light","someFutureOption":true,"confirmDelete":true},
             "notes":[{"id":1,"title":"A","body":"b"}],"tasks":[{"id":2,"text":"T"}],
             "stores":[],"groceries":[]}
        """.trimIndent()
        val b = AppJson.decodeFromString(Backup.serializer(), json)
        assertEquals(ThemeMode.Light, b.settings.themeMode)
        assertEquals(AppSettings().sounds, b.settings.sounds)
        assertTrue(b.trashedNotes.isEmpty() && b.trashedTasks.isEmpty())
        assertEquals("A", b.notes.single().title)
    }

    @Test fun `a damaged backup is cleaned before import`() {
        val bad = sample.copy(
            settings = AppSettings(seed = Accent(Float.NaN), noteColumns = 40, notePreviewLines = -1, startTab = 9, trashDays = -5),
            notes = listOf(Note(1, "A", "", Accent(9999f, 7f)), Note(1, "Duplicate", "")),
            trashedNotes = listOf(TrashedNote(Note(1, "Same id as a note", ""), deletedAt = 1)),
            stores = listOf(Store(3, "Shop", aisles = listOf(Aisle(4, "Bakery"), Aisle(4, "Twin")))),
            groceries = listOf(GroceryItem(5, 3, "Bread", aisleId = 77), GroceryItem(6, 999, "Orphan")),
        )
        val b = bad.sanitized()
        assertEquals(listOf("A"), b.notes.map { it.title })
        assertTrue(b.trashedNotes.isEmpty())
        assertEquals(279f, b.notes.single().accent.hue, 0.01f)
        assertEquals(1f, b.notes.single().accent.vivid, 0f)
        assertEquals(Accent.Purple, b.settings.seed)
        assertEquals(listOf(2, 9, 0, 30), with(b.settings) { listOf(noteColumns, notePreviewLines, startTab, trashDays) })
        assertEquals(1, b.stores.single().aisles.size)
        assertEquals(listOf(5L), b.groceries.map { it.id })
        assertEquals(null, b.groceries.single().aisleId)
    }

    @Test fun `blank note detection`() {
        assertTrue(Note(1, " ", "\n").isBlank)
        assertEquals(false, Note(1, "", "x").isBlank)
    }

    @Test fun `steps and places from a damaged backup are cleaned too`() {
        val far = PlaceReminder("Nowhere", 123.0, 500.0)
        val bad = sample.copy(
            tasks = listOf(TaskItem(2, "Task", steps = listOf(Step(1, "a"), Step(1, "twin")), place = PlaceReminder("Home", 48.8, 2.3, radius = 1))),
            notes = listOf(Note(1, "A", "", place = far)),
            stores = listOf(Store(3, "Shop", place = far)),
        )
        val b = bad.sanitized()
        assertEquals(listOf("a"), b.tasks.single().steps.map { it.text })
        assertEquals(PlaceReminder.MIN_RADIUS, b.tasks.single().place!!.radius)
        assertEquals(null, b.notes.single().place)
        assertEquals(null, b.stores.single().place)
    }
}
