package app.untitlednotes.data

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

@Serializable
enum class RepeatUnit { Day, Week, Month, Year }

/**
 * How a task with a reminder comes back: every [every] days, weeks, months or years. Checking it
 * off moves its reminder to the next date instead of completing it.
 *
 * The dates are counted from [anchor] (the reminder as the user set it), not from the last one:
 * a snoozed reminder doesn't shift the next ones, and a task due on the 31st falls on the last
 * day of shorter months and comes back to the 31st after.
 */
@Serializable
data class Repeat(
    val unit: RepeatUnit,
    val every: Int = 1,
    /** Weekly only: the days it falls on (1 = Monday … 7 = Sunday); empty = the anchor's day. */
    val days: Set<Int> = emptySet(),
    @Serializable(with = LocalDateTimeSerializer::class)
    val anchor: LocalDateTime,
    /**
     * Counted from when the task is checked off ("water the plants 3 days after"), not from the
     * planned date. Weekdays don't apply.
     */
    val fromDone: Boolean = false,
) {
    private val step: Long get() = every.coerceIn(1, 999).toLong()

    /** The first date strictly after [after]. */
    fun nextAfter(after: LocalDateTime): LocalDateTime {
        if (unit == RepeatUnit.Week && days.isNotEmpty()) return nextWeekday(after)
        // Skip ahead close to [after], then step: a few loops at most.
        val elapsed = when (unit) {
            RepeatUnit.Day -> ChronoUnit.DAYS.between(anchor, after)
            RepeatUnit.Week -> ChronoUnit.WEEKS.between(anchor, after)
            RepeatUnit.Month -> ChronoUnit.MONTHS.between(anchor, after)
            RepeatUnit.Year -> ChronoUnit.YEARS.between(anchor, after)
        }
        var k = maxOf(0L, elapsed / step - 1)
        while (true) {
            val at = occurrence(k)
            if (at.isAfter(after)) return at
            k++
        }
    }

    /** One step after the anchor. */
    internal fun occurrenceAfterStart(): LocalDateTime = occurrence(1)

    private fun occurrence(k: Long): LocalDateTime = when (unit) {
        RepeatUnit.Day -> anchor.plusDays(k * step)
        RepeatUnit.Week -> anchor.plusWeeks(k * step)
        RepeatUnit.Month -> anchor.plusMonths(k * step)
        RepeatUnit.Year -> anchor.plusYears(k * step)
    }

    /** Weekly on some days: the chosen days of every [every]th week, counted from the anchor's week. */
    private fun nextWeekday(after: LocalDateTime): LocalDateTime {
        val time = anchor.toLocalTime()
        val anchorWeek = anchor.toLocalDate().with(DayOfWeek.MONDAY)
        var day = maxOf(after.toLocalDate(), anchor.toLocalDate())
        // A whole cycle of weeks, plus the rest of the current one.
        repeat((7 * step + 7).toInt()) {
            val at = day.atTime(time)
            val weeks = ChronoUnit.WEEKS.between(anchorWeek, day.with(DayOfWeek.MONDAY))
            if (at.isAfter(after) && !at.isBefore(anchor) && day.dayOfWeek.value in days && weeks % step == 0L) return at
            day = day.plusDays(1)
        }
        return anchor.plusWeeks(step) // only with no valid day, which the editor never saves
    }
}

/** The task with a new reminder; a repeat follows it (counted from there), or goes with it. */
fun TaskItem.withReminder(at: LocalDateTime?): TaskItem =
    copy(reminder = at, repeat = if (at == null) null else repeat?.copy(anchor = at))

/**
 * A repeating task checked off: the same task, due on its next date. The next date comes after
 * the current one, and after now: missed dates are skipped, not piled up.
 */
fun TaskItem.advanced(now: LocalDateTime = LocalDateTime.now()): TaskItem? {
    val r = repeat ?: return null
    val at = reminder ?: return null
    if (r.fromDone) {
        // From today, at the usual time; the new date is where the next one counts from.
        val next = r.copy(anchor = now.toLocalDate().atTime(r.anchor.toLocalTime()), days = emptySet()).occurrenceAfterStart()
        return copy(reminder = next, repeat = r.copy(anchor = next), steps = steps.map { it.copy(done = false) })
    }
    // Each time it comes back, its steps are to do again.
    return copy(reminder = r.nextAfter(maxOf(at, now)), steps = steps.map { it.copy(done = false) })
}
