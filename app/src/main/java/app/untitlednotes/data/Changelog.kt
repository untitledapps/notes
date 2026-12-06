package app.untitlednotes.data

import android.content.Context

/** One version of CHANGELOG.md: "## 0.4.0" and its bullet points. */
data class Release(val version: String, val changes: List<Item>) {
    /** "- Tasks" and its indented "  - …" points, if any. */
    data class Item(val text: String, val details: List<String> = emptyList())
}

/** Whether this opening of the app shows "What's new", per the user's setting. */
object WhatsNew {
    fun shouldShow(s: AppSettings, version: String): Boolean = s.onboarded && when (s.whatsNew) {
        WhatsNewMode.AfterUpdate -> s.lastSeenVersion != version
        WhatsNewMode.Never -> false
    }
}

/** Reads the CHANGELOG.md shipped in the app (copied from the repo at build time). */
object Changelog {
    fun load(context: Context): List<Release> =
        runCatching { context.assets.open("CHANGELOG.md").bufferedReader().use { parse(it.readText()) } }.getOrDefault(emptyList())

    /**
     * "## 0.4.0 (anything)" starts a release; "- text" is a change; "  - text", indented, is a
     * point under it; other indented lines continue the line before. Everything else is ignored.
     */
    fun parse(text: String): List<Release> {
        val releases = ArrayList<Release>()
        var version: String? = null
        val changes = ArrayList<Release.Item>()
        fun flush() {
            version?.let { releases += Release(it, changes.toList()) }
            changes.clear()
        }
        for (raw in text.lines()) {
            val line = raw.trimEnd()
            when {
                line.startsWith("## ") -> {
                    flush()
                    version = line.removePrefix("## ").substringBefore(" (").trim()
                }
                version == null -> Unit
                line.startsWith("- ") -> changes += Release.Item(line.removePrefix("- ").trim())
                line.startsWith("  ") && line.isNotBlank() && changes.isNotEmpty() -> {
                    val last = changes.last()
                    val text = line.trim()
                    changes[changes.lastIndex] = when {
                        text.startsWith("- ") -> last.copy(details = last.details + text.removePrefix("- ").trim())
                        last.details.isNotEmpty() -> last.copy(details = last.details.dropLast(1) + (last.details.last() + " " + text))
                        else -> last.copy(text = last.text + " " + text)
                    }
                }
            }
        }
        flush()
        return releases
    }
}
