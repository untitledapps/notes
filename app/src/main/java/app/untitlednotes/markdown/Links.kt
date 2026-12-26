package app.untitlednotes.markdown

import app.untitlednotes.data.cut
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.style.TextDecoration

/** Web addresses in plain text, and the Markdown links of notes: found, made tappable. */
object Links {
    /**
     * "https://…", "http://…" or "www.…", up to a space; punctuation that ends a sentence
     * ("see example.com.") or closes a bracket is left out, and so are the marks of "**bold**", "`code`" and "~~struck~~".
     */
    private val bare = Regex("""(?i)\b(?:https?://|www\.)[^\s<>"]+[^\s<>"'.,;:!?)\]}»*`~]""")
    private val markdown = Regex("""\[([^]]+)]\(([^)\s]+)\)""")

    /** A bare address as a link target: "www.x.org" opens as "https://www.x.org". */
    fun href(address: String): String =
        if (address.startsWith("http://", true) || address.startsWith("https://", true)) address else "https://$address"

    /** Bare addresses in [text]: range and target. */
    fun bareLinks(text: String): List<Pair<IntRange, String>> =
        bare.findAll(text).map { m ->
            // "wiki/Paris_(France)": a ")" that closes a "(" of the address is part of it.
            var end = m.range.last
            while (end + 1 < text.length && text[end + 1] == ')' &&
                text.substring(m.range.first, end + 1).let { u -> u.count { it == '(' } > u.count { it == ')' } }
            ) end++
            val range = m.range.first..end
            range to href(text.substring(range))
        }.toList()

    /** The link under [offset] in a note's raw text (Markdown or bare), or null. */
    fun at(text: String, offset: Int): String? {
        markdown.findAll(text).firstOrNull { offset in it.range.first..it.range.last + 1 }?.let { return href(it.groupValues[2]) }
        return bareLinks(text).firstOrNull { (range, _) -> offset in range.first..range.last + 1 }?.second
    }

    /** [text] with its addresses tappable, in [color], underlined. */
    fun linkify(text: String, color: Color): AnnotatedString {
        val found = bareLinks(text)
        if (found.isEmpty()) return AnnotatedString(text)
        val styles = TextLinkStyles(SpanStyle(color = color, textDecoration = TextDecoration.Underline))
        return AnnotatedString.Builder(text).apply {
            for ((range, url) in found) addLink(LinkAnnotation.Url(url, styles), range.first, range.last + 1)
        }.toAnnotatedString()
    }

    /** Short form for a button: "example.com/page" without "https://www.". */
    fun display(url: String): String =
        url.replace(Regex("(?i)^https?://(www\\.)?"), "").trimEnd('/').let { if (it.length > 32) it.cut(31) + "…" else it }
}
