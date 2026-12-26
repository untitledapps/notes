package app.untitlednotes.system

import app.untitlednotes.data.AppSettings
import io.github.untitledapps.kit.updates.UpdateChoices
import org.junit.Assert.assertEquals
import org.junit.Test

class UpdateChoicesTest {
    /** Settings saved before the kit had the updates: the answer already given still counts. */
    @Test fun earlierAnswersAreKept() {
        val saved = AppSettings(checkUpdates = true, seenHints = setOf("updates", "other"), updateReminderAt = 42)
        assertEquals(UpdateChoices(checking = true, asked = true, remindAt = 42), saved.updateChoices)
        assertEquals(saved, saved.with(saved.updateChoices))
        assertEquals(UpdateChoices(checking = false, asked = false), AppSettings().updateChoices)
    }

    @Test fun anAnswerIsSaved() {
        val s = AppSettings().with(UpdateChoices(checking = true, asked = true, remindAt = 7))
        assertEquals(UpdateChoices(checking = true, asked = true, remindAt = 7), s.updateChoices)
    }
}
