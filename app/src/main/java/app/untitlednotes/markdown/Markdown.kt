package app.untitlednotes.markdown

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** Colors used to style markdown, taken from the current note accent. */
data class MarkdownColors(
    val text: Color,
    val accent: Color,
    val muted: Color,
    val codeBackground: Color,
    /** Drawn inside a checked box (the check mark). */
    val onAccent: Color = Color.White,
)

/** A checkbox drawn over the placeholder space at [at] (rendered offset). [source] is the `x`/space index in the raw text. */
data class MdCheckbox(val at: Int, val checked: Boolean, val source: Int)

/**
 * Markdown rendered for display: syntax markers are hidden, list markers become
 * bullets / drawn checkboxes, and offsets map both ways so the same rendering
 * works inside an editable text field. The stored text is never changed.
 */
class MdRendered(
    val source: String,
    val text: AnnotatedString,
    private val o2t: IntArray,
    private val t2o: IntArray,
    val boxes: List<MdCheckbox>,
    /** Rendered ranges of quote lines (a bar is drawn on their left). */
    val quotes: List<IntRange>,
) {
    val mapping = object : OffsetMapping {
        override fun originalToTransformed(offset: Int) = o2t[offset.coerceIn(0, o2t.lastIndex)]
        override fun transformedToOriginal(offset: Int) = t2o[offset.coerceIn(0, t2o.lastIndex)]
    }
}

object Markdown {
    private val heading = Regex("""^(#{1,3}) (.*)$""")
    private val checkbox = Regex("""^(\s*)([-*]) \[( |x|X)] """)
    private val bullet = Regex("""^(\s*)([-*+]) """)
    private val numbered = Regex("""^(\s*)(\d+\.) """)
    private val quote = Regex("""^> ?""")

    private val bold = Regex("""\*\*(.+?)\*\*""")
    private val italic = Regex("""(?<![*\w])[*_](?![*_\s])(.+?)(?<![*_\s])[*_](?![*\w])""")
    private val strike = Regex("""~~(.+?)~~""")
    private val code = Regex("""`([^`]+)`""")
    private val link = Regex("""\[([^]]+)]\(([^)\s]+)\)""")

    /**
     * Placeholder for a drawn checkbox: an em space (the box), a word joiner, then a narrow no-break gap.
     * Neither lets a line break between the box and the first word (a narrow card left the box alone).
     */
    private const val BOX = "\u2003\u2060\u202F"

    val EditorHeadings = listOf(26.sp, 21.sp, 18.sp)
    val CardHeadings = listOf(19.sp, 17.sp, 15.sp)

    private class Edit(val start: Int, val end: Int, val replacement: String = "", val style: SpanStyle? = null)

    /**
     * Renders [text]. Inline markers (`**`, `*`, `~~`, `` ` ``, links) stay visible
     * on [revealLine] (the line being edited) so they can be changed; everywhere
     * else they are hidden.
     */
    /** [tappableLinks] false: links look like links but don't open (a card, where a tap means the note). */
    fun render(text: String, c: MarkdownColors, headings: List<TextUnit> = EditorHeadings, revealLine: IntRange? = null, tappableLinks: Boolean = true): MdRendered {
        val edits = ArrayList<Edit>()
        val spans = ArrayList<Triple<SpanStyle, Int, Int>>() // original coordinates
        val quoteLines = ArrayList<IntRange>()
        // Hanging indents: wrapped lines of a list item / quote line up with its text, not under the marker.
        val indents = ArrayList<Triple<Int, Int, TextIndent>>() // original line start, end, indent
        val muted = SpanStyle(color = c.muted)
        val boxSources = HashMap<Int, Boolean>() // edit start -> checked
        val links = ArrayList<Triple<String, Int, Int>>() // target, original start, end
        val linkStyle = SpanStyle(color = c.accent, textDecoration = TextDecoration.Underline)

        val lineEnds = ArrayList<Int>()
        var start = 0
        for (line in text.split('\n')) {
            val end = start + line.length
            var contentStart = start
            val reveal = revealLine != null && revealLine.first <= end && start <= revealLine.last

            heading.find(line)?.let { m ->
                val level = m.groupValues[1].length
                edits += Edit(start, start + level + 1)
                spans += Triple(SpanStyle(fontSize = headings[level - 1], fontWeight = FontWeight.SemiBold, color = c.text), start + level + 1, end)
                contentStart = start + level + 1
            } ?: checkbox.find(line)?.let { m ->
                val markerStart = start + m.groupValues[1].length
                val markerEnd = start + m.range.last + 1
                val checked = m.groupValues[3].isNotBlank()
                edits += Edit(markerStart, markerEnd, BOX)
                boxSources[markerStart] = checked
                indents += Triple(start, end, TextIndent(restLine = 1.5.em))
                if (checked) spans += Triple(SpanStyle(color = c.muted, textDecoration = TextDecoration.LineThrough), markerEnd, end)
                contentStart = markerEnd
            } ?: bullet.find(line)?.let { m ->
                val markerStart = start + m.groupValues[1].length
                edits += Edit(markerStart, markerStart + 2, "•  ", SpanStyle(color = c.accent, fontWeight = FontWeight.Bold))
                indents += Triple(start, end, TextIndent(restLine = 1.05.em))
                contentStart = start + m.range.last + 1
            } ?: numbered.find(line)?.let { m ->
                spans += Triple(SpanStyle(color = c.accent, fontWeight = FontWeight.SemiBold), start + m.groupValues[1].length, start + m.range.last + 1)
                indents += Triple(start, end, TextIndent(restLine = (0.42 * (m.range.last + 1 - m.groupValues[1].length)).em))
                contentStart = start + m.range.last + 1
            } ?: quote.find(line)?.let { m ->
                edits += Edit(start, start + m.value.length)
                indents += Triple(start, end, TextIndent(firstLine = 1.1.em, restLine = 1.1.em))
                spans += Triple(SpanStyle(color = c.text.copy(alpha = 0.75f), fontStyle = FontStyle.Italic), start + m.value.length, end)
                quoteLines += start..end
                contentStart = start + m.value.length
            }

            // Inline styles: markers hidden, or dimmed on the line being edited.
            val content = line.substring(contentStart - start)
            val taken = BooleanArray(content.length)
            fun inline(regex: Regex, style: SpanStyle, markerLen: Int) {
                regex.findAll(content).forEach { m ->
                    // Around a link is fine ("**https://…**"); marks that belong to something else are not.
                    val first = m.range.first; val last = m.range.last
                    if ((0 until markerLen).any { taken[first + it] || taken[last - it] }) return@forEach
                    m.range.forEach { taken[it] = true }
                    val s = contentStart + m.range.first
                    val e = contentStart + m.range.last + 1
                    if (reveal) {
                        spans += Triple(muted, s, s + markerLen)
                        spans += Triple(muted, e - markerLen, e)
                    } else {
                        edits += Edit(s, s + markerLen)
                        edits += Edit(e - markerLen, e)
                    }
                    spans += Triple(style, s + markerLen, e - markerLen)
                }
            }
            val codes = code.findAll(content).map { it.range }.toList()
            link.findAll(content).forEach { m ->
                if (codes.any { it.first < m.range.first && it.last > m.range.last }) return@forEach
                m.range.forEach { taken[it] = true }
                val s = contentStart + m.range.first
                val label = m.groups[1]!!.range
                val ls = contentStart + label.first
                val le = contentStart + label.last + 1
                val e = contentStart + m.range.last + 1
                if (reveal) {
                    spans += Triple(muted, s, ls); spans += Triple(muted, le, e)
                } else {
                    edits += Edit(s, ls); edits += Edit(le, e)
                }
                spans += Triple(linkStyle, ls, le)
                links += Triple(Links.href(m.groupValues[2]), ls, le)
            }
            // Code first: what is in it stays as written.
            inline(code, SpanStyle(fontFamily = FontFamily.Monospace, background = c.codeBackground, fontSize = 0.92.em), 1)
            // Bare addresses (https://…, www.…): tappable as they are.
            for ((range, url) in Links.bareLinks(content)) {
                if (range.any { taken[it] }) continue
                range.forEach { taken[it] = true }
                val s = contentStart + range.first
                val e = contentStart + range.last + 1
                spans += Triple(linkStyle, s, e)
                links += Triple(url, s, e)
            }
            inline(bold, SpanStyle(fontWeight = FontWeight.Bold), 2)
            inline(strike, SpanStyle(textDecoration = TextDecoration.LineThrough, color = c.muted), 2)
            inline(italic, SpanStyle(fontStyle = FontStyle.Italic), 1)

            lineEnds += end
            start = end + 1
        }

        // A paragraph style already breaks the line, so a "\n" next to an indented line would
        // add an empty line: show it as a zero-width space instead (same length, offsets stay 1:1).
        val indented = indents.map { it.first }.toHashSet()
        lineEnds.dropLast(1).forEachIndexed { i, e ->
            val lineStart = if (i == 0) 0 else lineEnds[i - 1] + 1
            if (lineStart in indented || (e + 1) in indented) edits += Edit(e, e + 1, ZERO_WIDTH)
        }

        // Apply edits (sorted, non-overlapping) while building both offset maps.
        edits.sortBy { it.start }
        val n = text.length
        val o2t = IntArray(n + 1)
        val t2o = ArrayList<Int>(n + 1)
        val out = StringBuilder(n)
        val outSpans = ArrayList<Triple<SpanStyle, Int, Int>>()
        val boxes = ArrayList<MdCheckbox>()
        var i = 0
        var e = 0
        while (i < n) {
            while (e < edits.size && edits[e].start < i) e++
            val edit = if (e < edits.size && edits[e].start == i) edits[e] else null
            if (edit != null && edit.end > i) {
                val outStart = out.length
                for (k in edit.start until edit.end) o2t[k] = outStart
                if (edit.replacement.isNotEmpty()) {
                    boxSources[edit.start]?.let { checked ->
                        boxes += MdCheckbox(outStart, checked, edit.end - 3)
                    }
                    if (edit.replacement.length == edit.end - edit.start) {
                        repeat(edit.replacement.length) { t2o += edit.start + it }
                    } else {
                        // Inside a drawn marker (checkbox, bullet) the cursor sits before it: mapping
                        // it after the marker made "move left" land back where it started, stuck.
                        repeat(edit.replacement.length) { t2o += edit.start }
                    }
                    out.append(edit.replacement)
                    edit.style?.let { outSpans += Triple(it, outStart, out.length) }
                }
                i = edit.end
                e++
            } else {
                o2t[i] = out.length
                t2o += i
                out.append(text[i])
                i++
            }
        }
        o2t[n] = out.length
        t2o += n

        val annotated = AnnotatedString.Builder(out.toString()).apply {
            addStyle(SpanStyle(color = c.text), 0, out.length)
            for ((style, s, en) in spans) {
                val a = o2t[s.coerceIn(0, n)]
                val b = o2t[en.coerceIn(0, n)]
                if (b > a) addStyle(style, a, b)
            }
            for ((style, s, en) in outSpans) addStyle(style, s, en)
            // Tappable where the text is only shown (cards, previews); a text field ignores them.
            if (tappableLinks) for ((url, s, en) in links) {
                val a = o2t[s.coerceIn(0, n)]
                val b = o2t[en.coerceIn(0, n)]
                if (b > a) addLink(LinkAnnotation.Url(url), a, b)
            }
            for ((s, en, indent) in indents) {
                val a = o2t[s.coerceIn(0, n)]
                // The paragraph ends with the zero-width stand-in of its line break (see below).
                val b = if (en < n) o2t[en] + 1 else o2t[n]
                if (b > a) addStyle(ParagraphStyle(textIndent = indent), a, b)
            }
        }.toAnnotatedString()

        return MdRendered(
            text, annotated, o2t, t2o.toIntArray(), boxes,
            quoteLines.map { o2t[it.first]..o2t[it.last.coerceAtMost(n)] },
        )
    }

    /** Screen rectangle of a rendered checkbox, or null when it is not laid out (ellipsized). */
    fun boxRect(layout: TextLayoutResult, box: MdCheckbox): Rect? {
        if (layout.lineCount == 0 || box.at >= layout.layoutInput.text.length) return null
        val lastVisible = layout.getLineEnd(layout.lineCount - 1, visibleEnd = true)
        if (box.at >= lastVisible) return null
        val r = layout.getBoundingBox(box.at)
        val line = layout.getLineForOffset(box.at)
        val cy = (layout.getLineTop(line) + layout.getLineBottom(line)) / 2f
        val size = minOf(r.width * 0.92f, (layout.getLineBottom(line) - layout.getLineTop(line)) * 0.78f)
        return Rect(Offset(r.left + (r.width - size) / 2f, cy - size / 2f), Size(size, size))
    }

    /** Draws checkboxes and quote bars over a laid out [MdRendered]. */
    fun DrawScope.drawDecorations(layout: TextLayoutResult?, md: MdRendered, c: MarkdownColors) {
        val l = layout ?: return
        if (l.layoutInput.text.text != md.text.text) return
        for (q in md.quotes) {
            if (l.lineCount == 0 || q.first >= l.layoutInput.text.length) continue
            // Skip quotes cut off by maxLines (the card preview is ellipsized).
            if (q.first >= l.getLineEnd(l.lineCount - 1, visibleEnd = true)) continue
            val first = l.getLineForOffset(q.first)
            val last = l.getLineForOffset(q.last.coerceAtMost(l.layoutInput.text.length).coerceAtLeast(q.first))
            if (first >= l.lineCount) continue
            val w = 3.dp.toPx()
            // The text is indented; the bar sits in that gap.
            val x = l.getLineLeft(first) * 0.3f
            drawRoundRect(
                c.accent.copy(alpha = 0.7f),
                Offset(x, l.getLineTop(first) + 2.dp.toPx()),
                Size(w, l.getLineBottom(last.coerceAtMost(l.lineCount - 1)) - l.getLineTop(first) - 4.dp.toPx()),
                CornerRadius(w / 2),
            )
        }
        for (b in md.boxes) {
            val r = boxRect(l, b) ?: continue
            val radius = CornerRadius(r.width * 0.28f)
            if (b.checked) {
                drawRoundRect(c.accent, r.topLeft, r.size, radius)
                val p = Path().apply {
                    moveTo(r.left + r.width * 0.24f, r.top + r.height * 0.52f)
                    lineTo(r.left + r.width * 0.43f, r.top + r.height * 0.70f)
                    lineTo(r.left + r.width * 0.77f, r.top + r.height * 0.32f)
                }
                drawPath(p, c.onAccent, style = Stroke(r.width * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            } else {
                val sw = r.width * 0.12f
                drawRoundRect(
                    c.accent, r.topLeft + Offset(sw / 2, sw / 2), Size(r.width - sw, r.height - sw), radius,
                    style = Stroke(sw),
                )
            }
        }
    }

    /**
     * The note as typed lines, markers resolved and inline markup removed, for
     * places that draw it themselves (the note widget). [NoteLine.Check.source]
     * is the index to pass to [toggleAt].
     */
    fun lines(text: String): List<NoteLine> {
        val out = ArrayList<NoteLine>()
        var start = 0
        for (line in text.split('\n')) {
            out += heading.find(line)?.let { NoteLine.Heading(it.groupValues[1].length, inline(it.groupValues[2])) }
                ?: checkbox.find(line)?.let { m ->
                    NoteLine.Check(m.groupValues[3].isNotBlank(), inline(line.substring(m.range.last + 1)), start + m.range.last - 2)
                }
                ?: bullet.find(line)?.let { NoteLine.Bullet(inline(line.substring(it.range.last + 1))) }
                ?: numbered.find(line)?.let { NoteLine.Numbered(it.groupValues[2], inline(line.substring(it.range.last + 1))) }
                ?: quote.find(line)?.let { NoteLine.Quote(inline(line.substring(it.range.last + 1))) }
                ?: NoteLine.Text(inline(line))
            start += line.length + 1
        }
        return out
    }

    /** Inline markup (bold, italic, code, links) removed from one line. */
    private fun inline(line: String): String =
        if (line.isBlank()) line else render(line, noColors).text.text

    /** Every checked box unchecked, to use a checklist again (a packing list, a routine). Only boxes: "[x]" in a sentence stays. */
    fun uncheckAll(text: String): String {
        val out = StringBuilder(text)
        lines(text).filterIsInstance<NoteLine.Check>().filter { it.checked && isBox(text, it.source) }.forEach { out.setCharAt(it.source, ' ') }
        return out.toString()
    }

    /** Checks or unchecks the box at [boxIndex]; anything else (a stale index, say) is left alone. */
    fun toggleAt(text: String, boxIndex: Int): String {
        if (!isBox(text, boxIndex)) return text
        val c = text[boxIndex]
        val replacement = if (c == ' ') 'x' else ' '
        return text.substring(0, boxIndex) + replacement + text.substring(boxIndex + 1)
    }

    private fun lineStartOf(text: String, offset: Int): Int {
        val i = text.lastIndexOf('\n', offset - 1)
        return if (i < 0) 0 else i + 1
    }

    /** Raw range of the hidden block marker on the line containing [offset] (heading `#`, checkbox, bullet, quote). */
    private fun hiddenMarker(text: String, offset: Int): IntRange? {
        val ls = lineStartOf(text, offset)
        val le = text.indexOf('\n', ls).let { if (it < 0) text.length else it }
        val line = text.substring(ls, le)
        heading.find(line)?.let { return ls until ls + it.groupValues[1].length + 1 }
        checkbox.find(line)?.let { return ls + it.groupValues[1].length until ls + it.range.last + 1 }
        bullet.find(line)?.let { return ls + it.groupValues[1].length until ls + it.range.last + 1 }
        quote.find(line)?.let { return ls until ls + it.value.length }
        return null
    }

    /**
     * Backspace on a hidden marker (a bullet, a checkbox, a heading) removes the
     * whole marker at once, so the line simply becomes plain text.
     */
    fun smartBackspace(old: String, new: String, cursor: Int): Pair<String, Int>? {
        if (new.length != old.length - 1) return null
        val d = cursor // index of the deleted char in old
        if (d < 0 || d >= old.length || old.removeRange(d, d + 1) != new) return null
        val marker = hiddenMarker(old, d) ?: return null
        if (d !in marker) return null
        return old.removeRange(marker.first, marker.last + 1) to marker.first
    }

    /**
     * Continues lists when Enter is pressed at the end of a list line, and
     * removes an empty marker when Enter is pressed on it (like most editors).
     * Returns the new text and cursor, or null when nothing special applies.
     */
    fun continueList(old: String, new: String, cursor: Int): Pair<String, Int>? {
        if (new.length != old.length + 1 || cursor == 0 || new[cursor - 1] != '\n') return null
        val prevLineStart = lineStartOf(new, cursor - 1)
        val prevLine = new.substring(prevLineStart, cursor - 1)
        val marker = checkbox.find(prevLine)?.let { "${it.groupValues[1]}${it.groupValues[2]} [ ] " }
            ?: bullet.find(prevLine)?.value
            ?: numbered.find(prevLine)?.let { m ->
                val n = m.groupValues[2].dropLast(1).toIntOrNull() ?: return@let null
                "${m.groupValues[1]}${n + 1}. "
            }
            ?: return null
        val prevMarkerLen = (checkbox.find(prevLine) ?: bullet.find(prevLine) ?: numbered.find(prevLine))!!.value.length
        return if (prevLine.length == prevMarkerLen) {
            val text = new.substring(0, prevLineStart) + new.substring(cursor)
            text to prevLineStart
        } else {
            val text = new.substring(0, cursor) + marker + new.substring(cursor)
            text to cursor + marker.length
        }
    }

    /** Plain-text preview for places without styling (peek, widgets later). */
    fun plain(text: String): String = render(text, noColors).text.text.replace(ZERO_WIDTH, "\n").replace(BOX, PLAIN_BOX)

    /** A drawn checkbox in plain text: only spaces, so a blank checklist line is still blank. */
    private const val PLAIN_BOX = "\u2003\u2009"

    /** The text of the checklist line whose box is at [box] in [source] (what a screen reader names it by). */
    fun checkLabel(source: String, box: Int): String {
        val start = lineStartOf(source, box)
        val end = source.indexOf('\n', box).let { if (it < 0) source.length else it }
        val line = source.substring(start, end)
        val m = checkbox.find(line) ?: return ""
        return inline(line.substring(m.range.last + 1)).trim()
    }

    /** True when [index] is the inside of a checklist line's box ("- [ ]"), the only place [toggleAt] changes. */
    fun isBox(text: String, index: Int): Boolean {
        if (index !in text.indices) return false
        val start = lineStartOf(text, index)
        val end = text.indexOf('\n', index).let { if (it < 0) text.length else it }
        val m = checkbox.find(text.substring(start, end)) ?: return false
        return start + m.range.last - 2 == index
    }

    /** For text without styling ([plain], [lines]): the colors are never drawn. */
    private val noColors = MarkdownColors(Color.Unspecified, Color.Unspecified, Color.Unspecified, Color.Unspecified)

    private const val ZERO_WIDTH = "​"

    /** The zero-width character that stands in for a line break next to a list line. */
    const val LINE_BREAK = '​'
}

/** Editor transformation backed by a precomputed [MdRendered] (recomputed if it is stale). */
class MarkdownTransformation(
    private val rendered: MdRendered,
    private val recompute: (String) -> MdRendered,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val r = if (text.text == rendered.source) rendered else recompute(text.text)
        return TransformedText(r.text, r.mapping)
    }

    override fun equals(other: Any?) = other is MarkdownTransformation && other.rendered === rendered
    override fun hashCode() = System.identityHashCode(rendered)
}

/** One line of a note, as drawn outside the editor. */
sealed interface NoteLine {
    data class Heading(val level: Int, val text: String) : NoteLine
    data class Check(val checked: Boolean, val text: String, val source: Int) : NoteLine
    data class Bullet(val text: String) : NoteLine
    data class Numbered(val number: String, val text: String) : NoteLine
    data class Quote(val text: String) : NoteLine
    data class Text(val text: String) : NoteLine
}
