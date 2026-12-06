package app.untitlednotes.markdown

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import app.untitlednotes.R

/** Buttons of the editor's formatting bar, in display order. */
enum class FormatAction(@StringRes val label: Int, val icon: ImageVector) {
    Heading(R.string.format_heading, Icons.Rounded.Title),
    Checkbox(R.string.format_checklist, Icons.Rounded.CheckBox),
    Bullet(R.string.format_bullets, Icons.AutoMirrored.Rounded.FormatListBulleted),
    Numbered(R.string.format_numbers, Icons.Rounded.FormatListNumbered),
    Bold(R.string.format_bold, Icons.Rounded.FormatBold),
    Italic(R.string.format_italic, Icons.Rounded.FormatItalic),
    Strike(R.string.format_strike, Icons.Rounded.FormatStrikethrough),
    Code(R.string.format_code, Icons.Rounded.Code),
    Quote(R.string.format_quote, Icons.Rounded.FormatQuote),
    Link(R.string.format_link, Icons.Rounded.Link),
}

/** Inserts or toggles markdown around the selection / on the selected lines. */
object Format {
    private val block = Regex("""^(#{1,3} |\s*[-*] \[[ xX]] |\s*[-*+] |\s*\d+\. |> ?)""")

    fun apply(v: TextFieldValue, action: FormatAction): TextFieldValue = when (action) {
        FormatAction.Bold -> wrap(v, "**")
        FormatAction.Italic -> wrap(v, "*")
        FormatAction.Strike -> wrap(v, "~~")
        FormatAction.Code -> wrap(v, "`")
        FormatAction.Link -> link(v)
        FormatAction.Heading -> lines(v) { _, cur ->
            when (cur) { "# " -> "## "; "## " -> "### "; "### " -> ""; else -> "# " }
        }
        FormatAction.Checkbox -> lines(v) { _, cur -> if (cur != null && cur.contains('[')) "" else "- [ ] " }
        FormatAction.Bullet -> lines(v) { _, cur -> if (cur != null && cur.trim() in setOf("-", "*", "+")) "" else "- " }
        FormatAction.Numbered -> lines(v) { i, cur -> if (cur != null && cur.trim().endsWith(".")) "" else "${i + 1}. " }
        FormatAction.Quote -> lines(v) { _, cur -> if (cur != null && cur.startsWith(">")) "" else "> " }
    }

    /** Wraps the selection in [m], or removes [m] if it is already there. Empty selection: markers around the cursor. */
    private fun wrap(v: TextFieldValue, m: String): TextFieldValue {
        val t = v.text
        val s = v.selection.min
        val e = v.selection.max
        val around = s >= m.length && e + m.length <= t.length &&
            t.substring(s - m.length, s) == m && t.substring(e, e + m.length) == m
        return if (around) {
            TextFieldValue(t.removeRange(e, e + m.length).removeRange(s - m.length, s), TextRange(s - m.length, e - m.length))
        } else {
            TextFieldValue(t.substring(0, s) + m + t.substring(s, e) + m + t.substring(e), TextRange(s + m.length, e + m.length))
        }
    }

    private fun link(v: TextFieldValue): TextFieldValue {
        val t = v.text
        val s = v.selection.min
        val e = v.selection.max
        val label = t.substring(s, e).ifEmpty { "link" }
        val inserted = "[$label](https://)"
        val cursor = s + inserted.length - 1
        return TextFieldValue(t.substring(0, s) + inserted + t.substring(e), TextRange(cursor))
    }

    /**
     * Rewrites the block marker of every line touched by the selection.
     * [marker] gets the line index and its current marker (null if none) and returns the new one.
     */
    private fun lines(v: TextFieldValue, marker: (Int, String?) -> String): TextFieldValue {
        val t = v.text
        val from = t.lastIndexOf('\n', v.selection.min - 1) + 1
        val to = t.indexOf('\n', v.selection.max).let { if (it < 0) t.length else it }
        val out = StringBuilder()
        var firstDelta = 0
        var total = 0
        t.substring(from, to).split('\n').forEachIndexed { i, line ->
            if (i > 0) out.append('\n')
            val cur = block.find(line)?.value
            val next = marker(i, cur)
            val rest = line.removePrefix(cur ?: "")
            out.append(next).append(rest)
            val delta = next.length - (cur?.length ?: 0)
            if (i == 0) firstDelta = delta
            total += delta
        }
        val text = t.substring(0, from) + out + t.substring(to)
        val start = (v.selection.min + firstDelta).coerceIn(from, text.length)
        val end = (v.selection.max + total).coerceIn(start, text.length)
        return TextFieldValue(text, TextRange(if (v.selection.collapsed) end else start, end))
    }
}
