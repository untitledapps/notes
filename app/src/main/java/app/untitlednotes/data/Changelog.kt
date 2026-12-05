package app.untitlednotes.data

import android.content.Context

/** One version of CHANGELOG.md: "## 0.4.0" and its bullet points. */
data class Release(val version: String, val changes: List<String>)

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
     * "## 0.4.0 (anything)" starts a release; "- text" is a change; indented
     * lines continue the previous change. Everything else is ignored.
     */
    fun parse(text: String): List<Release> {
        val releases = ArrayList<Release>()
        var version: String? = null
        val changes = ArrayList<String>()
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
                line.startsWith("- ") -> changes += line.removePrefix("- ").trim()
                line.startsWith("  ") && line.isNotBlank() && changes.isNotEmpty() ->
                    changes[changes.lastIndex] = changes.last() + " " + line.trim()
            }
        }
        flush()
        return releases
    }
}
