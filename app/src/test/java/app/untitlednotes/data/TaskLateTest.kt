package app.untitlednotes.data

import io.github.untitledapps.kit.whatsnew.*

import io.github.untitledapps.kit.theme.*

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class TaskLateTest {
    private val now = LocalDateTime.of(2026, 12, 7, 20, 30)
    private fun task(reminder: LocalDateTime?, done: Boolean = false) = TaskItem(id = 1, text = "t", reminder = reminder, done = done)

    @Test fun `a task to do whose reminder has passed is late`() {
        assertTrue(task(now.minusMinutes(1)).isLate(now))
    }

    @Test fun `not late before its time, without a reminder, or once done`() {
        assertFalse(task(now.plusMinutes(1)).isLate(now))
        assertFalse(task(now).isLate(now))
        assertFalse(task(null).isLate(now))
        assertFalse(task(now.minusDays(1), done = true).isLate(now))
    }
}
