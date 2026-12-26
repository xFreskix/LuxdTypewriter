package io.github.xfreskix.luxdtypewriter.blueprint

import com.typewritermc.core.interaction.InteractionContext
import com.typewritermc.engine.paper.entry.matches
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxAnswer
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxDialogueSource
import io.github.xfreskix.luxdtypewriter.entries.dialogue.LuxPage
import io.github.xfreskix.luxdtypewriter.entries.dialogue.label
import io.github.xfreskix.luxdtypewriter.style.LuxStyleEntry
import io.github.xfreskix.luxdtypewriter.style.StyleResolver
import io.github.xfreskix.luxdtypewriter.text.TextResolver
import io.github.xfreskix.luxdtypewriter.util.LuxLogger
import org.bukkit.entity.Player

private const val MORE_ANSWER_ID = "more"
private const val BACK_ANSWER_ID = "back"

/** Builds the answers of one dialogue for one player. */
internal class AnswerComposer(
    private val source: LuxDialogueSource,
    private val style: LuxStyleEntry,
    private val player: Player,
    private val context: InteractionContext?,
    private val callbacks: DialogueCallbacks,
) {
    /** The answers of [page] whose criteria [player] meets. */
    fun visibleAnswers(page: LuxPage): List<LuxAnswer> {
        val visible = page.answers.filter {
            if (context == null) it.criteria.matches(player) else it.criteria.matches(player, context)
        }
        val rows = StyleResolver.answerRows(style)
        if (!cannotPageAnswers(visible.size, rows)) return visible
        LuxLogger.warnOnce(
            key = "too-many-answers-${source.id}",
            message = "Lux dialogue ${source.label} offers ${visible.size} answers but its style shows only one " +
                "answer row, so only the first answer was kept.",
        )
        return visible.take(rows)
    }

    /**
     * The [answers] split into sets that fit the box, with an answer to reach the next one.
     *
     * @param texts the resolved text of each answer.
     * @param firstSetPage the rendered page that shows the first set.
     */
    fun answerSets(answers: List<LuxAnswer>, texts: List<String>, firstSetPage: Int): List<List<AnswerBlueprint>> {
        if (answers.isEmpty()) return emptyList()
        return planAnswerSets(answers.size, StyleResolver.answerRows(style)).mapIndexed { setIndex, set ->
            val rows = set.answers.map { index -> answer(answers[index - 1], index, texts[index - 1]) }
            when (set.navigation) {
                AnswerNavigation.NONE -> rows
                AnswerNavigation.MORE -> {
                    val nextPage = PageIds.of(firstSetPage + setIndex + 1)
                    rows + navigation(MORE_ANSWER_ID, StyleResolver.moreAnswersText(style), nextPage)
                }
                AnswerNavigation.BACK ->
                    rows + navigation(BACK_ANSWER_ID, StyleResolver.backAnswersText(style), PageIds.of(firstSetPage))
            }
        }
    }

    private fun navigation(id: String, text: String, goToPageId: String) = AnswerBlueprint(
        id = id,
        text = LineRenderer.answer(TextResolver.resolve(text, player), style),
        goToPageId = goToPageId,
    )

    private fun answer(answer: LuxAnswer, index: Int, text: String) = AnswerBlueprint(
        id = index.toString(),
        text = LineRenderer.answer(text, style) { warnShortened(index) },
        replyMessages = TextResolver.resolve(answer.replyMessage, player).lines().filter { it.isNotBlank() },
        onChosen = {
            callbacks.onAnswerChosen(index, answer)
            callbacks.onReachedEnding()
        },
    )

    private fun warnShortened(index: Int) = LuxLogger.warnOnce(
        key = "answer-too-wide-${source.id}-$index",
        message = "Answer $index of Lux dialogue ${source.label} is too wide for the answer box and was shortened. " +
            "Shorten it, or set 'answerMaxLength' in its style to the real width of the box.",
    )
}
