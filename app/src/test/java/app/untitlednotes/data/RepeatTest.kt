package app.untitlednotes.data

import io.github.untitledapps.kit.whatsnew.*

import io.github.untitledapps.kit.theme.*

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class RepeatTest {
    private fun at(y: Int, m: Int, d: Int, h: Int = 9) = LocalDateTime.of(y, m, d, h, 0)

    @Test fun `daily comes back the next day at the same time`() {
        val r = Repeat(RepeatUnit.Day, anchor = at(2026, 12, 1))
        assertEquals(at(2026, 12, 2), r.nextAfter(at(2026, 12, 1)))
        assertEquals(at(2026, 12, 4), r.nextAfter(at(2026, 12, 3, 10)))
    }

    @Test fun `every 3 days counts from the anchor`() {
        val r = Repeat(RepeatUnit.Day, every = 3, anchor = at(2026, 12, 1))
        assertEquals(at(2026, 12, 4), r.nextAfter(at(2026, 12, 1)))
        assertEquals(at(2026, 12, 10), r.nextAfter(at(2026, 12, 8)))
    }

    @Test fun `monthly on the 31st falls on short months without drifting`() {
        val r = Repeat(RepeatUnit.Month, anchor = at(2027, 1, 31))
        val feb = r.nextAfter(at(2027, 1, 31))
        assertEquals(at(2027, 2, 28), feb)
        assertEquals(at(2027, 3, 31), r.nextAfter(feb))
    }

    @Test fun `yearly on the 29th of February`() {
        val r = Repeat(RepeatUnit.Year, anchor = at(2028, 2, 29))
        assertEquals(at(2029, 2, 28), r.nextAfter(at(2028, 2, 29)))
        assertEquals(at(2032, 2, 29), r.nextAfter(at(2031, 3, 1)))
    }

    @Test fun `weekly on chosen days`() {
        // 2026-12-07 is a Monday.
        val r = Repeat(RepeatUnit.Week, days = setOf(1, 3, 5), anchor = at(2026, 12, 7))
        assertEquals(at(2026, 12, 9), r.nextAfter(at(2026, 12, 7)))
        assertEquals(at(2026, 12, 11), r.nextAfter(at(2026, 12, 9)))
        assertEquals(at(2026, 12, 14), r.nextAfter(at(2026, 12, 11)))
    }

    @Test fun `every other week skips the weeks in between`() {
        val r = Repeat(RepeatUnit.Week, every = 2, days = setOf(2, 4), anchor = at(2026, 12, 8))
        assertEquals(at(2026, 12, 10), r.nextAfter(at(2026, 12, 8)))
        assertEquals(at(2026, 12, 22), r.nextAfter(at(2026, 12, 10)))
    }

    @Test fun `weekly without days uses the anchor's day`() {
        val r = Repeat(RepeatUnit.Week, anchor = at(2026, 12, 8))
        assertEquals(at(2026, 12, 15), r.nextAfter(at(2026, 12, 8)))
    }

    @Test fun `checking off moves the reminder and keeps the task open`() {
        val t = TaskItem(1, "Water the plants", reminder = at(2026, 12, 1))
            .copy(repeat = Repeat(RepeatUnit.Day, every = 2, anchor = at(2026, 12, 1)))
        val next = t.advanced(now = at(2026, 12, 1, 8))!!
        assertFalse(next.done)
        assertEquals(at(2026, 12, 3), next.reminder)
    }

    @Test fun `missed dates are skipped`() {
        val t = TaskItem(1, "Bins", reminder = at(2026, 11, 2))
            .copy(repeat = Repeat(RepeatUnit.Week, anchor = at(2026, 11, 2)))
        assertEquals(at(2026, 12, 7), t.advanced(now = at(2026, 12, 6))!!.reminder)
    }

    @Test fun `a snoozed occurrence doesn't shift the next ones`() {
        val t = TaskItem(1, "Pills", reminder = at(2026, 12, 1, 11)) // snoozed from 9:00
            .copy(repeat = Repeat(RepeatUnit.Day, anchor = at(2026, 12, 1)))
        assertEquals(at(2026, 12, 2), t.advanced(now = at(2026, 12, 1, 11))!!.reminder)
    }

    @Test fun `a task without repeat isn't advanced`() {
        assertNull(TaskItem(1, "Once", reminder = at(2026, 12, 1)).advanced())
    }

    @Test fun `a new reminder moves the anchor, removing it drops the repeat`() {
        val t = TaskItem(1, "Run", reminder = at(2026, 12, 1))
            .copy(repeat = Repeat(RepeatUnit.Week, anchor = at(2026, 12, 1)))
        assertEquals(at(2026, 12, 3), t.withReminder(at(2026, 12, 3)).repeat!!.anchor)
        assertNull(t.withReminder(null).repeat)
    }

    @Test fun `repeat survives a backup round trip`() {
        val t = TaskItem(1, "Run", reminder = at(2026, 12, 1))
            .copy(repeat = Repeat(RepeatUnit.Week, every = 2, days = setOf(1, 4), anchor = at(2026, 12, 1)))
        val json = AppJson.encodeToString(TaskItem.serializer(), t)
        assertEquals(t, AppJson.decodeFromString(TaskItem.serializer(), json))
    }

    @Test fun `after it's done counts from the day it's checked off`() {
        val t = TaskItem(1, "Water the plants", reminder = at(2026, 12, 7))
            .copy(repeat = Repeat(RepeatUnit.Day, every = 3, anchor = at(2026, 12, 7), fromDone = true))
        // Done two days late, on Wednesday evening: next is Saturday at the usual 9:00.
        val next = t.advanced(now = at(2026, 12, 9, 21))!!
        assertEquals(at(2026, 12, 12), next.reminder)
        assertEquals(at(2026, 12, 12), next.repeat!!.anchor)
        // Done early, the next day: counted from then too.
        assertEquals(at(2026, 12, 13), next.advanced(now = at(2026, 12, 10, 8))!!.reminder)
    }

    @Test fun `after it's done, monthly`() {
        val t = TaskItem(1, "Descale", reminder = at(2027, 1, 31))
            .copy(repeat = Repeat(RepeatUnit.Month, anchor = at(2027, 1, 31), fromDone = true))
        assertEquals(at(2027, 3, 5), t.advanced(now = at(2027, 2, 5, 12))!!.reminder)
    }

    @Test fun `old saved repeats are on schedule`() {
        val json = """{"unit":"Day","anchor":"2026-12-01T09:00"}"""
        assertFalse(AppJson.decodeFromString(Repeat.serializer(), json).fromDone)
    }
}
