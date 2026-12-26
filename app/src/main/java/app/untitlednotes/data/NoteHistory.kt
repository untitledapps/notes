package app.untitlednotes.data

import kotlinx.serialization.Serializable

/** A note as it was before an edit: its title and text, and when it was last changed. */
@Serializable
data class NoteVersion(val title: String, val body: String, val at: Long)

/** A note's earlier versions, newest first. One stored row per note. */
@Serializable
data class NoteHistory(val noteId: Long, val versions: List<NoteVersion>)

/**
 * When a note keeps a version, and what a version shows. A version is the note before an edit
 * that comes after a pause: a burst of typing makes one version, not one per letter.
 */
object NoteVersions {
    /** A pause this long between edits starts a new version. */
    const val IDLE_MS = 10 * 60_000L

    /** Versions kept per note; the oldest goes first. */
    const val MAX = 30

    private val BOX = Regex("""^(\s*[-*+] )\[[ xX]]""", RegexOption.MULTILINE)

    /** Only boxes checked or unchecked: an everyday use of a list, not an edit worth a version. */
    fun boxesOnly(before: String, after: String): Boolean =
        before != after && BOX.replace(before, "$1[ ]") == BOX.replace(after, "$1[ ]")

    /** Whether changing [old] to [title] / [body] at [now] keeps [old] as a version. */
    fun keeps(old: Note, title: String, body: String, now: Long): Boolean {
        if (old.title == title && old.body == body) return false
        if (old.isBlank || now - old.wordsAt < IDLE_MS) return false
        return !(old.title == title && boxesOnly(old.body, body))
    }

    /**
     * [versions] with [old] added in front, unless it is the same as the newest one. Never two
     * with the same time (a restore makes two in the same millisecond): it tells them apart.
     */
    fun add(versions: List<NoteVersion>, old: Note): List<NoteVersion> {
        val first = versions.firstOrNull()
        if (first != null && first.title == old.title && first.body == old.body) return versions
        val at = maxOf(old.updatedAt, (first?.at ?: 0) + 1)
        return (listOf(NoteVersion(old.title, old.body, at)) + versions).take(MAX)
    }

    /** [versions], newest first, each with a time of its own (some were saved with the same one). */
    fun distinctTimes(versions: List<NoteVersion>): List<NoteVersion> {
        if (versions.zipWithNext().all { (a, b) -> a.at > b.at }) return versions
        var last = Long.MIN_VALUE
        return versions.sortedByDescending { it.at }.asReversed()
            .map { v -> (if (v.at > last) v else v.copy(at = last + 1)).also { last = it.at } }
            .asReversed()
    }

    /** Lines of [version] that the note no longer has: what restoring it would bring back. */
    fun removedLines(version: NoteVersion, current: String): Set<Int> {
        val now = current.lines().map { it.trim() }.groupingBy { it }.eachCount().toMutableMap()
        val removed = HashSet<Int>()
        version.body.lines().forEachIndexed { i, line ->
            val key = line.trim()
            val left = now[key] ?: 0
            if (left > 0) now[key] = left - 1 else if (key.isNotEmpty()) removed += i
        }
        return removed
    }

    /** Whether an earlier version (not the note as it is) has [query]. */
    fun match(history: NoteHistory?, query: String): Boolean =
        history != null && history.versions.any { matches(it.title, query) || matches(it.body, query) }
}
