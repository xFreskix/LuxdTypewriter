package io.github.xfreskix.luxdtypewriter.blueprint

/** The extra answer that moves between sets. */
internal enum class AnswerNavigation { NONE, MORE, BACK }

/** Answers shown at once. @param answers their 1-based numbers. */
internal class AnswerSet(val answers: List<Int>, val navigation: AnswerNavigation)

/** Splits the answers into sets of [rows], keeping one row for the navigation answer. */
internal fun planAnswerSets(answerCount: Int, rows: Int): List<AnswerSet> {
    require(answerCount > 0) { "a question needs at least one answer, got $answerCount" }
    require(!cannotPageAnswers(answerCount, rows)) { "$answerCount answers cannot be paged through $rows row(s)" }
    val answers = (1..answerCount).toList()
    if (answerCount <= rows) return listOf(AnswerSet(answers, AnswerNavigation.NONE))
    val chunks = answers.chunked(rows - 1)
    return chunks.mapIndexed { index, chunk ->
        AnswerSet(chunk, if (index == chunks.lastIndex) AnswerNavigation.BACK else AnswerNavigation.MORE)
    }
}

/** One row has no room for the navigation answer. */
internal fun cannotPageAnswers(answerCount: Int, rows: Int): Boolean = answerCount > rows && rows < 2
