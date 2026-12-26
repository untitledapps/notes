package app.untitlednotes.data

import io.github.untitledapps.kit.whatsnew.*

import io.github.untitledapps.kit.theme.*

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class QuickDateTest {
    // Sunday 6 December 2026, 15:20.
    private val now = LocalDateTime.of(2026, 12, 6, 15, 20)
    private fun at(m: Int, d: Int, h: Int, min: Int = 0, y: Int = 2026) = LocalDateTime.of(y, m, d, h, min)
    private fun check(input: String, text: String, at: LocalDateTime?, dayFirst: Boolean = true) {
        val p = QuickDate.parse(input, now, dayFirst)
        assertEquals(input, text, p.text)
        assertEquals(input, at, p.at)
    }

    @Test fun `french days and times`() {
        check("Appeler Paul demain 18h", "Appeler Paul", at(12, 7, 18))
        check("Appeler Paul demain à 18h30", "Appeler Paul", at(12, 7, 18, 30))
        check("Dentiste après-demain 9h", "Dentiste", at(12, 8, 9))
        check("Sortir les poubelles ce soir", "Sortir les poubelles", at(12, 6, 19))
        check("Courses demain matin", "Courses", at(12, 7, 9))
        check("Banque lundi", "Banque", at(12, 7, 9))
        check("Banque lundi prochain à 14h", "Banque", at(12, 7, 14))
        check("Réunion mardi aprem", "Réunion", at(12, 8, 14))
        check("Gâteau dimanche", "Gâteau", at(12, 13, 9)) // today is Sunday: next week's
        check("Pharmacie à midi", "Pharmacie", at(12, 7, 12)) // noon is past: tomorrow
        check("Rappeler aujourd'hui à 17h", "Rappeler", at(12, 6, 17))
    }

    @Test fun `english days and times`() {
        check("Call Paul tomorrow 6pm", "Call Paul", at(12, 7, 18))
        check("Call Paul tomorrow at 6:30 pm", "Call Paul", at(12, 7, 18, 30))
        check("Gym on friday morning", "Gym", at(12, 11, 9))
        check("Bins tonight", "Bins", at(12, 6, 19))
        check("Dentist day after tomorrow at 9am", "Dentist", at(12, 8, 9))
        check("Lunch at noon", "Lunch", at(12, 7, 12))
    }

    @Test fun `in some time`() {
        check("Sortir le linge dans 2 h", "Sortir le linge", at(12, 6, 17, 20))
        check("Check the oven in 20 min", "Check the oven", at(12, 6, 15, 40))
        check("Relancer Marc dans 3 jours", "Relancer Marc", at(12, 9, 9))
        check("Follow up in a week", "Follow up", at(12, 13, 9))
        check("Rappeler dans une heure", "Rappeler", at(12, 6, 16, 20))
        check("Gym in 6 days at 16h30", "Gym", at(12, 12, 16, 30))
        check("Dentiste dans 2 jours à 10h", "Dentiste", at(12, 8, 10))
        check("Follow up in 2 weeks at 6pm", "Follow up", at(12, 20, 18))
    }

    @Test fun `dates`() {
        check("Anniversaire Léa le 12", "Anniversaire Léa", at(12, 12, 9))
        check("Loyer le 3", "Loyer", at(1, 3, 9, y = 2027)) // the 3rd is past: next month
        check("Impôts 15/01 à 10h", "Impôts", at(1, 15, 10, y = 2027))
        check("Taxes 01/15", "Taxes", at(1, 15, 9, y = 2027), dayFirst = false)
        check("Vacances le 24 décembre", "Vacances", at(12, 24, 9))
        check("Party on December 31st at 8pm", "Party", at(12, 31, 20))
    }

    @Test fun `time alone is today, or tomorrow once past`() {
        check("Appeler maman 18h", "Appeler maman", at(12, 6, 18))
        check("Appeler maman 9h", "Appeler maman", at(12, 7, 9))
    }

    @Test fun `no date, nothing changes`() {
        check("Acheter 2 kg de pommes", "Acheter 2 kg de pommes", null)
        check("Appeler mon frère", "Appeler mon frère", null)
        check("Lire le tome 2", "Lire le tome 2", null)
        check("Call 0612345678", "Call 0612345678", null)
        check("Tomorrow", "Tomorrow", null) // a date alone is not a task
        check("Demain 18h", "Demain 18h", null)
        assertNull(QuickDate.parse("Rappeler aujourd'hui à 8h", now).at) // already past
    }

    @Test
    fun noTimeAtAllIsNoReminder() {
        // "in 0 min" would be a reminder already late.
        val now = at(3, 1, 10)
        assertNull(QuickDate.parse("Call Paul in 0 min", now).at)
        assertNull(QuickDate.parse("Appeler Paul dans 0 h", now).at)
    }

    private fun repeats(input: String, text: String, at: LocalDateTime, unit: RepeatUnit, every: Int = 1, days: Set<Int> = emptySet()) {
        val p = QuickDate.parse(input, now)
        assertEquals(input, text, p.text)
        assertEquals(input, at, p.at)
        assertEquals(input, Repeat(unit, every, days, at), p.repeat)
    }

    @Test fun `french repeats`() {
        repeats("Sortir les poubelles chaque lundi 19h", "Sortir les poubelles", at(12, 7, 19), RepeatUnit.Week)
        repeats("Arroser les plantes tous les jours", "Arroser les plantes", at(12, 7, 9), RepeatUnit.Day) // 9:00 is past
        repeats("Café tous les jours à 8h", "Café", at(12, 7, 8), RepeatUnit.Day)
        repeats("Médicament tous les soirs", "Médicament", at(12, 6, 19), RepeatUnit.Day)
        repeats("Sport tous les lundis et jeudis à 18h", "Sport", at(12, 7, 18), RepeatUnit.Week, days = setOf(1, 4))
        repeats("Payer le loyer le 5 de chaque mois", "Payer le loyer", at(1, 5, 9, y = 2027), RepeatUnit.Month)
        repeats("Lessive toutes les 2 semaines samedi", "Lessive", at(12, 12, 9), RepeatUnit.Week, every = 2)
        repeats("Réunion d’équipe en semaine à 9h30", "Réunion d’équipe", at(12, 7, 9, 30), RepeatUnit.Week, days = (1..5).toSet())
        repeats("Bilan tous les ans", "Bilan", at(12, 7, 9), RepeatUnit.Year)
    }

    @Test fun `english repeats`() {
        repeats("Water plants every other day", "Water plants", at(12, 7, 9), RepeatUnit.Day, every = 2)
        repeats("Gym every Monday, Wednesday and Friday 7am", "Gym", at(12, 7, 7), RepeatUnit.Week, days = setOf(1, 3, 5))
        repeats("Standup every weekday 9:30", "Standup", at(12, 7, 9, 30), RepeatUnit.Week, days = (1..5).toSet())
        repeats("Rent on the 1st of every month", "Rent", at(1, 1, 9, y = 2027), RepeatUnit.Month)
        repeats("Bins every week tomorrow 7pm", "Bins", at(12, 7, 19), RepeatUnit.Week)
    }

    @Test fun `words that only look like a repeat`() {
        for (input in listOf("Lire tous les livres", "Ranger tous les jouets", "Every time I go out", "Chaque chose en son temps")) {
            val p = QuickDate.parse(input, now)
            assertEquals(input, input, p.text)
            assertNull(input, p.at)
            assertNull(input, p.repeat)
        }
        // A repeat alone is not a task.
        assertNull(QuickDate.parse("Chaque lundi", now).at)
    }
}
