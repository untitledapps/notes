package app.untitlednotes.data

/**
 * Text shared from another app ("Share › Untitled Notes"), read as a note, a task or a few
 * grocery items. Pure, so it can be tested.
 */
data class SharedText(val text: String, val subject: String? = null) {
    private val body = text.trim()
    private val title = subject?.trim()?.takeIf { it.isNotEmpty() && it != body }.orEmpty()
    private val isLink = body.matches(Regex("""\S+://\S+"""))

    val isEmpty: Boolean get() = body.isEmpty() && title.isEmpty()

    /** Title from the subject (a page title, an email subject), the text as the body. */
    fun asNote(): Pair<String, String> = title to body

    /**
     * The task reads as the first line; the rest goes in its short note. A shared link with a
     * title becomes "title", with the link as the note.
     */
    fun asTask(): Pair<String, String> {
        if (title.isNotEmpty() && (isLink || body.isEmpty())) return title.take(MAX_TASK) to body
        val lines = body.lines()
        val first = lines.first().trim()
        val rest = lines.drop(1).joinToString("\n").trim()
        return if (first.length <= MAX_TASK) first to rest
        else first.take(MAX_TASK).trimEnd() + "…" to body
    }

    /** One item per line, list markers ("- ", "• ", "1. ", "- [ ] ") dropped. */
    fun asGroceries(): List<String> =
        body.lines()
            .map { it.trim().replace(MARKER, "").trim() }
            .filter { it.isNotEmpty() }
            .map { it.take(MAX_ITEM) }
            .take(MAX_ITEMS)

    private companion object {
        val MARKER = Regex("""^(?:[-*•+]\s*(?:\[[ xX]]\s*)?|\d+[.)]\s+)""")
        const val MAX_TASK = 200
        const val MAX_ITEM = 100
        const val MAX_ITEMS = 50
    }
}
