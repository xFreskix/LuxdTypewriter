package io.github.xfreskix.luxdtypewriter.blueprint

/** A rendered page. @param authoredPage the 1-based panel page it comes from. */
internal class PagePlan(val authoredPage: Int, val lines: List<String>, val isLast: Boolean)

/** Splits every authored page into boxes of [linesPerPage] lines. */
internal fun planPages(authoredLines: List<List<String>>, linesPerPage: Int): List<PagePlan> {
    require(linesPerPage > 0) { "linesPerPage must be positive, got $linesPerPage" }
    require(authoredLines.isNotEmpty()) { "a dialogue needs at least one page" }
    require(authoredLines.all { it.isNotEmpty() }) { "every page needs at least one line, got $authoredLines" }
    val chunks = authoredLines.flatMapIndexed { index, lines ->
        lines.chunked(linesPerPage).map { index + 1 to it }
    }
    return chunks.mapIndexed { index, (authoredPage, lines) ->
        PagePlan(authoredPage, lines, isLast = index == chunks.lastIndex)
    }
}

internal fun hasPagesAfterQuestion(pageCount: Int, questionIndex: Int): Boolean =
    questionIndex != -1 && questionIndex != pageCount - 1

/** Ticks before a page moves on by itself; 0 waits for the player. */
internal fun pageTimerTicks(
    autoAdvanceTicks: Int,
    isSingleMessage: Boolean,
    holdTicks: Int,
    typingTicks: Int,
): Int = when {
    autoAdvanceTicks > 0 -> typingTicks + autoAdvanceTicks
    isSingleMessage && holdTicks > 0 -> typingTicks + holdTicks
    else -> 0
}
