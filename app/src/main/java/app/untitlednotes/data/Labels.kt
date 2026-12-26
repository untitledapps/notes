package app.untitlednotes.data

import io.github.untitledapps.kit.settings.*

import io.github.untitledapps.kit.theme.*

import io.github.untitledapps.kit.components.*

/**
 * Groups items by their label: unlabeled items first (key null), or last with [untaggedLast],
 * and one group per label, in the user's label [order] (names, case-insensitive); labels missing from it
 * come last, alphabetically. An item with several labels goes in the group of the one
 * that comes first in [order]. Order inside a group is the input order.
 */
fun <T> groupByFirstTag(items: List<T>, order: List<String> = emptyList(), untaggedLast: Boolean = false, tags: (T) -> List<String>): List<Pair<String?, List<T>>> {
    val rank = order.withIndex().associate { (i, name) -> name.lowercase() to i }
    val (untagged, tagged) = items.partition { tags(it).isEmpty() }
    val groups = tagged.groupBy { item -> tags(item).minBy { rank[it.lowercase()] ?: Int.MAX_VALUE } }
        .entries
        .groupBy { it.key.lowercase() } // "Work" and "work" are the same label
        .entries
        .sortedWith(compareBy({ rank[it.key] ?: Int.MAX_VALUE }, { it.key }))
        .map { (_, entries) -> entries.first().key to entries.flatMap { it.value } }
    return buildList {
        if (untagged.isNotEmpty() && !untaggedLast) add(null to untagged)
        addAll(groups)
        if (untagged.isNotEmpty() && untaggedLast) add(null to untagged)
    }
}

/** [tags] in the user's label [order] (case-insensitive); unknown ones keep their place at the end. */
fun orderTags(tags: List<String>, order: List<String>): List<String> {
    if (tags.size < 2) return tags
    val rank = order.withIndex().associate { (i, name) -> name.lowercase() to i }
    return tags.sortedBy { rank[it.lowercase()] ?: Int.MAX_VALUE }
}
