package app.untitlednotes.data

import app.untitlednotes.ui.theme.Accent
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

    @Test fun `blank note detection`() {
        assertTrue(Note(1, " ", "\n").isBlank)
        assertEquals(false, Note(1, "", "x").isBlank)
    }
}
