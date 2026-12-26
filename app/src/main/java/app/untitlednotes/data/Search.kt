package app.untitlednotes.data

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

import java.text.Normalizer

private val marks = Regex("""\p{Mn}+""")

/** Lowercase, without accents or ligatures: "Crème brûlée" and "creme brulee" match. */
fun String.searchKey(): String =
    Normalizer.normalize(lowercase(), Normalizer.Form.NFD)
        .replace(marks, "")
        .replace("œ", "oe").replace("æ", "ae").replace("ß", "ss")

/** Whether [text] contains [query], ignoring case and accents. */
fun matches(text: String, query: String): Boolean = text.searchKey().contains(query.trim().searchKey())
