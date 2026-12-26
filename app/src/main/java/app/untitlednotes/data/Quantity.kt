package app.untitlednotes.data

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import java.util.Locale

/**
 * Grocery quantities typed with the name, in French or English: "2 kg pommes", "3 lait",
 * "lait x3", "farine 500 g", "500g de farine". Pure, so it can be tested.
 */
object Quantity {
    data class Parsed(
        /** The name without the quantity; the text as typed when there is none. */
        val name: String,
        /** "3", "2 kg"…; empty when the text holds none. */
        val quantity: String,
    )

    fun parse(input: String): Parsed {
        val text = input.trim()
        LEADING.find(text)?.let { m ->
            val name = m.groupValues[3].trim()
            if (name.isNotEmpty()) return Parsed(name.replaceFirstChar { it.titlecase(Locale.getDefault()) }, format(m.groupValues[1], m.groupValues[2]))
        }
        TRAILING_COUNT.find(text)?.let { m -> return Parsed(m.groupValues[1].trim(), m.groupValues[2].ifEmpty { m.groupValues[3] }) }
        TRAILING_UNIT.find(text)?.let { m -> return Parsed(m.groupValues[1].trim(), format(m.groupValues[2], m.groupValues[3])) }
        return Parsed(text, "")
    }

    /**
     * The same item added twice: the two quantities added up ("2" and "" → "3", "500 g" and
     * "250 g" → "750 g"). Null when they don't add up ("1 kg" and "2"): kept as two items.
     */
    fun merge(existing: String, added: String): String? {
        val a = amount(existing.ifBlank { "1" }) ?: return null
        val b = amount(added.ifBlank { "1" }) ?: return null
        if (!a.second.equals(b.second, ignoreCase = true)) return null
        val sum = a.first + b.first
        val number = if (sum % 1.0 == 0.0) sum.toLong().toString() else "%.2f".format(Locale.ROOT, sum).trimEnd('0').trimEnd('.')
        val shown = if (',' in existing || ',' in added) number.replace('.', ',') else number
        return if (a.second.isEmpty()) shown else "$shown ${a.second}"
    }

    /** For the pill of a row: a bare count reads "×3", anything else as it is. */
    fun label(quantity: String): String = if (quantity.trim().matches(Regex("\\d+"))) "×${quantity.trim()}" else quantity

    private fun amount(q: String): Pair<Double, String>? {
        val m = AMOUNT.find(q.trim()) ?: return null
        val n = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        return n to m.groupValues[2]
    }

    private fun format(number: String, unit: String): String {
        if (unit.isEmpty() || unit.equals("x", true) || unit == "×") return number
        val u = unit.lowercase().let { if (it == "l") "L" else it }
        return "$number $u"
    }

    private const val NUM = """\d{1,4}(?:[.,]\d{1,3})?"""
    private const val UNITS = "kg|g|mg|l|cl|ml|dl|lbs|lb|oz"
    private val OPTS = setOf(RegexOption.IGNORE_CASE)

    /** "2 kg pommes", "500g de farine", "3 lait", "3x lait", "2 L of milk". */
    private val LEADING = Regex(
        """^($NUM)\s*(?:($UNITS|x|×)(?![\p{L}\p{N}]))?\s+(?:(?:de|des|of)\s+|d['’])?(.+)$""",
        OPTS,
    )
    /** "lait x3", "lait x 3", "lait 3x". */
    private val TRAILING_COUNT = Regex("""^(.*\S)\s+(?:[x×]\s*(\d{1,3})|(\d{1,3})\s*[x×])$""", OPTS)
    /** "farine 500 g", "lait 2L". */
    private val TRAILING_UNIT = Regex("""^(.*\S)\s+($NUM)\s*($UNITS)$""", OPTS)
    /** A quantity as stored: a number, then an optional unit word ("500 g", "2 paquets"). */
    private val AMOUNT = Regex("""^($NUM)\s*(\p{L}*)$""")
}
