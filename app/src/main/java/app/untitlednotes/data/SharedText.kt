package app.untitlednotes.data

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

/**
 * Text shared from another app ("Share › Untitled Notes"), read as a note, a task or a few
 * grocery items. Pure, so it can be tested.
 */
data class SharedText(val text: String, val subject: String? = null) {
    private val body = text.trim()
    private val title = subject?.trim()?.takeIf { it.isNotEmpty() && it != body }.orEmpty()
    private val isLink = body.matches(Regex("""\S+://\S+"""))

    val isEmpty: Boolean get() = body.isEmpty() && title.isEmpty()

    /**
     * Title from the subject (a page title, an email subject), the text as the body. With no
     * subject (messaging apps drop it), a short first line followed by a blank one is the title:
     * the way this app sends a note ("Trip", blank line, its text).
     */
    fun asNote(): Pair<String, String> {
        if (title.isNotEmpty()) return title to body
        val lines = body.lines()
        val first = lines.first().trim()
        val looksLikeTitle = lines.size >= 3 && lines[1].isBlank() && first.length <= MAX_TITLE &&
            !MARKER.containsMatchIn(first) && "://" !in first
        val rest = lines.drop(2).joinToString("\n").trim()
        return if (looksLikeTitle && rest.isNotEmpty()) first to rest else "" to body
    }

    /**
     * The task reads as the first line; the rest goes in its short note. A shared link with a
     * title becomes "title", with the link as the note.
     */
    fun asTask(): Pair<String, String> {
        if (title.isNotEmpty() && (isLink || body.isEmpty())) return title.cut(MAX_TASK) to body
        val lines = body.lines()
        val first = lines.first().trim()
        val rest = lines.drop(1).joinToString("\n").trim()
        return if (first.length <= MAX_TASK) first to rest
        else first.cut(MAX_TASK).trimEnd() + "…" to body
    }

    /**
     * One item per line, list markers ("- ", "• ", "1. ", "- [ ] ") dropped. In a list, the plain
     * lines above its first item or right above a group of items are headings (a store's name, an
     * aisle, "Ingredients:") and are left out.
     */
    fun asGroceries(): List<String> {
        val lines = body.ifEmpty { title }.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val listed = lines.map { MARKER.containsMatchIn(it) }
        val first = listed.indexOf(true)
        val kept = if (first < 0) lines else lines.filterIndexed { i, _ ->
            listed[i] || (i > first && !listed.getOrElse(i + 1) { false })
        }
        return kept
            .map { it.replace(MARKER, "").trim() }
            .filter { it.isNotEmpty() }
            .map { it.cut(MAX_ITEM) }
            .take(MAX_ITEMS)
    }

    private companion object {
        // "**bold**" and "+33 6…" are not list lines.
        val MARKER = Regex("""^(?:(?:[-•]|\*(?!\*)|\+(?!\d))\s*(?:\[[ xX]]\s*)?|\d+[.)]\s+)""")
        const val MAX_TASK = 200
        const val MAX_TITLE = 60
        const val MAX_ITEM = 100
        const val MAX_ITEMS = 50
    }
}

/** The first [n] characters, one less rather than half an emoji. */
internal fun String.cut(n: Int): String =
    if (length <= n) this else take(if (n > 0 && this[n - 1].isHighSurrogate()) n - 1 else n)
