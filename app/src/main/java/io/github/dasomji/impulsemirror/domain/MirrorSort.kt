package io.github.dasomji.impulsemirror.domain

import java.text.Collator

/** How Home lists the mirrors: most opened first (the default) or by name (docs/adr/0010-mirror-order.md). */
enum class MirrorSort(val raw: String, val label: String) {
    Opens("opens", "Most opened"),
    Name("name", "Name")
    ;

    /**
     * Orders [items]. Most opened: by [opens] (the day on screen), then [overall] (the days Home shows), both
     * high to low, then by name. Name: alphabetical in the phone's language, ignoring case.
     */
    fun <T> sort(
        items: List<T>,
        name: (T) -> String,
        opens: (T) -> Int,
        overall: (T) -> Int,
        collator: Collator = Collator.getInstance()
    ): List<T> {
        val byName = Comparator<T> { a, b -> collator.compare(name(a), name(b)) }
        return when (this) {
            Opens -> items.sortedWith(compareByDescending(opens).thenByDescending(overall).then(byName))
            Name -> items.sortedWith(byName)
        }
    }

    companion object {
        val Default = Opens

        fun from(raw: String?): MirrorSort = entries.firstOrNull { it.raw == raw } ?: Default
    }
}
