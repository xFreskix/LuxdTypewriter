package io.github.xfreskix.luxdtypewriter.bridge

private const val CONDITION_PREFIX = "@"

/**
 * The page a dialogue starts on: the first `start-page` entry that is a real page, else the first page.
 * `null` when a condition comes first, because only LuxDialogues can evaluate it.
 */
internal fun fixedStartPage(startPage: List<String>?, pageIds: Collection<String>): String? {
    check(pageIds.isNotEmpty()) { "the dialogue has no pages" }
    for (entry in startPage.orEmpty()) {
        if (entry.startsWith(CONDITION_PREFIX)) return null
        if (entry in pageIds) return entry
    }
    return pageIds.first()
}
