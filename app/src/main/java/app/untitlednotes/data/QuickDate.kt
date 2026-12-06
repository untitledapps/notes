package app.untitlednotes.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/**
 * A date typed in a quick task, in French or English: "Call Paul tomorrow 6pm",
 * "Appeler Paul demain 18h". Finds it, takes it out of the text, and says when.
 * Pure (now is given), so it can be tested.
 */
object QuickDate {
    data class Parsed(
        /** The text without the date words. */
        val text: String,
        /** When to remind; null when the text holds no date. */
        val at: LocalDateTime?,
    )

    /** [dayFirst]: 12/03 is the 12th of March (French, most of the world), not the 3rd of December. */
    fun parse(input: String, now: LocalDateTime, dayFirst: Boolean = true): Parsed {
        var text = input
        val today = now.toLocalDate()

        var day: LocalDate? = null
        var period: LocalTime? = null
        var time: LocalTime? = null

        // "in 2 hours", "dans 3 jours": minutes and hours are a moment of their own;
        // days and weeks are a day, which a time can follow ("in 6 days at 4:30pm").
        RELATIVE.find(text)?.let { m ->
            val n = amount(m.groupValues[1]) ?: return@let
            val unit = m.groupValues[2].lowercase()
            val rest = text.removeRange(m.range)
            when {
                unit.startsWith("min") || unit == "m" -> return found(input, rest, now.plusMinutes(n).withSecond(0).withNano(0))
                unit.startsWith("h") -> return found(input, rest, now.plusHours(n).withSecond(0).withNano(0))
                unit.startsWith("j") || unit.startsWith("d") -> day = today.plusDays(n)
                unit.startsWith("s") || unit.startsWith("w") -> day = today.plusWeeks(n)
                else -> return@let
            }
            text = rest
        }

        if (day == null) DAY_WORD.find(text)?.let { m ->
            val w = fold(m.groupValues[1])
            day = when {
                w.startsWith("apres") || w.startsWith("day after") -> today.plusDays(2)
                w.startsWith("demain") || w.startsWith("tomorrow") -> today.plusDays(1)
                else -> today
            }
            if (w == "ce soir" || w == "tonight" || w == "this evening") period = EVENING
            periodOf(m.groupValues[2])?.let { period = it }
            text = text.removeRange(m.range)
        } ?: WEEKDAY.find(text)?.let { m ->
            val dow = WEEKDAYS.getValue(fold(m.groupValues[1]))
            day = today.with(TemporalAdjusters.next(dow))
            periodOf(m.groupValues[2])?.let { period = it }
            text = text.removeRange(m.range)
        } ?: NUMERIC_DATE.find(text)?.let { m ->
            val a = m.groupValues[1].toInt()
            val b = m.groupValues[2].toInt()
            val (d, mo) = if (dayFirst) a to b else b to a
            val year = m.groupValues[3].takeIf { it.isNotEmpty() }?.toInt()?.let { if (it < 100) 2000 + it else it }
            day = dateOf(today, d, mo, year) ?: return@let
            text = text.removeRange(m.range)
        } ?: NAMED_DATE.find(text)?.let { m ->
            val d = (m.groupValues[1].ifEmpty { m.groupValues[4] }).toInt()
            val mo = MONTHS.getValue(fold(m.groupValues[2].ifEmpty { m.groupValues[3] }))
            day = dateOf(today, d, mo, null) ?: return@let
            text = text.removeRange(m.range)
        } ?: DAY_OF_MONTH.find(text)?.let { m ->
            val d = m.groupValues[1].toInt()
            var date = (1..12).asSequence()
                .mapNotNull { k -> runCatching { today.plusMonths(k - 1L).withDayOfMonth(d) }.getOrNull() }
                .firstOrNull { !it.isBefore(today) } ?: return@let
            if (date == today) date = date.plusMonths(1)
            day = date
            text = text.removeRange(m.range)
        }

        TIME.find(text)?.let { m ->
            var h = m.groupValues[1].toInt()
            val min = m.groupValues[2].ifEmpty { m.groupValues[3] }.ifEmpty { "0" }.toInt()
            val ampm = m.groupValues[4].lowercase()
            if (ampm == "pm" && h < 12) h += 12
            if (ampm == "am" && h == 12) h = 0
            if (h > 23 || min > 59) return@let
            time = LocalTime.of(h, min)
            text = text.removeRange(m.range)
        } ?: NOON.find(text)?.let { m ->
            time = LocalTime.NOON
            text = text.removeRange(m.range)
        }

        val d = day
        val t = time ?: period
        val at = when {
            d != null -> d.atTime(t ?: if (d == today) EVENING else DEFAULT_TIME)
            t != null -> today.atTime(t).let { if (it.isAfter(now)) it else it.plusDays(1) }
            else -> return Parsed(input, null)
        }
        if (!at.isAfter(now)) return Parsed(input, null) // "today 8am" at 10: nothing to remind
        return found(input, text, at)
    }

    /** A date alone ("Tomorrow") is not a task: kept as typed, with no reminder. */
    private fun found(input: String, rest: String, at: LocalDateTime): Parsed =
        clean(rest).let { if (it.isBlank()) Parsed(input, null) else Parsed(it, at) }

    private fun dateOf(today: LocalDate, d: Int, m: Int, year: Int?): LocalDate? {
        if (m !in 1..12 || d !in 1..31) return null
        val date = runCatching { LocalDate.of(year ?: today.year, m, d) }.getOrNull() ?: return null
        return if (year == null && date.isBefore(today)) date.plusYears(1) else date
    }

    private fun amount(s: String): Long? = s.toLongOrNull() ?: when (fold(s)) {
        "un", "une", "a", "an" -> 1
        else -> null
    }

    private fun periodOf(word: String): LocalTime? = when (fold(word)) {
        "matin", "morning" -> MORNING
        "midi", "noon" -> LocalTime.NOON
        "aprem", "apres-midi", "apres midi", "afternoon" -> AFTERNOON
        "soir", "evening", "night", "tonight" -> EVENING
        else -> null
    }

    /** Lowercase, no accents, straight apostrophes: "Après-demain" → "apres-demain". */
    private fun fold(s: String): String = java.text.Normalizer.normalize(s.lowercase().replace('’', '\''), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "")

    /** The text once the date words are out: no doubled spaces, no dangling "à" or comma. */
    private fun clean(s: String): String {
        var t = s.replace(Regex("\\s{2,}"), " ").trim()
        repeat(3) {
            t = t.replace(Regex("(?i)(?:^|\\s)(?:à|a|at|le|on|pour|for|by|avant|before)$"), "").trim()
            t = t.trimEnd(',', ';', ':', '-', '–', '—', '·').trim()
        }
        return t
    }

    private val MORNING = LocalTime.of(9, 0)
    private val AFTERNOON = LocalTime.of(14, 0)
    private val EVENING = LocalTime.of(19, 0)
    private val DEFAULT_TIME = MORNING

    private val WEEKDAYS = mapOf(
        "lundi" to DayOfWeek.MONDAY, "mardi" to DayOfWeek.TUESDAY, "mercredi" to DayOfWeek.WEDNESDAY,
        "jeudi" to DayOfWeek.THURSDAY, "vendredi" to DayOfWeek.FRIDAY, "samedi" to DayOfWeek.SATURDAY,
        "dimanche" to DayOfWeek.SUNDAY,
        "monday" to DayOfWeek.MONDAY, "tuesday" to DayOfWeek.TUESDAY, "wednesday" to DayOfWeek.WEDNESDAY,
        "thursday" to DayOfWeek.THURSDAY, "friday" to DayOfWeek.FRIDAY, "saturday" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY,
    )

    private val MONTHS = mapOf(
        "janvier" to 1, "fevrier" to 2, "mars" to 3, "avril" to 4, "mai" to 5, "juin" to 6, "juillet" to 7,
        "aout" to 8, "septembre" to 9, "octobre" to 10, "novembre" to 11, "decembre" to 12,
        "january" to 1, "february" to 2, "march" to 3, "april" to 4, "may" to 5, "june" to 6, "july" to 7,
        "august" to 8, "september" to 9, "october" to 10, "november" to 11, "december" to 12,
    )

    private val OPTS = setOf(RegexOption.IGNORE_CASE)
    private const val B = """(?<![\p{L}\p{N}])""" // word start
    private const val E = """(?![\p{L}\p{N}])""" // word end
    private const val PERIOD = """(?:\s+(matin|midi|soir|aprem|apr[eè]s[- ]midi|morning|afternoon|evening|night))?"""

    private val RELATIVE = Regex(
        """$B(?:dans|in)\s+(\d{1,3}|une?|an?)\s*(minutes?|mins?|m|heures?|hours?|hrs?|h|jours?|days?|j|d|semaines?|weeks?|sem|w)$E""",
        OPTS,
    )
    private val DAY_WORD = Regex(
        """$B(apr[eè]s[- ]demain|day after tomorrow|aujourd['’]hui|today|tonight|this evening|ce soir|demain|tomorrow)$PERIOD$E""",
        OPTS,
    )
    private val WEEKDAY = Regex(
        """$B(?:(?:next|this|on|ce|le)\s+)?(lundi|mardi|mercredi|jeudi|vendredi|samedi|dimanche|monday|tuesday|wednesday|thursday|friday|saturday|sunday)(?:\s+(?:prochain|next))?$PERIOD$E""",
        OPTS,
    )
    private val NUMERIC_DATE = Regex("""$B(?:(?:le|on)\s+)?(\d{1,2})/(\d{1,2})(?:/(\d{2}|\d{4}))?(?![\p{L}\p{N}/])""", OPTS)
    private const val MONTH_NAMES =
        "janvier|f[eé]vrier|mars|avril|mai|juin|juillet|ao[uû]t|septembre|octobre|novembre|d[eé]cembre|" +
            "january|february|march|april|may|june|july|august|september|october|november|december"
    private val NAMED_DATE = Regex(
        """$B(?:(?:le|on(?:\s+the)?)\s+)?(?:(\d{1,2})(?:er|st|nd|rd|th)?\s+($MONTH_NAMES)|($MONTH_NAMES)\s+(\d{1,2})(?:st|nd|rd|th)?)$E""",
        OPTS,
    )
    private val DAY_OF_MONTH = Regex("""$B(?:le|on the)\s+(\d{1,2})(?:er|st|nd|rd|th)?$E""", OPTS)
    /** "18h", "18h30", "18:30", "à 9h", "6pm", "6:30 pm", "at 6 pm"; a bare number is not a time. */
    private val TIME = Regex(
        """$B(?:(?:à|a|at|vers|around)\s+)?(\d{1,2})(?:h(\d{2})?|:(\d{2})|(?=\s*[ap]m))\s*(am|pm)?$E""",
        OPTS,
    )
    private val NOON = Regex("""$B(?:(?:à|a|at)\s+)?(midi|noon)$E""", OPTS)
}
